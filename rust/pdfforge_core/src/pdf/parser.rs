use flate2::read::{DeflateDecoder, ZlibDecoder};
use std::collections::BTreeMap;
use std::fs;
use std::io::Read;
use std::path::Path;

#[derive(Debug, Clone)]
pub struct PdfObject {
    pub obj_num: u32,
    pub gen_num: u16,
    pub header_text: String,
    pub stream_bytes: Option<Vec<u8>>,
    pub is_from_obj_stm: bool,
}

impl PdfObject {
    pub fn has_stream(&self) -> bool {
        self.stream_bytes.is_some()
    }
}

#[derive(Debug, Clone)]
pub struct ParsedPdfDocument {
    pub version: String,
    pub objects: BTreeMap<u32, PdfObject>,
    pub root_obj_num: Option<u32>,
    pub info_obj_num: Option<u32>,
    pub is_encrypted: bool,
    pub raw_file_size: u64,
}

/// Converts raw bytes to a Latin-1 (ISO-8859-1) 1:1 Rust String without lossy replacement.
#[inline]
pub fn bytes_to_latin1(bytes: &[u8]) -> String {
    bytes.iter().map(|&b| b as char).collect()
}

/// Converts a Latin-1 String back to raw ISO-8859-1 bytes.
#[inline]
pub fn latin1_to_bytes(s: &str) -> Vec<u8> {
    s.chars().map(|c| (c as u32 & 0xFF) as u8).collect()
}

pub fn parse_file(path: &Path) -> Result<ParsedPdfDocument, String> {
    let raw = fs::read(path).map_err(|e| format!("Failed to read PDF file: {}", e))?;
    Ok(parse_bytes(&raw))
}

pub fn parse_bytes(raw: &[u8]) -> ParsedPdfDocument {
    let version = detect_version(raw);
    let mut objects: BTreeMap<u32, PdfObject> = BTreeMap::new();

    let mut pos = 0usize;
    let len = raw.len();
    while pos < len {
        let Some((obj_num, gen_num, body_start)) = find_next_obj_header(raw, pos) else {
            break;
        };
        if let Some((obj, next_pos)) = parse_object_body(raw, body_start, obj_num, gen_num) {
            objects.insert(obj_num, obj);
            pos = next_pos;
        } else {
            pos = body_start + 1;
        }
    }

    // Extract PDF 1.5+ /ObjStm compressed objects
    let obj_stms: Vec<PdfObject> = objects
        .values()
        .filter(|o| o.has_stream() && get_name_value(&o.header_text, "Type").as_deref() == Some("ObjStm"))
        .cloned()
        .collect();

    for stm in &obj_stms {
        extract_object_stream(stm, &mut objects);
    }

    let (root_obj_num, info_obj_num, is_encrypted) = find_trailer_metadata(raw, &objects);

    ParsedPdfDocument {
        version,
        objects,
        root_obj_num,
        info_obj_num,
        is_encrypted,
        raw_file_size: raw.len() as u64,
    }
}

fn detect_version(raw: &[u8]) -> String {
    let head = bytes_to_latin1(&raw[..raw.len().min(32)]);
    if let Some(idx) = head.find("%PDF-") {
        let rest = &head[idx + 5..];
        let ver: String = rest
            .chars()
            .take_while(|c| c.is_ascii_digit() || *c == '.')
            .collect();
        if !ver.is_empty() {
            return ver;
        }
    }
    "1.4".to_string()
}

fn find_next_obj_header(raw: &[u8], start: usize) -> Option<(u32, u16, usize)> {
    let len = raw.len();
    if len < 6 {
        return None;
    }
    let mut i = start;
    while i + 5 < len {
        if raw[i] == b'o' && raw[i + 1] == b'b' && raw[i + 2] == b'j' {
            let after = if i + 3 < len { raw[i + 3] } else { b' ' };
            let before = if i > 0 { raw[i - 1] } else { 0 };
            if is_ws_or_delim(after) && is_ws(before) {
                if let Some((obj_num, gen_num)) = parse_numbers_before_obj(raw, i) {
                    let mut body_start = i + 3;
                    while body_start < len && is_ws(raw[body_start]) {
                        body_start += 1;
                    }
                    return Some((obj_num, gen_num, body_start));
                }
            }
        }
        i += 1;
    }
    None
}

fn parse_numbers_before_obj(raw: &[u8], obj_pos: usize) -> Option<(u32, u16)> {
    let mut p = obj_pos as isize - 1;
    while p >= 0 && is_ws(raw[p as usize]) {
        p -= 1;
    }
    let gen_end = (p + 1) as usize;
    while p >= 0 && raw[p as usize].is_ascii_digit() {
        p -= 1;
    }
    let gen_start = (p + 1) as usize;
    if gen_start >= gen_end {
        return None;
    }

    if p < 0 || !is_ws(raw[p as usize]) {
        return None;
    }
    while p >= 0 && is_ws(raw[p as usize]) {
        p -= 1;
    }
    let num_end = (p + 1) as usize;
    while p >= 0 && raw[p as usize].is_ascii_digit() {
        p -= 1;
    }
    let num_start = (p + 1) as usize;
    if num_start >= num_end {
        return None;
    }

    if p >= 0 && !is_ws(raw[p as usize]) && raw[p as usize] != b'>' {
        return None;
    }

    let obj_num: u32 = std::str::from_utf8(&raw[num_start..num_end]).ok()?.parse().ok()?;
    let gen_num: u16 = std::str::from_utf8(&raw[gen_start..gen_end]).ok()?.parse().ok()?;
    if obj_num == 0 {
        return None;
    }
    Some((obj_num, gen_num))
}

fn parse_object_body(
    raw: &[u8],
    body_start: usize,
    obj_num: u32,
    gen_num: u16,
) -> Option<(PdfObject, usize)> {
    let len = raw.len();
    let mut p = body_start;
    let mut paren_depth: i32 = 0;
    let mut escaped = false;
    let mut stream_kw: Option<usize> = None;
    let mut endobj_kw: Option<usize> = None;

    while p < len {
        let b = raw[p];
        if paren_depth > 0 {
            if escaped {
                escaped = false;
            } else if b == b'\\' {
                escaped = true;
            } else if b == b'(' {
                paren_depth += 1;
            } else if b == b')' {
                paren_depth -= 1;
            }
            p += 1;
            continue;
        }
        if b == b'(' {
            paren_depth = 1;
            p += 1;
            continue;
        }
        if b == b'%' {
            while p < len && raw[p] != b'\n' && raw[p] != b'\r' {
                p += 1;
            }
            continue;
        }
        if b == b's' && matches_at(raw, p, b"stream") {
            let prev = if p > body_start { raw[p - 1] } else { b' ' };
            let next = if p + 6 < len { raw[p + 6] } else { b' ' };
            if is_ws_or_delim(prev) && (next == b'\r' || next == b'\n') {
                stream_kw = Some(p);
                break;
            }
        }
        if b == b'e' && matches_at(raw, p, b"endobj") {
            let prev = if p > body_start { raw[p - 1] } else { b' ' };
            let next = if p + 6 < len { raw[p + 6] } else { b' ' };
            if is_ws_or_delim(prev) && is_ws_or_delim(next) {
                endobj_kw = Some(p);
                break;
            }
        }
        p += 1;
    }

    if let Some(sk) = stream_kw {
        let header_text = bytes_to_latin1(&raw[body_start..sk]).trim().to_string();
        let mut data_start = sk + 6;
        if data_start < len && raw[data_start] == b'\r' {
            data_start += 1;
        }
        if data_start < len && raw[data_start] == b'\n' {
            data_start += 1;
        }

        let mut data_end: Option<usize> = None;
        let mut after_endstream = data_start;

        if let Some(direct_len) = get_int_value(&header_text, "Length") {
            if direct_len >= 0 {
                let cand_end = data_start.saturating_add(direct_len as usize);
                if cand_end <= len {
                    let mut chk = cand_end;
                    while chk < len && is_ws(raw[chk]) {
                        chk += 1;
                    }
                    if matches_at(raw, chk, b"endstream") {
                        data_end = Some(cand_end);
                        after_endstream = chk + 9;
                    }
                }
            }
        }

        if data_end.is_none() {
            let es = find_token(raw, data_start, b"endstream")?;
            let mut end = es;
            if end > data_start && raw[end - 1] == b'\n' {
                end -= 1;
            }
            if end > data_start && raw[end - 1] == b'\r' {
                end -= 1;
            }
            data_end = Some(end);
            after_endstream = es + 9;
        }

        let end = data_end.unwrap().max(data_start);
        let stream_bytes = raw[data_start..end].to_vec();
        let next_pos = find_token(raw, after_endstream, b"endobj")
            .map(|e| e + 6)
            .unwrap_or(after_endstream);

        return Some((
            PdfObject {
                obj_num,
                gen_num,
                header_text,
                stream_bytes: Some(stream_bytes),
                is_from_obj_stm: false,
            },
            next_pos,
        ));
    }

    if let Some(eo) = endobj_kw {
        let header_text = bytes_to_latin1(&raw[body_start..eo]).trim().to_string();
        return Some((
            PdfObject {
                obj_num,
                gen_num,
                header_text,
                stream_bytes: None,
                is_from_obj_stm: false,
            },
            eo + 6,
        ));
    }

    None
}

fn extract_object_stream(stm_obj: &PdfObject, objects: &mut BTreeMap<u32, PdfObject>) {
    let Some(n) = get_int_value(&stm_obj.header_text, "N").and_then(|v| usize::try_from(v).ok()) else {
        return;
    };
    let Some(first) = get_int_value(&stm_obj.header_text, "First").and_then(|v| usize::try_from(v).ok()) else {
        return;
    };
    let Some(raw_stream) = stm_obj.stream_bytes.as_deref() else {
        return;
    };
    let Some(decoded) = decode_stream(raw_stream, &stm_obj.header_text) else {
        return;
    };
    if first > decoded.len() {
        return;
    }

    let header_str = bytes_to_latin1(&decoded[..first]);
    let nums: Vec<usize> = header_str
        .split_whitespace()
        .filter_map(|t| t.parse::<usize>().ok())
        .collect();
    if nums.len() < n * 2 {
        return;
    }

    let mut pairs = Vec::with_capacity(n);
    for i in 0..n {
        pairs.push((nums[i * 2] as u32, nums[i * 2 + 1]));
    }

    for i in 0..pairs.len() {
        let (inner_id, rel_off) = pairs[i];
        let start = first + rel_off;
        let end = if i + 1 < pairs.len() {
            (first + pairs[i + 1].1).min(decoded.len())
        } else {
            decoded.len()
        };
        if start <= end && end <= decoded.len() && !objects.contains_key(&inner_id) {
            let body = bytes_to_latin1(&decoded[start..end]).trim().to_string();
            objects.insert(
                inner_id,
                PdfObject {
                    obj_num: inner_id,
                    gen_num: 0,
                    header_text: body,
                    stream_bytes: None,
                    is_from_obj_stm: true,
                },
            );
        }
    }
}

fn find_trailer_metadata(
    raw: &[u8],
    objects: &BTreeMap<u32, PdfObject>,
) -> (Option<u32>, Option<u32>, bool) {
    let mut root: Option<u32> = None;
    let mut info: Option<u32> = None;
    let mut encrypted = false;

    let tail_start = raw.len().saturating_sub(65536);
    let tail_str = bytes_to_latin1(&raw[tail_start..]);
    let mut search_from = 0usize;
    while let Some(rel) = tail_str[search_from..].find("trailer") {
        let idx = search_from + rel + 7;
        if let Some(dict_rel) = tail_str[idx..].find("<<") {
            let d_start = idx + dict_rel;
            let d_end = find_matching_dict_end(&tail_str, d_start);
            let dict = &tail_str[d_start..d_end];
            if let Some(r) = get_ref_value(dict, "Root") {
                root = Some(r);
            }
            if let Some(i) = get_ref_value(dict, "Info") {
                info = Some(i);
            }
            if dict.contains("/Encrypt") {
                encrypted = true;
            }
            search_from = d_end;
        } else {
            break;
        }
    }

    for obj in objects.values() {
        if get_name_value(&obj.header_text, "Type").as_deref() == Some("XRef") {
            if let Some(r) = get_ref_value(&obj.header_text, "Root") {
                root = Some(r);
            }
            if let Some(i) = get_ref_value(&obj.header_text, "Info") {
                info = Some(i);
            }
            if obj.header_text.contains("/Encrypt") {
                encrypted = true;
            }
        }
    }

    if root.is_none() {
        root = objects
            .values()
            .find(|o| get_name_value(&o.header_text, "Type").as_deref() == Some("Catalog"))
            .map(|o| o.obj_num);
    }

    (root, info, encrypted)
}

// --- Stream Decoding Utilities ---

pub fn decode_stream(bytes: &[u8], header_dict: &str) -> Option<Vec<u8>> {
    let filters = get_filters(header_dict);
    if filters.is_empty() {
        return Some(bytes.to_vec());
    }
    let mut current = bytes.to_vec();
    for filter in filters {
        current = match filter.as_str() {
            "FlateDecode" | "Fl" => inflate_flate(&current)?,
            "ASCIIHexDecode" | "AHx" => decode_ascii_hex(&current),
            "ASCII85Decode" | "A85" => decode_ascii85(&current)?,
            _ => return None,
        };
    }
    Some(current)
}

pub fn inflate_flate(input: &[u8]) -> Option<Vec<u8>> {
    if input.is_empty() {
        return Some(Vec::new());
    }
    let mut out = Vec::with_capacity(input.len() * 2);
    let mut zlib = ZlibDecoder::new(input);
    if zlib.read_to_end(&mut out).is_ok() {
        return Some(out);
    }
    out.clear();
    let mut raw = DeflateDecoder::new(input);
    if raw.read_to_end(&mut out).is_ok() {
        return Some(out);
    }
    None
}

fn decode_ascii_hex(input: &[u8]) -> Vec<u8> {
    let mut out = Vec::with_capacity(input.len() / 2);
    let mut high: Option<u8> = None;
    for &b in input {
        if b == b'>' {
            break;
        }
        let val = match b {
            b'0'..=b'9' => Some(b - b'0'),
            b'a'..=b'f' => Some(b - b'a' + 10),
            b'A'..=b'F' => Some(b - b'A' + 10),
            _ => None,
        };
        if let Some(v) = val {
            if let Some(h) = high.take() {
                out.push((h << 4) | v);
            } else {
                high = Some(v);
            }
        }
    }
    if let Some(h) = high {
        out.push(h << 4);
    }
    out
}

fn decode_ascii85(input: &[u8]) -> Option<Vec<u8>> {
    let mut out = Vec::with_capacity(input.len());
    let mut group = [0u64; 5];
    let mut count = 0usize;
    let mut i = 0usize;
    while i < input.len() {
        let b = input[i];
        if b == b'~' && i + 1 < input.len() && input[i + 1] == b'>' {
            break;
        }
        if b.is_ascii_whitespace() {
            i += 1;
            continue;
        }
        if b == b'z' && count == 0 {
            out.extend_from_slice(&[0, 0, 0, 0]);
            i += 1;
            continue;
        }
        if !(b'!'..=b'u').contains(&b) {
            return None;
        }
        group[count] = (b - 33) as u64;
        count += 1;
        if count == 5 {
            let mut val = 0u64;
            for &g in &group {
                val = val * 85 + g;
            }
            out.push(((val >> 24) & 0xFF) as u8);
            out.push(((val >> 16) & 0xFF) as u8);
            out.push(((val >> 8) & 0xFF) as u8);
            out.push((val & 0xFF) as u8);
            count = 0;
        }
        i += 1;
    }
    if count > 1 {
        for slot in group.iter_mut().skip(count) {
            *slot = 84;
        }
        let mut val = 0u64;
        for &g in &group {
            val = val * 85 + g;
        }
        for k in 0..(count - 1) {
            out.push(((val >> (24 - k * 8)) & 0xFF) as u8);
        }
    }
    Some(out)
}

// --- Zero-Regex High-Speed Dictionary Helpers ---

fn find_key_pos(dict: &str, key: &str) -> Option<(usize, usize)> {
    let bytes = dict.as_bytes();
    let kbytes = key.as_bytes();
    let klen = kbytes.len();
    let mut i = 0usize;
    let mut paren_depth: i32 = 0;
    let mut escaped = false;

    while i < bytes.len() {
        let b = bytes[i];
        if paren_depth > 0 {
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
            i += 1;
            continue;
        }
        if b == b'/' && i + 1 + klen <= bytes.len() && &bytes[i + 1..i + 1 + klen] == kbytes {
            let after_idx = i + 1 + klen;
            let boundary = after_idx == bytes.len() || is_ws_or_delim(bytes[after_idx]);
            if boundary {
                return Some((i, after_idx));
            }
        }
        i += 1;
    }
    None
}

pub fn get_name_value(dict: &str, key: &str) -> Option<String> {
    let (_, mut i) = find_key_pos(dict, key)?;
    let bytes = dict.as_bytes();
    while i < bytes.len() && is_ws(bytes[i]) {
        i += 1;
    }
    if i >= bytes.len() || bytes[i] != b'/' {
        return None;
    }
    i += 1;
    let start = i;
    while i < bytes.len() && !is_ws_or_delim(bytes[i]) {
        i += 1;
    }
    if i > start {
        Some(dict[start..i].to_string())
    } else {
        None
    }
}

pub fn get_int_value(dict: &str, key: &str) -> Option<i64> {
    let (_, mut i) = find_key_pos(dict, key)?;
    let bytes = dict.as_bytes();
    while i < bytes.len() && is_ws(bytes[i]) {
        i += 1;
    }
    let start = i;
    if i < bytes.len() && bytes[i] == b'-' {
        i += 1;
    }
    let digit_start = i;
    while i < bytes.len() && bytes[i].is_ascii_digit() {
        i += 1;
    }
    if i == digit_start {
        return None;
    }
    // Reject if this integer is actually the object number of an indirect ref "N G R"
    let mut probe = i;
    while probe < bytes.len() && is_ws(bytes[probe]) {
        probe += 1;
    }
    let gen_start = probe;
    while probe < bytes.len() && bytes[probe].is_ascii_digit() {
        probe += 1;
    }
    if probe > gen_start {
        while probe < bytes.len() && is_ws(bytes[probe]) {
            probe += 1;
        }
        if probe < bytes.len() && bytes[probe] == b'R' {
            let after_r = if probe + 1 < bytes.len() { bytes[probe + 1] } else { b' ' };
            if is_ws_or_delim(after_r) {
                return None;
            }
        }
    }
    dict[start..i].parse::<i64>().ok()
}

pub fn get_ref_value(dict: &str, key: &str) -> Option<u32> {
    let (_, mut i) = find_key_pos(dict, key)?;
    let bytes = dict.as_bytes();
    while i < bytes.len() && is_ws(bytes[i]) {
        i += 1;
    }
    parse_ref_at(bytes, i).map(|(id, _)| id)
}

pub fn parse_ref_at(bytes: &[u8], start: usize) -> Option<(u32, usize)> {
    let mut i = start;
    let num_start = i;
    while i < bytes.len() && bytes[i].is_ascii_digit() {
        i += 1;
    }
    if i == num_start {
        return None;
    }
    let num_end = i;
    if i >= bytes.len() || !is_ws(bytes[i]) {
        return None;
    }
    while i < bytes.len() && is_ws(bytes[i]) {
        i += 1;
    }
    let gen_start = i;
    while i < bytes.len() && bytes[i].is_ascii_digit() {
        i += 1;
    }
    if i == gen_start {
        return None;
    }
    if i >= bytes.len() || !is_ws(bytes[i]) {
        return None;
    }
    while i < bytes.len() && is_ws(bytes[i]) {
        i += 1;
    }
    if i >= bytes.len() || bytes[i] != b'R' {
        return None;
    }
    let after = if i + 1 < bytes.len() { bytes[i + 1] } else { b' ' };
    if !is_ws_or_delim(after) {
        return None;
    }
    let obj_num = std::str::from_utf8(&bytes[num_start..num_end]).ok()?.parse::<u32>().ok()?;
    Some((obj_num, i + 1))
}

pub fn get_all_refs(text: &str) -> Vec<u32> {
    let bytes = text.as_bytes();
    let mut refs = Vec::new();
    let mut i = 0usize;
    let mut paren_depth: i32 = 0;
    let mut escaped = false;
    while i < bytes.len() {
        let b = bytes[i];
        if paren_depth > 0 {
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
            i += 1;
            continue;
        }
        if b.is_ascii_digit() {
            let prev_ok = i == 0 || is_ws_or_delim(bytes[i - 1]);
            if prev_ok {
                if let Some((obj_num, next_i)) = parse_ref_at(bytes, i) {
                    refs.push(obj_num);
                    i = next_i;
                    continue;
                }
            }
        }
        i += 1;
    }
    refs
}

pub fn get_filters(dict: &str) -> Vec<String> {
    if let Some((_, mut i)) = find_key_pos(dict, "Filter") {
        let bytes = dict.as_bytes();
        while i < bytes.len() && is_ws(bytes[i]) {
            i += 1;
        }
        if i < bytes.len() && bytes[i] == b'[' {
            let end = find_matching_bracket_end(dict, i, b'[', b']');
            let inner = &dict[i + 1..end.saturating_sub(1)];
            let mut out = Vec::new();
            let ib = inner.as_bytes();
            let mut p = 0usize;
            while p < ib.len() {
                if ib[p] == b'/' {
                    p += 1;
                    let s = p;
                    while p < ib.len() && !is_ws_or_delim(ib[p]) {
                        p += 1;
                    }
                    if p > s {
                        out.push(inner[s..p].to_string());
                    }
                } else {
                    p += 1;
                }
            }
            return out;
        } else if i < bytes.len() && bytes[i] == b'/' {
            i += 1;
            let s = i;
            while i < bytes.len() && !is_ws_or_delim(bytes[i]) {
                i += 1;
            }
            if i > s {
                return vec![dict[s..i].to_string()];
            }
        }
    }
    Vec::new()
}

pub fn extract_sub_dict(dict: &str, key: &str) -> Option<String> {
    let (_, mut i) = find_key_pos(dict, key)?;
    let bytes = dict.as_bytes();
    while i < bytes.len() && is_ws(bytes[i]) {
        i += 1;
    }
    if i + 1 < bytes.len() && bytes[i] == b'<' && bytes[i + 1] == b'<' {
        let end = find_matching_dict_end(dict, i);
        return Some(dict[i..end].to_string());
    }
    None
}

pub fn extract_array_text(dict: &str, key: &str) -> Option<String> {
    let (_, mut i) = find_key_pos(dict, key)?;
    let bytes = dict.as_bytes();
    while i < bytes.len() && is_ws(bytes[i]) {
        i += 1;
    }
    if i < bytes.len() && bytes[i] == b'[' {
        let end = find_matching_bracket_end(dict, i, b'[', b']');
        return Some(dict[i + 1..end.saturating_sub(1)].to_string());
    }
    None
}

pub fn remove_key_from_dict(dict: &str, key: &str) -> String {
    let Some((start, mut i)) = find_key_pos(dict, key) else {
        return dict.to_string();
    };
    let bytes = dict.as_bytes();
    while i < bytes.len() && is_ws(bytes[i]) {
        i += 1;
    }
    if i >= bytes.len() {
        return dict.to_string();
    }
    let val_end = if i + 1 < bytes.len() && bytes[i] == b'<' && bytes[i + 1] == b'<' {
        find_matching_dict_end(dict, i)
    } else if bytes[i] == b'[' {
        find_matching_bracket_end(dict, i, b'[', b']')
    } else if bytes[i] == b'(' {
        find_matching_paren_end(dict, i)
    } else if bytes[i] == b'<' {
        dict[i..].find('>').map(|o| i + o + 1).unwrap_or(bytes.len())
    } else if bytes[i] == b'/' {
        let mut j = i + 1;
        while j < bytes.len() && !is_ws_or_delim(bytes[j]) {
            j += 1;
        }
        j
    } else if let Some((_, ref_end)) = parse_ref_at(bytes, i) {
        ref_end
    } else {
        let mut j = i;
        while j < bytes.len() && !is_ws_or_delim(bytes[j]) {
            j += 1;
        }
        j
    };

    let mut out = String::with_capacity(dict.len());
    out.push_str(&dict[..start]);
    out.push_str(&dict[val_end..]);
    out
}

pub fn upsert_key_in_dict(dict: &str, key: &str, value: &str) -> String {
    let cleaned = remove_key_from_dict(dict, key);
    let Some(close_idx) = cleaned.rfind(">>") else {
        return cleaned;
    };
    let before = cleaned[..close_idx].trim_end();
    format!("{} /{} {} >>", before, key, value)
}

pub fn find_matching_dict_end(text: &str, start: usize) -> usize {
    let bytes = text.as_bytes();
    let mut depth = 0i32;
    let mut i = start;
    while i + 1 < bytes.len() {
        if bytes[i] == b'<' && bytes[i + 1] == b'<' {
            depth += 1;
            i += 2;
        } else if bytes[i] == b'>' && bytes[i + 1] == b'>' {
            depth -= 1;
            i += 2;
            if depth == 0 {
                return i;
            }
        } else {
            i += 1;
        }
    }
    bytes.len()
}

fn find_matching_bracket_end(text: &str, start: usize, open: u8, close: u8) -> usize {
    let bytes = text.as_bytes();
    let mut depth = 0i32;
    let mut i = start;
    while i < bytes.len() {
        if bytes[i] == open {
            depth += 1;
        } else if bytes[i] == close {
            depth -= 1;
            if depth == 0 {
                return i + 1;
            }
        }
        i += 1;
    }
    bytes.len()
}

fn find_matching_paren_end(text: &str, start: usize) -> usize {
    let bytes = text.as_bytes();
    let mut depth = 0i32;
    let mut escaped = false;
    let mut i = start;
    while i < bytes.len() {
        let b = bytes[i];
        if escaped {
            escaped = false;
        } else if b == b'\\' {
            escaped = true;
        } else if b == b'(' {
            depth += 1;
        } else if b == b')' {
            depth -= 1;
            if depth == 0 {
                return i + 1;
            }
        }
        i += 1;
    }
    bytes.len()
}

#[inline]
fn matches_at(raw: &[u8], pos: usize, token: &[u8]) -> bool {
    pos + token.len() <= raw.len() && &raw[pos..pos + token.len()] == token
}

fn find_token(raw: &[u8], start: usize, token: &[u8]) -> Option<usize> {
    if token.is_empty() || raw.len() < token.len() {
        return None;
    }
    let first = token[0];
    let limit = raw.len() - token.len();
    let mut i = start;
    while i <= limit {
        if raw[i] == first && &raw[i..i + token.len()] == token {
            return Some(i);
        }
        i += 1;
    }
    None
}

#[inline]
pub fn is_ws(b: u8) -> bool {
    matches!(b, b' ' | b'\n' | b'\r' | b'\t' | 0x0C | 0x00)
}

#[inline]
pub fn is_ws_or_delim(b: u8) -> bool {
    is_ws(b) || matches!(b, b'/' | b'<' | b'>' | b'[' | b']' | b'(' | b')' | b'%')
}
