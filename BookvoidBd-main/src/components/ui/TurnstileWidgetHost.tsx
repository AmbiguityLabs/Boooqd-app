import React, { useEffect, useRef, useState } from 'react';
import { ShieldCheck, X } from 'lucide-react';
import { useI18n } from '../../context/I18nContext';
import {
  cancelActiveTurnstile,
  notifyTurnstileInteractive,
  registerTurnstileContainer,
  subscribeTurnstileChallenge,
  type TurnstileChallengeState,
} from '../../utils/turnstile';
import { IconButton } from './IconButton';

/**
 * Dedicated frontend mount & dialog host for Cloudflare Turnstile.
 * Stays visually silent while Turnstile runs background checks, and smoothly
 * surfaces a themed dialog around the active widget slot whenever Cloudflare
 * presents an interactive challenge.
 */
export const TurnstileWidgetHost: React.FC = () => {
  const { t } = useI18n();
  const slotRef = useRef<HTMLDivElement | null>(null);
  const [state, setState] = useState<TurnstileChallengeState>({
    active: false,
    interactive: false,
    action: 'download',
  });

  // Subscribe to global Turnstile challenge lifecycle
  useEffect(() => subscribeTurnstileChallenge(setState), []);

  // Register the persistent DOM mount target once so iframes never reparent mid-challenge
  useEffect(() => {
    const el = slotRef.current;
    if (!el) return;
    return registerTurnstileContainer(el);
  }, []);

  // Detect visible Cloudflare iframes (supports Managed / Always-visible widgets as well as interaction-only)
  useEffect(() => {
    const el = slotRef.current;
    if (!el || !state.active || state.interactive) return;

    let rafId = 0;

    const inspectWidgetVisibility = () => {
      const iframe = el.querySelector('iframe');
      if (!iframe) return;
      const rect = iframe.getBoundingClientRect();
      const style = window.getComputedStyle(iframe);
      if (
        rect.width >= 40 &&
        rect.height >= 40 &&
        style.display !== 'none' &&
        style.visibility !== 'hidden'
      ) {
        notifyTurnstileInteractive();
      }
    };

    const scheduleCheck = () => {
      if (rafId) window.cancelAnimationFrame(rafId);
      rafId = window.requestAnimationFrame(inspectWidgetVisibility);
    };

    const resizeObserver =
      typeof ResizeObserver !== 'undefined' ? new ResizeObserver(scheduleCheck) : null;

    const attachToChildren = () => {
      resizeObserver?.disconnect();
      resizeObserver?.observe(el);
      el.querySelectorAll('iframe, div').forEach((node) => {
        resizeObserver?.observe(node);
      });
      scheduleCheck();
    };

    const mutationObserver = new MutationObserver(attachToChildren);
    mutationObserver.observe(el, {
      childList: true,
      subtree: true,
      attributes: true,
      attributeFilter: ['style', 'class', 'width', 'height'],
    });

    attachToChildren();

    return () => {
      if (rafId) window.cancelAnimationFrame(rafId);
      mutationObserver.disconnect();
      resizeObserver?.disconnect();
    };
  }, [state.active, state.interactive]);

  const isInteractive = state.active && state.interactive;

  // Lock page scroll & handle Escape while an interactive Cloudflare widget is displayed
  useEffect(() => {
    if (!isInteractive) return;

    const prevOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';

    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        cancelActiveTurnstile();
      }
    };
    window.addEventListener('keydown', onKeyDown);

    return () => {
      document.body.style.overflow = prevOverflow;
      window.removeEventListener('keydown', onKeyDown);
    };
  }, [isInteractive]);

  const subtitle =
    state.action === 'read'
      ? t.security.subtitleRead
      : state.action === 'upload'
      ? t.security.subtitleUpload
      : t.security.subtitleDownload;

  const wrapperClass = !state.active
    ? 'fixed -left-[9999px] -top-[9999px] w-px h-px overflow-hidden opacity-0 pointer-events-none'
    : isInteractive
    ? 'fixed inset-0 z-[120] flex items-end sm:items-center justify-center p-0 sm:p-4 bg-black/60 backdrop-blur-xs pointer-events-auto animate-backdrop-in'
    : 'fixed inset-0 z-[120] flex items-center justify-center p-4 pointer-events-none opacity-0';

  return (
    <div
      role={isInteractive ? 'dialog' : undefined}
      aria-modal={isInteractive ? true : undefined}
      aria-labelledby={isInteractive ? 'cf-turnstile-dialog-title' : undefined}
      aria-hidden={!isInteractive}
      className={wrapperClass}
    >
      {isInteractive && (
        <div
          className="absolute inset-0"
          onClick={cancelActiveTurnstile}
          aria-hidden="true"
        />
      )}

      <div
        className={`relative z-10 w-full sm:max-w-[380px] bg-[var(--surface)] text-[var(--ink)] rounded-t-2xl sm:rounded-2xl shadow-[var(--shadow-elevated)] border border-[var(--line)] overflow-hidden ${
          isInteractive ? 'animate-sheet-up sm:animate-scale-in' : ''
        }`}
      >
        {isInteractive && (
          <>
            {/* Mobile sheet handle */}
            <div className="sm:hidden flex justify-center pt-2.5 pb-1">
              <div className="w-10 h-1 bg-[var(--line)] rounded-full" />
            </div>

            {/* Header */}
            <div className="flex items-center justify-between px-4 sm:px-5 py-3 border-b border-[var(--line-subtle)]">
              <div className="flex items-center gap-2 min-w-0">
                <ShieldCheck className="w-4 h-4 shrink-0 text-[var(--brand)]" aria-hidden="true" />
                <h3
                  id="cf-turnstile-dialog-title"
                  className="text-base font-display font-bold text-[var(--ink)] truncate"
                >
                  {t.security.title}
                </h3>
              </div>
              <IconButton
                icon={<X className="w-4 h-4" />}
                aria-label={t.states.close}
                onClick={cancelActiveTurnstile}
              />
            </div>
          </>
        )}

        {/* Body containing the persistent Cloudflare Turnstile mount slot */}
        <div className="px-4 py-4 sm:px-5 sm:py-5 flex flex-col gap-3.5">
          {isInteractive && (
            <p className="text-xs sm:text-sm text-[var(--muted)] leading-relaxed">
              {subtitle}
            </p>
          )}

          <div
            className={
              isInteractive
                ? 'w-full min-h-[84px] rounded-xl bg-[var(--surface-subtle)]/70 px-3 py-2.5 flex items-center justify-center overflow-x-auto'
                : 'min-w-[300px] min-h-[65px] flex items-center justify-center'
            }
          >
            <div
              id="cf-turnstile-slot"
              ref={slotRef}
              className="flex items-center justify-center min-h-[65px]"
            />
          </div>

          {isInteractive && (
            <div className="flex items-center justify-between gap-3 pt-0.5">
              <span className="text-[11px] text-[var(--text-muted)] truncate">
                {t.security.protectedBy}
              </span>
              <button
                type="button"
                onClick={cancelActiveTurnstile}
                className="shrink-0 px-3.5 py-2 rounded-lg text-xs font-medium text-[var(--muted)] hover:text-[var(--ink)] hover:bg-[var(--surface-subtle)] transition-colors cursor-pointer"
              >
                {t.security.cancel}
              </button>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
