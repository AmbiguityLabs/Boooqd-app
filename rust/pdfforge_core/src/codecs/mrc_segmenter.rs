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
            let mut out = Vec::with_capacity(width * height * 3);
            for px in raw.chunks_exact(4) {
                let c = px[0] as u16;
                let m = px[1] as u16;
                let y = px[2] as u16;
                let k = px[3] as u16;
                out.push(((c * k) / 255) as u8);
                out.push(((m * k) / 255) as u8);
                out.push(((y * k) / 255) as u8);
            }
            out
        }
        _ => return None,
    };

    if rgb.len() < width * height * 3 {
        return None;
    }
    Some(RgbImage { width, height, rgb })
}

/// 3-Layer Mixed Raster Content (MRC) Visually Lossless Segmenter:
/// 1. Full-resolution 1-bit foreground text mask (CCITT G4 vs PNG Predictor 15 race)
/// 2. Smoothly inpainted downsampled background JPEG (no ringing halos around text)
/// 3. Downsampled foreground ink color map JPEG masked cleanly through Layer 1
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
    let mut luma = vec![0u8; pixel_count];
    let stride = w + 1;
    let mut integral = vec![0u64; stride * (h + 1)];

    for y in 0..h {
        let mut row_sum = 0u64;
        let y_off = y * w;
        let i_row = (y + 1) * stride;
        let i_prev = y * stride;
        for x in 0..w {
            let idx = (y_off + x) * 3;
            let r = img.rgb[idx] as u32;
            let g = img.rgb[idx + 1] as u32;
            let b = img.rgb[idx + 2] as u32;
            let y_val = ((r * 77 + g * 150 + b * 29) >> 8) as u8;
            luma[y_off + x] = y_val;
            row_sum += y_val as u64;
            integral[i_row + x + 1] = integral[i_prev + x + 1] + row_sum;
        }
    }

    // O(1) adaptive local thresholding via summed-area table
    let mut mask = vec![0u8; pixel_count];
    let radius = (w.min(h) / 48).max(8);
    let mut fg_count = 0usize;

    for y in 0..h {
        let y1 = y.saturating_sub(radius);
        let y2 = (y + radius).min(h - 1);
        let y_off = y * w;
        for x in 0..w {
            let x1 = x.saturating_sub(radius);
            let x2 = (x + radius).min(w - 1);
            let area = ((x2 - x1 + 1) * (y2 - y1 + 1)) as u64;
            let sum = integral[(y2 + 1) * stride + (x2 + 1)]
                + integral[y1 * stride + x1]
                - integral[y1 * stride + (x2 + 1)]
                - integral[(y2 + 1) * stride + x1];
            let local_mean = (sum / area) as i32;
            let px_luma = luma[y_off + x] as i32;

            if px_luma < local_mean - 24 && px_luma < 185 {
                mask[y_off + x] = 1;
                fg_count += 1;
            }
        }
    }

    let coverage = fg_count as f32 / pixel_count as f32;
    if !(0.002..=0.55).contains(&coverage) {
        return None;
    }

    // Race CCITT Group 4 vs PNG Predictor 15 + Flate L9 on 1-bit foreground mask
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

    let bg_rgb = build_inpainted_background(&img.rgb, &mask, w, h, bg_w, bg_h);
    let fg_rgb = build_foreground_color_map(&img.rgb, &mask, w, h, fg_w, fg_h);

    let bg_q = background_quality.clamp(30, 85);
    let fg_q = background_quality.saturating_sub(10).clamp(25, 70);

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

fn build_inpainted_background(
    rgb: &[u8],
    mask: &[u8],
    src_w: usize,
    src_h: usize,
    dst_w: usize,
    dst_h: usize,
) -> Vec<u8> {
    let mut out = vec![255u8; dst_w * dst_h * 3];
    let mut last_paper = [255u8, 255u8, 255u8];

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
                    if mask[row + sx] == 0 {
                        let p = (row + sx) * 3;
                        r_sum += rgb[p] as u64;
                        g_sum += rgb[p + 1] as u64;
                        b_sum += rgb[p + 2] as u64;
                        cnt += 1;
                    }
                }
            }

            let color = if cnt > 0 {
                let c = [(r_sum / cnt) as u8, (g_sum / cnt) as u8, (b_sum / cnt) as u8];
                last_paper = c;
                c
            } else {
                last_paper
            };
            let dst_idx = (dy * dst_w + dx) * 3;
            out[dst_idx] = color[0];
            out[dst_idx + 1] = color[1];
            out[dst_idx + 2] = color[2];
        }
    }
    out
}

fn build_foreground_color_map(
    rgb: &[u8],
    mask: &[u8],
    src_w: usize,
    src_h: usize,
    dst_w: usize,
    dst_h: usize,
) -> Vec<u8> {
    let mut out = vec![26u8; dst_w * dst_h * 3];
    let mut last_ink = [26u8, 26u8, 26u8];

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
                    if mask[row + sx] != 0 {
                        let p = (row + sx) * 3;
                        r_sum += rgb[p] as u64;
                        g_sum += rgb[p + 1] as u64;
                        b_sum += rgb[p + 2] as u64;
                        cnt += 1;
                    }
                }
            }

            let color = if cnt > 0 {
                let c = [(r_sum / cnt) as u8, (g_sum / cnt) as u8, (b_sum / cnt) as u8];
                last_ink = c;
                c
            } else {
                last_ink
            };
            let dst_idx = (dy * dst_w + dx) * 3;
            out[dst_idx] = color[0];
            out[dst_idx + 1] = color[1];
            out[dst_idx + 2] = color[2];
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
