/**
 * Clean History API SPA Router for SEO-friendly URLs (https://boooqd.com/...)
 * - Uses pushState / replaceState with real URL paths (zero #/ hash fragments)
 * - Automatically upgrades legacy #/... URLs to clean paths on load or hashchange
 * - Supports readable Unicode + ASCII slugs on book routes (/book/:id/:slug)
 */

export const ROUTE_CHANGE_EVENT = 'boooqd:navigate';

export const UUID_SEGMENT_RE =
  /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

export function isUuidSegment(value?: string | null): boolean {
  return Boolean(value && UUID_SEGMENT_RE.test(String(value).trim()));
}

export function slugifySegment(text?: string | null, maxLen = 72): string {
  if (!text) return '';
  return String(text)
    .normalize('NFKC')
    .trim()
    .toLowerCase()
    .replace(/['’"`.,:;!?()[\]{}]+/g, '')
    .replace(/[^\p{L}\p{M}\p{N}]+/gu, '-')
    .replace(/^-+|-+$/g, '')
    .slice(0, maxLen)
    .replace(/-+$/g, '');
}

export function buildBookSlug(book: {
  id?: string | null;
  slug?: string | null;
  title?: string | null;
}): string {
  const customSlug = book.slug ? slugifySegment(book.slug) : '';
  if (customSlug) return customSlug;
  const fromTitle = book.title ? slugifySegment(book.title) : '';
  if (fromTitle) return fromTitle;
  return String(book.id || 'book').trim();
}

export function buildBookPath(book: {
  id: string;
  slug?: string | null;
  title?: string | null;
}): string {
  const slug = buildBookSlug(book);
  return `/book/${encodeURIComponent(slug)}`;
}

export function buildReadPath(
  book: { id: string; slug?: string | null; title?: string | null },
  page?: number
): string {
  const slug = buildBookSlug(book);
  const base = `/read/${encodeURIComponent(slug)}`;
  return page && page > 1 ? `${base}?page=${Math.floor(page)}` : base;
}

export function buildAuthorPath(authorName: string): string {
  return `/author/${encodeURIComponent(authorName.trim())}`;
}

export function buildCollectionPath(keyOrSlug: string): string {
  return `/collection/${encodeURIComponent(keyOrSlug.trim())}`;
}

export function buildProfilePath(handleOrId: string): string {
  return `/u/${encodeURIComponent(handleOrId.trim().replace(/^@/, ''))}`;
}

export function normalizeRoutePath(raw: string): string {
  const trimmed = String(raw || '').trim();
  if (!trimmed || trimmed === '#' || trimmed === '#/' || trimmed === '/') return '/';
  const withoutHash = trimmed.replace(/^#/, '');
  const [rawPath, ...queryParts] = withoutHash.split('?');
  const query = queryParts.join('?');
  let cleanPath = rawPath.replace(/\/{2,}/g, '/');
  if (!cleanPath.startsWith('/')) cleanPath = `/${cleanPath}`;
  if (cleanPath.length > 1) cleanPath = cleanPath.replace(/\/+$/, '');
  if (cleanPath.toLowerCase() === '/index.html') cleanPath = '/';
  return query ? `${cleanPath}?${query}` : cleanPath;
}

export function buildAbsoluteUrl(routePath: string): string {
  const normalized = normalizeRoutePath(routePath);
  if (typeof window === 'undefined') return `https://boooqd.com${normalized}`;
  return `${window.location.origin}${normalized}`;
}

/**
 * Returns the active clean route (e.g. "/browse?cat=fiction", "/book/123/slug", "/").
 * Transparently migrates legacy "#/..." hash URLs into real paths via replaceState.
 */
export function getCurrentRoute(): string {
  if (typeof window === 'undefined') return '/';

  const rawHash = window.location.hash || '';
  if (rawHash.startsWith('#/')) {
    const migrated = normalizeRoutePath(rawHash);
    try {
      window.history.replaceState(window.history.state, '', migrated);
    } catch {
      // Ignore history edge cases
    }
    return migrated;
  }

  const pathname = window.location.pathname || '/';
  const search = window.location.search || '';
  const combined =
    pathname.toLowerCase() === '/index.html' ? `/${search}` : `${pathname}${search}`;
  return normalizeRoutePath(combined);
}

/**
 * Splits the current route into { path, query } without leading/trailing slashes on path.
 */
export function getRouteParts(route = getCurrentRoute()): {
  full: string;
  path: string;
  cleanPath: string;
  query: string;
  params: URLSearchParams;
} {
  const full = normalizeRoutePath(route);
  const [rawPath, ...qParts] = full.split('?');
  const query = qParts.join('?');
  const path = rawPath.replace(/^\/+|\/+$/g, '');
  return {
    full,
    path,
    cleanPath: path.toLowerCase(),
    query,
    params: new URLSearchParams(query),
  };
}

export function navigate(to: string, opts?: { replace?: boolean; silent?: boolean }): void {
  if (typeof window === 'undefined') return;
  const target = normalizeRoutePath(to);
  const current = normalizeRoutePath(`${window.location.pathname}${window.location.search}`);
  const hasHash = Boolean(window.location.hash);

  if (target !== current || hasHash) {
    try {
      if (opts?.replace) {
        window.history.replaceState(window.history.state, '', target);
      } else {
        window.history.pushState(null, '', target);
      }
    } catch {
      window.location.assign(target);
      return;
    }
  }

  if (!opts?.silent) {
    window.dispatchEvent(new CustomEvent(ROUTE_CHANGE_EVENT, { detail: { path: target } }));
  }
}

export function subscribeRouteChange(listener: () => void): () => void {
  if (typeof window === 'undefined') return () => {};
  window.addEventListener('popstate', listener);
  window.addEventListener('hashchange', listener);
  window.addEventListener(ROUTE_CHANGE_EVENT, listener);
  return () => {
    window.removeEventListener('popstate', listener);
    window.removeEventListener('hashchange', listener);
    window.removeEventListener(ROUTE_CHANGE_EVENT, listener);
  };
}

/**
 * Intercepts clicks on standard same-origin <a href="/..."> links so crawlers see real URLs
 * while users get instant SPA transitions (preserving Ctrl/Cmd+click to open in new tab).
 */
export function installSpaLinkInterceptor(
  onBeforeNavigate?: (targetPath: string, proceed: () => void) => void
): () => void {
  if (typeof document === 'undefined') return () => {};

  const runNav = (targetPath: string) => {
    if (onBeforeNavigate) {
      onBeforeNavigate(targetPath, () => navigate(targetPath));
    } else {
      navigate(targetPath);
    }
  };

  const onClick = (e: MouseEvent) => {
    if (e.defaultPrevented || e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) {
      return;
    }
    const target = e.target as Element | null;
    const anchor = target?.closest('a[href]') as HTMLAnchorElement | null;
    if (!anchor) return;
    if (anchor.target && anchor.target !== '_self') return;
    if (anchor.hasAttribute('download')) return;

    const rawHref = anchor.getAttribute('href') || '';
    if (!rawHref || rawHref.startsWith('mailto:') || rawHref.startsWith('tel:') || rawHref.startsWith('javascript:')) {
      return;
    }

    // Legacy #/... links
    if (rawHref.startsWith('#/')) {
      e.preventDefault();
      runNav(rawHref);
      return;
    }

    // Ignore in-page fragment links (#section)
    if (rawHref.startsWith('#')) return;

    try {
      const url = new URL(anchor.href, window.location.origin);
      if (url.origin !== window.location.origin) return;
      // Do not hijack backend / static file links
      if (url.pathname.startsWith('/api/') || /\.[a-z0-9]{2,5}$/i.test(url.pathname)) return;
      e.preventDefault();
      runNav(`${url.pathname}${url.search}`);
    } catch {
      // Fall through to native navigation
    }
  };

  document.addEventListener('click', onClick);
  return () => document.removeEventListener('click', onClick);
}
