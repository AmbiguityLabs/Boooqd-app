use crate::model::{ImageEncoding, PageTrack, PageTriageInfo, PdfTriageReport};
use crate::pdf::parser::{
    self, bytes_to_latin1, decode_stream, extract_array_text, extract_sub_dict, get_all_refs,
    get_filters, get_int_value, get_name_value, get_ref_value, latin1_to_bytes, remove_key_from_dict,
    ParsedPdfDocument, PdfObject,
};
use sha2::{Digest, Sha256};
use std::collections::HashSet;
use std::path::Path;
use std::time::Instant;

pub fn analyze_file(path: &Path, display_name: &str) -> Result<PdfTriageReport, String> {
    let start = Instant::now();
    let doc = parser::parse_file(path)?;
    Ok(analyze_document(&doc, display_name, start.elapsed().as_millis() as u64))
}

pub fn analyze_document(
    doc: &ParsedPdfDocument,
    display_name: &str,
    parse_time_ms: u64,
) -> PdfTriageReport {
    let start = Instant::now();
    let page_nums = collect_page_objects(doc);
    let mut pages = Vec::with_capacity(page_nums.len());

    let mut vector_pages = 0usize;
    let mut bw_scan_pages = 0usize;
    let mut color_scan_pages = 0usize;
    let mut hybrid_pages = 0usize;

    for (idx, &page_num) in page_nums.iter().enumerate() {
        let Some(page_obj) = doc.objects.get(&page_num) else {
            continue;
        };
        let info = classify_page(idx, page_obj, doc);
        match info.track {
            PageTrack::VectorText => vector_pages += 1,
            PageTrack::BwScan => bw_scan_pages += 1,
            PageTrack::ColorScan => color_scan_pages += 1,
            PageTrack::HybridMixed => hybrid_pages += 1,
        }
        pages.push(info);
    }

    let mut total_images = 0usize;
    let mut jpeg_images = 0usize;
    let mut flate_or_raw_images = 0usize;
    let mut ccitt_or_jbig2_images = 0usize;
    let mut metadata_bloat_bytes = 0u64;

    let mut stream_hashes: HashSet<[u8; 32]> = HashSet::with_capacity(doc.objects.len());
    let mut duplicate_streams = 0usize;

    for obj in doc.objects.values() {
        let obj_type = get_name_value(&obj.header_text, "Type");
        let subtype = get_name_value(&obj.header_text, "Subtype");
        let stream_len = obj.stream_bytes.as_ref().map(|b| b.len() as u64).unwrap_or(0);

        if obj_type.as_deref() == Some("Metadata") || subtype.as_deref() == Some("XML") {
            metadata_bloat_bytes += stream_len + obj.header_text.len() as u64;
        }
        if obj.header_text.contains("/PieceInfo") {
            metadata_bloat_bytes += 2048;
        }

        if subtype.as_deref() == Some("Image") {
            total_images += 1;
            match detect_image_encoding(&obj.header_text) {
                ImageEncoding::JpegDct => jpeg_images += 1,
                ImageEncoding::Flate | ImageEncoding::Uncompressed => flate_or_raw_images += 1,
                ImageEncoding::CcittG4 | ImageEncoding::Jbig2 => ccitt_or_jbig2_images += 1,
                _ => {}
            }
        }

        if let Some(ref bytes) = obj.stream_bytes {
            if bytes.len() >= 64
                && obj_type.as_deref() != Some("ObjStm")
                && obj_type.as_deref() != Some("XRef")
            {
                let hash = compute_stream_sha256(&obj.header_text, bytes);
                if !stream_hashes.insert(hash) {
                    duplicate_streams += 1;
                }
            }
        }
    }

    let fallback_count = doc
        .objects
        .values()
        .filter(|o| get_name_value(&o.header_text, "Type").as_deref() == Some("Page"))
        .count();

    PdfTriageReport {
        file_name: display_name.to_string(),
        file_size_bytes: doc.raw_file_size,
        pdf_version: doc.version.clone(),
        page_count: pages.len().max(fallback_count),
        object_count: doc.objects.len(),
        vector_pages,
        bw_scan_pages,
        color_scan_pages,
        hybrid_pages,
        total_images,
        jpeg_images,
        flate_or_raw_images,
        ccitt_or_jbig2_images,
        duplicate_streams_found: duplicate_streams,
        metadata_bloat_bytes,
        is_encrypted: doc.is_encrypted,
        pages,
        analysis_time_ms: parse_time_ms + start.elapsed().as_millis() as u64,
    }
}

pub fn collect_page_objects(doc: &ParsedPdfDocument) -> Vec<u32> {
    let mut out = Vec::new();
    if let Some(root_num) = doc.root_obj_num {
        if let Some(root_obj) = doc.objects.get(&root_num) {
            if let Some(pages_ref) = get_ref_value(&root_obj.header_text, "Pages") {
                let mut visited = HashSet::new();
                walk_pages_tree(pages_ref, doc, &mut visited, &mut out);
            }
        }
    }
    if out.is_empty() {
        for obj in doc.objects.values() {
            if get_name_value(&obj.header_text, "Type").as_deref() == Some("Page") {
                out.push(obj.obj_num);
            }
        }
    }
    out
}

fn walk_pages_tree(
    node_num: u32,
    doc: &ParsedPdfDocument,
    visited: &mut HashSet<u32>,
    out_pages: &mut Vec<u32>,
) {
    if !visited.insert(node_num) {
        return;
    }
    let Some(obj) = doc.objects.get(&node_num) else {
        return;
    };
    if get_name_value(&obj.header_text, "Type").as_deref() == Some("Page") {
        out_pages.push(node_num);
        return;
    }
    if let Some(kids_arr) = extract_array_text(&obj.header_text, "Kids") {
        for kid in get_all_refs(&kids_arr) {
            walk_pages_tree(kid, doc, visited, out_pages);
        }
    }
}

fn classify_page(page_index: usize, page_obj: &PdfObject, doc: &ParsedPdfDocument) -> PageTriageInfo {
    let resources = resolve_resources_text(&page_obj.header_text, doc);
    let has_fonts = resources.contains("/Font");
    let images = extract_xobject_images(&resources, doc);

    let mut bw_images = 0usize;
    let mut color_images = 0usize;
    let mut total_img_bytes = 0u64;
    let mut primary_encoding = None;
    let mut max_img_bytes = 0u64;

    for img in &images {
        let len = img.stream_bytes.as_ref().map(|b| b.len() as u64).unwrap_or(0);
        total_img_bytes += len;
        let enc = detect_image_encoding(&img.header_text);
        if len >= max_img_bytes {
            max_img_bytes = len;
            primary_encoding = Some(enc);
        }
        if is_monochrome_image_dict(img) {
            bw_images += 1;
        } else {
            color_images += 1;
        }
    }

    let has_real_text = has_fonts && page_has_text_operators(page_obj, doc);
    let track = if images.is_empty() {
        PageTrack::VectorText
    } else if has_real_text && total_img_bytes < 25_000 {
        PageTrack::VectorText
    } else if has_real_text && total_img_bytes >= 25_000 {
        PageTrack::HybridMixed
    } else if color_images > 0 {
        PageTrack::ColorScan
    } else if bw_images > 0 {
        PageTrack::BwScan
    } else {
        PageTrack::VectorText
    };

    PageTriageInfo {
        page_index,
        track,
        image_count: images.len(),
        has_fonts,
        primary_encoding,
        estimated_image_bytes: total_img_bytes,
    }
}

fn resolve_resources_text(page_dict: &str, doc: &ParsedPdfDocument) -> String {
    if let Some(res_ref) = get_ref_value(page_dict, "Resources") {
        return doc
            .objects
            .get(&res_ref)
            .map(|o| o.header_text.clone())
            .unwrap_or_default();
    }
    extract_sub_dict(page_dict, "Resources").unwrap_or_else(|| page_dict.to_string())
}

fn extract_xobject_images<'a>(resources: &str, doc: &'a ParsedPdfDocument) -> Vec<&'a PdfObject> {
    let xobj_dict = extract_sub_dict(resources, "XObject").or_else(|| {
        get_ref_value(resources, "XObject")
            .and_then(|r| doc.objects.get(&r))
            .map(|o| o.header_text.clone())
    });
    let Some(dict) = xobj_dict else {
        return Vec::new();
    };
    let mut seen = HashSet::new();
    let mut out = Vec::new();
    for id in get_all_refs(&dict) {
        if seen.insert(id) {
            if let Some(obj) = doc.objects.get(&id) {
                if get_name_value(&obj.header_text, "Subtype").as_deref() == Some("Image") {
                    out.push(obj);
                }
            }
        }
    }
    out
}

fn page_has_text_operators(page_obj: &PdfObject, doc: &ParsedPdfDocument) -> bool {
    let mut content_refs = Vec::new();
    if let Some(single) = get_ref_value(&page_obj.header_text, "Contents") {
        content_refs.push(single);
    } else if let Some(arr) = extract_array_text(&page_obj.header_text, "Contents") {
        content_refs.extend(get_all_refs(&arr));
    }

    for r in content_refs {
        let Some(cobj) = doc.objects.get(&r) else {
            continue;
        };
        let Some(raw) = cobj.stream_bytes.as_deref() else {
            continue;
        };
        let Some(decoded) = decode_stream(raw, &cobj.header_text) else {
            continue;
        };
        let text = bytes_to_latin1(&decoded);
        if text.contains("BT") && (text.contains("Tj") || text.contains("TJ")) {
            return true;
        }
    }
    false
}

pub fn is_monochrome_image_dict(img: &PdfObject) -> bool {
    let bpc = get_int_value(&img.header_text, "BitsPerComponent");
    if bpc == Some(1) || img.header_text.contains("/ImageMask true") {
        return true;
    }
    let filters = get_filters(&img.header_text);
    if filters.iter().any(|f| f == "CCITTFaxDecode" || f == "JBIG2Decode") {
        return true;
    }
    let cs = get_name_value(&img.header_text, "ColorSpace");
    if matches!(cs.as_deref(), Some("DeviceGray") | Some("DeviceRGB"))
        && (filters.is_empty() || (filters.len() == 1 && filters[0] == "FlateDecode"))
    {
        if let Some(ref bytes) = img.stream_bytes {
            if bytes.len() <= 4_000_000 {
                if let Some(decoded) = decode_stream(bytes, &img.header_text) {
                    return is_strictly_bi_tonal_sample(&decoded);
                }
            }
        }
    }
    false
}

fn is_strictly_bi_tonal_sample(pixels: &[u8]) -> bool {
    if pixels.is_empty() {
        return false;
    }
    let step = (pixels.len() / 4096).max(1);
    let mut i = 0usize;
    while i < pixels.len() {
        let v = pixels[i];
        if v != 0 && v != 255 {
            return false;
        }
        i += step;
    }
    true
}

pub fn detect_image_encoding(dict: &str) -> ImageEncoding {
    let filters = get_filters(dict);
    if filters.is_empty() {
        return ImageEncoding::Uncompressed;
    }
    for f in &filters {
        match f.as_str() {
            "DCTDecode" | "DCT" => return ImageEncoding::JpegDct,
            "CCITTFaxDecode" | "CCF" => return ImageEncoding::CcittG4,
            "JBIG2Decode" => return ImageEncoding::Jbig2,
            "JPXDecode" => return ImageEncoding::Jpeg2000,
            "FlateDecode" | "Fl" => return ImageEncoding::Flate,
            _ => {}
        }
    }
    ImageEncoding::Other
}

pub fn compute_stream_sha256(header: &str, stream: &[u8]) -> [u8; 32] {
    let cleaned = remove_key_from_dict(header, "Length");
    let normalized: String = cleaned.split_whitespace().collect::<Vec<_>>().join(" ");
    let mut hasher = Sha256::new();
    hasher.update(latin1_to_bytes(&normalized));
    hasher.update(stream);
    hasher.finalize().into()
}
