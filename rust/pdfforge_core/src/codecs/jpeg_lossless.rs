//! 100% Mathematically Lossless JPEG Bitstream Optimizer.
//! Strips non-pixel metadata segments (EXIF/XMP APP1, APP3..APP13, APP15, COM, non-ICC APP2)
//! while preserving SOF, DQT, DHT, DRI, APP0 (JFIF), APP14 (Adobe), ICC_PROFILE, and the
//! raw entropy-coded DCT scan data bit-for-bit untouched.

pub fn strip_metadata_lossless(jpeg: &[u8]) -> Vec<u8> {
    if jpeg.len() < 4 || jpeg[0] != 0xFF || jpeg[1] != 0xD8 {
        return jpeg.to_vec();
    }

    let mut out = Vec::with_capacity(jpeg.len());
    out.push(0xFF);
    out.push(0xD8);

    let len = jpeg.len();
    let mut pos = 2usize;

    while pos + 1 < len {
        if jpeg[pos] != 0xFF {
            return jpeg.to_vec();
        }
        while pos < len && jpeg[pos] == 0xFF {
            pos += 1;
        }
        if pos >= len {
            break;
        }

        let marker = jpeg[pos];
        pos += 1;

        if marker == 0xD9 {
            out.push(0xFF);
            out.push(0xD9);
            break;
        }

        // Start of Scan: preserve header + entire entropy bitstream untouched
        if marker == 0xDA {
            out.push(0xFF);
            out.push(0xDA);
            out.extend_from_slice(&jpeg[pos..]);
            return if out.len() < jpeg.len() {
                out
            } else {
                jpeg.to_vec()
            };
        }

        // Standalone markers (RST0..RST7, TEM)
        if (0xD0..=0xD7).contains(&marker) || marker == 0x01 {
            out.push(0xFF);
            out.push(marker);
            continue;
        }

        if pos + 2 > len {
            return jpeg.to_vec();
        }
        let seg_len = ((jpeg[pos] as usize) << 8) | (jpeg[pos + 1] as usize);
        if seg_len < 2 || pos + seg_len > len {
            return jpeg.to_vec();
        }

        let should_strip = match marker {
            0xFE | 0xE1 | 0xE3..=0xED | 0xEF => true,
            0xE2 => {
                !(seg_len >= 14 && &jpeg[pos + 2..pos + 13] == b"ICC_PROFILE")
            }
            _ => false,
        };

        if !should_strip {
            out.push(0xFF);
            out.push(marker);
            out.extend_from_slice(&jpeg[pos..pos + seg_len]);
        }
        pos += seg_len;
    }

    if out.len() >= 16 && out.len() < jpeg.len() {
        out
    } else {
        jpeg.to_vec()
    }
}
