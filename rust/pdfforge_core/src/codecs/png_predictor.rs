use flate2::write::ZlibEncoder;
use flate2::Compression;
use std::io::Write;

/// Compresses raw bytes using maximum Level-9 Zlib/Flate compression.
pub fn deflate_level9(raw: &[u8]) -> Vec<u8> {
    let mut encoder = ZlibEncoder::new(Vec::with_capacity((raw.len() / 2).max(64)), Compression::best());
    let _ = encoder.write_all(raw);
    encoder.finish().unwrap_or_default()
}

/// Encodes raw image scanlines using PNG Optimal Adaptive Predictor (PDF Predictor = 15):
/// evaluates None(0), Sub(1), Up(2), Average(3), and Paeth(4) per scanline, selects the
/// minimum absolute signed residual filter, then compresses with Level-9 Flate.
pub fn encode_with_optimal_predictor(
    raw_pixels: &[u8],
    width: usize,
    height: usize,
    colors: usize,
    bits_per_component: usize,
) -> Vec<u8> {
    let row_bytes = (width * colors * bits_per_component + 7) >> 3;
    let bpp = (colors * bits_per_component + 7) >> 3;
    let mut filtered = vec![0u8; height * (row_bytes + 1)];

    let mut cand_none = vec![0u8; row_bytes];
    let mut cand_sub = vec![0u8; row_bytes];
    let mut cand_up = vec![0u8; row_bytes];
    let mut cand_avg = vec![0u8; row_bytes];
    let mut cand_paeth = vec![0u8; row_bytes];

    for y in 0..height {
        let src_row = y * row_bytes;
        let prev_row = y.saturating_sub(1) * row_bytes;
        let dst_row = y * (row_bytes + 1);

        let mut s_none = 0u64;
        let mut s_sub = 0u64;
        let mut s_up = 0u64;
        let mut s_avg = 0u64;
        let mut s_paeth = 0u64;

        for x in 0..row_bytes {
            let cur = *raw_pixels.get(src_row + x).unwrap_or(&0);
            let left = if x >= bpp {
                *raw_pixels.get(src_row + x - bpp).unwrap_or(&0)
            } else {
                0
            };
            let up = if y > 0 {
                *raw_pixels.get(prev_row + x).unwrap_or(&0)
            } else {
                0
            };
            let up_left = if y > 0 && x >= bpp {
                *raw_pixels.get(prev_row + x - bpp).unwrap_or(&0)
            } else {
                0
            };

            // 0: None
            cand_none[x] = cur;
            s_none += (cur as i8).unsigned_abs() as u64;

            // 1: Sub
            let f1 = cur.wrapping_sub(left);
            cand_sub[x] = f1;
            s_sub += (f1 as i8).unsigned_abs() as u64;

            // 2: Up
            let f2 = cur.wrapping_sub(up);
            cand_up[x] = f2;
            s_up += (f2 as i8).unsigned_abs() as u64;

            // 3: Average
            let avg = ((left as u16 + up as u16) >> 1) as u8;
            let f3 = cur.wrapping_sub(avg);
            cand_avg[x] = f3;
            s_avg += (f3 as i8).unsigned_abs() as u64;

            // 4: Paeth
            let f4 = cur.wrapping_sub(paeth(left, up, up_left));
            cand_paeth[x] = f4;
            s_paeth += (f4 as i8).unsigned_abs() as u64;
        }

        let mut best_filter = 0u8;
        let mut best_score = s_none;
        let mut best_slice: &[u8] = &cand_none;

        if s_sub < best_score {
            best_score = s_sub;
            best_filter = 1;
            best_slice = &cand_sub;
        }
        if s_up < best_score {
            best_score = s_up;
            best_filter = 2;
            best_slice = &cand_up;
        }
        if s_avg < best_score {
            best_score = s_avg;
            best_filter = 3;
            best_slice = &cand_avg;
        }
        if s_paeth < best_score {
            best_filter = 4;
            best_slice = &cand_paeth;
        }

        filtered[dst_row] = best_filter;
        filtered[dst_row + 1..dst_row + 1 + row_bytes].copy_from_slice(best_slice);
    }

    deflate_level9(&filtered)
}

/// Losslessly reverses PNG Predictor (10..15) bytes back to raw uncompressed scanlines.
pub fn decode_png_predictor(
    filtered: &[u8],
    width: usize,
    height: usize,
    colors: usize,
    bits_per_component: usize,
) -> Option<Vec<u8>> {
    let row_bytes = (width * colors * bits_per_component + 7) >> 3;
    let bpp = (colors * bits_per_component + 7) >> 3;
    if filtered.len() < height * (row_bytes + 1) {
        return None;
    }

    let mut out = vec![0u8; height * row_bytes];
    for y in 0..height {
        let src_row = y * (row_bytes + 1);
        let dst_row = y * row_bytes;
        let prev_row = y.saturating_sub(1) * row_bytes;
        let filter_type = filtered[src_row];

        for x in 0..row_bytes {
            let raw = filtered[src_row + 1 + x];
            let left = if x >= bpp { out[dst_row + x - bpp] } else { 0 };
            let up = if y > 0 { out[prev_row + x] } else { 0 };
            let up_left = if y > 0 && x >= bpp { out[prev_row + x - bpp] } else { 0 };

            let recon = match filter_type {
                0 => raw,
                1 => raw.wrapping_add(left),
                2 => raw.wrapping_add(up),
                3 => raw.wrapping_add(((left as u16 + up as u16) >> 1) as u8),
                4 => raw.wrapping_add(paeth(left, up, up_left)),
                _ => return None,
            };
            out[dst_row + x] = recon;
        }
    }
    Some(out)
}

#[inline]
fn paeth(a: u8, b: u8, c: u8) -> u8 {
    let ai = a as i32;
    let bi = b as i32;
    let ci = c as i32;
    let p = ai + bi - ci;
    let pa = (p - ai).abs();
    let pb = (p - bi).abs();
    let pc = (p - ci).abs();
    if pa <= pb && pa <= pc {
        a
    } else if pb <= pc {
        b
    } else {
        c
    }
}
