import React, { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { useAuth } from './AuthContext';
import type {
  ExploreFeedSectionId,
  HeroFeedMode,
  LibraryFeedId,
} from '../types';

export const DEFAULT_LIBRARY_FEED_ORDER: readonly LibraryFeedId[] = [
  'collections',
  'bookmarks',
  'reading',
  'uploads',
  'history',
];

export const DEFAULT_EXPLORE_FEED_ORDER: readonly ExploreFeedSectionId[] = [
  'hero_trending',
  'continue_reading',
  'newly_added',
  'topics',
  'booklists',
  'authors',
];

export const DEFAULT_HERO_FEED_MODE: HeroFeedMode = 'mixed';

const STORAGE_KEYS = {
  libraryOrder: 'boooqd_library_feed_order_v1',
  libraryHidden: 'boooqd_library_feed_hidden_v1',
  exploreOrder: 'boooqd_explore_feed_order_v1',
  exploreHidden: 'boooqd_explore_feed_hidden_v1',
  heroMode: 'boooqd_explore_hero_mode_v1',
} as const;

const VALID_LIBRARY_FEEDS = new Set<LibraryFeedId>(DEFAULT_LIBRARY_FEED_ORDER);
const VALID_EXPLORE_SECTIONS = new Set<ExploreFeedSectionId>(DEFAULT_EXPLORE_FEED_ORDER);
const VALID_HERO_MODES = new Set<HeroFeedMode>(['mixed', 'trending', 'newest']);

function normalizeOrder<T extends string>(
  raw: unknown,
  defaults: readonly T[],
  validSet: ReadonlySet<T>
): T[] {
  const result: T[] = [];
  const seen = new Set<T>();

  if (Array.isArray(raw)) {
    for (const item of raw) {
      if (typeof item === 'string' && validSet.has(item as T) && !seen.has(item as T)) {
        seen.add(item as T);
        result.push(item as T);
      }
    }
  }

  for (const def of defaults) {
    if (!seen.has(def)) {
      seen.add(def);
      result.push(def);
    }
  }

  return result;
}

function normalizeHidden<T extends string>(
  raw: unknown,
  order: readonly T[],
  validSet: ReadonlySet<T>
): T[] {
  const hiddenSet = new Set<T>();
  if (Array.isArray(raw)) {
    for (const item of raw) {
      if (typeof item === 'string' && validSet.has(item as T)) {
        hiddenSet.add(item as T);
      }
    }
  }

  // Guarantee at least one item stays visible
  const visibleCount = order.filter((id) => !hiddenSet.has(id)).length;
  if (visibleCount === 0 && order.length > 0) {
    hiddenSet.delete(order[0]);
  }

  return order.filter((id) => hiddenSet.has(id));
}

function readJsonArray(key: string): unknown {
  try {
    if (typeof localStorage === 'undefined') return null;
    const raw = localStorage.getItem(key);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

function writeJson(key: string, value: unknown) {
  try {
    if (typeof localStorage !== 'undefined') {
      localStorage.setItem(key, JSON.stringify(value));
    }
  } catch {}
}

function readLocalString(key: string): string | null {
  try {
    return typeof localStorage !== 'undefined' ? localStorage.getItem(key) : null;
  } catch {
    return null;
  }
}

function writeLocalString(key: string, value: string) {
  try {
    if (typeof localStorage !== 'undefined') {
      localStorage.setItem(key, value);
    }
  } catch {}
}

interface FeedPreferencesContextType {
  libraryFeedOrder: LibraryFeedId[];
  libraryFeedHidden: LibraryFeedId[];
  visibleLibraryFeeds: LibraryFeedId[];
  moveLibraryFeed: (id: LibraryFeedId, delta: -1 | 1) => void;
  toggleLibraryFeedVisibility: (id: LibraryFeedId) => void;
  resetLibraryFeeds: () => void;

  exploreFeedOrder: ExploreFeedSectionId[];
  exploreFeedHidden: ExploreFeedSectionId[];
  visibleExploreSections: ExploreFeedSectionId[];
  heroFeedMode: HeroFeedMode;
  setHeroFeedMode: (mode: HeroFeedMode) => void;
  moveExploreSection: (id: ExploreFeedSectionId, delta: -1 | 1) => void;
  toggleExploreSectionVisibility: (id: ExploreFeedSectionId) => void;
  resetExploreFeed: () => void;
}

const FeedPreferencesContext = createContext<FeedPreferencesContextType | undefined>(undefined);

export const FeedPreferencesProvider: React.FC<{ children: React.ReactNode }> = ({
  children,
}) => {
  const { user, updatePreferences } = useAuth();

  const [libraryFeedOrder, setLibraryFeedOrder] = useState<LibraryFeedId[]>(() =>
    normalizeOrder(
      readJsonArray(STORAGE_KEYS.libraryOrder) ?? user?.preferences?.library_feed_order,
      DEFAULT_LIBRARY_FEED_ORDER,
      VALID_LIBRARY_FEEDS
    )
  );

  const [libraryFeedHidden, setLibraryFeedHidden] = useState<LibraryFeedId[]>(() => {
    const order = normalizeOrder(
      readJsonArray(STORAGE_KEYS.libraryOrder) ?? user?.preferences?.library_feed_order,
      DEFAULT_LIBRARY_FEED_ORDER,
      VALID_LIBRARY_FEEDS
    );
    return normalizeHidden(
      readJsonArray(STORAGE_KEYS.libraryHidden) ?? user?.preferences?.library_feed_hidden,
      order,
      VALID_LIBRARY_FEEDS
    );
  });

  const [exploreFeedOrder, setExploreFeedOrder] = useState<ExploreFeedSectionId[]>(() =>
    normalizeOrder(
      readJsonArray(STORAGE_KEYS.exploreOrder) ?? user?.preferences?.explore_feed_order,
      DEFAULT_EXPLORE_FEED_ORDER,
      VALID_EXPLORE_SECTIONS
    )
  );

  const [exploreFeedHidden, setExploreFeedHidden] = useState<ExploreFeedSectionId[]>(() => {
    const order = normalizeOrder(
      readJsonArray(STORAGE_KEYS.exploreOrder) ?? user?.preferences?.explore_feed_order,
      DEFAULT_EXPLORE_FEED_ORDER,
      VALID_EXPLORE_SECTIONS
    );
    return normalizeHidden(
      readJsonArray(STORAGE_KEYS.exploreHidden) ?? user?.preferences?.explore_feed_hidden,
      order,
      VALID_EXPLORE_SECTIONS
    );
  });

  const [heroFeedMode, setHeroFeedModeState] = useState<HeroFeedMode>(() => {
    const saved = readLocalString(STORAGE_KEYS.heroMode) as HeroFeedMode | null;
    if (saved && VALID_HERO_MODES.has(saved)) return saved;
    const pref = user?.preferences?.explore_hero_mode;
    if (pref && VALID_HERO_MODES.has(pref)) return pref;
    return DEFAULT_HERO_FEED_MODE;
  });

  // Sync account-saved feed preferences when profile loads
  useEffect(() => {
    const prefs = user?.preferences;
    if (!prefs) return;

    const nextLibOrder = prefs.library_feed_order
      ? normalizeOrder(prefs.library_feed_order, DEFAULT_LIBRARY_FEED_ORDER, VALID_LIBRARY_FEEDS)
      : null;

    if (nextLibOrder) {
      setLibraryFeedOrder(nextLibOrder);
      writeJson(STORAGE_KEYS.libraryOrder, nextLibOrder);
    }

    if (prefs.library_feed_hidden) {
      const orderToUse =
        nextLibOrder ||
        normalizeOrder(
          readJsonArray(STORAGE_KEYS.libraryOrder),
          DEFAULT_LIBRARY_FEED_ORDER,
          VALID_LIBRARY_FEEDS
        );
      const nextLibHidden = normalizeHidden(
        prefs.library_feed_hidden,
        orderToUse,
        VALID_LIBRARY_FEEDS
      );
      setLibraryFeedHidden(nextLibHidden);
      writeJson(STORAGE_KEYS.libraryHidden, nextLibHidden);
    }

    const nextExpOrder = prefs.explore_feed_order
      ? normalizeOrder(prefs.explore_feed_order, DEFAULT_EXPLORE_FEED_ORDER, VALID_EXPLORE_SECTIONS)
      : null;

    if (nextExpOrder) {
      setExploreFeedOrder(nextExpOrder);
      writeJson(STORAGE_KEYS.exploreOrder, nextExpOrder);
    }

    if (prefs.explore_feed_hidden) {
      const orderToUse =
        nextExpOrder ||
        normalizeOrder(
          readJsonArray(STORAGE_KEYS.exploreOrder),
          DEFAULT_EXPLORE_FEED_ORDER,
          VALID_EXPLORE_SECTIONS
        );
      const nextExpHidden = normalizeHidden(
        prefs.explore_feed_hidden,
        orderToUse,
        VALID_EXPLORE_SECTIONS
      );
      setExploreFeedHidden(nextExpHidden);
      writeJson(STORAGE_KEYS.exploreHidden, nextExpHidden);
    }

    if (prefs.explore_hero_mode && VALID_HERO_MODES.has(prefs.explore_hero_mode)) {
      setHeroFeedModeState(prefs.explore_hero_mode);
      writeLocalString(STORAGE_KEYS.heroMode, prefs.explore_hero_mode);
    }
  }, [user?.preferences]);

  const moveLibraryFeed = useCallback(
    (id: LibraryFeedId, delta: -1 | 1) => {
      setLibraryFeedOrder((prev) => {
        const idx = prev.indexOf(id);
        const nextIdx = idx + delta;
        if (idx === -1 || nextIdx < 0 || nextIdx >= prev.length) return prev;
        const copy = [...prev];
        const [moved] = copy.splice(idx, 1);
        copy.splice(nextIdx, 0, moved);
        writeJson(STORAGE_KEYS.libraryOrder, copy);
        void updatePreferences({ library_feed_order: copy });
        return copy;
      });
    },
    [updatePreferences]
  );

  const toggleLibraryFeedVisibility = useCallback(
    (id: LibraryFeedId) => {
      setLibraryFeedHidden((prev) => {
        const currentlyHidden = prev.includes(id);
        if (!currentlyHidden) {
          const visibleCount = libraryFeedOrder.filter((item) => !prev.includes(item)).length;
          if (visibleCount <= 1) return prev;
        }
        const nextSet = new Set(prev);
        if (currentlyHidden) nextSet.delete(id);
        else nextSet.add(id);
        const nextHidden = libraryFeedOrder.filter((item) => nextSet.has(item));
        writeJson(STORAGE_KEYS.libraryHidden, nextHidden);
        void updatePreferences({ library_feed_hidden: nextHidden });
        return nextHidden;
      });
    },
    [libraryFeedOrder, updatePreferences]
  );

  const resetLibraryFeeds = useCallback(() => {
    const nextOrder = [...DEFAULT_LIBRARY_FEED_ORDER];
    const nextHidden: LibraryFeedId[] = [];
    setLibraryFeedOrder(nextOrder);
    setLibraryFeedHidden(nextHidden);
    writeJson(STORAGE_KEYS.libraryOrder, nextOrder);
    writeJson(STORAGE_KEYS.libraryHidden, nextHidden);
    void updatePreferences({
      library_feed_order: nextOrder,
      library_feed_hidden: nextHidden,
    });
  }, [updatePreferences]);

  const moveExploreSection = useCallback(
    (id: ExploreFeedSectionId, delta: -1 | 1) => {
      setExploreFeedOrder((prev) => {
        const idx = prev.indexOf(id);
        const nextIdx = idx + delta;
        if (idx === -1 || nextIdx < 0 || nextIdx >= prev.length) return prev;
        const copy = [...prev];
        const [moved] = copy.splice(idx, 1);
        copy.splice(nextIdx, 0, moved);
        writeJson(STORAGE_KEYS.exploreOrder, copy);
        void updatePreferences({ explore_feed_order: copy });
        return copy;
      });
    },
    [updatePreferences]
  );

  const toggleExploreSectionVisibility = useCallback(
    (id: ExploreFeedSectionId) => {
      setExploreFeedHidden((prev) => {
        const currentlyHidden = prev.includes(id);
        if (!currentlyHidden) {
          const visibleCount = exploreFeedOrder.filter((item) => !prev.includes(item)).length;
          if (visibleCount <= 1) return prev;
        }
        const nextSet = new Set(prev);
        if (currentlyHidden) nextSet.delete(id);
        else nextSet.add(id);
        const nextHidden = exploreFeedOrder.filter((item) => nextSet.has(item));
        writeJson(STORAGE_KEYS.exploreHidden, nextHidden);
        void updatePreferences({ explore_feed_hidden: nextHidden });
        return nextHidden;
      });
    },
    [exploreFeedOrder, updatePreferences]
  );

  const setHeroFeedMode = useCallback(
    (mode: HeroFeedMode) => {
      if (!VALID_HERO_MODES.has(mode)) return;
      setHeroFeedModeState(mode);
      writeLocalString(STORAGE_KEYS.heroMode, mode);
      void updatePreferences({ explore_hero_mode: mode });
    },
    [updatePreferences]
  );

  const resetExploreFeed = useCallback(() => {
    const nextOrder = [...DEFAULT_EXPLORE_FEED_ORDER];
    const nextHidden: ExploreFeedSectionId[] = [];
    setExploreFeedOrder(nextOrder);
    setExploreFeedHidden(nextHidden);
    setHeroFeedModeState(DEFAULT_HERO_FEED_MODE);
    writeJson(STORAGE_KEYS.exploreOrder, nextOrder);
    writeJson(STORAGE_KEYS.exploreHidden, nextHidden);
    writeLocalString(STORAGE_KEYS.heroMode, DEFAULT_HERO_FEED_MODE);
    void updatePreferences({
      explore_feed_order: nextOrder,
      explore_feed_hidden: nextHidden,
      explore_hero_mode: DEFAULT_HERO_FEED_MODE,
    });
  }, [updatePreferences]);

  const visibleLibraryFeeds = useMemo(() => {
    const hiddenSet = new Set(libraryFeedHidden);
    const visible = libraryFeedOrder.filter((id) => !hiddenSet.has(id));
    return visible.length > 0 ? visible : [libraryFeedOrder[0] || 'collections'];
  }, [libraryFeedOrder, libraryFeedHidden]);

  const visibleExploreSections = useMemo(() => {
    const hiddenSet = new Set(exploreFeedHidden);
    const visible = exploreFeedOrder.filter((id) => !hiddenSet.has(id));
    return visible.length > 0 ? visible : [exploreFeedOrder[0] || 'hero_trending'];
  }, [exploreFeedOrder, exploreFeedHidden]);

  const value = useMemo<FeedPreferencesContextType>(
    () => ({
      libraryFeedOrder,
      libraryFeedHidden,
      visibleLibraryFeeds,
      moveLibraryFeed,
      toggleLibraryFeedVisibility,
      resetLibraryFeeds,
      exploreFeedOrder,
      exploreFeedHidden,
      visibleExploreSections,
      heroFeedMode,
      setHeroFeedMode,
      moveExploreSection,
      toggleExploreSectionVisibility,
      resetExploreFeed,
    }),
    [
      libraryFeedOrder,
      libraryFeedHidden,
      visibleLibraryFeeds,
      moveLibraryFeed,
      toggleLibraryFeedVisibility,
      resetLibraryFeeds,
      exploreFeedOrder,
      exploreFeedHidden,
      visibleExploreSections,
      heroFeedMode,
      setHeroFeedMode,
      moveExploreSection,
      toggleExploreSectionVisibility,
      resetExploreFeed,
    ]
  );

  return (
    <FeedPreferencesContext.Provider value={value}>
      {children}
    </FeedPreferencesContext.Provider>
  );
};

export function useFeedPreferences() {
  const ctx = useContext(FeedPreferencesContext);
  if (!ctx) {
    throw new Error('useFeedPreferences must be used within FeedPreferencesProvider');
  }
  return ctx;
}
