//! Single-pass high-speed PDF binary probe + streaming SHA-256 digester.
//!
//! Validates `%PDF-x.y` header, `%%EOF` trailer, `/Encrypt` protection, estimates page count,
//! extracts the 16-byte head hex, and computes SHA-256 in ONE sequential 64 KiB streaming read.

use std::fs::File;
use std::io::{self, Read, Seek, SeekFrom};
use std::path::Path;

use crate::sha256_fast::{bytes_to_hex, StreamingSha256};

const MAX_PROBE_BYTES: u64 = 150 * 1024 * 1024; // 150 MB safety bound
const PDF_MAGIC: &[u8] = b"%PDF-";
const EOF_MARKER: &[u8] = b"%%EOF";
const ENCRYPT_MARKER: &[u8] = b"/Encrypt";
const PAGE_MARKER: &[u8] = b"/Type /Page";

pub struct PdfProbeResult {
    pub is_valid_header: bool,
    pub has_eof_marker: bool,
    pub is_encrypted: bool,
    pub version_major: u8,
    pub version_minor: u8,
    pub estimated_pages: u32,
    pub file_size_bytes: u64,
    pub sha256_hex: String,
    pub head_hex: String,
}

impl PdfProbeResult {
    pub fn to_wire_string(&self) -> String {
        format!(
            "{}|{}|{}|{}|{}|{}|{}",
            if self.is_valid_header { 1 } else { 0 },
            if self.has_eof_marker { 1 } else { 0 },
            if self.is_encrypted { 1 } else { 0 },
            self.version_major,
            self.version_minor,
            self.estimated_pages,
            self.file_size_bytes
        )
    }

    pub fn to_full_wire_string(&self) -> String {
        format!(
            "{}|{}|{}",
            self.to_wire_string(),
            self.sha256_hex,
            self.head_hex
        )
    }
}

/// Fast O(1) header + tail probe (reads at most 5 KiB total) for instant reader preflight.
pub fn probe_pdf_file(path: &Path) -> io::Result<PdfProbeResult> {
    let mut file = File::open(path)?;
    let size = file.metadata()?.len();
    if size < 16 || size > MAX_PROBE_BYTES {
        return Ok(invalid_probe(size));
    }

    let head_len = size.min(1024) as usize;
    let mut head = [0u8; 1024];
    file.read_exact(&mut head[..head_len])?;

    let (valid, major, minor) = parse_pdf_magic(&head[..head_len]);
    if !valid {
        return Ok(invalid_probe(size));
    }

    let tail_len = size.min(4096) as usize;
    file.seek(SeekFrom::Start(size - tail_len as u64))?;
    let mut tail = [0u8; 4096];
    file.read_exact(&mut tail[..tail_len])?;

    let has_eof = find_subslice(&tail[..tail_len], EOF_MARKER).is_some();
    let is_encrypted = find_subslice(&tail[..tail_len], ENCRYPT_MARKER).is_some()
        || find_subslice(&head[..head_len], ENCRYPT_MARKER).is_some();

    Ok(PdfProbeResult {
        is_valid_header: true,
        has_eof_marker: has_eof,
        is_encrypted,
        version_major: major,
        version_minor: minor,
        estimated_pages: 0,
        file_size_bytes: size,
        sha256_hex: String::new(),
        head_hex: bytes_to_hex(&head[..head_len.min(16)]),
    })
}

/// Single-pass streaming probe + SHA-256 + page estimator for zero-waste uploads.
pub fn probe_and_hash_pdf_file(path: &Path) -> io::Result<PdfProbeResult> {
    let mut file = File::open(path)?;
    let size = file.metadata()?.len();
    if size < 16 || size > MAX_PROBE_BYTES {
        return Ok(invalid_probe(size));
    }

    let mut hasher = StreamingSha256::new();
    let mut buf = [0u8; 65536];
    let mut tail_ring = [0u8; 4096];
    let mut tail_filled = 0usize;

    let mut first_chunk = true;
    let mut is_valid = false;
    let mut major = 0u8;
    let mut minor = 0u8;
    let mut head_hex = String::new();
    let mut is_encrypted = false;
    let mut est_pages = 0u32;

    loop {
        let n = file.read(&mut buf)?;
        if n == 0 {
            break;
        }
        let slice = &buf[..n];
        hasher.update(slice);

        if first_chunk {
            first_chunk = false;
            let check_len = n.min(1024);
            let (v, ma, mi) = parse_pdf_magic(&slice[..check_len]);
            is_valid = v;
            major = ma;
            minor = mi;
            head_hex = bytes_to_hex(&slice[..n.min(16)]);
            if !is_valid {
                return Ok(invalid_probe(size));
            }
        }

        if !is_encrypted && find_subslice(slice, ENCRYPT_MARKER).is_some() {
            is_encrypted = true;
        }
        est_pages = est_pages.saturating_add(count_pages_marker(slice));

        // Maintain last 4096 bytes for %%EOF trailer inspection without seeking
        if n >= 4096 {
            tail_ring.copy_from_slice(&slice[n - 4096..]);
            tail_filled = 4096;
        } else {
            let keep = tail_filled.min(4096 - n);
            if keep > 0 && tail_filled > 0 {
                tail_ring.copy_within(tail_filled - keep..tail_filled, 0);
            }
            tail_ring[keep..keep + n].copy_from_slice(slice);
            tail_filled = keep + n;
        }
    }

    let has_eof = find_subslice(&tail_ring[..tail_filled], EOF_MARKER).is_some();

    Ok(PdfProbeResult {
        is_valid_header: is_valid,
        has_eof_marker: has_eof,
        is_encrypted,
        version_major: major,
        version_minor: minor,
        estimated_pages: est_pages,
        file_size_bytes: size,
        sha256_hex: hasher.finalize_hex(),
        head_hex,
    })
}

fn invalid_probe(size: u64) -> PdfProbeResult {
    PdfProbeResult {
        is_valid_header: false,
        has_eof_marker: false,
        is_encrypted: false,
        version_major: 0,
        version_minor: 0,
        estimated_pages: 0,
        file_size_bytes: size,
        sha256_hex: String::new(),
        head_hex: String::new(),
    }
}

#[inline]
fn parse_pdf_magic(head: &[u8]) -> (bool, u8, u8) {
    if let Some(idx) = find_subslice(head, PDF_MAGIC) {
        if idx + 8 <= head.len()
            && head[idx + 5].is_ascii_digit()
            && head[idx + 6] == b'.'
            && head[idx + 7].is_ascii_digit()
        {
            return (true, head[idx + 5] - b'0', head[idx + 7] - b'0');
        }
    }
    (false, 0, 0)
}

#[inline]
fn find_subslice(haystack: &[u8], needle: &[u8]) -> Option<usize> {
    if needle.is_empty() || needle.len() > haystack.len() {
        return None;
    }
    let first = needle[0];
    let last = needle[needle.len() - 1];
    let nlen = needle.len();
    let limit = haystack.len() - nlen;
    let mut i = 0usize;
    while i <= limit {
        if haystack[i] == first && haystack[i + nlen - 1] == last && &haystack[i..i + nlen] == needle {
            return Some(i);
        }
        i += 1;
    }
    None
}

fn count_pages_marker(chunk: &[u8]) -> u32 {
    let nlen = PAGE_MARKER.len();
    if chunk.len() <= nlen {
        return 0;
    }
    let mut count = 0u32;
    let mut i = 0usize;
    let limit = chunk.len() - nlen;
    while i < limit {
        if chunk[i] == b'/' && &chunk[i..i + nlen] == PAGE_MARKER {
            // Exclude `/Type /Pages` (parent tree node)
            let next = chunk[i + nlen];
            if next != b's' && next != b'S' {
                count += 1;
            }
            i += nlen;
        } else {
            i += 1;
        }
    }
    count
}
