pub mod catalog;
pub mod jni_bridge;
pub mod pdf_probe;
pub mod search;
pub mod sha256_fast;

#[cfg(test)]
mod tests {
    use super::catalog::{aggregate_authors_tsv, compute_trending_score};
    use super::search::{normalize_text, SearchIndex};
    use super::sha256_fast::StreamingSha256;

    #[test]
    fn bilingual_search_ranks_bengali_and_english_accurately() {
        let tsv = "\
b1\tহিমু সমগ্র\tহুমায়ূন আহমেদ\tউপন্যাস\t5000\t12000\t48
b2\tClean Architecture\tRobert C. Martin\tProgramming\t1200\t4500\t46
b3\tমিসির আলি সমগ্র\tহুমায়ূন আহমেদ\tরহস্য\t4100\t9800\t49";
        let index = SearchIndex::build_from_tsv(tsv);
        assert_eq!(index.len(), 3);
        assert_eq!(index.query("হিমু", 5), vec!["b1"]);
        assert_eq!(index.query("হুমায়ূন", 5).len(), 2);
        assert_eq!(index.query("clean arch", 5), vec!["b2"]);
    }

    #[test]
    fn streaming_sha256_matches_nist_test_vector() {
        let mut h = StreamingSha256::new();
        h.update(b"abc");
        assert_eq!(
            h.finalize_hex(),
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        );
    }

    #[test]
    fn normalize_preserves_bengali_and_folds_ascii() {
        assert_eq!(normalize_text("  Hello_World-PDF  "), "hello world pdf");
        assert_eq!(normalize_text(" বাংলা   বই "), "বাংলা বই");
    }

    #[test]
    fn trending_score_prioritizes_higher_engagement_and_featured() {
        let high = compute_trending_score(2000, 10000, 300, 4.8, 120, true);
        let low = compute_trending_score(10, 50, 2, 3.5, 1, false);
        assert!(high > low);
    }

    #[test]
    fn author_aggregation_ranks_prolific_authors_first() {
        let tsv = "Humayun\t500\t1200\t4.9\t\nHumayun\t300\t800\t4.7\t\nOther\t10\t20\t4.0\t\n";
        let out = aggregate_authors_tsv(tsv);
        assert!(out.starts_with("Humayun\t2\t800\t2000\t4.80"));
    }
}
