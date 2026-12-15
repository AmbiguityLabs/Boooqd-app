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
}
