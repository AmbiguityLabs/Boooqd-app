//! Single-pass Bayesian catalog ranker & FxHash author aggregator.

use crate::search::FxHashMap;

#[inline]
pub fn compute_trending_score(
    downloads: i64,
    views: i64,
    likes: i64,
    rating_avg: f64,
    rating_count: i64,
    is_featured: bool,
) -> f64 {
    const PRIOR_MEAN: f64 = 3.8;
    const PRIOR_WEIGHT: f64 = 5.0;

    let rc = rating_count.max(0) as f64;
    let bayesian = if rc > 0.0 {
        ((rc * rating_avg) + (PRIOR_WEIGHT * PRIOR_MEAN)) / (rc + PRIOR_WEIGHT)
    } else {
        PRIOR_MEAN * 0.85
    };
    let engagement = ((downloads.max(0) as f64) + 1.0).ln() * 2.4
        + ((views.max(0) as f64) + 1.0).ln() * 0.9
        + ((likes.max(0) as f64) + 1.0).ln() * 1.3;
    let featured = if is_featured { 3.5 } else { 0.0 };
    engagement + (bayesian * 1.6) + featured
}

pub fn rank_catalog_tsv(tsv: &str) -> Vec<String> {
    let mut scored: Vec<(f64, &str)> = Vec::with_capacity(64);
    for line in tsv.lines() {
        if line.is_empty() {
            continue;
        }
        let mut cols = line.split('\t');
        let Some(id) = cols.next().filter(|s| !s.is_empty()) else {
            continue;
        };
        let dl: i64 = cols.next().and_then(|s| s.parse().ok()).unwrap_or(0);
        let vw: i64 = cols.next().and_then(|s| s.parse().ok()).unwrap_or(0);
        let lk: i64 = cols.next().and_then(|s| s.parse().ok()).unwrap_or(0);
        let ravg: f64 = cols.next().and_then(|s| s.parse().ok()).unwrap_or(0.0);
        let rcnt: i64 = cols.next().and_then(|s| s.parse().ok()).unwrap_or(0);
        let feat = cols.next().map(|s| s == "1").unwrap_or(false);
        scored.push((compute_trending_score(dl, vw, lk, ravg, rcnt, feat), id));
    }
    scored.sort_unstable_by(|a, b| b.0.total_cmp(&a.0));
    scored.into_iter().map(|(_, id)| id.to_string()).collect()
}

struct AuthorAcc<'a> {
    book_count: i64,
    total_dl: i64,
    total_views: i64,
    rating_sum: f64,
    rated_count: i64,
    avatar: &'a str,
}

/// Single-pass native author directory aggregation from TSV rows:
/// `author\tdownloads\tviews\trating_avg\tavatar_url`
/// Returns ranked TSV rows: `author\tbookCount\ttotalDownloads\ttotalViews\tavgRating\tavatarUrl`
pub fn aggregate_authors_tsv(tsv: &str) -> String {
    let mut map: FxHashMap<&str, AuthorAcc<'_>> = FxHashMap::default();
    for line in tsv.lines() {
        if line.is_empty() {
            continue;
        }
        let mut cols = line.split('\t');
        let Some(author) = cols.next().map(str::trim).filter(|s| !s.is_empty()) else {
            continue;
        };
        let dl: i64 = cols.next().and_then(|s| s.parse().ok()).unwrap_or(0);
        let vw: i64 = cols.next().and_then(|s| s.parse().ok()).unwrap_or(0);
        let ravg: f64 = cols.next().and_then(|s| s.parse().ok()).unwrap_or(0.0);
        let avatar = cols.next().unwrap_or("");

        let entry = map.entry(author).or_insert(AuthorAcc {
            book_count: 0,
            total_dl: 0,
            total_views: 0,
            rating_sum: 0.0,
            rated_count: 0,
            avatar: "",
        });
        entry.book_count += 1;
        entry.total_dl += dl;
        entry.total_views += vw;
        if ravg > 0.0 {
            entry.rating_sum += ravg;
            entry.rated_count += 1;
        }
        if entry.avatar.is_empty() && !avatar.is_empty() {
            entry.avatar = avatar;
        }
    }

    let mut items: Vec<(&str, AuthorAcc<'_>)> = map.into_iter().collect();
    items.sort_unstable_by(|a, b| {
        let sa = a.1.book_count * 100 + a.1.total_dl;
        let sb = b.1.book_count * 100 + b.1.total_dl;
        sb.cmp(&sa)
    });

    let mut out = String::with_capacity(items.len() * 64);
    for (name, acc) in items {
        let avg = if acc.rated_count > 0 {
            acc.rating_sum / (acc.rated_count as f64)
        } else {
            0.0
        };
        out.push_str(name);
        out.push('\t');
        out.push_str(&acc.book_count.to_string());
        out.push('\t');
        out.push_str(&acc.total_dl.to_string());
        out.push('\t');
        out.push_str(&acc.total_views.to_string());
        out.push('\t');
        out.push_str(&format!("{:.2}", avg));
        out.push('\t');
        out.push_str(acc.avatar);
        out.push('\n');
    }
    out
}
