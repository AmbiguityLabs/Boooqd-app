/**
 * Rich, accessible, draggable & inline-editable Note Card for the Class Notepad.
 * Supports:
 * - Drag-to-reposition on the canvas (with live pointer preview & persisted update)
 * - Direct inline editing (multi-line text, Bold/Italic toggles, Formula/Note style toggle, quick math symbols)
 * - Interactive Markdown task checkboxes (- [ ] / - [x]) with instant persistence
 * - Per-card Read Aloud (TTS), Copy, Edit, and Delete controls
 * - WCAG AA/AAA High Contrast & keyboard navigation
 */

import React, { useEffect, useRef, useState } from 'react';
import {
  Bold,
  Check,
  CheckSquare,
  Copy,
  GripVertical,
  Italic,
  Pencil,
  Sparkles,
  Square,
  Trash2,
  Volume2,
  VolumeX,
  X,
} from 'lucide-react';
import type { NormalizedRect, PageMark } from '../../../types';
import { hexToRgba, resolveMarkHex, TEACHER_INK_PRESETS, type ThemePalette } from '../types';
import {
  clamp,
  MATH_SYMBOLS,
  parseNoteLines,
  toggleChecklistLine,
  type NoteFontSize,
} from './notebookUtils';

interface NotebookNoteCardProps {
  mark: PageMark;
  index: number;
  mode: 'canvas' | 'list';
  lang: 'bn' | 'en';
  palette: ThemePalette;
  surfaceIsDark: boolean;
  noteFontSize: NoteFontSize;
  highContrast: boolean;
  canSpeak: boolean;
  isSpeaking: boolean;
  isEraserMode?: boolean;
  isSelectMode?: boolean;
  boardRef?: React.RefObject<HTMLDivElement | null>;
  onSpeak: (id: string, text: string) => void;
  onUpdateMark?: (mark: PageMark, nextRect: NormalizedRect) => void;
  onDeleteMark: (mark: PageMark) => void;
  onFallbackSelect: (mark: PageMark) => void;
  onAnnounce: (msg: string) => void;
  onDirtyChange?: (markId: string, dirty: boolean) => void;
  onRequestDiscard?: (onDiscard: () => void) => void;
  formatNumber: (n: number) => string;
}

const FOCUS_RING =
  'focus-visible:outline-hidden focus-visible:ring-2 focus-visible:ring-[var(--brand)] focus-visible:ring-offset-1';

export const NotebookNoteCard: React.FC<NotebookNoteCardProps> = ({
  mark,
  index,
  mode,
  lang,
  palette,
  surfaceIsDark,
  noteFontSize,
  highContrast,
  canSpeak,
  isSpeaking,
  isEraserMode = false,
  isSelectMode = false,
  boardRef,
  onSpeak,
  onUpdateMark,
  onDeleteMark,
  onFallbackSelect,
  onAnnounce,
  onDirtyChange,
  onRequestDiscard,
  formatNumber,
}) => {
  const r = mark.rect;
  const noteText = (r?.text || mark.note || '').trim();
  const isSticky = r?.kind === 'sticky';

  const [isEditing, setIsEditing] = useState(false);
  const [editDraft, setEditDraft] = useState(noteText);
  const [editBold, setEditBold] = useState(Boolean(r?.bold));
  const [editItalic, setEditItalic] = useState(Boolean(r?.italic));
  const [editKind, setEditKind] = useState<'text' | 'sticky'>(isSticky ? 'sticky' : 'text');
  const [copied, setCopied] = useState(false);

  // Drag state for canvas positioning
  const [dragPos, setDragPos] = useState<{ x: number; y: number } | null>(null);
  const dragSessionRef = useRef<{
    pointerId: number;
    startClientX: number;
    startClientY: number;
    originX: number;
    originY: number;
    moved: boolean;
  } | null>(null);

  const textareaRef = useRef<HTMLTextAreaElement | null>(null);

  const isDirty =
    isEditing &&
    (editDraft !== noteText ||
      editBold !== Boolean(r?.bold) ||
      editItalic !== Boolean(r?.italic) ||
      editKind !== (isSticky ? 'sticky' : 'text'));

  useEffect(() => {
    onDirtyChange?.(mark.id, isDirty);
  }, [mark.id, isDirty, onDirtyChange]);

  useEffect(() => {
    return () => {
      onDirtyChange?.(mark.id, false);
    };
  }, [mark.id, onDirtyChange]);

  useEffect(() => {
    if (isEditing) {
      window.requestAnimationFrame(() => {
        textareaRef.current?.focus({ preventScroll: true });
      });
    }
  }, [isEditing]);

  if (!r) return null;

  const inkHex = resolveMarkHex(mark);
  const accentHex = inkHex === '#1C1C1E' || inkHex === '#FFFFFF' ? '#0F5E54' : inkHex;

  const resolveInkLabel = () => {
    const found = TEACHER_INK_PRESETS.find((p) => p.hex.toUpperCase() === inkHex.toUpperCase());
    if (!found) return lang === 'bn' ? 'কালি' : 'Ink';
    return lang === 'bn' ? found.labelBn : found.labelEn;
  };

  const cardStyle: React.CSSProperties = highContrast
    ? {
        backgroundColor: surfaceIsDark ? '#09090B' : '#FFFFFF',
        borderColor: surfaceIsDark ? '#E4E4E7' : '#0F172A',
        color: surfaceIsDark ? '#FAFAFA' : '#09090B',
        borderWidth: '2px',
      }
    : isSticky
      ? {
          backgroundColor: surfaceIsDark
            ? 'rgba(42, 37, 24, 0.95)'
            : 'rgba(255, 250, 232, 0.96)',
          borderColor: surfaceIsDark
            ? 'rgba(245, 195, 76, 0.42)'
            : 'rgba(180, 130, 24, 0.35)',
          color: surfaceIsDark ? '#FEFCE8' : '#231D0F',
          borderWidth: '1px',
        }
      : {
          backgroundColor: surfaceIsDark
            ? 'rgba(22, 25, 31, 0.95)'
            : 'rgba(255, 255, 255, 0.95)',
          borderColor: hexToRgba(accentHex, surfaceIsDark ? 0.5 : 0.35),
          color: surfaceIsDark ? '#F4F4F5' : '#18181B',
          borderWidth: '1px',
        };

  const openEditor = () => {
    if (!onUpdateMark) {
      onFallbackSelect(mark);
      return;
    }
    setEditDraft(noteText);
    setEditBold(Boolean(r.bold));
    setEditItalic(Boolean(r.italic));
    setEditKind(isSticky ? 'sticky' : 'text');
    setIsEditing(true);
  };

  const requestCancelEdit = () => {
    if (isDirty && onRequestDiscard) {
      onRequestDiscard(() => setIsEditing(false));
      return;
    }
    setIsEditing(false);
  };

  const handleSaveEdit = () => {
    const trimmed = editDraft.trim();
    if (!trimmed) {
      requestCancelEdit();
      return;
    }
    onUpdateMark?.(mark, {
      ...r,
      kind: editKind,
      text: trimmed,
      bold: editBold,
      italic: editItalic,
    });
    setIsEditing(false);
    onAnnounce(lang === 'bn' ? 'নোট আপডেট করা হয়েছে' : 'Note updated');
  };

  const insertSymbol = (sym: string) => {
    const el = textareaRef.current;
    if (!el) {
      setEditDraft((prev) => `${prev}${sym}`);
      return;
    }
    const start = el.selectionStart ?? editDraft.length;
    const end = el.selectionEnd ?? editDraft.length;
    const next = editDraft.slice(0, start) + sym + editDraft.slice(end);
    setEditDraft(next);
    window.requestAnimationFrame(() => {
      el.focus();
      el.setSelectionRange(start + sym.length, start + sym.length);
    });
  };

  const handleToggleCheckbox = (lineIndex: number) => {
    if (!onUpdateMark) return;
    const nextText = toggleChecklistLine(noteText, lineIndex);
    if (nextText === noteText) return;
    onUpdateMark(mark, { ...r, text: nextText });
    onAnnounce(lang === 'bn' ? 'চেকলিস্ট আপডেট হয়েছে' : 'Checklist item updated');
  };

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(noteText);
      setCopied(true);
      onAnnounce(lang === 'bn' ? 'নোট কপি করা হয়েছে' : 'Note copied to clipboard');
      window.setTimeout(() => setCopied(false), 1600);
    } catch {
      // Ignore clipboard permission errors
    }
  };

  // Drag handlers for canvas repositioning
  const startDrag = (e: React.PointerEvent<HTMLElement>) => {
    if (mode !== 'canvas' || isEditing || !onUpdateMark || !boardRef?.current) return;
    if (e.button !== 0 && e.pointerType === 'mouse') return;
    e.stopPropagation();
    e.currentTarget.setPointerCapture(e.pointerId);
    dragSessionRef.current = {
      pointerId: e.pointerId,
      startClientX: e.clientX,
      startClientY: e.clientY,
      originX: clamp(r.x, 0.02, 0.65),
      originY: clamp(r.y, 0.02, 0.85),
      moved: false,
    };
  };

  const moveDrag = (e: React.PointerEvent<HTMLElement>) => {
    const session = dragSessionRef.current;
    if (!session || session.pointerId !== e.pointerId || !boardRef?.current) return;
    e.stopPropagation();
    const rect = boardRef.current.getBoundingClientRect();
    const dx = (e.clientX - session.startClientX) / Math.max(1, rect.width);
    const dy = (e.clientY - session.startClientY) / Math.max(1, rect.height);
    if (!session.moved && Math.hypot(e.clientX - session.startClientX, e.clientY - session.startClientY) > 4) {
      session.moved = true;
    }
    if (session.moved) {
      setDragPos({
        x: clamp(session.originX + dx, 0.02, 0.62),
        y: clamp(session.originY + dy, 0.02, 0.86),
      });
    }
  };

  const endDrag = (e: React.PointerEvent<HTMLElement>) => {
    const session = dragSessionRef.current;
    if (!session || session.pointerId !== e.pointerId) return;
    e.stopPropagation();
    try {
      e.currentTarget.releasePointerCapture(e.pointerId);
    } catch {
      // Ignore
    }
    dragSessionRef.current = null;
    if (session.moved && dragPos && onUpdateMark) {
      onUpdateMark(mark, { ...r, x: dragPos.x, y: dragPos.y });
      onAnnounce(lang === 'bn' ? 'নোটের অবস্থান সংরক্ষিত হয়েছে' : 'Note position updated');
    }
    setDragPos(null);
  };

  const parsedLines = parseNoteLines(noteText);
  const posX = dragPos ? dragPos.x : clamp(r.x, 0.02, 0.62);
  const posY = dragPos ? dragPos.y : clamp(r.y, 0.02, 0.85);
  const widthPct = clamp((r.w || 0.78) * 100, 38, 92);

  const canvasPositionStyle: React.CSSProperties =
    mode === 'canvas'
      ? {
          left: `${posX * 100}%`,
          top: `${posY * 100}%`,
          width: `min(${widthPct}%, calc(100% - ${posX * 100}% - 12px))`,
          zIndex: isEditing ? 30 : dragPos ? 25 : 10,
        }
      : {};

  return (
    <div
      role="group"
      tabIndex={isEditing ? -1 : 0}
      aria-label={
        lang === 'bn'
          ? `নোট ${formatNumber(index + 1)}: ${noteText}`
          : `Note ${index + 1}: ${noteText}`
      }
      onPointerDown={(e) => {
        e.stopPropagation();
        if (mode === 'canvas' && isSelectMode && !isEditing) {
          startDrag(e);
        }
      }}
      onPointerMove={mode === 'canvas' && isSelectMode ? moveDrag : undefined}
      onPointerUp={mode === 'canvas' && isSelectMode ? endDrag : undefined}
      onPointerCancel={mode === 'canvas' && isSelectMode ? endDrag : undefined}
      onClick={(e) => {
        e.stopPropagation();
        if (isEditing) return;
        if (isEraserMode) onDeleteMark(mark);
      }}
      onDoubleClick={(e) => {
        e.stopPropagation();
        if (!isEraserMode && !isEditing) openEditor();
      }}
      onKeyDown={(e) => {
        if (isEditing || e.target !== e.currentTarget) return;
        if (e.key === 'Enter' || e.key === ' ') {
          e.preventDefault();
          e.stopPropagation();
          if (isEraserMode) onDeleteMark(mark);
          else openEditor();
        } else if (e.key === 'Delete' || e.key === 'Backspace') {
          e.preventDefault();
          e.stopPropagation();
          onDeleteMark(mark);
        }
      }}
      className={`group rounded-xl shadow-sm transition-shadow motion-reduce:transition-none ${
        mode === 'canvas' ? 'absolute' : 'relative w-full'
      } ${dragPos ? 'shadow-lg ring-2 ring-[var(--brand)]' : 'hover:shadow-md'} ${FOCUS_RING}`}
      style={{
        ...cardStyle,
        ...canvasPositionStyle,
      }}
    >
      {/* Compact Card Header: Grip Handle (Canvas) + Metadata + Action Controls */}
      <div
        className={`px-2.5 pt-2 pb-1 flex items-center justify-between gap-2 ${
          mode === 'canvas' ? 'border-b border-black/[0.06] dark:border-white/[0.08]' : ''
        }`}
      >
        <div className="inline-flex items-center gap-1.5 min-w-0 text-[11px] opacity-75">
          {mode === 'canvas' && onUpdateMark && !isEditing && (
            <button
              type="button"
              onPointerDown={startDrag}
              onPointerMove={moveDrag}
              onPointerUp={endDrag}
              onPointerCancel={endDrag}
              aria-label={lang === 'bn' ? 'টেনে নোট সরান' : 'Drag to move note'}
              title={lang === 'bn' ? 'টেনে সরান' : 'Drag to move'}
              className={`w-6 h-6 -ml-1 rounded-md inline-flex items-center justify-center cursor-grab active:cursor-grabbing touch-none ${palette.hoverBg} ${FOCUS_RING}`}
            >
              <GripVertical className="w-3.5 h-3.5" />
            </button>
          )}
          <span className="font-mono tabular-nums font-semibold">
            {String(index + 1).padStart(2, '0')}
          </span>
          <span aria-hidden="true">·</span>
          <span className="truncate">
            {isSticky
              ? lang === 'bn'
                ? 'সূত্র / মূল পয়েন্ট'
                : 'Key Card'
              : resolveInkLabel()}
          </span>
        </div>

        {!isEditing && (
          <div
            className="inline-flex items-center gap-0.5 shrink-0"
            onClick={(e) => e.stopPropagation()}
          >
            {canSpeak && (
              <button
                type="button"
                onClick={() => onSpeak(mark.id, noteText)}
                aria-pressed={isSpeaking}
                aria-label={
                  isSpeaking
                    ? lang === 'bn'
                      ? 'পড়া থামান'
                      : 'Stop reading aloud'
                    : lang === 'bn'
                      ? 'পড়ে শোনান'
                      : 'Read aloud'
                }
                title={isSpeaking ? (lang === 'bn' ? 'থামান' : 'Stop') : lang === 'bn' ? 'শুনুন' : 'Listen'}
                className={`w-7 h-7 rounded-md inline-flex items-center justify-center cursor-pointer ${
                  isSpeaking ? 'bg-[var(--brand)] text-[var(--brand-ink)]' : palette.hoverBg
                } ${FOCUS_RING}`}
              >
                {isSpeaking ? <VolumeX className="w-3.5 h-3.5" /> : <Volume2 className="w-3.5 h-3.5" />}
              </button>
            )}
            <button
              type="button"
              onClick={handleCopy}
              aria-label={lang === 'bn' ? 'নোট কপি করুন' : 'Copy note'}
              title={copied ? (lang === 'bn' ? 'কপি হয়েছে' : 'Copied') : lang === 'bn' ? 'কপি' : 'Copy'}
              className={`w-7 h-7 rounded-md inline-flex items-center justify-center cursor-pointer ${palette.hoverBg} ${FOCUS_RING}`}
            >
              {copied ? <Check className="w-3.5 h-3.5 text-[var(--ok)]" /> : <Copy className="w-3.5 h-3.5" />}
            </button>
            <button
              type="button"
              onClick={openEditor}
              aria-label={lang === 'bn' ? 'নোট সম্পাদনা করুন' : 'Edit note'}
              title={lang === 'bn' ? 'সম্পাদনা' : 'Edit'}
              className={`w-7 h-7 rounded-md inline-flex items-center justify-center cursor-pointer ${palette.hoverBg} ${FOCUS_RING}`}
            >
              <Pencil className="w-3.5 h-3.5" />
            </button>
            <button
              type="button"
              onClick={() => onDeleteMark(mark)}
              aria-label={lang === 'bn' ? 'নোট মুছুন' : 'Delete note'}
              title={lang === 'bn' ? 'মুছুন' : 'Delete'}
              className={`w-7 h-7 rounded-md inline-flex items-center justify-center text-[var(--danger)] hover:bg-[var(--danger-bg)] cursor-pointer ${FOCUS_RING}`}
            >
              <Trash2 className="w-3.5 h-3.5" />
            </button>
          </div>
        )}
      </div>

      {/* Card Body: Inline Rich Editor OR Rendered Multi-Line + Checklist Content */}
      <div className="px-3 py-2">
        {isEditing ? (
          <div className="space-y-2" onClick={(e) => e.stopPropagation()}>
            <textarea
              ref={textareaRef}
              value={editDraft}
              onChange={(e) => setEditDraft(e.target.value)}
              onKeyDown={(e) => {
                if ((e.metaKey || e.ctrlKey) && e.key === 'Enter') {
                  e.preventDefault();
                  handleSaveEdit();
                } else if (e.key === 'Escape') {
                  e.preventDefault();
                  e.stopPropagation();
                  requestCancelEdit();
                }
              }}
              rows={3}
              maxLength={1000}
              aria-label={lang === 'bn' ? 'নোট সম্পাদনা টেক্সট' : 'Edit note text'}
              className={`w-full rounded-lg border px-2.5 py-2 bg-transparent text-sm leading-relaxed resize-y min-h-[76px] ${palette.border} ${FOCUS_RING}`}
            />

            {/* Quick Math Symbol Strip */}
            <div className="flex items-center gap-1 overflow-x-auto no-scrollbar pb-0.5">
              {MATH_SYMBOLS.slice(0, 14).map((sym) => (
                <button
                  key={sym}
                  type="button"
                  onClick={() => insertSymbol(sym)}
                  className={`h-7 min-w-7 px-1.5 rounded-md border text-xs font-mono cursor-pointer shrink-0 ${palette.border} ${palette.hoverBg} ${FOCUS_RING}`}
                >
                  {sym}
                </button>
              ))}
            </div>

            {/* Formatting & Save Controls */}
            <div className="flex flex-wrap items-center justify-between gap-1.5">
              <div className="inline-flex items-center gap-1">
                <button
                  type="button"
                  onClick={() => setEditBold((v) => !v)}
                  aria-pressed={editBold}
                  aria-label={lang === 'bn' ? 'বোল্ড' : 'Bold'}
                  className={`w-8 h-8 rounded-md inline-flex items-center justify-center cursor-pointer ${
                    editBold ? 'bg-[var(--brand)] text-[var(--brand-ink)]' : palette.hoverBg
                  } ${FOCUS_RING}`}
                >
                  <Bold className="w-3.5 h-3.5" />
                </button>
                <button
                  type="button"
                  onClick={() => setEditItalic((v) => !v)}
                  aria-pressed={editItalic}
                  aria-label={lang === 'bn' ? 'ইটালিক' : 'Italic'}
                  className={`w-8 h-8 rounded-md inline-flex items-center justify-center cursor-pointer ${
                    editItalic ? 'bg-[var(--brand)] text-[var(--brand-ink)]' : palette.hoverBg
                  } ${FOCUS_RING}`}
                >
                  <Italic className="w-3.5 h-3.5" />
                </button>
                <button
                  type="button"
                  onClick={() => setEditKind((k) => (k === 'sticky' ? 'text' : 'sticky'))}
                  aria-pressed={editKind === 'sticky'}
                  className={`h-8 px-2 rounded-md border inline-flex items-center gap-1 text-[11px] font-medium cursor-pointer ${
                    editKind === 'sticky'
                      ? 'border-[var(--brand)] bg-[var(--brand)]/12 text-[var(--brand)]'
                      : `${palette.border} ${palette.hoverBg}`
                  } ${FOCUS_RING}`}
                >
                  <Sparkles className="w-3 h-3" />
                  <span>{lang === 'bn' ? 'হাইলাইট কার্ড' : 'Key card'}</span>
                </button>
              </div>

              <div className="inline-flex items-center gap-1.5">
                <button
                  type="button"
                  onClick={requestCancelEdit}
                  className={`h-8 px-2.5 rounded-lg border text-xs font-medium inline-flex items-center gap-1 cursor-pointer ${palette.border} ${palette.hoverBg} ${FOCUS_RING}`}
                >
                  <X className="w-3.5 h-3.5" />
                  <span>{lang === 'bn' ? 'বাতিল' : 'Cancel'}</span>
                </button>
                <button
                  type="button"
                  onClick={handleSaveEdit}
                  className={`h-8 px-3 rounded-lg bg-[var(--brand)] text-[var(--brand-ink)] text-xs font-semibold inline-flex items-center gap-1 cursor-pointer ${FOCUS_RING}`}
                >
                  <Check className="w-3.5 h-3.5" />
                  <span>{lang === 'bn' ? 'সংরক্ষণ' : 'Save'}</span>
                </button>
              </div>
            </div>
          </div>
        ) : (
          <div
            className="space-y-1 break-words leading-relaxed"
            style={{
              fontSize: `${noteFontSize}px`,
              fontWeight: r.bold ? 700 : 500,
              fontStyle: r.italic ? 'italic' : 'normal',
            }}
          >
            {parsedLines.map((line) =>
              line.isTask ? (
                <button
                  key={line.index}
                  type="button"
                  onClick={(e) => {
                    e.stopPropagation();
                    handleToggleCheckbox(line.index);
                  }}
                  aria-pressed={line.checked}
                  className={`w-full text-left flex items-start gap-2 py-0.5 rounded-md cursor-pointer ${FOCUS_RING}`}
                >
                  {line.checked ? (
                    <CheckSquare className="w-4 h-4 mt-0.5 shrink-0 text-[var(--brand)]" />
                  ) : (
                    <Square className="w-4 h-4 mt-0.5 shrink-0 opacity-60" />
                  )}
                  <span className={line.checked ? 'line-through opacity-60' : ''}>
                    {line.content}
                  </span>
                </button>
              ) : (
                <p key={line.index} className={line.content === '' ? 'h-2' : ''}>
                  {line.content}
                </p>
              )
            )}
          </div>
        )}
      </div>
    </div>
  );
};
