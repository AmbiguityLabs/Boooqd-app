/**
 * boooqd — Main Application Entry
 */

import React, { useState, useEffect, useCallback, useRef, Suspense, lazy } from 'react';
import { AuthProvider, useAuth } from './context/AuthContext';
import { I18nProvider, useI18n } from './context/I18nContext';
import { ThemeProvider, useTheme } from './context/ThemeContext';
import { FeedPreferencesProvider } from './context/FeedPreferencesContext';
import { AppConfigProvider } from './context/AppConfigContext';
import { NavigationGuardProvider, useNavigationGuard } from './context/NavigationGuardContext';
import { Header } from './components/layout/Header';
import { BottomNav } from './components/layout/BottomNav';
import { OfflineBanner, BookOpeningLoader } from './components/ui/States';
import { PullToRefresh } from './components/ui/PullToRefresh';
import { MoodCheckInModal } from './components/ui/MoodCheckInModal';
import { TurnstileWidgetHost } from './components/ui/TurnstileWidgetHost';
import { normalizeWorkerCoverUrl } from './api/config';
import { useScrollNavVisibility } from './hooks/useScrollNavVisibility';
import { READER_THEMES, readSavedReaderTheme } from './components/reader/types';
import { HomeScreen } from './components/screens/HomeScreen';
import { getActiveAnnouncement, getBookById, getBookByKey } from './api/supabase';
import {
  clearAllClientCaches,
  emitBooksChanged,
  emitCategoriesChanged,
  emitCollectionsChanged,
  emitRequestsChanged,
  emitSiteSettingsChanged,
  peekCached,
} from './api/cache';
import type { Book, Announcement, ReaderPlaylistContext } from './types';
import {
  buildAuthorPath,
  buildBookPath,
  buildBookSlug,
  buildCollectionPath,
  buildProfilePath,
  buildReadPath,
  getCurrentRoute,
  getRouteParts,
  installSpaLinkInterceptor,
  navigate,
  slugifySegment,
  subscribeRouteChange,
} from './utils/router';
import {
  applyRouteSeo,
  buildAuthorJsonLd,
  buildBookJsonLd,
  buildCollectionJsonLd,
} from './utils/seo';

const lz = <T extends Record<string, any>>(f: () => Promise<T>, k: keyof T) =>
  lazy(async () => {
    try {
      const m = await f();
      return { default: m[k] };
    } catch {
      await new Promise((r) => setTimeout(r, 350));
      const m = await f();
      return { default: m[k] };
    }
  });

class ReaderErrorBoundary extends React.Component<
  { onRetry: () => void; onClose: () => void; lang: 'bn' | 'en'; children: React.ReactNode },
  { hasError: boolean }
> {
  state = { hasError: false };
  static getDerivedStateFromError() {
    return { hasError: true };
  }
  render() {
    if (this.state.hasError) {
      return (
        <div className="fixed inset-0 z-50 bg-[var(--bg)] text-[var(--ink)] flex flex-col items-center justify-center gap-4 px-6 text-center">
          <p className="text-base font-display font-bold">
            {this.props.lang === 'bn'
              ? 'পিডিএফ রিডার লোড করতে সমস্যা হয়েছে।'
              : 'Could not load PDF reader.'}
          </p>
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => {
                this.setState({ hasError: false });
                this.props.onRetry();
              }}
              className="px-4 py-2 rounded-lg bg-[var(--brand)] text-[var(--brand-ink)] text-xs font-semibold cursor-pointer"
            >
              {this.props.lang === 'bn' ? 'আবার চেষ্টা করুন' : 'Retry'}
            </button>
            <button
              type="button"
              onClick={this.props.onClose}
              className="px-4 py-2 rounded-lg border border-[var(--line)] text-xs font-medium cursor-pointer"
            >
              {this.props.lang === 'bn' ? 'বন্ধ করুন' : 'Close'}
            </button>
          </div>
        </div>
      );
    }
    return this.props.children;
  }
}

const AuthModal           = lz(() => import('./components/auth/AuthModal'), 'AuthModal');
const BookReadOpeningStage = lz(() => import('./components/ui/BookReadOpeningStage'), 'BookReadOpeningStage');
const BrowseScreen        = lz(() => import('./components/screens/BrowseScreen'), 'BrowseScreen');
const AuthorsScreen       = lz(() => import('./components/screens/AuthorsScreen'), 'AuthorsScreen');
const CollectionsScreen   = lz(() => import('./components/screens/CollectionsScreen'), 'CollectionsScreen');
const BookDetailScreen    = lz(() => import('./components/screens/BookDetailScreen'), 'BookDetailScreen');
const PdfReaderScreen     = lz(() => import('./components/screens/PdfReaderScreen'), 'PdfReaderScreen');
const UploadScreen        = lz(() => import('./components/screens/UploadScreen'), 'UploadScreen');
const LibraryScreen       = lz(() => import('./components/screens/LibraryScreen'), 'LibraryScreen');
type LibraryTab = 'reading' | 'bookmarks' | 'collections' | 'uploads' | 'history';
const VALID_LIBRARY_TABS: ReadonlySet<string> = new Set([
  'reading',
  'bookmarks',
  'collections',
  'uploads',
  'history',
]);
const DemandScreen        = lz(() => import('./components/screens/DemandScreen'), 'DemandScreen');
const ProfileScreen       = lz(() => import('./components/screens/ProfileScreen'), 'ProfileScreen');
const PublicProfileScreen = lz(() => import('./components/screens/PublicProfileScreen'), 'PublicProfileScreen');
const AdminScreen         = lz(() => import('./components/screens/AdminScreen'), 'AdminScreen');
const LegalScreen         = lz(() => import('./components/screens/LegalScreen'), 'LegalScreen');

type AppTab =
  | 'home'
  | 'browse'
  | 'authors'
  | 'collections'
  | 'demand'
  | 'upload'
  | 'library'
  | 'profile'
  | 'public_profile'
  | 'admin'
  | 'privacy'
  | 'dmca'
  | 'terms';

const VALID_TABS: ReadonlySet<string> = new Set([
  'home',
  'browse',
  'authors',
  'collections',
  'demand',
  'upload',
  'library',
  'profile',
  'admin',
  'privacy',
  'dmca',
  'terms',
]);

function parseInitialRoute(): {
  tab: AppTab;
  libraryTab?: LibraryTab;
  browseCategory: string;
  collectionKey: string | null;
  authorName: string | null;
  publicProfileKey: string | null;
  uploadEditionOf: string | null;
  uploadAuthor: string | null;
  uploadTitle: string | null;
  resolvingBookRoute: boolean;
} {
  if (typeof window === 'undefined') {
    return {
      tab: 'home',
      libraryTab: undefined,
      browseCategory: '',
      collectionKey: null,
      authorName: null,
      publicProfileKey: null,
      uploadEditionOf: null,
      uploadAuthor: null,
      uploadTitle: null,
      resolvingBookRoute: false,
    };
  }
  const { path, cleanPath, query: queryStr } = getRouteParts(getCurrentRoute());

  if (cleanPath.startsWith('read/') || cleanPath.startsWith('book/')) {
    const id = path.split('/')[1];
    if (id) {
      return {
        tab: 'home',
        browseCategory: '',
        collectionKey: null,
        authorName: null,
        publicProfileKey: null,
        uploadEditionOf: null,
        uploadAuthor: null,
        uploadTitle: null,
        resolvingBookRoute: true,
      };
    }
  }

  if (cleanPath.startsWith('collection/')) {
    const key = decodeURIComponent(path.split('/').slice(1).join('/') || '');
    if (key) {
      return {
        tab: 'collections',
        browseCategory: '',
        collectionKey: key,
        authorName: null,
        publicProfileKey: null,
        uploadEditionOf: null,
        uploadAuthor: null,
        uploadTitle: null,
        resolvingBookRoute: false,
      };
    }
  }

  if (cleanPath.startsWith('author/')) {
    const author = decodeURIComponent(path.split('/').slice(1).join('/') || '');
    if (author) {
      return {
        tab: 'authors',
        browseCategory: '',
        collectionKey: null,
        authorName: author,
        publicProfileKey: null,
        uploadEditionOf: null,
        uploadAuthor: null,
        uploadTitle: null,
        resolvingBookRoute: false,
      };
    }
  }

  if (cleanPath.startsWith('u/') || cleanPath.startsWith('user/')) {
    const key = decodeURIComponent(path.split('/').slice(1).join('/') || '');
    if (key) {
      return {
        tab: 'public_profile',
        browseCategory: '',
        collectionKey: null,
        authorName: null,
        publicProfileKey: key,
        uploadEditionOf: null,
        uploadAuthor: null,
        uploadTitle: null,
        resolvingBookRoute: false,
      };
    }
  }

  if (cleanPath === 'browse') {
    let cat = '';
    if (queryStr) {
      try {
        cat = new URLSearchParams(queryStr).get('cat') || '';
      } catch {}
    }
    return {
      tab: 'browse',
      browseCategory: cat,
      collectionKey: null,
      authorName: null,
      publicProfileKey: null,
      uploadEditionOf: null,
      uploadAuthor: null,
      uploadTitle: null,
      resolvingBookRoute: false,
    };
  }

  if (cleanPath === 'upload') {
    let editionOf: string | null = null;
    let prefillAuthor: string | null = null;
    let prefillTitle: string | null = null;
    if (queryStr) {
      try {
        const sp = new URLSearchParams(queryStr);
        editionOf = sp.get('editionOf');
        prefillAuthor = sp.get('author');
        prefillTitle = sp.get('title');
      } catch {}
    }
    return {
      tab: 'upload',
      browseCategory: '',
      collectionKey: null,
      authorName: null,
      publicProfileKey: null,
      uploadEditionOf: editionOf,
      uploadAuthor: prefillAuthor,
      uploadTitle: prefillTitle,
      resolvingBookRoute: false,
    };
  }

  if (cleanPath === 'collections') {
    return {
      tab: 'collections',
      libraryTab: undefined,
      browseCategory: '',
      collectionKey: null,
      authorName: null,
      publicProfileKey: null,
      uploadEditionOf: null,
      uploadAuthor: null,
      uploadTitle: null,
      resolvingBookRoute: false,
    };
  }

  if (cleanPath === 'library') {
    let libTab: LibraryTab | undefined;
    if (queryStr) {
      try {
        const qTab = new URLSearchParams(queryStr).get('tab') || '';
        if (VALID_LIBRARY_TABS.has(qTab)) libTab = qTab as LibraryTab;
      } catch {}
    }
    return {
      tab: 'library',
      libraryTab: libTab,
      browseCategory: '',
      collectionKey: null,
      authorName: null,
      publicProfileKey: null,
      uploadEditionOf: null,
      uploadAuthor: null,
      uploadTitle: null,
      resolvingBookRoute: false,
    };
  }

  const normalizedTabPath = cleanPath === 'tos' ? 'terms' : cleanPath;
  const tab = (
    normalizedTabPath === ''
      ? 'home'
      : VALID_TABS.has(normalizedTabPath)
        ? normalizedTabPath
        : 'home'
  ) as AppTab;
  return {
    tab,
    libraryTab: undefined,
    browseCategory: '',
    collectionKey: null,
    authorName: null,
    publicProfileKey: null,
    uploadEditionOf: null,
    uploadAuthor: null,
    uploadTitle: null,
    resolvingBookRoute: false,
  };
}

function MainApp() {
  const { user, isAdminOrMod, openAuthModal, isAuthModalOpen, isLoading: authLoading } = useAuth();
  const { t, lang } = useI18n();
  const { isMoodPromptOpen } = useTheme();
  const { hasActiveGuards, getPrimaryGuard, guardNavigation } = useNavigationGuard();

  const initialRoute = useRef(parseInitialRoute()).current;

  const [currentTab, setCurrentTab] = useState<AppTab>(initialRoute.tab);
  const [libraryTab, setLibraryTab] = useState<LibraryTab | undefined>(initialRoute.libraryTab);
  const [selectedBook, setSelectedBook] = useState<Book | null>(null);
  const [readingBook, setReadingBook] = useState<Book | null>(null);
  const [readerPlaylist, setReaderPlaylist] = useState<ReaderPlaylistContext | null>(null);
  const [resolvingRoute, setResolvingRoute] = useState<boolean>(initialRoute.resolvingBookRoute);
  const [browseCategory, setBrowseCategory] = useState<string>(initialRoute.browseCategory);
  const [activeCollectionKey, setActiveCollectionKey] = useState<string | null>(initialRoute.collectionKey);
  const [activeAuthorName, setActiveAuthorName] = useState<string | null>(initialRoute.authorName);
  const [activePublicProfileKey, setActivePublicProfileKey] = useState<string | null>(initialRoute.publicProfileKey);
  const [uploadEditionOf, setUploadEditionOf] = useState<string | null>(initialRoute.uploadEditionOf);
  const [uploadAuthor, setUploadAuthor] = useState<string | null>(initialRoute.uploadAuthor);
  const [uploadTitle, setUploadTitle] = useState<string | null>(initialRoute.uploadTitle);
  const [isOffline, setIsOffline] = useState(!navigator.onLine);
  const [refreshEpoch, setRefreshEpoch] = useState<number>(0);
  const navHidden = useScrollNavVisibility({
    disabled: Boolean(readingBook) || isAuthModalOpen,
    resetKey: `${currentTab}:${selectedBook?.id || ''}:${refreshEpoch}`,
  });
  const [announcement, setAnnouncement] = useState<Announcement | null>(
    () => peekCached<Announcement | null>('announcement') ?? null
  );

  const selectedBookRef = useRef<Book | null>(null);
  selectedBookRef.current = selectedBook;
  const readingBookRef = useRef<Book | null>(null);
  readingBookRef.current = readingBook;
  const readerPlaylistRef = useRef<ReaderPlaylistContext | null>(null);
  readerPlaylistRef.current = readerPlaylist;
  const authRef = useRef({ user, isAdminOrMod, authLoading });
  authRef.current = { user, isAdminOrMod, authLoading };
  const titlesRef = useRef(t.titles);
  titlesRef.current = t.titles;
  const syncSeqRef = useRef(0);
  const initialRouteStr = typeof window !== 'undefined' ? getCurrentRoute() : '/';
  const initialPathLower = getRouteParts(initialRouteStr).cleanPath;
  const lastSafeRouteRef = useRef<string>(
    initialPathLower.startsWith('book/') || initialPathLower.startsWith('read/') ? '/' : initialRouteStr
  );
  const lastBeforePublicProfileRouteRef = useRef<string>(
    initialPathLower.startsWith('u/') || initialPathLower.startsWith('user/') || initialPathLower.startsWith('read/')
      ? '/'
      : initialRouteStr
  );
  const pendingBookRouteRef = useRef<{ type: 'book' | 'read'; key: string; fallbackKey?: string } | null>(null);
  const lastCommittedRouteRef = useRef<string>(initialRouteStr);
  const popstateBypassRef = useRef<boolean>(false);
  const guardNavigationRef = useRef(guardNavigation);
  guardNavigationRef.current = guardNavigation;
  const getPrimaryGuardRef = useRef(getPrimaryGuard);
  getPrimaryGuardRef.current = getPrimaryGuard;

  useEffect(() => {
    lastCommittedRouteRef.current = getCurrentRoute();
  }, [readingBook, selectedBook, currentTab, browseCategory, activeCollectionKey, activeAuthorName, activePublicProfileKey]);

  // Keep browser title, meta description, keywords, geo tags, robots, canonical URL, OpenGraph, Twitter, and JSON-LD synced
  useEffect(() => {
    const PRIVATE_TABS = new Set<AppTab>(['admin', 'upload', 'library', 'profile']);
    const origin =
      typeof window !== 'undefined' && window.location.origin
        ? window.location.origin
        : 'https://boooqd.com';
    let nextTitle =
      currentTab === 'public_profile' ? t.titles.home : (t.titles[currentTab] || t.titles.home);
    let nextDescription =
      'Discover and read Bangla and international books, science magazines, classics, and curated booklists online with instant reader access on boooqd.com.';
    let canonicalPath = '/';
    let ogType: 'website' | 'book' | 'profile' = 'website';
    let image: string | null = null;
    let noindex = PRIVATE_TABS.has(currentTab);
    let jsonLd: Record<string, unknown> | null = null;
    let activeBook: Book | null = null;
    let entityTitle: string | null = null;
    let entityAuthor: string | null = null;
    let entityCategory: string | null = null;

    const buildStaticPageJsonLd = (pageType: 'CollectionPage' | 'WebPage', name: string, path: string, desc: string) => ({
      '@context': 'https://schema.org',
      '@graph': [
        {
          '@type': pageType,
          name,
          description: desc,
          url: `${origin}${path}`,
          isPartOf: { '@type': 'WebSite', name: 'boooqd', url: `${origin}/` },
        },
        {
          '@type': 'BreadcrumbList',
          itemListElement: [
            { '@type': 'ListItem', position: 1, name: 'Home', item: `${origin}/` },
            { '@type': 'ListItem', position: 2, name, item: `${origin}${path}` },
          ],
        },
      ],
    });

    if (readingBook) {
      activeBook = readingBook;
      nextTitle = `${t.titles.readPrefix}: ${readingBook.title} | boooqd`;
      nextDescription =
        readingBook.description ||
        `Read ${readingBook.title}${readingBook.author ? ` by ${readingBook.author}` : ''} online in the fast digital reader on boooqd.com.`;
      canonicalPath = buildBookPath(readingBook);
      ogType = 'book';
      image = normalizeWorkerCoverUrl(readingBook.cover_url);
      noindex = Boolean(readingBook.is_private);
      jsonLd = buildBookJsonLd(readingBook);
    } else if (selectedBook) {
      activeBook = selectedBook;
      nextTitle = `${selectedBook.title}${selectedBook.author ? ` — ${selectedBook.author}` : ''} | boooqd`;
      nextDescription =
        selectedBook.description ||
        `Read ${selectedBook.title}${selectedBook.author ? ` by ${selectedBook.author}` : ''}${selectedBook.category ? ` in ${selectedBook.category}` : ''} online on boooqd.com.`;
      canonicalPath = buildBookPath(selectedBook);
      ogType = 'book';
      image = normalizeWorkerCoverUrl(selectedBook.cover_url);
      noindex = Boolean(selectedBook.is_private);
      jsonLd = buildBookJsonLd(selectedBook);
    } else if (currentTab === 'authors' && activeAuthorName) {
      entityTitle = activeAuthorName;
      entityAuthor = activeAuthorName;
      nextTitle = `${activeAuthorName} — Books & Works | boooqd`;
      nextDescription = `Explore books, bibliography, editions, and digital publications by ${activeAuthorName} in the boooqd digital archive.`;
      canonicalPath = buildAuthorPath(activeAuthorName);
      ogType = 'profile';
      jsonLd = buildAuthorJsonLd(activeAuthorName);
    } else if (currentTab === 'collections' && activeCollectionKey) {
      entityTitle = activeCollectionKey;
      nextTitle = `${activeCollectionKey} — Curated Booklist | boooqd`;
      nextDescription = `Explore ${activeCollectionKey}, a reader-curated booklist and reading playlist with organized editions on boooqd.com.`;
      canonicalPath = buildCollectionPath(activeCollectionKey);
      jsonLd = buildCollectionJsonLd(activeCollectionKey);
    } else if (currentTab === 'public_profile') {
      const handle = activePublicProfileKey ? activePublicProfileKey.replace(/^@/, '') : '';
      entityTitle = handle;
      nextTitle = `${handle ? `@${handle} — Reader Profile | ` : ''}boooqd`;
      nextDescription = handle
        ? `Discover curated booklists, shared books, and reading contributions by @${handle} on boooqd.com.`
        : nextDescription;
      canonicalPath = handle ? buildProfilePath(handle) : '/';
      ogType = 'profile';
      if (handle) {
        jsonLd = {
          '@context': 'https://schema.org',
          '@type': 'ProfilePage',
          name: `@${handle} — boooqd`,
          description: nextDescription,
          url: `${origin}${canonicalPath}`,
        };
      }
    } else if (currentTab === 'browse') {
      if (browseCategory) {
        entityTitle = browseCategory;
        entityCategory = browseCategory;
        nextTitle = `${browseCategory} Books & Archive | boooqd`;
        nextDescription = `Browse and read ${browseCategory} books, magazines, and community editions sorted by popularity and reader ratings on boooqd.com.`;
        canonicalPath = `/browse?cat=${encodeURIComponent(browseCategory)}`;
      } else {
        nextTitle = 'Browse Books, Topics & Languages | boooqd';
        nextDescription =
          'Explore Bangla and international books by topic, author, language, and reader ratings in the searchable digital catalog on boooqd.com.';
        canonicalPath = '/browse';
      }
      jsonLd = buildStaticPageJsonLd('CollectionPage', nextTitle, canonicalPath, nextDescription);
    } else if (currentTab === 'collections') {
      nextTitle = 'Curated Booklists & Series | boooqd';
      nextDescription =
        'Explore reader-curated booklists, author archives, and multi-volume series organized for focused online reading on boooqd.com.';
      canonicalPath = '/collections';
      jsonLd = buildStaticPageJsonLd('CollectionPage', nextTitle, canonicalPath, nextDescription);
    } else if (currentTab === 'authors') {
      nextTitle = 'Authors Directory & Works | boooqd';
      nextDescription =
        'Discover writers, poets, scientists, and educators archived on boooqd.com with complete bibliographies and readable editions.';
      canonicalPath = '/authors';
      jsonLd = buildStaticPageJsonLd('CollectionPage', nextTitle, canonicalPath, nextDescription);
    } else if (currentTab === 'demand') {
      nextTitle = 'Community Book Requests | boooqd';
      nextDescription =
        'Request missing books and vote for community-requested publications to help prioritize additions to the boooqd digital archive.';
      canonicalPath = '/demand';
      jsonLd = buildStaticPageJsonLd('CollectionPage', nextTitle, canonicalPath, nextDescription);
    } else if (currentTab === 'privacy') {
      nextTitle = t.titles.privacy;
      nextDescription =
        'Read the Privacy Policy for boooqd.com detailing how account data, reading preferences, and browser storage are handled responsibly.';
      canonicalPath = '/privacy';
      jsonLd = buildStaticPageJsonLd('WebPage', nextTitle, canonicalPath, nextDescription);
    } else if (currentTab === 'dmca') {
      nextTitle = t.titles.dmca;
      nextDescription =
        'Review the DMCA and Copyright Policy for boooqd.com, including clear instructions for submitting takedown notices and rights inquiries.';
      canonicalPath = '/dmca';
      jsonLd = buildStaticPageJsonLd('WebPage', nextTitle, canonicalPath, nextDescription);
    } else if (currentTab === 'terms') {
      nextTitle = t.titles.terms;
      nextDescription =
        'Read the Terms of Service for boooqd.com covering acceptable platform usage, user contributions, and community guidelines.';
      canonicalPath = '/terms';
      jsonLd = buildStaticPageJsonLd('WebPage', nextTitle, canonicalPath, nextDescription);
    } else if (currentTab !== 'home') {
      canonicalPath = `/${currentTab}`;
    }

    applyRouteSeo({
      title: nextTitle,
      description: nextDescription,
      canonicalPath,
      ogType,
      image,
      noindex,
      uiLang: lang,
      book: activeBook,
      entityTitle,
      entityAuthor,
      entityCategory,
      jsonLd,
    });
  }, [readingBook, selectedBook, currentTab, browseCategory, activeAuthorName, activeCollectionKey, activePublicProfileKey, t, lang]);

  // Idle warm-up of primary light screens (keep pdfjs-dist deferred until user opens or hovers a book)
  useEffect(() => {
    const warm = () => {
      import('./components/screens/BrowseScreen').catch(() => {});
      import('./components/screens/BookDetailScreen').catch(() => {});
    };
    const id = 'requestIdleCallback' in window
      ? (window as any).requestIdleCallback(warm, { timeout: 3500 })
      : setTimeout(warm, 1800);
    return () => ('cancelIdleCallback' in window ? (window as any).cancelIdleCallback(id) : clearTimeout(id));
  }, []);

  // Fetch active announcement once
  useEffect(() => {
    let active = true;
    getActiveAnnouncement()
      .then((a) => {
        if (active) setAnnouncement(a);
      })
      .catch(console.warn);
    return () => {
      active = false;
    };
  }, []);

  // Admin route guard effect
  useEffect(() => {
    if (currentTab !== 'admin' || authLoading) return;
    if (!user) openAuthModal('signin');
    if (!user || !isAdminOrMod) {
      setCurrentTab('home');
      navigate('/', { replace: true });
    }
  }, [currentTab, authLoading, user?.id, isAdminOrMod, openAuthModal]);

  // Monitor clean History API routes, SPA <a> clicks, popstate stoppage guard, and network status
  useEffect(() => {
    const handleOnline = () => setIsOffline(false);
    const handleOffline = () => setIsOffline(true);
    window.addEventListener('online', handleOnline);
    window.addEventListener('offline', handleOffline);

    const handlePopStateGuard = (e: PopStateEvent) => {
      if (popstateBypassRef.current) return;
      if (!getPrimaryGuardRef.current()) return;
      const targetRoute = getCurrentRoute();
      e.stopImmediatePropagation();
      try {
        window.history.pushState(null, '', lastCommittedRouteRef.current || '/');
      } catch {}
      guardNavigationRef.current(() => {
        popstateBypassRef.current = true;
        navigate(targetRoute, { replace: true });
        window.setTimeout(() => {
          popstateBypassRef.current = false;
        }, 0);
      });
    };
    window.addEventListener('popstate', handlePopStateGuard, true);

    const uninstallLinkInterceptor = installSpaLinkInterceptor((_target, proceed) => {
      guardNavigationRef.current(proceed);
    });

    const syncRoute = async () => {
      const seq = ++syncSeqRef.current;
      const route = getCurrentRoute();
      lastCommittedRouteRef.current = route;
      const { path, cleanPath, query: queryStr } = getRouteParts(route);

      if (!cleanPath.startsWith('book/') && !cleanPath.startsWith('read/')) {
        lastSafeRouteRef.current = route;
      }
      if (!cleanPath.startsWith('u/') && !cleanPath.startsWith('user/') && !cleanPath.startsWith('read/')) {
        lastBeforePublicProfileRouteRef.current = route;
      }

      // In-app PDF reader route: /read/:slug (also accepts legacy /read/:uuid)
      if (cleanPath.startsWith('read/')) {
        const routeSegments = path.split('/');
        const routeKey = decodeURIComponent(routeSegments[1] || '');
        const fallbackKey = routeSegments[2] ? decodeURIComponent(routeSegments[2]) : '';
        if (routeKey) {
          const matchesBook = (b: Book | null) =>
            Boolean(
              b &&
                (String(b.id) === routeKey ||
                  buildBookSlug(b) === routeKey ||
                  slugifySegment(b.title) === slugifySegment(routeKey) ||
                  (fallbackKey && buildBookSlug(b) === fallbackKey))
            );

          const cachedBook =
            (matchesBook(readingBookRef.current) ? readingBookRef.current : null) ||
            (matchesBook(selectedBookRef.current) ? selectedBookRef.current : null);

          const rawPage = queryStr ? Number(new URLSearchParams(queryStr).get('page') || 0) : 0;

          if (cachedBook) {
            pendingBookRouteRef.current = null;
            readingBookRef.current = cachedBook;
            setReadingBook(cachedBook);
            setResolvingRoute(false);
            const canonicalReadPath = buildReadPath(cachedBook, rawPage > 1 ? rawPage : undefined);
            if (route !== canonicalReadPath) {
              navigate(canonicalReadPath, { replace: true, silent: true });
            }
            return;
          }

          setResolvingRoute(true);
          try {
            const fetched =
              (await getBookByKey(routeKey)) ||
              (fallbackKey ? await getBookByKey(fallbackKey) : null);
            if (seq !== syncSeqRef.current) return;
            if (fetched) {
              pendingBookRouteRef.current = null;
              readingBookRef.current = fetched;
              setReadingBook(fetched);
              setResolvingRoute(false);
              const canonicalReadPath = buildReadPath(fetched, rawPage > 1 ? rawPage : undefined);
              if (route !== canonicalReadPath) {
                navigate(canonicalReadPath, { replace: true, silent: true });
              }
              return;
            }
            if (authRef.current.authLoading) {
              pendingBookRouteRef.current = {
                type: 'read',
                key: routeKey,
                fallbackKey: fallbackKey || undefined,
              };
              return;
            }
          } catch (e) {
            console.warn('Failed to load book for reader route:', e);
          } finally {
            if (seq === syncSeqRef.current && !pendingBookRouteRef.current) {
              setResolvingRoute(false);
            }
          }
          if (seq === syncSeqRef.current) {
            pendingBookRouteRef.current = null;
            readingBookRef.current = null;
            setReadingBook(null);
            setCurrentTab('home');
            navigate('/', { replace: true, silent: true });
            document.title = titlesRef.current.home;
          }
          return;
        }
      }

      // Book detail route: /book/:slug (also strips legacy /book/:uuid or /book/:uuid/:slug)
      if (cleanPath.startsWith('book/')) {
        readingBookRef.current = null;
        setReadingBook(null);
        readerPlaylistRef.current = null;
        setReaderPlaylist(null);
        const routeSegments = path.split('/');
        const routeKey = decodeURIComponent(routeSegments[1] || '');
        const fallbackKey = routeSegments[2] ? decodeURIComponent(routeSegments[2]) : '';
        if (routeKey) {
          const matchesBook = (b: Book | null) =>
            Boolean(
              b &&
                (String(b.id) === routeKey ||
                  buildBookSlug(b) === routeKey ||
                  slugifySegment(b.title) === slugifySegment(routeKey) ||
                  (fallbackKey && buildBookSlug(b) === fallbackKey))
            );

          if (matchesBook(selectedBookRef.current) && selectedBookRef.current) {
            pendingBookRouteRef.current = null;
            setSelectedBook(selectedBookRef.current);
            setResolvingRoute(false);
            const canonicalBookPath = buildBookPath(selectedBookRef.current);
            if (route !== canonicalBookPath) {
              navigate(canonicalBookPath, { replace: true, silent: true });
            }
            return;
          }

          setResolvingRoute(true);
          try {
            const fetched =
              (await getBookByKey(routeKey)) ||
              (fallbackKey ? await getBookByKey(fallbackKey) : null);
            if (seq !== syncSeqRef.current) return;
            if (fetched) {
              pendingBookRouteRef.current = null;
              selectedBookRef.current = fetched;
              setSelectedBook(fetched);
              setResolvingRoute(false);
              const canonicalBookPath = buildBookPath(fetched);
              if (route !== canonicalBookPath) {
                navigate(canonicalBookPath, { replace: true, silent: true });
              }
              return;
            }
            if (authRef.current.authLoading) {
              pendingBookRouteRef.current = {
                type: 'book',
                key: routeKey,
                fallbackKey: fallbackKey || undefined,
              };
              return;
            }
          } catch (e) {
            console.warn('Failed to load book from route:', e);
          } finally {
            if (seq === syncSeqRef.current && !pendingBookRouteRef.current) {
              setResolvingRoute(false);
            }
          }
          if (seq === syncSeqRef.current) {
            pendingBookRouteRef.current = null;
            selectedBookRef.current = null;
            setSelectedBook(null);
            setCurrentTab('home');
            navigate('/', { replace: true, silent: true });
            document.title = titlesRef.current.home;
          }
          return;
        }
      }

      pendingBookRouteRef.current = null;
      if (seq !== syncSeqRef.current) return;
      setResolvingRoute(false);

      // Collection detail route: /collection/:idOrSlug
      if (cleanPath.startsWith('collection/')) {
        const key = decodeURIComponent(path.split('/').slice(1).join('/') || '');
        if (key) {
          selectedBookRef.current = null;
          setSelectedBook(null);
          readingBookRef.current = null;
          setReadingBook(null);
          readerPlaylistRef.current = null;
          setReaderPlaylist(null);
          setActiveAuthorName(null);
          setActivePublicProfileKey(null);
          setActiveCollectionKey(key);
          setCurrentTab('collections');
          document.title = titlesRef.current.collections;
          return;
        }
      }

      // Author detail route: /author/:name
      if (cleanPath.startsWith('author/')) {
        const author = decodeURIComponent(path.split('/').slice(1).join('/') || '');
        if (author) {
          selectedBookRef.current = null;
          setSelectedBook(null);
          readingBookRef.current = null;
          setReadingBook(null);
          readerPlaylistRef.current = null;
          setReaderPlaylist(null);
          setActiveCollectionKey(null);
          setActivePublicProfileKey(null);
          setActiveAuthorName(author);
          setCurrentTab('authors');
          document.title = `${author} | ${titlesRef.current.authors}`;
          return;
        }
      }

      // Public creator profile route: /u/:idOrUsername or /user/:idOrUsername
      if (cleanPath.startsWith('u/') || cleanPath.startsWith('user/')) {
        const key = decodeURIComponent(path.split('/').slice(1).join('/') || '');
        if (key) {
          selectedBookRef.current = null;
          setSelectedBook(null);
          readingBookRef.current = null;
          setReadingBook(null);
          readerPlaylistRef.current = null;
          setReaderPlaylist(null);
          setActiveCollectionKey(null);
          setActiveAuthorName(null);
          setActivePublicProfileKey(key);
          setCurrentTab('public_profile');
          return;
        }
      }

      // Standard tabs (normalize /tos alias to canonical /terms)
      const standardPath = cleanPath === 'tos' ? 'terms' : cleanPath;
      if (cleanPath === 'tos') {
        navigate('/terms', { replace: true, silent: true });
      }
      if (VALID_TABS.has(standardPath) || standardPath === '') {
        const rawTargetTab = (standardPath === '' ? 'home' : standardPath) as AppTab;
        const targetTab: AppTab = rawTargetTab;

        if (targetTab === 'library') {
          let nextLibTab: LibraryTab | undefined;
          if (queryStr) {
            try {
              const qTab = new URLSearchParams(queryStr).get('tab') || '';
              if (VALID_LIBRARY_TABS.has(qTab)) nextLibTab = qTab as LibraryTab;
            } catch {}
          }
          setLibraryTab(nextLibTab);
        } else {
          setLibraryTab(undefined);
        }

        if (targetTab === 'admin') {
          const { user: curUser, isAdminOrMod: curAdmin, authLoading: curLoading } = authRef.current;
          if (!curLoading && !curUser) {
            openAuthModal('signin');
            setCurrentTab('home');
            navigate('/', { replace: true, silent: true });
            return;
          }
          if (!curLoading && curUser && !curAdmin) {
            setCurrentTab('home');
            navigate('/', { replace: true, silent: true });
            return;
          }
        }

        if (targetTab !== 'browse') {
          setBrowseCategory('');
        } else if (queryStr) {
          try {
            const cat = new URLSearchParams(queryStr).get('cat') || '';
            setBrowseCategory(cat);
          } catch {}
        } else {
          setBrowseCategory('');
        }
        if (targetTab === 'upload') {
          if (queryStr) {
            try {
              const sp = new URLSearchParams(queryStr);
              setUploadEditionOf(sp.get('editionOf'));
              setUploadAuthor(sp.get('author'));
              setUploadTitle(sp.get('title'));
            } catch {}
          } else {
            setUploadEditionOf(null);
            setUploadAuthor(null);
            setUploadTitle(null);
          }
        } else {
          setUploadEditionOf(null);
          setUploadAuthor(null);
          setUploadTitle(null);
        }
        setActiveAuthorName(null);
        setActiveCollectionKey(null);
        setActivePublicProfileKey(null);
        setCurrentTab(targetTab);
        selectedBookRef.current = null;
        setSelectedBook(null);
        readingBookRef.current = null;
        setReadingBook(null);
        readerPlaylistRef.current = null;
        setReaderPlaylist(null);
        document.title =
          targetTab === 'public_profile'
            ? titlesRef.current.home
            : rawTargetTab === 'collections'
            ? titlesRef.current.collections
            : titlesRef.current[targetTab] || titlesRef.current.home;
        return;
      }

      // Fallback for unknown routes: normalize cleanly to Home
      setBrowseCategory('');
      setActiveAuthorName(null);
      setActiveCollectionKey(null);
      setActivePublicProfileKey(null);
      setUploadEditionOf(null);
      setUploadAuthor(null);
      setUploadTitle(null);
      selectedBookRef.current = null;
      setSelectedBook(null);
      readingBookRef.current = null;
      setReadingBook(null);
      readerPlaylistRef.current = null;
      setReaderPlaylist(null);
      setCurrentTab('home');
      lastSafeRouteRef.current = '/';
      lastBeforePublicProfileRouteRef.current = '/';
      navigate('/', { replace: true, silent: true });
      document.title = titlesRef.current.home;
    };

    const unsubscribeRoute = subscribeRouteChange(syncRoute);
    if (initialRoute.resolvingBookRoute) {
      void syncRoute();
    }

    return () => {
      window.removeEventListener('online', handleOnline);
      window.removeEventListener('offline', handleOffline);
      window.removeEventListener('popstate', handlePopStateGuard, true);
      unsubscribeRoute();
      uninstallLinkInterceptor();
    };
  }, [openAuthModal, initialRoute.resolvingBookRoute]);

  // Retry initial book/reader deep link once auth settles (handles private or pending books)
  useEffect(() => {
    if (authLoading || !pendingBookRouteRef.current) return;
    const pending = pendingBookRouteRef.current;
    pendingBookRouteRef.current = null;
    const seq = ++syncSeqRef.current;
    setResolvingRoute(true);
    Promise.resolve(
      getBookByKey(pending.key).then((hit) =>
        hit || (pending.fallbackKey ? getBookByKey(pending.fallbackKey) : null)
      )
    )
      .then((fetched) => {
        if (seq !== syncSeqRef.current) return;
        if (fetched) {
          if (pending.type === 'read') {
            readingBookRef.current = fetched;
            setReadingBook(fetched);
            navigate(buildReadPath(fetched), { replace: true, silent: true });
          } else {
            selectedBookRef.current = fetched;
            setSelectedBook(fetched);
            navigate(buildBookPath(fetched), { replace: true, silent: true });
          }
          setResolvingRoute(false);
          return;
        }
        selectedBookRef.current = null;
        setSelectedBook(null);
        readingBookRef.current = null;
        setReadingBook(null);
        setResolvingRoute(false);
        setCurrentTab('home');
        navigate('/', { replace: true, silent: true });
        document.title = titlesRef.current.home;
      })
      .catch(() => {
        if (seq !== syncSeqRef.current) return;
        setResolvingRoute(false);
        setCurrentTab('home');
        navigate('/', { replace: true, silent: true });
      });
  }, [authLoading, user?.id]);

  // Handlers
  const handleSelectBook = useCallback((book: Book) => {
    guardNavigation(() => {
      setBrowseCategory('');
      readingBookRef.current = null;
      setReadingBook(null);
      setResolvingRoute(false);
      selectedBookRef.current = book;
      setSelectedBook(book);
      navigate(buildBookPath(book));
      window.scrollTo({ top: 0, behavior: 'auto' });
    });
  }, [guardNavigation]);

  const handleOpenReader = useCallback((book: Book, playlist?: ReaderPlaylistContext) => {
    guardNavigation(() => {
      setResolvingRoute(false);
      readingBookRef.current = book;
      setReadingBook(book);
      if (playlist) {
        readerPlaylistRef.current = playlist;
        setReaderPlaylist(playlist);
      } else {
        readerPlaylistRef.current = null;
        setReaderPlaylist(null);
      }
      navigate(buildReadPath(book));
    });
  }, [guardNavigation]);

  const handleSwitchPlaylistBook = useCallback((nextIndex: number) => {
    const curPlaylist = readerPlaylistRef.current;
    if (!curPlaylist || !curPlaylist.items[nextIndex]?.book) return;
    const nextBook = curPlaylist.items[nextIndex].book;
    guardNavigation(() => {
      const updatedPlaylist: ReaderPlaylistContext = {
        ...curPlaylist,
        currentIndex: nextIndex,
      };
      readerPlaylistRef.current = updatedPlaylist;
      setReaderPlaylist(updatedPlaylist);
      readingBookRef.current = nextBook;
      setReadingBook(nextBook);
      navigate(buildReadPath(nextBook));
    });
  }, [guardNavigation]);

  const handleCloseReader = useCallback(() => {
    guardNavigation(() => {
      const book = readingBookRef.current || selectedBookRef.current;
      const pl = readerPlaylistRef.current;
      readingBookRef.current = null;
      setReadingBook(null);
      readerPlaylistRef.current = null;
      setReaderPlaylist(null);
      if (!selectedBookRef.current && pl?.collection) {
        const colKey = pl.collection.slug || pl.collection.id;
        navigate(buildCollectionPath(colKey));
      } else if (book) {
        if (!selectedBookRef.current) {
          selectedBookRef.current = book;
          setSelectedBook(book);
        }
        navigate(buildBookPath(book), { replace: true, silent: true });
      } else {
        navigate(lastSafeRouteRef.current || '/');
      }
    });
  }, [guardNavigation]);

  const currentTabRef = useRef(currentTab);
  currentTabRef.current = currentTab;

  const handleBackFromBook = useCallback(() => {
    guardNavigation(() => {
      readingBookRef.current = null;
      setReadingBook(null);
      readerPlaylistRef.current = null;
      setReaderPlaylist(null);
      selectedBookRef.current = null;
      setSelectedBook(null);
      const safeTarget = lastSafeRouteRef.current;
      const lowerSafe = (safeTarget || '').toLowerCase();
      const isUnsafeTarget =
        !safeTarget ||
        lowerSafe.startsWith('/book/') ||
        lowerSafe.startsWith('/read/');
      const curTab = currentTabRef.current;
      const fallbackTabRoute = `/${curTab === 'home' ? '' : curTab}`;
      navigate(isUnsafeTarget ? fallbackTabRoute : safeTarget);
    });
  }, [guardNavigation]);

  const handleNavigateToCategory = useCallback((cat: string) => {
    guardNavigation(() => {
      setBrowseCategory(cat);
      selectedBookRef.current = null;
      setSelectedBook(null);
      setCurrentTab('browse');
      navigate(cat ? `/browse?cat=${encodeURIComponent(cat)}` : '/browse');
      window.scrollTo({ top: 0, behavior: 'auto' });
    });
  }, [guardNavigation]);

  const handleTabChange = useCallback((tab: string) => {
    const { user: curUser, isAdminOrMod: curAdmin } = authRef.current;
    if (tab === 'admin' && !curAdmin) {
      if (!curUser) openAuthModal('signin');
      return;
    }

    if (
      tab === 'home' &&
      currentTabRef.current === 'home' &&
      !selectedBookRef.current &&
      !readingBookRef.current
    ) {
      emitBooksChanged();
      window.scrollTo({ top: 0, behavior: 'auto' });
      return;
    }

    guardNavigation(() => {
      readingBookRef.current = null;
      setReadingBook(null);
      readerPlaylistRef.current = null;
      setReaderPlaylist(null);
      selectedBookRef.current = null;
      setSelectedBook(null);
      setResolvingRoute(false);
      if (tab === 'browse') {
        setBrowseCategory('');
      }
      if (tab === 'authors') {
        setActiveAuthorName(null);
      }
      if (tab === 'collections') {
        setActiveCollectionKey(null);
        setLibraryTab(undefined);
        setActivePublicProfileKey(null);
        setUploadEditionOf(null);
        setUploadAuthor(null);
        setUploadTitle(null);
        setCurrentTab('collections');
        navigate('/collections');
        window.scrollTo({ top: 0, behavior: 'auto' });
        return;
      }
      if (tab === 'library') {
        setLibraryTab(undefined);
      }
      setActivePublicProfileKey(null);
      if (tab === 'upload') {
        setUploadEditionOf(null);
        setUploadAuthor(null);
        setUploadTitle(null);
      }
      if (tab === 'home' && currentTabRef.current === 'home') {
        emitBooksChanged();
      }
      setCurrentTab(tab as AppTab);
      navigate(`/${tab === 'home' ? '' : tab}`);
      window.scrollTo({ top: 0, behavior: 'auto' });
    });
  }, [openAuthModal, guardNavigation]);

  const handleNavigateToBrowse = useCallback(() => handleTabChange('browse'), [handleTabChange]);
  const handleNavigateToAuthors = useCallback(() => handleTabChange('authors'), [handleTabChange]);
  const handleNavigateToLibrary = useCallback(() => handleTabChange('library'), [handleTabChange]);
  const handleSelectAuthorHash = useCallback((authorName: string) => {
    guardNavigation(() => {
      navigate(buildAuthorPath(authorName));
    });
  }, [guardNavigation]);
  const handleUploadNewEdition = useCallback((parent: Book) => {
    if (!authRef.current.user) {
      openAuthModal('signin');
      return;
    }
    guardNavigation(() => {
      navigate(`/upload?editionOf=${encodeURIComponent(parent.id)}`);
    });
  }, [openAuthModal, guardNavigation]);
  const handleSelectAuthorPage = useCallback((authorName: string) => {
    guardNavigation(() => {
      setActiveAuthorName(authorName);
      navigate(buildAuthorPath(authorName));
    });
  }, [guardNavigation]);
  const handleBackToAuthorsDirectory = useCallback(() => {
    guardNavigation(() => {
      setActiveAuthorName(null);
      navigate('/authors');
    });
  }, [guardNavigation]);
  const handleUploadForAuthor = useCallback((authorName: string) => {
    if (!authRef.current.user) {
      openAuthModal('signin');
      return;
    }
    guardNavigation(() => {
      navigate(`/upload?author=${encodeURIComponent(authorName)}`);
    });
  }, [openAuthModal, guardNavigation]);
  const handleOpenCollectionRoute = useCallback((key: string | null) => {
    guardNavigation(() => {
      setActiveCollectionKey(key);
      if (key) {
        navigate(buildCollectionPath(key));
      } else {
        setLibraryTab('collections');
        setCurrentTab('library');
        navigate('/library?tab=collections');
      }
    });
  }, [guardNavigation]);
  const handleFulfillUpload = useCallback((req: { title?: string | null; author?: string | null }) => {
    if (!authRef.current.user) {
      openAuthModal('signin');
      return;
    }
    guardNavigation(() => {
      const params = new URLSearchParams();
      if (req.title) params.set('title', req.title);
      if (req.author) params.set('author', req.author);
      const q = params.toString();
      navigate(q ? `/upload?${q}` : '/upload');
    });
  }, [openAuthModal, guardNavigation]);
  const handleBackFromPublicProfile = useCallback(() => {
    guardNavigation(() => {
      setActivePublicProfileKey(null);
      const target = lastBeforePublicProfileRouteRef.current || '/';
      const lower = target.toLowerCase();
      if (lower.startsWith('/u/') || lower.startsWith('/user/') || lower.startsWith('/read/')) {
        handleTabChange('home');
      } else {
        navigate(target);
      }
    });
  }, [handleTabChange, guardNavigation]);

  const handleAppRefresh = useCallback(async () => {
    guardNavigation(async () => {
      clearAllClientCaches();
      emitBooksChanged();
      emitCollectionsChanged();
      emitRequestsChanged();
      emitCategoriesChanged();
      emitSiteSettingsChanged();

      try {
        const a = await getActiveAnnouncement();
        setAnnouncement(a);
      } catch {}

      if (selectedBookRef.current?.id) {
        try {
          const freshBook = await getBookById(selectedBookRef.current.id);
          if (freshBook) {
            selectedBookRef.current = freshBook;
            setSelectedBook(freshBook);
          }
        } catch {}
      }

      if (typeof navigator !== 'undefined' && 'serviceWorker' in navigator && navigator.onLine) {
        try {
          const reg = await navigator.serviceWorker.getRegistration();
          if (reg) {
            await reg.update();
            if (reg.waiting) {
              reg.waiting.postMessage({ type: 'SKIP_WAITING' });
            }
          }
        } catch {}
      }

      setRefreshEpoch((e) => e + 1);
    });
  }, [guardNavigation]);

  return (
    <div className="min-h-screen w-full min-w-0 overflow-x-clip flex flex-col bg-[var(--bg)] text-[var(--ink)]">
      {/* Pull-to-Refresh gesture for standalone PWA & touch viewports */}
      <PullToRefresh disabled={Boolean(readingBook) || isAuthModalOpen || hasActiveGuards} onRefresh={handleAppRefresh} />

      {/* Offline Alert if user loses connection */}
      {isOffline && <OfflineBanner />}

      {/* Top Announcement Bar if active */}
      {announcement && (
        <div
          data-nosnippet
          className="backdrop-blur-md bg-[var(--surface-subtle)]/85 border-b border-[var(--line)] px-4 py-2 text-xs sm:text-sm text-center text-[var(--ink)]"
        >
          <span className="font-semibold">{announcement.title}</span> — {announcement.body}
        </div>
      )}

      {/* Top Navigation Bar */}
      <Header
        currentTab={selectedBook ? '' : currentTab}
        hidden={navHidden}
        onNavigate={handleTabChange}
        onSelectBook={handleSelectBook}
        onQuickRead={handleOpenReader}
        onRefreshApp={handleAppRefresh}
      />

      {/* Main Content Area with responsive skeleton fallback */}
      <main className="flex-1 w-full min-w-0 pt-1.5 sm:pt-2 pb-20 flex flex-col" id="main-content">
        <div className="flex-1 min-w-0">
          <Suspense
            fallback={
              <div className="max-w-6xl mx-auto px-4 sm:px-6 min-h-[55vh] flex items-center justify-center">
                <BookOpeningLoader size="md" />
              </div>
            }
          >
            {resolvingRoute && !selectedBook ? (
              <div className="max-w-6xl mx-auto px-4 sm:px-6 min-h-[55vh] flex items-center justify-center">
                <BookOpeningLoader size="md" />
              </div>
            ) : selectedBook ? (
              <div className="min-w-0 animate-screen-in" key={`${selectedBook.id}:${refreshEpoch}`}>
                <BookDetailScreen
                  key={selectedBook.id}
                  book={selectedBook}
                  onBack={handleBackFromBook}
                  onSelectRelatedBook={handleSelectBook}
                  onReadBook={handleOpenReader}
                  onSelectAuthor={handleSelectAuthorHash}
                  onUploadNewEdition={handleUploadNewEdition}
                />
              </div>
            ) : (
              <div className="min-w-0 animate-screen-in" key={`${currentTab}:${refreshEpoch}`}>
                {currentTab === 'home' && (
                  <HomeScreen
                    onSelectBook={handleSelectBook}
                    onQuickRead={handleOpenReader}
                    onNavigateToCategory={handleNavigateToCategory}
                    onNavigateToBrowse={handleNavigateToBrowse}
                    onSelectAuthor={handleSelectAuthorHash}
                    onNavigateToAuthors={handleNavigateToAuthors}
                  />
                )}
                {currentTab === 'browse' && (
                  <BrowseScreen
                    initialCategory={browseCategory}
                    onSelectBook={handleSelectBook}
                    onQuickRead={handleOpenReader}
                    onNavigateAuthors={handleNavigateToAuthors}
                  />
                )}
                {currentTab === 'authors' && (
                  <AuthorsScreen
                    authorName={activeAuthorName}
                    onSelectAuthor={handleSelectAuthorPage}
                    onBackToDirectory={handleBackToAuthorsDirectory}
                    onBackToBrowse={handleNavigateToBrowse}
                    onSelectBook={handleSelectBook}
                    onQuickRead={handleOpenReader}
                    onUploadForAuthor={handleUploadForAuthor}
                  />
                )}
                {currentTab === 'collections' && (
                  <CollectionsScreen
                    initialCollectionIdOrSlug={activeCollectionKey}
                    onSelectBook={handleSelectBook}
                    onQuickRead={handleOpenReader}
                    onOpenCollectionRoute={handleOpenCollectionRoute}
                  />
                )}
                {currentTab === 'demand' && (
                  <DemandScreen
                    onSelectBook={handleSelectBook}
                    onFulfillUpload={handleFulfillUpload}
                  />
                )}
                {currentTab === 'upload' && (
                  <UploadScreen
                    key={`${uploadEditionOf || ''}:${uploadAuthor || ''}:${uploadTitle || ''}`}
                    editionOfBookId={uploadEditionOf}
                    prefillAuthor={uploadAuthor}
                    prefillTitle={uploadTitle}
                    onUploadSuccess={handleNavigateToLibrary}
                    onViewBook={handleSelectBook}
                  />
                )}
                {currentTab === 'library' && (
                  <LibraryScreen
                    initialTab={libraryTab}
                    onSelectBook={handleSelectBook}
                    onQuickRead={handleOpenReader}
                    onNavigateToBrowse={handleNavigateToBrowse}
                  />
                )}
                {currentTab === 'profile' && (
                  <ProfileScreen onSelectBook={handleSelectBook} />
                )}
                {currentTab === 'public_profile' && activePublicProfileKey && (
                  <PublicProfileScreen
                    profileKey={activePublicProfileKey}
                    onSelectBook={handleSelectBook}
                    onBack={handleBackFromPublicProfile}
                  />
                )}
                {currentTab === 'admin' && <AdminScreen />}
                {(currentTab === 'privacy' || currentTab === 'dmca' || currentTab === 'terms') && (
                  <LegalScreen
                    doc={currentTab}
                    onNavigateDoc={(d) => handleTabChange(d)}
                    onBackHome={() => handleTabChange('home')}
                  />
                )}
              </div>
            )}
          </Suspense>
        </div>

        <footer
          data-nosnippet
          aria-label="Legal and site links"
          className="max-w-6xl w-full mx-auto px-3.5 sm:px-5 mt-6 pt-3.5 border-t border-[var(--line-subtle)] flex flex-wrap items-center justify-between gap-x-5 gap-y-2 text-xs text-[var(--muted)]"
        >
          <span>© {new Date().getFullYear()} boooqd</span>
          <nav aria-label="Legal navigation" className="flex flex-wrap items-center gap-x-5 gap-y-1.5">
            <a
              href="/privacy"
              className={`whitespace-nowrap transition-colors hover:text-[var(--ink)] ${
                !selectedBook && currentTab === 'privacy' ? 'text-[var(--ink)] font-semibold' : ''
              }`}
            >
              {t.legal.privacy}
            </a>
            <a
              href="/dmca"
              className={`whitespace-nowrap transition-colors hover:text-[var(--ink)] ${
                !selectedBook && currentTab === 'dmca' ? 'text-[var(--ink)] font-semibold' : ''
              }`}
            >
              {t.legal.dmca}
            </a>
            <a
              href="/terms"
              className={`whitespace-nowrap transition-colors hover:text-[var(--ink)] ${
                !selectedBook && currentTab === 'terms' ? 'text-[var(--ink)] font-semibold' : ''
              }`}
            >
              {t.legal.terms}
            </a>
          </nav>
        </footer>
      </main>

      {/* Mobile Bottom Navigation */}
      <BottomNav
        currentTab={selectedBook ? '' : currentTab}
        hidden={navHidden}
        onNavigate={handleTabChange}
      />

      {/* Fullscreen Strict-Range PDF Reader Overlay */}
      {readingBook && (
        <ReaderErrorBoundary
          lang={lang}
          onRetry={() => {
            const cur = readingBookRef.current;
            if (cur) setReadingBook({ ...cur });
          }}
          onClose={handleCloseReader}
        >
          <Suspense
            fallback={(() => {
              const th = READER_THEMES[readSavedReaderTheme()];
              return (
                <div className={`fixed inset-0 z-50 h-dvh w-full ${th.bg} ${th.ink}`}>
                  <Suspense fallback={null}>
                    <BookReadOpeningStage
                      title={readingBook.title}
                      author={readingBook.author}
                      coverUrl={normalizeWorkerCoverUrl(readingBook.cover_url)}
                      sizeBytes={readingBook.size_bytes}
                      pages={readingBook.pages}
                      progress={0.08}
                      isDocumentReady={false}
                      palette={th}
                    />
                  </Suspense>
                </div>
              );
            })()}
          >
            <PdfReaderScreen
              key={readingBook.id}
              book={readingBook}
              playlist={readerPlaylist}
              onSwitchPlaylistBook={handleSwitchPlaylistBook}
              onClose={handleCloseReader}
            />
          </Suspense>
        </ReaderErrorBoundary>
      )}

      {/* Entry Mood Check-In Modal ("What's your mood?") */}
      {isMoodPromptOpen && !readingBook && !isAuthModalOpen && <MoodCheckInModal />}

      {/* Supabase Live Auth Modal (loaded only when opened) */}
      {isAuthModalOpen && (
        <Suspense fallback={null}>
          <AuthModal />
        </Suspense>
      )}

      {/* Dedicated Frontend Host for Cloudflare Turnstile Challenges */}
      <TurnstileWidgetHost />
    </div>
  );
}

export default function App() {
  return (
    <AppConfigProvider>
      <AuthProvider>
        <I18nProvider>
          <ThemeProvider>
            <FeedPreferencesProvider>
              <NavigationGuardProvider>
                <MainApp />
              </NavigationGuardProvider>
            </FeedPreferencesProvider>
          </ThemeProvider>
        </I18nProvider>
      </AuthProvider>
    </AppConfigProvider>
  );
}
