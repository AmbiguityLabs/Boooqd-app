pub mod codecs;
pub mod jni_bridge;
pub mod model;
pub mod pdf;
pub mod pipeline;

#[cfg(test)]
mod tests {
    use super::*;
    use crate::codecs::{ccitt_g4, jpeg_lossless, png_predictor};
    use crate::model::CompressionConfig;
    use crate::pdf::{parser, writer};
    use std::collections::BTreeMap;

    #[test]
    fn png_predictor_roundtrip_is_bit_exact() {
        let w = 64;
        let h = 32;
        let mut raw = vec![0u8; w * h * 3];
        for (i, b) in raw.iter_mut().enumerate() {
            *b = ((i * 37 + (i / 19)) % 256) as u8;
        }
        let encoded = png_predictor::encode_with_optimal_predictor(&raw, w, h, 3, 8);
        let inflated = parser::inflate_flate(&encoded).expect("inflate");
        let decoded = png_predictor::decode_png_predictor(&inflated, w, h, 3, 8).expect("decode");
        assert_eq!(raw, decoded);
    }

    #[test]
    fn ccitt_g4_compresses_bi_level_scan() {
        let w = 256;
        let h = 128;
        let mut pixels = vec![0u8; w * h];
        for y in 20..100 {
            for x in 30..220 {
                if (x / 4 + y / 8) % 3 == 0 {
                    pixels[y * w + x] = 1;
                }
            }
        }
        let encoded = ccitt_g4::encode_unpacked(&pixels, w, h);
        assert!(encoded.len() < (w * h) / 16);
    }

    #[test]
    fn jpeg_lossless_strips_exif_and_com_markers() {
        let mut fake_jpeg = vec![0xFF, 0xD8];
        // APP1 (EXIF) 20 bytes
        fake_jpeg.extend_from_slice(&[0xFF, 0xE1, 0x00, 0x14]);
        fake_jpeg.extend_from_slice(&[b'E'; 18]);
        // COM comment 12 bytes
        fake_jpeg.extend_from_slice(&[0xFF, 0xFE, 0x00, 0x0C]);
        fake_jpeg.extend_from_slice(&[b'C'; 10]);
        // SOS + entropy scan + EOI
        fake_jpeg.extend_from_slice(&[0xFF, 0xDA, 0x00, 0x08, 1, 2, 3, 4, 5, 6, 0xFF, 0xD9]);

        let stripped = jpeg_lossless::strip_metadata_lossless(&fake_jpeg);
        assert!(stripped.len() < fake_jpeg.len());
        assert_eq!(&stripped[..4], &[0xFF, 0xD8, 0xFF, 0xDA]);
    }

    #[test]
    fn pdf15_objstm_roundtrip_and_compression() {
        let mut objs = BTreeMap::new();
        objs.insert(
            1,
            parser::PdfObject {
                obj_num: 1,
                gen_num: 0,
                header_text: "<< /Type /Catalog /Pages 2 0 R >>".to_string(),
                stream_bytes: None,
                is_from_obj_stm: false,
            },
        );
        objs.insert(
            2,
            parser::PdfObject {
                obj_num: 2,
                gen_num: 0,
                header_text: "<< /Type /Pages /Kids [3 0 R] /Count 1 >>".to_string(),
                stream_bytes: None,
                is_from_obj_stm: false,
            },
        );
        objs.insert(
            3,
            parser::PdfObject {
                obj_num: 3,
                gen_num: 0,
                header_text: "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Contents 4 0 R >>".to_string(),
                stream_bytes: None,
                is_from_obj_stm: false,
            },
        );
        let raw_content = "BT /F1 12 Tf 72 720 Td (Hello PdfForge Rust Core) Tj ET\n".repeat(40);
        objs.insert(
            4,
            parser::PdfObject {
                obj_num: 4,
                gen_num: 0,
                header_text: format!("<< /Length {} >>", raw_content.len()),
                stream_bytes: Some(raw_content.into_bytes()),
                is_from_obj_stm: false,
            },
        );

        let written = writer::write_pdf(&objs, 1, None, false);
        let tmp_in = std::env::temp_dir().join("pdfforge_rust_test_in.pdf");
        let tmp_out = std::env::temp_dir().join("pdfforge_rust_test_out.pdf");
        std::fs::write(&tmp_in, &written.bytes).unwrap();

        let res = pipeline::compress_pdf(
            &tmp_in,
            "test.pdf",
            &tmp_out,
            &CompressionConfig::default(),
            |_| {},
        )
        .expect("compress_pdf");
        assert!(res.compressed_bytes < res.original_bytes);
        assert_eq!(res.page_count, 1);

        let parsed_out = parser::parse_file(&tmp_out).expect("reparse");
        assert_eq!(parsed_out.root_obj_num.is_some(), true);
    }

    #[test]
    fn sauvola_preserves_thin_strokes_in_camera_shadow() {
        let w = 256usize;
        let h = 256usize;
        let mut luma = vec![240u8; w * h];

        // Simulate heavy camera/spine shadow gradient on the right half (luma drops to 125)
        for y in 0..h {
            for x in 128..w {
                luma[y * w + x] = 125;
            }
        }

        // Draw 3px-wide crisp dark text strokes across both bright paper and dark shadow
        for y in 60..200 {
            for dx in 0..3 {
                luma[y * w + (48 + dx)] = 35;
                luma[y * w + (192 + dx)] = 30;
            }
        }

        let mask = crate::codecs::mrc_segmenter::sauvola_binarize_luma(&luma, w, h);

        // Strokes in both bright and shadowed halves must be captured
        assert_eq!(mask[120 * w + 49], 1);
        assert_eq!(mask[120 * w + 193], 1);
        // Uniform shadow background away from text must stay clean (0)
        assert_eq!(mask[20 * w + 220], 0);
        assert_eq!(mask[230 * w + 160], 0);
    }

    #[test]
    fn photo_guard_skips_continuous_tone_photographs() {
        let w = 256usize;
        let h = 256usize;
        let mut rgb = vec![0u8; w * h * 3];
        for y in 0..h {
            for x in 0..w {
                let p = (y * w + x) * 3;
                rgb[p] = (40 + (x * 160) / w) as u8;
                rgb[p + 1] = (50 + (y * 140) / h) as u8;
                rgb[p + 2] = (180usize.saturating_sub((x * 100) / w)) as u8;
            }
        }
        let luma = crate::codecs::mrc_segmenter::compute_luma(&rgb, w * h);
        assert!(crate::codecs::mrc_segmenter::is_photographic_image(&rgb, w, h, &luma));

        let img = crate::codecs::mrc_segmenter::RgbImage { width: w, height: h, rgb };
        assert!(crate::codecs::mrc_segmenter::segment_rgb_image(&img, 60, 2).is_none());
    }

    #[test]
    fn mrc_seven_layer_compresses_scanned_jpeg_pdf_sharply() {
        let w = 400usize;
        let h = 400usize;
        // Warm cream scanned paper with subtle noise + crisp dark Bangla-like block strokes
        let mut rgb = vec![0u8; w * h * 3];
        for y in 0..h {
            for x in 0..w {
                let p = (y * w + x) * 3;
                let grain = ((x * 7 + y * 13) % 7) as u8;
                rgb[p] = 242 - grain;
                rgb[p + 1] = 238 - grain;
                rgb[p + 2] = 226 - grain;
            }
        }
        // Horizontal matra bars + vertical stems across the page
        for row_band in (40..360).step_by(36) {
            for y in row_band..(row_band + 4) {
                for x in 36..364 {
                    let p = (y * w + x) * 3;
                    rgb[p] = 22;
                    rgb[p + 1] = 22;
                    rgb[p + 2] = 26;
                }
            }
            for col in (44..356).step_by(24) {
                for y in row_band..(row_band + 18) {
                    for x in col..(col + 3) {
                        let p = (y * w + x) * 3;
                        rgb[p] = 24;
                        rgb[p + 1] = 24;
                        rgb[p + 2] = 28;
                    }
                }
            }
        }

        let mut scan_jpeg = Vec::new();
        jpeg_encoder::Encoder::new(&mut scan_jpeg, 90)
            .encode(&rgb, w as u16, h as u16, jpeg_encoder::ColorType::Rgb)
            .expect("encode test jpeg");

        let mut objs = BTreeMap::new();
        objs.insert(
            1,
            parser::PdfObject {
                obj_num: 1,
                gen_num: 0,
                header_text: "<< /Type /Catalog /Pages 2 0 R /Metadata 6 0 R >>".to_string(),
                stream_bytes: None,
                is_from_obj_stm: false,
            },
        );
        objs.insert(
            2,
            parser::PdfObject {
                obj_num: 2,
                gen_num: 0,
                header_text: "<< /Type /Pages /Kids [3 0 R] /Count 1 >>".to_string(),
                stream_bytes: None,
                is_from_obj_stm: false,
            },
        );
        objs.insert(
            3,
            parser::PdfObject {
                obj_num: 3,
                gen_num: 0,
                header_text: "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Resources << /XObject << /Im1 5 0 R >> >> /Contents 4 0 R >>".to_string(),
                stream_bytes: None,
                is_from_obj_stm: false,
            },
        );
        let content = b"q 612 0 0 792 0 0 cm /Im1 Do Q\n".to_vec();
        objs.insert(
            4,
            parser::PdfObject {
                obj_num: 4,
                gen_num: 0,
                header_text: format!("<< /Length {} >>", content.len()),
                stream_bytes: Some(content),
                is_from_obj_stm: false,
            },
        );
        objs.insert(
            5,
            parser::PdfObject {
                obj_num: 5,
                gen_num: 0,
                header_text: format!(
                    "<< /Type /XObject /Subtype /Image /Width {} /Height {} /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length {} >>",
                    w, h, scan_jpeg.len()
                ),
                stream_bytes: Some(scan_jpeg),
                is_from_obj_stm: false,
            },
        );
        let xmp = b"<x:xmpmeta>bloat</x:xmpmeta>".repeat(40);
        objs.insert(
            6,
            parser::PdfObject {
                obj_num: 6,
                gen_num: 0,
                header_text: format!("<< /Type /Metadata /Subtype /XML /Length {} >>", xmp.len()),
                stream_bytes: Some(xmp),
                is_from_obj_stm: false,
            },
        );
        objs.insert(
            7,
            parser::PdfObject {
                obj_num: 7,
                gen_num: 0,
                header_text: "<< /Type /OrphanUnused >>".to_string(),
                stream_bytes: Some(vec![b'Z'; 512]),
                is_from_obj_stm: false,
            },
        );

        let written = writer::write_pdf(&objs, 1, None, false);
        let tmp_in = std::env::temp_dir().join("pdfforge_mrc_scan_in.pdf");
        let tmp_out = std::env::temp_dir().join("pdfforge_mrc_scan_out.pdf");
        std::fs::write(&tmp_in, &written.bytes).unwrap();

        let mut cfg = CompressionConfig::default();
        cfg.mode = crate::model::CompressionMode::MrcVisuallyLossless;

        let res = pipeline::compress_pdf(&tmp_in, "scan.pdf", &tmp_out, &cfg, |_| {})
            .expect("mrc compress_pdf");

        assert!(res.compressed_bytes < res.original_bytes);
        assert_eq!(res.breakdown.mrc_pages_segmented, 1);
        assert!(res.breakdown.metadata_bytes_stripped > 0);
        assert!(res.breakdown.orphaned_objects_dropped >= 1);
        assert!(res.breakdown.obj_stm_packed_objects > 0);

        let parsed_out = parser::parse_file(&tmp_out).expect("reparse mrc output");
        assert!(parsed_out.root_obj_num.is_some());
        let has_full_res_mask = parsed_out.objects.values().any(|o| {
            o.header_text.contains("/ImageMask true")
                && o.header_text.contains(&format!("/Width {}", w))
                && o.header_text.contains(&format!("/Height {}", h))
        });
        assert!(has_full_res_mask, "Foreground text mask must keep 100% original resolution");
    }
}
