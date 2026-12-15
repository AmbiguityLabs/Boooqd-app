/**
 * Client-Side SEO Metadata & Schema.org JSON-LD Synchronizer
 * Keeps <title>, meta description, dynamic bilingual keywords, geo region/locale tags,
 * robots, canonical, per-route hreflang alternates, OpenGraph, book:tag metas, Twitter Cards,
 * and structured JSON-LD (Book, BreadcrumbList, CollectionPage, Person) in sync across SPA navigation.
 */

import type { Book } from '../types';
import { normalizeWorkerCoverUrl } from '../api/config';
import {
  buildBookSeoBundle,
  buildHreflangsForCanonical,
  detectGeoSeoContext,
  generateNaturalSeoTags,
} from '../seo/autoTagEngine';
import { buildAbsoluteUrl, buildAuthorPath, buildBookPath, buildCollectionPath } from './router';

export interface RouteSeoPayload {
  title: string;
  description: string;
  canonicalPath: string;
  ogType?: 'website' | 'book' | 'profile';
  image?: string | null;
  noindex?: boolean;
  uiLang?: 'en' | 'bn';
  book?: Book | null;
  entityTitle?: string | null;
  entityAuthor?: string | null;
  entityCategory?: string | null;
  jsonLd?: Record<string, unknown> | null;
}

const ROUTE_JSONLD_ID = 'boooqd-route-jsonld';

function upsertMeta(attr: 'name' | 'property' | 'http-equiv', key: string, content: string): void {
  if (typeof document === 'undefined') return;
  let el = document.querySelector(`meta[${attr}="${key}"]`) as HTMLMetaElement | null;
  if (!el) {
    el = document.createElement('meta');
    el.setAttribute(attr, key);
    document.head.appendChild(el);
  }
  if (el.getAttribute('content') !== content) {
    el.setAttribute('content', content);
  }
}

function removeMeta(attr: 'name' | 'property', key: string): void {
  if (typeof document === 'undefined') return;
  document.querySelectorAll(`meta[${attr}="${key}"]`).forEach((el) => el.remove());
}

function syncMultiMeta(property: string, values: string[]): void {
  if (typeof document === 'undefined') return;
  document.querySelectorAll(`meta[property="${property}"]`).forEach((el) => el.remove());
  for (const val of values) {
    if (!val) continue;
    const el = document.createElement('meta');
    el.setAttribute('property', property);
    el.setAttribute('content', val);
    document.head.appendChild(el);
  }
}

function syncHreflangLinks(canonicalHref: string): void {
  if (typeof document === 'undefined') return;
  const entries = buildHreflangsForCanonical(canonicalHref);
  document.querySelectorAll('link[rel="alternate"][hreflang]').forEach((el) => el.remove());
  for (const entry of entries) {
    const link = document.createElement('link');
    link.rel = 'alternate';
    link.setAttribute('hreflang', entry.hreflang);
    link.href = entry.href;
    document.head.appendChild(link);
  }
}

function upsertCanonical(href: string): void {
  if (typeof document === 'undefined') return;
  let el = document.querySelector('link[rel="canonical"]') as HTMLLinkElement | null;
  if (!el) {
    el = document.createElement('link');
    el.rel = 'canonical';
    document.head.appendChild(el);
  }
  if (el.href !== href) {
    el.href = href;
  }
}

function upsertRouteJsonLd(data: Record<string, unknown> | null | undefined): void {
  if (typeof document === 'undefined') return;
  const existing = document.getElementById(ROUTE_JSONLD_ID);
  if (!data) {
    existing?.remove();
    return;
  }
  const script = existing || document.createElement('script');
  script.id = ROUTE_JSONLD_ID;
  script.setAttribute('type', 'application/ld+json');
  script.textContent = JSON.stringify(data);
  if (!existing) {
    document.head.appendChild(script);
  }
}

export function applyRouteSeo(payload: RouteSeoPayload): void {
  if (typeof document === 'undefined') return;

  const browserLangs =
    typeof navigator !== 'undefined'
      ? (navigator.languages?.join(',') || navigator.language || null)
      : null;

  const canonicalHref = buildAbsoluteUrl(payload.canonicalPath);
  const normalizedImg = normalizeWorkerCoverUrl(payload.image || payload.book?.cover_url);
  const ogImage =
    normalizedImg && /^https?:\/\//i.test(normalizedImg)
      ? normalizedImg
      : buildAbsoluteUrl('/og-image.png');

  if (payload.book) {
    const b = payload.book;
    const geo = detectGeoSeoContext({
      acceptLanguage: browserLangs,
      uiLang: payload.uiLang,
      bookLanguage: b.language,
      textHints: [b.title, b.author, b.category, b.description],
    });
    const origin =
      typeof window !== 'undefined' ? window.location.origin : 'https://boooqd.com';
    const bundle = buildBookSeoBundle(
      {
        id: b.id,
        slug: b.slug,
        title: b.title,
        author: b.author,
        description: b.description,
        category: b.category,
        language: b.language,
        coverUrl: ogImage,
        pages: b.pages,
        publishedYear: b.published_year,
        editionLabel: b.edition_label,
        tags: b.tags,
        ratingAvg: b.rating_avg,
        ratingCount: b.rating_count,
        isPrivate: b.is_private,
      },
      {
        origin,
        mode: payload.canonicalPath.startsWith('/read/') ? 'read' : 'book',
        imageUrl: ogImage,
        geo,
      }
    );

    const finalTitle = payload.title || bundle.title;
    const finalDesc = (payload.description || bundle.description).replace(/\s+/g, ' ').trim().slice(0, 160);
    const robotsContent = payload.noindex ? 'noindex, nofollow' : bundle.robots;

    document.documentElement.lang = bundle.htmlLang;
    document.title = finalTitle;
    upsertCanonical(bundle.canonicalUrl);
    syncHreflangLinks(bundle.canonicalUrl);

    upsertMeta('name', 'description', finalDesc);
    upsertMeta('name', 'keywords', bundle.keywords);
    upsertMeta('name', 'robots', robotsContent);
    upsertMeta('name', 'geo.region', bundle.geoRegion);
    upsertMeta('name', 'geo.placename', bundle.geoPlacename);
    upsertMeta('http-equiv', 'content-language', bundle.contentLanguage);

    upsertMeta('property', 'og:site_name', 'boooqd');
    upsertMeta('property', 'og:type', 'book');
    upsertMeta('property', 'og:locale', bundle.ogLocale);
    syncMultiMeta('og:locale:alternate', bundle.ogLocaleAlternates);
    syncMultiMeta('book:tag', bundle.bookTags);
    upsertMeta('property', 'og:title', finalTitle);
    upsertMeta('property', 'og:description', finalDesc);
    upsertMeta('property', 'og:url', bundle.canonicalUrl);
    upsertMeta('property', 'og:image', ogImage);
    upsertMeta('property', 'og:image:alt', finalTitle);
    if (ogImage.endsWith('/og-image.png')) {
      upsertMeta('property', 'og:image:type', 'image/png');
      upsertMeta('property', 'og:image:width', '1200');
      upsertMeta('property', 'og:image:height', '630');
    } else {
      removeMeta('property', 'og:image:type');
      removeMeta('property', 'og:image:width');
      removeMeta('property', 'og:image:height');
    }

    upsertMeta('name', 'twitter:card', 'summary_large_image');
    upsertMeta('name', 'twitter:title', finalTitle);
    upsertMeta('name', 'twitter:description', finalDesc);
    upsertMeta('name', 'twitter:image', ogImage);
    upsertMeta('name', 'twitter:image:alt', finalTitle);

    upsertRouteJsonLd(payload.jsonLd || bundle.jsonLd);
    return;
  }

  const geo = detectGeoSeoContext({
    acceptLanguage: browserLangs,
    uiLang: payload.uiLang,
    textHints: [payload.entityTitle, payload.entityAuthor, payload.entityCategory, payload.title],
  });
  const tags = generateNaturalSeoTags({
    title: payload.entityTitle || payload.title,
    author: payload.entityAuthor,
    category: payload.entityCategory,
    description: payload.description,
    geo,
  });

  const cleanDesc = payload.description.replace(/\s+/g, ' ').trim().slice(0, 160);
  const robotsContent = payload.noindex
    ? 'noindex, nofollow'
    : 'index, follow, max-image-preview:large, max-snippet:-1';

  document.documentElement.lang = geo.primaryLocale;
  document.title = payload.title;
  upsertCanonical(canonicalHref);
  syncHreflangLinks(canonicalHref);

  upsertMeta('name', 'description', cleanDesc);
  upsertMeta('name', 'keywords', tags.crawlerKeywords.join(', '));
  upsertMeta('name', 'robots', robotsContent);
  upsertMeta('name', 'geo.region', geo.geoRegionMeta);
  upsertMeta('name', 'geo.placename', geo.geoPlacenameMeta);
  upsertMeta('http-equiv', 'content-language', 'en, bn');

  upsertMeta('property', 'og:site_name', 'boooqd');
  upsertMeta('property', 'og:type', payload.ogType || 'website');
  upsertMeta('property', 'og:locale', geo.ogLocale);
  syncMultiMeta('og:locale:alternate', geo.ogLocaleAlternates);
  syncMultiMeta('book:tag', []);
  upsertMeta('property', 'og:title', payload.title);
  upsertMeta('property', 'og:description', cleanDesc);
  upsertMeta('property', 'og:url', canonicalHref);
  upsertMeta('property', 'og:image', ogImage);
  upsertMeta('property', 'og:image:alt', payload.title);
  if (ogImage.endsWith('/og-image.png')) {
    upsertMeta('property', 'og:image:type', 'image/png');
    upsertMeta('property', 'og:image:width', '1200');
    upsertMeta('property', 'og:image:height', '630');
  } else {
    removeMeta('property', 'og:image:type');
    removeMeta('property', 'og:image:width');
    removeMeta('property', 'og:image:height');
  }

  upsertMeta('name', 'twitter:card', 'summary_large_image');
  upsertMeta('name', 'twitter:title', payload.title);
  upsertMeta('name', 'twitter:description', cleanDesc);
  upsertMeta('name', 'twitter:image', ogImage);
  upsertMeta('name', 'twitter:image:alt', payload.title);

  upsertRouteJsonLd(payload.jsonLd);
}

export function buildBookJsonLd(book: Book): Record<string, unknown> {
  const url = buildAbsoluteUrl(buildBookPath(book));
  const normalizedCover = normalizeWorkerCoverUrl(book.cover_url);
  const image =
    normalizedCover && /^https?:\/\//i.test(normalizedCover)
      ? normalizedCover
      : buildAbsoluteUrl('/og-image.png');
  const tags = generateNaturalSeoTags({
    title: book.title,
    author: book.author,
    category: book.category,
    description: book.description,
    language: book.language,
    publishedYear: book.published_year,
    editionLabel: book.edition_label,
    existingTags: book.tags,
  });

  const bookNode: Record<string, unknown> = {
    '@type': 'Book',
    '@id': url,
    name: book.title,
    url,
    image,
    bookFormat: 'https://schema.org/EBook',
    isAccessibleForFree: true,
    keywords: tags.crawlerKeywords.join(', '),
    ...(book.description ? { description: book.description.replace(/\s+/g, ' ').trim().slice(0, 300) } : {}),
    ...(book.author
      ? {
          author: {
            '@type': 'Person',
            name: book.author,
            url: buildAbsoluteUrl(buildAuthorPath(book.author)),
          },
        }
      : {}),
    ...(book.category ? { genre: book.category } : {}),
    ...(book.language ? { inLanguage: Array.from(new Set([book.language, 'en', 'bn'])) } : {}),
    ...(book.pages && book.pages > 0 ? { numberOfPages: book.pages } : {}),
    ...(book.rating_count && book.rating_count > 0 && book.rating_avg
      ? {
          aggregateRating: {
            '@type': 'AggregateRating',
            ratingValue: Number(book.rating_avg).toFixed(1),
            ratingCount: book.rating_count,
            bestRating: '5',
            worstRating: '1',
          },
        }
      : {}),
  };

  const breadcrumbs = {
    '@type': 'BreadcrumbList',
    itemListElement: [
      { '@type': 'ListItem', position: 1, name: 'Home', item: buildAbsoluteUrl('/') },
      { '@type': 'ListItem', position: 2, name: 'Browse', item: buildAbsoluteUrl('/browse') },
      { '@type': 'ListItem', position: 3, name: book.title, item: url },
    ],
  };

  return {
    '@context': 'https://schema.org',
    '@graph': [bookNode, breadcrumbs],
  };
}

export function buildAuthorJsonLd(authorName: string): Record<string, unknown> {
  const url = buildAbsoluteUrl(buildAuthorPath(authorName));
  return {
    '@context': 'https://schema.org',
    '@graph': [
      {
        '@type': 'Person',
        name: authorName,
        url,
        image: buildAbsoluteUrl('/og-image.png'),
      },
      {
        '@type': 'BreadcrumbList',
        itemListElement: [
          { '@type': 'ListItem', position: 1, name: 'Home', item: buildAbsoluteUrl('/') },
          { '@type': 'ListItem', position: 2, name: 'Authors', item: buildAbsoluteUrl('/authors') },
          { '@type': 'ListItem', position: 3, name: authorName, item: url },
        ],
      },
    ],
  };
}

export function buildCollectionJsonLd(key: string): Record<string, unknown> {
  const url = buildAbsoluteUrl(buildCollectionPath(key));
  return {
    '@context': 'https://schema.org',
    '@graph': [
      {
        '@type': 'CollectionPage',
        name: key,
        url,
        image: buildAbsoluteUrl('/og-image.png'),
      },
      {
        '@type': 'BreadcrumbList',
        itemListElement: [
          { '@type': 'ListItem', position: 1, name: 'Home', item: buildAbsoluteUrl('/') },
          { '@type': 'ListItem', position: 2, name: 'Collections', item: buildAbsoluteUrl('/collections') },
          { '@type': 'ListItem', position: 3, name: key, item: url },
        ],
      },
    ],
  };
}
