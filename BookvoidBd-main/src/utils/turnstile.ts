/**
 * Cloudflare Turnstile Helper
 * Sitekey: import.meta.env.VITE_TURNSTILE_SITEKEY || '0x4AAAAAAFn18Pcbur-M0UOb'
 * Runs silently when possible and reveals the frontend TurnstileWidgetHost
 * whenever Cloudflare throws a visible/interactive widget.
 */

import { WorkerApiError } from '../api/worker';
import { getActiveLang } from './errorMessage';

export type TurnstileAction = 'download' | 'read' | 'upload';

export interface TurnstileChallengeState {
  active: boolean;
  interactive: boolean;
  action: TurnstileAction;
}

declare global {
  interface Window {
    turnstile?: {
      render: (
        container: string | HTMLElement,
        options: {
          sitekey: string;
          size?: 'normal' | 'compact' | 'invisible' | 'flexible';
          appearance?: 'always' | 'execute' | 'interaction-only';
          callback?: (token: string) => void;
          'error-callback'?: (errorCode: string) => void;
          'expired-callback'?: () => void;
          'before-interactive-callback'?: () => void;
          'after-interactive-callback'?: () => void;
          action?: string;
          theme?: 'light' | 'dark' | 'auto';
          language?: string;
          [key: string]: any;
        }
      ) => string;
      reset: (widgetId: string) => void;
      remove: (widgetId: string) => void;
      execute: (container?: string | HTMLElement, options?: any) => void;
    };
  }
}

const TURNSTILE_SITEKEY =
  (typeof import.meta !== 'undefined' && import.meta.env && import.meta.env.VITE_TURNSTILE_SITEKEY) ||
  '0x4AAAAAAFn18Pcbur-M0UOb';

const INITIAL_TIMEOUT_MS = 25_000;
const INTERACTIVE_TIMEOUT_MS = 120_000;

let scriptLoadingPromise: Promise<void> | null = null;
let turnstileQueue: Promise<void> = Promise.resolve();

let registeredHostContainer: HTMLElement | null = null;
let activeCancelHandler: (() => void) | null = null;
let challengeState: TurnstileChallengeState = {
  active: false,
  interactive: false,
  action: 'download',
};
const stateListeners = new Set<(state: TurnstileChallengeState) => void>();

function emitState(next: TurnstileChallengeState) {
  challengeState = next;
  for (const listener of stateListeners) {
    try {
      listener(challengeState);
    } catch {
      // Ignore subscriber errors
    }
  }
}

export function subscribeTurnstileChallenge(
  listener: (state: TurnstileChallengeState) => void
): () => void {
  stateListeners.add(listener);
  listener(challengeState);
  return () => {
    stateListeners.delete(listener);
  };
}

export function registerTurnstileContainer(el: HTMLElement | null): () => void {
  registeredHostContainer = el;
  return () => {
    if (registeredHostContainer === el) {
      registeredHostContainer = null;
    }
  };
}

export function notifyTurnstileInteractive(): void {
  if (challengeState.active && !challengeState.interactive) {
    emitState({ ...challengeState, interactive: true });
  }
}

export function cancelActiveTurnstile(): void {
  activeCancelHandler?.();
}

/**
 * Ensures the Cloudflare Turnstile script is loaded in the DOM
 */
function ensureTurnstileLoaded(): Promise<void> {
  if (typeof window === 'undefined') return Promise.resolve();

  if (window.turnstile) {
    return Promise.resolve();
  }

  if (scriptLoadingPromise) {
    return scriptLoadingPromise;
  }

  scriptLoadingPromise = new Promise<void>((resolve) => {
    const existing = document.querySelector('script[src*="turnstile"]');
    if (existing) {
      const checkInterval = setInterval(() => {
        if (window.turnstile) {
          clearInterval(checkInterval);
          resolve();
        }
      }, 50);
      setTimeout(() => {
        clearInterval(checkInterval);
        resolve();
      }, 5000);
      return;
    }

    const script = document.createElement('script');
    script.src = 'https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit';
    script.async = true;
    script.defer = true;

    script.onload = () => {
      const checkInterval = setInterval(() => {
        if (window.turnstile) {
          clearInterval(checkInterval);
          resolve();
        }
      }, 50);
      setTimeout(() => {
        clearInterval(checkInterval);
        resolve();
      }, 4000);
    };

    script.onerror = () => {
      console.warn('Cloudflare Turnstile script load issue.');
      resolve();
    };

    document.head.appendChild(script);
  });

  return scriptLoadingPromise;
}

function getFallbackTurnstileContainer(): HTMLElement {
  let el = document.getElementById('cf-turnstile-wrapper');
  if (!el) {
    el = document.createElement('div');
    el.id = 'cf-turnstile-wrapper';
    el.style.position = 'fixed';
    el.style.bottom = '16px';
    el.style.right = '16px';
    el.style.zIndex = '999999';
    document.body.appendChild(el);
  }
  return el;
}

function getTurnstileContainer(): HTMLElement {
  if (registeredHostContainer && registeredHostContainer.isConnected) {
    return registeredHostContainer;
  }
  return getFallbackTurnstileContainer();
}

/**
 * Acquire a fresh Turnstile verification token.
 * Runs invisibly when Cloudflare auto-passes, and promotes the frontend
 * TurnstileWidgetHost dialog whenever Cloudflare throws a widget.
 */
export function getTurnstileToken(
  action: TurnstileAction = 'download',
  sitekeyOverride?: string,
  signal?: AbortSignal
): Promise<string> {
  if (typeof window === 'undefined') return Promise.resolve('');
  if (signal?.aborted) {
    return Promise.reject(new DOMException('Aborted', 'AbortError'));
  }

  const run = async (): Promise<string> => {
    if (signal?.aborted) {
      throw new DOMException('Aborted', 'AbortError');
    }

    emitState({ active: true, interactive: false, action });

    try {
      await ensureTurnstileLoaded();
      if (signal?.aborted) {
        throw new DOMException('Aborted', 'AbortError');
      }

      if (!window.turnstile) {
        const lang = getActiveLang();
        throw new WorkerApiError(
          403,
          lang === 'bn'
            ? 'টার্নস্টাইল স্ক্রিপ্ট লোড করা যায়নি। ইন্টারনেট সংযোগ পরীক্ষা করুন।'
            : 'Could not load security verification. Please check your connection.'
        );
      }

      const activeSitekey = (sitekeyOverride && sitekeyOverride.trim()) || TURNSTILE_SITEKEY;
      const container = getTurnstileContainer();

      return await new Promise<string>((resolve, reject) => {
        const turnstile = window.turnstile;
        if (!turnstile) {
          const lang = getActiveLang();
          reject(
            new WorkerApiError(
              403,
              lang === 'bn'
                ? 'টার্নস্টাইল ভেরিফিকেশন সিস্টেম প্রস্তুত নয়।'
                : 'Security verification system is not ready.'
            )
          );
          return;
        }

        let widgetId: string | null = null;
        let isSettled = false;
        let timerId: number | null = null;

        const armTimeout = (ms: number) => {
          if (timerId !== null) {
            window.clearTimeout(timerId);
          }
          timerId = window.setTimeout(() => {
            if (!isSettled) {
              isSettled = true;
              cleanup();
              const lang = getActiveLang();
              reject(
                new WorkerApiError(
                  403,
                  lang === 'bn'
                    ? 'নিরাপত্তা যাচাইয়ের সময় শেষ হয়ে গেছে, অনুগ্রহ করে আবার চেষ্টা করুন।'
                    : 'Security verification timed out. Please try again.'
                )
              );
            }
          }, ms);
        };

        const cleanup = () => {
          if (timerId !== null) {
            window.clearTimeout(timerId);
            timerId = null;
          }
          signal?.removeEventListener('abort', onAbort);
          if (activeCancelHandler === onAbort) {
            activeCancelHandler = null;
          }
          if (widgetId && window.turnstile) {
            try {
              window.turnstile.remove(widgetId);
            } catch {}
          }
          container.innerHTML = '';
        };

        const onAbort = () => {
          if (!isSettled) {
            isSettled = true;
            cleanup();
            reject(new DOMException('Aborted', 'AbortError'));
          }
        };

        activeCancelHandler = onAbort;

        if (signal) {
          if (signal.aborted) {
            onAbort();
            return;
          }
          signal.addEventListener('abort', onAbort, { once: true });
        }

        armTimeout(INITIAL_TIMEOUT_MS);

        const isDark =
          typeof document !== 'undefined' && document.documentElement.classList.contains('dark');
        const lang = getActiveLang();

        const promoteToInteractive = () => {
          if (isSettled) return;
          notifyTurnstileInteractive();
          armTimeout(INTERACTIVE_TIMEOUT_MS);
        };

        try {
          widgetId = turnstile.render(container, {
            sitekey: activeSitekey,
            appearance: 'interaction-only',
            size: 'normal',
            theme: isDark ? 'dark' : 'light',
            language: lang === 'bn' ? 'bn' : 'en',
            action,
            'before-interactive-callback': () => {
              promoteToInteractive();
            },
            'after-interactive-callback': () => {
              // Keep settled cleanup handling the close smoothly
            },
            callback: (token: string) => {
              if (!isSettled) {
                isSettled = true;
                cleanup();
                resolve(token);
              }
            },
            'error-callback': (code: string) => {
              if (!isSettled) {
                isSettled = true;
                cleanup();
                console.warn('Turnstile challenge returned code:', code);
                const curLang = getActiveLang();
                let message =
                  curLang === 'bn'
                    ? `নিরাপত্তা যাচাই ব্যর্থ হয়েছে (Code ${code})। অনুগ্রহ করে আবার চেষ্টা করুন।`
                    : `Security verification failed (Code ${code}). Please try again.`;
                if (String(code) === '110200') {
                  message =
                    curLang === 'bn'
                      ? 'এই ডোমেইনটি Turnstile-এ অনুমোদিত নয় (Error 110200)। Turnstile সেটিংসে boooqd.com যোগ করুন।'
                      : 'This domain is not allowed in Turnstile (Error 110200). Add boooqd.com to Turnstile allowed hostnames.';
                }
                reject(new WorkerApiError(403, message));
              }
            },
            'expired-callback': () => {
              if (!isSettled && widgetId && window.turnstile) {
                try {
                  window.turnstile.reset(widgetId);
                  armTimeout(INTERACTIVE_TIMEOUT_MS);
                } catch {}
              }
            },
          });
        } catch {
          if (!isSettled) {
            isSettled = true;
            cleanup();
            const curLang = getActiveLang();
            reject(
              new WorkerApiError(
                403,
                curLang === 'bn'
                  ? 'নিরাপত্তা যাচাই সম্পন্ন করা যায়নি। অনুগ্রহ করে আবার চেষ্টা করুন।'
                  : 'Could not complete security verification. Please try again.'
              )
            );
          }
        }
      });
    } finally {
      emitState({ active: false, interactive: false, action });
    }
  };

  const result = turnstileQueue.then(run, run);
  turnstileQueue = result.then(
    () => undefined,
    () => undefined
  );
  return result;
}
