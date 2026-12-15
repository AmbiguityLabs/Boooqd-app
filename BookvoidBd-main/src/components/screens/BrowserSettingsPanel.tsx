import React, { useMemo, useState } from 'react';
import {
  ArrowDown,
  ArrowUp,
  Bell,
  Check,
  ChevronRight,
  Compass,
  ListVideo,
  LogIn,
  LogOut,
  Monitor,
  Moon,
  Palette,
  RotateCcw,
  Search,
  ShieldCheck,
  SlidersHorizontal,
  Sun,
  User as UserIcon,
  X,
} from 'lucide-react';
import { useI18n } from '../../context/I18nContext';
import { MOOD_PRESETS, PALETTE_PRESETS, useTheme } from '../../context/ThemeContext';
import { useFeedPreferences } from '../../context/FeedPreferencesContext';
import { useDoubleClickConfirm } from '../ui/ConfirmWarningModal';
import type {
  ColorToneMode,
  ExploreFeedSectionId,
  HeroFeedMode,
  LibraryFeedId,
  Profile,
} from '../../types';

export type BrowserSettingsCategory = 'general' | 'feeds' | 'moodColors' | 'account';

interface BrowserSettingsPanelProps {
  user: Profile | null;
  roleLabel?: string;
  isAdminOrMod: boolean;
  unreadCount: number;
  pendingBooksCount: number;
  onOpenNotifications: () => void;
  onOpenEditProfile: () => void;
  onRequestSignOut: () => void;
  onOpenAuthModal: (mode: 'signin' | 'signup') => void;
}

interface SearchableRowSpec {
  id: string;
  category: BrowserSettingsCategory;
  searchText: string;
}

export const BrowserSettingsPanel: React.FC<BrowserSettingsPanelProps> = ({
  user,
  roleLabel,
  isAdminOrMod,
  unreadCount,
  pendingBooksCount,
  onOpenNotifications,
  onOpenEditProfile,
  onRequestSignOut,
  onOpenAuthModal,
}) => {
  const { t, lang, setLang, formatNumber } = useI18n();
  const {
    themeMode,
    setThemeMode,
    isDark,
    mood,
    setMood,
    palette,
    setPalette,
    customColor,
    setCustomColor,
    colorTone,
    setColorTone,
    openMoodPrompt,
    resetAppearance,
  } = useTheme();
  const {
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
  } = useFeedPreferences();

  const { isArmed, trigger: triggerDouble, onDoubleClick: onDoubleTrigger } =
    useDoubleClickConfirm();

  const [activeCategory, setActiveCategory] = useState<BrowserSettingsCategory>('general');
  const [searchQuery, setSearchQuery] = useState('');

  const st = t.settings;

  const categories: Array<{
    id: BrowserSettingsCategory;
    label: string;
    icon: React.ComponentType<{ className?: string }>;
  }> = [
    { id: 'general', label: st.catGeneral, icon: SlidersHorizontal },
    { id: 'feeds', label: st.catFeeds, icon: Compass },
    { id: 'moodColors', label: st.catMoodColors, icon: Palette },
    { id: 'account', label: st.catAccount, icon: UserIcon },
  ];

  const normalizedQuery = searchQuery.trim().toLowerCase();
  const isSearching = normalizedQuery.length > 0;

  const searchableRows = useMemo<SearchableRowSpec[]>(
    () => [
      {
        id: 'theme',
        category: 'general',
        searchText: `${t.profile.themeMode} ${st.themeDesc} ${t.profile.systemTheme} ${t.profile.lightTheme} ${t.profile.darkTheme} dark light`,
      },
      {
        id: 'language',
        category: 'general',
        searchText: `${t.profile.language} ${st.languageDesc} english bangla বাংলা`,
      },
      {
        id: 'libraryFeeds',
        category: 'feeds',
        searchText: `${st.catFeeds} ${st.libraryFeedsTitle} ${st.libraryFeedsDesc} ${t.library.collections} ${t.library.bookmarks} ${t.library.continueReading} ${t.library.contributions} ${t.library.history} booklist library feed order shuffle লাইব্রেরি বুকলিস্ট`,
      },
      {
        id: 'exploreFeed',
        category: 'feeds',
        searchText: `${st.exploreFeedTitle} ${st.exploreFeedDesc} ${st.exploreHeroModeTitle} ${st.exploreHeroMixed} ${st.exploreHeroTrending} ${st.exploreHeroNewest} ${st.exploreSectionHero} ${st.exploreSectionContinue} ${st.exploreSectionNewlyAdded} ${st.exploreSectionTopics} ${st.exploreSectionBooklists} ${st.exploreSectionAuthors} explore home feed order এক্সপ্লোর ফিড`,
      },
      {
        id: 'moodSelector',
        category: 'moodColors',
        searchText: `${st.catMoodColors} ${st.moodTitle} ${st.moodDesc} ${st.openMoodCheckIn} ${st.moodQuestion} calm focused curious inspired warm energetic romantic serene মুড রঙ`,
      },
      {
        id: 'paletteSelector',
        category: 'moodColors',
        searchText: `${st.paletteTitle} ${st.paletteDesc} ${PALETTE_PRESETS.map((p) => `${p.labelEn} ${p.labelBn}`).join(' ')} color palette রঙ প্যালেট`,
      },
      {
        id: 'customColor',
        category: 'moodColors',
        searchText: `${st.customColorTitle} ${st.customColorDesc} hex picker custom color কাস্টম রঙ`,
      },
      {
        id: 'colorTone',
        category: 'moodColors',
        searchText: `${st.colorToneTitle} ${st.colorToneDesc} ${st.toneNeutral} ${st.toneTinted} ${st.toneVivid} atmosphere background tint আবহ`,
      },
      {
        id: 'accountRow',
        category: 'account',
        searchText: `${st.accountIdentity} ${st.guestAccountTitle} ${t.profile.customizeChannel} ${t.profile.logout} ${t.profile.login} notifications moderation`,
      },
      {
        id: 'legalLinks',
        category: 'account',
        searchText: `${t.legal.privacy} ${t.legal.dmca} ${t.legal.terms} privacy dmca terms tos legal policy`,
      },
    ],
    [t, st]
  );

  const visibleRowIds = useMemo(() => {
    if (!isSearching) return null;
    const set = new Set<string>();
    for (const r of searchableRows) {
      if (r.searchText.toLowerCase().includes(normalizedQuery)) {
        set.add(r.id);
      }
    }
    return set;
  }, [isSearching, normalizedQuery, searchableRows]);

  const showRow = (id: string) => (visibleRowIds ? visibleRowIds.has(id) : true);
  const showSection = (cat: BrowserSettingsCategory) => {
    if (!isSearching) return activeCategory === cat;
    return searchableRows.some((r) => r.category === cat && visibleRowIds?.has(r.id));
  };

  const anySearchMatch = !isSearching || (visibleRowIds ? visibleRowIds.size > 0 : true);

  return (
    <div className="w-full min-w-0 flex flex-col gap-5 animate-fade-in">
      {/* Settings Header Strip: Title + Live Search Bar */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-3 border-b border-[var(--line-subtle)]">
        <h2 className="text-lg sm:text-xl font-bold font-display text-[var(--ink)] tracking-tight truncate">
          {st.title}
        </h2>

        <div className="relative w-full sm:w-72 md:w-80 shrink-0">
          <Search
            className="w-4 h-4 text-[var(--muted)] absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none"
            aria-hidden="true"
          />
          <input
            type="search"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder={st.searchPlaceholder}
            aria-label={st.searchPlaceholder}
            className="w-full h-10 pl-10 pr-9 rounded-full bg-[var(--surface)] border border-[var(--line)] text-sm text-[var(--ink)] placeholder:text-[var(--text-muted)] focus:outline-none focus:border-[var(--brand)] transition-colors"
          />
          {searchQuery && (
            <button
              type="button"
              onClick={() => setSearchQuery('')}
              aria-label={st.clearSearch}
              className="absolute right-2 top-1/2 -translate-y-1/2 w-7 h-7 rounded-full flex items-center justify-center text-[var(--muted)] hover:text-[var(--ink)] hover:bg-[var(--surface-subtle)] cursor-pointer"
            >
              <X className="w-3.5 h-3.5" aria-hidden="true" />
            </button>
          )}
        </div>
      </div>

      {/* Responsive Two-Column Settings Shell */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start min-w-0">
        {/* Left Navigation Rail (Desktop) / Horizontal Scroll Tabs (Mobile) */}
        <aside
          aria-label={st.title}
          className="lg:col-span-3 lg:sticky lg:top-20 min-w-0"
        >
          <nav className="flex lg:flex-col gap-1 overflow-x-auto no-scrollbar pb-1 lg:pb-0">
            {categories.map((cat) => {
              const Icon = cat.icon;
              const isActive = !isSearching && activeCategory === cat.id;
              return (
                <button
                  key={cat.id}
                  type="button"
                  onClick={() => {
                    setSearchQuery('');
                    setActiveCategory(cat.id);
                  }}
                  className={`min-h-[44px] px-3.5 py-2 rounded-xl flex items-center gap-3 text-sm font-medium transition-colors whitespace-nowrap shrink-0 cursor-pointer text-left ${
                    isActive
                      ? 'bg-[var(--brand-50)] text-[var(--brand)] font-semibold'
                      : 'text-[var(--muted)] hover:text-[var(--ink)] hover:bg-[var(--surface-subtle)]/75'
                  }`}
                >
                  <Icon className="w-4 h-4 shrink-0" aria-hidden="true" />
                  <span>{cat.label}</span>
                </button>
              );
            })}
          </nav>
        </aside>

        {/* Right Settings Content Column */}
        <div className="lg:col-span-9 min-w-0 flex flex-col gap-6">
          {!anySearchMatch && (
            <div className="vector-panel p-8 text-center flex flex-col items-center gap-3">
              <p className="text-sm font-medium text-[var(--muted)]">{st.noSearchMatches}</p>
              <button
                type="button"
                onClick={() => setSearchQuery('')}
                className="min-h-[40px] px-4 rounded-full text-xs font-semibold text-[var(--brand)] bg-[var(--brand-50)] hover:opacity-90 cursor-pointer"
              >
                {st.clearSearch}
              </button>
            </div>
          )}

          {/* =============================================================== */}
          {/* SECTION 1: GENERAL (Theme Mode, Language, Bengali Numerals)     */}
          {/* =============================================================== */}
          {showSection('general') && (
            <section aria-label={st.catGeneral} className="flex flex-col gap-2">
              <h3 className="text-xs font-semibold text-[var(--muted)] px-1">
                {st.catGeneral}
              </h3>
              <div className="vector-panel overflow-hidden divide-y divide-[var(--line-subtle)]">
                {showRow('theme') && (
                  <div className="px-4 sm:px-5 py-3.5 min-h-[60px] flex flex-wrap sm:flex-nowrap items-center justify-between gap-3">
                    <div className="flex flex-col min-w-0">
                      <span className="text-sm font-medium text-[var(--ink)]">
                        {t.profile.themeMode}
                      </span>
                      <span className="text-xs text-[var(--muted)]">{st.themeDesc}</span>
                    </div>

                    <div className="inline-flex items-center p-1 rounded-xl bg-[var(--surface-subtle)] border border-[var(--line)] text-xs font-medium shrink-0">
                      {(
                        [
                          { id: 'system', label: t.profile.systemTheme, icon: Monitor },
                          { id: 'light', label: t.profile.lightTheme, icon: Sun },
                          { id: 'dark', label: t.profile.darkTheme, icon: Moon },
                        ] as const
                      ).map((opt) => {
                        const Icon = opt.icon;
                        const active = themeMode === opt.id;
                        return (
                          <button
                            key={opt.id}
                            type="button"
                            onClick={(e) => setThemeMode(opt.id, e)}
                            className={`min-h-[34px] px-3 rounded-lg inline-flex items-center gap-1.5 transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                              active
                                ? 'bg-[var(--surface)] text-[var(--ink)] font-semibold shadow-2xs'
                                : 'text-[var(--muted)] hover:text-[var(--ink)]'
                            }`}
                          >
                            <Icon className="w-3.5 h-3.5 shrink-0" aria-hidden="true" />
                            <span>{opt.label}</span>
                          </button>
                        );
                      })}
                    </div>
                  </div>
                )}

                {showRow('language') && (
                  <div className="px-4 sm:px-5 py-3.5 min-h-[60px] flex flex-wrap sm:flex-nowrap items-center justify-between gap-3">
                    <div className="flex flex-col min-w-0">
                      <span className="text-sm font-medium text-[var(--ink)]">
                        {t.profile.language}
                      </span>
                      <span className="text-xs text-[var(--muted)]">{st.languageDesc}</span>
                    </div>

                    <div className="inline-flex items-center p-1 rounded-xl bg-[var(--surface-subtle)] border border-[var(--line)] text-xs font-medium shrink-0">
                      <button
                        type="button"
                        onClick={() => setLang('bn')}
                        className={`min-h-[34px] px-3 rounded-lg transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                          lang === 'bn'
                            ? 'bg-[var(--surface)] text-[var(--ink)] font-semibold shadow-2xs'
                            : 'text-[var(--muted)] hover:text-[var(--ink)]'
                        }`}
                      >
                        বাংলা
                      </button>
                      <button
                        type="button"
                        onClick={() => setLang('en')}
                        className={`min-h-[34px] px-3 rounded-lg transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                          lang === 'en'
                            ? 'bg-[var(--surface)] text-[var(--ink)] font-semibold shadow-2xs'
                            : 'text-[var(--muted)] hover:text-[var(--ink)]'
                        }`}
                      >
                        English
                      </button>
                    </div>
                  </div>
                )}
              </div>
            </section>
          )}

          {/* =============================================================== */}
          {/* SECTION 2: EXPLORE & LIBRARY FEEDS                              */}
          {/* =============================================================== */}
          {showSection('feeds') && (
            <section aria-label={st.catFeeds} className="flex flex-col gap-5">
              {showRow('libraryFeeds') && (
                <div className="flex flex-col gap-2">
                  <div className="flex items-center justify-between gap-2 px-1">
                    <div className="flex flex-col min-w-0">
                      <h3 className="text-xs font-semibold text-[var(--muted)]">
                        {st.libraryFeedsTitle}
                      </h3>
                      <p className="text-[11px] text-[var(--text-muted)]">
                        {st.libraryFeedsDesc}
                      </p>
                    </div>
                    <button
                      type="button"
                      onClick={resetLibraryFeeds}
                      className="inline-flex items-center gap-1 text-xs font-medium text-[var(--muted)] hover:text-[var(--brand)] transition-colors whitespace-nowrap shrink-0 cursor-pointer"
                    >
                      <RotateCcw className="w-3 h-3" aria-hidden="true" />
                      <span>{st.libraryFeedsReset}</span>
                    </button>
                  </div>

                  <div className="vector-panel overflow-hidden divide-y divide-[var(--line-subtle)]">
                    {(() => {
                      const feedMeta: Record<
                        LibraryFeedId,
                        {
                          label: string;
                          desc: string;
                          isBooklist?: boolean;
                        }
                      > = {
                        collections: {
                          label: t.library.collections,
                          desc: st.libraryFeedCollectionsDesc,
                          isBooklist: true,
                        },
                        bookmarks: {
                          label: t.library.bookmarks,
                          desc: st.libraryFeedBookmarksDesc,
                        },
                        reading: {
                          label: t.library.continueReading,
                          desc: st.libraryFeedReadingDesc,
                        },
                        uploads: {
                          label: t.library.contributions,
                          desc: st.libraryFeedUploadsDesc,
                        },
                        history: {
                          label: t.library.history,
                          desc: st.libraryFeedHistoryDesc,
                        },
                      };

                      const firstVisibleId = visibleLibraryFeeds[0];

                      return libraryFeedOrder.map((id, idx) => {
                        const meta = feedMeta[id];
                        const isVisible = !libraryFeedHidden.includes(id);
                        const isOnlyVisible = isVisible && visibleLibraryFeeds.length <= 1;
                        const isDefaultFirst = id === firstVisibleId;

                        return (
                          <div
                            key={id}
                            className={`px-4 sm:px-5 py-3 flex items-center justify-between gap-3 transition-opacity ${
                              isVisible ? 'opacity-100' : 'opacity-55'
                            }`}
                          >
                            <div className="flex items-center gap-3 min-w-0 flex-1">
                              <span className="w-6 h-6 rounded-lg bg-[var(--surface-subtle)] border border-[var(--line)] text-[11px] font-bold text-[var(--muted)] tabular-nums inline-flex items-center justify-center shrink-0">
                                {formatNumber(idx + 1)}
                              </span>
                              <div className="flex flex-col min-w-0">
                                <div className="flex items-center gap-1.5 min-w-0 flex-wrap">
                                  {meta.isBooklist && (
                                    <ListVideo className="w-3.5 h-3.5 text-[var(--brand)] shrink-0" aria-hidden="true" />
                                  )}
                                  <span className="text-sm font-medium text-[var(--ink)] truncate">
                                    {meta.label}
                                  </span>
                                  {isDefaultFirst && (
                                    <span className="text-[10px] font-semibold px-1.5 py-0.5 rounded bg-[var(--brand-50)] text-[var(--brand)] whitespace-nowrap shrink-0">
                                      {st.libraryFeedDefaultBadge}
                                    </span>
                                  )}
                                </div>
                                <span className="text-xs text-[var(--muted)] truncate">
                                  {meta.desc}
                                </span>
                              </div>
                            </div>

                            <div className="flex items-center gap-1.5 shrink-0">
                              <button
                                type="button"
                                disabled={idx === 0}
                                onClick={() => moveLibraryFeed(id, -1)}
                                aria-label={`${st.moveUp}: ${meta.label}`}
                                title={st.moveUp}
                                className="w-8 h-8 rounded-lg bg-[var(--surface-subtle)] border border-[var(--line)] text-[var(--muted)] hover:text-[var(--ink)] disabled:opacity-35 inline-flex items-center justify-center cursor-pointer disabled:cursor-not-allowed"
                              >
                                <ArrowUp className="w-3.5 h-3.5" aria-hidden="true" />
                              </button>
                              <button
                                type="button"
                                disabled={idx === libraryFeedOrder.length - 1}
                                onClick={() => moveLibraryFeed(id, 1)}
                                aria-label={`${st.moveDown}: ${meta.label}`}
                                title={st.moveDown}
                                className="w-8 h-8 rounded-lg bg-[var(--surface-subtle)] border border-[var(--line)] text-[var(--muted)] hover:text-[var(--ink)] disabled:opacity-35 inline-flex items-center justify-center cursor-pointer disabled:cursor-not-allowed"
                              >
                                <ArrowDown className="w-3.5 h-3.5" aria-hidden="true" />
                              </button>
                              <button
                                type="button"
                                role="switch"
                                aria-checked={isVisible}
                                aria-label={meta.label}
                                disabled={isOnlyVisible}
                                onClick={() => toggleLibraryFeedVisibility(id)}
                                className={`ml-1 relative inline-flex h-6 w-11 shrink-0 rounded-full border-2 border-transparent transition-colors duration-200 ease-in-out focus:outline-none focus-visible:ring-2 focus-visible:ring-[var(--brand)] ${
                                  isOnlyVisible ? 'opacity-50 cursor-not-allowed' : 'cursor-pointer'
                                } ${isVisible ? 'bg-[var(--brand)]' : 'bg-[var(--line)]'}`}
                              >
                                <span
                                  aria-hidden="true"
                                  className={`pointer-events-none inline-block h-5 w-5 transform rounded-full bg-white shadow ring-0 transition duration-200 ease-in-out ${
                                    isVisible ? 'translate-x-5' : 'translate-x-0'
                                  }`}
                                />
                              </button>
                            </div>
                          </div>
                        );
                      });
                    })()}
                  </div>
                </div>
              )}

              {showRow('exploreFeed') && (
                <div className="flex flex-col gap-2">
                  <div className="flex items-center justify-between gap-2 px-1">
                    <div className="flex flex-col min-w-0">
                      <h3 className="text-xs font-semibold text-[var(--muted)]">
                        {st.exploreFeedTitle}
                      </h3>
                      <p className="text-[11px] text-[var(--text-muted)]">
                        {st.exploreFeedDesc}
                      </p>
                    </div>
                    <button
                      type="button"
                      onClick={resetExploreFeed}
                      className="inline-flex items-center gap-1 text-xs font-medium text-[var(--muted)] hover:text-[var(--brand)] transition-colors whitespace-nowrap shrink-0 cursor-pointer"
                    >
                      <RotateCcw className="w-3 h-3" aria-hidden="true" />
                      <span>{st.exploreFeedReset}</span>
                    </button>
                  </div>

                  <div className="vector-panel overflow-hidden divide-y divide-[var(--line-subtle)]">
                    {/* Hero Showcase Mix */}
                    <div className="px-4 sm:px-5 py-3.5 flex flex-wrap sm:flex-nowrap items-center justify-between gap-3">
                      <div className="flex flex-col min-w-0">
                        <span className="text-sm font-medium text-[var(--ink)]">
                          {st.exploreHeroModeTitle}
                        </span>
                        <span className="text-xs text-[var(--muted)]">
                          {st.exploreHeroModeDesc}
                        </span>
                      </div>

                      <div className="inline-flex flex-wrap items-center p-1 rounded-xl bg-[var(--surface-subtle)] border border-[var(--line)] text-xs font-medium shrink-0">
                        {(
                          [
                            { id: 'mixed', label: st.exploreHeroMixed },
                            { id: 'trending', label: st.exploreHeroTrending },
                            { id: 'newest', label: st.exploreHeroNewest },
                          ] as ReadonlyArray<{ id: HeroFeedMode; label: string }>
                        ).map((opt) => {
                          const active = heroFeedMode === opt.id;
                          return (
                            <button
                              key={opt.id}
                              type="button"
                              onClick={() => setHeroFeedMode(opt.id)}
                              className={`min-h-[34px] px-3 rounded-lg transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                                active
                                  ? 'bg-[var(--surface)] text-[var(--ink)] font-semibold shadow-2xs'
                                  : 'text-[var(--muted)] hover:text-[var(--ink)]'
                              }`}
                            >
                              {opt.label}
                            </button>
                          );
                        })}
                      </div>
                    </div>

                    {/* Reorderable Explore Feed Sections */}
                    {(() => {
                      const sectionMeta: Record<
                        ExploreFeedSectionId,
                        {
                          label: string;
                          desc: string;
                          isBooklist?: boolean;
                        }
                      > = {
                        hero_trending: {
                          label: st.exploreSectionHero,
                          desc: st.exploreSectionHeroDesc,
                        },
                        continue_reading: {
                          label: st.exploreSectionContinue,
                          desc: st.exploreSectionContinueDesc,
                        },
                        newly_added: {
                          label: st.exploreSectionNewlyAdded,
                          desc: st.exploreSectionNewlyAddedDesc,
                        },
                        topics: {
                          label: st.exploreSectionTopics,
                          desc: st.exploreSectionTopicsDesc,
                        },
                        booklists: {
                          label: st.exploreSectionBooklists,
                          desc: st.exploreSectionBooklistsDesc,
                          isBooklist: true,
                        },
                        authors: {
                          label: st.exploreSectionAuthors,
                          desc: st.exploreSectionAuthorsDesc,
                        },
                      };

                      return exploreFeedOrder.map((id, idx) => {
                        const meta = sectionMeta[id];
                        const isVisible = !exploreFeedHidden.includes(id);
                        const isOnlyVisible = isVisible && visibleExploreSections.length <= 1;

                        return (
                          <div
                            key={id}
                            className={`px-4 sm:px-5 py-3 flex items-center justify-between gap-3 transition-opacity ${
                              isVisible ? 'opacity-100' : 'opacity-55'
                            }`}
                          >
                            <div className="flex items-center gap-3 min-w-0 flex-1">
                              <span className="w-6 h-6 rounded-lg bg-[var(--surface-subtle)] border border-[var(--line)] text-[11px] font-bold text-[var(--muted)] tabular-nums inline-flex items-center justify-center shrink-0">
                                {formatNumber(idx + 1)}
                              </span>
                              <div className="flex flex-col min-w-0">
                                <div className="flex items-center gap-1.5 min-w-0">
                                  {meta.isBooklist && (
                                    <ListVideo className="w-3.5 h-3.5 text-[var(--brand)] shrink-0" aria-hidden="true" />
                                  )}
                                  <span className="text-sm font-medium text-[var(--ink)] truncate">
                                    {meta.label}
                                  </span>
                                </div>
                                <span className="text-xs text-[var(--muted)] truncate">
                                  {meta.desc}
                                </span>
                              </div>
                            </div>

                            <div className="flex items-center gap-1.5 shrink-0">
                              <button
                                type="button"
                                disabled={idx === 0}
                                onClick={() => moveExploreSection(id, -1)}
                                aria-label={`${st.moveUp}: ${meta.label}`}
                                title={st.moveUp}
                                className="w-8 h-8 rounded-lg bg-[var(--surface-subtle)] border border-[var(--line)] text-[var(--muted)] hover:text-[var(--ink)] disabled:opacity-35 inline-flex items-center justify-center cursor-pointer disabled:cursor-not-allowed"
                              >
                                <ArrowUp className="w-3.5 h-3.5" aria-hidden="true" />
                              </button>
                              <button
                                type="button"
                                disabled={idx === exploreFeedOrder.length - 1}
                                onClick={() => moveExploreSection(id, 1)}
                                aria-label={`${st.moveDown}: ${meta.label}`}
                                title={st.moveDown}
                                className="w-8 h-8 rounded-lg bg-[var(--surface-subtle)] border border-[var(--line)] text-[var(--muted)] hover:text-[var(--ink)] disabled:opacity-35 inline-flex items-center justify-center cursor-pointer disabled:cursor-not-allowed"
                              >
                                <ArrowDown className="w-3.5 h-3.5" aria-hidden="true" />
                              </button>
                              <button
                                type="button"
                                role="switch"
                                aria-checked={isVisible}
                                aria-label={meta.label}
                                disabled={isOnlyVisible}
                                onClick={() => toggleExploreSectionVisibility(id)}
                                className={`ml-1 relative inline-flex h-6 w-11 shrink-0 rounded-full border-2 border-transparent transition-colors duration-200 ease-in-out focus:outline-none focus-visible:ring-2 focus-visible:ring-[var(--brand)] ${
                                  isOnlyVisible ? 'opacity-50 cursor-not-allowed' : 'cursor-pointer'
                                } ${isVisible ? 'bg-[var(--brand)]' : 'bg-[var(--line)]'}`}
                              >
                                <span
                                  aria-hidden="true"
                                  className={`pointer-events-none inline-block h-5 w-5 transform rounded-full bg-white shadow ring-0 transition duration-200 ease-in-out ${
                                    isVisible ? 'translate-x-5' : 'translate-x-0'
                                  }`}
                                />
                              </button>
                            </div>
                          </div>
                        );
                      });
                    })()}
                  </div>
                </div>
              )}
            </section>
          )}

          {/* =============================================================== */}
          {/* SECTION 2: MOOD & COLORS                                        */}
          {/* =============================================================== */}
          {showSection('moodColors') && (
            <section aria-label={st.catMoodColors} className="flex flex-col gap-2">
              <div className="flex items-center justify-between gap-2 px-1">
                <h3 className="text-xs font-semibold text-[var(--muted)]">
                  {st.catMoodColors}
                </h3>
                <button
                  type="button"
                  onClick={resetAppearance}
                  className="inline-flex items-center gap-1 text-xs font-medium text-[var(--muted)] hover:text-[var(--brand)] transition-colors cursor-pointer"
                >
                  <RotateCcw className="w-3 h-3" aria-hidden="true" />
                  <span>{st.resetColors}</span>
                </button>
              </div>

              <div className="vector-panel overflow-hidden divide-y divide-[var(--line-subtle)]">
                {/* Mood Color Dots */}
                {showRow('moodSelector') && (
                  <div className="px-4 sm:px-5 py-3.5 flex flex-wrap items-center justify-between gap-3">
                    <div className="flex items-center gap-2 min-w-0">
                      <span className="text-sm font-medium text-[var(--ink)]">
                        {st.moodQuestion}
                      </span>
                      <button
                        type="button"
                        onClick={openMoodPrompt}
                        className="text-xs font-medium text-[var(--brand)] hover:underline cursor-pointer"
                      >
                        {st.openMoodCheckIn}
                      </button>
                    </div>

                    <div className="flex flex-wrap items-center gap-2">
                      {MOOD_PRESETS.map((preset) => {
                        const swatch = isDark ? preset.darkSwatch : preset.lightSwatch;
                        const active = mood === preset.id && palette === preset.palette;
                        const label = lang === 'bn' ? preset.labelBn : preset.labelEn;

                        return (
                          <button
                            key={preset.id}
                            type="button"
                            onClick={() => setMood(preset.id)}
                            aria-label={label}
                            aria-pressed={active}
                            title={label}
                            className={`w-8 h-8 rounded-full flex items-center justify-center transition-transform hover:scale-110 cursor-pointer ${
                              active
                                ? 'ring-2 ring-offset-2 ring-offset-[var(--surface)] ring-[var(--ink)]'
                                : 'ring-1 ring-black/10 dark:ring-white/15'
                            }`}
                            style={{
                              backgroundColor: swatch,
                              color: isDark ? '#0B0E11' : '#FFFFFF',
                            }}
                          >
                            {active && <Check className="w-3.5 h-3.5 stroke-[2.5]" aria-hidden="true" />}
                          </button>
                        );
                      })}
                    </div>
                  </div>
                )}

                {/* Preset Color Swatches */}
                {showRow('paletteSelector') && (
                  <div className="px-4 sm:px-5 py-3.5 flex flex-wrap items-center justify-between gap-3">
                    <span className="text-sm font-medium text-[var(--ink)]">
                      {st.paletteTitle}
                    </span>

                    <div className="flex flex-wrap items-center gap-2">
                      {PALETTE_PRESETS.map((p) => {
                        const hex = isDark ? p.darkHex : p.lightHex;
                        const active = palette === p.id;
                        const label = lang === 'bn' ? p.labelBn : p.labelEn;
                        return (
                          <button
                            key={p.id}
                            type="button"
                            onClick={() => setPalette(p.id)}
                            aria-label={label}
                            aria-pressed={active}
                            title={label}
                            className={`w-8 h-8 rounded-full flex items-center justify-center transition-transform hover:scale-110 cursor-pointer ${
                              active
                                ? 'ring-2 ring-offset-2 ring-offset-[var(--surface)] ring-[var(--ink)]'
                                : 'ring-1 ring-black/10 dark:ring-white/15'
                            }`}
                            style={{
                              backgroundColor: hex,
                              color: isDark ? '#0B0E11' : '#FFFFFF',
                            }}
                          >
                            {active && <Check className="w-3.5 h-3.5 stroke-[2.5]" aria-hidden="true" />}
                          </button>
                        );
                      })}
                    </div>
                  </div>
                )}

                {/* Custom Color Picker */}
                {showRow('customColor') && (
                  <div className="px-4 sm:px-5 py-3.5 flex items-center justify-between gap-3">
                    <span className="text-sm font-medium text-[var(--ink)]">
                      {st.customColorTitle}
                    </span>

                    <label className="inline-flex items-center gap-2 px-2.5 py-1.5 rounded-xl bg-[var(--surface-subtle)] border border-[var(--line)] cursor-pointer shrink-0 hover:border-[var(--brand)] transition-colors">
                      <input
                        type="color"
                        value={customColor}
                        onChange={(e) => setCustomColor(e.target.value)}
                        aria-label={st.customColorTitle}
                        className="w-6 h-6 rounded-md border-0 bg-transparent p-0 cursor-pointer"
                      />
                      <span className="text-xs font-mono font-semibold text-[var(--ink)] tabular-nums">
                        {customColor}
                      </span>
                    </label>
                  </div>
                )}

                {/* Color Atmosphere / Tone */}
                {showRow('colorTone') && (
                  <div className="px-4 sm:px-5 py-3.5 flex flex-wrap items-center justify-between gap-3">
                    <span className="text-sm font-medium text-[var(--ink)]">
                      {st.colorToneTitle}
                    </span>

                    <div className="inline-flex items-center p-1 rounded-xl bg-[var(--surface-subtle)] border border-[var(--line)] text-xs font-medium shrink-0">
                      {(
                        [
                          { id: 'neutral', label: st.toneNeutral },
                          { id: 'tinted', label: st.toneTinted },
                          { id: 'vivid', label: st.toneVivid },
                        ] as ReadonlyArray<{ id: ColorToneMode; label: string }>
                      ).map((opt) => {
                        const active = colorTone === opt.id;
                        return (
                          <button
                            key={opt.id}
                            type="button"
                            onClick={() => setColorTone(opt.id)}
                            className={`min-h-[34px] px-3 rounded-lg transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                              active
                                ? 'bg-[var(--surface)] text-[var(--ink)] font-semibold shadow-2xs'
                                : 'text-[var(--muted)] hover:text-[var(--ink)]'
                            }`}
                          >
                            {opt.label}
                          </button>
                        );
                      })}
                    </div>
                  </div>
                )}
              </div>
            </section>
          )}

          {/* =============================================================== */}
          {/* SECTION 3: ACCOUNT & CHANNEL                                    */}
          {/* =============================================================== */}
          {showSection('account') && (
            <section aria-label={st.catAccount} className="flex flex-col gap-3">
              <h3 className="text-xs font-semibold text-[var(--muted)] px-1">
                {st.catAccount}
              </h3>

              {user ? (
                <div className="vector-panel overflow-hidden divide-y divide-[var(--line-subtle)]">
                  <div className="px-4 sm:px-5 py-3.5 flex items-center justify-between gap-3">
                    <div className="flex items-center gap-3 min-w-0">
                      <UserIcon className="w-4 h-4 text-[var(--muted)] shrink-0" aria-hidden="true" />
                      <div className="flex flex-col min-w-0">
                        <span className="text-sm font-medium text-[var(--ink)] truncate">
                          {user.display_name || user.username}
                        </span>
                        <span className="text-xs text-[var(--muted)] truncate font-mono">
                          {user.email || `@${user.username}`}
                        </span>
                      </div>
                    </div>
                    {roleLabel && (
                      <span className="text-xs font-semibold text-[var(--brand)] whitespace-nowrap shrink-0">
                        {roleLabel}
                      </span>
                    )}
                  </div>

                  {isAdminOrMod && (
                    <a
                      href="/admin"
                      className="px-4 sm:px-5 py-3.5 min-h-[54px] flex items-center justify-between gap-3 hover:bg-[var(--surface-subtle)]/65 transition-colors"
                    >
                      <span className="flex items-center gap-3 text-sm font-medium text-[var(--ink)]">
                        <ShieldCheck className="w-4 h-4 text-amber-500 shrink-0" aria-hidden="true" />
                        <span>{lang === 'bn' ? 'মডারেশন প্যানেল' : 'Moderation Console'}</span>
                      </span>
                      <span className="flex items-center gap-2 tabular-nums text-xs text-[var(--muted)]">
                        <span>
                          {formatNumber(pendingBooksCount)} {lang === 'bn' ? 'অপেক্ষমাণ' : 'pending'}
                        </span>
                        <ChevronRight className="w-4 h-4 shrink-0" aria-hidden="true" />
                      </span>
                    </a>
                  )}

                  <button
                    type="button"
                    onClick={onOpenNotifications}
                    className="w-full px-4 sm:px-5 py-3.5 min-h-[54px] flex items-center justify-between gap-3 text-left hover:bg-[var(--surface-subtle)]/65 transition-colors cursor-pointer"
                  >
                    <span className="flex items-center gap-3 text-sm font-medium text-[var(--ink)]">
                      <Bell className="w-4 h-4 text-[var(--muted)] shrink-0" aria-hidden="true" />
                      <span>{lang === 'bn' ? 'বিজ্ঞপ্তি' : 'Notifications'}</span>
                    </span>
                    <span className="flex items-center gap-2 tabular-nums">
                      {unreadCount > 0 && (
                        <span className="text-xs font-bold text-[var(--brand)]">
                          {formatNumber(unreadCount)} {lang === 'bn' ? 'নতুন' : 'unread'}
                        </span>
                      )}
                      <ChevronRight className="w-4 h-4 text-[var(--muted)] shrink-0" aria-hidden="true" />
                    </span>
                  </button>

                  <button
                    type="button"
                    onClick={onOpenEditProfile}
                    className="w-full px-4 sm:px-5 py-3.5 min-h-[54px] flex items-center justify-between gap-3 text-left hover:bg-[var(--surface-subtle)]/65 transition-colors cursor-pointer"
                  >
                    <span className="flex items-center gap-3 text-sm font-medium text-[var(--ink)]">
                      <SlidersHorizontal className="w-4 h-4 text-[var(--muted)] shrink-0" aria-hidden="true" />
                      <span>{t.profile.customizeChannel}</span>
                    </span>
                    <ChevronRight className="w-4 h-4 text-[var(--muted)] shrink-0" aria-hidden="true" />
                  </button>

                  {(() => {
                    const signOutArmed = isArmed('profile-sign-out');
                    return (
                      <button
                        type="button"
                        onClick={() => triggerDouble('profile-sign-out', onRequestSignOut)}
                        onDoubleClick={() => onDoubleTrigger('profile-sign-out', onRequestSignOut)}
                        title={
                          lang === 'bn'
                            ? 'সাইন আউট করতে ডাবল ক্লিক করুন'
                            : 'Double-click to sign out'
                        }
                        className={`w-full px-4 sm:px-5 py-3.5 min-h-[54px] flex items-center justify-between gap-3 text-left transition-colors cursor-pointer ${
                          signOutArmed
                            ? 'bg-[var(--danger)] text-white'
                            : 'hover:bg-[var(--danger-bg)]/65 text-[var(--danger)]'
                        }`}
                      >
                        <span className="flex items-center gap-3 text-sm font-semibold">
                          <LogOut className="w-4 h-4 shrink-0" aria-hidden="true" />
                          <span>
                            {signOutArmed
                              ? lang === 'bn'
                                ? 'নিশ্চিত করতে আবার ক্লিক করুন'
                                : 'Click again to sign out'
                              : t.profile.logout}
                          </span>
                        </span>
                      </button>
                    );
                  })()}
                </div>
              ) : (
                <div className="vector-panel overflow-hidden divide-y divide-[var(--line-subtle)]">
                  <div className="px-4 sm:px-5 py-3.5 flex items-start gap-3">
                    <UserIcon className="w-4 h-4 text-[var(--muted)] mt-0.5 shrink-0" aria-hidden="true" />
                    <div className="flex flex-col">
                      <span className="text-sm font-medium text-[var(--ink)]">
                        {st.guestAccountTitle}
                      </span>
                      <span className="text-xs text-[var(--muted)]">{st.guestAccountDesc}</span>
                    </div>
                  </div>
                  <div className="px-4 sm:px-5 py-3.5 flex flex-wrap items-center gap-2.5">
                    <button
                      type="button"
                      onClick={() => onOpenAuthModal('signin')}
                      className="min-h-[40px] px-4 rounded-xl bg-[var(--brand)] text-[var(--brand-ink)] text-xs font-semibold inline-flex items-center gap-1.5 whitespace-nowrap cursor-pointer"
                    >
                      <LogIn className="w-3.5 h-3.5" aria-hidden="true" />
                      <span>{t.auth?.continueWithGoogle || t.profile.login}</span>
                    </button>
                  </div>
                </div>
              )}

              {showRow('legalLinks') && (
                <div className="vector-panel overflow-hidden divide-y divide-[var(--line-subtle)] mt-1">
                  <a
                    href="/privacy"
                    className="w-full px-4 sm:px-5 py-3 min-h-[48px] flex items-center justify-between gap-3 hover:bg-[var(--surface-subtle)]/65 transition-colors"
                  >
                    <span className="text-sm font-medium text-[var(--ink)]">{t.legal.privacy}</span>
                    <ChevronRight className="w-4 h-4 text-[var(--muted)] shrink-0" aria-hidden="true" />
                  </a>
                  <a
                    href="/dmca"
                    className="w-full px-4 sm:px-5 py-3 min-h-[48px] flex items-center justify-between gap-3 hover:bg-[var(--surface-subtle)]/65 transition-colors"
                  >
                    <span className="text-sm font-medium text-[var(--ink)]">{t.legal.dmca}</span>
                    <ChevronRight className="w-4 h-4 text-[var(--muted)] shrink-0" aria-hidden="true" />
                  </a>
                  <a
                    href="/terms"
                    className="w-full px-4 sm:px-5 py-3 min-h-[48px] flex items-center justify-between gap-3 hover:bg-[var(--surface-subtle)]/65 transition-colors"
                  >
                    <span className="text-sm font-medium text-[var(--ink)]">{t.legal.terms}</span>
                    <ChevronRight className="w-4 h-4 text-[var(--muted)] shrink-0" aria-hidden="true" />
                  </a>
                </div>
              )}
            </section>
          )}
        </div>
      </div>
    </div>
  );
};
