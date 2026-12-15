/**
 * Theme, Mood & Color Customization Context
 * Manages light/dark/system mode, mood-driven color palettes, surface color tone,
 * custom accent hex colors, and the entry "What's your mood?" prompt.
 */

import React, { createContext, useContext, useEffect, useState, useCallback, useMemo, useRef } from 'react';
import { flushSync } from 'react-dom';
import { useAuth } from './AuthContext';
import type {
  ColorToneMode,
  MoodId,
  PaletteTheme,
} from '../types';

export type ThemeMode = 'system' | 'light' | 'dark';
export type ThemeSwitchOrigin =
  | { x: number; y: number }
  | React.MouseEvent<HTMLElement>
  | MouseEvent
  | null
  | undefined;

export interface MoodPreset {
  id: MoodId;
  palette: Exclude<PaletteTheme, 'custom'>;
  recommendedTone: ColorToneMode;
  lightSwatch: string;
  darkSwatch: string;
  labelEn: string;
  labelBn: string;
  hintEn: string;
  hintBn: string;
}

export interface PalettePreset {
  id: Exclude<PaletteTheme, 'custom'>;
  lightHex: string;
  darkHex: string;
  labelEn: string;
  labelBn: string;
}

export const PALETTE_PRESETS: PalettePreset[] = [
  { id: 'teal', lightHex: '#0F5E54', darkHex: '#3CB3A3', labelEn: 'Evergreen', labelBn: 'চিরসবুজ' },
  { id: 'cobalt', lightHex: '#0369A1', darkHex: '#38BDF8', labelEn: 'Cobalt Sky', labelBn: 'আকাশী নীল' },
  { id: 'indigo', lightHex: '#364FC7', darkHex: '#748FFC', labelEn: 'Midnight Ink', labelBn: 'ইন্ডিগো' },
  { id: 'plum', lightHex: '#6D28D9', darkHex: '#A78BFA', labelEn: 'Violet Dusk', labelBn: 'বেগুনি' },
  { id: 'crimson', lightHex: '#9F1239', darkHex: '#FB7185', labelEn: 'Crimson Spark', labelBn: 'রক্তিম' },
  { id: 'amber', lightHex: '#B45309', darkHex: '#F59E0B', labelEn: 'Golden Warmth', labelBn: 'সোনালী' },
  { id: 'rose', lightHex: '#BE185D', darkHex: '#F472B6', labelEn: 'Rose Petal', labelBn: 'গোলাপি' },
  { id: 'emerald', lightHex: '#15803D', darkHex: '#4ADE80', labelEn: 'Fresh Forest', labelBn: 'সতেজ সবুজ' },
];

export const MOOD_PRESETS: MoodPreset[] = [
  {
    id: 'calm',
    palette: 'teal',
    recommendedTone: 'tinted',
    lightSwatch: '#0F5E54',
    darkSwatch: '#3CB3A3',
    labelEn: 'Calm',
    labelBn: 'শান্ত',
    hintEn: 'Quiet paper & soothing evergreen',
    hintBn: 'স্নিগ্ধ চিরসবুজ ও প্রশান্ত আবহ',
  },
  {
    id: 'focused',
    palette: 'cobalt',
    recommendedTone: 'tinted',
    lightSwatch: '#0369A1',
    darkSwatch: '#38BDF8',
    labelEn: 'Focused',
    labelBn: 'মনোযোগী',
    hintEn: 'Crisp ocean clarity for deep reading',
    hintBn: 'গভীর মনোযোগের জন্য স্বচ্ছ নীল',
  },
  {
    id: 'curious',
    palette: 'indigo',
    recommendedTone: 'tinted',
    lightSwatch: '#364FC7',
    darkSwatch: '#748FFC',
    labelEn: 'Curious',
    labelBn: 'কৌতূহলী',
    hintEn: 'Midnight study & sharp ink',
    hintBn: 'নতুন কিছু জানার গভীর কৌতূহল',
  },
  {
    id: 'inspired',
    palette: 'plum',
    recommendedTone: 'tinted',
    lightSwatch: '#6D28D9',
    darkSwatch: '#A78BFA',
    labelEn: 'Inspired',
    labelBn: 'সৃজনশীল',
    hintEn: 'Dreamy violet dusk for ideas',
    hintBn: 'কল্পনা ও সৃজনশীলতার বেগুনি আভা',
  },
  {
    id: 'warm',
    palette: 'amber',
    recommendedTone: 'tinted',
    lightSwatch: '#B45309',
    darkSwatch: '#F59E0B',
    labelEn: 'Warm & Cozy',
    labelBn: 'উষ্ণ ও আনন্দিত',
    hintEn: 'Sunlit amber & cozy pages',
    hintBn: 'রোদেলা সোনালী ও আরামদায়ক অনুভব',
  },
  {
    id: 'energetic',
    palette: 'crimson',
    recommendedTone: 'vivid',
    lightSwatch: '#9F1239',
    darkSwatch: '#FB7185',
    labelEn: 'Energetic',
    labelBn: 'উজ্জীবিত',
    hintEn: 'Bold crimson drive & momentum',
    hintBn: 'প্রাণবন্ত ও উদ্যমী রক্তিম ছোঁয়া',
  },
  {
    id: 'nostalgic',
    palette: 'rose',
    recommendedTone: 'tinted',
    lightSwatch: '#BE185D',
    darkSwatch: '#F472B6',
    labelEn: 'Romantic',
    labelBn: 'আবেগপ্রবণ',
    hintEn: 'Soft rose tint & poetic warmth',
    hintBn: 'কোমল গোলাপি ও কবিতার আবহ',
  },
  {
    id: 'serene',
    palette: 'emerald',
    recommendedTone: 'tinted',
    lightSwatch: '#15803D',
    darkSwatch: '#4ADE80',
    labelEn: 'Refreshed',
    labelBn: 'সতেজ',
    hintEn: 'Breezy leaf green & fresh energy',
    hintBn: 'প্রকৃতির মতো সতেজ ও নির্মল সবুজ',
  },
];

const STORAGE_KEYS = {
  theme: 'ebookbd_theme',
  mood: 'boooqd_mood',
  palette: 'ebookbd_palette',
  colorTone: 'boooqd_color_tone',
  customColor: 'boooqd_custom_color',
} as const;

const SESSION_MOOD_PROMPT_KEY = 'boooqd_mood_prompted_v1';

const LEGACY_CUSTOMIZATION_KEYS = [
  'openshelf_show_nav_labels',
  'openshelf_auto_hide_nav',
  'openshelf_font_scale',
  'openshelf_corner_style',
  'openshelf_surface_style',
  'openshelf_reduce_motion',
  'openshelf_bengali_digits',
] as const;

const VALID_PALETTES = new Set<PaletteTheme>([
  'teal',
  'cobalt',
  'indigo',
  'plum',
  'crimson',
  'amber',
  'rose',
  'emerald',
  'custom',
]);

const VALID_MOODS = new Set<MoodId>(MOOD_PRESETS.map((m) => m.id));
const VALID_TONES = new Set<ColorToneMode>(['neutral', 'tinted', 'vivid']);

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

function normalizeHexColor(raw?: string | null): string | null {
  if (!raw) return null;
  const trimmed = raw.trim();
  if (/^#[0-9a-f]{6}$/i.test(trimmed)) return trimmed.toUpperCase();
  return null;
}

function hexToRgb(hex: string): [number, number, number] {
  const clean = hex.replace('#', '');
  return [
    parseInt(clean.slice(0, 2), 16),
    parseInt(clean.slice(2, 4), 16),
    parseInt(clean.slice(4, 6), 16),
  ];
}

function mixHex(a: string, b: string, weightA: number): string {
  const [r1, g1, b1] = hexToRgb(a);
  const [r2, g2, b2] = hexToRgb(b);
  const w = Math.max(0, Math.min(1, weightA));
  const r = Math.round(r1 * w + r2 * (1 - w));
  const g = Math.round(g1 * w + g2 * (1 - w));
  const bl = Math.round(b1 * w + b2 * (1 - w));
  return `#${[r, g, bl].map((v) => v.toString(16).padStart(2, '0')).join('')}`;
}

function relativeLuminance(hex: string): number {
  const rgb = hexToRgb(hex).map((v) => {
    const c = v / 255;
    return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
  });
  return 0.2126 * rgb[0] + 0.7152 * rgb[1] + 0.0722 * rgb[2];
}

const CUSTOM_BRAND_VARS = [
  '--brand',
  '--brand-ink',
  '--brand-50',
  '--brand-100',
  '--brand-200',
  '--brand-500',
  '--brand-600',
  '--brand-700',
  '--brand-800',
  '--brand-900',
] as const;

function applyCustomBrandProperties(root: HTMLElement, hex: string, isDark: boolean) {
  const brand = isDark && relativeLuminance(hex) < 0.22 ? mixHex(hex, '#FFFFFF', 0.65) : hex;
  const ink = relativeLuminance(brand) > 0.42 ? '#0B0E11' : '#FFFFFF';
  root.style.setProperty('--brand', brand);
  root.style.setProperty('--brand-ink', ink);
  root.style.setProperty('--brand-50', mixHex(brand, isDark ? '#0B0D10' : '#FFFFFF', isDark ? 0.14 : 0.08));
  root.style.setProperty('--brand-100', mixHex(brand, isDark ? '#0B0D10' : '#FFFFFF', isDark ? 0.22 : 0.16));
  root.style.setProperty('--brand-200', mixHex(brand, isDark ? '#0B0D10' : '#FFFFFF', isDark ? 0.34 : 0.3));
  root.style.setProperty('--brand-500', mixHex(brand, '#FFFFFF', 0.86));
  root.style.setProperty('--brand-600', brand);
  root.style.setProperty('--brand-700', mixHex(brand, isDark ? '#FFFFFF' : '#000000', 0.78));
  root.style.setProperty('--brand-800', mixHex(brand, isDark ? '#FFFFFF' : '#000000', 0.58));
  root.style.setProperty('--brand-900', mixHex(brand, isDark ? '#FFFFFF' : '#000000', 0.38));
}

function clearCustomBrandProperties(root: HTMLElement) {
  for (const prop of CUSTOM_BRAND_VARS) {
    root.style.removeProperty(prop);
  }
}

function applyThemeDomState(
  isDark: boolean,
  palette: PaletteTheme,
  customColor: string,
  colorTone: ColorToneMode
) {
  if (typeof document === 'undefined') return;
  const root = document.documentElement;
  if (isDark) {
    root.classList.add('dark');
    root.classList.remove('light');
  } else {
    root.classList.remove('dark');
    root.classList.add('light');
  }

  if (palette === 'teal') {
    root.removeAttribute('data-palette');
    clearCustomBrandProperties(root);
  } else if (palette === 'custom') {
    root.setAttribute('data-palette', 'custom');
    applyCustomBrandProperties(root, customColor, isDark);
  } else {
    root.setAttribute('data-palette', palette);
    clearCustomBrandProperties(root);
  }

  if (colorTone === 'neutral') {
    root.removeAttribute('data-color-tone');
  } else {
    root.setAttribute('data-color-tone', colorTone);
  }

  const themeHex = isDark ? '#000000' : '#FFFFFF';
  const metaTheme = document.querySelector('meta[name="theme-color"]:not([media])');
  if (metaTheme) metaTheme.setAttribute('content', themeHex);
}

function resolveTransitionPoint(origin?: ThemeSwitchOrigin): { x: number; y: number } {
  if (typeof window === 'undefined') return { x: 0, y: 0 };
  const fallback = { x: Math.max(24, window.innerWidth - 40), y: 28 };
  if (!origin) return fallback;

  if ('clientX' in origin) {
    if (
      origin.clientX === 0 &&
      origin.clientY === 0 &&
      'currentTarget' in origin &&
      origin.currentTarget instanceof Element
    ) {
      const rect = origin.currentTarget.getBoundingClientRect();
      return {
        x: rect.left + rect.width / 2,
        y: rect.top + rect.height / 2,
      };
    }
    if (typeof origin.clientX === 'number' && typeof origin.clientY === 'number') {
      return { x: origin.clientX, y: origin.clientY };
    }
  }

  if ('x' in origin && typeof origin.x === 'number' && typeof origin.y === 'number') {
    return { x: origin.x, y: origin.y };
  }

  return fallback;
}

interface ThemeToastState {
  id: number;
  message: string;
  isDark: boolean;
}

interface ThemeWaveState {
  id: number;
  x: number;
  y: number;
  radius: number;
  isDark: boolean;
}

interface ThemeContextType {
  themeMode: ThemeMode;
  setThemeMode: (mode: ThemeMode, origin?: ThemeSwitchOrigin) => void;
  isDark: boolean;
  toggleTheme: (origin?: ThemeSwitchOrigin) => void;
  mood: MoodId;
  setMood: (mood: MoodId, opts?: { syncTone?: boolean }) => void;
  palette: PaletteTheme;
  setPalette: (p: PaletteTheme) => void;
  customColor: string;
  setCustomColor: (hex: string) => void;
  colorTone: ColorToneMode;
  setColorTone: (tone: ColorToneMode) => void;
  isMoodPromptOpen: boolean;
  openMoodPrompt: () => void;
  dismissMoodPrompt: () => void;
  resetAppearance: () => void;
}

const ThemeContext = createContext<ThemeContextType | undefined>(undefined);

export const ThemeProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { user, updatePreferences } = useAuth();

  const [themeMode, setThemeModeState] = useState<ThemeMode>(() => {
    const saved = readLocalString(STORAGE_KEYS.theme);
    if (saved === 'system' || saved === 'light' || saved === 'dark') return saved;
    return (user?.preferences?.theme as ThemeMode) || 'system';
  });

  const [mood, setMoodState] = useState<MoodId>(() => {
    const saved = readLocalString(STORAGE_KEYS.mood) as MoodId | null;
    if (saved && VALID_MOODS.has(saved)) return saved;
    if (user?.preferences?.mood && VALID_MOODS.has(user.preferences.mood)) {
      return user.preferences.mood;
    }
    return 'calm';
  });

  const [palette, setPaletteState] = useState<PaletteTheme>(() => {
    const saved = readLocalString(STORAGE_KEYS.palette) as PaletteTheme | null;
    if (saved && VALID_PALETTES.has(saved)) return saved;
    if (user?.preferences?.palette && VALID_PALETTES.has(user.preferences.palette)) {
      return user.preferences.palette;
    }
    return 'teal';
  });

  const [colorTone, setColorToneState] = useState<ColorToneMode>(() => {
    const saved = readLocalString(STORAGE_KEYS.colorTone) as ColorToneMode | null;
    if (saved && VALID_TONES.has(saved)) return saved;
    if (user?.preferences?.color_tone && VALID_TONES.has(user.preferences.color_tone)) {
      return user.preferences.color_tone;
    }
    return 'neutral';
  });

  const [customColor, setCustomColorState] = useState<string>(() => {
    return (
      normalizeHexColor(readLocalString(STORAGE_KEYS.customColor)) ||
      normalizeHexColor(user?.preferences?.custom_color) ||
      '#0F5E54'
    );
  });

  const [isMoodPromptOpen, setIsMoodPromptOpen] = useState<boolean>(false);
  const [themeToast, setThemeToast] = useState<ThemeToastState | null>(null);
  const [themeWave, setThemeWave] = useState<ThemeWaveState | null>(null);
  const toastTimerRef = useRef<number | null>(null);
  const waveTimerRef = useRef<number | null>(null);
  const toastSeqRef = useRef(0);
  const waveSeqRef = useRef(0);

  const [systemIsDark, setSystemIsDark] = useState<boolean>(() => {
    return (
      typeof window !== 'undefined' &&
      Boolean(window.matchMedia) &&
      window.matchMedia('(prefers-color-scheme: dark)').matches
    );
  });

  useEffect(() => {
    return () => {
      if (toastTimerRef.current) window.clearTimeout(toastTimerRef.current);
      if (waveTimerRef.current) window.clearTimeout(waveTimerRef.current);
    };
  }, []);

  // Sync user theme & mood preferences when account loads
  useEffect(() => {
    const prefs = user?.preferences;
    if (!prefs) return;
    if (prefs.theme === 'system' || prefs.theme === 'light' || prefs.theme === 'dark') {
      setThemeModeState(prefs.theme);
      writeLocalString(STORAGE_KEYS.theme, prefs.theme);
    }
    if (prefs.mood && VALID_MOODS.has(prefs.mood)) {
      setMoodState(prefs.mood);
      writeLocalString(STORAGE_KEYS.mood, prefs.mood);
    }
    if (prefs.palette && VALID_PALETTES.has(prefs.palette)) {
      setPaletteState(prefs.palette);
      writeLocalString(STORAGE_KEYS.palette, prefs.palette);
    }
    if (prefs.color_tone && VALID_TONES.has(prefs.color_tone)) {
      setColorToneState(prefs.color_tone);
      writeLocalString(STORAGE_KEYS.colorTone, prefs.color_tone);
    }
    const normCustom = normalizeHexColor(prefs.custom_color);
    if (normCustom) {
      setCustomColorState(normCustom);
      writeLocalString(STORAGE_KEYS.customColor, normCustom);
    }
  }, [user?.preferences]);

  // Listen to OS dark mode changes
  useEffect(() => {
    if (typeof window === 'undefined' || !window.matchMedia) return;
    const mediaQuery = window.matchMedia('(prefers-color-scheme: dark)');
    const handler = (e: MediaQueryListEvent) => setSystemIsDark(e.matches);

    if (mediaQuery.addEventListener) {
      mediaQuery.addEventListener('change', handler);
      return () => mediaQuery.removeEventListener('change', handler);
    } else if ((mediaQuery as any).addListener) {
      (mediaQuery as any).addListener(handler);
      return () => (mediaQuery as any).removeListener(handler);
    }
  }, []);

  const isDark = themeMode === 'system' ? systemIsDark : themeMode === 'dark';

  // Apply .dark/.light, data-palette, data-color-tone, and custom hex vars
  useEffect(() => {
    applyThemeDomState(isDark, palette, customColor, colorTone);
  }, [isDark, palette, customColor, colorTone]);

  // Strip disabled layout/scale customization attributes on mount
  useEffect(() => {
    const root = document.documentElement;
    root.removeAttribute('data-scale');
    root.removeAttribute('data-radius');
    root.removeAttribute('data-surface');
    root.removeAttribute('data-motion');
    try {
      if (typeof localStorage !== 'undefined') {
        for (const key of LEGACY_CUSTOMIZATION_KEYS) {
          localStorage.removeItem(key);
        }
      }
    } catch {}
  }, []);

  const markPromptedThisSession = useCallback(() => {
    try {
      if (typeof window !== 'undefined') {
        window.sessionStorage.setItem(SESSION_MOOD_PROMPT_KEY, '1');
      }
    } catch {}
  }, []);

  const showThemeFeedbackToast = useCallback((nextIsDark: boolean) => {
    if (typeof window === 'undefined') return;
    if (toastTimerRef.current) {
      window.clearTimeout(toastTimerRef.current);
    }
    const id = ++toastSeqRef.current;
    setThemeToast({
      id,
      isDark: nextIsDark,
      message: nextIsDark ? 'Black looks majestic.' : 'White looks beautiful.',
    });
    toastTimerRef.current = window.setTimeout(() => {
      setThemeToast((prev) => (prev && prev.id === id ? null : prev));
      toastTimerRef.current = null;
    }, 2800);
  }, []);

  const setThemeMode = useCallback(
    (newMode: ThemeMode, origin?: ThemeSwitchOrigin) => {
      const nextIsDark = newMode === 'system' ? systemIsDark : newMode === 'dark';
      const switchedAppearance = nextIsDark !== isDark;
      const explicitWhiteOrBlackChange =
        newMode !== themeMode && (newMode === 'light' || newMode === 'dark');

      writeLocalString(STORAGE_KEYS.theme, newMode);
      updatePreferences({ theme: newMode });

      const prefersReducedMotion =
        typeof window !== 'undefined' &&
        Boolean(window.matchMedia?.('(prefers-reduced-motion: reduce)').matches);

      if (switchedAppearance && !prefersReducedMotion && typeof document !== 'undefined') {
        const { x, y } = resolveTransitionPoint(origin);
        const endRadius = Math.hypot(
          Math.max(x, window.innerWidth - x),
          Math.max(y, window.innerHeight - y)
        );
        const docWithTransition = document as unknown as {
          startViewTransition?: (cb: () => void) => {
            ready: Promise<void>;
            finished: Promise<void>;
          };
        };

        if (typeof docWithTransition.startViewTransition === 'function') {
          document.documentElement.classList.add('theme-transitioning');
          const transition = docWithTransition.startViewTransition(() => {
            flushSync(() => {
              setThemeModeState(newMode);
            });
            applyThemeDomState(nextIsDark, palette, customColor, colorTone);
          });

          transition.ready
            .then(() => {
              document.documentElement.animate(
                {
                  clipPath: [
                    `circle(0px at ${x}px ${y}px)`,
                    `circle(${endRadius}px at ${x}px ${y}px)`,
                  ],
                },
                {
                  duration: 480,
                  easing: 'cubic-bezier(0.22, 1, 0.36, 1)',
                  pseudoElement: '::view-transition-new(root)',
                }
              );
            })
            .catch(() => {});

          transition.finished
            .catch(() => {})
            .finally(() => {
              document.documentElement.classList.remove('theme-transitioning');
            });
        } else {
          if (waveTimerRef.current) window.clearTimeout(waveTimerRef.current);
          const waveId = ++waveSeqRef.current;
          setThemeWave({ id: waveId, x, y, radius: endRadius, isDark: nextIsDark });
          setThemeModeState(newMode);
          waveTimerRef.current = window.setTimeout(() => {
            setThemeWave((prev) => (prev && prev.id === waveId ? null : prev));
            waveTimerRef.current = null;
          }, 480);
        }
      } else {
        setThemeModeState(newMode);
      }

      if (switchedAppearance || explicitWhiteOrBlackChange) {
        showThemeFeedbackToast(nextIsDark);
      }
    },
    [
      systemIsDark,
      isDark,
      themeMode,
      palette,
      customColor,
      colorTone,
      updatePreferences,
      showThemeFeedbackToast,
    ]
  );

  const toggleTheme = useCallback(
    (origin?: ThemeSwitchOrigin) => {
      setThemeMode(isDark ? 'light' : 'dark', origin);
    },
    [isDark, setThemeMode]
  );

  const setMood = useCallback(
    (nextMood: MoodId, opts?: { syncTone?: boolean }) => {
      const preset = MOOD_PRESETS.find((m) => m.id === nextMood) || MOOD_PRESETS[0];
      const nextPalette = preset.palette;
      const nextTone =
        opts?.syncTone === false
          ? colorTone
          : colorTone === 'neutral'
            ? preset.recommendedTone
            : colorTone;

      setMoodState(nextMood);
      setPaletteState(nextPalette);
      if (nextTone !== colorTone) {
        setColorToneState(nextTone);
        writeLocalString(STORAGE_KEYS.colorTone, nextTone);
      }

      writeLocalString(STORAGE_KEYS.mood, nextMood);
      writeLocalString(STORAGE_KEYS.palette, nextPalette);
      markPromptedThisSession();
      updatePreferences({
        mood: nextMood,
        palette: nextPalette,
        color_tone: nextTone,
      });
    },
    [colorTone, markPromptedThisSession, updatePreferences]
  );

  const setPalette = useCallback(
    (nextPalette: PaletteTheme) => {
      setPaletteState(nextPalette);
      writeLocalString(STORAGE_KEYS.palette, nextPalette);
      updatePreferences({ palette: nextPalette });
    },
    [updatePreferences]
  );

  const setCustomColor = useCallback(
    (hex: string) => {
      const normalized = normalizeHexColor(hex);
      if (!normalized) return;
      setCustomColorState(normalized);
      setPaletteState('custom');
      writeLocalString(STORAGE_KEYS.customColor, normalized);
      writeLocalString(STORAGE_KEYS.palette, 'custom');
      updatePreferences({ custom_color: normalized, palette: 'custom' });
    },
    [updatePreferences]
  );

  const setColorTone = useCallback(
    (nextTone: ColorToneMode) => {
      setColorToneState(nextTone);
      writeLocalString(STORAGE_KEYS.colorTone, nextTone);
      updatePreferences({ color_tone: nextTone });
    },
    [updatePreferences]
  );

  const openMoodPrompt = useCallback(() => {
    setIsMoodPromptOpen(true);
  }, []);

  const dismissMoodPrompt = useCallback(() => {
    markPromptedThisSession();
    setIsMoodPromptOpen(false);
  }, [markPromptedThisSession]);

  const resetAppearance = useCallback(() => {
    setMoodState('calm');
    setPaletteState('teal');
    setColorToneState('neutral');
    setCustomColorState('#0F5E54');
    writeLocalString(STORAGE_KEYS.mood, 'calm');
    writeLocalString(STORAGE_KEYS.palette, 'teal');
    writeLocalString(STORAGE_KEYS.colorTone, 'neutral');
    writeLocalString(STORAGE_KEYS.customColor, '#0F5E54');
    updatePreferences({
      mood: 'calm',
      palette: 'teal',
      color_tone: 'neutral',
      custom_color: '#0F5E54',
    });
  }, [updatePreferences]);

  const value = useMemo<ThemeContextType>(
    () => ({
      themeMode,
      setThemeMode,
      isDark,
      toggleTheme,
      mood,
      setMood,
      palette,
      setPalette,
      customColor,
      setCustomColor,
      colorTone,
      setColorTone,
      isMoodPromptOpen,
      openMoodPrompt,
      dismissMoodPrompt,
      resetAppearance,
    }),
    [
      themeMode,
      setThemeMode,
      isDark,
      toggleTheme,
      mood,
      setMood,
      palette,
      setPalette,
      customColor,
      setCustomColor,
      colorTone,
      setColorTone,
      isMoodPromptOpen,
      openMoodPrompt,
      dismissMoodPrompt,
      resetAppearance,
    ]
  );

  return (
    <ThemeContext.Provider value={value}>
      {children}
      {themeWave && (
        <div
          key={themeWave.id}
          aria-hidden="true"
          style={{
            left: themeWave.x,
            top: themeWave.y,
            width: themeWave.radius * 2,
            height: themeWave.radius * 2,
          }}
          className={`fixed z-[9998] pointer-events-none rounded-full animate-theme-wave-fallback ${
            themeWave.isDark ? 'bg-black' : 'bg-white'
          }`}
        />
      )}
      {themeToast && (
        <div
          key={themeToast.id}
          role="status"
          aria-live="polite"
          className="fixed top-16 sm:top-[72px] left-1/2 -translate-x-1/2 z-[95] pointer-events-none px-4 max-w-[92vw]"
        >
          <div
            className={`animate-toast-in px-4 py-2 rounded-xl text-xs sm:text-sm font-medium border shadow-elevated ${
              themeToast.isDark
                ? 'bg-[#09090B] text-white border-white/15'
                : 'bg-white text-[#09090B] border-black/10'
            }`}
          >
            <span className="whitespace-nowrap">{themeToast.message}</span>
          </div>
        </div>
      )}
    </ThemeContext.Provider>
  );
};

export function useTheme() {
  const context = useContext(ThemeContext);
  if (!context) throw new Error('useTheme must be used within ThemeProvider');
  return context;
}
