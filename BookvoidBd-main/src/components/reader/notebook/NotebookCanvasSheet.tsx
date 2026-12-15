/**
 * Individual interactive paper sheet inside the infinite Class Notepad stream.
 * Isolates pointer normalization, stroke capture, smart shapes, eraser preview,
 * teaching laser trail, and note cards to its exact normalized 0..1 sheet bounds.
 */

import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { FilePlus2, Trash2, X } from 'lucide-react';
import type {
  NormalizedPoint,
  NormalizedRect,
  PageMark,
  PenStyle,
} from '../../../types';
import {
  computeEraseStep,
  diffMarksForCommit,
  type EraseBatchDiff,
} from '../eraserGeometry';
import {
  detectSmartShape,
  pointsToSmoothSvgPath,
  resolveMarkHex,
  simplifyPoints,
  type NotebookPaperStyle,
  type SmartShapeResult,
  type ThemePalette,
} from '../types';
import {
  getNotebookStrokeProps,
  type NotebookShapeTool,
} from './notebookUtils';
import { NotebookShapeSvg } from './NotebookShapeSvg';
import { NotebookNoteCard } from './NotebookNoteCard';

export type SheetTool = 'select' | 'pen' | 'fountain' | 'marker' | 'shape' | 'eraser' | 'laser';

interface LaserTrailPoint {
  x: number;
  y: number;
  t: number;
}

interface NotebookCanvasSheetProps {
  pageNum: number;
  numPages: number;
  isActiveSheet: boolean;
  isLastInStream: boolean;
  totalStreamCount: number;
  marks: PageMark[];
  paperStyle: NotebookPaperStyle;
  paperBgCss: React.CSSProperties;
  surface: { bgHex: string; inkHex: string; isDark: boolean };
  effectiveHex: string;
  activeStrokeW: number;
  nbTool: SheetTool;
  shapeKind: NotebookShapeTool;
  smartShapes: boolean;
  stylusOnly: boolean;
  noteFontSize: 13 | 15 | 18 | 21;
  highContrast: boolean;
  fullPage: boolean;
  lang: 'bn' | 'en';
  palette: ThemePalette;
  canSpeak: boolean;
  speakingId: string | null;
  selectedShapeId: string | null;
  canRemoveBlank?: boolean;
  formatNumber: (n: number) => string;
  registerSheetEl: (pageNum: number, el: HTMLDivElement | null) => void;
  onActivateSheet: (pageNum: number) => void;
  onSelectShape: (markId: string | null) => void;
  onSpeak: (id: string, text: string) => void;
  onCreateMark: (pageNum: number, rect: NormalizedRect) => void;
  onUpdateMark?: (mark: PageMark, nextRect: NormalizedRect) => void;
  onDeleteMark: (mark: PageMark) => void;
  onSelectMark: (mark: PageMark) => void;
  onCommitEraseBatch: (pageNum: number, diff: EraseBatchDiff) => void;
  onAnnounce: (msg: string) => void;
  onCardDirtyChange: (markId: string, dirty: boolean) => void;
  onRequestDiscard: (onDiscard: () => void) => void;
  onPalmIgnored: () => void;
  onDismissPopovers: () => void;
  onInsertFreshAfter?: (pageNum: number) => void;
  onRemoveBlankSheet?: (pageNum: number) => void;
  onSelectModePullStart?: (clientY: number, pointerId: number, el: HTMLElement) => boolean;
  onSelectModePullMove?: (clientY: number, pointerId: number) => void;
  onSelectModePullEnd?: (pointerId: number, cancelled: boolean) => void;
}

const FOCUS_RING =
  'focus-visible:outline-hidden focus-visible:ring-2 focus-visible:ring-[var(--brand)] focus-visible:ring-offset-1';

export const NotebookCanvasSheet: React.FC<NotebookCanvasSheetProps> = ({
  pageNum,
  numPages,
  isActiveSheet,
  isLastInStream,
  totalStreamCount,
  marks,
  paperStyle,
  paperBgCss,
  surface,
  effectiveHex,
  activeStrokeW,
  nbTool,
  shapeKind,
  smartShapes,
  stylusOnly,
  noteFontSize,
  highContrast,
  fullPage,
  lang,
  palette,
  canSpeak,
  speakingId,
  selectedShapeId,
  canRemoveBlank = false,
  formatNumber,
  registerSheetEl,
  onActivateSheet,
  onSelectShape,
  onSpeak,
  onCreateMark,
  onUpdateMark,
  onDeleteMark,
  onSelectMark,
  onCommitEraseBatch,
  onAnnounce,
  onCardDirtyChange,
  onRequestDiscard,
  onPalmIgnored,
  onDismissPopovers,
  onInsertFreshAfter,
  onRemoveBlankSheet,
  onSelectModePullStart,
  onSelectModePullMove,
  onSelectModePullEnd,
}) => {
  const boardRef = useRef<HTMLDivElement | null>(null);
  const activePointerRef = useRef<number | null>(null);
  const selectPullPointerRef = useRef<number | null>(null);
  const strokePtsRef = useRef<NormalizedPoint[]>([]);
  const holdShapeTimerRef = useRef<number | null>(null);

  const [draftPts, setDraftPts] = useState<NormalizedPoint[] | null>(null);
  const [snappedDraftShape, setSnappedDraftShape] = useState<SmartShapeResult | null>(null);
  const [draftShape, setDraftShape] = useState<{
    start: NormalizedPoint;
    end: NormalizedPoint;
  } | null>(null);
  const [laserPoints, setLaserPoints] = useState<LaserTrailPoint[]>([]);
  const laserRafRef = useRef<number | null>(null);

  const [eraserPreview, setEraserPreview] = useState<PageMark[] | null>(null);
  const [eraserCursor, setEraserCursor] = useState<NormalizedPoint | null>(null);
  const eraserSessionRef = useRef<{
    pointerId: number;
    originalMarks: PageMark[];
    workingMarks: PageMark[];
    lastPt: NormalizedPoint;
    changed: boolean;
  } | null>(null);

  const setSheetRef = useCallback(
    (el: HTMLDivElement | null) => {
      boardRef.current = el;
      registerSheetEl(pageNum, el);
    },
    [pageNum, registerSheetEl]
  );

  // Reset transient drawing states if page identity changes
  useEffect(() => {
    strokePtsRef.current = [];
    setDraftPts(null);
    setSnappedDraftShape(null);
    setDraftShape(null);
    setLaserPoints([]);
    setEraserPreview(null);
    setEraserCursor(null);
    activePointerRef.current = null;
    selectPullPointerRef.current = null;
    eraserSessionRef.current = null;
    if (holdShapeTimerRef.current) {
      window.clearTimeout(holdShapeTimerRef.current);
      holdShapeTimerRef.current = null;
    }
  }, [pageNum]);

  useEffect(() => {
    return () => {
      if (holdShapeTimerRef.current) window.clearTimeout(holdShapeTimerRef.current);
      if (laserRafRef.current) window.cancelAnimationFrame(laserRafRef.current);
    };
  }, []);

  // Smooth decay loop for the teaching laser pointer
  useEffect(() => {
    if (laserPoints.length === 0) return;
    const tick = () => {
      const cutoff = Date.now() - 1250;
      setLaserPoints((prev) => {
        const kept = prev.filter((p) => p.t > cutoff);
        return kept.length === prev.length ? prev : kept;
      });
      laserRafRef.current = window.requestAnimationFrame(tick);
    };
    laserRafRef.current = window.requestAnimationFrame(tick);
    return () => {
      if (laserRafRef.current) window.cancelAnimationFrame(laserRafRef.current);
    };
  }, [laserPoints.length > 0]);

  const normalizeBoardPoint = useCallback((clientX: number, clientY: number): NormalizedPoint => {
    const el = boardRef.current;
    if (!el) return [0.5, 0.5];
    const r = el.getBoundingClientRect();
    const x = Math.max(0, Math.min(1, (clientX - r.left) / Math.max(1, r.width)));
    const y = Math.max(0, Math.min(1, (clientY - r.top) / Math.max(1, r.height)));
    return [x, y];
  }, []);

  const eraserRadiusPx = Math.max(10, activeStrokeW * 3.2);
  const visibleMarks = eraserPreview ?? marks;
  const visibleTextNotes = useMemo(
    () => visibleMarks.filter((m) => m.rect && (m.rect.kind === 'text' || m.rect.kind === 'sticky')),
    [visibleMarks]
  );
  const visibleShapes = useMemo(
    () => visibleMarks.filter((m) => m.rect?.kind === 'shape'),
    [visibleMarks]
  );

  const handlePointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    if (e.button !== 0 && e.pointerType === 'mouse') return;
    onDismissPopovers();
    onSelectShape(null);
    onActivateSheet(pageNum);

    if (nbTool === 'select') {
      if (isLastInStream && onSelectModePullStart?.(e.clientY, e.pointerId, e.currentTarget)) {
        selectPullPointerRef.current = e.pointerId;
        try {
          e.currentTarget.setPointerCapture(e.pointerId);
        } catch {
          // Ignore
        }
      }
      return;
    }

    if (stylusOnly && e.pointerType === 'touch') {
      onPalmIgnored();
      return;
    }

    e.stopPropagation();
    const pt = normalizeBoardPoint(e.clientX, e.clientY);
    activePointerRef.current = e.pointerId;
    try {
      e.currentTarget.setPointerCapture(e.pointerId);
    } catch {
      // Ignore
    }

    if (nbTool === 'laser') {
      setLaserPoints([{ x: pt[0], y: pt[1], t: Date.now() }]);
      return;
    }

    if (nbTool === 'shape') {
      setDraftShape({ start: pt, end: pt });
      return;
    }

    if (nbTool === 'eraser') {
      const rect = boardRef.current?.getBoundingClientRect();
      const bw = rect?.width || 400;
      const bh = rect?.height || 460;
      const res = computeEraseStep(marks, pt, pt, eraserRadiusPx, bw, bh, 0);
      eraserSessionRef.current = {
        pointerId: e.pointerId,
        originalMarks: marks,
        workingMarks: res.nextMarks,
        lastPt: pt,
        changed: res.changed,
      };
      setEraserCursor(pt);
      if (res.changed) setEraserPreview(res.nextMarks);
      return;
    }

    // Freehand pen / fountain / marker
    strokePtsRef.current = [pt];
    setDraftPts([pt]);
    setSnappedDraftShape(null);
  };

  const handlePointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (selectPullPointerRef.current === e.pointerId) {
      onSelectModePullMove?.(e.clientY, e.pointerId);
      return;
    }
    if (activePointerRef.current !== e.pointerId) return;
    e.stopPropagation();
    const pt = normalizeBoardPoint(e.clientX, e.clientY);

    if (nbTool === 'laser') {
      setLaserPoints((prev) => [...prev.slice(-48), { x: pt[0], y: pt[1], t: Date.now() }]);
      return;
    }

    if (nbTool === 'shape') {
      setDraftShape((prev) => (prev ? { ...prev, end: pt } : null));
      return;
    }

    if (nbTool === 'eraser') {
      setEraserCursor(pt);
      const session = eraserSessionRef.current;
      const rect = boardRef.current?.getBoundingClientRect();
      const bw = rect?.width || 400;
      const bh = rect?.height || 460;
      if (session && session.pointerId === e.pointerId) {
        const res = computeEraseStep(
          session.workingMarks,
          session.lastPt,
          pt,
          eraserRadiusPx,
          bw,
          bh,
          0
        );
        session.lastPt = pt;
        if (res.changed) {
          session.workingMarks = res.nextMarks;
          session.changed = true;
          setEraserPreview(res.nextMarks);
        }
      }
      return;
    }

    const prev = strokePtsRef.current;
    const last = prev[prev.length - 1];
    if (!last || Math.hypot(pt[0] - last[0], pt[1] - last[1]) >= 0.0028) {
      const next = [...prev, pt];
      strokePtsRef.current = next;
      setDraftPts(next);
      setSnappedDraftShape(null);

      // Apple PencilKit-style Draw & Hold Smart Shape timer
      if (holdShapeTimerRef.current) window.clearTimeout(holdShapeTimerRef.current);
      if (smartShapes && (nbTool === 'pen' || nbTool === 'fountain') && next.length >= 6) {
        holdShapeTimerRef.current = window.setTimeout(() => {
          const detected = detectSmartShape(strokePtsRef.current);
          if (detected) {
            setSnappedDraftShape(detected);
            onAnnounce(lang === 'bn' ? 'আকার নিখুঁত করা হয়েছে' : `Snapped to ${detected.shape}`);
          }
        }, 420);
      }
    }
  };

  const finishStroke = (e: React.PointerEvent<HTMLDivElement>, cancelled = false) => {
    if (selectPullPointerRef.current === e.pointerId) {
      selectPullPointerRef.current = null;
      try {
        e.currentTarget.releasePointerCapture(e.pointerId);
      } catch {
        // Ignore
      }
      onSelectModePullEnd?.(e.pointerId, cancelled);
      return;
    }
    if (activePointerRef.current !== e.pointerId) return;
    e.stopPropagation();
    try {
      e.currentTarget.releasePointerCapture(e.pointerId);
    } catch {
      // Ignore
    }
    activePointerRef.current = null;
    if (holdShapeTimerRef.current) {
      window.clearTimeout(holdShapeTimerRef.current);
      holdShapeTimerRef.current = null;
    }

    if (nbTool === 'laser') {
      return;
    }

    if (nbTool === 'shape') {
      const ds = draftShape;
      setDraftShape(null);
      if (!cancelled && ds) {
        const minX = Math.min(ds.start[0], ds.end[0]);
        const minY = Math.min(ds.start[1], ds.end[1]);
        const w = Math.abs(ds.end[0] - ds.start[0]);
        const h = Math.abs(ds.end[1] - ds.start[1]);
        if (Math.hypot(w, h) >= 0.025) {
          onCreateMark(pageNum, {
            x: minX,
            y: minY,
            w: Math.max(0.01, w),
            h: Math.max(0.01, h),
            x1: ds.start[0],
            y1: ds.start[1],
            x2: ds.end[0],
            y2: ds.end[1],
            v: 2,
            kind: 'shape',
            shape: shapeKind,
            surface: 'notebook',
            hex: effectiveHex,
            opacity: 1,
            strokeW: activeStrokeW,
          });
          onAnnounce(lang === 'bn' ? 'জ্যামিতিক আকার আঁকা হয়েছে' : 'Shape added');
        }
      }
      return;
    }

    if (nbTool === 'eraser') {
      const session = eraserSessionRef.current;
      eraserSessionRef.current = null;
      setEraserCursor(null);
      if (!cancelled && session && session.changed) {
        const diff = diffMarksForCommit(pageNum, session.originalMarks, session.workingMarks);
        if (diff.deleted.length > 0 || diff.updated.length > 0 || diff.created.length > 0) {
          onCommitEraseBatch(pageNum, diff);
        }
      }
      setEraserPreview(null);
      return;
    }

    if (!cancelled && snappedDraftShape) {
      onCreateMark(pageNum, {
        ...snappedDraftShape,
        v: 2,
        kind: 'shape',
        surface: 'notebook',
        hex: effectiveHex,
        opacity: 1,
        strokeW: activeStrokeW,
      });
      setSnappedDraftShape(null);
      strokePtsRef.current = [];
      setDraftPts(null);
      return;
    }

    if (!cancelled && strokePtsRef.current.length >= 2) {
      const simplified = simplifyPoints(strokePtsRef.current, 0.0018);
      let minX = 1;
      let minY = 1;
      let maxX = 0;
      let maxY = 0;
      for (const [bx, by] of simplified) {
        if (bx < minX) minX = bx;
        if (by < minY) minY = by;
        if (bx > maxX) maxX = bx;
        if (by > maxY) maxY = by;
      }
      onCreateMark(pageNum, {
        x: minX,
        y: minY,
        w: Math.max(0.01, maxX - minX),
        h: Math.max(0.01, maxY - minY),
        v: 2,
        kind: 'stroke',
        surface: 'notebook',
        pen: (nbTool === 'pen' || nbTool === 'fountain' || nbTool === 'marker' ? nbTool : 'pen') as PenStyle,
        hex: effectiveHex,
        opacity: nbTool === 'marker' ? 0.45 : 1,
        strokeW: activeStrokeW,
        points: simplified,
      });
    }

    strokePtsRef.current = [];
    setDraftPts(null);
    setSnappedDraftShape(null);
  };

  const selectedShapeHere = selectedShapeId
    ? marks.find((x) => x.id === selectedShapeId) || null
    : null;

  const isBeyondBook = numPages > 0 && pageNum > numPages;

  return (
    <div
      ref={setSheetRef}
      data-nb-sheet={pageNum}
      role="region"
      aria-label={
        lang === 'bn'
          ? `পৃষ্ঠা ${formatNumber(pageNum)}-এর নোটবুক ক্যানভাস`
          : `Notebook canvas for Page ${formatNumber(pageNum)}`
      }
      onPointerDown={handlePointerDown}
      onPointerMove={handlePointerMove}
      onPointerUp={(e) => finishStroke(e, false)}
      onPointerCancel={(e) => finishStroke(e, true)}
      onPointerLeave={() => setEraserCursor(null)}
      className={`relative shrink-0 overflow-hidden select-none rounded-xl border transition-shadow ${
        fullPage ? 'w-full max-w-5xl mx-auto shadow-lg' : 'w-full shadow-xs'
      } ${
        totalStreamCount > 1 && isActiveSheet
          ? 'ring-1 ring-[var(--brand)]/45 border-[var(--brand)]/45'
          : palette.border
      } ${
        nbTool === 'eraser'
          ? 'cursor-none'
          : nbTool === 'select'
            ? 'cursor-default'
            : 'cursor-crosshair'
      } ${
        totalStreamCount === 1
          ? 'min-h-[340px] sm:min-h-[480px] h-[max(340px,calc(100%-64px))]'
          : 'min-h-[380px] sm:min-h-[520px] h-[max(380px,78%)]'
      }`}
      style={{
        backgroundColor: surface.bgHex,
        color: surface.inkHex,
        ...paperBgCss,
        touchAction: nbTool === 'select' ? 'pan-y' : 'none',
      }}
    >
      {/* Quiet Top-Right Sheet Header Meta + Quick Fresh Page / Remove Blank */}
      <div
        onPointerDown={(e) => e.stopPropagation()}
        className="absolute top-2 left-3 right-2.5 z-20 flex items-center justify-between gap-2 pointer-events-none"
      >
        <div
          className={`pointer-events-auto inline-flex items-center gap-1.5 text-[11px] font-mono tabular-nums px-2 py-0.5 rounded-md backdrop-blur-xs ${
            surface.isDark ? 'bg-black/25 text-white/70' : 'bg-white/65 text-black/60'
          }`}
        >
          <span className="font-semibold">
            {lang === 'bn' ? `পৃ. ${formatNumber(pageNum)}` : `P.${formatNumber(pageNum)}`}
          </span>
          {isBeyondBook && (
            <>
              <span aria-hidden="true">·</span>
              <span className="font-sans text-[10px]">
                {lang === 'bn' ? 'অতিরিক্ত পৃষ্ঠা' : 'Extra page'}
              </span>
            </>
          )}
        </div>

        <div className="pointer-events-auto inline-flex items-center gap-1">
          {onInsertFreshAfter && (
            <button
              type="button"
              onClick={() => onInsertFreshAfter(pageNum)}
              aria-label={lang === 'bn' ? 'এর পরে নতুন খালি পৃষ্ঠা খুলুন' : 'Open fresh page after this sheet'}
              title={lang === 'bn' ? 'পরে নতুন খালি পৃষ্ঠা খুলুন' : 'Open fresh page after this sheet'}
              className={`h-7 px-2 rounded-md inline-flex items-center gap-1 text-[11px] font-medium backdrop-blur-xs cursor-pointer transition-colors ${
                surface.isDark
                  ? 'bg-black/30 text-white/75 hover:bg-black/50 hover:text-white'
                  : 'bg-white/75 text-black/65 hover:bg-white hover:text-black border border-black/10'
              } ${FOCUS_RING}`}
            >
              <FilePlus2 className="w-3 h-3" />
              <span>{lang === 'bn' ? 'নতুন পৃষ্ঠা' : 'Fresh page'}</span>
            </button>
          )}
          {canRemoveBlank && marks.length === 0 && onRemoveBlankSheet && (
            <button
              type="button"
              onClick={() => onRemoveBlankSheet(pageNum)}
              aria-label={lang === 'bn' ? 'খালি পৃষ্ঠা সরান' : 'Remove blank page'}
              title={lang === 'bn' ? 'খালি পৃষ্ঠা সরান' : 'Remove blank page'}
              className={`w-7 h-7 rounded-md inline-flex items-center justify-center backdrop-blur-xs cursor-pointer transition-colors ${
                surface.isDark
                  ? 'bg-black/30 text-white/65 hover:text-rose-300'
                  : 'bg-white/75 text-black/50 hover:text-rose-600 border border-black/10'
              } ${FOCUS_RING}`}
            >
              <X className="w-3.5 h-3.5" />
            </button>
          )}
        </div>
      </div>

      {/* Subtle Cornell Paper Labels */}
      {paperStyle === 'cornell' && (
        <div
          aria-hidden="true"
          className="absolute inset-0 pointer-events-none select-none text-[10px] font-semibold tracking-wider opacity-35"
        >
          <span className="absolute top-10 left-3">
            {lang === 'bn' ? 'মূল প্রশ্ন / সূত্র' : 'CUES'}
          </span>
          <span className="absolute top-10 left-[28%]">
            {lang === 'bn' ? 'নোট ও সমাধান' : 'NOTES & STEPS'}
          </span>
          <span className="absolute top-[81.5%] left-3">
            {lang === 'bn' ? 'সারসংক্ষেপ' : 'SUMMARY'}
          </span>
        </div>
      )}

      {/* Empty State Guidance */}
      {visibleMarks.length === 0 && !draftPts && !draftShape && laserPoints.length === 0 && (
        <div className="absolute inset-0 pointer-events-none flex flex-col items-center justify-center px-6 text-center opacity-50 pb-14">
          <p className="text-xs sm:text-sm font-medium max-w-[300px] leading-relaxed">
            {lang === 'bn'
              ? `পৃষ্ঠা ${formatNumber(pageNum)}-এর জন্য এখানে আঁকুন, অথবা নিচে টেনে নতুন খালি পৃষ্ঠা খুলুন`
              : `Sketch or add notes on Page ${formatNumber(pageNum)}, or drag below anytime for a fresh page`}
          </p>
        </div>
      )}

      {/* Vector Strokes, Saved Shapes, Live Drafts & Ephemeral Laser Pointer */}
      <svg
        aria-hidden="true"
        viewBox="0 0 1000 1000"
        preserveAspectRatio="none"
        className="absolute inset-0 w-full h-full pointer-events-none"
      >
        {/* Saved Strokes */}
        {visibleMarks.map((mark) => {
          const r = mark.rect;
          if (!r || r.kind !== 'stroke' || !r.points?.length) return null;
          const hex = resolveMarkHex(mark);
          const displayStrokeHex =
            surface.isDark && hex === '#1C1C1E'
              ? '#F4F4F5'
              : !surface.isDark && hex === '#FFFFFF'
                ? '#1C1C1E'
                : hex;
          return (
            <path
              key={mark.id}
              d={pointsToSmoothSvgPath(r.points)}
              fill="none"
              {...getNotebookStrokeProps(
                r.pen || 'pen',
                displayStrokeHex,
                r.opacity ?? 1,
                r.strokeW ?? 4,
                surface.isDark
              )}
            />
          );
        })}

        {/* Saved Geometric Shapes */}
        {visibleShapes.map((mark) => {
          const r = mark.rect;
          if (!r) return null;
          const hex = resolveMarkHex(mark);
          const displayHex =
            surface.isDark && hex === '#1C1C1E'
              ? '#F4F4F5'
              : !surface.isDark && hex === '#FFFFFF'
                ? '#1C1C1E'
                : hex;
          return (
            <NotebookShapeSvg
              key={mark.id}
              rect={r}
              strokeHex={displayHex}
              selected={selectedShapeId === mark.id}
              onClick={
                nbTool === 'select' || nbTool === 'eraser'
                  ? (e) => {
                      e.stopPropagation();
                      onActivateSheet(pageNum);
                      if (nbTool === 'eraser') onDeleteMark(mark);
                      else onSelectShape(mark.id);
                    }
                  : undefined
              }
            />
          );
        })}

        {/* Live Freehand Stroke or Snapped Smart Shape Preview */}
        {snappedDraftShape ? (
          <NotebookShapeSvg
            rect={{ ...snappedDraftShape, strokeW: activeStrokeW, opacity: 0.9 }}
            strokeHex={effectiveHex}
          />
        ) : (
          draftPts &&
          draftPts.length > 0 &&
          (nbTool === 'pen' || nbTool === 'fountain' || nbTool === 'marker') && (
            <path
              d={pointsToSmoothSvgPath(draftPts)}
              fill="none"
              {...getNotebookStrokeProps(
                nbTool,
                effectiveHex,
                nbTool === 'marker' ? 0.45 : 1,
                activeStrokeW,
                surface.isDark
              )}
            />
          )
        )}

        {/* Live Shape Drag Preview */}
        {draftShape && (
          <NotebookShapeSvg
            rect={{
              shape: shapeKind,
              x: Math.min(draftShape.start[0], draftShape.end[0]),
              y: Math.min(draftShape.start[1], draftShape.end[1]),
              w: Math.abs(draftShape.end[0] - draftShape.start[0]),
              h: Math.abs(draftShape.end[1] - draftShape.start[1]),
              x1: draftShape.start[0],
              y1: draftShape.start[1],
              x2: draftShape.end[0],
              y2: draftShape.end[1],
              strokeW: activeStrokeW,
              opacity: 0.85,
            }}
            strokeHex={effectiveHex}
          />
        )}

        {/* Ephemeral Glowing Classroom Laser Pointer */}
        {laserPoints.length >= 2 && (
          <g>
            <path
              d={pointsToSmoothSvgPath(laserPoints.map((p) => [p.x, p.y]))}
              fill="none"
              stroke="#FF2D55"
              strokeWidth={14}
              strokeOpacity={0.28}
              strokeLinecap="round"
              strokeLinejoin="round"
            />
            <path
              d={pointsToSmoothSvgPath(laserPoints.map((p) => [p.x, p.y]))}
              fill="none"
              stroke="#FF3B30"
              strokeWidth={5.5}
              strokeOpacity={0.95}
              strokeLinecap="round"
              strokeLinejoin="round"
            />
            <circle
              cx={laserPoints[laserPoints.length - 1].x * 1000}
              cy={laserPoints[laserPoints.length - 1].y * 1000}
              r={9}
              fill="#FFFFFF"
              stroke="#FF2D55"
              strokeWidth={4}
            />
          </g>
        )}
      </svg>

      {/* Draggable, Inline-Editable Rich Note & Checklist Cards */}
      {visibleTextNotes.map((mark, index) => (
        <NotebookNoteCard
          key={mark.id}
          mark={mark}
          index={index}
          mode="canvas"
          lang={lang}
          palette={palette}
          surfaceIsDark={surface.isDark}
          noteFontSize={noteFontSize}
          highContrast={highContrast}
          canSpeak={canSpeak}
          isSpeaking={speakingId === mark.id}
          isEraserMode={nbTool === 'eraser'}
          isSelectMode={nbTool === 'select'}
          boardRef={boardRef}
          onSpeak={onSpeak}
          onUpdateMark={onUpdateMark}
          onDeleteMark={onDeleteMark}
          onFallbackSelect={onSelectMark}
          onAnnounce={onAnnounce}
          onDirtyChange={onCardDirtyChange}
          onRequestDiscard={onRequestDiscard}
          formatNumber={formatNumber}
        />
      ))}

      {/* Selected Shape Delete Chip */}
      {selectedShapeHere && (
        <div
          onPointerDown={(e) => e.stopPropagation()}
          className="absolute top-11 right-3 z-30 flex items-center gap-1.5 px-2.5 py-1.5 rounded-xl border shadow-md bg-[var(--surface)] text-[var(--ink)] border-[var(--line)]"
        >
          <span className="text-xs font-medium">
            {lang === 'bn' ? 'আকার নির্বাচিত' : 'Shape selected'}
          </span>
          <button
            type="button"
            onClick={() => {
              onDeleteMark(selectedShapeHere);
              onSelectShape(null);
            }}
            className={`h-7 px-2 rounded-lg bg-[var(--danger-bg)] text-[var(--danger)] text-xs font-semibold inline-flex items-center gap-1 cursor-pointer ${FOCUS_RING}`}
          >
            <Trash2 className="w-3.5 h-3.5" />
            <span>{lang === 'bn' ? 'মুছুন' : 'Delete'}</span>
          </button>
        </div>
      )}

      {/* Eraser Brush Ring */}
      {nbTool === 'eraser' && eraserCursor && (
        <div
          aria-hidden="true"
          className="pointer-events-none absolute -translate-x-1/2 -translate-y-1/2 rounded-full border-2 border-rose-500/90 bg-rose-500/15"
          style={{
            left: `${eraserCursor[0] * 100}%`,
            top: `${eraserCursor[1] * 100}%`,
            width: `${eraserRadiusPx * 2}px`,
            height: `${eraserRadiusPx * 2}px`,
          }}
        />
      )}
    </div>
  );
};
