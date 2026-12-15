use crate::codecs::png_predictor::deflate_level9;
use crate::pdf::parser::{is_ws_or_delim, latin1_to_bytes, parse_ref_at, upsert_key_in_dict, PdfObject};
use std::collections::{BTreeMap, HashMap};

pub struct WriteResult {
    pub bytes: Vec<u8>,
    pub obj_stm_packed_count: usize,
}

pub fn write_pdf(
    objects: &BTreeMap<u32, PdfObject>,
    root_obj_num: u32,
    info_obj_num: Option<u32>,
    use_object_streams: bool,
) -> WriteResult {
    let mut id_map: HashMap<u32, u32> = HashMap::with_capacity(objects.len());
    for (idx, &old_num) in objects.keys().enumerate() {
        id_map.insert(old_num, (idx as u32) + 1);
    }

    let new_root = *id_map.get(&root_obj_num).unwrap_or(&1);
    let new_info = info_obj_num.and_then(|id| id_map.get(&id).copied());

    let mut remapped: Vec<PdfObject> = Vec::with_capacity(objects.len());
    for (&old_num, orig) in objects {
        let Some(&new_num) = id_map.get(&old_num) else {
            continue;
        };
        let compacted = compact_dict_whitespace(&orig.header_text);
        let rewritten = rewrite_references(&compacted, &id_map);
        let final_header = if let Some(ref st) = orig.stream_bytes {
            upsert_key_in_dict(&rewritten, "Length", &st.len().to_string())
        } else {
            rewritten
        };
        remapped.push(PdfObject {
            obj_num: new_num,
            gen_num: 0,
            header_text: final_header,
            stream_bytes: orig.stream_bytes.clone(),
            is_from_obj_stm: false,
        });
    }

    if use_object_streams && remapped.len() >= 4 {
        write_pdf15_with_objstm(&remapped, new_root, new_info)
    } else {
        WriteResult {
            bytes: write_pdf14_classic(&remapped, new_root, new_info),
            obj_stm_packed_count: 0,
        }
    }
}

fn write_pdf14_classic(objects: &[PdfObject], root_num: u32, info_num: Option<u32>) -> Vec<u8> {
    let mut out = Vec::with_capacity(65536);
    out.extend_from_slice(b"%PDF-1.4\n%\xE2\xE3\xCF\xD3\n");

    let mut offsets = vec![0usize; objects.len() + 1];
    for obj in objects {
        offsets[obj.obj_num as usize] = out.len();
        write_direct_object(&mut out, obj);
    }

    let xref_offset = out.len();
    let mut tail = String::with_capacity(objects.len() * 22 + 128);
    tail.push_str(&format!("xref\n0 {}\n", objects.len() + 1));
    tail.push_str("0000000000 65535 f \n");
    for offset in offsets.iter().skip(1) {
        tail.push_str(&format!("{:010} 00000 n \n", offset));
    }
    tail.push_str(&format!(
        "trailer\n<< /Size {} /Root {} 0 R",
        objects.len() + 1,
        root_num
    ));
    if let Some(info) = info_num {
        tail.push_str(&format!(" /Info {} 0 R", info));
    }
    tail.push_str(&format!(" >>\nstartxref\n{}\n%%EOF\n", xref_offset));
    out.extend_from_slice(&latin1_to_bytes(&tail));
    out
}

fn write_pdf15_with_objstm(
    objects: &[PdfObject],
    root_num: u32,
    info_num: Option<u32>,
) -> WriteResult {
    let mut out = Vec::with_capacity(65536);
    out.extend_from_slice(b"%PDF-1.5\n%\xE2\xE3\xCF\xD3\n");

    let mut direct_objs: Vec<&PdfObject> = Vec::new();
    let mut packable_objs: Vec<&PdfObject> = Vec::new();

    for obj in objects {
        if obj.has_stream() || obj.obj_num == root_num || Some(obj.obj_num) == info_num {
            direct_objs.push(obj);
        } else {
            packable_objs.push(obj);
        }
    }

    let total_base = objects.len() as u32;
    let chunks: Vec<&[&PdfObject]> = packable_objs.chunks(64).collect();
    let first_obj_stm = total_base + 1;
    let xref_obj_num = first_obj_stm + chunks.len() as u32;
    let total_size = (xref_obj_num + 1) as usize;

    let mut entry_type = vec![0u8; total_size];
    let mut entry_f2 = vec![0u64; total_size];
    let mut entry_f3 = vec![0u32; total_size];

    entry_type[0] = 0;
    entry_f2[0] = 0;
    entry_f3[0] = 65535;

    for obj in direct_objs {
        let idx = obj.obj_num as usize;
        entry_type[idx] = 1;
        entry_f2[idx] = out.len() as u64;
        entry_f3[idx] = 0;
        write_direct_object(&mut out, obj);
    }

    let mut packed_count = 0usize;
    for (chunk_idx, chunk) in chunks.iter().enumerate() {
        let stm_num = first_obj_stm + chunk_idx as u32;
        let mut header = String::new();
        let mut body = String::new();

        for (index_in_stm, inner) in chunk.iter().enumerate() {
            let rel_off = body.len();
            header.push_str(&format!("{} {} ", inner.obj_num, rel_off));
            body.push_str(&inner.header_text);
            body.push('\n');

            let idx = inner.obj_num as usize;
            entry_type[idx] = 2;
            entry_f2[idx] = stm_num as u64;
            entry_f3[idx] = index_in_stm as u32;
            packed_count += 1;
        }

        let header_bytes = latin1_to_bytes(&header);
        let body_bytes = latin1_to_bytes(&body);
        let mut raw_combined = Vec::with_capacity(header_bytes.len() + body_bytes.len());
        raw_combined.extend_from_slice(&header_bytes);
        raw_combined.extend_from_slice(&body_bytes);

        let compressed = deflate_level9(&raw_combined);
        let stm_dict = format!(
            "<< /Type /ObjStm /N {} /First {} /Filter /FlateDecode /Length {} >>",
            chunk.len(),
            header_bytes.len(),
            compressed.len()
        );

        let stm_idx = stm_num as usize;
        entry_type[stm_idx] = 1;
        entry_f2[stm_idx] = out.len() as u64;
        entry_f3[stm_idx] = 0;
        write_direct_object(
            &mut out,
            &PdfObject {
                obj_num: stm_num,
                gen_num: 0,
                header_text: stm_dict,
                stream_bytes: Some(compressed),
                is_from_obj_stm: false,
            },
        );
    }

    let xref_offset = out.len() as u64;
    let xref_idx = xref_obj_num as usize;
    entry_type[xref_idx] = 1;
    entry_f2[xref_idx] = xref_offset;
    entry_f3[xref_idx] = 0;

    let max_f2 = entry_f2.iter().copied().max().unwrap_or(0);
    let w2: usize = if max_f2 < 0x1_0000 {
        2
    } else if max_f2 < 0x100_0000 {
        3
    } else {
        4
    };
    let w3: usize = 2;

    let mut xref_raw = Vec::with_capacity(total_size * (1 + w2 + w3));
    for i in 0..total_size {
        xref_raw.push(entry_type[i]);
        write_be(&mut xref_raw, entry_f2[i], w2);
        write_be(&mut xref_raw, entry_f3[i] as u64, w3);
    }
    let xref_comp = deflate_level9(&xref_raw);

    let info_part = info_num
        .map(|i| format!(" /Info {} 0 R", i))
        .unwrap_or_default();
    let xref_dict = format!(
        "<< /Type /XRef /Size {} /W [1 {} {}] /Root {} 0 R{} /Filter /FlateDecode /Length {} >>",
        total_size,
        w2,
        w3,
        root_num,
        info_part,
        xref_comp.len()
    );
    write_direct_object(
        &mut out,
        &PdfObject {
            obj_num: xref_obj_num,
            gen_num: 0,
            header_text: xref_dict,
            stream_bytes: Some(xref_comp),
            is_from_obj_stm: false,
        },
    );

    out.extend_from_slice(&latin1_to_bytes(&format!("startxref\n{}\n%%EOF\n", xref_offset)));
    WriteResult {
        bytes: out,
        obj_stm_packed_count: packed_count,
    }
}

fn write_direct_object(out: &mut Vec<u8>, obj: &PdfObject) {
    out.extend_from_slice(&latin1_to_bytes(&format!("{} 0 obj\n", obj.obj_num)));
    out.extend_from_slice(&latin1_to_bytes(&obj.header_text));
    if let Some(ref stream) = obj.stream_bytes {
        out.extend_from_slice(b"\nstream\n");
        out.extend_from_slice(stream);
        out.extend_from_slice(b"\nendstream\nendobj\n");
    } else {
        out.extend_from_slice(b"\nendobj\n");
    }
}

fn write_be(out: &mut Vec<u8>, val: u64, byte_count: usize) {
    for shift in (0..byte_count).rev() {
        out.push(((val >> (shift * 8)) & 0xFF) as u8);
    }
}

pub fn rewrite_references(text: &str, id_map: &HashMap<u32, u32>) -> String {
    let bytes = text.as_bytes();
    let mut out = String::with_capacity(text.len());
    let mut i = 0usize;
    let mut paren_depth: i32 = 0;
    let mut escaped = false;

    while i < bytes.len() {
        let b = bytes[i];
        if paren_depth > 0 {
            out.push(b as char);
            if escaped {
                escaped = false;
            } else if b == b'\\' {
                escaped = true;
            } else if b == b'(' {
                paren_depth += 1;
            } else if b == b')' {
                paren_depth -= 1;
            }
            i += 1;
            continue;
        }
        if b == b'(' {
            paren_depth = 1;
            out.push('(');
            i += 1;
            continue;
        }
        if b.is_ascii_digit() {
            let prev_ok = i == 0 || is_ws_or_delim(bytes[i - 1]);
            if prev_ok {
                if let Some((old_id, next_i)) = parse_ref_at(bytes, i) {
                    if let Some(&mapped) = id_map.get(&old_id) {
                        out.push_str(&format!("{} 0 R", mapped));
                        i = next_i;
                        continue;
                    }
                }
            }
        }
        out.push(b as char);
        i += 1;
    }
    out
}

fn compact_dict_whitespace(text: &str) -> String {
    let mut out = String::with_capacity(text.len());
    let mut paren_depth: i32 = 0;
    let mut escaped = false;
    let mut last_space = false;

    for c in text.chars() {
        if paren_depth > 0 {
            out.push(c);
            if escaped {
                escaped = false;
            } else if c == '\\' {
                escaped = true;
            } else if c == '(' {
                paren_depth += 1;
            } else if c == ')' {
                paren_depth -= 1;
            }
            last_space = false;
            continue;
        }
        if c == '(' {
            paren_depth = 1;
            out.push(c);
            last_space = false;
            continue;
        }
        if matches!(c, ' ' | '\t' | '\r' | '\n') {
            if !last_space {
                out.push(' ');
                last_space = true;
            }
        } else {
            out.push(c);
            last_space = false;
        }
    }
    out.trim().to_string()
}
