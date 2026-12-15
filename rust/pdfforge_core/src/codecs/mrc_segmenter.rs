use crate::codecs::ccitt_g4;
use crate::codecs::jpeg_lossless;
use crate::codecs::png_predictor;
use jpeg_decoder::{Decoder as JpegDecoder, PixelFormat};
use jpeg_encoder::{ColorType, Encoder as JpegEncoder};
use std::io::Cursor;

pub struct RgbImage {
    pub width: usize,
    pub height: usize,
    pub rgb: Vec<u8>,
}

pub struct MrcResult {
    pub width: usize,
    pub height: usize,
    pub fg_mask_bytes: Vec<u8>,
    pub fg_mask_uses_ccitt: bool,
    pub fg_color_width: usize,
    pub fg_color_height: usize,
    pub fg_color_jpeg: Vec<u8>,
    pub bg_width: usize,
    pub bg_height: usize,
    pub bg_jpeg: Vec<u8>,
    pub total_encoded_bytes: usize,
}

pub fn decode_jpeg_to_rgb(bytes: &[u8]) -> Option<RgbImage> {
    let mut decoder = JpegDecoder::new(Cursor::new(bytes));
    let raw = decoder.decode().ok()?;
    let info = decoder.info()?;
    let width = info.width as usize;
    let height = info.height as usize;

    let rgb = match info.pixel_format {
        PixelFormat::RGB24 => raw,
        PixelFormat::L8 => {
            let mut out = Vec::with_capacity(width * height * 3);
            for &g in &raw {
                out.push(g);
                out.push(g);
                out.push(g);
            }
            out
        }
        PixelFormat::CMYK32 => {
            // Skip MRC on CMYK print JPEGs (Adobe APP14 polarity varies); preserve via lossless marker strip.
            return None;
        }
        _ => return None,
    };

    if rgb.len() < width * height * 3 {
        return None;
    }
    Some(RgbImage { width, height, rgb })
}

/// Computes BT.601 integer luma (`0..=255`) for an RGB24 buffer.
pub fn compute_luma(rgb: &[u8], pixel_count: usize) -> Vec<u8> {
    let mut luma = vec![0u8; pixel_count];
    for (i, px) in rgb[..pixel_count * 3].chunks_exact(3).enumerate() {
        let r = px[0] as u32;
        let g = px[1] as u32;
        let b = px[2] as u32;
        luma[i] = ((r * 77 + g * 150 + b * 29) >> 8) as u8;
    }
    luma
}

/// Layer 4 Guard: Tile-based (`32x32`) Photo-vs-Document classifier.
/// Distinguishes continuous-tone photographs/paintings (which would posterize if split into 1-bit MRC)
/// from scanned text/line-art/diagrams on paper (where MRC produces razor-sharp 4x-5x zoom edges).
pub fn is_photographic_image(rgb: &[u8], w: usize, h: usize, luma: &[u8]) -> bool {
    if w < 64 || h < 64 || rgb.len() < w * h * 3 || luma.len() < w * h {
        return false;
    }

    let tile = 32usize;
    let tiles_x = w / tile;
    let tiles_y = h / tile;
    if tiles_x == 0 || tiles_y == 0 {
        return false;
    }

    let mut photo_tiles = 0usize;
    let mut active_tiles = 0usize;

    for ty in 0..tiles_y {
        let y0 = ty * tile;
        for tx in 0..tiles_x {
            let x0 = tx * tile;

            // Sample every 2nd pixel inside the 32x32 tile (256 samples/tile) for O(1)-fast triage
            let mut min_y = 255u8;
            let mut max_y = 0u8;
            let mut midtone_count = 0usize;
            let mut rich_chroma_count = 0usize;
            let mut smooth_grad_count = 0usize;
            let mut samples = 0usize;

            for dy in (0..tile).step_by(2) {
                let y = y0 + dy;
                let row = y * w;
                for dx in (0..tile).step_by(2) {
                    let x = x0 + dx;
                    let idx = row + x;
                    let p = idx * 3;
                    let r = rgb[p] as i32;
                    let g = rgb[p + 1] as i32;
                    let b = rgb[p + 2] as i32;
                    let yv = luma[idx];

                    if yv < min_y {
                        min_y = yv;
                    }
                    if yv > max_y {
                        max_y = yv;
                    }
                    if (45..=205).contains(&yv) {
                        midtone_count += 1;
                    }
                    let chroma = (r - g).abs().max((g - b).abs()).max((r - b).abs());
                    if chroma >= 28 {
                        rich_chroma_count += 1;
                    }
                    if x + 2 < w {
                        let diff = (yv as i32 - luma[idx + 2] as i32).abs();
                        if (4..=24).contains(&diff) {
                            smooth_grad_count += 1;
                        }
                    }
                    samples += 1;
                }
            }

            let contrast = max_y.saturating_sub(min_y);
            if contrast < 18 {
                continue; // Uniform paper margin or blank tile
            }
            active_tiles += 1;

            // A tile is photographic if it has dominant midtones + smooth gradients or rich continuous color
            let midtone_ratio = midtone_count as f32 / samples as f32;
            let chroma_ratio = rich_chroma_count as f32 / samples as f32;
            let grad_ratio = smooth_grad_count as f32 / samples as f32;

            if (midtone_ratio > 0.58 && grad_ratio > 0.22)
                || (chroma_ratio > 0.45 && midtone_ratio > 0.35)
            {
                photo_tiles += 1;
            }
        }
    }

    if active_tiles < 4 {
        return false;
    }
    (photo_tiles as f32 / active_tiles as f32) > 0.26
}

/// Layer 5 Core: O(1)-per-pixel Sauvola & Pietikäinen (2000) Document Binarization
/// using Dual Summed-Area Tables (`integral_sum` and `integral_sq_sum`).
///
/// Formula: `T(x,y) = m(x,y) * (1 + k * (std_dev(x,y) / R - 1))`
/// - Suppresses camera/spine shadows & paper grain where local std_dev is small.
/// - Preserves thin Bangla matras, diacritics, and small footnotes near crisp text edges.
pub fn sauvola_binarize_luma(luma: &[u8], w: usize, h: usize) -> Vec<u8> {
    let pixel_count = w * h;
    let stride = w + 1;
    let mut int_sum = vec![0u64; stride * (h + 1)];
    let mut int_sq = vec![0u64; stride * (h + 1)];

    for y in 0..h {
        let mut row_sum = 0u64;
        let mut row_sq = 0u64;
        let y_off = y * w;
        let i_row = (y + 1) * stride;
        let i_prev = y * stride;
        for x in 0..w {
            let y_val = luma[y_off + x] as u64;
            row_sum += y_val;
            row_sq += y_val * y_val;
            int_sum[i_row + x + 1] = int_sum[i_prev + x + 1] + row_sum;
            int_sq[i_row + x + 1] = int_sq[i_prev + x + 1] + row_sq;
        }
    }

    let mut mask = vec![0u8; pixel_count];
    let radius = (w.min(h) / 48).clamp(8, 36);
    const SAUVOLA_K: f32 = 0.22;
    const SAUVOLA_R: f32 = 128.0;

    for y in 0..h {
        let y1 = y.saturating_sub(radius);
        let y2 = (y + radius).min(h - 1);
        let y_off = y * w;
        let top_idx = y1 * stride;
        let bot_idx = (y2 + 1) * stride;

        for x in 0..w {
            let x1 = x.saturating_sub(radius);
            let x2 = (x + radius).min(w - 1);
            let area = ((x2 - x1 + 1) * (y2 - y1 + 1)) as f32;

            let sum = (int_sum[bot_idx + x2 + 1]
                + int_sum[top_idx + x1]
                - int_sum[top_idx + x2 + 1]
                - int_sum[bot_idx + x1]) as f32;
            let sq_sum = (int_sq[bot_idx + x2 + 1]
                + int_sq[top_idx + x1]
                - int_sq[top_idx + x2 + 1]
                - int_sq[bot_idx + x1]) as f32;

            let mean = sum / area;
            let var = (sq_sum / area - mean * mean).max(0.0);
            let std_dev = var.sqrt();

            let sauvola_thresh = mean * (1.0 + SAUVOLA_K * (std_dev / SAUVOLA_R - 1.0));
            let px = luma[y_off + x] as f32;

            // Dual condition prevents speckling on uniform bright paper while keeping thin dark ink
            if px <= sauvola_thresh && px < mean - 6.0 && px < 210.0 {
                mask[y_off + x] = 1;
            }
        }
    }

    mask
}

/// Removes isolated 1-pixel camera dust (`8-connectivity` neighbor count == 0) that hurts
/// CCITT Group 4 compression without eroding any multi-pixel glyph stroke or Bangla dot.
fn despeckle_isolated_pixels(mask: &mut [u8], w: usize, h: usize) {
    if w < 3 || h < 3 {
        return;
    }
    let snapshot = mask.to_vec();
    for y in 1..(h - 1) {
        let row = y * w;
        let prev = (y - 1) * w;
        let next = (y + 1) * w;
        for x in 1..(w - 1) {
            if snapshot[row + x] == 0 {
                continue;
            }
            let neighbors = snapshot[prev + x - 1]
                + snapshot[prev + x]
                + snapshot[prev + x + 1]
                + snapshot[row + x - 1]
                + snapshot[row + x + 1]
                + snapshot[next + x - 1]
                + snapshot[next + x]
                + snapshot[next + x + 1];
            if neighbors == 0 {
                mask[row + x] = 0;
            }
        }
    }
}

/// 3-Layer Mixed Raster Content (MRC) Visually Lossless Segmenter (Layers 4, 5 & 6):
/// 1. Photo-vs-Text region guard avoids posterizing photo-heavy pages.
/// 2. Full-resolution 1-bit foreground text mask via Sauvola + despeckle (NEVER downsampled!).
/// 3. Smooth multi-pass inpainted background JPEG (eliminates gray ringing & banding).
/// 4. Clean ink-only foreground color map JPEG masked cleanly through Layer 1.
pub fn segment_rgb_image(
    img: &RgbImage,
    background_quality: u8,
    downsample_factor: u32,
) -> Option<MrcResult> {
    let w = img.width;
    let h = img.height;
    if w < 64 || h < 64 || img.rgb.len() < w * h * 3 {
        return None;
    }

    let pixel_count = w * h;
    let luma = compute_luma(&img.rgb, pixel_count);

    // Layer 4: Bypass MRC if the image contains substantial continuous-tone photographic regions
    if is_photographic_image(&img.rgb, w, h, &luma) {
        return None;
    }

    // Layer 5: Sauvola adaptive binarization + isolated-noise despeckle at 100% original resolution
    let mut mask = sauvola_binarize_luma(&luma, w, h);
    despeckle_isolated_pixels(&mut mask, w, h);

    let fg_count: usize = mask.iter().map(|&b| b as usize).sum();
    let coverage = fg_count as f32 / pixel_count as f32;
    if !(0.0015..=0.52).contains(&coverage) {
        return None;
    }

    // Race ITU-T T.6 CCITT Group 4 vs PNG Optimal Predictor 15 + Flate L9 on 1-bit mask
    let ccitt_mask = ccitt_g4::encode_unpacked(&mask, w, h);
    let packed_mask = pack_1bit_mask(&mask, w, h);
    let flate_mask = png_predictor::encode_with_optimal_predictor(&packed_mask, w, h, 1, 1);
    let use_ccitt = ccitt_mask.len() <= flate_mask.len();
    let best_mask = if use_ccitt { ccitt_mask } else { flate_mask };

    let ds = (downsample_factor.clamp(2, 4)) as usize;
    let bg_w = (w / ds).max(16);
    let bg_h = (h / ds).max(16);
    let fg_ds = (ds * 2).min(6);
    let fg_w = (w / fg_ds).max(16);
    let fg_h = (h / fg_ds).max(16);

    // Layer 6: Multi-pass neighbor diffusion inpainting for smooth paper & crisp ink
    let bg_rgb = build_inpainted_grid(&img.rgb, &mask, w, h, bg_w, bg_h, true, [255, 255, 255]);
    let fg_rgb = build_inpainted_grid(&img.rgb, &mask, w, h, fg_w, fg_h, false, [20, 20, 20]);

    let bg_q = background_quality.clamp(35, 85);
    let fg_q = background_quality.saturating_sub(8).clamp(30, 75);

    let bg_jpeg = encode_rgb_jpeg(&bg_rgb, bg_w, bg_h, bg_q)?;
    let fg_jpeg = encode_rgb_jpeg(&fg_rgb, fg_w, fg_h, fg_q)?;

    let total_encoded_bytes = best_mask.len() + bg_jpeg.len() + fg_jpeg.len();
    Some(MrcResult {
        width: w,
        height: h,
        fg_mask_bytes: best_mask,
        fg_mask_uses_ccitt: use_ccitt,
        fg_color_width: fg_w,
        fg_color_height: fg_h,
        fg_color_jpeg: fg_jpeg,
        bg_width: bg_w,
        bg_height: bg_h,
        bg_jpeg,
        total_encoded_bytes,
    })
}

/// Samples target pixels (`want_background == true` -> `mask == 0`, else `mask != 0`) into a
/// downsampled grid, then runs isotropic 4-neighbor diffusion passes to fill covered tiles
/// cleanly without horizontal streaking or dark halos around dense headings.
fn build_inpainted_grid(
    rgb: &[u8],
    mask: &[u8],
    src_w: usize,
    src_h: usize,
    dst_w: usize,
    dst_h: usize,
    want_background: bool,
    fallback_rgb: [u8; 3],
) -> Vec<u8> {
    let total = dst_w * dst_h;
    let mut out = vec![0u8; total * 3];
    let mut valid = vec![false; total];

    for dy in 0..dst_h {
        let sy0 = (dy * src_h) / dst_h;
        let sy1 = (((dy + 1) * src_h) / dst_h).max(sy0 + 1).min(src_h);
        for dx in 0..dst_w {
            let sx0 = (dx * src_w) / dst_w;
            let sx1 = (((dx + 1) * src_w) / dst_w).max(sx0 + 1).min(src_w);

            let (mut r_sum, mut g_sum, mut b_sum, mut cnt) = (0u64, 0u64, 0u64, 0u64);
            for sy in sy0..sy1 {
                let row = sy * src_w;
                for sx in sx0..sx1 {
                    let is_bg = mask[row + sx] == 0;
                    if is_bg == want_background {
                        let p = (row + sx) * 3;
                        r_sum += rgb[p] as u64;
                        g_sum += rgb[p + 1] as u64;
                        b_sum += rgb[p + 2] as u64;
                        cnt += 1;
                    }
                }
            }

            let idx = dy * dst_w + dx;
            if cnt > 0 {
                out[idx * 3] = (r_sum / cnt) as u8;
                out[idx * 3 + 1] = (g_sum / cnt) as u8;
                out[idx * 3 + 2] = (b_sum / cnt) as u8;
                valid[idx] = true;
            }
        }
    }

    // Multi-pass 4-neighbor isotropic diffusion fills dense ink/paper holes cleanly
    for _pass in 0..12 {
        let mut changed = false;
        let prev_out = out.clone();
        let prev_valid = valid.clone();
        for y in 0..dst_h {
            for x in 0..dst_w {
                let idx = y * dst_w + x;
                if prev_valid[idx] {
                    continue;
                }
                let mut r_acc = 0u32;
                let mut g_acc = 0u32;
                let mut b_acc = 0u32;
                let mut n = 0u32;
                if x > 0 && prev_valid[idx - 1] {
                    let p = (idx - 1) * 3;
                    r_acc += prev_out[p] as u32;
                    g_acc += prev_out[p + 1] as u32;
                    b_acc += prev_out[p + 2] as u32;
                    n += 1;
                }
                if x + 1 < dst_w && prev_valid[idx + 1] {
                    let p = (idx + 1) * 3;
                    r_acc += prev_out[p] as u32;
                    g_acc += prev_out[p + 1] as u32;
                    b_acc += prev_out[p + 2] as u32;
                    n += 1;
                }
                if y > 0 && prev_valid[idx - dst_w] {
                    let p = (idx - dst_w) * 3;
                    r_acc += prev_out[p] as u32;
                    g_acc += prev_out[p + 1] as u32;
                    b_acc += prev_out[p + 2] as u32;
                    n += 1;
                }
                if y + 1 < dst_h && prev_valid[idx + dst_w] {
                    let p = (idx + dst_w) * 3;
                    r_acc += prev_out[p] as u32;
                    g_acc += prev_out[p + 1] as u32;
                    b_acc += prev_out[p + 2] as u32;
                    n += 1;
                }
                if n > 0 {
                    out[idx * 3] = (r_acc / n) as u8;
                    out[idx * 3 + 1] = (g_acc / n) as u8;
                    out[idx * 3 + 2] = (b_acc / n) as u8;
                    valid[idx] = true;
                    changed = true;
                }
            }
        }
        if !changed {
            break;
        }
    }

    for idx in 0..total {
        if !valid[idx] {
            out[idx * 3] = fallback_rgb[0];
            out[idx * 3 + 1] = fallback_rgb[1];
            out[idx * 3 + 2] = fallback_rgb[2];
        }
    }
    out
}

fn pack_1bit_mask(mask: &[u8], width: usize, height: usize) -> Vec<u8> {
    let stride = (width + 7) >> 3;
    let mut packed = vec![0u8; stride * height];
    for y in 0..height {
        let row_off = y * width;
        let dst_off = y * stride;
        for x in 0..width {
            // PDF /ImageMask true default: 0 = painted (foreground), 1 = transparent (background)
            if mask[row_off + x] == 0 {
                packed[dst_off + (x >> 3)] |= 1u8 << (7 - (x & 7));
            }
        }
    }
    packed
}

fn encode_rgb_jpeg(rgb: &[u8], width: usize, height: usize, quality: u8) -> Option<Vec<u8>> {
    let mut buf = Vec::with_capacity((width * height) / 6);
    let encoder = JpegEncoder::new(&mut buf, quality);
    encoder
        .encode(rgb, width as u16, height as u16, ColorType::Rgb)
        .ok()?;
    Some(jpeg_lossless::strip_metadata_lossless(&buf))
}
