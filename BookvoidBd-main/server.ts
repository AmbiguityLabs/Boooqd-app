import express from 'express';
import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';
import { Readable } from 'stream';
import net from 'net';
import compression from 'compression';
import dotenv from 'dotenv';
import { SUPABASE_URL, SUPABASE_ANON_KEY, WORKER_BASE_URL } from './src/api/config.ts';
import {
  applySeoBundleToHtml,
  buildBookSeoBundle,
  buildHubSeoBundle,
  detectGeoSeoContext,
} from './src/seo/autoTagEngine.ts';
import {
  buildCanonicalBookPath,
  buildCanonicalReadPath,
  buildSitemapIndexXml,
  normalizePublicCoverUrl,
  parseEmbeddedBookMeta,
  resolvePublicBookByKey,
  resolveSubSitemapXml,
} from './src/seo/sitemapBuilder.ts';

dotenv.config();

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const ALLOWED_HOSTS = (process.env.PROXY_ALLOWED_HOSTS || 'huggingface.co,hf.co,amazonaws.com,cloudfront.net')
  .split(',')
  .map((s) => s.trim())
  .filter(Boolean);
const ENFORCE_ALLOWLIST = process.env.PROXY_ENFORCE === 'true';

function hostAllowed(h: string): boolean {
  return ALLOWED_HOSTS.some((a) => h === a || h.endsWith('.' + a));
}

function isSafeTarget(raw: string): boolean {
  try {
    const u = new URL(raw);
    if (u.protocol !== 'https:') return false;
    const h = u.hostname.toLowerCase();
    if (h === 'localhost' || h.endsWith('.local') || h.endsWith('.internal')) return false;
    if (net.isIP(h)) return false; // no raw IPs (blocks 127.*, 10.*, 169.254.* …)
    if (!hostAllowed(h)) {
      console.warn('[proxy-upload] host not in allowlist:', h);
      if (ENFORCE_ALLOWLIST) return false;
    }
    return true;
  } catch { return false; }
}

const CRAWLER_UA_RE = /(googlebot|bingbot|slurp|duckduckbot|baiduspider|yandexbot|facebookexternalhit|twitterbot|whatsapp|telegrambot|discordbot|linkedinbot|applebot|crawler|spider)/i;

function getOrigin(req: express.Request): string {
  const envUrl = process.env.APP_URL?.trim().replace(/\/+$/, '');
  if (envUrl && /^https?:\/\//i.test(envUrl)) return envUrl;
  const proto = (req.headers['x-forwarded-proto'] as string)?.split(',')[0]?.trim() || req.protocol || 'https';
  const host = (req.headers['x-forwarded-host'] as string)?.split(',')[0]?.trim() || req.headers.host || 'localhost:3000';
  return `${proto}://${host}`;
}

const PRIVATE_SEO_PATHS = new Set(['/admin', '/upload', '/library', '/profile']);

const STATIC_ROUTE_SEO: Record<string, { title: string; description: string; schemaType?: 'CollectionPage' | 'WebPage' }> = {
  '/': {
    title: 'boooqd — Read Books & Digital Publications Online',
    description:
      'Discover and read Bangla and international books, science magazines, classics, and curated booklists online with instant reader access on boooqd.com.',
  },
  '/browse': {
    title: 'Browse Books, Topics & Languages | boooqd',
    description:
      'Explore Bangla and international books by topic, author, language, and reader ratings in the searchable digital catalog on boooqd.com.',
    schemaType: 'CollectionPage',
  },
  '/collections': {
    title: 'Curated Booklists & Series | boooqd',
    description:
      'Explore reader-curated booklists, author archives, and multi-volume series organized for focused online reading on boooqd.com.',
    schemaType: 'CollectionPage',
  },
  '/authors': {
    title: 'Authors Directory & Works | boooqd',
    description:
      'Discover writers, poets, scientists, and educators archived on boooqd.com with complete bibliographies and readable editions.',
    schemaType: 'CollectionPage',
  },
  '/demand': {
    title: 'Community Book Requests | boooqd',
    description:
      'Request missing books and vote for community-requested publications to help prioritize additions to the boooqd digital archive.',
    schemaType: 'CollectionPage',
  },
  '/privacy': {
    title: 'Privacy Policy | boooqd',
    description:
      'Read the Privacy Policy for boooqd.com detailing how account data, reading preferences, and browser storage are handled responsibly.',
    schemaType: 'WebPage',
  },
  '/dmca': {
    title: 'DMCA Notice | boooqd',
    description:
      'Review the DMCA and Copyright Policy for boooqd.com, including clear instructions for submitting takedown notices and rights inquiries.',
    schemaType: 'WebPage',
  },
  '/terms': {
    title: 'Terms of Service | boooqd',
    description:
      'Read the Terms of Service for boooqd.com covering acceptable platform usage, user contributions, and community guidelines.',
    schemaType: 'WebPage',
  },
};

const UUID_SERVER_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

interface PublicCollectionSeoRow {
  id: string;
  slug?: string | null;
  name: string;
  description?: string | null;
  author_focus?: string | null;
}

async function fetchCollectionForSeo(key: string): Promise<PublicCollectionSeoRow | null> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 2500);
  try {
    const filter = UUID_SERVER_RE.test(key)
      ? `id=eq.${encodeURIComponent(key)}`
      : `slug=eq.${encodeURIComponent(key)}`;
    const res = await fetch(
      `${SUPABASE_URL.replace(/\/+$/, '')}/rest/v1/collections?select=id,slug,name,description,author_focus&${filter}&is_public=eq.true&limit=1`,
      {
        headers: {
          apikey: SUPABASE_ANON_KEY,
          Authorization: `Bearer ${SUPABASE_ANON_KEY}`,
          Accept: 'application/json',
        },
        signal: controller.signal,
      }
    );
    if (!res.ok) return null;
    const rows = (await res.json()) as PublicCollectionSeoRow[];
    return rows?.[0] || null;
  } catch {
    return null;
  } finally {
    clearTimeout(timer);
  }
}

function safeDecode(segment: string): string {
  try {
    return decodeURIComponent(segment);
  } catch {
    return segment;
  }
}

function getRequestGeoContext(
  req: express.Request,
  extra?: { bookLanguage?: string | null; textHints?: Array<string | null | undefined> }
) {
  const countryHeader =
    (req.headers['cf-ipcountry'] as string | undefined) ||
    (req.headers['x-vercel-ip-country'] as string | undefined) ||
    (req.headers['x-country-code'] as string | undefined) ||
    null;
  const acceptLanguage = (req.headers['accept-language'] as string | undefined) || null;
  const queryLang =
    (typeof req.query?.hl === 'string' ? req.query.hl : null) ||
    (typeof req.query?.lang === 'string' ? req.query.lang : null);

  return detectGeoSeoContext({
    countryHeader,
    acceptLanguage,
    queryLang,
    bookLanguage: extra?.bookLanguage,
    textHints: extra?.textHints,
  });
}

async function resolveCanonicalRedirectForRequest(req: express.Request): Promise<string | null> {
  const rawPath = req.path || '/';
  const lowerPath = rawPath.toLowerCase();

  if (lowerPath === '/home' || lowerPath === '/index.html') {
    const q = req.originalUrl.includes('?') ? req.originalUrl.slice(req.originalUrl.indexOf('?')) : '';
    return `/${q}`;
  }
  if (lowerPath === '/tos') {
    return '/terms';
  }
  if (lowerPath.startsWith('/user/')) {
    const rest = rawPath.slice('/user/'.length);
    if (rest) return `/u/${rest}`;
  }

  const bookMatch = rawPath.match(/^\/(book|read)\/([^/]+)(?:\/([^/]+))?\/?$/i);
  if (bookMatch) {
    const mode = bookMatch[1].toLowerCase() as 'book' | 'read';
    const rawKey = safeDecode(bookMatch[2]);
    const extraSlug = bookMatch[3] ? safeDecode(bookMatch[3]) : null;
    const book =
      (await resolvePublicBookByKey(
        { supabaseUrl: SUPABASE_URL, anonKey: SUPABASE_ANON_KEY },
        rawKey
      )) ||
      (extraSlug
        ? await resolvePublicBookByKey(
            { supabaseUrl: SUPABASE_URL, anonKey: SUPABASE_ANON_KEY },
            extraSlug
          )
        : null);

    if (book) {
      const meta = parseEmbeddedBookMeta(book.description);
      const bookSlug = meta.slug || book.slug;
      const canonicalPath =
        mode === 'read'
          ? buildCanonicalReadPath(book.id, book.title, bookSlug)
          : buildCanonicalBookPath(book.id, book.title, bookSlug);

      const cleanReqPath = rawPath.replace(/\/+$/, '');
      if (safeDecode(cleanReqPath) !== safeDecode(canonicalPath)) {
        const q = req.originalUrl.includes('?') ? req.originalUrl.slice(req.originalUrl.indexOf('?')) : '';
        return `${canonicalPath}${q}`;
      }
    }
  }

  return null;
}

async function injectRouteSeoHtml(
  html: string,
  req: express.Request
): Promise<{ html: string; robots: string }> {
  const origin = getOrigin(req);
  const reqPath = (req.path || '/').replace(/\/+$/, '') || '/';
  const defaultImage = `${origin}/og-image.png`;
  const baseGeo = getRequestGeoContext(req);

  if (PRIVATE_SEO_PATHS.has(reqPath)) {
    const bundle = buildHubSeoBundle({
      origin,
      canonicalPath: reqPath,
      title: `${reqPath.slice(1).toUpperCase()} | boooqd`,
      description: 'Personal workspace on boooqd.com',
      imageUrl: defaultImage,
      robots: 'noindex, nofollow',
      geo: baseGeo,
    });
    return { html: applySeoBundleToHtml(html, bundle), robots: bundle.robots };
  }

  const bookMatch = reqPath.match(/^\/(book|read)\/([^/]+)(?:\/([^/]+))?$/i);
  if (bookMatch) {
    const mode = bookMatch[1].toLowerCase() as 'book' | 'read';
    const rawKey = safeDecode(bookMatch[2]);
    const extraSlug = bookMatch[3] ? safeDecode(bookMatch[3]) : null;
    const book =
      (await resolvePublicBookByKey(
        { supabaseUrl: SUPABASE_URL, anonKey: SUPABASE_ANON_KEY },
        rawKey
      )) ||
      (extraSlug
        ? await resolvePublicBookByKey(
            { supabaseUrl: SUPABASE_URL, anonKey: SUPABASE_ANON_KEY },
            extraSlug
          )
        : null);

    if (book) {
      const meta = parseEmbeddedBookMeta(book.description);
      const bookGeo = getRequestGeoContext(req, {
        bookLanguage: book.language,
        textHints: [book.title, book.author, book.category, meta.cleanDescription],
      });
      const seoImage = normalizePublicCoverUrl(book.cover_url, WORKER_BASE_URL) || defaultImage;
      const bundle = buildBookSeoBundle(
        {
          id: book.id,
          slug: meta.slug || book.slug,
          title: book.title,
          author: book.author,
          description: meta.cleanDescription,
          category: book.category,
          language: book.language,
          coverUrl: seoImage,
          pages: book.pages,
          publishedYear: meta.publishedYear,
          editionLabel: meta.editionLabel,
          tags: meta.tags,
          ratingAvg: book.rating_avg,
          ratingCount: book.rating_count,
        },
        {
          origin,
          mode,
          imageUrl: seoImage,
          geo: bookGeo,
        }
      );
      return { html: applySeoBundleToHtml(html, bundle), robots: bundle.robots };
    }
  }

  const collMatch = reqPath.match(/^\/collection\/([^/]+)$/i);
  if (collMatch) {
    const key = safeDecode(collMatch[1]);
    const coll = await fetchCollectionForSeo(key);
    const displayName = coll?.name || key;
    const canonicalCollPath = `/collection/${encodeURIComponent(coll?.slug || key)}`;
    const canonicalCollUrl = `${origin}${canonicalCollPath}`;
    const seoDesc = (
      coll?.description ||
      `Explore ${displayName}, a reader-curated booklist and reading playlist with organized editions on boooqd.com.`
    )
      .replace(/\s+/g, ' ')
      .trim()
      .slice(0, 160);
    const bundle = buildHubSeoBundle({
      origin,
      canonicalPath: canonicalCollPath,
      title: `${displayName} — Curated Booklist | boooqd`,
      description: seoDesc,
      imageUrl: defaultImage,
      robots: coll
        ? 'index, follow, max-image-preview:large, max-snippet:-1'
        : 'noindex, nofollow',
      entityTitle: displayName,
      entityAuthor: coll?.author_focus,
      geo: baseGeo,
      jsonLd: {
        '@context': 'https://schema.org',
        '@graph': [
          {
            '@type': 'CollectionPage',
            name: displayName,
            description: seoDesc,
            url: canonicalCollUrl,
            image: defaultImage,
          },
          {
            '@type': 'BreadcrumbList',
            itemListElement: [
              { '@type': 'ListItem', position: 1, name: 'Home', item: `${origin}/` },
              { '@type': 'ListItem', position: 2, name: 'Collections', item: `${origin}/collections` },
              { '@type': 'ListItem', position: 3, name: displayName, item: canonicalCollUrl },
            ],
          },
        ],
      },
    });
    return { html: applySeoBundleToHtml(html, bundle), robots: bundle.robots };
  }

  const authorMatch = reqPath.match(/^\/author\/([^/]+)$/i);
  if (authorMatch) {
    const authorName = safeDecode(authorMatch[1]);
    const canonicalAuthorPath = `/author/${encodeURIComponent(authorName)}`;
    const canonicalAuthorUrl = `${origin}${canonicalAuthorPath}`;
    const authorGeo = getRequestGeoContext(req, { textHints: [authorName] });
    const bundle = buildHubSeoBundle({
      origin,
      canonicalPath: canonicalAuthorPath,
      title: `${authorName} — Books & Works | boooqd`,
      description: `Explore books, bibliography, editions, and digital publications by ${authorName} in the boooqd digital archive.`,
      imageUrl: defaultImage,
      ogType: 'profile',
      entityTitle: authorName,
      entityAuthor: authorName,
      geo: authorGeo,
      jsonLd: {
        '@context': 'https://schema.org',
        '@graph': [
          {
            '@type': 'Person',
            name: authorName,
            url: canonicalAuthorUrl,
            image: defaultImage,
          },
          {
            '@type': 'BreadcrumbList',
            itemListElement: [
              { '@type': 'ListItem', position: 1, name: 'Home', item: `${origin}/` },
              { '@type': 'ListItem', position: 2, name: 'Authors', item: `${origin}/authors` },
              { '@type': 'ListItem', position: 3, name: authorName, item: canonicalAuthorUrl },
            ],
          },
        ],
      },
    });
    return { html: applySeoBundleToHtml(html, bundle), robots: bundle.robots };
  }

  const userMatch = reqPath.match(/^\/u\/([^/]+)$/i);
  if (userMatch) {
    const handle = safeDecode(userMatch[1]);
    const canonicalUserPath = `/u/${encodeURIComponent(handle)}`;
    const desc = `Discover curated booklists, shared books, and reading contributions by @${handle} on boooqd.com.`;
    const bundle = buildHubSeoBundle({
      origin,
      canonicalPath: canonicalUserPath,
      title: `@${handle} — Reader Profile | boooqd`,
      description: desc,
      imageUrl: defaultImage,
      ogType: 'profile',
      entityTitle: handle,
      geo: baseGeo,
      jsonLd: {
        '@context': 'https://schema.org',
        '@type': 'ProfilePage',
        url: `${origin}${canonicalUserPath}`,
        name: `${handle} — boooqd`,
        description: desc,
      },
    });
    return { html: applySeoBundleToHtml(html, bundle), robots: bundle.robots };
  }

  const staticMeta = STATIC_ROUTE_SEO[reqPath] || STATIC_ROUTE_SEO['/'];
  const qCat = typeof req.query?.cat === 'string' ? req.query.cat : '';
  const qTag = typeof req.query?.tag === 'string' ? req.query.tag : '';
  const title = qCat
    ? `${qCat} Books & Archive | boooqd`
    : qTag
      ? `#${qTag} Books | boooqd`
      : staticMeta.title;
  const description = qCat
    ? `Browse and read ${qCat} books, magazines, and community editions sorted by popularity and reader ratings on boooqd.com.`
    : qTag
      ? `Discover books and digital publications tagged #${qTag} in the searchable catalog on boooqd.com.`
      : staticMeta.description;
  const canonicalStaticPath =
    reqPath === '/browse' && qCat
      ? `/browse?cat=${encodeURIComponent(qCat)}`
      : reqPath === '/browse' && qTag
        ? `/browse?tag=${encodeURIComponent(qTag)}`
        : reqPath;

  const staticJsonLd = staticMeta.schemaType
    ? {
        '@context': 'https://schema.org',
        '@graph': [
          {
            '@type': staticMeta.schemaType,
            name: title,
            description,
            url: `${origin}${canonicalStaticPath}`,
            image: defaultImage,
          },
          {
            '@type': 'BreadcrumbList',
            itemListElement: [
              { '@type': 'ListItem', position: 1, name: 'Home', item: `${origin}/` },
              { '@type': 'ListItem', position: 2, name: title, item: `${origin}${canonicalStaticPath}` },
            ],
          },
        ],
      }
    : undefined;

  const bundle = buildHubSeoBundle({
    origin,
    canonicalPath: canonicalStaticPath,
    title,
    description,
    imageUrl: defaultImage,
    entityTitle: qCat || qTag || staticMeta.title,
    entityCategory: qCat || null,
    geo: baseGeo,
    jsonLd: staticJsonLd,
  });
  return { html: applySeoBundleToHtml(html, bundle), robots: bundle.robots };
}

async function startServer() {
  const app = express();
  const PORT = Number(process.env.PORT) || 3000;
  const isProd = process.env.NODE_ENV === 'production';

  app.set('trust proxy', 1);

  // 1. Force HTTPS in production
  app.use((req, res, next) => {
    if (isProd) {
      const proto = req.headers['x-forwarded-proto'];
      if (proto && proto !== 'https') {
        const host = req.headers.host;
        return res.redirect(301, `https://${host}${req.url}`);
      }
    }
    next();
  });

  // 2. Comprehensive Security Headers
  app.use((_req, res, next) => {
    res.setHeader('Strict-Transport-Security', 'max-age=31536000; includeSubDomains; preload');
    res.setHeader('X-Content-Type-Options', 'nosniff');
    res.setHeader('X-XSS-Protection', '1; mode=block');
    res.setHeader('Referrer-Policy', 'strict-origin-when-cross-origin');
    res.setHeader('Permissions-Policy', 'camera=(), microphone=(), geolocation=()');
    next();
  });

  // 3. In-memory IP rate limiter to stop spam/abuse with auto-cleanup
  const rateLimitMap = new Map<string, { count: number; resetAt: number }>();
  setInterval(() => {
    const now = Date.now();
    for (const [k, v] of rateLimitMap) {
      if (now > v.resetAt) rateLimitMap.delete(k);
    }
  }, 60_000).unref();

  app.use('/api/', (req, res, next) => {
    if (req.path === '/proxy-upload') return next(); // Handled by dedicated concurrency limiter
    const ip = req.ip || (req.headers['x-forwarded-for'] as string)?.split(',')[0]?.trim() || req.socket.remoteAddress || 'unknown';
    const now = Date.now();
    const entry = rateLimitMap.get(ip);

    if (!entry || now > entry.resetAt) {
      rateLimitMap.set(ip, { count: 1, resetAt: now + 60_000 });
      return next();
    }

    entry.count += 1;
    // Allow up to 120 requests per minute per IP for API operations
    if (entry.count > 120) {
      return res.status(429).json({ error: 'Too many requests. Please try again shortly.' });
    }
    next();
  });

  app.use(compression({
    filter: (req, res) => !req.path.startsWith('/api/') && compression.filter(req, res), // never touch PDF/range streams
  }));

  // Upload Proxy Concurrency Limiter
  let activeUploads = 0;
  const MAX_ACTIVE_UPLOADS = Number(process.env.MAX_ACTIVE_UPLOADS) || 6;

  // Endpoint to proxy Hugging Face Git LFS upload chunks
  // Uses raw buffer to ensure exact Content-Length is sent without chunked encoding corruption
  app.put(
    '/api/proxy-upload',
    (req, res, next) => {
      const sfs = req.headers['sec-fetch-site'];
      if (sfs && sfs !== 'same-origin') return res.status(403).json({ error: 'Forbidden' });
      if (activeUploads >= MAX_ACTIVE_UPLOADS) {
        res.setHeader('Retry-After', '3');
        return res.status(503).json({ error: 'busy' });
      }
      activeUploads++;
      let done = false;
      const release = () => {
        if (!done) {
          done = true;
          activeUploads--;
        }
      };
      res.on('finish', release);
      res.on('close', release);
      next();
    },
    express.raw({ limit: '128mb', type: () => true }),
    async (req, res) => {
    const targetUrl = (req.query.targetUrl as string) || (req.headers['x-target-url'] as string);
    if (!targetUrl || !isSafeTarget(targetUrl)) {
      return res.status(400).json({ error: 'Invalid upload target' });
    }

    try {
      const forwardHeaders: Record<string, string> = {};

      // 1. Forward safe plan headers passed from client (strip hop-by-hop & privileged headers)
      const rawForward = req.headers['x-forward-headers'];
      if (typeof rawForward === 'string' && rawForward.length <= 8192) {
        try {
          const parsed = JSON.parse(rawForward);
          if (parsed && typeof parsed === 'object' && !Array.isArray(parsed)) {
            const BLOCKED_HEADERS = new Set([
              'host', 'content-length', 'connection', 'transfer-encoding', 'keep-alive',
              'upgrade', 'te', 'trailer', 'expect', 'origin', 'referer', 'cookie',
              'user-agent', 'accept-encoding', 'authorization',
            ]);
            for (const [k, v] of Object.entries(parsed)) {
              const lk = k.toLowerCase();
              if (
                BLOCKED_HEADERS.has(lk) ||
                lk.startsWith('cf-') ||
                lk.startsWith('x-forwarded') ||
                lk.startsWith('proxy-')
              ) {
                continue;
              }
              if (v === null || v === undefined || typeof v === 'object') continue;
              forwardHeaders[k] = String(v);
            }
          }
        } catch (e) {
          console.warn('Could not parse x-forward-headers:', e);
        }
      }

      // 2. Set Content-Type
      if (!forwardHeaders['Content-Type']) {
        forwardHeaders['Content-Type'] = (req.headers['content-type'] as string) || 'application/octet-stream';
      }

      // 3. Obtain body as Buffer or stream fallback
      const bodyBuffer = Buffer.isBuffer(req.body) ? req.body : null;

      let hfRes: Response;
      if (bodyBuffer && bodyBuffer.length > 0) {
        forwardHeaders['Content-Length'] = String(bodyBuffer.length);
        hfRes = await fetch(targetUrl, {
          method: 'PUT',
          headers: forwardHeaders,
          body: bodyBuffer as unknown as BodyInit,
        });
      } else {
        if (req.headers['content-length']) {
          forwardHeaders['Content-Length'] = req.headers['content-length'] as string;
        }
        const webStream = Readable.toWeb(req) as unknown as BodyInit;
        hfRes = await fetch(targetUrl, {
          method: 'PUT',
          headers: forwardHeaders,
          body: webStream,
          ...({ duplex: 'half' } as Record<string, unknown>),
        });
      }

      const etag = hfRes.headers.get('etag');
      if (etag) {
        res.setHeader('ETag', etag);
        res.setHeader('Access-Control-Expose-Headers', 'ETag');
      }

      if (!hfRes.ok) {
        const errorText = await hfRes.text();
        console.warn(`Hugging Face proxy upload returned status ${hfRes.status}:`, errorText);
        return res.status(hfRes.status).send(errorText);
      }

      res.status(hfRes.status).end();
    } catch (err: any) {
      console.error('Proxy upload exception:', err);
      res.status(502).json({ error: err.message || 'Proxy upload to storage failed' });
    }
  });

  // Basic API Health check
  app.get('/api/health', (_req, res) => {
    res.json({ ok: true, timestamp: new Date().toISOString() });
  });

  // Crawler robots.txt with absolute Sitemap URL
  app.get('/robots.txt', (req, res) => {
    const origin = getOrigin(req);
    res.setHeader('Content-Type', 'text/plain; charset=utf-8');
    res.setHeader('Cache-Control', 'public, max-age=3600');
    res.send(
      `User-agent: *\nAllow: /\nDisallow: /api/\nDisallow: /admin\nDisallow: /upload\nDisallow: /library\nDisallow: /profile\n\nSitemap: ${origin}/sitemap.xml\n`
    );
  });

  // Dynamic scalable Sitemap Index (/sitemap.xml) & root sub-sitemaps (/sitemap-*.xml)
  const sitemapCache = new Map<string, { xml: string; expiresAt: number }>();

  app.get('/sitemap.xml', async (req, res) => {
    const origin = getOrigin(req);
    const cacheKey = `${origin}/sitemap.xml`;
    const now = Date.now();
    const cached = sitemapCache.get(cacheKey);
    if (cached && now < cached.expiresAt) {
      res.setHeader('Content-Type', 'application/xml; charset=utf-8');
      res.setHeader('Cache-Control', 'public, max-age=600');
      return res.send(cached.xml);
    }

    const xml = await buildSitemapIndexXml({
      origin,
      apiOrigin: WORKER_BASE_URL,
      supabaseUrl: SUPABASE_URL,
      anonKey: SUPABASE_ANON_KEY,
    });

    sitemapCache.set(cacheKey, { xml, expiresAt: now + 600_000 });
    res.setHeader('Content-Type', 'application/xml; charset=utf-8');
    res.setHeader('Cache-Control', 'public, max-age=600');
    res.send(xml);
  });

  app.get(/^\/sitemap-([a-z0-9-]+)\.xml$/i, async (req, res) => {
    const origin = getOrigin(req);
    const lowerPath = req.path.toLowerCase();
    if (lowerPath !== req.path) {
      return res.redirect(301, lowerPath);
    }
    const cacheKey = `${origin}${lowerPath}`;
    const now = Date.now();
    const cached = sitemapCache.get(cacheKey);
    if (cached && now < cached.expiresAt) {
      res.setHeader('Content-Type', 'application/xml; charset=utf-8');
      res.setHeader('Cache-Control', 'public, max-age=600');
      return res.send(cached.xml);
    }

    const xml = await resolveSubSitemapXml(lowerPath, {
      origin,
      apiOrigin: WORKER_BASE_URL,
      supabaseUrl: SUPABASE_URL,
      anonKey: SUPABASE_ANON_KEY,
    });
    if (!xml) {
      return res.status(404).type('text/plain').send('Not Found');
    }

    sitemapCache.set(cacheKey, { xml, expiresAt: now + 600_000 });
    res.setHeader('Content-Type', 'application/xml; charset=utf-8');
    res.setHeader('Cache-Control', 'public, max-age=600');
    res.send(xml);
  });

  // Organic 301 canonical redirects (strips UUIDs from /book/:uuid/... & /read/:uuid)
  app.use(async (req, res, next) => {
    if (
      (req.method === 'GET' || req.method === 'HEAD') &&
      !req.path.startsWith('/api/') &&
      !req.path.startsWith('/assets/') &&
      !req.path.startsWith('/@') &&
      !req.path.startsWith('/src/')
    ) {
      try {
        const redirectTarget = await resolveCanonicalRedirectForRequest(req);
        if (redirectTarget) {
          return res.redirect(301, redirectTarget);
        }
      } catch {
        // Proceed gracefully on transient errors
      }
    }
    next();
  });

  if (!isProd) {
    const { createServer: createViteServer } = await import('vite');
    const vite = await createViteServer({
      server: {
        middlewareMode: true,
      },
      appType: 'spa',
    });

    // Enrich HTML metadata for crawlers/link-previews even in dev mode
    app.use(async (req, res, next) => {
      const ua = String(req.headers['user-agent'] || '');
      const acceptsHtml = String(req.headers.accept || '').includes('text/html');
      if (
        req.method === 'GET' &&
        CRAWLER_UA_RE.test(ua) &&
        (acceptsHtml || !req.path.includes('.')) &&
        !req.path.startsWith('/api/') &&
        !req.path.startsWith('/@') &&
        !req.path.startsWith('/src/')
      ) {
        try {
          const rawTemplate = fs.readFileSync(path.resolve(__dirname, 'index.html'), 'utf-8');
          const viteHtml = await vite.transformIndexHtml(req.originalUrl, rawTemplate);
          const { html: enriched, robots } = await injectRouteSeoHtml(viteHtml, req);
          res.setHeader('Vary', 'Accept-Language, CF-IPCountry');
          if (robots.startsWith('noindex')) res.setHeader('X-Robots-Tag', robots);
          res.status(200).setHeader('Content-Type', 'text/html; charset=utf-8').end(enriched);
          return;
        } catch (err) {
          return next(err);
        }
      }
      next();
    });

    app.use(vite.middlewares);
  } else {
    const distPath = path.resolve(__dirname, 'dist');
    const distIndexPath = path.resolve(distPath, 'index.html');
    let cachedIndexHtml: string | null = null;
    try {
      cachedIndexHtml = fs.readFileSync(distIndexPath, 'utf-8');
    } catch {
      cachedIndexHtml = null;
    }

    app.use(express.static(distPath, {
      index: false,
      setHeaders: (res, p) => {
        const fileName = path.basename(p);
        const isRevalidated = fileName === 'sw.js' || fileName === 'index.html' || fileName === 'manifest.webmanifest';
        res.setHeader(
          'Cache-Control',
          p.includes(`${path.sep}assets${path.sep}`)
            ? 'public, max-age=31536000, immutable'
            : isRevalidated
              ? 'no-cache'
              : 'public, max-age=3600'
        );
      },
    }));

    app.get('*', async (req, res) => {
      res.setHeader('Cache-Control', 'no-cache');
      res.setHeader('Vary', 'Accept-Language, CF-IPCountry');
      const template = cachedIndexHtml || fs.readFileSync(distIndexPath, 'utf-8');
      try {
        const { html: enriched, robots } = await injectRouteSeoHtml(template, req);
        if (robots.startsWith('noindex')) res.setHeader('X-Robots-Tag', robots);
        res.status(200).setHeader('Content-Type', 'text/html; charset=utf-8').send(enriched);
      } catch {
        res.sendFile(distIndexPath);
      }
    });
  }

  app.listen(PORT, '0.0.0.0', () => {
    console.log(`boooqd server running on http://0.0.0.0:${PORT} (${isProd ? 'production' : 'development'})`);
  });
}

startServer().catch((err) => {
  console.error('Fatal error starting server:', err);
  process.exit(1);
});
