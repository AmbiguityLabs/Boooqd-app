/**
 * OpenShelf Flagship Companion Class Notepad Engine
 * A resizable, full-page-capable study & teaching workspace synced to each textbook page.
 *
 * Core Capabilities:
 * - Fluid Drag-to-Resize (left edge on desktop, top grabber on mobile) + True Full-Page workspace
 * - Tactile Floating Bottom Tool Dock: Select/Move, Pen, Fountain, Marker, Vector Shapes, Eraser, Teaching Laser Pointer
 * - Apple PencilKit-style "Draw & Hold" Smart Shape recognition
 * - Rich Multi-Line Note & Formula Cards with direct inline editing, draggable positioning, interactive checklists, and Math Symbol bar
 * - Cross-Page Notebook Index & Live Search across the entire book
 * - 5 Paper Layouts (Ruled, Cornell, Grid, Dots, Blank) + 6 Independent Paper Tints
 * - Real 2x HiDPI PNG & Markdown Study Guide Export + Clipboard Copy
 * - Complete Accessibility Suite (Keyboard shortcuts, ARIA live announcements, Read Aloud TTS, Voice Dictation, High Contrast, Stylus-Only Palm Rejection)
 */

import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  AlignJustify,
  ArrowRight,
  ArrowUp,
  BookOpen,
  Check,
  ChevronLeft,
  ChevronRight,
  Circle,
  Columns2,
  Contrast,
  Copy,
  Crosshair,
  Download,
  Eraser,
  Feather,
  FileImage,
  FilePlus2,
  FileText,
  Grid3x3,
  GripHorizontal,
  Hand,
  Highlighter,
  Keyboard,
  Link2,
  List,
  Maximize2,
  Mic,
  MicOff,
  Minimize2,
  Minus,
  MousePointer2,
  PenLine,
  PenTool,
  Plus,
  Redo2,
  Search,
  Shapes,
  SlidersHorizontal,
  Sparkles,
  Square,
  Trash2,
  Triangle,
  Type,
  Undo2,
  Unlink2,
  Volume2,
  VolumeX,
  X,
} from 'lucide-react';
import type {
  NormalizedRect,
  PageMark,
} from '../../types';
import { type EraseBatchDiff } from './eraserGeometry';
import {
  NOTEBOOK_PAPER_TINTS,
  TEACHER_INK_PRESETS,
  buildNotebookPaperCss,
  type NotebookPaperStyle,
  type NotebookPaperTint,
  type ThemePalette,
} from './types';
import {
  FONT_SIZE_STEPS,
  MATH_SYMBOLS,
  MAX_DESKTOP_WIDTH,
  MAX_MOBILE_HEIGHT_DVH,
  MIN_DESKTOP_WIDTH,
  MIN_MOBILE_HEIGHT_DVH,
  STUDY_TEMPLATES,
  buildNotebookMarkdown,
  clamp,
  exportNotebookPageAsPng,
  getNextFreshNotebookPage,
  getSpeechRecognitionCtor,
  isLightHex,
  loadExtraNotebookPages,
  loadNotebookPrefs,
  resolveSurfaceTheme,
  saveExtraNotebookPages,
  saveNotebookPrefs,
  supportsSpeechSynthesis,
  triggerTextDownload,
  type NotebookShapeTool,
  type NotebookViewMode,
  type NotebookWorkspacePrefs,
  type SpeechRecognitionLike,
} from './notebook/notebookUtils';
import { NotebookNoteCard } from './notebook/NotebookNoteCard';
import { NotebookCanvasSheet, type SheetTool } from './notebook/NotebookCanvasSheet';
import { useNavigationGuard } from '../../context/NavigationGuardContext';

interface TeacherNotebookSheetProps {
  open: boolean;
  bookId?: string;
  bookTitle?: string;
  currentPage: number;
  numPages: number;
  requestedNotebookPage?: { page: number; seq: number } | null;
  notebookMarksByPage: Record<number, PageMark[]>;
  paperStyle: NotebookPaperStyle;
  activeHex: string;
  activeStrokeW: number;
  canUndo: boolean;
  canRedo: boolean;
  lang: 'bn' | 'en';
  palette: ThemePalette;
  formatNumber: (n: number) => string;
  onChangePaperStyle: (style: NotebookPaperStyle) => void;
  onChangeHex: (hex: string) => void;
  onChangeStrokeW?: (strokeW: number) => void;
  onGoToPage: (pageNum: number) => void;
  onCreateNotebookMark: (pageNum: number, rect: NormalizedRect) => void;
  onUpdateNotebookMark?: (mark: PageMark, nextRect: NormalizedRect) => void;
  onSelectMark: (mark: PageMark) => void;
  onDeleteMark: (mark: PageMark) => void;
  onCommitEraseBatch: (pageNum: number, diff: EraseBatchDiff) => void;
  onClearPageNotebook: (pageNum: number, marks: PageMark[]) => void;
  onUndo: () => void;
  onRedo: () => void;
  onClose: () => void;
  onUnsavedChange?: (dirty: boolean) => void;
  desktopTopOffsetPx?: number;
  returnFocusRef?: React.RefObject<HTMLButtonElement | null>;
}

type NotebookTool = SheetTool;
type ActivePopover = 'none' | 'ink' | 'shapes' | 'paper' | 'export' | 'shortcuts';

const PULL_OPEN_THRESHOLD_PX = 52;

const FOCUS_RING =
  'focus-visible:outline-hidden focus-visible:ring-2 focus-visible:ring-[var(--brand)] focus-visible:ring-offset-1';

export const TeacherNotebookSheet: React.FC<TeacherNotebookSheetProps> = ({
  open,
  bookId,
  bookTitle,
  currentPage,
  numPages,
  requestedNotebookPage,
  notebookMarksByPage,
  paperStyle,
  activeHex,
  activeStrokeW,
  canUndo,
  canRedo,
  lang,
  palette,
  formatNumber,
  onChangePaperStyle,
  onChangeHex,
  onChangeStrokeW,
  onGoToPage,
  onCreateNotebookMark,
  onUpdateNotebookMark,
  onSelectMark,
  onDeleteMark,
  onCommitEraseBatch,
  onClearPageNotebook,
  onUndo,
  onRedo,
  onClose,
  onUnsavedChange,
  desktopTopOffsetPx = 52,
  returnFocusRef,
}) => {
  const { confirmAction, isPromptOpen } = useNavigationGuard();
  const [nbTool, setNbTool] = useState<NotebookTool>('pen');
  const [shapeKind, setShapeKind] = useState<NotebookShapeTool>('arrow');
  const [selectedShapeId, setSelectedShapeId] = useState<string | null>(null);

  const bookStorageKey = useMemo(() => bookId || bookTitle || 'default', [bookId, bookTitle]);
  const [followBookPage, setFollowBookPage] = useState<boolean>(true);
  const [sheetPage, setSheetPage] = useState<number>(Math.max(1, currentPage));
  const [extraPages, setExtraPages] = useState<number[]>(() => loadExtraNotebookPages(bookStorageKey));
  const [streamPages, setStreamPages] = useState<number[]>(() => [Math.max(1, currentPage)]);
  const [prefs, setPrefs] = useState<NotebookWorkspacePrefs>(loadNotebookPrefs);

  // Contextual UI drawers / popovers
  const [activePopover, setActivePopover] = useState<ActivePopover>('none');
  const [noteComposerOpen, setNoteComposerOpen] = useState<boolean>(false);
  const [noteDraft, setNoteDraft] = useState<string>('');
  const [noteDraftKind, setNoteDraftKind] = useState<'text' | 'sticky'>('text');
  const [dirtyCardIds, setDirtyCardIds] = useState<Record<string, boolean>>({});
  const [confirmClearOpen, setConfirmClearOpen] = useState<boolean>(false);
  const [palmIgnoredHint, setPalmIgnoredHint] = useState<boolean>(false);
  const [exportFeedback, setExportFeedback] = useState<string | null>(null);
  const [searchQuery, setSearchQuery] = useState<string>('');

  // Drag resize state
  const [isResizing, setIsResizing] = useState<boolean>(false);
  const [liveDesktopW, setLiveDesktopW] = useState<number | null>(null);
  const [liveMobileH, setLiveMobileH] = useState<number | null>(null);

  // Drag-to-open infinite fresh page state
  const [dragPullPx, setDragPullPx] = useState<number>(0);
  const pullSessionRef = useRef<{
    pointerId: number;
    startY: number;
    latestPull: number;
    moved: boolean;
  } | null>(null);

  // Screen reader live announcer
  const [liveStatus, setLiveStatus] = useState<{ seq: number; text: string }>({ seq: 0, text: '' });
  const announce = useCallback((text: string) => {
    setLiveStatus((prev) => ({ seq: prev.seq + 1, text }));
  }, []);

  // Speech Synthesis (Read Aloud) & Speech Recognition (Dictation)
  const [speakingId, setSpeakingId] = useState<string | null>(null);
  const [isDictating, setIsDictating] = useState<boolean>(false);
  const [dictationError, setDictationError] = useState<string | null>(null);
  const recognitionRef = useRef<SpeechRecognitionLike | null>(null);
  const dictationBaseRef = useRef<string>('');

  const canSpeak = useMemo(() => supportsSpeechSynthesis(), []);
  const canDictate = useMemo(() => Boolean(getSpeechRecognitionCtor()), []);

  // Refs for focus management, scroll stream & per-sheet DOM lookup
  const asideRef = useRef<HTMLElement | null>(null);
  const noteTextareaRef = useRef<HTMLTextAreaElement | null>(null);
  const cancelClearBtnRef = useRef<HTMLButtonElement | null>(null);
  const wasOpenRef = useRef<boolean>(false);
  const palmTimerRef = useRef<number | null>(null);

  const streamScrollRef = useRef<HTMLDivElement | null>(null);
  const sheetRefs = useRef<Record<number, HTMLDivElement | null>>({});
  const scrollRafRef = useRef<number | null>(null);

  const registerSheetEl = useCallback((pageNum: number, el: HTMLDivElement | null) => {
    if (el) sheetRefs.current[pageNum] = el;
    else delete sheetRefs.current[pageNum];
  }, []);

  const persistExtraPages = useCallback(
    (updater: number[] | ((prev: number[]) => number[])) => {
      setExtraPages((prev) => {
        const nextRaw = typeof updater === 'function' ? updater(prev) : updater;
        const clean = Array.from(
          new Set(nextRaw.map((n) => Math.floor(n)).filter((n) => Number.isFinite(n) && n >= 1))
        ).sort((a, b) => a - b);
        saveExtraNotebookPages(bookStorageKey, clean);
        return clean;
      });
    },
    [bookStorageKey]
  );

  useEffect(() => {
    setExtraPages(loadExtraNotebookPages(bookStorageKey));
  }, [bookStorageKey]);

  const scrollToSheet = useCallback((pageNum: number, behavior: ScrollBehavior = 'smooth') => {
    window.requestAnimationFrame(() => {
      const targetEl = sheetRefs.current[pageNum];
      if (targetEl) {
        targetEl.scrollIntoView({ behavior, block: 'start' });
      }
    });
  }, []);

  const updatePrefs = useCallback((patch: Partial<NotebookWorkspacePrefs>) => {
    setPrefs((prev) => {
      const next = { ...prev, ...patch };
      saveNotebookPrefs(next);
      return next;
    });
  }, []);

  const hasDirtyCards = useMemo(() => Object.keys(dirtyCardIds).length > 0, [dirtyCardIds]);

  useEffect(() => {
    if (!followBookPage) return;
    if (hasDirtyCards) {
      if (currentPage !== sheetPage) setFollowBookPage(false);
      return;
    }
    const clampedCurrent = Math.max(1, currentPage);
    setSheetPage(clampedCurrent);
    setStreamPages((prev) => (prev.includes(clampedCurrent) ? prev : [clampedCurrent]));
  }, [currentPage, followBookPage, hasDirtyCards, sheetPage]);

  useEffect(() => {
    if (!requestedNotebookPage) return;
    const target = Math.max(1, Math.floor(requestedNotebookPage.page));
    setFollowBookPage(target <= (numPages || 1));
    setSheetPage(target);
    setStreamPages((prev) => (prev.includes(target) ? prev : [target]));
    updatePrefs({ viewMode: 'canvas' });
    scrollToSheet(target, 'smooth');
  }, [requestedNotebookPage, numPages, scrollToSheet, updatePrefs]);

  const handleCardDirtyChange = useCallback((markId: string, dirty: boolean) => {
    setDirtyCardIds((prev) => {
      const has = Boolean(prev[markId]);
      if (has === dirty) return prev;
      const next = { ...prev };
      if (dirty) next[markId] = true;
      else delete next[markId];
      return next;
    });
  }, []);

  const isComposerDirty = noteComposerOpen && noteDraft.trim().length > 0;
  const hasUnsavedNotes = open && (hasDirtyCards || isComposerDirty);

  useEffect(() => {
    onUnsavedChange?.(hasUnsavedNotes);
  }, [hasUnsavedNotes, onUnsavedChange]);

  useEffect(() => {
    if (!open) {
      setDirtyCardIds({});
    }
  }, [open]);

  useEffect(() => {
    return () => {
      onUnsavedChange?.(false);
    };
  }, [onUnsavedChange]);

  const requestDiscardAction = useCallback(
    (onDiscard: () => void, description?: string) => {
      confirmAction({
        kind: 'unsaved_note',
        title: lang === 'bn' ? 'অসংরক্ষিত নোট পরিবর্তন' : 'Unsaved note edits',
        description:
          description ||
          (lang === 'bn'
            ? 'আপনার লেখা বা সম্পাদিত নোট এখনো সংরক্ষণ করা হয়নি। এগিয়ে গেলে পরিবর্তনগুলো মুছে যাবে।'
            : 'You have unsaved note edits. Continuing will discard those changes.'),
        confirmLabel: lang === 'bn' ? 'পরিবর্তন বাদ দিন' : 'Discard changes',
        cancelLabel: lang === 'bn' ? 'সম্পাদনায় থাকুন' : 'Keep editing',
        onConfirm: onDiscard,
      });
    },
    [confirmAction, lang]
  );

  const requestCloseComposer = useCallback(() => {
    if (!isComposerDirty) {
      setNoteComposerOpen(false);
      asideRef.current?.focus({ preventScroll: true });
      return;
    }
    requestDiscardAction(() => {
      setNoteDraft('');
      setNoteComposerOpen(false);
      asideRef.current?.focus({ preventScroll: true });
    });
  }, [isComposerDirty, requestDiscardAction]);

  const requestCloseSheet = useCallback(() => {
    if (!hasUnsavedNotes) {
      onClose();
      return;
    }
    requestDiscardAction(() => {
      setDirtyCardIds({});
      setNoteDraft('');
      setNoteComposerOpen(false);
      onClose();
    });
  }, [hasUnsavedNotes, onClose, requestDiscardAction]);

  const requestSwitchViewMode = useCallback(
    (nextMode: NotebookViewMode) => {
      if (prefs.viewMode === nextMode) return;
      if (!hasDirtyCards) {
        updatePrefs({ viewMode: nextMode });
        return;
      }
      requestDiscardAction(() => {
        setDirtyCardIds({});
        updatePrefs({ viewMode: nextMode });
      });
    },
    [prefs.viewMode, hasDirtyCards, updatePrefs, requestDiscardAction]
  );

  const activePage = Math.max(
    1,
    followBookPage && !hasDirtyCards ? currentPage : sheetPage
  );
  const pageMarks = notebookMarksByPage[activePage] || [];

  const nextFreshPage = useMemo(
    () => getNextFreshNotebookPage(activePage, notebookMarksByPage, extraPages, streamPages),
    [activePage, notebookMarksByPage, extraPages, streamPages]
  );

  const nextFreshTailPage = useMemo(() => {
    const tail = streamPages[streamPages.length - 1] ?? activePage;
    return getNextFreshNotebookPage(tail, notebookMarksByPage, extraPages, streamPages);
  }, [streamPages, activePage, notebookMarksByPage, extraPages]);

  const textNotes = useMemo(
    () => pageMarks.filter((m) => m.rect && (m.rect.kind === 'text' || m.rect.kind === 'sticky')),
    [pageMarks]
  );
  const visualMarksCount = useMemo(
    () => pageMarks.filter((m) => m.rect && (m.rect.kind === 'stroke' || m.rect.kind === 'shape')).length,
    [pageMarks]
  );

  // All annotated + created extra notebook pages across the entire book
  const allAnnotatedPages = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    const pageSet = new Set<number>();
    for (const key of Object.keys(notebookMarksByPage)) {
      const n = Number(key);
      if (!Number.isNaN(n) && (notebookMarksByPage[n]?.length || 0) > 0) pageSet.add(n);
    }
    for (const ep of extraPages) pageSet.add(ep);
    const pages = Array.from(pageSet).sort((a, b) => a - b);

    return pages
      .map((pageNum) => {
        const marks = notebookMarksByPage[pageNum] || [];
        const notes = marks.filter((m) => m.rect && (m.rect.kind === 'text' || m.rect.kind === 'sticky'));
        const strokes = marks.filter((m) => m.rect && (m.rect.kind === 'stroke' || m.rect.kind === 'shape')).length;
        const matchedNotes = q
          ? notes.filter((m) => (m.rect?.text || m.note || '').toLowerCase().includes(q))
          : notes;
        const isExtraBlank = marks.length === 0 && extraPages.includes(pageNum);
        return { pageNum, notes: matchedNotes, totalNotes: notes.length, strokes, isExtraBlank };
      })
      .filter((entry) => {
        if (!q) return true;
        return entry.notes.length > 0 || String(entry.pageNum).includes(q);
      });
  }, [notebookMarksByPage, extraPages, searchQuery]);

  const totalAnnotatedPagesCount = useMemo(() => {
    const pageSet = new Set<number>();
    for (const k of Object.keys(notebookMarksByPage)) {
      const n = Number(k);
      if (!Number.isNaN(n) && (notebookMarksByPage[n]?.length || 0) > 0) pageSet.add(n);
    }
    for (const ep of extraPages) pageSet.add(ep);
    return pageSet.size;
  }, [notebookMarksByPage, extraPages]);

  // Stop speech & dictation helpers
  const stopSpeaking = useCallback(() => {
    if (supportsSpeechSynthesis()) {
      try {
        window.speechSynthesis.cancel();
      } catch {
        // Ignore
      }
    }
    setSpeakingId(null);
  }, []);

  const stopDictation = useCallback(() => {
    const rec = recognitionRef.current;
    recognitionRef.current = null;
    if (rec) {
      try {
        rec.onresult = null;
        rec.onerror = null;
        rec.onend = null;
        rec.stop();
      } catch {
        try {
          rec.abort();
        } catch {
          // Ignore
        }
      }
    }
    setIsDictating(false);
  }, []);

  // Reset transient states on page switch or close
  useEffect(() => {
    setSelectedShapeId(null);
    setConfirmClearOpen(false);
    stopSpeaking();
    stopDictation();
  }, [activePage, open, stopSpeaking, stopDictation]);

  useEffect(() => {
    return () => {
      stopSpeaking();
      stopDictation();
      if (palmTimerRef.current) window.clearTimeout(palmTimerRef.current);
      if (scrollRafRef.current) window.cancelAnimationFrame(scrollRafRef.current);
    };
  }, [stopSpeaking, stopDictation]);

  // Focus management on open / close
  useEffect(() => {
    if (open && !wasOpenRef.current) {
      wasOpenRef.current = true;
      window.requestAnimationFrame(() => {
        asideRef.current?.focus({ preventScroll: true });
      });
      announce(
        lang === 'bn'
          ? `নোটপ্যাড খোলা হয়েছে, পৃষ্ঠা ${formatNumber(activePage)}`
          : `Notebook opened on Page ${formatNumber(activePage)}`
      );
    } else if (!open && wasOpenRef.current) {
      wasOpenRef.current = false;
      window.requestAnimationFrame(() => {
        returnFocusRef?.current?.focus({ preventScroll: true });
      });
    }
  }, [open, activePage, lang, formatNumber, announce, returnFocusRef]);

  useEffect(() => {
    if (confirmClearOpen) {
      window.requestAnimationFrame(() => {
        cancelClearBtnRef.current?.focus({ preventScroll: true });
      });
    }
  }, [confirmClearOpen]);

  useEffect(() => {
    if (noteComposerOpen) {
      window.requestAnimationFrame(() => {
        noteTextareaRef.current?.focus({ preventScroll: true });
      });
    } else {
      stopDictation();
      setDictationError(null);
    }
  }, [noteComposerOpen, stopDictation]);

  // Read Aloud (TTS)
  const speakText = useCallback(
    (id: string, text: string) => {
      if (!canSpeak) return;
      if (speakingId === id) {
        stopSpeaking();
        announce(lang === 'bn' ? 'পড়ে শোনানো বন্ধ করা হয়েছে' : 'Stopped reading aloud');
        return;
      }
      stopSpeaking();
      const cleaned = text.trim();
      if (!cleaned) return;
      try {
        const utterance = new SpeechSynthesisUtterance(cleaned);
        const hasBengali = /[\u0980-\u09FF]/.test(cleaned);
        utterance.lang = hasBengali ? 'bn-BD' : lang === 'bn' ? 'bn-BD' : 'en-US';
        utterance.rate = 0.98;
        utterance.onstart = () => setSpeakingId(id);
        utterance.onend = () => setSpeakingId((cur) => (cur === id ? null : cur));
        utterance.onerror = () => setSpeakingId((cur) => (cur === id ? null : cur));
        setSpeakingId(id);
        window.speechSynthesis.speak(utterance);
        announce(lang === 'bn' ? 'নোট পড়ে শোনানো হচ্ছে' : 'Reading note aloud');
      } catch {
        setSpeakingId(null);
      }
    },
    [canSpeak, speakingId, stopSpeaking, lang, announce]
  );

  // Voice-to-Text Dictation
  const toggleDictation = useCallback(() => {
    if (isDictating) {
      stopDictation();
      announce(lang === 'bn' ? 'ভয়েস টাইপিং বন্ধ' : 'Voice dictation stopped');
      return;
    }
    const Ctor = getSpeechRecognitionCtor();
    if (!Ctor) {
      setDictationError(
        lang === 'bn'
          ? 'এই ব্রাউজারে ভয়েস টাইপিং সাপোর্ট করে না'
          : 'Voice dictation is not supported in this browser'
      );
      return;
    }
    setDictationError(null);
    stopSpeaking();

    try {
      const rec = new Ctor();
      rec.lang = lang === 'bn' ? 'bn-BD' : 'en-US';
      rec.continuous = false;
      rec.interimResults = true;
      dictationBaseRef.current = noteDraft.trim();

      rec.onstart = () => {
        setIsDictating(true);
        announce(lang === 'bn' ? 'ভয়েস শোনা হচ্ছে' : 'Listening for voice note');
      };
      rec.onresult = (ev) => {
        let spoken = '';
        for (let i = 0; i < ev.results.length; i++) {
          spoken += ev.results[i][0]?.transcript || '';
        }
        const prefix = dictationBaseRef.current;
        const combined = [prefix, spoken.trim()].filter(Boolean).join(' ').slice(0, 1000);
        setNoteDraft(combined);
      };
      rec.onerror = (ev) => {
        const errCode = ev?.error || 'unknown';
        if (errCode !== 'aborted') {
          setDictationError(
            errCode === 'not-allowed' || errCode === 'service-not-allowed'
              ? lang === 'bn'
                ? 'মাইক্রোফোনের অনুমতি পাওয়া যায়নি'
                : 'Microphone permission was denied'
              : lang === 'bn'
                ? 'কথা শনাক্ত করা যায়নি, আবার চেষ্টা করুন'
                : 'Could not capture speech, please try again'
          );
        }
        setIsDictating(false);
        recognitionRef.current = null;
      };
      rec.onend = () => {
        setIsDictating(false);
        recognitionRef.current = null;
        noteTextareaRef.current?.focus({ preventScroll: true });
      };

      recognitionRef.current = rec;
      rec.start();
    } catch {
      setDictationError(lang === 'bn' ? 'ভয়েস টাইপিং চালু করা যায়নি' : 'Unable to start dictation');
      setIsDictating(false);
    }
  }, [isDictating, stopDictation, stopSpeaking, lang, noteDraft, announce]);

  const openFreshPage = useCallback(
    (afterPage?: number) => {
      const anchor = afterPage ?? activePage;
      const fresh = getNextFreshNotebookPage(anchor, notebookMarksByPage, extraPages, streamPages);

      const applyOpen = () => {
        setFollowBookPage(false);
        setSheetPage(fresh);
        persistExtraPages((prev) => (prev.includes(fresh) ? prev : [...prev, fresh]));
        setStreamPages((prev) => {
          if (prev.includes(fresh)) return prev;
          const idx = prev.indexOf(anchor);
          if (idx === -1) return [...prev, fresh];
          const next = [...prev];
          next.splice(idx + 1, 0, fresh);
          return next;
        });
        if (prefs.viewMode === 'all') {
          updatePrefs({ viewMode: 'canvas' });
        }
        scrollToSheet(fresh, 'smooth');
        announce(
          lang === 'bn'
            ? `নতুন খালি পৃষ্ঠা ${formatNumber(fresh)} খোলা হয়েছে`
            : `Opened fresh page ${formatNumber(fresh)}`
        );
      };

      if (prefs.viewMode === 'notes' && hasDirtyCards) {
        requestDiscardAction(() => {
          setDirtyCardIds({});
          applyOpen();
        });
        return;
      }
      applyOpen();
    },
    [
      activePage,
      notebookMarksByPage,
      extraPages,
      streamPages,
      prefs.viewMode,
      hasDirtyCards,
      persistExtraPages,
      updatePrefs,
      scrollToSheet,
      announce,
      lang,
      formatNumber,
      requestDiscardAction,
    ]
  );

  const removeBlankSheet = useCallback(
    (pageNum: number) => {
      if ((notebookMarksByPage[pageNum]?.length || 0) > 0) return;
      persistExtraPages((prev) => prev.filter((p) => p !== pageNum));
      setStreamPages((prev) => {
        if (prev.length <= 1) return prev;
        const idx = prev.indexOf(pageNum);
        const filtered = prev.filter((p) => p !== pageNum);
        if (activePage === pageNum) {
          const fallback = filtered[Math.max(0, idx - 1)] ?? filtered[0] ?? 1;
          setSheetPage(fallback);
        }
        return filtered;
      });
      announce(
        lang === 'bn'
          ? `খালি পৃষ্ঠা ${formatNumber(pageNum)} সরানো হয়েছে`
          : `Removed blank page ${formatNumber(pageNum)}`
      );
    },
    [notebookMarksByPage, persistExtraPages, activePage, announce, lang, formatNumber]
  );

  const stepNotebookPage = useCallback(
    (delta: -1 | 1) => {
      const next = Math.max(1, activePage + delta);
      if (next === activePage) return;

      const applyStep = () => {
        setFollowBookPage(false);
        setSheetPage(next);
        if (next > (numPages || 1)) {
          persistExtraPages((prev) => (prev.includes(next) ? prev : [...prev, next]));
        }
        if (streamPages.includes(next)) {
          scrollToSheet(next, 'smooth');
        } else if (delta === 1 && streamPages.includes(activePage)) {
          setStreamPages((prev) => {
            if (prev.includes(next)) return prev;
            const idx = prev.indexOf(activePage);
            const copy = [...prev];
            copy.splice(idx + 1, 0, next);
            return copy;
          });
          scrollToSheet(next, 'smooth');
        } else {
          setStreamPages([next]);
        }
        if (next <= (numPages || 1)) {
          onGoToPage(next);
        }
        announce(lang === 'bn' ? `নোটবুক পৃষ্ঠা ${formatNumber(next)}` : `Notebook page ${formatNumber(next)}`);
      };

      if (hasDirtyCards && !streamPages.includes(next)) {
        requestDiscardAction(() => {
          setDirtyCardIds({});
          applyStep();
        });
        return;
      }
      applyStep();
    },
    [
      activePage,
      numPages,
      streamPages,
      persistExtraPages,
      scrollToSheet,
      onGoToPage,
      announce,
      lang,
      formatNumber,
      hasDirtyCards,
      requestDiscardAction,
    ]
  );

  // ── Fluid Desktop Left-Edge Drag Resize ─────────────────────────────────
  const handleDesktopResizeStart = (e: React.PointerEvent<HTMLDivElement>) => {
    if (prefs.fullPage) return;
    e.preventDefault();
    e.stopPropagation();
    const target = e.currentTarget;
    target.setPointerCapture(e.pointerId);
    const startX = e.clientX;
    const startWidth = liveDesktopW ?? prefs.desktopWidthPx;
    setIsResizing(true);

    const maxAllowed = Math.min(MAX_DESKTOP_WIDTH, Math.max(460, window.innerWidth - 260));
    let latestW = startWidth;

    const onMove = (ev: PointerEvent) => {
      const delta = startX - ev.clientX; // dragging left increases width
      latestW = clamp(Math.round(startWidth + delta), MIN_DESKTOP_WIDTH, maxAllowed);
      setLiveDesktopW(latestW);
    };

    const onUp = () => {
      target.removeEventListener('pointermove', onMove);
      target.removeEventListener('pointerup', onUp);
      target.removeEventListener('pointercancel', onUp);
      try {
        target.releasePointerCapture(e.pointerId);
      } catch {
        // Ignore
      }
      setIsResizing(false);
      setLiveDesktopW(null);
      updatePrefs({ desktopWidthPx: latestW });
      announce(lang === 'bn' ? `প্রস্থ ${formatNumber(latestW)} পিক্সেল` : `Notebook width ${latestW} pixels`);
    };

    target.addEventListener('pointermove', onMove);
    target.addEventListener('pointerup', onUp);
    target.addEventListener('pointercancel', onUp);
  };

  // ── Fluid Mobile Top-Grabber Drag Resize ────────────────────────────────
  const handleMobileResizeStart = (e: React.PointerEvent<HTMLDivElement>) => {
    if (prefs.fullPage) return;
    e.preventDefault();
    e.stopPropagation();
    const target = e.currentTarget;
    target.setPointerCapture(e.pointerId);
    const startY = e.clientY;
    const startH = liveMobileH ?? prefs.mobileHeightDvh;
    const vh = Math.max(320, window.innerHeight);
    setIsResizing(true);

    let latestH = startH;

    const onMove = (ev: PointerEvent) => {
      const deltaPct = ((startY - ev.clientY) / vh) * 100;
      latestH = clamp(Math.round(startH + deltaPct), MIN_MOBILE_HEIGHT_DVH, MAX_MOBILE_HEIGHT_DVH);
      setLiveMobileH(latestH);
    };

    const onUp = () => {
      target.removeEventListener('pointermove', onMove);
      target.removeEventListener('pointerup', onUp);
      target.removeEventListener('pointercancel', onUp);
      try {
        target.releasePointerCapture(e.pointerId);
      } catch {
        // Ignore
      }
      setIsResizing(false);
      setLiveMobileH(null);
      updatePrefs({ mobileHeightDvh: latestH });
    };

    target.addEventListener('pointermove', onMove);
    target.addEventListener('pointerup', onUp);
    target.addEventListener('pointercancel', onUp);
  };

  // Scoped keyboard shortcuts while focus is inside the notepad
  const handleAsideKeyDown = (e: React.KeyboardEvent<HTMLElement>) => {
    if (isPromptOpen) return;
    const target = e.target as HTMLElement | null;
    const tag = target?.tagName || '';
    const isInputField = tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT';

    if (e.key === 'Escape') {
      e.preventDefault();
      e.stopPropagation();
      e.nativeEvent.stopImmediatePropagation();
      if (confirmClearOpen) {
        setConfirmClearOpen(false);
      } else if (activePopover !== 'none') {
        setActivePopover('none');
      } else if (noteComposerOpen) {
        requestCloseComposer();
      } else if (selectedShapeId) {
        setSelectedShapeId(null);
      } else if (prefs.fullPage) {
        updatePrefs({ fullPage: false });
        announce(lang === 'bn' ? 'স্প্লিট ভিউতে ফিরে আসা হয়েছে' : 'Returned to split view');
      } else {
        requestCloseSheet();
      }
      return;
    }

    if (isInputField || e.metaKey || e.ctrlKey || e.altKey) return;

    const k = e.key.toLowerCase();
    const consume = () => {
      e.preventDefault();
      e.stopPropagation();
      e.nativeEvent.stopImmediatePropagation();
    };

    if (k === 'v') {
      consume();
      setNbTool('select');
      updatePrefs({ viewMode: 'canvas' });
    } else if (k === 'p') {
      consume();
      setNbTool('pen');
      updatePrefs({ viewMode: 'canvas' });
    } else if (k === 'f') {
      consume();
      setNbTool('fountain');
      updatePrefs({ viewMode: 'canvas' });
    } else if (k === 'm') {
      consume();
      setNbTool('marker');
      updatePrefs({ viewMode: 'canvas' });
    } else if (k === 'g') {
      consume();
      setNbTool('shape');
      updatePrefs({ viewMode: 'canvas' });
    } else if (k === 'e') {
      consume();
      setNbTool('eraser');
      updatePrefs({ viewMode: 'canvas' });
    } else if (k === 'r') {
      consume();
      setNbTool('laser');
      updatePrefs({ viewMode: 'canvas' });
    } else if (k === 'n') {
      consume();
      setNoteComposerOpen(true);
    } else if (k === 'l') {
      consume();
      const next: NotebookViewMode =
        prefs.viewMode === 'canvas' ? 'notes' : prefs.viewMode === 'notes' ? 'all' : 'canvas';
      requestSwitchViewMode(next);
    } else if (k === 's') {
      consume();
      updatePrefs({ stylusOnly: !prefs.stylusOnly });
    } else if (k === 'x') {
      consume();
      updatePrefs({ fullPage: !prefs.fullPage });
    } else if (e.key === '[') {
      consume();
      stepNotebookPage(-1);
    } else if (e.key === ']') {
      consume();
      stepNotebookPage(1);
    } else if (e.key === '?') {
      consume();
      setActivePopover((cur) => (cur === 'shortcuts' ? 'none' : 'shortcuts'));
    } else if ((e.key === 'Delete' || e.key === 'Backspace') && selectedShapeId) {
      consume();
      const targetMark = pageMarks.find((m) => m.id === selectedShapeId);
      if (targetMark) {
        onDeleteMark(targetMark);
        setSelectedShapeId(null);
      }
    }
  };

  // ── Drag-to-Open Infinite Fresh Page Physics ────────────────────────────
  const triggerPalmHint = useCallback(() => {
    setPalmIgnoredHint(true);
    if (palmTimerRef.current) window.clearTimeout(palmTimerRef.current);
    palmTimerRef.current = window.setTimeout(() => setPalmIgnoredHint(false), 2600);
  }, []);

  const startPullGesture = useCallback(
    (clientY: number, pointerId: number, captureEl?: HTMLElement | null) => {
      pullSessionRef.current = {
        pointerId,
        startY: clientY,
        latestPull: 0,
        moved: false,
      };
      if (captureEl) {
        try {
          captureEl.setPointerCapture(pointerId);
        } catch {
          // Ignore
        }
      }
    },
    []
  );

  const movePullGesture = useCallback((clientY: number, pointerId: number) => {
    const s = pullSessionRef.current;
    if (!s || s.pointerId !== pointerId) return;
    const rawDelta = Math.max(0, s.startY - clientY);
    if (rawDelta > 6) s.moved = true;
    const rubber = rawDelta <= 60 ? rawDelta : 60 + (rawDelta - 60) * 0.42;
    const clamped = Math.min(115, Math.round(rubber));
    s.latestPull = clamped;
    setDragPullPx(clamped);
  }, []);

  const endPullGesture = useCallback(
    (pointerId: number, cancelled: boolean, captureEl?: HTMLElement | null, triggerOnTap = true) => {
      const s = pullSessionRef.current;
      if (!s || s.pointerId !== pointerId) return;
      pullSessionRef.current = null;
      if (captureEl) {
        try {
          captureEl.releasePointerCapture(pointerId);
        } catch {
          // Ignore
        }
      }
      setDragPullPx(0);
      if (!cancelled && (s.latestPull >= PULL_OPEN_THRESHOLD_PX || (triggerOnTap && !s.moved))) {
        const tailPage = streamPages[streamPages.length - 1] ?? activePage;
        openFreshPage(tailPage);
      }
    },
    [streamPages, activePage, openFreshPage]
  );

  const handleSelectModePullStart = useCallback(
    (clientY: number, pointerId: number, el: HTMLElement): boolean => {
      const scroller = streamScrollRef.current;
      if (!scroller) return false;
      const atBottom = scroller.scrollTop + scroller.clientHeight >= scroller.scrollHeight - 10;
      if (!atBottom) return false;
      startPullGesture(clientY, pointerId, el);
      return true;
    },
    [startPullGesture]
  );

  const handleSelectModePullEnd = useCallback(
    (pointerId: number, cancelled: boolean) => {
      endPullGesture(pointerId, cancelled, undefined, false);
    },
    [endPullGesture]
  );

  const handleStreamScroll = useCallback(() => {
    if (streamPages.length <= 1) return;
    if (scrollRafRef.current) return;
    scrollRafRef.current = window.requestAnimationFrame(() => {
      scrollRafRef.current = null;
      const scroller = streamScrollRef.current;
      if (!scroller) return;
      const box = scroller.getBoundingClientRect();
      const midY = box.top + box.height * 0.45;
      let closestPage = activePage;
      let bestDist = Infinity;
      for (const p of streamPages) {
        const el = sheetRefs.current[p];
        if (!el) continue;
        const r = el.getBoundingClientRect();
        const centerY = r.top + r.height * 0.5;
        const dist = Math.abs(centerY - midY);
        if (dist < bestDist) {
          bestDist = dist;
          closestPage = p;
        }
      }
      if (closestPage !== activePage) {
        setFollowBookPage(false);
        setSheetPage(closestPage);
      }
    });
  }, [streamPages, activePage]);

  const handleActivateSheet = useCallback(
    (pageNum: number) => {
      if (pageNum !== activePage) {
        setFollowBookPage(false);
        setSheetPage(pageNum);
      }
    },
    [activePage]
  );

  if (!open) return null;

  const surface = resolveSurfaceTheme(prefs.paperTint, palette);
  const effectiveHex =
    surface.isDark && activeHex.toUpperCase() === '#1C1C1E'
      ? '#F4F4F5'
      : !surface.isDark && activeHex.toUpperCase() === '#FFFFFF'
        ? '#1C1C1E'
        : activeHex;

  const visibleTextNotes = textNotes;
  const paperBgCss = buildNotebookPaperCss(paperStyle, surface.isDark, false, prefs.highContrast);

  const railBg = palette.isDark ? 'bg-white/[0.08]' : 'bg-black/[0.05]';
  const activeSeg = palette.isDark
    ? 'bg-white/[0.18] text-white shadow-xs'
    : 'bg-white text-[#1b1a17] shadow-xs';

  const currentDesktopW = liveDesktopW ?? prefs.desktopWidthPx;
  const currentMobileH = liveMobileH ?? prefs.mobileHeightDvh;

  // ── Note Composer Helpers ───────────────────────────────────────────────
  const insertComposerSymbol = (sym: string) => {
    const el = noteTextareaRef.current;
    if (!el) {
      setNoteDraft((prev) => `${prev}${sym}`);
      return;
    }
    const start = el.selectionStart ?? noteDraft.length;
    const end = el.selectionEnd ?? noteDraft.length;
    const next = noteDraft.slice(0, start) + sym + noteDraft.slice(end);
    setNoteDraft(next);
    window.requestAnimationFrame(() => {
      el.focus();
      el.setSelectionRange(start + sym.length, start + sym.length);
    });
  };

  const handleAddTypedNote = (e: React.FormEvent) => {
    e.preventDefault();
    const text = noteDraft.trim();
    if (!text) return;
    stopDictation();
    const textCount = pageMarks.filter(
      (m) => m.rect && (m.rect.kind === 'text' || m.rect.kind === 'sticky')
    ).length;
    const yOffset = Math.min(0.76, 0.06 + (textCount % 5) * 0.14);
    const xOffset = paperStyle === 'cornell' ? 0.28 : 0.06;
    const widthVal = paperStyle === 'cornell' ? 0.66 : 0.84;

    onCreateNotebookMark(activePage, {
      x: xOffset,
      y: yOffset,
      w: widthVal,
      h: 0.11,
      v: 2,
      kind: noteDraftKind,
      surface: 'notebook',
      hex: effectiveHex,
      opacity: 1,
      fontSize: prefs.noteFontSize,
      text,
    });
    setNoteDraft('');
    setNoteComposerOpen(false);
    announce(lang === 'bn' ? 'নতুন নোট যোগ করা হয়েছে' : 'Note added to notebook');
  };

  // ── Export Actions ──────────────────────────────────────────────────────
  const showExportToast = (msg: string) => {
    setExportFeedback(msg);
    announce(msg);
    window.setTimeout(() => setExportFeedback(null), 2200);
  };

  const handleExportPng = () => {
    const rect = sheetRefs.current[activePage]?.getBoundingClientRect();
    exportNotebookPageAsPng({
      pageNum: activePage,
      bookTitle,
      marks: pageMarks,
      paperStyle,
      bgHex: surface.bgHex,
      inkHex: surface.inkHex,
      isDark: surface.isDark,
      highContrast: prefs.highContrast,
      boardWidth: rect?.width || 560,
      boardHeight: rect?.height || 760,
    });
    setActivePopover('none');
    showExportToast(lang === 'bn' ? 'পৃষ্ঠার ছবি ডাউনলোড হয়েছে' : 'Page PNG downloaded');
  };

  const handleExportMarkdown = (allPages: boolean) => {
    const md = buildNotebookMarkdown(bookTitle || 'boooqd', notebookMarksByPage, allPages ? undefined : activePage);
    const slug = (bookTitle || 'boooqd')
      .toLowerCase()
      .replace(/[^a-z0-9]+/g, '-')
      .replace(/^-|-$/g, '')
      .slice(0, 32) || 'notebook';
    triggerTextDownload(
      allPages ? `${slug}-all-notes.md` : `${slug}-page-${activePage}.md`,
      md
    );
    setActivePopover('none');
    showExportToast(
      allPages
        ? lang === 'bn'
          ? 'সম্পূর্ণ বইয়ের নোট ডাউনলোড হয়েছে'
          : 'All book notes exported (.md)'
        : lang === 'bn'
          ? 'পৃষ্ঠার নোট ডাউনলোড হয়েছে'
          : 'Page notes exported (.md)'
    );
  };

  const handleCopyPageNotes = async () => {
    const md = buildNotebookMarkdown(bookTitle || 'boooqd', notebookMarksByPage, activePage);
    try {
      await navigator.clipboard.writeText(md);
      setActivePopover('none');
      showExportToast(lang === 'bn' ? 'পৃষ্ঠার নোট কপি হয়েছে' : 'Page notes copied');
    } catch {
      // Ignore
    }
  };

  const handleReadAllNotes = () => {
    if (visibleTextNotes.length === 0) return;
    const combined = visibleTextNotes
      .map((m, idx) => {
        const body = (m.rect?.text || m.note || '').trim();
        return lang === 'bn' ? `নোট ${idx + 1}: ${body}` : `Note ${idx + 1}: ${body}`;
      })
      .join('. ');
    speakText('all', combined);
  };

  const handleConfirmClear = () => {
    const count = pageMarks.length;
    setConfirmClearOpen(false);
    setDirtyCardIds({});
    stopSpeaking();
    onClearPageNotebook(activePage, pageMarks);
    announce(
      lang === 'bn'
        ? `পৃষ্ঠা ${formatNumber(activePage)}-এর ${formatNumber(count)}টি নোট ও দাগ মুছে ফেলা হয়েছে`
        : `Cleared ${formatNumber(count)} items on Page ${formatNumber(activePage)}`
    );
  };

  const paperOptions: Array<{
    id: NotebookPaperStyle;
    labelEn: string;
    labelBn: string;
    Icon: React.FC<{ className?: string }>;
  }> = [
    { id: 'ruled', labelEn: 'Ruled', labelBn: 'রুল', Icon: AlignJustify },
    { id: 'cornell', labelEn: 'Cornell', labelBn: 'কর্নেল', Icon: Columns2 },
    { id: 'grid', labelEn: 'Grid', labelBn: 'গ্রিড', Icon: Grid3x3 },
    { id: 'dot', labelEn: 'Dots', labelBn: 'ডট', Icon: BookOpen },
    { id: 'blank', labelEn: 'Blank', labelBn: 'সাদা', Icon: Square },
  ];

  const shapeOptions: Array<{
    id: NotebookShapeTool;
    labelEn: string;
    labelBn: string;
    Icon: React.FC<{ className?: string }>;
  }> = [
    { id: 'arrow', labelEn: 'Arrow', labelBn: 'তীর', Icon: ArrowRight },
    { id: 'line', labelEn: 'Line', labelBn: 'সরলরেখা', Icon: Minus },
    { id: 'rect', labelEn: 'Box', labelBn: 'আয়তক্ষেত্র', Icon: Square },
    { id: 'circle', labelEn: 'Circle', labelBn: 'বৃত্ত', Icon: Circle },
    { id: 'triangle', labelEn: 'Triangle', labelBn: 'ত্রিভুজ', Icon: Triangle },
  ];

  const containerClasses = prefs.fullPage
    ? `fixed inset-0 z-50 w-screen h-dvh flex flex-col outline-hidden ${palette.panelBg}`
    : `relative w-full h-[var(--nb-h)] md:h-full md:w-[var(--nb-w)] md:pt-[var(--nb-top)] shrink-0 border-t md:border-t-0 md:border-l flex flex-col z-20 outline-hidden ${palette.panelBg} ${palette.border}`;

  const containerStyle = {
    '--nb-top': `${desktopTopOffsetPx}px`,
    '--nb-w': `${currentDesktopW}px`,
    '--nb-h': `${currentMobileH}dvh`,
  } as React.CSSProperties;

  return (
    <aside
      ref={asideRef}
      role="complementary"
      tabIndex={-1}
      data-no-ptr="true"
      onKeyDown={handleAsideKeyDown}
      aria-label={
        lang === 'bn'
          ? `ক্লাস নোটপ্যাড, পৃষ্ঠা ${formatNumber(activePage)}`
          : `Class Notepad, Page ${formatNumber(activePage)}`
      }
      style={containerStyle}
      className={`${containerClasses} ${isResizing ? 'select-none' : ''}`}
    >
      {/* Screen Reader Live Region */}
      <div role="status" aria-live="polite" aria-atomic="true" className="sr-only">
        {liveStatus.seq > 0 ? liveStatus.text : ''}
      </div>

      {/* DESKTOP LEFT-EDGE DRAG RESIZE HANDLE */}
      {!prefs.fullPage && (
        <div
          role="separator"
          tabIndex={0}
          aria-orientation="vertical"
          aria-label={
            lang === 'bn'
              ? 'নোটপ্যাডের প্রস্থ পরিবর্তন করতে টেনে নিন বা তীর চাবি চাপুন'
              : 'Drag or press arrow keys to resize notepad width'
          }
          aria-valuemin={MIN_DESKTOP_WIDTH}
          aria-valuemax={MAX_DESKTOP_WIDTH}
          aria-valuenow={currentDesktopW}
          onPointerDown={handleDesktopResizeStart}
          onDoubleClick={() => {
            const half = clamp(Math.round(window.innerWidth * 0.5), MIN_DESKTOP_WIDTH, MAX_DESKTOP_WIDTH);
            updatePrefs({ desktopWidthPx: half });
            announce(lang === 'bn' ? '৫০/৫০ স্প্লিট ভিউ' : 'Snapped to 50/50 split');
          }}
          onKeyDown={(e) => {
            if (e.key === 'ArrowLeft') {
              e.preventDefault();
              e.stopPropagation();
              updatePrefs({
                desktopWidthPx: clamp(prefs.desktopWidthPx + 28, MIN_DESKTOP_WIDTH, MAX_DESKTOP_WIDTH),
              });
            } else if (e.key === 'ArrowRight') {
              e.preventDefault();
              e.stopPropagation();
              updatePrefs({
                desktopWidthPx: clamp(prefs.desktopWidthPx - 28, MIN_DESKTOP_WIDTH, MAX_DESKTOP_WIDTH),
              });
            }
          }}
          title={
            lang === 'bn'
              ? 'টেনে প্রস্থ পরিবর্তন করুন (ডাবল ক্লিকে ৫০/৫০)'
              : 'Drag to resize (double-click for 50/50 split)'
          }
          className={`hidden md:flex group absolute top-0 bottom-0 -left-1.5 w-3 z-30 cursor-col-resize items-center justify-center touch-none ${FOCUS_RING}`}
        >
          <div
            className={`w-1 h-12 rounded-full transition-all duration-150 ${
              isResizing
                ? 'h-24 bg-[var(--brand)] opacity-100'
                : 'bg-black/15 dark:bg-white/20 group-hover:h-20 group-hover:bg-[var(--brand)]'
            }`}
          />
        </div>
      )}

      {/* MOBILE TOP DRAG RESIZE GRABBER */}
      {!prefs.fullPage && (
        <div
          role="separator"
          aria-orientation="horizontal"
          aria-label={lang === 'bn' ? 'উপরে বা নিচে টেনে উচ্চতা বদলান' : 'Drag up or down to resize notepad height'}
          onPointerDown={handleMobileResizeStart}
          onDoubleClick={() => {
            const nextH = prefs.mobileHeightDvh > 70 ? 52 : 86;
            updatePrefs({ mobileHeightDvh: nextH });
          }}
          className={`flex md:hidden w-full h-5 shrink-0 cursor-row-resize items-center justify-center touch-none border-b ${palette.border}`}
        >
          <div
            className={`w-11 h-1.5 rounded-full transition-colors ${
              isResizing ? 'bg-[var(--brand)]' : 'bg-black/20 dark:bg-white/25'
            }`}
          />
        </div>
      )}

      {/* EDITORIAL TOP HEADER BAR */}
      <div className={`px-3 py-2 border-b flex items-center justify-between gap-2 shrink-0 ${palette.border}`}>
        <div className="flex items-center gap-2 min-w-0">
          <div className="flex items-center gap-1.5 min-w-0">
            <BookOpen aria-hidden="true" className="w-4 h-4 text-[var(--brand)] shrink-0" />
            <h2 className="text-xs sm:text-sm font-display font-bold truncate whitespace-nowrap">
              {prefs.fullPage && bookTitle
                ? bookTitle
                : lang === 'bn'
                  ? 'ক্লাস নোটপ্যাড'
                  : 'Class Notepad'}
            </h2>
          </div>

          {/* Unlimited Page Stepper + Sync Toggle + Fresh Page */}
          <div
            role="group"
            aria-label={lang === 'bn' ? 'নোটবুক পৃষ্ঠা নেভিগেশন' : 'Notebook page navigation'}
            className={`inline-flex items-center rounded-lg p-0.5 text-xs font-mono tabular-nums shrink-0 ${railBg}`}
          >
            <button
              type="button"
              disabled={activePage <= 1}
              onClick={() => stepNotebookPage(-1)}
              aria-label={lang === 'bn' ? 'আগের পৃষ্ঠা ([)' : 'Previous page ([)'}
              className={`w-7 h-7 rounded-md inline-flex items-center justify-center disabled:opacity-35 cursor-pointer ${palette.hoverBg} ${FOCUS_RING}`}
            >
              <ChevronLeft className="w-3.5 h-3.5" />
            </button>
            <button
              type="button"
              onClick={() => {
                const next = !followBookPage;
                const applySync = () => {
                  setFollowBookPage(next);
                  if (next) {
                    const target = Math.max(1, currentPage);
                    setStreamPages((prev) => (prev.includes(target) ? prev : [target]));
                    scrollToSheet(target, 'smooth');
                  }
                  announce(
                    next
                      ? lang === 'bn'
                        ? 'বইয়ের পৃষ্ঠার সাথে সিঙ্ক চালু'
                        : 'Synced to book page'
                      : lang === 'bn'
                        ? 'স্বাধীন নোটবুক পৃষ্ঠা'
                        : 'Independent notebook page'
                  );
                };
                if (next && hasDirtyCards && sheetPage !== currentPage) {
                  requestDiscardAction(() => {
                    setDirtyCardIds({});
                    applySync();
                  });
                  return;
                }
                applySync();
              }}
              aria-pressed={followBookPage}
              title={
                followBookPage
                  ? lang === 'bn'
                    ? 'বইয়ের পৃষ্ঠার সাথে যুক্ত'
                    : 'Synced to book page'
                  : lang === 'bn'
                    ? 'স্বাধীন পৃষ্ঠা (সিঙ্ক করতে ক্লিক করুন)'
                    : 'Independent page (click to sync)'
              }
              className={`px-2 h-7 rounded-md font-semibold inline-flex items-center gap-1 whitespace-nowrap cursor-pointer ${
                followBookPage ? 'text-[var(--brand)]' : palette.muted
              } ${palette.hoverBg} ${FOCUS_RING}`}
            >
              {followBookPage ? (
                <Link2 aria-hidden="true" className="w-3 h-3 shrink-0" />
              ) : (
                <Unlink2 aria-hidden="true" className="w-3 h-3 shrink-0" />
              )}
              <span>
                {lang === 'bn' ? `পৃ. ${formatNumber(activePage)}` : `P.${formatNumber(activePage)}`}
              </span>
            </button>
            <button
              type="button"
              onClick={() => stepNotebookPage(1)}
              aria-label={lang === 'bn' ? 'পরের পৃষ্ঠা (])' : 'Next page (])'}
              title={lang === 'bn' ? 'পরের পৃষ্ঠা (অসীম)' : 'Next page (unlimited)'}
              className={`w-7 h-7 rounded-md inline-flex items-center justify-center cursor-pointer ${palette.hoverBg} ${FOCUS_RING}`}
            >
              <ChevronRight className="w-3.5 h-3.5" />
            </button>
            <button
              type="button"
              onClick={() => openFreshPage(activePage)}
              aria-label={
                lang === 'bn'
                  ? `নতুন খালি পৃষ্ঠা খুলুন (পৃ. ${formatNumber(nextFreshPage)})`
                  : `Open fresh page (P.${formatNumber(nextFreshPage)})`
              }
              title={
                lang === 'bn'
                  ? `নতুন খালি পৃষ্ঠা (পৃ. ${formatNumber(nextFreshPage)})`
                  : `Open fresh page (P.${formatNumber(nextFreshPage)})`
              }
              className={`w-7 h-7 rounded-md inline-flex items-center justify-center text-[var(--brand)] cursor-pointer ${palette.hoverBg} ${FOCUS_RING}`}
            >
              <Plus className="w-3.5 h-3.5 stroke-[2.5]" />
            </button>
          </div>
        </div>

        {/* Right Header Controls */}
        <div className="flex items-center gap-0.5 shrink-0">
          <button
            type="button"
            disabled={!canUndo}
            onClick={() => {
              onUndo();
              announce(lang === 'bn' ? 'পূর্বাবস্থায় ফেরানো হয়েছে' : 'Undid');
            }}
            aria-label={lang === 'bn' ? 'পূর্বাবস্থায় (Ctrl+Z)' : 'Undo (Ctrl+Z)'}
            title={lang === 'bn' ? 'পূর্বাবস্থায় (Ctrl+Z)' : 'Undo (Ctrl+Z)'}
            className={`w-8 h-8 rounded-lg inline-flex items-center justify-center disabled:opacity-30 cursor-pointer ${palette.hoverBg} ${FOCUS_RING}`}
          >
            <Undo2 className="w-4 h-4" />
          </button>
          <button
            type="button"
            disabled={!canRedo}
            onClick={() => {
              onRedo();
              announce(lang === 'bn' ? 'পুনরায় করা হয়েছে' : 'Redid');
            }}
            aria-label={lang === 'bn' ? 'পুনরায় (Ctrl+Y)' : 'Redo (Ctrl+Y)'}
            title={lang === 'bn' ? 'পুনরায় (Ctrl+Y)' : 'Redo (Ctrl+Y)'}
            className={`w-8 h-8 rounded-lg inline-flex items-center justify-center disabled:opacity-30 cursor-pointer ${palette.hoverBg} ${FOCUS_RING}`}
          >
            <Redo2 className="w-4 h-4" />
          </button>

          {/* Export Popover Trigger */}
          <button
            type="button"
            onClick={() => setActivePopover((cur) => (cur === 'export' ? 'none' : 'export'))}
            aria-pressed={activePopover === 'export'}
            aria-label={lang === 'bn' ? 'এক্সপোর্ট ও কপি' : 'Export and copy notes'}
            title={lang === 'bn' ? 'এক্সপোর্ট (PNG / Markdown)' : 'Export (PNG / Markdown)'}
            className={`w-8 h-8 rounded-lg inline-flex items-center justify-center cursor-pointer ${
              activePopover === 'export' ? 'bg-[var(--brand)] text-[var(--brand-ink)]' : palette.hoverBg
            } ${FOCUS_RING}`}
          >
            <Download className="w-4 h-4" />
          </button>

          {/* Paper, Theme & Accessibility Trigger */}
          <button
            type="button"
            onClick={() => setActivePopover((cur) => (cur === 'paper' ? 'none' : 'paper'))}
            aria-pressed={activePopover === 'paper'}
            aria-label={lang === 'bn' ? 'কাগজ ও সহজলভ্যতা সেটিংস' : 'Paper style and accessibility settings'}
            title={lang === 'bn' ? 'কাগজ, রঙ ও সহজলভ্যতা' : 'Paper, tint & accessibility'}
            className={`w-8 h-8 rounded-lg inline-flex items-center justify-center cursor-pointer ${
              activePopover === 'paper'
                ? 'bg-[var(--brand)] text-[var(--brand-ink)]'
                : prefs.highContrast || prefs.stylusOnly
                  ? `text-[var(--brand)] ${palette.hoverBg}`
                  : palette.hoverBg
            } ${FOCUS_RING}`}
          >
            <SlidersHorizontal className="w-4 h-4" />
          </button>

          {/* Full-Page Workspace Toggle */}
          <button
            type="button"
            onClick={() => {
              const nextFull = !prefs.fullPage;
              updatePrefs({ fullPage: nextFull });
              announce(
                nextFull
                  ? lang === 'bn'
                    ? 'পূর্ণ পৃষ্ঠা নোটপ্যাড চালু'
                    : 'Full-page notepad mode'
                  : lang === 'bn'
                    ? 'স্প্লিট ভিউতে ফিরে আসা হয়েছে'
                    : 'Split-screen view'
              );
            }}
            aria-pressed={prefs.fullPage}
            aria-label={
              prefs.fullPage
                ? lang === 'bn'
                  ? 'স্প্লিট ভিউতে ফিরুন (X)'
                  : 'Exit full page (X)'
                : lang === 'bn'
                  ? 'পূর্ণ পৃষ্ঠায় খুলুন (X)'
                  : 'Open full page (X)'
            }
            title={
              prefs.fullPage
                ? lang === 'bn'
                  ? 'স্প্লিট ভিউ (X)'
                  : 'Split view (X)'
                : lang === 'bn'
                  ? 'পূর্ণ পৃষ্ঠা (X)'
                  : 'Full page (X)'
            }
            className={`h-8 px-2 rounded-lg inline-flex items-center gap-1 text-xs font-medium cursor-pointer whitespace-nowrap ${
              prefs.fullPage ? 'bg-[var(--brand)] text-[var(--brand-ink)]' : palette.hoverBg
            } ${FOCUS_RING}`}
          >
            {prefs.fullPage ? <Minimize2 className="w-3.5 h-3.5" /> : <Maximize2 className="w-3.5 h-3.5" />}
            {prefs.fullPage && (
              <span className="hidden sm:inline">{lang === 'bn' ? 'স্প্লিট ভিউ' : 'Split View'}</span>
            )}
          </button>

          <button
            type="button"
            onClick={requestCloseSheet}
            aria-label={lang === 'bn' ? 'নোটপ্যাড বন্ধ করুন (Esc)' : 'Close notepad (Esc)'}
            title={lang === 'bn' ? 'বন্ধ করুন (Esc)' : 'Close (Esc)'}
            className={`w-8 h-8 rounded-lg inline-flex items-center justify-center cursor-pointer ${palette.hoverBg} ${FOCUS_RING}`}
          >
            <X className="w-4 h-4" />
          </button>
        </div>
      </div>

      {/* VIEW MODE & PAGE META SUB-BAR (Canvas | Notes | All Pages + Quick Add + Clear) */}
      <div className={`px-3 py-1.5 border-b flex items-center justify-between gap-2 shrink-0 overflow-x-auto no-scrollbar ${palette.border}`}>
        <div
          role="tablist"
          aria-label={lang === 'bn' ? 'নোটপ্যাড ভিউ' : 'Notepad views'}
          className={`inline-flex items-center gap-0.5 p-0.5 rounded-lg shrink-0 ${railBg}`}
        >
          {(
            [
              { id: 'canvas', labelEn: 'Canvas', labelBn: 'ক্যানভাস', Icon: PenLine },
              {
                id: 'notes',
                labelEn: `Notes${textNotes.length ? ` (${textNotes.length})` : ''}`,
                labelBn: `নোট${textNotes.length ? ` (${formatNumber(textNotes.length)})` : ''}`,
                Icon: List,
              },
              {
                id: 'all',
                labelEn: `All Pages${totalAnnotatedPagesCount ? ` (${totalAnnotatedPagesCount})` : ''}`,
                labelBn: `সব পৃষ্ঠা${totalAnnotatedPagesCount ? ` (${formatNumber(totalAnnotatedPagesCount)})` : ''}`,
                Icon: Search,
              },
            ] as const
          ).map(({ id, labelEn, labelBn, Icon }) => {
            const active = prefs.viewMode === id;
            return (
              <button
                key={id}
                role="tab"
                type="button"
                aria-selected={active}
                onClick={() => requestSwitchViewMode(id)}
                className={`h-8 px-2.5 rounded-md inline-flex items-center gap-1.5 text-xs font-medium whitespace-nowrap shrink-0 cursor-pointer transition-colors motion-reduce:transition-none ${
                  active ? activeSeg : `${palette.muted} ${palette.hoverBg}`
                } ${FOCUS_RING}`}
              >
                <Icon className="w-3.5 h-3.5 shrink-0" />
                <span>{lang === 'bn' ? labelBn : labelEn}</span>
              </button>
            );
          })}
        </div>

        <div className="inline-flex items-center gap-1.5 shrink-0">
          {exportFeedback && (
            <span className="text-[11px] font-medium text-[var(--ok)] whitespace-nowrap">
              {exportFeedback}
            </span>
          )}
          <button
            type="button"
            onClick={() => setActivePopover((cur) => (cur === 'shortcuts' ? 'none' : 'shortcuts'))}
            aria-pressed={activePopover === 'shortcuts'}
            aria-label={lang === 'bn' ? 'কীবোর্ড শর্টকাট (?)' : 'Keyboard shortcuts (?)'}
            title={lang === 'bn' ? 'শর্টকাট (?)' : 'Shortcuts (?)'}
            className={`w-8 h-8 rounded-lg inline-flex items-center justify-center cursor-pointer ${
              activePopover === 'shortcuts' ? 'bg-[var(--brand)] text-[var(--brand-ink)]' : `${palette.muted} ${palette.hoverBg}`
            } ${FOCUS_RING}`}
          >
            <Keyboard className="w-3.5 h-3.5" />
          </button>
          {pageMarks.length > 0 && prefs.viewMode !== 'all' && (
            <button
              type="button"
              onClick={() => setConfirmClearOpen((v) => !v)}
              aria-expanded={confirmClearOpen}
              aria-label={lang === 'bn' ? 'এই পৃষ্ঠা মুছুন' : 'Clear this page'}
              title={lang === 'bn' ? 'এই পৃষ্ঠা মুছুন' : 'Clear page'}
              className={`w-8 h-8 rounded-lg inline-flex items-center justify-center text-[var(--danger)] hover:bg-[var(--danger-bg)] cursor-pointer ${FOCUS_RING}`}
            >
              <Trash2 className="w-3.5 h-3.5" />
            </button>
          )}
        </div>
      </div>

      {/* CONTEXTUAL DRAWER: Safe Two-Step Clear Page Confirmation */}
      {confirmClearOpen && (
        <div
          role="alertdialog"
          aria-label={lang === 'bn' ? 'পৃষ্ঠা মুছে ফেলার নিশ্চিতকরণ' : 'Confirm clearing notebook page'}
          className={`px-3 py-2.5 border-b flex flex-wrap items-center justify-between gap-2 bg-[var(--danger-bg)] shrink-0 ${palette.border}`}
        >
          <p className="text-xs font-medium text-[var(--danger)]">
            {lang === 'bn'
              ? `পৃষ্ঠা ${formatNumber(activePage)}-এর সব ${formatNumber(pageMarks.length)}টি নোট ও দাগ মুছে ফেলবেন?`
              : `Clear all ${formatNumber(pageMarks.length)} items on Page ${formatNumber(activePage)}?`}
          </p>
          <div className="inline-flex items-center gap-1.5 shrink-0">
            <button
              ref={cancelClearBtnRef}
              type="button"
              onClick={() => setConfirmClearOpen(false)}
              className={`h-8 px-3 rounded-lg border text-xs font-medium whitespace-nowrap cursor-pointer ${palette.panelBg} ${palette.border} ${palette.hoverBg} ${FOCUS_RING}`}
            >
              {lang === 'bn' ? 'বাতিল' : 'Cancel'}
            </button>
            <button
              type="button"
              onClick={handleConfirmClear}
              className={`h-8 px-3 rounded-lg bg-[var(--danger)] text-white text-xs font-semibold whitespace-nowrap cursor-pointer ${FOCUS_RING}`}
            >
              {lang === 'bn' ? 'সব মুছুন' : 'Clear page'}
            </button>
          </div>
        </div>
      )}

      {/* CONTEXTUAL DRAWER: Export & Copy Menu */}
      {activePopover === 'export' && (
        <section
          aria-label={lang === 'bn' ? 'এক্সপোর্ট অপশন' : 'Export options'}
          className={`px-3 py-2.5 border-b shrink-0 flex flex-wrap items-center gap-2 ${palette.border} ${
            palette.isDark ? 'bg-white/[0.03]' : 'bg-black/[0.02]'
          }`}
        >
          <button
            type="button"
            onClick={handleExportPng}
            className={`h-9 px-3 rounded-lg border inline-flex items-center gap-1.5 text-xs font-medium whitespace-nowrap cursor-pointer ${palette.panelBg} ${palette.border} ${palette.hoverBg} ${FOCUS_RING}`}
          >
            <FileImage className="w-3.5 h-3.5 text-[var(--brand)]" />
            <span>{lang === 'bn' ? 'পৃষ্ঠার ছবি (PNG)' : 'Download Page PNG'}</span>
          </button>
          <button
            type="button"
            onClick={() => handleExportMarkdown(false)}
            className={`h-9 px-3 rounded-lg border inline-flex items-center gap-1.5 text-xs font-medium whitespace-nowrap cursor-pointer ${palette.panelBg} ${palette.border} ${palette.hoverBg} ${FOCUS_RING}`}
          >
            <FileText className="w-3.5 h-3.5 text-[var(--brand)]" />
            <span>{lang === 'bn' ? 'এই পৃষ্ঠা (.md)' : 'Page Notes (.md)'}</span>
          </button>
          <button
            type="button"
            disabled={totalAnnotatedPagesCount === 0}
            onClick={() => handleExportMarkdown(true)}
            className={`h-9 px-3 rounded-lg border inline-flex items-center gap-1.5 text-xs font-medium whitespace-nowrap disabled:opacity-40 cursor-pointer ${palette.panelBg} ${palette.border} ${palette.hoverBg} ${FOCUS_RING}`}
          >
            <Download className="w-3.5 h-3.5 text-[var(--brand)]" />
            <span>{lang === 'bn' ? 'সম্পূর্ণ বইয়ের নোট (.md)' : 'Full Book Study Guide (.md)'}</span>
          </button>
          <button
            type="button"
            onClick={handleCopyPageNotes}
            className={`h-9 px-3 rounded-lg border inline-flex items-center gap-1.5 text-xs font-medium whitespace-nowrap cursor-pointer ${palette.panelBg} ${palette.border} ${palette.hoverBg} ${FOCUS_RING}`}
          >
            <Copy className="w-3.5 h-3.5" />
            <span>{lang === 'bn' ? 'কপি করুন' : 'Copy text'}</span>
          </button>
        </section>
      )}

      {/* CONTEXTUAL DRAWER: Paper Layout, Paper Tint & Accessibility Studio */}
      {activePopover === 'paper' && (
        <section
          aria-label={lang === 'bn' ? 'কাগজ ও সহজলভ্যতা সেটিংস' : 'Paper and accessibility settings'}
          className={`px-3 py-3 border-b space-y-3 shrink-0 ${palette.border} ${
            palette.isDark ? 'bg-white/[0.03]' : 'bg-black/[0.02]'
          }`}
        >
          {/* Paper Ruling Layout */}
          <div className="space-y-1.5">
            <span className="text-xs font-semibold block">
              {lang === 'bn' ? 'কাগজের ধরন' : 'Paper template'}
            </span>
            <div className="flex flex-wrap items-center gap-1.5">
              {paperOptions.map(({ id, labelEn, labelBn, Icon }) => {
                const active = paperStyle === id;
                return (
                  <button
                    key={id}
                    type="button"
                    onClick={() => {
                      onChangePaperStyle(id);
                      announce(`${lang === 'bn' ? labelBn : labelEn}`);
                    }}
                    aria-pressed={active}
                    className={`h-8 px-2.5 rounded-lg border inline-flex items-center gap-1.5 text-xs font-medium whitespace-nowrap cursor-pointer ${
                      active
                        ? 'border-[var(--brand)] bg-[var(--brand)]/12 text-[var(--brand)]'
                        : `${palette.panelBg} ${palette.border} ${palette.hoverBg}`
                    } ${FOCUS_RING}`}
                  >
                    <Icon className="w-3.5 h-3.5" />
                    <span>{lang === 'bn' ? labelBn : labelEn}</span>
                  </button>
                );
              })}
            </div>
          </div>

          {/* Independent Paper Tint */}
          <div className="space-y-1.5">
            <span className="text-xs font-semibold block">
              {lang === 'bn' ? 'কাগজের রঙ' : 'Paper surface'}
            </span>
            <div className="flex flex-wrap items-center gap-1.5">
              {(
                [
                  { id: 'auto' as NotebookPaperTint, labelEn: 'Auto', labelBn: 'অটো', swatch: null },
                  ...Object.values(NOTEBOOK_PAPER_TINTS).map((t) => ({
                    id: t.id,
                    labelEn: t.labelEn,
                    labelBn: t.labelBn,
                    swatch: t.bgHex,
                  })),
                ] as Array<{ id: NotebookPaperTint; labelEn: string; labelBn: string; swatch: string | null }>
              ).map((item) => {
                const active = prefs.paperTint === item.id;
                return (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => updatePrefs({ paperTint: item.id })}
                    aria-pressed={active}
                    className={`h-8 px-2.5 rounded-lg border inline-flex items-center gap-1.5 text-xs font-medium whitespace-nowrap cursor-pointer ${
                      active
                        ? 'border-[var(--brand)] bg-[var(--brand)]/12 text-[var(--brand)]'
                        : `${palette.panelBg} ${palette.border} ${palette.hoverBg}`
                    } ${FOCUS_RING}`}
                  >
                    {item.swatch && (
                      <span
                        aria-hidden="true"
                        className="w-3.5 h-3.5 rounded-full border border-black/20 shrink-0"
                        style={{ backgroundColor: item.swatch }}
                      />
                    )}
                    <span>{lang === 'bn' ? item.labelBn : item.labelEn}</span>
                  </button>
                );
              })}
            </div>
          </div>

          {/* Note Font Size Stepper */}
          <div className="flex flex-wrap items-center justify-between gap-2">
            <span className="text-xs font-semibold">
              {lang === 'bn' ? 'নোটের ফন্ট সাইজ' : 'Note text size'}
              <span className={`ml-1.5 font-mono tabular-nums font-normal ${palette.muted}`}>
                {prefs.noteFontSize}px
              </span>
            </span>
            <div className={`inline-flex items-center gap-0.5 p-0.5 rounded-lg ${railBg}`}>
              {FONT_SIZE_STEPS.map((step) => {
                const active = prefs.noteFontSize === step.size;
                return (
                  <button
                    key={step.size}
                    type="button"
                    onClick={() => updatePrefs({ noteFontSize: step.size })}
                    aria-pressed={active}
                    className={`h-8 min-w-8 px-2 rounded-md text-xs font-semibold whitespace-nowrap cursor-pointer ${
                      active ? activeSeg : `${palette.muted} ${palette.hoverBg}`
                    } ${FOCUS_RING}`}
                  >
                    {lang === 'bn' ? step.labelBn : step.labelEn}
                  </button>
                );
              })}
            </div>
          </div>

          {/* Smart Shapes, High Contrast, Stylus-Only Switches */}
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
            <button
              type="button"
              role="switch"
              aria-checked={prefs.smartShapes}
              onClick={() => updatePrefs({ smartShapes: !prefs.smartShapes })}
              className={`h-9 px-2.5 rounded-lg border flex items-center justify-between gap-1.5 text-xs font-medium cursor-pointer ${
                prefs.smartShapes
                  ? 'border-[var(--brand)] bg-[var(--brand)]/12 text-[var(--brand)]'
                  : `${palette.panelBg} ${palette.border} ${palette.hoverBg}`
              } ${FOCUS_RING}`}
            >
              <span className="inline-flex items-center gap-1.5 truncate">
                <Sparkles className="w-3.5 h-3.5 shrink-0" />
                <span className="truncate">{lang === 'bn' ? 'অটো আকার' : 'Hold-to-shape'}</span>
              </span>
              <span className="font-mono text-[11px] font-semibold">
                {prefs.smartShapes ? (lang === 'bn' ? 'চালু' : 'On') : lang === 'bn' ? 'বন্ধ' : 'Off'}
              </span>
            </button>

            <button
              type="button"
              role="switch"
              aria-checked={prefs.highContrast}
              onClick={() => updatePrefs({ highContrast: !prefs.highContrast })}
              className={`h-9 px-2.5 rounded-lg border flex items-center justify-between gap-1.5 text-xs font-medium cursor-pointer ${
                prefs.highContrast
                  ? 'border-[var(--brand)] bg-[var(--brand)]/12 text-[var(--brand)]'
                  : `${palette.panelBg} ${palette.border} ${palette.hoverBg}`
              } ${FOCUS_RING}`}
            >
              <span className="inline-flex items-center gap-1.5 truncate">
                <Contrast className="w-3.5 h-3.5 shrink-0" />
                <span className="truncate">{lang === 'bn' ? 'উচ্চ কনট্রাস্ট' : 'High contrast'}</span>
              </span>
              <span className="font-mono text-[11px] font-semibold">
                {prefs.highContrast ? (lang === 'bn' ? 'চালু' : 'On') : lang === 'bn' ? 'বন্ধ' : 'Off'}
              </span>
            </button>

            <button
              type="button"
              role="switch"
              aria-checked={prefs.stylusOnly}
              onClick={() => {
                updatePrefs({ stylusOnly: !prefs.stylusOnly });
                setPalmIgnoredHint(false);
              }}
              className={`h-9 px-2.5 rounded-lg border flex items-center justify-between gap-1.5 text-xs font-medium cursor-pointer ${
                prefs.stylusOnly
                  ? 'border-[var(--brand)] bg-[var(--brand)]/12 text-[var(--brand)]'
                  : `${palette.panelBg} ${palette.border} ${palette.hoverBg}`
              } ${FOCUS_RING}`}
            >
              <span className="inline-flex items-center gap-1.5 truncate">
                <Hand className="w-3.5 h-3.5 shrink-0" />
                <span className="truncate">{lang === 'bn' ? 'শুধু স্টাইলাস' : 'Stylus only'}</span>
              </span>
              <span className="font-mono text-[11px] font-semibold">
                {prefs.stylusOnly ? (lang === 'bn' ? 'চালু' : 'On') : lang === 'bn' ? 'বন্ধ' : 'Off'}
              </span>
            </button>
          </div>
        </section>
      )}

      {/* CONTEXTUAL DRAWER: Keyboard Shortcuts Reference */}
      {activePopover === 'shortcuts' && (
        <section
          aria-label={lang === 'bn' ? 'কীবোর্ড শর্টকাট' : 'Keyboard shortcuts'}
          className={`px-3 py-2.5 border-b text-xs shrink-0 ${palette.border} ${
            palette.isDark ? 'bg-white/[0.03]' : 'bg-black/[0.02]'
          }`}
        >
          <div className="flex items-center justify-between mb-1.5">
            <span className="font-semibold">
              {lang === 'bn' ? 'নোটপ্যাড শর্টকাট' : 'Notepad keyboard shortcuts'}
            </span>
            <button
              type="button"
              onClick={() => setActivePopover('none')}
              aria-label={lang === 'bn' ? 'বন্ধ করুন' : 'Close'}
              className={`w-7 h-7 rounded-md inline-flex items-center justify-center cursor-pointer ${palette.hoverBg} ${FOCUS_RING}`}
            >
              <X className="w-3.5 h-3.5" />
            </button>
          </div>
          <div className="grid grid-cols-2 gap-x-3 gap-y-1 text-[11px]">
            {[
              ['V / P / F / M', lang === 'bn' ? 'সিলেক্ট / কলম / ঝর্ণা / মার্কার' : 'Select / Pen / Fountain / Marker'],
              ['G / E / R', lang === 'bn' ? 'আকার / ইরেজার / লেজার' : 'Shapes / Eraser / Laser'],
              ['N', lang === 'bn' ? 'নতুন নোট / সূত্র' : 'New note or formula'],
              ['L', lang === 'bn' ? 'ক্যানভাস / নোট / সব পৃষ্ঠা' : 'Cycle Canvas / Notes / All'],
              ['X', lang === 'bn' ? 'পূর্ণ পৃষ্ঠা চালু/বন্ধ' : 'Toggle Full Page'],
              ['[ / ]', lang === 'bn' ? 'আগের / পরের পৃষ্ঠা' : 'Previous / Next page'],
              ['S', lang === 'bn' ? 'শুধু স্টাইলাস মোড' : 'Stylus-only palm rejection'],
              ['Ctrl+Z / Y', lang === 'bn' ? 'পূর্বাবস্থা / পুনরায়' : 'Undo / Redo'],
            ].map(([keys, desc]) => (
              <div key={keys} className="flex items-center justify-between gap-2 py-0.5">
                <span className={`truncate ${palette.muted}`}>{desc}</span>
                <kbd className={`px-1.5 py-0.5 rounded border font-mono text-[10px] shrink-0 ${palette.border}`}>
                  {keys}
                </kbd>
              </div>
            ))}
          </div>
        </section>
      )}

      {/* RICH MULTI-LINE NOTE & FORMULA COMPOSER */}
      {noteComposerOpen && (
        <form
          onSubmit={handleAddTypedNote}
          className={`px-3 py-2.5 border-b space-y-2 shrink-0 ${palette.border} ${
            palette.isDark ? 'bg-white/[0.03]' : 'bg-black/[0.02]'
          }`}
        >
          {/* Templates & Card Type Row */}
          <div className="flex flex-wrap items-center justify-between gap-1.5">
            <div className="flex items-center gap-1 overflow-x-auto no-scrollbar">
              {STUDY_TEMPLATES.map((tpl) => (
                <button
                  key={tpl.id}
                  type="button"
                  onClick={() => {
                    setNoteDraft(lang === 'bn' ? tpl.contentBn : tpl.contentEn);
                    setNoteDraftKind(tpl.kind);
                    noteTextareaRef.current?.focus();
                  }}
                  className={`h-7 px-2 rounded-md border text-[11px] font-medium whitespace-nowrap cursor-pointer ${palette.panelBg} ${palette.border} ${palette.hoverBg} ${FOCUS_RING}`}
                >
                  {lang === 'bn' ? tpl.labelBn : tpl.labelEn}
                </button>
              ))}
            </div>
            <button
              type="button"
              onClick={() => setNoteDraftKind((k) => (k === 'sticky' ? 'text' : 'sticky'))}
              aria-pressed={noteDraftKind === 'sticky'}
              className={`h-7 px-2 rounded-md border inline-flex items-center gap-1 text-[11px] font-medium whitespace-nowrap cursor-pointer ${
                noteDraftKind === 'sticky'
                  ? 'border-[var(--brand)] bg-[var(--brand)]/12 text-[var(--brand)]'
                  : `${palette.panelBg} ${palette.border} ${palette.hoverBg}`
              } ${FOCUS_RING}`}
            >
              <Sparkles className="w-3 h-3" />
              <span>{lang === 'bn' ? 'হাইলাইট কার্ড' : 'Key card'}</span>
            </button>
          </div>

          <textarea
            ref={noteTextareaRef}
            value={noteDraft}
            onChange={(e) => setNoteDraft(e.target.value)}
            onKeyDown={(e) => {
              if ((e.metaKey || e.ctrlKey) && e.key === 'Enter') {
                e.preventDefault();
                handleAddTypedNote(e);
              }
            }}
            rows={3}
            maxLength={1000}
            aria-label={lang === 'bn' ? 'নোট বা সূত্র লিখুন' : 'Write a note, formula, or checklist'}
            placeholder={
              isDictating
                ? lang === 'bn'
                  ? 'শুনছি... এখন বলুন'
                  : 'Listening... speak now'
                : lang === 'bn'
                  ? 'সূত্র, ব্যাখ্যা, প্রশ্ন-উত্তর বা চেকলিস্ট (- [ ] আইটেম) লিখুন... (Ctrl+Enter দিয়ে যোগ)'
                  : 'Write notes, formulas, or checklists (- [ ] item)... (Ctrl+Enter to add)'
            }
            className={`w-full rounded-lg border px-3 py-2 bg-transparent text-xs sm:text-sm leading-relaxed resize-y min-h-[72px] ${palette.border} ${FOCUS_RING}`}
          />

          {/* Classroom Math & Science Symbol Strip */}
          <div className="flex items-center gap-1 overflow-x-auto no-scrollbar">
            {MATH_SYMBOLS.map((sym) => (
              <button
                key={sym}
                type="button"
                onClick={() => insertComposerSymbol(sym)}
                aria-label={`Insert ${sym}`}
                className={`h-7 min-w-7 px-1.5 rounded-md border text-xs font-mono cursor-pointer shrink-0 ${palette.panelBg} ${palette.border} ${palette.hoverBg} ${FOCUS_RING}`}
              >
                {sym}
              </button>
            ))}
          </div>

          {/* Voice Dictation & Submit Actions */}
          <div className="flex items-center justify-between gap-2">
            <button
              type="button"
              onClick={toggleDictation}
              disabled={!canDictate}
              aria-pressed={isDictating}
              className={`h-9 px-3 rounded-lg border inline-flex items-center gap-1.5 text-xs font-medium whitespace-nowrap disabled:opacity-40 cursor-pointer ${
                isDictating
                  ? 'border-[var(--danger)] bg-[var(--danger-bg)] text-[var(--danger)]'
                  : `${palette.panelBg} ${palette.border} ${palette.hoverBg}`
              } ${FOCUS_RING}`}
            >
              {isDictating ? <MicOff className="w-4 h-4" /> : <Mic className="w-4 h-4" />}
              <span>
                {isDictating
                  ? lang === 'bn'
                    ? 'শোনা বন্ধ করুন'
                    : 'Stop listening'
                  : lang === 'bn'
                    ? 'ভয়েস দিয়ে লিখুন'
                    : 'Voice dictate'}
              </span>
            </button>

            <div className="inline-flex items-center gap-1.5">
              <button
                type="button"
                onClick={requestCloseComposer}
                className={`h-9 px-3 rounded-lg border text-xs font-medium cursor-pointer ${palette.panelBg} ${palette.border} ${palette.hoverBg} ${FOCUS_RING}`}
              >
                {lang === 'bn' ? 'বাতিল' : 'Cancel'}
              </button>
              <button
                type="submit"
                disabled={!noteDraft.trim()}
                className={`h-9 px-4 rounded-lg bg-[var(--brand)] text-[var(--brand-ink)] text-xs font-semibold disabled:opacity-40 cursor-pointer ${FOCUS_RING}`}
              >
                {lang === 'bn' ? 'নোট যোগ করুন' : 'Add note'}
              </button>
            </div>
          </div>

          {dictationError && (
            <p role="alert" className="text-[11px] text-[var(--danger)]">
              {dictationError}
            </p>
          )}
        </form>
      )}

      {/* Subtle Stylus-Only Palm Rejection Indicator */}
      {prefs.stylusOnly && prefs.viewMode === 'canvas' && (
        <div
          className={`px-3 py-1.5 border-b flex items-center justify-between gap-2 text-[11px] shrink-0 ${palette.border} ${
            palmIgnoredHint ? 'bg-[var(--brand)]/12 text-[var(--brand)] font-medium' : palette.muted
          }`}
        >
          <span className="truncate">
            {palmIgnoredHint
              ? lang === 'bn'
                ? 'আঙুলের স্পর্শ উপেক্ষা হয়েছে — স্টাইলাস বা মাউস ব্যবহার করুন'
                : 'Touch ignored — draw with stylus or mouse'
              : lang === 'bn'
                ? 'শুধু স্টাইলাস মোড চালু (হাতের তালু উপেক্ষা হবে)'
                : 'Stylus-only mode active (palm rejection on)'}
          </span>
          <button
            type="button"
            onClick={() => {
              updatePrefs({ stylusOnly: false });
              setPalmIgnoredHint(false);
            }}
            className={`underline font-semibold whitespace-nowrap shrink-0 cursor-pointer ${FOCUS_RING}`}
          >
            {lang === 'bn' ? 'বন্ধ করুন' : 'Disable'}
          </button>
        </div>
      )}

      {/* ══════════════════════════════════════════════════════════════════════
          MAIN WORKSPACE STAGE (All Pages Index | Page Notes | Interactive Canvas)
         ══════════════════════════════════════════════════════════════════════ */}

      {prefs.viewMode === 'all' ? (
        <div
          role="region"
          aria-label={lang === 'bn' ? 'সব পৃষ্ঠার নোট সূচি' : 'All notebook pages index'}
          className="flex-1 min-h-0 flex flex-col overflow-hidden"
        >
          {/* Cross-Page Live Search Header */}
          <div className={`p-3 border-b shrink-0 ${palette.border}`}>
            <div className="relative flex items-center">
              <Search aria-hidden="true" className={`w-4 h-4 absolute left-3 pointer-events-none ${palette.muted}`} />
              <input
                type="search"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder={
                  lang === 'bn'
                    ? 'বইয়ের সব নোট বা পৃষ্ঠা নম্বর খুঁজুন...'
                    : 'Search all notes across every page...'
                }
                aria-label={lang === 'bn' ? 'নোট খুঁজুন' : 'Search notes across book'}
                className={`w-full h-9 pl-9 pr-3 rounded-lg border bg-transparent text-xs sm:text-sm ${palette.border} ${FOCUS_RING}`}
              />
            </div>
          </div>

          {/* Annotated Pages Directory */}
          <div className="flex-1 min-h-0 overflow-y-auto p-3">
            <div className={prefs.fullPage ? 'max-w-3xl mx-auto space-y-3' : 'space-y-2.5'}>
              {allAnnotatedPages.length === 0 ? (
                <div className="py-12 text-center space-y-2">
                  <p className={`text-xs ${palette.muted}`}>
                    {searchQuery
                      ? lang === 'bn'
                        ? 'কোনো মিল পাওয়া যায়নি'
                        : 'No matching notes found'
                      : lang === 'bn'
                        ? 'এই বইয়ে এখনো কোনো নোট বা দাগ সংরক্ষিত নেই।'
                        : 'No notebook entries in this book yet.'}
                  </p>
                </div>
              ) : (
                allAnnotatedPages.map((entry) => (
                  <div
                    key={entry.pageNum}
                    className={`rounded-xl border p-3 space-y-2 transition-colors ${palette.border} ${
                      entry.pageNum === activePage
                        ? 'ring-1 ring-[var(--brand)] bg-[var(--brand)]/[0.04]'
                        : ''
                    }`}
                  >
                    <div className="flex items-center justify-between gap-2">
                      <div className="flex items-center gap-2 text-xs">
                        <span className="font-mono tabular-nums font-bold">
                          {lang === 'bn'
                            ? `পৃষ্ঠা ${formatNumber(entry.pageNum)}`
                            : `Page ${formatNumber(entry.pageNum)}`}
                        </span>
                        <span aria-hidden="true" className={palette.muted}>·</span>
                        <span className={palette.muted}>
                          {entry.isExtraBlank
                            ? lang === 'bn'
                              ? 'খালি নতুন পৃষ্ঠা'
                              : 'Fresh blank page'
                            : `${formatNumber(entry.totalNotes)} ${lang === 'bn' ? 'নোট' : entry.totalNotes === 1 ? 'note' : 'notes'}${
                                entry.strokes > 0
                                  ? ` · ${formatNumber(entry.strokes)} ${lang === 'bn' ? 'দাগ' : 'sketches'}`
                                  : ''
                              }`}
                        </span>
                      </div>
                      <div className="inline-flex items-center gap-1.5 shrink-0">
                        {entry.isExtraBlank && (
                          <button
                            type="button"
                            onClick={() => removeBlankSheet(entry.pageNum)}
                            aria-label={lang === 'bn' ? 'খালি পৃষ্ঠা সরান' : 'Remove blank page'}
                            className={`h-8 w-8 rounded-lg inline-flex items-center justify-center ${palette.muted} ${palette.hoverBg} cursor-pointer ${FOCUS_RING}`}
                          >
                            <X className="w-3.5 h-3.5" />
                          </button>
                        )}
                        <button
                          type="button"
                          onClick={() => {
                            const canFollow = entry.pageNum <= (numPages || 1);
                            setFollowBookPage(canFollow);
                            setSheetPage(entry.pageNum);
                            setStreamPages([entry.pageNum]);
                            if (canFollow) onGoToPage(entry.pageNum);
                            updatePrefs({ viewMode: 'canvas' });
                            scrollToSheet(entry.pageNum, 'auto');
                          }}
                          className={`h-8 px-2.5 rounded-lg bg-[var(--brand)]/10 text-[var(--brand)] text-xs font-semibold hover:bg-[var(--brand)]/20 cursor-pointer whitespace-nowrap ${FOCUS_RING}`}
                        >
                          {lang === 'bn' ? 'পৃষ্ঠায় যান' : 'Open page'}
                        </button>
                      </div>
                    </div>

                    {entry.notes.length > 0 && (
                      <div className="space-y-1.5 pt-1">
                        {entry.notes.slice(0, 4).map((m) => (
                          <p
                            key={m.id}
                            className={`text-xs leading-relaxed line-clamp-2 ${palette.muted}`}
                          >
                            {(m.rect?.text || m.note || '').trim()}
                          </p>
                        ))}
                      </div>
                    )}
                  </div>
                ))
              )}
            </div>
          </div>
        </div>
      ) : prefs.viewMode === 'notes' ? (
        <div
          role="region"
          aria-label={
            lang === 'bn'
              ? `পৃষ্ঠা ${formatNumber(activePage)}-এর নোট তালিকা`
              : `Typed notes for Page ${formatNumber(activePage)}`
          }
          className="flex-1 min-h-0 flex flex-col overflow-hidden"
        >
          {/* Notes List Toolbar */}
          <div className={`px-3 py-2 border-b flex items-center justify-between gap-2 shrink-0 ${palette.border}`}>
            <div className={`text-xs ${palette.muted} flex items-center gap-1.5 min-w-0`}>
              <span className="font-mono tabular-nums font-semibold text-current">
                {formatNumber(visibleTextNotes.length)}
              </span>
              <span>{lang === 'bn' ? 'টি নোট' : visibleTextNotes.length === 1 ? 'note' : 'notes'}</span>
              {visualMarksCount > 0 && (
                <>
                  <span aria-hidden="true">·</span>
                  <span className="font-mono tabular-nums whitespace-nowrap">
                    {formatNumber(visualMarksCount)} {lang === 'bn' ? 'দাগ/আকার' : 'sketches'}
                  </span>
                </>
              )}
            </div>

            <div className="inline-flex items-center gap-1.5 shrink-0">
              {canSpeak && visibleTextNotes.length > 0 && (
                <button
                  type="button"
                  onClick={handleReadAllNotes}
                  aria-pressed={speakingId === 'all'}
                  className={`h-8 px-2.5 rounded-lg border inline-flex items-center gap-1.5 text-xs font-medium whitespace-nowrap cursor-pointer ${
                    speakingId === 'all'
                      ? 'border-[var(--brand)] bg-[var(--brand)] text-[var(--brand-ink)]'
                      : `${palette.border} ${palette.hoverBg}`
                  } ${FOCUS_RING}`}
                >
                  {speakingId === 'all' ? <VolumeX className="w-3.5 h-3.5" /> : <Volume2 className="w-3.5 h-3.5" />}
                  <span>
                    {speakingId === 'all'
                      ? lang === 'bn'
                        ? 'থামান'
                        : 'Stop'
                      : lang === 'bn'
                        ? 'সব শুনুন'
                        : 'Read all'}
                  </span>
                </button>
              )}
              <button
                type="button"
                onClick={() => openFreshPage(activePage)}
                className={`h-8 px-2.5 rounded-lg border text-xs font-medium inline-flex items-center gap-1 whitespace-nowrap cursor-pointer ${palette.border} ${palette.hoverBg} ${FOCUS_RING}`}
              >
                <FilePlus2 className="w-3.5 h-3.5 text-[var(--brand)]" />
                <span>{lang === 'bn' ? 'নতুন পৃষ্ঠা' : 'Fresh page'}</span>
              </button>
              <button
                type="button"
                onClick={() => setNoteComposerOpen(true)}
                className={`h-8 px-3 rounded-lg bg-[var(--brand)] text-[var(--brand-ink)] text-xs font-semibold inline-flex items-center gap-1 whitespace-nowrap cursor-pointer ${FOCUS_RING}`}
              >
                <Type className="w-3.5 h-3.5" />
                <span>{lang === 'bn' ? 'নতুন নোট' : 'New note'}</span>
              </button>
            </div>
          </div>

          <div className="flex-1 min-h-0 overflow-y-auto p-3">
            <div className={prefs.fullPage ? 'max-w-3xl mx-auto' : ''}>
              {visibleTextNotes.length === 0 ? (
                <div className="py-12 flex flex-col items-center justify-center text-center gap-3 px-4">
                  <p className={`text-xs max-w-[280px] leading-relaxed ${palette.muted}`}>
                    {lang === 'bn'
                      ? `পৃষ্ঠা ${formatNumber(activePage)}-এ এখনো কোনো লিখিত নোট নেই। সূত্র, চেকলিস্ট বা ভয়েস নোট যোগ করুন।`
                      : `No typed notes on Page ${formatNumber(activePage)} yet. Add formulas, checklists, or voice notes.`}
                  </p>
                  <button
                    type="button"
                    onClick={() => setNoteComposerOpen(true)}
                    className={`h-9 px-4 rounded-lg bg-[var(--brand)] text-[var(--brand-ink)] text-xs font-semibold cursor-pointer ${FOCUS_RING}`}
                  >
                    {lang === 'bn' ? 'প্রথম নোট লিখুন' : 'Write first note'}
                  </button>
                </div>
              ) : (
                <ul role="list" className="space-y-2.5">
                  {visibleTextNotes.map((mark, index) => (
                    <li key={mark.id}>
                      <NotebookNoteCard
                        mark={mark}
                        index={index}
                        mode="list"
                        lang={lang}
                        palette={palette}
                        surfaceIsDark={surface.isDark}
                        noteFontSize={prefs.noteFontSize}
                        highContrast={prefs.highContrast}
                        canSpeak={canSpeak}
                        isSpeaking={speakingId === mark.id}
                        onSpeak={speakText}
                        onUpdateMark={onUpdateNotebookMark}
                        onDeleteMark={onDeleteMark}
                        onFallbackSelect={onSelectMark}
                        onAnnounce={announce}
                        onDirtyChange={handleCardDirtyChange}
                        onRequestDiscard={(discard) => requestDiscardAction(discard)}
                        formatNumber={formatNumber}
                      />
                    </li>
                  ))}
                </ul>
              )}
            </div>
          </div>
        </div>
      ) : (
        /* INTERACTIVE INFINITE PAPER STREAM + DRAG-TO-OPEN + FLOATING TOOL DOCK */
        <div
          className={`relative flex-1 min-h-0 flex flex-col overflow-hidden ${
            prefs.fullPage ? 'bg-black/[0.04] dark:bg-black/35' : ''
          }`}
        >
          {/* Continuous Vertical Scroll Stream of Notebook Sheets */}
          <div
            ref={streamScrollRef}
            onScroll={handleStreamScroll}
            className={`flex-1 min-h-0 overflow-y-auto overflow-x-hidden overscroll-y-contain space-y-3 ${
              prefs.fullPage ? 'px-2 sm:px-5 pt-3 pb-28' : 'px-2 pt-2 pb-28'
            }`}
          >
            {streamPages.map((p, idx) => (
              <React.Fragment key={p}>
                <NotebookCanvasSheet
                  pageNum={p}
                  numPages={numPages}
                  isActiveSheet={p === activePage}
                  isLastInStream={idx === streamPages.length - 1}
                  totalStreamCount={streamPages.length}
                  marks={notebookMarksByPage[p] || []}
                  paperStyle={paperStyle}
                  paperBgCss={paperBgCss}
                  surface={surface}
                  effectiveHex={effectiveHex}
                  activeStrokeW={activeStrokeW}
                  nbTool={nbTool}
                  shapeKind={shapeKind}
                  smartShapes={prefs.smartShapes}
                  stylusOnly={prefs.stylusOnly}
                  noteFontSize={prefs.noteFontSize}
                  highContrast={prefs.highContrast}
                  fullPage={prefs.fullPage}
                  lang={lang}
                  palette={palette}
                  canSpeak={canSpeak}
                  speakingId={speakingId}
                  selectedShapeId={selectedShapeId}
                  canRemoveBlank={streamPages.length > 1}
                  formatNumber={formatNumber}
                  registerSheetEl={registerSheetEl}
                  onActivateSheet={handleActivateSheet}
                  onSelectShape={setSelectedShapeId}
                  onSpeak={speakText}
                  onCreateMark={onCreateNotebookMark}
                  onUpdateMark={onUpdateNotebookMark}
                  onDeleteMark={onDeleteMark}
                  onSelectMark={onSelectMark}
                  onCommitEraseBatch={onCommitEraseBatch}
                  onAnnounce={announce}
                  onCardDirtyChange={handleCardDirtyChange}
                  onRequestDiscard={(discard) => requestDiscardAction(discard)}
                  onPalmIgnored={triggerPalmHint}
                  onDismissPopovers={() => {
                    if (activePopover !== 'none') setActivePopover('none');
                  }}
                  onInsertFreshAfter={(targetPage) => openFreshPage(targetPage)}
                  onRemoveBlankSheet={removeBlankSheet}
                  onSelectModePullStart={handleSelectModePullStart}
                  onSelectModePullMove={movePullGesture}
                  onSelectModePullEnd={handleSelectModePullEnd}
                />
              </React.Fragment>
            ))}

            {/* End-of-Stream Tactile Drag-Up-to-Open Infinite Fresh Page Zone */}
            <div className={prefs.fullPage ? 'w-full max-w-5xl mx-auto' : 'w-full'}>
              <div
                role="button"
                tabIndex={0}
                onPointerDown={(e) => {
                  if (e.button !== 0 && e.pointerType === 'mouse') return;
                  e.stopPropagation();
                  startPullGesture(e.clientY, e.pointerId, e.currentTarget);
                }}
                onPointerMove={(e) => movePullGesture(e.clientY, e.pointerId)}
                onPointerUp={(e) => endPullGesture(e.pointerId, false, e.currentTarget, true)}
                onPointerCancel={(e) => endPullGesture(e.pointerId, true, e.currentTarget, false)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter' || e.key === ' ') {
                    e.preventDefault();
                    const tail = streamPages[streamPages.length - 1] ?? activePage;
                    openFreshPage(tail);
                  }
                }}
                aria-label={
                  lang === 'bn'
                    ? `নতুন খালি পৃষ্ঠা খুলতে উপরে টানুন বা চাপুন (পৃ. ${formatNumber(nextFreshTailPage)})`
                    : `Drag up or tap to open fresh page (P.${formatNumber(nextFreshTailPage)})`
                }
                style={{
                  minHeight: `${54 + Math.round(dragPullPx * 0.72)}px`,
                  transform: dragPullPx > 0 ? `translateY(-${Math.min(18, Math.round(dragPullPx * 0.16))}px)` : undefined,
                  backgroundColor: surface.isDark ? 'rgba(255,255,255,0.03)' : 'rgba(0,0,0,0.02)',
                }}
                className={`w-full rounded-xl border border-dashed flex flex-col items-center justify-center gap-1 px-4 py-2.5 text-center select-none cursor-grab active:cursor-grabbing touch-none transition-colors ${
                  dragPullPx >= PULL_OPEN_THRESHOLD_PX
                    ? 'border-[var(--brand)] bg-[var(--brand)]/10 text-[var(--brand)]'
                    : `${palette.border} ${palette.muted} hover:border-[var(--brand)]/60 hover:text-[var(--brand)]`
                } ${FOCUS_RING}`}
              >
                <div className="w-9 h-1 rounded-full bg-current opacity-30 mb-0.5" aria-hidden="true" />
                <div className="flex items-center gap-1.5 text-xs font-semibold">
                  {dragPullPx >= PULL_OPEN_THRESHOLD_PX ? (
                    <FilePlus2 className="w-3.5 h-3.5 shrink-0" />
                  ) : (
                    <ArrowUp className="w-3.5 h-3.5 shrink-0" />
                  )}
                  <span>
                    {dragPullPx >= PULL_OPEN_THRESHOLD_PX
                      ? lang === 'bn'
                        ? `ছেড়ে দিলে নতুন পৃষ্ঠা খুলবে · পৃ. ${formatNumber(nextFreshTailPage)}`
                        : `Release to open fresh page · P.${formatNumber(nextFreshTailPage)}`
                      : dragPullPx > 0
                        ? lang === 'bn'
                          ? `আরও টানুন · পৃ. ${formatNumber(nextFreshTailPage)}`
                          : `Keep pulling · P.${formatNumber(nextFreshTailPage)}`
                        : lang === 'bn'
                          ? `নতুন খালি পৃষ্ঠা খুলতে উপরে টানুন বা ট্যাপ করুন · পৃ. ${formatNumber(nextFreshTailPage)}`
                          : `Drag up or tap to open a fresh page · P.${formatNumber(nextFreshTailPage)}`}
                  </span>
                </div>
                {dragPullPx > 0 && (
                  <div className="w-32 h-1 rounded-full bg-black/10 dark:bg-white/15 overflow-hidden mt-0.5">
                    <div
                      className="h-full bg-[var(--brand)] transition-[width] duration-75"
                      style={{ width: `${Math.min(100, Math.round((dragPullPx / PULL_OPEN_THRESHOLD_PX) * 100))}%` }}
                    />
                  </div>
                )}
              </div>
            </div>
          </div>

          {/* ── PERSISTENT BOTTOM DRAG HANDLE + FLOATING APPLE-NOTES TOOL DOCK ── */}
          <div
            onPointerDown={(e) => e.stopPropagation()}
            className="pointer-events-none absolute bottom-3 inset-x-2.5 z-30 flex flex-col items-center gap-1.5"
          >
            {/* Live Rising Fresh-Page Curtain Preview while dragging */}
            {dragPullPx > 4 && (
              <div
                aria-hidden="true"
                style={{
                  backgroundColor: surface.bgHex,
                  color: surface.inkHex,
                  transform: `translateY(-${Math.min(26, Math.round(dragPullPx * 0.24))}px)`,
                }}
                className={`pointer-events-none w-[min(320px,calc(100%-24px))] rounded-xl border px-3 py-2 shadow-xl flex items-center justify-between text-xs font-semibold ${
                  dragPullPx >= PULL_OPEN_THRESHOLD_PX
                    ? 'border-[var(--brand)] ring-2 ring-[var(--brand)]/25'
                    : palette.border
                }`}
              >
                <span className="inline-flex items-center gap-1.5">
                  <FilePlus2 className="w-3.5 h-3.5 text-[var(--brand)]" />
                  <span>
                    {dragPullPx >= PULL_OPEN_THRESHOLD_PX
                      ? lang === 'bn'
                        ? `ছেড়ে দিন — পৃ. ${formatNumber(nextFreshTailPage)}`
                        : `Release to open P.${formatNumber(nextFreshTailPage)}`
                      : lang === 'bn'
                        ? `নতুন পৃষ্ঠা টানা হচ্ছে · পৃ. ${formatNumber(nextFreshTailPage)}`
                        : `Opening fresh page · P.${formatNumber(nextFreshTailPage)}`}
                  </span>
                </span>
                <span className="font-mono tabular-nums text-[11px] opacity-70">
                  {Math.min(100, Math.round((dragPullPx / PULL_OPEN_THRESHOLD_PX) * 100))}%
                </span>
              </div>
            )}

            {/* Compact Persistent Pull-Up Tab (reachable anytime without scrolling first) */}
            <button
              type="button"
              onPointerDown={(e) => {
                if (e.button !== 0 && e.pointerType === 'mouse') return;
                e.stopPropagation();
                startPullGesture(e.clientY, e.pointerId, e.currentTarget);
              }}
              onPointerMove={(e) => movePullGesture(e.clientY, e.pointerId)}
              onPointerUp={(e) => endPullGesture(e.pointerId, false, e.currentTarget, true)}
              onPointerCancel={(e) => endPullGesture(e.pointerId, true, e.currentTarget, false)}
              aria-label={
                lang === 'bn'
                  ? `নতুন খালি পৃষ্ঠা খুলতে উপরে টানুন বা চাপুন (পৃ. ${formatNumber(nextFreshTailPage)})`
                  : `Drag up or tap for fresh page (P.${formatNumber(nextFreshTailPage)})`
              }
              title={
                lang === 'bn'
                  ? 'উপরে টেনে বা ট্যাপ করে নতুন খালি পৃষ্ঠা খুলুন'
                  : 'Drag up or tap to open a fresh page anytime'
              }
              className={`pointer-events-auto h-7 px-3 rounded-lg border backdrop-blur-md shadow-xs inline-flex items-center gap-1.5 text-[11px] font-medium whitespace-nowrap touch-none cursor-grab active:cursor-grabbing transition-colors ${
                dragPullPx >= PULL_OPEN_THRESHOLD_PX
                  ? 'bg-[var(--brand)] text-[var(--brand-ink)] border-[var(--brand)]'
                  : palette.isDark
                    ? 'bg-[#171A20]/88 border-white/15 text-white/80 hover:text-white'
                    : 'bg-white/90 border-black/12 text-[#27272A] hover:text-black'
              } ${FOCUS_RING}`}
            >
              <GripHorizontal aria-hidden="true" className="w-3.5 h-3.5 opacity-65 shrink-0" />
              <Plus aria-hidden="true" className="w-3 h-3 text-[var(--brand)] shrink-0" />
              <span className="font-mono tabular-nums">
                {lang === 'bn'
                  ? `টেনে নতুন পৃষ্ঠা · পৃ.${formatNumber(nextFreshTailPage)}`
                  : `Drag or tap for fresh page · P.${formatNumber(nextFreshTailPage)}`}
              </span>
            </button>
              {/* Floating Sub-Popover: Shape Picker */}
              {activePopover === 'shapes' && (
                <div
                  role="group"
                  aria-label={lang === 'bn' ? 'আকার নির্বাচন' : 'Choose shape'}
                  className={`pointer-events-auto flex items-center gap-1 p-1.5 rounded-xl border shadow-lg backdrop-blur-md ${
                    palette.isDark
                      ? 'bg-[#181B20]/95 border-white/15 text-white'
                      : 'bg-white/95 border-black/12 text-[#18181B]'
                  }`}
                >
                  {shapeOptions.map(({ id, labelEn, labelBn, Icon }) => {
                    const active = shapeKind === id && nbTool === 'shape';
                    return (
                      <button
                        key={id}
                        type="button"
                        onClick={() => {
                          setShapeKind(id);
                          setNbTool('shape');
                          setActivePopover('none');
                        }}
                        aria-pressed={active}
                        className={`h-8 px-2.5 rounded-lg inline-flex items-center gap-1.5 text-xs font-medium whitespace-nowrap cursor-pointer ${
                          active ? 'bg-[var(--brand)] text-[var(--brand-ink)]' : palette.hoverBg
                        } ${FOCUS_RING}`}
                      >
                        <Icon className="w-3.5 h-3.5" />
                        <span>{lang === 'bn' ? labelBn : labelEn}</span>
                      </button>
                    );
                  })}
                </div>
              )}

              {/* Floating Sub-Popover: 8-Ink Palette + Stroke Width Slider */}
              {activePopover === 'ink' && (
                <div
                  role="dialog"
                  aria-label={lang === 'bn' ? 'কালি ও দাগের প্রস্থ' : 'Ink color and stroke width'}
                  className={`pointer-events-auto w-[min(320px,calc(100vw-32px))] p-3 rounded-2xl border shadow-xl backdrop-blur-md space-y-3 ${
                    palette.isDark
                      ? 'bg-[#181B20]/95 border-white/15 text-white'
                      : 'bg-white/95 border-black/12 text-[#18181B]'
                  }`}
                >
                  <div className="flex items-center justify-between gap-1.5">
                    {TEACHER_INK_PRESETS.map((swatch) => {
                      const swatchHex =
                        surface.isDark && swatch.hex === '#1C1C1E' ? '#F4F4F5' : swatch.hex;
                      const active = effectiveHex.toUpperCase() === swatchHex.toUpperCase();
                      const label = lang === 'bn' ? swatch.labelBn : swatch.labelEn;
                      return (
                        <button
                          key={swatch.hex}
                          type="button"
                          onClick={() => {
                            onChangeHex(swatch.hex);
                            if (nbTool === 'eraser' || nbTool === 'select') setNbTool('pen');
                            announce(`${label} ${lang === 'bn' ? 'নির্বাচিত' : 'selected'}`);
                          }}
                          aria-label={label}
                          aria-pressed={active}
                          title={label}
                          className={`w-8 h-8 rounded-full inline-flex items-center justify-center cursor-pointer ${FOCUS_RING}`}
                        >
                          <span
                            className={`w-6 h-6 rounded-full border border-black/20 inline-flex items-center justify-center transition-transform ${
                              active ? 'ring-2 ring-[var(--brand)] ring-offset-1 scale-110' : 'opacity-90 hover:opacity-100'
                            }`}
                            style={{ backgroundColor: swatchHex }}
                          >
                            {active && (
                              <Check
                                aria-hidden="true"
                                className={`w-3.5 h-3.5 stroke-[3] ${
                                  isLightHex(swatchHex) ? 'text-[#111113]' : 'text-white'
                                }`}
                              />
                            )}
                          </span>
                        </button>
                      );
                    })}
                  </div>

                  <div className="space-y-1">
                    <div className="flex items-center justify-between text-xs">
                      <label htmlFor="nb-dock-stroke" className="font-semibold">
                        {lang === 'bn' ? 'দাগের প্রস্থ' : 'Stroke thickness'}
                      </label>
                      <span className="font-mono tabular-nums font-semibold">{activeStrokeW} px</span>
                    </div>
                    <input
                      id="nb-dock-stroke"
                      type="range"
                      min={1}
                      max={16}
                      step={1}
                      value={activeStrokeW}
                      disabled={!onChangeStrokeW}
                      onChange={(e) => onChangeStrokeW?.(Number(e.target.value))}
                      className={`w-full h-2 accent-[var(--brand)] cursor-pointer ${FOCUS_RING}`}
                    />
                  </div>
                </div>
              )}

              {/* Main Frosted Glass Floating Dock */}
              <div
                role="toolbar"
                aria-label={lang === 'bn' ? 'নোটপ্যাড আঁকার টুলবার' : 'Notepad drawing tools'}
                className={`pointer-events-auto max-w-full overflow-x-auto no-scrollbar flex items-center gap-1 px-2 py-1.5 rounded-2xl border shadow-lg backdrop-blur-md ${
                  palette.isDark
                    ? 'bg-[#171A20]/90 border-white/15 text-[#F2F3F5]'
                    : 'bg-white/92 border-black/12 text-[#18181B]'
                }`}
              >
                {(
                  [
                    { id: 'select', key: 'V', label: lang === 'bn' ? 'সিলেক্ট / সরান' : 'Select & Move', Icon: MousePointer2 },
                    { id: 'pen', key: 'P', label: lang === 'bn' ? 'কলম' : 'Pen', Icon: PenTool },
                    { id: 'fountain', key: 'F', label: lang === 'bn' ? 'ঝর্ণা কলম' : 'Fountain', Icon: Feather },
                    { id: 'marker', key: 'M', label: lang === 'bn' ? 'হাইলাইট' : 'Marker', Icon: Highlighter },
                  ] as const
                ).map(({ id, key, label, Icon }) => {
                  const active = nbTool === id;
                  return (
                    <button
                      key={id}
                      type="button"
                      onClick={() => {
                        setNbTool(id);
                        setActivePopover('none');
                      }}
                      aria-label={`${label} (${key})`}
                      aria-pressed={active}
                      title={`${label} (${key})`}
                      className={`w-9 h-9 rounded-xl inline-flex items-center justify-center shrink-0 cursor-pointer transition-colors ${
                        active ? 'bg-[var(--brand)] text-[var(--brand-ink)] shadow-xs' : palette.hoverBg
                      } ${FOCUS_RING}`}
                    >
                      <Icon className="w-4 h-4" />
                    </button>
                  );
                })}

                {/* Shapes Tool + Picker */}
                <button
                  type="button"
                  onClick={() => {
                    if (nbTool === 'shape') {
                      setActivePopover((cur) => (cur === 'shapes' ? 'none' : 'shapes'));
                    } else {
                      setNbTool('shape');
                      setActivePopover('shapes');
                    }
                  }}
                  aria-label={lang === 'bn' ? 'জ্যামিতিক আকার (G)' : 'Geometric shapes (G)'}
                  aria-pressed={nbTool === 'shape'}
                  title={lang === 'bn' ? 'জ্যামিতিক আকার (G)' : 'Shapes (G)'}
                  className={`w-9 h-9 rounded-xl inline-flex items-center justify-center shrink-0 cursor-pointer transition-colors ${
                    nbTool === 'shape' ? 'bg-[var(--brand)] text-[var(--brand-ink)] shadow-xs' : palette.hoverBg
                  } ${FOCUS_RING}`}
                >
                  <Shapes className="w-4 h-4" />
                </button>

                {/* Eraser */}
                <button
                  type="button"
                  onClick={() => {
                    setNbTool('eraser');
                    setActivePopover('none');
                  }}
                  aria-label={lang === 'bn' ? 'ইরেজার (E)' : 'Eraser (E)'}
                  aria-pressed={nbTool === 'eraser'}
                  title={lang === 'bn' ? 'ইরেজার (E)' : 'Eraser (E)'}
                  className={`w-9 h-9 rounded-xl inline-flex items-center justify-center shrink-0 cursor-pointer transition-colors ${
                    nbTool === 'eraser' ? 'bg-[var(--brand)] text-[var(--brand-ink)] shadow-xs' : palette.hoverBg
                  } ${FOCUS_RING}`}
                >
                  <Eraser className="w-4 h-4" />
                </button>

                {/* Teaching Laser Pointer */}
                <button
                  type="button"
                  onClick={() => {
                    setNbTool('laser');
                    setActivePopover('none');
                  }}
                  aria-label={lang === 'bn' ? 'লেজার পয়েন্টার (R)' : 'Teaching laser pointer (R)'}
                  aria-pressed={nbTool === 'laser'}
                  title={lang === 'bn' ? 'টিচিং লেজার পয়েন্টার (R)' : 'Teaching laser pointer (R)'}
                  className={`w-9 h-9 rounded-xl inline-flex items-center justify-center shrink-0 cursor-pointer transition-colors ${
                    nbTool === 'laser' ? 'bg-rose-600 text-white shadow-xs' : palette.hoverBg
                  } ${FOCUS_RING}`}
                >
                  <Crosshair className="w-4 h-4" />
                </button>

                <span aria-hidden="true" className="w-px h-5 bg-black/12 dark:bg-white/15 mx-0.5 shrink-0" />

                {/* Ink & Stroke Width Swatch Trigger */}
                <button
                  type="button"
                  onClick={() => setActivePopover((cur) => (cur === 'ink' ? 'none' : 'ink'))}
                  aria-pressed={activePopover === 'ink'}
                  aria-label={lang === 'bn' ? 'কালি ও দাগের প্রস্থ' : 'Ink color and stroke thickness'}
                  title={lang === 'bn' ? 'কালি ও দাগের প্রস্থ' : 'Ink & stroke width'}
                  className={`h-9 px-2 rounded-xl inline-flex items-center gap-1.5 shrink-0 cursor-pointer ${
                    activePopover === 'ink' ? 'ring-2 ring-[var(--brand)]' : palette.hoverBg
                  } ${FOCUS_RING}`}
                >
                  <span
                    aria-hidden="true"
                    className="w-5 h-5 rounded-full border border-black/20 shrink-0"
                    style={{ backgroundColor: effectiveHex }}
                  />
                  <span className="font-mono tabular-nums text-[11px] font-semibold">
                    {activeStrokeW}
                  </span>
                </button>

                {/* Add Note / Formula / Checklist */}
                <button
                  type="button"
                  onClick={() => {
                    setActivePopover('none');
                    if (noteComposerOpen) requestCloseComposer();
                    else setNoteComposerOpen(true);
                  }}
                  aria-pressed={noteComposerOpen}
                  aria-label={lang === 'bn' ? 'নোট বা সূত্র যোগ করুন (N)' : 'Add note, formula or checklist (N)'}
                  title={lang === 'bn' ? 'নোট / সূত্র / চেকলিস্ট (N)' : 'Add note / formula (N)'}
                  className={`h-9 px-2.5 rounded-xl inline-flex items-center gap-1.5 text-xs font-semibold whitespace-nowrap shrink-0 cursor-pointer transition-colors ${
                    noteComposerOpen
                      ? 'bg-[var(--brand)] text-[var(--brand-ink)]'
                      : `${railBg} ${palette.hoverBg}`
                  } ${FOCUS_RING}`}
                >
                  <Type className="w-3.5 h-3.5" />
                  <span>{lang === 'bn' ? 'নোট' : 'Note'}</span>
                </button>
              </div>
            </div>
        </div>
      )}
    </aside>
  );
};
