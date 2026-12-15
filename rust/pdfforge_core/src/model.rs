use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "SCREAMING_SNAKE_CASE")]
pub enum CompressionMode {
    ZeroLossStrict,
    HybridSmart,
    MrcVisuallyLossless,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "SCREAMING_SNAKE_CASE")]
pub enum PageTrack {
    VectorText,
    BwScan,
    ColorScan,
    HybridMixed,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "SCREAMING_SNAKE_CASE")]
pub enum ImageEncoding {
    Flate,
    JpegDct,
    CcittG4,
    Jbig2,
    Jpeg2000,
    Uncompressed,
    Other,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "SCREAMING_SNAKE_CASE")]
pub enum PipelineStage {
    Idle,
    Triage,
    TrackAVector,
    TrackBBwScan,
    TrackCColorMrc,
    FinalizeObjstm,
    Complete,
    Error,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct CompressionConfig {
    pub mode: CompressionMode,
    pub strip_metadata: bool,
    pub strip_thumbnails: bool,
    pub deduplicate_objects: bool,
    pub use_object_streams: bool,
    pub lossless_jpeg_strip: bool,
    #[serde(alias = "promoteBiTonalTo1Bit")]
    pub promote_bi_tonal_to_1bit: bool,
    pub max_threads: usize,
    pub mrc_background_quality: u8,
    pub mrc_background_downsample: u32,
}

impl Default for CompressionConfig {
    fn default() -> Self {
        Self {
            mode: CompressionMode::ZeroLossStrict,
            strip_metadata: true,
            strip_thumbnails: true,
            deduplicate_objects: true,
            use_object_streams: true,
            lossless_jpeg_strip: true,
            promote_bi_tonal_to_1bit: true,
            max_threads: 3,
            mrc_background_quality: 55,
            mrc_background_downsample: 2,
        }
    }
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct PageTriageInfo {
    pub page_index: usize,
    pub track: PageTrack,
    pub image_count: usize,
    pub has_fonts: bool,
    pub primary_encoding: Option<ImageEncoding>,
    pub estimated_image_bytes: u64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct PdfTriageReport {
    pub file_name: String,
    pub file_size_bytes: u64,
    pub pdf_version: String,
    pub page_count: usize,
    pub object_count: usize,
    pub vector_pages: usize,
    pub bw_scan_pages: usize,
    pub color_scan_pages: usize,
    pub hybrid_pages: usize,
    pub total_images: usize,
    pub jpeg_images: usize,
    pub flate_or_raw_images: usize,
    pub ccitt_or_jbig2_images: usize,
    pub duplicate_streams_found: usize,
    pub metadata_bloat_bytes: u64,
    pub is_encrypted: bool,
    pub pages: Vec<PageTriageInfo>,
    pub analysis_time_ms: u64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct CompressionProgress {
    pub stage: PipelineStage,
    pub progress_fraction: f32,
    pub current_detail: String,
    pub objects_processed: usize,
    pub total_objects: usize,
    pub active_threads: usize,
    pub elapsed_ms: u64,
}

#[derive(Debug, Clone, Default, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct StageBreakdown {
    pub vector_streams_saved_bytes: u64,
    pub deduplicated_objects_count: usize,
    pub deduplicated_bytes_saved: u64,
    pub metadata_bytes_stripped: u64,
    pub bw_images_optimized_count: usize,
    pub bw_bytes_saved: u64,
    pub ccitt_g4_wins: usize,
    pub flate_predictor_wins: usize,
    pub jpeg_metadata_bytes_stripped: u64,
    pub color_images_optimized_count: usize,
    pub color_or_mrc_bytes_saved: u64,
    pub mrc_pages_segmented: usize,
    pub obj_stm_packed_objects: usize,
    pub orphaned_objects_dropped: usize,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct CompressionResult {
    pub source_file_name: String,
    pub original_bytes: u64,
    pub compressed_bytes: u64,
    pub mode: CompressionMode,
    pub page_count: usize,
    pub elapsed_ms: u64,
    pub threads_used: usize,
    pub verified_lossless: bool,
    pub already_optimal: bool,
    pub triage: PdfTriageReport,
    pub breakdown: StageBreakdown,
}
