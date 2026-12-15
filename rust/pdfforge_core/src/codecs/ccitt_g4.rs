//! Zero-allocation-hotloop ITU-T T.6 (CCITT Group 4 2D MMR) Lossless Bi-Level Image Encoder.
//! Produces standard PDF `/CCITTFaxDecode` (`/K -1 /BlackIs1 false /EndOfBlock true`) bitstreams.
//! Convention: 0 = White, 1 = Black.

struct BitWriter {
    out: Vec<u8>,
    current: u8,
    bits_filled: u8,
}

impl BitWriter {
    fn with_capacity(cap: usize) -> Self {
        Self {
            out: Vec::with_capacity(cap),
            current: 0,
            bits_filled: 0,
        }
    }

    #[inline]
    fn write_bits(&mut self, code: u32, mut bit_len: u8) {
        while bit_len > 0 {
            let space = 8 - self.bits_filled;
            let take = space.min(bit_len);
            let shift = bit_len - take;
            let mask = (1u32 << take) - 1;
            let chunk = ((code >> shift) & mask) as u8;
            self.current = (self.current << take) | chunk;
            self.bits_filled += take;
            bit_len -= take;
            if self.bits_filled == 8 {
                self.out.push(self.current);
                self.current = 0;
                self.bits_filled = 0;
            }
        }
    }

    fn finish(mut self) -> Vec<u8> {
        if self.bits_filled > 0 {
            self.out.push(self.current << (8 - self.bits_filled));
        }
        self.out
    }
}

/// Encodes packed 1-bit MSB-first byte-aligned rows into CCITT Group 4 (`/K -1 /BlackIs1 false`).
pub fn encode_packed_1bit(
    packed_rows: &[u8],
    width: usize,
    height: usize,
    one_is_black: bool,
) -> Vec<u8> {
    let row_stride = (width + 7) >> 3;
    let mut ref_line = vec![0u8; width];
    let mut cur_line = vec![0u8; width];
    let mut writer = BitWriter::with_capacity((width * height / 32).max(128));

    for y in 0..height {
        let row_offset = y * row_stride;
        for x in 0..width {
            let byte_idx = row_offset + (x >> 3);
            let bit = if byte_idx < packed_rows.len() {
                (packed_rows[byte_idx] >> (7 - (x & 7))) & 1
            } else {
                0
            };
            cur_line[x] = if one_is_black { bit } else { 1 - bit };
        }
        encode_line(&cur_line, &ref_line, width, &mut writer);
        ref_line.copy_from_slice(&cur_line);
    }

    // EOFB: two 12-bit EOL codes (000000000001 x 2)
    writer.write_bits(0b0000_0000_0001, 12);
    writer.write_bits(0b0000_0000_0001, 12);
    writer.finish()
}

/// Encodes unpacked bi-level pixels (0 = white, non-zero = black) into CCITT Group 4.
pub fn encode_unpacked(pixels: &[u8], width: usize, height: usize) -> Vec<u8> {
    let mut ref_line = vec![0u8; width];
    let mut cur_line = vec![0u8; width];
    let mut writer = BitWriter::with_capacity((width * height / 32).max(128));

    for y in 0..height {
        let row_start = y * width;
        for x in 0..width {
            let idx = row_start + x;
            cur_line[x] = if idx < pixels.len() && pixels[idx] != 0 { 1 } else { 0 };
        }
        encode_line(&cur_line, &ref_line, width, &mut writer);
        ref_line.copy_from_slice(&cur_line);
    }

    writer.write_bits(0b0000_0000_0001, 12);
    writer.write_bits(0b0000_0000_0001, 12);
    writer.finish()
}

fn encode_line(cur_line: &[u8], ref_line: &[u8], width: usize, writer: &mut BitWriter) {
    let mut a0: isize = -1;
    let mut a0_color: u8 = 0;

    while a0 < width as isize {
        let a1 = find_next_change(cur_line, width, a0, a0_color);
        let b1 = find_b1(ref_line, width, a0, a0_color);
        let b2 = if b1 < width {
            find_next_change(ref_line, width, b1 as isize, ref_line[b1])
        } else {
            width
        };

        if b2 < a1 {
            // Pass mode: 0001
            writer.write_bits(0b0001, 4);
            a0 = b2 as isize;
        } else {
            let diff = a1 as isize - b1 as isize;
            if (-3..=3).contains(&diff) {
                match diff {
                    0 => writer.write_bits(0b1, 1),
                    1 => writer.write_bits(0b011, 3),
                    -1 => writer.write_bits(0b010, 3),
                    2 => writer.write_bits(0b00_0011, 6),
                    -2 => writer.write_bits(0b00_0010, 6),
                    3 => writer.write_bits(0b000_0011, 7),
                    -3 => writer.write_bits(0b000_0010, 7),
                    _ => unreachable!(),
                }
                a0 = a1 as isize;
                a0_color = 1 - a0_color;
            } else {
                // Horizontal mode: 001 + M(a0a1) + M(a1a2)
                let a2 = if a1 < width {
                    find_next_change(cur_line, width, a1 as isize, 1 - a0_color)
                } else {
                    width
                };
                let run1 = if a0 < 0 { a1 } else { a1 - a0 as usize };
                let run2 = a2 - a1;
                writer.write_bits(0b001, 3);
                write_run_length(writer, run1, a0_color == 1);
                write_run_length(writer, run2, a0_color == 0);
                a0 = a2 as isize;
            }
        }
    }
}

#[inline]
fn find_next_change(line: &[u8], width: usize, start_pos: isize, current_color: u8) -> usize {
    let mut x = if start_pos < 0 { 0 } else { (start_pos + 1) as usize };
    while x < width {
        if line[x] != current_color {
            return x;
        }
        x += 1;
    }
    width
}

#[inline]
fn find_b1(ref_line: &[u8], width: usize, a0: isize, a0_color: u8) -> usize {
    let target_color = 1 - a0_color;
    let mut x = if a0 < 0 { 0 } else { (a0 + 1) as usize };
    if x >= width {
        return width;
    }
    if ref_line[x] == target_color {
        let prev_color = if x == 0 { 0 } else { ref_line[x - 1] };
        if prev_color != target_color {
            return x;
        }
        while x < width && ref_line[x] == target_color {
            x += 1;
        }
    }
    while x < width && ref_line[x] != target_color {
        x += 1;
    }
    x
}

fn write_run_length(writer: &mut BitWriter, mut remaining: usize, is_black: bool) {
    while remaining >= 2560 {
        writer.write_bits(EXT_MAKEUP_CODE[12], EXT_MAKEUP_LEN[12]);
        remaining -= 2560;
    }
    if remaining >= 1792 {
        let idx = (remaining - 1792) / 64;
        writer.write_bits(EXT_MAKEUP_CODE[idx], EXT_MAKEUP_LEN[idx]);
        remaining -= 1792 + idx * 64;
    } else if remaining >= 64 {
        let idx = (remaining / 64) - 1;
        if is_black {
            writer.write_bits(BLACK_MAKEUP_CODE[idx], BLACK_MAKEUP_LEN[idx]);
        } else {
            writer.write_bits(WHITE_MAKEUP_CODE[idx], WHITE_MAKEUP_LEN[idx]);
        }
        remaining %= 64;
    }
    if is_black {
        writer.write_bits(BLACK_TERM_CODE[remaining], BLACK_TERM_LEN[remaining]);
    } else {
        writer.write_bits(WHITE_TERM_CODE[remaining], WHITE_TERM_LEN[remaining]);
    }
}

// --- ITU-T T.4 / T.6 Standard Huffman Code Tables ---

const WHITE_TERM_CODE: [u32; 64] = [
    0x35, 0x07, 0x07, 0x08, 0x0B, 0x0C, 0x0E, 0x0F,
    0x13, 0x14, 0x07, 0x08, 0x08, 0x03, 0x34, 0x35,
    0x2A, 0x2B, 0x27, 0x0C, 0x08, 0x17, 0x03, 0x04,
    0x28, 0x2B, 0x13, 0x24, 0x18, 0x02, 0x03, 0x1A,
    0x1B, 0x12, 0x13, 0x14, 0x15, 0x16, 0x17, 0x28,
    0x29, 0x2A, 0x2B, 0x2C, 0x2D, 0x04, 0x05, 0x0A,
    0x0B, 0x52, 0x53, 0x54, 0x55, 0x24, 0x25, 0x58,
    0x59, 0x5A, 0x5B, 0x4A, 0x4B, 0x32, 0x33, 0x34,
];

const WHITE_TERM_LEN: [u8; 64] = [
    8, 6, 4, 4, 4, 4, 4, 4,
    5, 5, 5, 5, 6, 6, 6, 6,
    6, 6, 7, 7, 7, 7, 7, 7,
    7, 7, 7, 7, 7, 8, 8, 8,
    8, 8, 8, 8, 8, 8, 8, 8,
    8, 8, 8, 8, 8, 8, 8, 8,
    8, 8, 8, 8, 8, 8, 8, 8,
    8, 8, 8, 8, 8, 8, 8, 8,
];

const BLACK_TERM_CODE: [u32; 64] = [
    0x37, 0x02, 0x03, 0x02, 0x03, 0x03, 0x02, 0x03,
    0x05, 0x04, 0x04, 0x05, 0x07, 0x04, 0x07, 0x18,
    0x17, 0x18, 0x08, 0x67, 0x68, 0x6C, 0x37, 0x28,
    0x17, 0x18, 0xCA, 0xCB, 0xCC, 0xCD, 0x68, 0x69,
    0x6A, 0x6B, 0xD2, 0xD3, 0xD4, 0xD5, 0xD6, 0xD7,
    0x6C, 0x6D, 0xDA, 0xDB, 0x54, 0x55, 0x56, 0x57,
    0x64, 0x65, 0x52, 0x53, 0x24, 0x37, 0x38, 0x27,
    0x28, 0x58, 0x59, 0x2B, 0x2C, 0x5A, 0x66, 0x67,
];

const BLACK_TERM_LEN: [u8; 64] = [
    10, 3, 2, 2, 3, 4, 4, 5,
    6, 6, 7, 7, 7, 8, 8, 9,
    10, 10, 10, 11, 11, 11, 11, 11,
    11, 11, 12, 12, 12, 12, 12, 12,
    12, 12, 12, 12, 12, 12, 12, 12,
    12, 12, 12, 12, 12, 12, 12, 12,
    12, 12, 12, 12, 12, 12, 12, 12,
    12, 12, 12, 12, 12, 12, 12, 12,
];

const WHITE_MAKEUP_CODE: [u32; 27] = [
    0x1B, 0x12, 0x17, 0x37, 0x36, 0x37, 0x64, 0x65,
    0x68, 0x67, 0xCC, 0xCD, 0xD2, 0xD3, 0xD4, 0xD5,
    0xD6, 0xD7, 0xD8, 0xD9, 0xDA, 0xDB, 0x98, 0x99,
    0x9A, 0x18, 0x9B,
];

const WHITE_MAKEUP_LEN: [u8; 27] = [
    5, 5, 6, 7, 8, 8, 8, 8,
    8, 8, 9, 9, 9, 9, 9, 9,
    9, 9, 9, 9, 9, 9, 9, 9,
    9, 6, 9,
];

const BLACK_MAKEUP_CODE: [u32; 27] = [
    0x0F, 0xC8, 0xC9, 0x5B, 0x33, 0x34, 0x35, 0x6C,
    0x6D, 0x4A, 0x4B, 0x4C, 0x4D, 0x72, 0x73, 0x74,
    0x75, 0x76, 0x77, 0x52, 0x53, 0x54, 0x55, 0x5A,
    0x5B, 0x64, 0x65,
];

const BLACK_MAKEUP_LEN: [u8; 27] = [
    10, 12, 12, 12, 12, 12, 12, 13,
    13, 13, 13, 13, 13, 13, 13, 13,
    13, 13, 13, 13, 13, 13, 13, 13,
    13, 13, 13,
];

const EXT_MAKEUP_CODE: [u32; 13] = [
    0x08, 0x0C, 0x0D, 0x12, 0x13, 0x14, 0x15, 0x16,
    0x17, 0x1C, 0x1D, 0x1E, 0x1F,
];

const EXT_MAKEUP_LEN: [u8; 13] = [
    11, 11, 11, 12, 12, 12, 12, 12,
    12, 12, 12, 12, 12,
];
