use crate::codecs::ccitt_g4;
use crate::codecs::jpeg_lossless;
use crate::codecs::mrc_segmenter::{self, MrcResult, RgbImage};
use crate::codecs::png_predictor;
use crate::model::{
    CompressionConfig, CompressionMode, CompressionProgress, CompressionResult, ImageEncoding,
    PipelineStage, StageBreakdown,
};
use crate::pdf::parser::{
    self, extract_sub_dict, get_all_refs, get_filters, get_int_value, get_name_value,
    get_ref_value, inflate_flate, remove_key_from_dict, upsert_key_in_dict, PdfObject,
};
use crate::pdf::triage::{self, compute_stream_sha256, detect_image_encoding};
use crate::pdf::writer::{self, rewrite_references};
use rayon::prelude::*;
use std::collections::{BTreeMap, HashMap, HashSet, VecDeque};
use std::fs;
use std::path::Path;
use std::sync::atomic::{AtomicU32, AtomicU64, AtomicUsize, Ordering};
use std::sync::Mutex;
use std::time::Instant;

pub const ENGINE_NAME: &str = "PdfForge Rust Native Core";
pub const ENGINE_VERSION: &str = "1.0.0-rust-rayon";

pub fn compress_pdf<F>(
    input_path: &Path,
    display_name: &str,
    output_path: &Path,
    config: &CompressionConfig,
    on_progress: F,
) -> Result<CompressionResult, String>
where
    F: Fn(CompressionProgress) + Send + Sync,
{
    let start = Instant::now();
    let threads = if config.mode == CompressionMode::MrcVisuallyLossless {
        config.max_threads.clamp(1, 2)
    } else {
        config.max_threads.clamp(1, 4)
    };
    let pool = rayon::ThreadPoolBuilder::new()
        .num_threads(threads)
        .build()
        .map_err(|e| format!("Failed to build Rayon thread pool: {}", e))?;

    let report = |stage: PipelineStage,
                  fraction: f32,
                  detail: String,
                  done: usize,
                  total: usize| {
        on_progress(CompressionProgress {
            stage,
            progress_fraction: fraction.clamp(0.0, 1.0),
            current_detail: detail,
            objects_processed: done,
            total_objects: total,
            active_threads: threads,
            elapsed_ms: start.elapsed().as_millis() as u64,
        });
    };

    // --- STAGE 1: Parse & Triage ---
    report(
        PipelineStage::Triage,
        0.06,
        "Parsing binary PDF structure & XRef streams (Rust)...".to_string(),
        0,
        0,
    );
    let doc = parser::parse_file(input_path)?;
    if doc.is_encrypted {
        return Err(
            "Encrypted or password-protected PDFs cannot be losslessly rewritten without decryption."
                .to_string(),
        );
    }
    let root_num = doc
        .root_obj_num
        .ok_or_else(|| "Invalid PDF: Missing /Root Catalog object.".to_string())?;

    let triage = triage::analyze_document(&doc, display_name, start.elapsed().as_millis() as u64);
    report(
        PipelineStage::Triage,
        0.15,
        format!(
            "Routed {} pages ({} vector, {} B&W, {} color)",
            triage.page_count, triage.vector_pages, triage.bw_scan_pages, triage.color_scan_pages
        ),
        0,
        doc.objects.len(),
    );

    // Clone working object table, dropping old /ObjStm and /XRef wrappers
    let mut working: BTreeMap<u32, PdfObject> = BTreeMap::new();
    for (&id, obj) in &doc.objects {
        let obj_type = get_name_value(&obj.header_text, "Type");
        if matches!(obj_type.as_deref(), Some("ObjStm") | Some("XRef")) {
            continue;
        }
        working.insert(id, obj.clone());
    }

    let next_obj_id = AtomicU32::new(working.keys().copied().max().unwrap_or(0) + 1);
    let info_num = if config.strip_metadata {
        None
    } else {
        doc.info_obj_num
    };

    // --- STAGE 2: Track A — Vector / Structural Optimization (100% Lossless) ---
    report(
        PipelineStage::TrackAVector,
        0.24,
        "Stripping metadata bloat, garbage collecting & deduplicating streams...".to_string(),
        0,
        working.len(),
    );

    let mut metadata_stripped_bytes = 0u64;
    if config.strip_metadata || config.strip_thumbnails {
        let stream_sizes: HashMap<u32, u64> = working
            .iter()
            .map(|(&id, o)| (id, o.stream_bytes.as_ref().map(|b| b.len() as u64).unwrap_or(0)))
            .collect();

        for obj in working.values_mut() {
            let orig_len = obj.header_text.len();
            if config.strip_metadata {
                if let Some(meta_ref) = get_ref_value(&obj.header_text, "Metadata") {
                    metadata_stripped_bytes += stream_sizes.get(&meta_ref).copied().unwrap_or(0);
                    obj.header_text = remove_key_from_dict(&obj.header_text, "Metadata");
                }
                if obj.header_text.contains("/PieceInfo") {
                    if let Some(pi_ref) = get_ref_value(&obj.header_text, "PieceInfo") {
                        metadata_stripped_bytes += stream_sizes.get(&pi_ref).copied().unwrap_or(0);
                    }
                    obj.header_text = remove_key_from_dict(&obj.header_text, "PieceInfo");
                }
            }
            if config.strip_thumbnails && obj.header_text.contains("/Thumb") {
                if let Some(thumb_ref) = get_ref_value(&obj.header_text, "Thumb") {
                    metadata_stripped_bytes += stream_sizes.get(&thumb_ref).copied().unwrap_or(0);
                }
                obj.header_text = remove_key_from_dict(&obj.header_text, "Thumb");
            }
            if orig_len > obj.header_text.len() {
                metadata_stripped_bytes += (orig_len - obj.header_text.len()) as u64;
            }
        }
        if config.strip_metadata {
            if let Some(orig_info) = doc.info_obj_num {
                if let Some(info_obj) = working.get(&orig_info) {
                    metadata_stripped_bytes += info_obj.header_text.len() as u64;
                }
            }
        }
    }

    // Reachability Garbage Collection from /Root (+ /Info if preserved)
    let mut gc_roots = vec![root_num];
    if let Some(i) = info_num {
        gc_roots.push(i);
    }
    let reachable = collect_reachable_objects(&working, &gc_roots);
    let orphaned_count = working.len().saturating_sub(reachable.len());
    working.retain(|id, _| reachable.contains(id));

    // SHA-256 Stream Deduplication
    let mut dedupe_count = 0usize;
    let mut dedupe_bytes = 0u64;
    if config.deduplicate_objects {
        let mut hash_to_canonical: HashMap<[u8; 32], u32> = HashMap::with_capacity(working.len());
        let mut redirect_map: HashMap<u32, u32> = HashMap::new();

        for (&id, obj) in &working {
            if id == root_num || Some(id) == info_num {
                continue;
            }
            let obj_type = get_name_value(&obj.header_text, "Type");
            if matches!(
                obj_type.as_deref(),
                Some("Page") | Some("Pages") | Some("Catalog")
            ) {
                continue;
            }
            let Some(ref stream) = obj.stream_bytes else {
                continue;
            };
            if stream.len() < 32 {
                continue;
            }
            let key = compute_stream_sha256(&obj.header_text, stream);
            if let Some(&existing) = hash_to_canonical.get(&key) {
                redirect_map.insert(id, existing);
                dedupe_count += 1;
                dedupe_bytes += stream.len() as u64 + obj.header_text.len() as u64;
            } else {
                hash_to_canonical.insert(key, id);
            }
        }

        if !redirect_map.is_empty() {
            let mut full_map: HashMap<u32, u32> = HashMap::with_capacity(working.len());
            for &id in working.keys() {
                full_map.insert(id, *redirect_map.get(&id).unwrap_or(&id));
            }
            for id in redirect_map.keys() {
                working.remove(id);
            }
            for obj in working.values_mut() {
                obj.header_text = rewrite_references(&obj.header_text, &full_map);
            }
        }
    }

    // Parallel Level-9 Flate optimization for non-image streams
    let non_image_ids: Vec<u32> = working
        .values()
        .filter(|o| o.has_stream() && get_name_value(&o.header_text, "Subtype").as_deref() != Some("Image"))
        .map(|o| o.obj_num)
        .collect();

    let mut non_image_objs: Vec<PdfObject> = non_image_ids
        .iter()
        .filter_map(|id| working.remove(id))
        .collect();

    let vector_saved = AtomicU64::new(0);
    pool.install(|| {
        non_image_objs.par_iter_mut().for_each(|obj| {
            let saved = optimize_general_stream_lossless(obj);
            if saved > 0 {
                vector_saved.fetch_add(saved, Ordering::Relaxed);
            }
        });
    });
    for obj in non_image_objs {
        working.insert(obj.obj_num, obj);
    }

    // Partition Image XObjects for Stage 3 (B&W) and Stage 4 (Color / MRC)
    let all_image_ids: Vec<u32> = working
        .values()
        .filter(|o| o.has_stream() && get_name_value(&o.header_text, "Subtype").as_deref() == Some("Image"))
        .map(|o| o.obj_num)
        .collect();
    let total_images = all_image_ids.len();

    let mut bw_candidates: Vec<PdfObject> = Vec::new();
    let mut color_candidates: Vec<PdfObject> = Vec::new();

    for id in all_image_ids {
        if let Some(img) = working.remove(&id) {
            if is_bw_track_candidate(&img, config) {
                bw_candidates.push(img);
            } else {
                color_candidates.push(img);
            }
        }
    }

    let processed_images = AtomicUsize::new(0);
    let bw_count = AtomicUsize::new(0);
    let bw_saved = AtomicU64::new(0);
    let ccitt_wins = AtomicUsize::new(0);
    let flate_pred_wins = AtomicUsize::new(0);

    // --- STAGE 3: Track B — B&W / Monochrome Scan Optimization (100% Zero-Loss) ---
    report(
        PipelineStage::TrackBBwScan,
        0.48,
        "Optimizing monochrome scans (1-bit packing + CCITT G4 / PNG Predictor race)...".to_string(),
        0,
        total_images,
    );

    pool.install(|| {
        bw_candidates.par_iter_mut().for_each(|img_obj| {
            if let Some((saved, used_ccitt)) = optimize_bw_image_lossless(img_obj) {
                bw_count.fetch_add(1, Ordering::Relaxed);
                bw_saved.fetch_add(saved, Ordering::Relaxed);
                if used_ccitt {
                    ccitt_wins.fetch_add(1, Ordering::Relaxed);
                } else {
                    flate_pred_wins.fetch_add(1, Ordering::Relaxed);
                }
            }
            let done = processed_images.fetch_add(1, Ordering::Relaxed) + 1;
            let frac = 0.48 + 0.20 * (done as f32 / total_images.max(1) as f32);
            report(
                PipelineStage::TrackBBwScan,
                frac,
                format!("Track B: Compressed {} / {} images (100% lossless)", done, total_images),
                done,
                total_images,
            );
        });
    });

    for obj in bw_candidates {
        working.insert(obj.obj_num, obj);
    }

    // --- STAGE 4: Track C — Color / Grayscale / 3-Layer MRC ---
    let stage4_label = if config.mode == CompressionMode::MrcVisuallyLossless {
        "Track C2: Running native Rust 3-layer MRC segmentation on color scans..."
    } else {
        "Track C1: Lossless JPEG marker strip & PNG Predictor optimization..."
    };
    report(
        PipelineStage::TrackCColorMrc,
        0.70,
        stage4_label.to_string(),
        processed_images.load(Ordering::Relaxed),
        total_images,
    );

    let color_count = AtomicUsize::new(0);
    let color_saved = AtomicU64::new(0);
    let jpeg_meta_stripped = AtomicU64::new(0);
    let mrc_pages_count = AtomicUsize::new(0);
    let extra_objects: Mutex<Vec<PdfObject>> = Mutex::new(Vec::new());

    pool.install(|| {
        color_candidates.par_iter_mut().for_each(|img_obj| {
            if let Some(outcome) = optimize_color_image(
                img_obj,
                config,
                &|| next_obj_id.fetch_add(1, Ordering::Relaxed),
                &|extra| {
                    if let Ok(mut guard) = extra_objects.lock() {
                        guard.push(extra);
                    }
                },
            ) {
                color_count.fetch_add(1, Ordering::Relaxed);
                color_saved.fetch_add(outcome.saved_bytes, Ordering::Relaxed);
                jpeg_meta_stripped.fetch_add(outcome.jpeg_metadata_stripped, Ordering::Relaxed);
                if outcome.used_mrc {
                    mrc_pages_count.fetch_add(1, Ordering::Relaxed);
                }
            }
            let done = processed_images.fetch_add(1, Ordering::Relaxed) + 1;
            let frac = 0.70 + 0.18 * (done as f32 / total_images.max(1) as f32);
            report(
                PipelineStage::TrackCColorMrc,
                frac,
                format!("Track C: Processed {} / {} images", done, total_images),
                done,
                total_images,
            );
        });
    });

    for obj in color_candidates {
        working.insert(obj.obj_num, obj);
    }
    if let Ok(extras) = extra_objects.into_inner() {
        for extra in extras {
            working.insert(extra.obj_num, extra);
        }
    }

    // --- STAGE 5: Finalize & Pack Object Streams (/ObjStm + /XRef) ---
    report(
        PipelineStage::FinalizeObjstm,
        0.91,
        "Packing PDF 1.5 Object Streams & binary XRef table...".to_string(),
        working.len(),
        working.len(),
    );

    let write_res = writer::write_pdf(&working, root_num, info_num, config.use_object_streams);
    let original_bytes = doc.raw_file_size;

    if let Some(parent) = output_path.parent() {
        let _ = fs::create_dir_all(parent);
    }

    let (final_compressed_bytes, already_optimal) =
        if (write_res.bytes.len() as u64) < original_bytes {
            fs::write(output_path, &write_res.bytes)
                .map_err(|e| format!("Failed to write compressed PDF: {}", e))?;
            (write_res.bytes.len() as u64, false)
        } else {
            fs::copy(input_path, output_path)
                .map_err(|e| format!("Failed to copy original PDF: {}", e))?;
            (original_bytes, true)
        };

    let elapsed_ms = (start.elapsed().as_millis() as u64).max(1);
    report(
        PipelineStage::Complete,
        1.0,
        "Optimization complete (Rust Native Core)".to_string(),
        working.len(),
        working.len(),
    );

    let mrc_total = mrc_pages_count.load(Ordering::Relaxed);

    Ok(CompressionResult {
        source_file_name: display_name.to_string(),
        original_bytes,
        compressed_bytes: final_compressed_bytes,
        mode: config.mode,
        page_count: triage.page_count,
        elapsed_ms,
        threads_used: threads,
        verified_lossless: mrc_total == 0,
        already_optimal,
        triage,
        breakdown: StageBreakdown {
            vector_streams_saved_bytes: vector_saved.load(Ordering::Relaxed),
            deduplicated_objects_count: dedupe_count,
            deduplicated_bytes_saved: dedupe_bytes,
            metadata_bytes_stripped: metadata_stripped_bytes,
            bw_images_optimized_count: bw_count.load(Ordering::Relaxed),
            bw_bytes_saved: bw_saved.load(Ordering::Relaxed),
            ccitt_g4_wins: ccitt_wins.load(Ordering::Relaxed),
            flate_predictor_wins: flate_pred_wins.load(Ordering::Relaxed),
            jpeg_metadata_bytes_stripped: jpeg_meta_stripped.load(Ordering::Relaxed),
            color_images_optimized_count: color_count.load(Ordering::Relaxed),
            color_or_mrc_bytes_saved: color_saved.load(Ordering::Relaxed),
            mrc_pages_segmented: mrc_total,
            obj_stm_packed_objects: if already_optimal {
                0
            } else {
                write_res.obj_stm_packed_count
            },
            orphaned_objects_dropped: orphaned_count,
        },
    })
}

fn optimize_general_stream_lossless(obj: &mut PdfObject) -> u64 {
    let Some(raw) = obj.stream_bytes.as_deref() else {
        return 0;
    };
    if obj.header_text.contains("/DecodeParms") {
        return 0;
    }
    let filters = get_filters(&obj.header_text);
    if !filters.is_empty()
        && !(filters.len() == 1
            && matches!(
                filters[0].as_str(),
                "FlateDecode" | "ASCIIHexDecode" | "ASCII85Decode"
            ))
    {
        return 0;
    }
    let decoded = if filters.is_empty() {
        raw.to_vec()
    } else {
        match parser::decode_stream(raw, &obj.header_text) {
            Some(d) => d,
            None => return 0,
        }
    };
    if decoded.is_empty() {
        return 0;
    }

    let recomp = png_predictor::deflate_level9(&decoded);
    if recomp.len() < raw.len() {
        let saved = (raw.len() - recomp.len()) as u64;
        obj.header_text = upsert_key_in_dict(&obj.header_text, "Filter", "/FlateDecode");
        obj.header_text =
            upsert_key_in_dict(&obj.header_text, "Length", &recomp.len().to_string());
        obj.stream_bytes = Some(recomp);
        return saved;
    }
    0
}

fn is_bw_track_candidate(img: &PdfObject, config: &CompressionConfig) -> bool {
    let enc = detect_image_encoding(&img.header_text);
    if matches!(
        enc,
        ImageEncoding::JpegDct | ImageEncoding::Jpeg2000 | ImageEncoding::Jbig2
    ) {
        return false;
    }
    let bpc = get_int_value(&img.header_text, "BitsPerComponent").unwrap_or(8);
    if bpc == 1 {
        return true;
    }
    if !config.promote_bi_tonal_to_1bit {
        return false;
    }
    let cs = get_name_value(&img.header_text, "ColorSpace");
    matches!(cs.as_deref(), Some("DeviceGray") | Some("DeviceRGB"))
}

fn optimize_bw_image_lossless(img: &mut PdfObject) -> Option<(u64, bool)> {
    let orig_len = img.stream_bytes.as_ref()?.len();
    let width = usize::try_from(get_int_value(&img.header_text, "Width")?).ok()?;
    let height = usize::try_from(get_int_value(&img.header_text, "Height")?).ok()?;
    let bpc = usize::try_from(get_int_value(&img.header_text, "BitsPerComponent").unwrap_or(8)).ok()?;
    let cs = get_name_value(&img.header_text, "ColorSpace").unwrap_or_else(|| "DeviceGray".to_string());
    let is_image_mask = img.header_text.contains("/ImageMask true");

    if img.header_text.contains("/Decode ")
        || img.header_text.contains("/Decode[")
        || img.header_text.contains("/SMask")
        || img.header_text.contains("/Mask")
    {
        return None;
    }

    let raw_pixels = decode_raw_image_pixels(img, width, height, &cs, bpc)?;
    let packed_1bit = match (bpc, cs.as_str()) {
        (1, _) => raw_pixels,
        (8, "DeviceGray") => try_pack_grayscale_to_1bit(&raw_pixels, width, height)?,
        (8, "DeviceRGB") => try_pack_rgb_to_1bit(&raw_pixels, width, height)?,
        _ => return None,
    };

    let ccitt_bytes = ccitt_g4::encode_packed_1bit(&packed_1bit, width, height, false);
    let flate_pred = png_predictor::encode_with_optimal_predictor(&packed_1bit, width, height, 1, 1);

    let use_ccitt = ccitt_bytes.len() <= flate_pred.len();
    let best = if use_ccitt { ccitt_bytes } else { flate_pred };
    if best.len() >= orig_len {
        return None;
    }

    let saved = (orig_len - best.len()) as u64;
    let mut dict = remove_key_from_dict(&img.header_text, "DecodeParms");
    dict = upsert_key_in_dict(&dict, "BitsPerComponent", "1");
    if !is_image_mask {
        dict = upsert_key_in_dict(&dict, "ColorSpace", "/DeviceGray");
    }
    if use_ccitt {
        dict = upsert_key_in_dict(&dict, "Filter", "/CCITTFaxDecode");
        dict = upsert_key_in_dict(
            &dict,
            "DecodeParms",
            &format!(
                "<< /K -1 /Columns {} /Rows {} /BlackIs1 false /EndOfBlock true >>",
                width, height
            ),
        );
    } else {
        dict = upsert_key_in_dict(&dict, "Filter", "/FlateDecode");
        dict = upsert_key_in_dict(
            &dict,
            "DecodeParms",
            &format!(
                "<< /Predictor 15 /Colors 1 /BitsPerComponent 1 /Columns {} >>",
                width
            ),
        );
    }
    dict = upsert_key_in_dict(&dict, "Length", &best.len().to_string());
    img.header_text = dict;
    img.stream_bytes = Some(best);

    Some((saved, use_ccitt))
}

struct ColorOutcome {
    saved_bytes: u64,
    jpeg_metadata_stripped: u64,
    used_mrc: bool,
}

fn optimize_color_image(
    img: &mut PdfObject,
    config: &CompressionConfig,
    allocate_id: &dyn Fn() -> u32,
    emit_extra: &dyn Fn(PdfObject),
) -> Option<ColorOutcome> {
    let orig_bytes = img.stream_bytes.as_deref()?;
    let orig_len = orig_bytes.len();
    let enc = detect_image_encoding(&img.header_text);
    let width = usize::try_from(get_int_value(&img.header_text, "Width")?).ok()?;
    let height = usize::try_from(get_int_value(&img.header_text, "Height")?).ok()?;
    let cs = get_name_value(&img.header_text, "ColorSpace").unwrap_or_default();
    let bpc = usize::try_from(get_int_value(&img.header_text, "BitsPerComponent").unwrap_or(8)).ok()?;

    // Sub-Track C2: 3-Layer MRC Visually Lossless (Layers 4, 5 & 6)
    if config.mode == CompressionMode::MrcVisuallyLossless
        && width >= 200
        && height >= 200
        && !img.header_text.contains("/SMask")
        && !img.header_text.contains("/Mask")
        && !img.header_text.contains("/ImageMask true")
        && !img.header_text.contains("/Decode ")
        && !img.header_text.contains("/Decode[")
    {
        if let Some(rgb_img) = decode_color_image_to_rgb(img, enc, width, height, &cs, bpc) {
            if let Some(mrc) = mrc_segmenter::segment_rgb_image(
                &rgb_img,
                config.mrc_background_quality,
                config.mrc_background_downsample,
            ) {
                if mrc.total_encoded_bytes + 400 < orig_len {
                    let saved = rewrite_image_as_mrc_form_xobject(img, &mrc, allocate_id, emit_extra);
                    if saved > 0 {
                        return Some(ColorOutcome {
                            saved_bytes: saved,
                            jpeg_metadata_stripped: 0,
                            used_mrc: true,
                        });
                    }
                }
            }
        }
    }

    // Sub-Track C1: 100% Mathematical Zero-Loss JPEG Marker Strip
    if enc == ImageEncoding::JpegDct && config.lossless_jpeg_strip {
        let stripped = jpeg_lossless::strip_metadata_lossless(orig_bytes);
        if stripped.len() < orig_len {
            let saved = (orig_len - stripped.len()) as u64;
            img.header_text =
                upsert_key_in_dict(&img.header_text, "Length", &stripped.len().to_string());
            img.stream_bytes = Some(stripped);
            return Some(ColorOutcome {
                saved_bytes: saved,
                jpeg_metadata_stripped: saved,
                used_mrc: false,
            });
        }
        return None;
    }

    // Uncompressed / Flate Color or Grayscale -> Lossless Gray promotion + Predictor 15 + Flate L9
    if matches!(enc, ImageEncoding::Flate | ImageEncoding::Uncompressed)
        && bpc == 8
        && matches!(cs.as_str(), "DeviceRGB" | "DeviceGray")
        && !img.header_text.contains("/Decode ")
    {
        let raw_pixels = decode_raw_image_pixels(img, width, height, &cs, bpc)?;
        let (target_pixels, target_colors, target_cs) = if cs == "DeviceRGB" {
            if let Some(gray) = try_convert_rgb_to_lossless_gray(&raw_pixels, width, height) {
                (gray, 1usize, "DeviceGray")
            } else {
                (raw_pixels, 3usize, "DeviceRGB")
            }
        } else {
            (raw_pixels, 1usize, "DeviceGray")
        };

        let pred_flate = png_predictor::encode_with_optimal_predictor(
            &target_pixels,
            width,
            height,
            target_colors,
            8,
        );
        let plain_flate = png_predictor::deflate_level9(&target_pixels);
        let use_predictor = pred_flate.len() < plain_flate.len();
        let best = if use_predictor { pred_flate } else { plain_flate };

        if best.len() < orig_len {
            let saved = (orig_len - best.len()) as u64;
            let mut dict = remove_key_from_dict(&img.header_text, "DecodeParms");
            dict = upsert_key_in_dict(&dict, "ColorSpace", &format!("/{}", target_cs));
            dict = upsert_key_in_dict(&dict, "Filter", "/FlateDecode");
            if use_predictor {
                dict = upsert_key_in_dict(
                    &dict,
                    "DecodeParms",
                    &format!(
                        "<< /Predictor 15 /Colors {} /BitsPerComponent 8 /Columns {} >>",
                        target_colors, width
                    ),
                );
            }
            dict = upsert_key_in_dict(&dict, "Length", &best.len().to_string());
            img.header_text = dict;
            img.stream_bytes = Some(best);
            return Some(ColorOutcome {
                saved_bytes: saved,
                jpeg_metadata_stripped: 0,
                used_mrc: false,
            });
        }
    }

    None
}

fn rewrite_image_as_mrc_form_xobject(
    target: &mut PdfObject,
    mrc: &MrcResult,
    allocate_id: &dyn Fn() -> u32,
    emit_extra: &dyn Fn(PdfObject),
) -> u64 {
    let Some(orig_len) = target.stream_bytes.as_ref().map(|b| b.len() as u64) else {
        return 0;
    };

    let bg_id = allocate_id();
    let mask_id = allocate_id();
    let fg_id = allocate_id();

    let bg_obj = PdfObject {
        obj_num: bg_id,
        gen_num: 0,
        header_text: format!(
            "<< /Type /XObject /Subtype /Image /Width {} /Height {} /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length {} >>",
            mrc.bg_width,
            mrc.bg_height,
            mrc.bg_jpeg.len()
        ),
        stream_bytes: Some(mrc.bg_jpeg.clone()),
        is_from_obj_stm: false,
    };

    let mask_header = if mrc.fg_mask_uses_ccitt {
        format!(
            "<< /Type /XObject /Subtype /Image /ImageMask true /Width {} /Height {} /BitsPerComponent 1 /Filter /CCITTFaxDecode /DecodeParms << /K -1 /Columns {} /Rows {} /BlackIs1 false /EndOfBlock true >> /Length {} >>",
            mrc.width,
            mrc.height,
            mrc.width,
            mrc.height,
            mrc.fg_mask_bytes.len()
        )
    } else {
        format!(
            "<< /Type /XObject /Subtype /Image /ImageMask true /Width {} /Height {} /BitsPerComponent 1 /Filter /FlateDecode /DecodeParms << /Predictor 15 /Colors 1 /BitsPerComponent 1 /Columns {} >> /Length {} >>",
            mrc.width,
            mrc.height,
            mrc.width,
            mrc.fg_mask_bytes.len()
        )
    };
    let mask_obj = PdfObject {
        obj_num: mask_id,
        gen_num: 0,
        header_text: mask_header,
        stream_bytes: Some(mrc.fg_mask_bytes.clone()),
        is_from_obj_stm: false,
    };

    let fg_obj = PdfObject {
        obj_num: fg_id,
        gen_num: 0,
        header_text: format!(
            "<< /Type /XObject /Subtype /Image /Width {} /Height {} /ColorSpace /DeviceRGB /BitsPerComponent 8 /Mask {} 0 R /Filter /DCTDecode /Length {} >>",
            mrc.fg_color_width,
            mrc.fg_color_height,
            mask_id,
            mrc.fg_color_jpeg.len()
        ),
        stream_bytes: Some(mrc.fg_color_jpeg.clone()),
        is_from_obj_stm: false,
    };

    emit_extra(bg_obj);
    emit_extra(mask_obj);
    emit_extra(fg_obj);

    let form_raw = b"q 1 0 0 1 0 0 cm /Bg Do Q\nq 1 0 0 1 0 0 cm /Fg Do Q\n";
    let form_comp = png_predictor::deflate_level9(form_raw);
    let new_total = (mrc.bg_jpeg.len()
        + mrc.fg_mask_bytes.len()
        + mrc.fg_color_jpeg.len()
        + form_comp.len()) as u64;

    target.header_text = format!(
        "<< /Type /XObject /Subtype /Form /FormType 1 /BBox [0 0 1 1] /Resources << /XObject << /Bg {} 0 R /Fg {} 0 R >> >> /Filter /FlateDecode /Length {} >>",
        bg_id,
        fg_id,
        form_comp.len()
    );
    target.stream_bytes = Some(form_comp);

    orig_len.saturating_sub(new_total)
}

fn decode_color_image_to_rgb(
    img: &PdfObject,
    enc: ImageEncoding,
    width: usize,
    height: usize,
    cs: &str,
    bpc: usize,
) -> Option<RgbImage> {
    let bytes = img.stream_bytes.as_deref()?;
    if enc == ImageEncoding::JpegDct {
        return mrc_segmenter::decode_jpeg_to_rgb(bytes);
    }
    if matches!(enc, ImageEncoding::Flate | ImageEncoding::Uncompressed) && bpc == 8 && cs == "DeviceRGB" {
        let raw = decode_raw_image_pixels(img, width, height, cs, bpc)?;
        if raw.len() >= width * height * 3 {
            return Some(RgbImage {
                width,
                height,
                rgb: raw,
            });
        }
    }
    None
}

fn decode_raw_image_pixels(
    img: &PdfObject,
    width: usize,
    height: usize,
    cs: &str,
    bpc: usize,
) -> Option<Vec<u8>> {
    let bytes = img.stream_bytes.as_deref()?;
    let filters = get_filters(&img.header_text);
    let decoded = if filters.is_empty() {
        bytes.to_vec()
    } else if filters.len() == 1 && filters[0] == "FlateDecode" {
        inflate_flate(bytes)?
    } else {
        return None;
    };

    if let Some(parms) = extract_sub_dict(&img.header_text, "DecodeParms") {
        let predictor = get_int_value(&parms, "Predictor").unwrap_or(1);
        if (10..=15).contains(&predictor) {
            let colors = get_int_value(&parms, "Colors")
                .and_then(|v| usize::try_from(v).ok())
                .unwrap_or_else(|| if cs == "DeviceRGB" { 3 } else { 1 });
            let cols = get_int_value(&parms, "Columns")
                .and_then(|v| usize::try_from(v).ok())
                .unwrap_or(width);
            return png_predictor::decode_png_predictor(&decoded, cols, height, colors, bpc);
        } else if predictor != 1 {
            return None;
        }
    }
    Some(decoded)
}

fn try_pack_grayscale_to_1bit(raw: &[u8], width: usize, height: usize) -> Option<Vec<u8>> {
    if raw.len() < width * height {
        return None;
    }
    let stride = (width + 7) >> 3;
    let mut packed = vec![0u8; stride * height];
    for y in 0..height {
        let src_row = y * width;
        let dst_row = y * stride;
        for x in 0..width {
            let v = raw[src_row + x];
            if v != 0 && v != 255 {
                return None;
            }
            if v == 255 {
                packed[dst_row + (x >> 3)] |= 1u8 << (7 - (x & 7));
            }
        }
    }
    Some(packed)
}

fn try_pack_rgb_to_1bit(raw: &[u8], width: usize, height: usize) -> Option<Vec<u8>> {
    if raw.len() < width * height * 3 {
        return None;
    }
    let stride = (width + 7) >> 3;
    let mut packed = vec![0u8; stride * height];
    let mut p = 0usize;
    for y in 0..height {
        let dst_row = y * stride;
        for x in 0..width {
            let r = raw[p];
            let g = raw[p + 1];
            let b = raw[p + 2];
            p += 3;
            if r != g || g != b || (r != 0 && r != 255) {
                return None;
            }
            if r == 255 {
                packed[dst_row + (x >> 3)] |= 1u8 << (7 - (x & 7));
            }
        }
    }
    Some(packed)
}

fn try_convert_rgb_to_lossless_gray(raw: &[u8], width: usize, height: usize) -> Option<Vec<u8>> {
    if raw.len() < width * height * 3 {
        return None;
    }
    let mut gray = Vec::with_capacity(width * height);
    for px in raw[..width * height * 3].chunks_exact(3) {
        if px[0] != px[1] || px[1] != px[2] {
            return None;
        }
        gray.push(px[0]);
    }
    Some(gray)
}

fn collect_reachable_objects(objects: &BTreeMap<u32, PdfObject>, roots: &[u32]) -> HashSet<u32> {
    let mut visited = HashSet::with_capacity(objects.len());
    let mut queue = VecDeque::new();
    for &r in roots {
        if objects.contains_key(&r) && visited.insert(r) {
            queue.push_back(r);
        }
    }
    while let Some(cur) = queue.pop_front() {
        let Some(obj) = objects.get(&cur) else {
            continue;
        };
        for r in get_all_refs(&obj.header_text) {
            if objects.contains_key(&r) && visited.insert(r) {
                queue.push_back(r);
            }
        }
    }
    visited
}
