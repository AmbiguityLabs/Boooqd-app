/**
 * Core utilities for OpenShelf's Class Notepad Engine:
 * - Persisted workspace & accessibility preferences (resize dimensions, full-page, paper tint, font size, stylus-only)
 * - Interactive Markdown checklist helpers (- [ ] / - [x])
 * - Classroom Math & Science symbol bar + Study Templates (bn / en)
 * - HiDPI PNG Canvas renderer & Markdown study-notes exporter
 * - Native Web Speech API capability helpers
 */

import type { PageMark, PenStyle } from '../../../types';
import {
  NOTEBOOK_PAPER_TINTS,
  resolveMarkHex,
  type NotebookPaperStyle,
  type NotebookPaperTint,
  type ThemePalette,
} from '../types';

export type NotebookViewMode = 'canvas' | 'notes' | 'all';
export type NoteFontSize = 13 | 15 | 18 | 21;
export type NotebookShapeTool = 'line' | 'arrow' | 'rect' | 'circle' | 'triangle';

export interface NotebookWorkspacePrefs {
  desktopWidthPx: number;
  mobileHeightDvh: number;
  fullPage: boolean;
  viewMode: NotebookViewMode;
  noteFontSize: NoteFontSize;
  highContrast: boolean;
  stylusOnly: boolean;
  smartShapes: boolean;
  paperTint: NotebookPaperTint;
}

const PREFS_STORAGE_KEY = 'openshelf_notebook_engine_v2';
const LEGACY_PREFS_KEY = 'openshelf_notebook_a11y_v1';

export const MIN_DESKTOP_WIDTH = 320;
export const MAX_DESKTOP_WIDTH = 960;
export const DEFAULT_DESKTOP_WIDTH = 440;

export const MIN_MOBILE_HEIGHT_DVH = 32;
export const MAX_MOBILE_HEIGHT_DVH = 94;
export const DEFAULT_MOBILE_HEIGHT_DVH = 52;

export const DEFAULT_NOTEBOOK_PREFS: NotebookWorkspacePrefs = {
  desktopWidthPx: DEFAULT_DESKTOP_WIDTH,
  mobileHeightDvh: DEFAULT_MOBILE_HEIGHT_DVH,
  fullPage: false,
  viewMode: 'canvas',
  noteFontSize: 15,
  highContrast: false,
  stylusOnly: false,
  smartShapes: true,
  paperTint: 'auto',
};

export const FONT_SIZE_STEPS: Array<{ size: NoteFontSize; labelEn: string; labelBn: string }> = [
  { size: 13, labelEn: 'S', labelBn: 'ছোট' },
  { size: 15, labelEn: 'M', labelBn: 'মাঝারি' },
  { size: 18, labelEn: 'L', labelBn: 'বড়' },
  { size: 21, labelEn: 'XL', labelBn: 'অতি বড়' },
];

export const MATH_SYMBOLS: string[] = [
  'π', 'θ', 'α', 'β', 'Δ', '∑', '∫', '√', '∞', '≈', '≠', '≤', '≥', '×', '÷', '±', '→', '⇒', '²', '³', '°',
];

export interface StudyTemplate {
  id: string;
  labelEn: string;
  labelBn: string;
  kind: 'text' | 'sticky';
  contentEn: string;
  contentBn: string;
}

export const STUDY_TEMPLATES: StudyTemplate[] = [
  {
    id: 'formula',
    labelEn: 'Formula',
    labelBn: 'সূত্র',
    kind: 'sticky',
    contentEn: 'Formula: \nWhere: \nExample: ',
    contentBn: 'সূত্র: \nযেখানে: \nউদাহরণ: ',
  },
  {
    id: 'definition',
    labelEn: 'Key Concept',
    labelBn: 'মূল ধারণা',
    kind: 'sticky',
    contentEn: 'Concept: \nDefinition: \nWhy it matters: ',
    contentBn: 'ধারণা: \nসংজ্ঞা: \nগুরুত্ব: ',
  },
  {
    id: 'checklist',
    labelEn: 'Checklist',
    labelBn: 'তালিকা',
    kind: 'text',
    contentEn: '- [ ] Read key paragraphs\n- [ ] Practice worked example\n- [ ] Review questions',
    contentBn: '- [ ] মূল অংশ পড়া\n- [ ] উদাহরণ অনুশীলন\n- [ ] প্রশ্ন পুনরালোচনা',
  },
  {
    id: 'qa',
    labelEn: 'Q & A',
    labelBn: 'প্রশ্ন-উত্তর',
    kind: 'text',
    contentEn: 'Q: \nA: ',
    contentBn: 'প্রশ্ন: \nউত্তর: ',
  },
];

export function clamp(val: number, min: number, max: number): number {
  return Math.max(min, Math.min(max, val));
}

export function loadNotebookPrefs(): NotebookWorkspacePrefs {
  if (typeof window === 'undefined') return DEFAULT_NOTEBOOK_PREFS;
  try {
    const raw =
      window.localStorage.getItem(PREFS_STORAGE_KEY) ||
      window.localStorage.getItem(LEGACY_PREFS_KEY);
    if (!raw) return DEFAULT_NOTEBOOK_PREFS;
    const parsed = JSON.parse(raw) as Omit<Partial<NotebookWorkspacePrefs>, 'viewMode'> & {
      expanded?: boolean;
      viewMode?: string;
    };
    const validSize: NoteFontSize =
      parsed.noteFontSize === 13 ||
      parsed.noteFontSize === 15 ||
      parsed.noteFontSize === 18 ||
      parsed.noteFontSize === 21
        ? parsed.noteFontSize
        : DEFAULT_NOTEBOOK_PREFS.noteFontSize;

    const validView: NotebookViewMode =
      parsed.viewMode === 'notes' || parsed.viewMode === 'list'
        ? 'notes'
        : parsed.viewMode === 'all'
          ? 'all'
          : 'canvas';

    const validTint: NotebookPaperTint =
      parsed.paperTint === 'paper' ||
      parsed.paperTint === 'cream' ||
      parsed.paperTint === 'sepia' ||
      parsed.paperTint === 'slate' ||
      parsed.paperTint === 'night'
        ? parsed.paperTint
        : 'auto';

    return {
      desktopWidthPx:
        typeof parsed.desktopWidthPx === 'number'
          ? clamp(Math.round(parsed.desktopWidthPx), MIN_DESKTOP_WIDTH, MAX_DESKTOP_WIDTH)
          : parsed.expanded
            ? 620
            : DEFAULT_DESKTOP_WIDTH,
      mobileHeightDvh:
        typeof parsed.mobileHeightDvh === 'number'
          ? clamp(Math.round(parsed.mobileHeightDvh), MIN_MOBILE_HEIGHT_DVH, MAX_MOBILE_HEIGHT_DVH)
          : parsed.expanded
            ? 82
            : DEFAULT_MOBILE_HEIGHT_DVH,
      fullPage: Boolean(parsed.fullPage),
      viewMode: validView,
      noteFontSize: validSize,
      highContrast: Boolean(parsed.highContrast),
      stylusOnly: Boolean(parsed.stylusOnly),
      smartShapes: typeof parsed.smartShapes === 'boolean' ? parsed.smartShapes : true,
      paperTint: validTint,
    };
  } catch {
    return DEFAULT_NOTEBOOK_PREFS;
  }
}

export function saveNotebookPrefs(prefs: NotebookWorkspacePrefs): void {
  if (typeof window === 'undefined') return;
  try {
    window.localStorage.setItem(PREFS_STORAGE_KEY, JSON.stringify(prefs));
  } catch {
    // Ignore storage quota errors
  }
}

const EXTRA_PAGES_STORAGE_PREFIX = 'openshelf_notebook_extra_pages_v1_';

export function loadExtraNotebookPages(bookKey: string): number[] {
  if (typeof window === 'undefined' || !bookKey) return [];
  try {
    const raw = window.localStorage.getItem(`${EXTRA_PAGES_STORAGE_PREFIX}${bookKey}`);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    if (!Array.isArray(parsed)) return [];
    const unique = new Set<number>();
    for (const item of parsed) {
      const n = Math.floor(Number(item));
      if (Number.isFinite(n) && n >= 1) unique.add(n);
    }
    return Array.from(unique).sort((a, b) => a - b);
  } catch {
    return [];
  }
}

export function saveExtraNotebookPages(bookKey: string, pages: number[]): void {
  if (typeof window === 'undefined' || !bookKey) return;
  try {
    const clean = Array.from(
      new Set(pages.map((n) => Math.floor(n)).filter((n) => Number.isFinite(n) && n >= 1))
    ).sort((a, b) => a - b);
    if (clean.length === 0) {
      window.localStorage.removeItem(`${EXTRA_PAGES_STORAGE_PREFIX}${bookKey}`);
    } else {
      window.localStorage.setItem(`${EXTRA_PAGES_STORAGE_PREFIX}${bookKey}`, JSON.stringify(clean));
    }
  } catch {
    // Ignore storage quota errors
  }
}

export function getNextFreshNotebookPage(
  activePage: number,
  notebookMarksByPage: Record<number, PageMark[]>,
  extraPages: number[],
  streamPages: number[]
): number {
  const candidate = Math.max(1, activePage + 1);
  const candidateEmpty =
    (notebookMarksByPage[candidate]?.length || 0) === 0 &&
    !streamPages.includes(candidate) &&
    !extraPages.includes(candidate);
  if (candidateEmpty) return candidate;

  let maxPage = Math.max(1, activePage, ...extraPages, ...streamPages);
  for (const key of Object.keys(notebookMarksByPage)) {
    const p = Number(key);
    if (!Number.isNaN(p) && (notebookMarksByPage[p]?.length || 0) > 0 && p > maxPage) {
      maxPage = p;
    }
  }
  return maxPage + 1;
}

export interface ParsedNoteLine {
  index: number;
  isTask: boolean;
  checked: boolean;
  content: string;
  raw: string;
}

const TASK_RE = /^(\s*[-*]\s*)\[([ xX])\]\s*(.*)$/;

export function parseNoteLines(text: string): ParsedNoteLine[] {
  return text.split('\n').map((raw, index) => {
    const m = raw.match(TASK_RE);
    if (m) {
      return {
        index,
        isTask: true,
        checked: m[2].toLowerCase() === 'x',
        content: m[3],
        raw,
      };
    }
    return { index, isTask: false, checked: false, content: raw, raw };
  });
}

export function toggleChecklistLine(text: string, lineIndex: number): string {
  const lines = text.split('\n');
  if (lineIndex < 0 || lineIndex >= lines.length) return text;
  const m = lines[lineIndex].match(TASK_RE);
  if (!m) return text;
  const nextBox = m[2].toLowerCase() === 'x' ? ' ' : 'x';
  lines[lineIndex] = `${m[1]}[${nextBox}] ${m[3]}`;
  return lines.join('\n');
}

export function isLightHex(hex: string): boolean {
  const clean = hex.replace('#', '');
  if (clean.length !== 6) return false;
  const r = parseInt(clean.slice(0, 2), 16);
  const g = parseInt(clean.slice(2, 4), 16);
  const b = parseInt(clean.slice(4, 6), 16);
  return 0.299 * r + 0.587 * g + 0.114 * b > 175;
}

export function resolveSurfaceTheme(
  paperTint: NotebookPaperTint,
  palette: ThemePalette
): { bgHex: string; inkHex: string; isDark: boolean } {
  if (paperTint !== 'auto') {
    const t = NOTEBOOK_PAPER_TINTS[paperTint];
    return { bgHex: t.bgHex, inkHex: t.inkHex, isDark: t.isDark };
  }
  if (palette.isDark) {
    return {
      bgHex: palette.panelBg.includes('242a33') ? '#242a33' : '#15171b',
      inkHex: '#f1f3f5',
      isDark: true,
    };
  }
  if (palette.panelBg.includes('f8f1e3')) {
    return { bgHex: '#f8f1e3', inkHex: '#2f2417', isDark: false };
  }
  return { bgHex: '#fcfbf9', inkHex: '#1b1a17', isDark: false };
}

export function getNotebookStrokeProps(
  pen: PenStyle,
  colorHex: string,
  opacity: number,
  strokeW: number,
  isDark: boolean
) {
  const sw = Math.max(1.8, strokeW * (pen === 'marker' ? 4.4 : 2.15));
  if (pen === 'marker') {
    return {
      stroke: colorHex,
      strokeOpacity: Math.min(0.45, opacity * 0.42),
      strokeWidth: sw,
      strokeLinecap: 'square' as const,
      strokeLinejoin: 'round' as const,
      style: { mixBlendMode: isDark ? ('screen' as const) : ('multiply' as const) },
    };
  }
  return {
    stroke: colorHex,
    strokeOpacity: opacity,
    strokeWidth: pen === 'fountain' ? sw * 1.18 : sw,
    strokeLinecap: 'round' as const,
    strokeLinejoin: 'round' as const,
  };
}

/** Build structured Markdown for either a single page or all annotated pages */
export function buildNotebookMarkdown(
  bookTitle: string,
  notebookMarksByPage: Record<number, PageMark[]>,
  onlyPage?: number
): string {
  const pageNums = onlyPage
    ? [onlyPage]
    : Object.keys(notebookMarksByPage)
        .map(Number)
        .filter((n) => !Number.isNaN(n) && (notebookMarksByPage[n]?.length || 0) > 0)
        .sort((a, b) => a - b);

  const lines: string[] = [
    `# ${bookTitle || 'boooqd'} — Study Notebook`,
    '',
  ];

  for (const p of pageNums) {
    const marks = notebookMarksByPage[p] || [];
    const textMarks = marks.filter((m) => m.rect && (m.rect.kind === 'text' || m.rect.kind === 'sticky'));
    const strokeMarks = marks.filter((m) => m.rect?.kind === 'stroke' || m.rect?.kind === 'shape');
    if (textMarks.length === 0 && strokeMarks.length === 0) continue;

    lines.push(`## Page ${p}`);
    lines.push('');

    if (textMarks.length > 0) {
      for (const m of textMarks) {
        const body = (m.rect?.text || m.note || '').trim();
        if (!body) continue;
        if (m.rect?.kind === 'sticky') {
          lines.push(body.split('\n').map((l) => `> ${l}`).join('\n'));
        } else {
          lines.push(body);
        }
        lines.push('');
      }
    }

    if (strokeMarks.length > 0) {
      lines.push(`*${strokeMarks.length} handwritten sketch/diagram element(s) on this page.*`);
      lines.push('');
    }
  }

  return lines.join('\n').trim() + '\n';
}

export function triggerTextDownload(filename: string, content: string, mime = 'text/markdown;charset=utf-8'): void {
  const blob = new Blob([content], { type: mime });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  window.setTimeout(() => URL.revokeObjectURL(url), 1500);
}

/** Render the active notebook page (paper + strokes + shapes + note cards) to a crisp 2x PNG */
export function exportNotebookPageAsPng(opts: {
  pageNum: number;
  bookTitle?: string;
  marks: PageMark[];
  paperStyle: NotebookPaperStyle;
  bgHex: string;
  inkHex: string;
  isDark: boolean;
  highContrast: boolean;
  boardWidth: number;
  boardHeight: number;
}): void {
  const dpr = 2;
  const W = Math.max(720, Math.round(opts.boardWidth * 1.4));
  const H = Math.max(920, Math.round((opts.boardHeight / Math.max(1, opts.boardWidth)) * W));

  const canvas = document.createElement('canvas');
  canvas.width = W * dpr;
  canvas.height = H * dpr;
  const ctx = canvas.getContext('2d');
  if (!ctx) return;

  ctx.scale(dpr, dpr);

  // 1. Paper backdrop
  ctx.fillStyle = opts.bgHex;
  ctx.fillRect(0, 0, W, H);

  // 2. Paper rulings / grid / dots / cornell
  const lineColor = opts.isDark ? 'rgba(148, 163, 184, 0.16)' : 'rgba(37, 99, 235, 0.14)';
  const marginColor = opts.isDark ? 'rgba(248, 113, 113, 0.28)' : 'rgba(239, 68, 68, 0.25)';

  if (opts.paperStyle === 'ruled' || opts.paperStyle === 'cornell') {
    ctx.strokeStyle = lineColor;
    ctx.lineWidth = 1;
    for (let y = 44; y < H; y += 34) {
      ctx.beginPath();
      ctx.moveTo(0, y);
      ctx.lineTo(W, y);
      ctx.stroke();
    }
    if (opts.paperStyle === 'ruled') {
      ctx.strokeStyle = marginColor;
      ctx.lineWidth = 1.5;
      ctx.beginPath();
      ctx.moveTo(52, 0);
      ctx.lineTo(52, H);
      ctx.stroke();
    } else {
      const cueColor = opts.isDark ? 'rgba(148, 163, 184, 0.34)' : 'rgba(15, 94, 84, 0.26)';
      ctx.strokeStyle = cueColor;
      ctx.lineWidth = 1.8;
      ctx.beginPath();
      ctx.moveTo(W * 0.26, 0);
      ctx.lineTo(W * 0.26, H);
      ctx.moveTo(0, H * 0.8);
      ctx.lineTo(W, H * 0.8);
      ctx.stroke();
    }
  } else if (opts.paperStyle === 'grid') {
    ctx.strokeStyle = lineColor;
    ctx.lineWidth = 1;
    for (let x = 28; x < W; x += 28) {
      ctx.beginPath();
      ctx.moveTo(x, 0);
      ctx.lineTo(x, H);
      ctx.stroke();
    }
    for (let y = 28; y < H; y += 28) {
      ctx.beginPath();
      ctx.moveTo(0, y);
      ctx.lineTo(W, y);
      ctx.stroke();
    }
  } else if (opts.paperStyle === 'dot') {
    ctx.fillStyle = opts.isDark ? 'rgba(148, 163, 184, 0.34)' : 'rgba(71, 85, 105, 0.28)';
    for (let x = 24; x < W; x += 24) {
      for (let y = 24; y < H; y += 24) {
        ctx.beginPath();
        ctx.arc(x, y, 1.3, 0, Math.PI * 2);
        ctx.fill();
      }
    }
  }

  // Quiet top page header stamp
  ctx.fillStyle = opts.isDark ? 'rgba(241,243,245,0.45)' : 'rgba(24,24,27,0.45)';
  ctx.font = '600 12px "Plus Jakarta Sans", system-ui, sans-serif';
  const headerStamp = `${opts.bookTitle ? `${opts.bookTitle} · ` : ''}Page ${opts.pageNum}`;
  ctx.fillText(headerStamp, 18, 24);

  const resolveInk = (hex: string) =>
    opts.isDark && hex.toUpperCase() === '#1C1C1E'
      ? '#F4F4F5'
      : !opts.isDark && hex.toUpperCase() === '#FFFFFF'
        ? '#1C1C1E'
        : hex;

  // 3. Draw strokes & shapes
  for (const mark of opts.marks) {
    const r = mark.rect;
    if (!r) continue;
    const strokeHex = resolveInk(resolveMarkHex(mark));

    if (r.kind === 'stroke' && r.points && r.points.length > 0) {
      const pen = r.pen || 'pen';
      const sw = Math.max(1.8, (r.strokeW ?? 4) * (pen === 'marker' ? 4.4 : 2.15)) * (W / 1000);
      ctx.save();
      ctx.strokeStyle = strokeHex;
      ctx.lineWidth = pen === 'fountain' ? sw * 1.18 : sw;
      ctx.lineCap = pen === 'marker' ? 'square' : 'round';
      ctx.lineJoin = 'round';
      ctx.globalAlpha = pen === 'marker' ? Math.min(0.42, (r.opacity ?? 0.45)) : (r.opacity ?? 1);
      if (pen === 'marker') {
        ctx.globalCompositeOperation = opts.isDark ? 'screen' : 'multiply';
      }
      ctx.beginPath();
      const pts = r.points;
      ctx.moveTo(pts[0][0] * W, pts[0][1] * H);
      for (let i = 1; i < pts.length - 1; i++) {
        const mx = ((pts[i][0] + pts[i + 1][0]) * 0.5) * W;
        const my = ((pts[i][1] + pts[i + 1][1]) * 0.5) * H;
        ctx.quadraticCurveTo(pts[i][0] * W, pts[i][1] * H, mx, my);
      }
      const last = pts[pts.length - 1];
      ctx.lineTo(last[0] * W, last[1] * H);
      ctx.stroke();
      ctx.restore();
    } else if (r.kind === 'shape' && r.shape) {
      ctx.save();
      ctx.strokeStyle = strokeHex;
      ctx.lineWidth = Math.max(2, (r.strokeW ?? 3) * 1.4);
      ctx.lineCap = 'round';
      ctx.lineJoin = 'round';
      const x = r.x * W;
      const y = r.y * H;
      const w = r.w * W;
      const h = r.h * H;
      ctx.beginPath();
      if (r.shape === 'line' || r.shape === 'arrow') {
        const x1 = (r.x1 ?? r.x) * W;
        const y1 = (r.y1 ?? r.y) * H;
        const x2 = (r.x2 ?? r.x + r.w) * W;
        const y2 = (r.y2 ?? r.y + r.h) * H;
        ctx.moveTo(x1, y1);
        ctx.lineTo(x2, y2);
        ctx.stroke();
        if (r.shape === 'arrow') {
          const angle = Math.atan2(y2 - y1, x2 - x1);
          const head = 14;
          ctx.beginPath();
          ctx.moveTo(x2, y2);
          ctx.lineTo(x2 - head * Math.cos(angle - Math.PI / 6), y2 - head * Math.sin(angle - Math.PI / 6));
          ctx.moveTo(x2, y2);
          ctx.lineTo(x2 - head * Math.cos(angle + Math.PI / 6), y2 - head * Math.sin(angle + Math.PI / 6));
          ctx.stroke();
        }
      } else if (r.shape === 'rect' || r.shape === 'rounded-rect') {
        ctx.strokeRect(x, y, w, h);
      } else if (r.shape === 'circle') {
        ctx.ellipse(x + w / 2, y + h / 2, Math.max(1, w / 2), Math.max(1, h / 2), 0, 0, Math.PI * 2);
        ctx.stroke();
      } else if (r.shape === 'triangle') {
        ctx.moveTo(x + w / 2, y);
        ctx.lineTo(x + w, y + h);
        ctx.lineTo(x, y + h);
        ctx.closePath();
        ctx.stroke();
      }
      ctx.restore();
    }
  }

  // 4. Draw typed note & checklist cards
  for (const mark of opts.marks) {
    const r = mark.rect;
    if (!r || (r.kind !== 'text' && r.kind !== 'sticky')) continue;
    const text = (r.text || mark.note || '').trim();
    if (!text) continue;
    const cardX = clamp(r.x, 0.02, 0.85) * W;
    const cardY = clamp(r.y, 0.04, 0.88) * H;
    const cardW = Math.min(W - cardX - 18, Math.max(220, (r.w || 0.72) * W));
    const fontSize = Math.round((r.fontSize || 15) * 1.15);
    const lineHeight = Math.round(fontSize * 1.45);
    const padX = 14;
    const padY = 12;

    ctx.save();
    ctx.font = `${r.italic ? 'italic ' : ''}${r.bold ? '700' : '500'} ${fontSize}px "Plus Jakarta Sans", "Hind Siliguri", system-ui, sans-serif`;

    // Wrap lines
    const wrapped: string[] = [];
    for (const para of text.split('\n')) {
      const displayPara = para
        .replace(/^(\s*[-*]\s*)\[x\]/i, '☑')
        .replace(/^(\s*[-*]\s*)\[\s\]/, '☐');
      const words = displayPara.split(' ');
      let line = '';
      for (const word of words) {
        const test = line ? `${line} ${word}` : word;
        if (ctx.measureText(test).width > cardW - padX * 2 && line) {
          wrapped.push(line);
          line = word;
        } else {
          line = test;
        }
      }
      wrapped.push(line);
    }

    const cardH = padY * 2 + Math.max(1, wrapped.length) * lineHeight;
    const accentHex = resolveInk(resolveMarkHex(mark));

    ctx.fillStyle = opts.highContrast
      ? opts.isDark
        ? '#09090B'
        : '#FFFFFF'
      : r.kind === 'sticky'
        ? opts.isDark
          ? 'rgba(38, 34, 22, 0.94)'
          : 'rgba(255, 250, 232, 0.96)'
        : opts.isDark
          ? 'rgba(24, 27, 33, 0.94)'
          : 'rgba(255, 255, 255, 0.96)';
    ctx.strokeStyle = opts.highContrast ? (opts.isDark ? '#E4E4E7' : '#0F172A') : accentHex;
    ctx.lineWidth = opts.highContrast ? 2 : 1.25;

    ctx.beginPath();
    ctx.roundRect(cardX, cardY, cardW, cardH, 10);
    ctx.fill();
    ctx.stroke();

    ctx.fillStyle = opts.isDark ? '#F4F4F5' : '#18181B';
    wrapped.forEach((ln, idx) => {
      ctx.fillText(ln, cardX + padX, cardY + padY + fontSize + idx * lineHeight - 2);
    });
    ctx.restore();
  }

  const dataUrl = canvas.toDataURL('image/png');
  const a = document.createElement('a');
  a.href = dataUrl;
  a.download = `boooqd-notebook-page-${opts.pageNum}.png`;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
}

export interface SpeechRecognitionLike {
  lang: string;
  continuous: boolean;
  interimResults: boolean;
  onstart: (() => void) | null;
  onend: (() => void) | null;
  onerror: ((ev: { error?: string }) => void) | null;
  onresult: ((ev: {
    resultIndex: number;
    results: ArrayLike<{ isFinal: boolean; 0: { transcript: string } }>;
  }) => void) | null;
  start: () => void;
  stop: () => void;
  abort: () => void;
}

export type SpeechRecognitionCtor = new () => SpeechRecognitionLike;

export function getSpeechRecognitionCtor(): SpeechRecognitionCtor | null {
  if (typeof window === 'undefined') return null;
  const w = window as unknown as {
    SpeechRecognition?: SpeechRecognitionCtor;
    webkitSpeechRecognition?: SpeechRecognitionCtor;
  };
  return w.SpeechRecognition || w.webkitSpeechRecognition || null;
}

export function supportsSpeechSynthesis(): boolean {
  return (
    typeof window !== 'undefined' &&
    'speechSynthesis' in window &&
    typeof SpeechSynthesisUtterance !== 'undefined'
  );
}
