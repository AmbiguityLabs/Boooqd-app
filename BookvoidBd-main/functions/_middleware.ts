/**
 * Cloudflare Pages Edge SEO Middleware (https://boooqd.com/)
 * - Zero-ID canonical book & reader URLs (/book/:slug, /read/:slug)
 * - Automatic 301 permanent redirects from legacy /book/:uuid, /book/:uuid/:slug, and /read/:uuid
 *   as well as canonical apex host, trailing/duplicate slashes, lowercase prefixes, /home, /index.html, /user/:id
 * - Dynamic Geo-Localized & Bilingual (EN + BN + Regional) SEO metadata, auto-tags, hreflang alternates,
 *   OpenGraph, book:tag metas, Twitter Cards, Schema.org JSON-LD, and semantic <noscript> HTML
 */

import {
  applySeoBundleToHtml,
  buildBookSeoBundle,
  buildHubSeoBundle,
  detectGeoSeoContext,
  type DynamicSeoBundle,
} from '../src/seo/autoTagEngine';
import {
  buildCanonicalBookPath,
  buildCanonicalReadPath,
  normalizePublicCoverUrl,
  parseEmbeddedBookMeta,
  resolvePublicBookByKey,
  resolveSubSitemapXml,
  type PublicBookSeoRow,
} from '../src/seo/sitemapBuilder';

interface PagesEnv {
  VITE_SUPABASE_URL?: string;
  VITE_SUPABASE_ANON_KEY?: string;
  VITE_WORKER_URL?: string;
  APP_URL?: string;
}

interface PagesMiddlewareContext {
  request: Request;
  env: PagesEnv;
  next: () => Promise<Response>;
}

interface PublicCollectionSeoRow {
  id: string;
  slug?: string | null;
  name: string;
  description?: string | null;
  author_focus?: string | null;
}

const DEFAULT_ORIGIN = 'https://boooqd.com';
const DEFAULT_API_ORIGIN = 'https://api.boooqd.com';
const DEFAULT_SUPABASE_URL = 'https://msuetondmaoivismldpy.supabase.co';
const DEFAULT_SUPABASE_ANON_KEY =
  'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Im1zdWV0b25kbWFvaXZpc21sZHB5Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTI5MTgwODMsImV4cCI6MjEwODQ5NDA4M30.WfZtHf2N6mV7uGnXQIVWRbSjK4jEcgPN_z_TrNgMpWo';

const STATIC_ASSET_RE =
  /\.(?:js|mjs|cjs|css|map|png|jpe?g|webp|gif|svg|ico|woff2?|ttf|eot|json|webmanifest|xml|txt|pdf)$/i;

const UUID_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

const PRIVATE_PATHS = new Set(['/admin', '/upload', '/library', '/profile']);

const LOWERCASE_PREFIXES = new Set([
  'browse',
  'collections',
  'authors',
  'demand',
  'admin',
  'upload',
  'library',
  'profile',
  'privacy',
  'dmca',
  'terms',
  'tos',
  'book',
  'read',
  'author',
  'collection',
  'u',
]);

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

function safeDecode(segment: string): string {
  try {
    return decodeURIComponent(segment);
  } catch {
    return segment;
  }
}

function redirect301(targetUrl: string): Response {
  return new Response(null, {
    status: 301,
    headers: {
      Location: targetUrl,
      'Cache-Control': 'public, max-age=3600',
    },
  });
}

async function fetchSupabaseRest<T>(
  supabaseUrl: string,
  anonKey: string,
  restPath: string,
  timeoutMs = 2500
): Promise<T | null> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    const res = await fetch(`${supabaseUrl}/rest/v1/${restPath}`, {
      headers: {
        apikey: anonKey,
        Authorization: `Bearer ${anonKey}`,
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

export async function onRequest(context: PagesMiddlewareContext): Promise<Response> {
  const { request, env, next } = context;

  // Only handle GET/HEAD page navigations
  if (request.method !== 'GET' && request.method !== 'HEAD') {
    return next();
  }

  const url = new URL(request.url);
  const rawPathname = url.pathname;

  // 1. Canonical apex host (301 redirect www.boooqd.com -> https://boooqd.com)
  if (url.hostname === 'www.boooqd.com') {
    url.hostname = 'boooqd.com';
    url.protocol = 'https:';
    return redirect301(url.toString());
  }

  // 1b. Root-level dynamic sub-sitemaps
  if (/^\/sitemap-[a-z0-9-]+\.xml$/i.test(rawPathname)) {
    const lowerSitemapPath = rawPathname.toLowerCase();
    if (lowerSitemapPath !== rawPathname) {
      const dest = new URL(url.toString());
      dest.pathname = lowerSitemapPath;
      return redirect301(dest.toString());
    }
    const envOrigin = env.APP_URL?.trim().replace(/\/+$/, '');
    const smOrigin =
      envOrigin && /^https?:\/\//i.test(envOrigin)
        ? envOrigin
        : url.hostname === 'boooqd.com'
          ? DEFAULT_ORIGIN
          : url.origin;
    const xml = await resolveSubSitemapXml(lowerSitemapPath, {
      origin: smOrigin,
      apiOrigin: (env.VITE_WORKER_URL || DEFAULT_API_ORIGIN).replace(/\/+$/, ''),
      supabaseUrl: (env.VITE_SUPABASE_URL || DEFAULT_SUPABASE_URL).replace(/\/+$/, ''),
      anonKey: env.VITE_SUPABASE_ANON_KEY || DEFAULT_SUPABASE_ANON_KEY,
    });
    if (!xml) {
      return new Response('Not Found', {
        status: 404,
        headers: { 'Content-Type': 'text/plain; charset=utf-8' },
      });
    }
    const isHead = request.method.toUpperCase() === 'HEAD';
    return new Response(isHead ? null : xml, {
      status: 200,
      headers: {
        'Content-Type': 'application/xml; charset=utf-8',
        'Cache-Control': 'public, max-age=600, s-maxage=1800, stale-while-revalidate=3600',
        'X-Robots-Tag': 'noindex, follow',
      },
    });
  }

  // Skip API, sitemap index, system files, and static assets
  if (
    rawPathname.startsWith('/api/') ||
    rawPathname.startsWith('/assets/') ||
    rawPathname === '/sitemap.xml' ||
    rawPathname === '/robots.txt' ||
    rawPathname === '/sw.js' ||
    rawPathname === '/manifest.webmanifest' ||
    (STATIC_ASSET_RE.test(rawPathname) && rawPathname.toLowerCase() !== '/index.html')
  ) {
    return next();
  }

  // 2. Organic URL hygiene 301 redirects
  let normalizedPath = rawPathname.replace(/\/{2,}/g, '/');
  if (normalizedPath.length > 1) {
    normalizedPath = normalizedPath.replace(/\/+$/, '');
  }
  const lowerPath = normalizedPath.toLowerCase();

  if (lowerPath === '/index.html' || lowerPath === '/home') {
    const dest = new URL(url.toString());
    dest.pathname = '/';
    return redirect301(dest.toString());
  }

  if (lowerPath === '/tos') {
    const dest = new URL(url.toString());
    dest.pathname = '/terms';
    return redirect301(dest.toString());
  }

  if (lowerPath.startsWith('/user/')) {
    const rest = normalizedPath.slice('/user/'.length);
    if (rest) {
      const dest = new URL(url.toString());
      dest.pathname = `/u/${rest}`;
      return redirect301(dest.toString());
    }
  }

  const segments = normalizedPath.split('/').filter(Boolean);
  if (segments.length > 0) {
    const firstLower = segments[0].toLowerCase();
    if (LOWERCASE_PREFIXES.has(firstLower) && segments[0] !== firstLower) {
      segments[0] = firstLower;
      normalizedPath = `/${segments.join('/')}`;
    }
  }

  if (normalizedPath !== rawPathname) {
    const dest = new URL(url.toString());
    dest.pathname = normalizedPath;
    return redirect301(dest.toString());
  }

  const envOrigin = env.APP_URL?.trim().replace(/\/+$/, '');
  const origin =
    envOrigin && /^https?:\/\//i.test(envOrigin)
      ? envOrigin
      : url.hostname === 'boooqd.com'
        ? DEFAULT_ORIGIN
        : url.origin;

  const apiOrigin = (env.VITE_WORKER_URL || DEFAULT_API_ORIGIN).replace(/\/+$/, '');
  const supabaseUrl = (env.VITE_SUPABASE_URL || DEFAULT_SUPABASE_URL).replace(/\/+$/, '');
  const anonKey = env.VITE_SUPABASE_ANON_KEY || DEFAULT_SUPABASE_ANON_KEY;
  const defaultImage = `${origin}/og-image.png`;
  const cleanPath = normalizedPath || '/';

  // 3. Resolve dynamic book / reader routes (/book/:slug, /book/:uuid/:slug, /read/:slug, /read/:uuid)
  let preloadedBook: PublicBookSeoRow | null = null;
  let bookRouteMode: 'book' | 'read' | null = null;
  let bookMissingPublic = false;

  const bookMatch = cleanPath.match(/^\/(book|read)\/([^/]+)(?:\/([^/]+))?$/);
  if (bookMatch) {
    bookRouteMode = bookMatch[1] as 'book' | 'read';
    const rawKey = safeDecode(bookMatch[2]);
    const rawThirdSeg = bookMatch[3] ? safeDecode(bookMatch[3]) : null;

    preloadedBook = await resolvePublicBookByKey({ supabaseUrl, anonKey }, rawKey);
    if (!preloadedBook && rawThirdSeg) {
      preloadedBook = await resolvePublicBookByKey({ supabaseUrl, anonKey }, rawThirdSeg);
    }

    if (preloadedBook) {
      const parsedMeta = parseEmbeddedBookMeta(preloadedBook.description);
      const bookSlug = parsedMeta.slug || preloadedBook.slug;
      const canonicalPath =
        bookRouteMode === 'read'
          ? buildCanonicalReadPath(preloadedBook.id, preloadedBook.title, bookSlug)
          : buildCanonicalBookPath(preloadedBook.id, preloadedBook.title, bookSlug);

      // Permanent 301 redirect from legacy /book/:uuid or /book/:uuid/:slug or /read/:uuid -> ID-free clean slug URL
      if (safeDecode(cleanPath) !== safeDecode(canonicalPath)) {
        const dest = new URL(`${origin}${canonicalPath}`);
        dest.search = url.search;
        return redirect301(dest.toString());
      }
    } else {
      bookMissingPublic = true;
    }
  }

  let preloadedCollection: PublicCollectionSeoRow | null = null;
  const collMatch = cleanPath.match(/^\/collection\/([^/]+)$/);
  if (collMatch) {
    const key = safeDecode(collMatch[1]);
    const bySlug = await fetchSupabaseRest<PublicCollectionSeoRow[]>(
      supabaseUrl,
      anonKey,
      `collections?select=id,slug,name,description,author_focus&slug=eq.${encodeURIComponent(key)}&is_public=eq.true&limit=1`
    );
    preloadedCollection = bySlug?.[0] || null;
    if (!preloadedCollection && UUID_RE.test(key)) {
      const byId = await fetchSupabaseRest<PublicCollectionSeoRow[]>(
        supabaseUrl,
        anonKey,
        `collections?select=id,slug,name,description,author_focus&id=eq.${encodeURIComponent(key)}&is_public=eq.true&limit=1`
      );
      preloadedCollection = byId?.[0] || null;
      if (preloadedCollection?.slug && preloadedCollection.slug !== key) {
        const dest = new URL(`${origin}/collection/${encodeURIComponent(preloadedCollection.slug)}`);
        dest.search = url.search;
        return redirect301(dest.toString());
      }
    }
  }

  const response = await next();
  const contentType = response.headers.get('content-type') || '';
  if (!contentType.includes('text/html') || response.status >= 400) {
    return response;
  }

  // Geo & cultural linguistic identity context from Cloudflare request headers
  const cfCountry =
    request.headers.get('cf-ipcountry') ||
    (request as unknown as { cf?: { country?: string } }).cf?.country ||
    null;
  const acceptLang = request.headers.get('accept-language');
  const queryLang = url.searchParams.get('hl') || url.searchParams.get('lang');

  const baseGeo = detectGeoSeoContext({
    countryHeader: cfCountry,
    acceptLanguage: acceptLang,
    queryLang,
  });

  let seoBundle: DynamicSeoBundle = buildHubSeoBundle({
    origin,
    canonicalPath: cleanPath,
    title: STATIC_ROUTE_SEO['/'].title,
    description: STATIC_ROUTE_SEO['/'].description,
    imageUrl: defaultImage,
    geo: baseGeo,
  });
  let responseStatus = response.status;

  if (PRIVATE_PATHS.has(cleanPath)) {
    const labelMap: Record<string, string> = {
      '/admin': 'Moderation | boooqd',
      '/upload': 'Upload | boooqd',
      '/library': 'My Library | boooqd',
      '/profile': 'Profile | boooqd',
    };
    seoBundle = buildHubSeoBundle({
      origin,
      canonicalPath: cleanPath,
      title: labelMap[cleanPath] || 'boooqd',
      description: 'Personal workspace on boooqd.com',
      imageUrl: defaultImage,
      robots: 'noindex, nofollow',
      geo: baseGeo,
    });
  } else if (STATIC_ROUTE_SEO[cleanPath]) {
    const staticEntry = STATIC_ROUTE_SEO[cleanPath];
    const queryCat = url.searchParams.get('cat');
    const queryTag = url.searchParams.get('tag');
    const pageTitle = queryCat
      ? `${queryCat} | boooqd`
      : queryTag
        ? `#${queryTag} | boooqd`
        : staticEntry.title;
    const pageDesc = queryCat
      ? `${queryCat} — ${baseGeo.ctaBrowse}.`
      : queryTag
        ? `Books tagged #${queryTag} — ${baseGeo.ctaBrowse}.`
        : staticEntry.description;

    const staticCanonicalPath =
      cleanPath === '/browse' && queryCat
        ? `/browse?cat=${encodeURIComponent(queryCat)}`
        : cleanPath === '/browse' && queryTag
          ? `/browse?tag=${encodeURIComponent(queryTag)}`
          : cleanPath;

    const staticJsonLd = staticEntry.schemaType
      ? {
          '@context': 'https://schema.org',
          '@graph': [
            {
              '@type': staticEntry.schemaType,
              name: pageTitle,
              description: pageDesc,
              url: `${origin}${staticCanonicalPath}`,
              image: defaultImage,
            },
            {
              '@type': 'BreadcrumbList',
              itemListElement: [
                { '@type': 'ListItem', position: 1, name: 'Home', item: `${origin}/` },
                { '@type': 'ListItem', position: 2, name: pageTitle, item: `${origin}${staticCanonicalPath}` },
              ],
            },
          ],
        }
      : undefined;

    seoBundle = buildHubSeoBundle({
      origin,
      canonicalPath: staticCanonicalPath,
      title: pageTitle,
      description: pageDesc,
      imageUrl: defaultImage,
      entityTitle: queryCat || queryTag || staticEntry.title,
      entityCategory: queryCat,
      geo: baseGeo,
      jsonLd: staticJsonLd,
    });
  } else if (bookRouteMode) {
    if (preloadedBook) {
      const parsedMeta = parseEmbeddedBookMeta(preloadedBook.description);
      const bookGeo = detectGeoSeoContext({
        countryHeader: cfCountry,
        acceptLanguage: acceptLang,
        queryLang,
        bookLanguage: preloadedBook.language,
        textHints: [
          preloadedBook.title,
          preloadedBook.author,
          preloadedBook.category,
          parsedMeta.cleanDescription,
        ],
      });
      const seoImage = normalizePublicCoverUrl(preloadedBook.cover_url, apiOrigin) || defaultImage;

      seoBundle = buildBookSeoBundle(
        {
          id: preloadedBook.id,
          slug: parsedMeta.slug || preloadedBook.slug,
          title: preloadedBook.title,
          author: preloadedBook.author,
          description: parsedMeta.cleanDescription,
          category: preloadedBook.category,
          language: preloadedBook.language,
          coverUrl: seoImage,
          pages: preloadedBook.pages,
          publishedYear: parsedMeta.publishedYear,
          editionLabel: parsedMeta.editionLabel,
          tags: parsedMeta.tags,
          ratingAvg: preloadedBook.rating_avg,
          ratingCount: preloadedBook.rating_count,
        },
        {
          origin,
          mode: bookRouteMode,
          imageUrl: seoImage,
          geo: bookGeo,
        }
      );
    } else if (bookMissingPublic) {
      seoBundle = {
        ...seoBundle,
        robots: 'noindex, nofollow',
      };
      responseStatus = 404;
    } else if (bookRouteMode === 'read') {
      seoBundle = {
        ...seoBundle,
        robots: 'noindex, follow',
      };
    }
  } else if (collMatch) {
    const key = safeDecode(collMatch[1]);
    const displayName = preloadedCollection?.name || key;
    const canonicalCollPath = `/collection/${encodeURIComponent(preloadedCollection?.slug || key)}`;
    const canonicalCollUrl = `${origin}${canonicalCollPath}`;
    const seoDesc = (
      preloadedCollection?.description ||
      `${displayName} curated collection — ${baseGeo.ctaBrowse}`
    )
      .replace(/\s+/g, ' ')
      .trim()
      .slice(0, 165);

    seoBundle = buildHubSeoBundle({
      origin,
      canonicalPath: canonicalCollPath,
      title: `${displayName} — Curated Booklist | boooqd`,
      description: seoDesc,
      imageUrl: defaultImage,
      robots: preloadedCollection
        ? 'index, follow, max-image-preview:large, max-snippet:-1'
        : 'noindex, nofollow',
      entityTitle: displayName,
      entityAuthor: preloadedCollection?.author_focus,
      geo: baseGeo,
      jsonLd: {
        '@context': 'https://schema.org',
        '@graph': [
          {
            '@type': 'CollectionPage',
            name: displayName,
            description: seoDesc,
            url: canonicalCollUrl,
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
  } else {
    const authorMatch = cleanPath.match(/^\/author\/([^/]+)$/);
    if (authorMatch) {
      const authorName = safeDecode(authorMatch[1]);
      const canonicalAuthorPath = `/author/${encodeURIComponent(authorName)}`;
      const canonicalAuthorUrl = `${origin}${canonicalAuthorPath}`;
      const authorGeo = detectGeoSeoContext({
        countryHeader: cfCountry,
        acceptLanguage: acceptLang,
        queryLang,
        textHints: [authorName],
      });

      seoBundle = buildHubSeoBundle({
        origin,
        canonicalPath: canonicalAuthorPath,
        title: `${authorName} — Books & Works | boooqd`,
        description: `Explore books and publications by ${authorName} on boooqd.com.`,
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
    } else {
      const userMatch = cleanPath.match(/^\/u\/([^/]+)$/);
      if (userMatch) {
        const handle = safeDecode(userMatch[1]);
        const canonicalUserPath = `/u/${encodeURIComponent(handle)}`;
        seoBundle = buildHubSeoBundle({
          origin,
          canonicalPath: canonicalUserPath,
          title: `@${handle} — Reader Profile | boooqd`,
          description: `Curated collections & shared books by @${handle} on boooqd.com.`,
          imageUrl: defaultImage,
          ogType: 'profile',
          entityTitle: handle,
          geo: baseGeo,
          jsonLd: {
            '@context': 'https://schema.org',
            '@type': 'ProfilePage',
            url: `${origin}${canonicalUserPath}`,
            name: `${handle} — boooqd`,
          },
        });
      } else {
        seoBundle = {
          ...seoBundle,
          robots: 'noindex, nofollow',
        };
        responseStatus = 404;
      }
    }
  }

  const rawHtml = await response.text();
  const enrichedHtml = applySeoBundleToHtml(rawHtml, seoBundle);

  const headers = new Headers(response.headers);
  headers.delete('content-length');
  headers.set('content-type', 'text/html; charset=utf-8');
  headers.set('Vary', 'Accept-Language, CF-IPCountry');
  if (seoBundle.robots.startsWith('noindex')) {
    headers.set('X-Robots-Tag', seoBundle.robots);
  }

  return new Response(enrichedHtml, {
    status: responseStatus,
    statusText: responseStatus === 404 ? 'Not Found' : response.statusText,
    headers,
  });
}
