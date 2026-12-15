/**
 * Shared Dynamic SEO Sitemap Builder for boooqd.com
 * Used identically by Cloudflare Pages Functions (/functions/sitemap.xml.ts, /functions/_middleware.ts)
 * and Express (/server.ts).
 *
 * Architecture (Google-compliant root-level Sitemap Index + paginated sub-sitemaps):
 *  - /sitemap.xml             -> Sitemap Index referencing all root sub-sitemaps
 *  - /sitemap-pages.xml       -> Core public hub routes (/, /browse, /collections, /authors, /demand)
 *  - /sitemap-books-:page.xml -> Paginated approved public books (1,000 per sitemap) with <image:image>
 *  - /sitemap-authors.xml     -> Unique public authors
 *  - /sitemap-collections.xml -> Public curated booklists (canonical slug URLs)
 *
 * Zero hash (#) URLs anywhere; legacy *.workers.dev cover URLs normalized to https://api.boooqd.com/cover/...
 */

import {
  buildCleanBookSlug,
  slugifySegment,
  transliterateBnToLatin,
} from './autoTagEngine';

export const SITEMAP_BOOKS_PER_PAGE = 1000;
const MAX_BOOK_SITEMAP_PAGES = 50; // Up to 50,000 books automatically

export interface SitemapConfig {
  origin: string;
  apiOrigin: string;
  supabaseUrl: string;
  anonKey: string;
}

export interface PublicBookSeoRow {
  id: string;
  slug?: string | null;
  title: string;
  author?: string | null;
  description?: string | null;
  category?: string | null;
  language?: string | null;
  cover_url?: string | null;
  pages?: number | null;
  download_count?: number | null;
  rating_avg?: number | null;
  rating_count?: number | null;
  updated_at?: string | null;
  created_at?: string | null;
}

interface SitemapBookRow {
  id: string;
  title?: string | null;
  author?: string | null;
  cover_url?: string | null;
  updated_at?: string | null;
  created_at?: string | null;
}

interface SitemapCollectionRow {
  id: string;
  slug?: string | null;
  updated_at?: string | null;
  created_at?: string | null;
}

interface UrlEntry {
  loc: string;
  lastmod?: string;
  changefreq: string;
  priority: string;
  imageLoc?: string;
  imageTitle?: string;
}

function escapeXml(str: string): string {
  return String(str)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&apos;');
}

export function slugifyBookTitle(raw: string | null | undefined, maxLen = 72): string {
  return slugifySegment(raw, maxLen);
}

/**
 * Clean ID-free canonical book URL path: /book/:slug (e.g. /book/bigganchinta-april-23).
 */
export function buildCanonicalBookPath(
  id: string,
  title?: string | null,
  slug?: string | null
): string {
  const cleanSlug = buildCleanBookSlug({ id, slug, title });
  return `/book/${encodeURIComponent(cleanSlug)}`;
}

/**
 * Clean ID-free reader URL path: /read/:slug.
 */
export function buildCanonicalReadPath(
  id: string,
  title?: string | null,
  slug?: string | null
): string {
  const cleanSlug = buildCleanBookSlug({ id, slug, title });
  return `/read/${encodeURIComponent(cleanSlug)}`;
}

const UUID_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

export function parseEmbeddedBookMeta(description: string | null | undefined): {
  cleanDescription: string | null;
  slug?: string | null;
  tags?: string[];
  publishedYear?: number | null;
  editionLabel?: string | null;
} {
  if (!description) return { cleanDescription: null };
  const ARCHIVE_META_RE = /\n?<!--ebookbd-meta:([\s\S]*?)-->\s*$/;
  const match = description.match(ARCHIVE_META_RE);
  if (!match) return { cleanDescription: description };
  const clean = description.replace(ARCHIVE_META_RE, '').trimEnd();
  try {
    const parsed = JSON.parse(match[1]) as {
      s?: string;
      t?: string[];
      y?: number;
      el?: string;
    };
    return {
      cleanDescription: clean || null,
      slug: typeof parsed.s === 'string' ? parsed.s : null,
      tags: Array.isArray(parsed.t) ? parsed.t.map((x) => String(x).trim()).filter(Boolean) : undefined,
      publishedYear: typeof parsed.y === 'number' ? parsed.y : null,
      editionLabel: typeof parsed.el === 'string' ? parsed.el : null,
    };
  } catch {
    return { cleanDescription: clean || null };
  }
}

/**
 * Resolves a public approved book by UUID OR clean slug (without needing books.slug column).
 * Shared by Cloudflare Pages Edge Middleware and Node/Express Server.
 */
export async function resolvePublicBookByKey(
  cfg: Pick<SitemapConfig, 'supabaseUrl' | 'anonKey'>,
  rawKey: string
): Promise<PublicBookSeoRow | null> {
  const key = String(rawKey || '').trim();
  if (!key) return null;

  const baseSelect =
    'id,title,author,description,category,language,cover_url,pages,download_count,rating_avg,rating_count,created_at,updated_at';

  if (UUID_RE.test(key)) {
    const rows = await fetchSupabaseJson<PublicBookSeoRow[]>(
      cfg as SitemapConfig,
      `books?select=${baseSelect}&id=eq.${encodeURIComponent(key)}&status=eq.approved&is_private=eq.false&limit=1`
    );
    return rows?.[0] || null;
  }

  const targetSlug = slugifySegment(key) || key.toLowerCase();

  // Optional direct DB slug column query (safely returns null if column doesn't exist yet)
  const directBySlug = await fetchSupabaseJson<PublicBookSeoRow[]>(
    cfg as SitemapConfig,
    `books?select=${baseSelect},slug&slug=eq.${encodeURIComponent(targetSlug)}&status=eq.approved&is_private=eq.false&limit=1`
  );
  if (Array.isArray(directBySlug) && directBySlug[0]) {
    return directBySlug[0];
  }

  const suffixMatch = targetSlug.match(/^(.+)-(\d{1,2})$/);
  const baseSlug = suffixMatch ? suffixMatch[1] : targetSlug;
  const collisionIndex = suffixMatch ? Math.max(1, parseInt(suffixMatch[2], 10)) : 1;

  const findInCandidates = (rows: PublicBookSeoRow[], needleSlug: string, idx: number): PublicBookSeoRow | null => {
    const exact = rows.filter((b) => {
      const meta = parseEmbeddedBookMeta(b.description);
      const s1 = slugifySegment(b.slug);
      const s2 = slugifySegment(meta.slug);
      const s3 = slugifySegment(b.title);
      const s4 = slugifySegment(transliterateBnToLatin(b.title));
      return s1 === needleSlug || s2 === needleSlug || s3 === needleSlug || s4 === needleSlug;
    });
    if (exact.length > 0) {
      return exact[Math.min(idx - 1, exact.length - 1)] || exact[0];
    }
    return null;
  };

  const tokens = targetSlug
    .split('-')
    .map((tok) => tok.replace(/[%,()\\*'"`]/g, '').trim())
    .filter((tok) => tok.length >= 2)
    .sort((a, b) => b.length - a.length);
  const topTokens = Array.from(new Set(tokens.slice(0, 3)));

  if (topTokens.length > 0) {
    const orExpr = `(${topTokens.map((t) => `title.ilike.*${t}*`).join(',')})`;
    const candidates = await fetchSupabaseJson<PublicBookSeoRow[]>(
      cfg as SitemapConfig,
      `books?select=${baseSelect}&status=eq.approved&is_private=eq.false&or=${encodeURIComponent(orExpr)}&order=created_at.asc,id.asc&limit=60`
    );
    if (Array.isArray(candidates) && candidates.length > 0) {
      const hit = findInCandidates(candidates, targetSlug, 1);
      if (hit) return hit;
      if (suffixMatch && collisionIndex >= 2) {
        const collided = findInCandidates(candidates, baseSlug, collisionIndex);
        if (collided) return collided;
      }
    }
  }

  const broadRows = await fetchSupabaseJson<PublicBookSeoRow[]>(
    cfg as SitemapConfig,
    `books?select=${baseSelect}&status=eq.approved&is_private=eq.false&order=created_at.asc,id.asc&limit=200`
  );
  if (Array.isArray(broadRows) && broadRows.length > 0) {
    const hit = findInCandidates(broadRows, targetSlug, 1);
    if (hit) return hit;
    if (suffixMatch && collisionIndex >= 2) {
      const collided = findInCandidates(broadRows, baseSlug, collisionIndex);
      if (collided) return collided;
    }
  }

  return null;
}

export function normalizePublicCoverUrl(
  rawUrl: string | null | undefined,
  apiOrigin: string
): string | undefined {
  if (!rawUrl || !/^https?:\/\//i.test(rawUrl)) return undefined;
  const trimmed = rawUrl.trim();
  try {
    const u = new URL(trimmed);
    if (u.hostname.endsWith('.workers.dev') && u.pathname.startsWith('/cover/')) {
      return `${apiOrigin.replace(/\/+$/, '')}${u.pathname}${u.search}`;
    }
    return trimmed;
  } catch {
    return trimmed;
  }
}

async function fetchSupabaseJson<T>(
  cfg: SitemapConfig,
  restPath: string,
  timeoutMs = 5000
): Promise<T | null> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    const res = await fetch(`${cfg.supabaseUrl.replace(/\/+$/, '')}/rest/v1/${restPath}`, {
      headers: {
        apikey: cfg.anonKey,
        Authorization: `Bearer ${cfg.anonKey}`,
        Accept: 'application/json',
      },
      signal: controller.signal,
    });
    if (!res.ok) return null;
    return (await res.json()) as T;
  } catch {
    return null;
  } finally {
    clearTimeout(timer);
  }
}

async function fetchPublicBookCount(cfg: SitemapConfig, timeoutMs = 4000): Promise<number> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    const res = await fetch(
      `${cfg.supabaseUrl.replace(/\/+$/, '')}/rest/v1/books?select=id&status=eq.approved&is_private=eq.false`,
      {
        method: 'HEAD',
        headers: {
          apikey: cfg.anonKey,
          Authorization: `Bearer ${cfg.anonKey}`,
          Prefer: 'count=exact',
        },
        signal: controller.signal,
      }
    );
    const cr = res.headers.get('content-range') || '';
    const total = Number(cr.split('/').pop());
    return Number.isFinite(total) && total > 0 ? total : 1;
  } catch {
    return 1;
  } finally {
    clearTimeout(timer);
  }
}

function renderUrlSetXml(urls: UrlEntry[], includeImageNs = false): string {
  const ns = includeImageNs
    ? `xmlns="http://www.sitemaps.org/schemas/sitemap/0.9" xmlns:image="http://www.google.com/schemas/sitemap-image/1.1"`
    : `xmlns="http://www.sitemaps.org/schemas/sitemap/0.9"`;

  const body = urls
    .map((u) => {
      let block = `  <url>\n    <loc>${escapeXml(u.loc)}</loc>\n`;
      if (u.lastmod) block += `    <lastmod>${escapeXml(u.lastmod)}</lastmod>\n`;
      block += `    <changefreq>${u.changefreq}</changefreq>\n`;
      block += `    <priority>${u.priority}</priority>\n`;
      if (includeImageNs && u.imageLoc) {
        block += `    <image:image>\n      <image:loc>${escapeXml(u.imageLoc)}</image:loc>\n`;
        if (u.imageTitle) {
          block += `      <image:title>${escapeXml(u.imageTitle)}</image:title>\n`;
        }
        block += `    </image:image>\n`;
      }
      block += `  </url>`;
      return block;
    })
    .join('\n');

  return `<?xml version="1.0" encoding="UTF-8"?>\n<urlset ${ns}>\n${body}\n</urlset>\n`;
}

/**
 * Generates root /sitemap.xml as a Google-standard Sitemap Index.
 */
export async function buildSitemapIndexXml(cfg: SitemapConfig): Promise<string> {
  const origin = cfg.origin.replace(/\/+$/, '');
  const today = new Date().toISOString().slice(0, 10);

  const [totalBooks, latestBookRows] = await Promise.all([
    fetchPublicBookCount(cfg),
    fetchSupabaseJson<Array<{ updated_at?: string | null; created_at?: string | null }>>(
      cfg,
      'books?select=updated_at,created_at&status=eq.approved&is_private=eq.false&order=updated_at.desc&limit=1'
    ),
  ]);

  const latestRaw = latestBookRows?.[0]?.updated_at || latestBookRows?.[0]?.created_at;
  const booksLastmod = latestRaw ? String(latestRaw).slice(0, 10) : today;
  const bookPages = Math.min(
    MAX_BOOK_SITEMAP_PAGES,
    Math.max(1, Math.ceil(totalBooks / SITEMAP_BOOKS_PER_PAGE))
  );

  const entries: Array<{ loc: string; lastmod: string }> = [
    { loc: `${origin}/sitemap-pages.xml`, lastmod: today },
  ];

  for (let p = 1; p <= bookPages; p++) {
    entries.push({
      loc: `${origin}/sitemap-books-${p}.xml`,
      lastmod: booksLastmod,
    });
  }

  entries.push(
    { loc: `${origin}/sitemap-authors.xml`, lastmod: booksLastmod },
    { loc: `${origin}/sitemap-collections.xml`, lastmod: today }
  );

  const body = entries
    .map(
      (e) =>
        `  <sitemap>\n    <loc>${escapeXml(e.loc)}</loc>\n    <lastmod>${escapeXml(e.lastmod)}</lastmod>\n  </sitemap>`
    )
    .join('\n');

  return (
    `<?xml version="1.0" encoding="UTF-8"?>\n` +
    `<sitemapindex xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">\n` +
    `${body}\n` +
    `</sitemapindex>\n`
  );
}

/**
 * Generates /sitemap-pages.xml (public hub routes).
 */
export function buildPagesSitemapXml(cfg: SitemapConfig): string {
  const origin = cfg.origin.replace(/\/+$/, '');
  const today = new Date().toISOString().slice(0, 10);
  const urls: UrlEntry[] = [
    { loc: `${origin}/`, lastmod: today, changefreq: 'daily', priority: '1.0' },
    { loc: `${origin}/browse`, lastmod: today, changefreq: 'daily', priority: '0.95' },
    { loc: `${origin}/collections`, lastmod: today, changefreq: 'daily', priority: '0.85' },
    { loc: `${origin}/authors`, lastmod: today, changefreq: 'weekly', priority: '0.85' },
    { loc: `${origin}/demand`, lastmod: today, changefreq: 'weekly', priority: '0.6' },
    { loc: `${origin}/privacy`, lastmod: today, changefreq: 'monthly', priority: '0.4' },
    { loc: `${origin}/dmca`, lastmod: today, changefreq: 'monthly', priority: '0.4' },
    { loc: `${origin}/terms`, lastmod: today, changefreq: 'monthly', priority: '0.4' },
  ];
  return renderUrlSetXml(urls, false);
}

/**
 * Generates /sitemap-books-:page.xml (paginated approved public books + cover images).
 */
export async function buildBooksSitemapXml(
  cfg: SitemapConfig,
  page: number
): Promise<string | null> {
  if (!Number.isInteger(page) || page < 1 || page > MAX_BOOK_SITEMAP_PAGES) return null;
  const origin = cfg.origin.replace(/\/+$/, '');
  const offset = (page - 1) * SITEMAP_BOOKS_PER_PAGE;

  const books = await fetchSupabaseJson<SitemapBookRow[]>(
    cfg,
    `books?select=id,title,cover_url,updated_at,created_at&status=eq.approved&is_private=eq.false&order=created_at.asc,id.asc&limit=${SITEMAP_BOOKS_PER_PAGE}&offset=${offset}`
  );

  if (page > 1 && (!Array.isArray(books) || books.length === 0)) {
    return null;
  }

  const urls: UrlEntry[] = [];
  const seenSlugs = new Map<string, number>();
  if (Array.isArray(books)) {
    for (const b of books) {
      if (!b?.id) continue;
      const baseSlug = buildCleanBookSlug({ id: b.id, title: b.title });
      const prevCount = seenSlugs.get(baseSlug) || 0;
      const finalSlug = prevCount === 0 ? baseSlug : `${baseSlug}-${prevCount + 1}`;
      seenSlugs.set(baseSlug, prevCount + 1);

      const lastmodRaw = b.updated_at || b.created_at;
      const lastmod = lastmodRaw ? String(lastmodRaw).slice(0, 10) : undefined;
      urls.push({
        loc: `${origin}/book/${encodeURIComponent(finalSlug)}`,
        lastmod,
        changefreq: 'weekly',
        priority: '0.85',
        imageLoc: normalizePublicCoverUrl(b.cover_url, cfg.apiOrigin),
        imageTitle: b.title?.trim() || undefined,
      });
    }
  }

  return renderUrlSetXml(urls, true);
}

/**
 * Generates /sitemap-authors.xml (deduplicated public authors across approved books).
 */
export async function buildAuthorsSitemapXml(cfg: SitemapConfig): Promise<string> {
  const origin = cfg.origin.replace(/\/+$/, '');
  const seen = new Map<string, { name: string; lastmod?: string }>();

  // Fetch up to 5,000 books' author names in parallel batches of 1,000
  const batches = await Promise.all(
    [0, 1000, 2000, 3000, 4000].map((offset) =>
      fetchSupabaseJson<Array<{ author?: string | null; updated_at?: string | null; created_at?: string | null }>>(
        cfg,
        `books?select=author,updated_at,created_at&status=eq.approved&is_private=eq.false&author=not.is.null&order=download_count.desc&limit=1000&offset=${offset}`
      )
    )
  );

  for (const rows of batches) {
    if (!Array.isArray(rows) || rows.length === 0) continue;
    for (const r of rows) {
      const name = r?.author?.trim();
      if (!name) continue;
      const key = name.toLowerCase();
      const rawDate = r.updated_at || r.created_at;
      const lastmod = rawDate ? String(rawDate).slice(0, 10) : undefined;
      const prev = seen.get(key);
      if (!prev) {
        seen.set(key, { name, lastmod });
      } else if (lastmod && (!prev.lastmod || lastmod > prev.lastmod)) {
        prev.lastmod = lastmod;
      }
    }
  }

  const urls: UrlEntry[] = [];
  for (const { name, lastmod } of seen.values()) {
    urls.push({
      loc: `${origin}/author/${encodeURIComponent(name)}`,
      lastmod,
      changefreq: 'weekly',
      priority: '0.75',
    });
  }

  return renderUrlSetXml(urls, false);
}

/**
 * Generates /sitemap-collections.xml (public curated booklists using canonical slugs).
 */
export async function buildCollectionsSitemapXml(cfg: SitemapConfig): Promise<string> {
  const origin = cfg.origin.replace(/\/+$/, '');
  const collections = await fetchSupabaseJson<SitemapCollectionRow[]>(
    cfg,
    'collections?select=id,slug,updated_at,created_at&is_public=eq.true&order=created_at.desc&limit=1000'
  );

  const urls: UrlEntry[] = [];
  if (Array.isArray(collections)) {
    for (const c of collections) {
      const key = c?.slug?.trim() || c?.id;
      if (!key) continue;
      const lastmodRaw = c.updated_at || c.created_at;
      const lastmod = lastmodRaw ? String(lastmodRaw).slice(0, 10) : undefined;
      urls.push({
        loc: `${origin}/collection/${encodeURIComponent(key)}`,
        lastmod,
        changefreq: 'weekly',
        priority: '0.8',
      });
    }
  }

  return renderUrlSetXml(urls, false);
}

/**
 * Dispatches any root-level /sitemap-*.xml request to the matching sub-sitemap generator.
 */
export async function resolveSubSitemapXml(
  pathname: string,
  cfg: SitemapConfig
): Promise<string | null> {
  if (pathname === '/sitemap-pages.xml') {
    return buildPagesSitemapXml(cfg);
  }
  if (pathname === '/sitemap-authors.xml') {
    return buildAuthorsSitemapXml(cfg);
  }
  if (pathname === '/sitemap-collections.xml') {
    return buildCollectionsSitemapXml(cfg);
  }
  const booksMatch = pathname.match(/^\/sitemap-books-(\d+)\.xml$/);
  if (booksMatch) {
    const page = parseInt(booksMatch[1], 10);
    return buildBooksSitemapXml(cfg, page);
  }
  return null;
}
