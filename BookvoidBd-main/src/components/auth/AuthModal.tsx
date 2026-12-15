/**
 * Google Reader Access Modal
 * Uses domain-direct Google Identity Services (signInWithIdToken) when Google Client ID
 * is configured so Google displays the app's own domain instead of the Supabase URL.
 * Falls back cleanly to Supabase Google OAuth (PKCE) when GIS is unconfigured or blocked.
 */

import React, { useState, useEffect, useRef, useCallback } from 'react';
import { useAuth } from '../../context/AuthContext';
import { useI18n } from '../../context/I18nContext';
import { useTheme } from '../../context/ThemeContext';
import { useAppConfig } from '../../context/AppConfigContext';
import { useNavigationGuard } from '../../context/NavigationGuardContext';
import { resolveGoogleClientId } from '../../api/config';
import {
  createGoogleNoncePair,
  ensureGoogleIdentityLoaded,
  type GoogleCredentialResponse,
} from '../../utils/googleAuth';
import { BrandLogo } from '../ui/BrandLogo';
import { navigate } from '../../utils/router';

const GoogleMark: React.FC<{ className?: string }> = ({ className = 'w-5 h-5' }) => (
  <svg className={className} viewBox="0 0 24 24" aria-hidden="true">
    <path
      fill="#4285F4"
      d="M23.49 12.27c0-.79-.07-1.54-.2-2.27H12v4.3h6.44a5.5 5.5 0 0 1-2.39 3.61v3h3.87c2.26-2.08 3.57-5.15 3.57-8.64z"
    />
    <path
      fill="#34A853"
      d="M12 24c3.24 0 5.95-1.07 7.93-2.91l-3.87-3c-1.07.72-2.44 1.15-4.06 1.15-3.12 0-5.77-2.11-6.72-4.95H1.28v3.1A12 12 0 0 0 12 24z"
    />
    <path
      fill="#FBBC05"
      d="M5.28 14.29A7.2 7.2 0 0 1 4.9 12c0-.79.14-1.56.38-2.29v-3.1H1.28A12 12 0 0 0 0 12c0 1.94.46 3.77 1.28 5.39l4-3.1z"
    />
    <path
      fill="#EA4335"
      d="M12 4.76c1.76 0 3.34.61 4.58 1.8l3.44-3.44C17.95 1.19 15.24 0 12 0A12 12 0 0 0 1.28 6.61l4 3.1c.95-2.84 3.6-4.95 6.72-4.95z"
    />
  </svg>
);

export const AuthModal: React.FC = () => {
  const {
    isAuthModalOpen,
    closeAuthModal,
    signInWithGoogle,
    signInWithGoogleIdToken,
    authError,
    clearAuthError,
  } = useAuth();
  const { t, lang } = useI18n();
  const { isDark } = useTheme();
  const { config, siteSettings } = useAppConfig();
  const { guardNavigation } = useNavigationGuard();

  const googleClientId = resolveGoogleClientId(
    siteSettings.google_client_id,
    config.google_client_id
  );

  const [isRedirecting, setIsRedirecting] = useState(false);
  const [isVerifyingToken, setIsVerifyingToken] = useState(false);
  const [localError, setLocalError] = useState<string | null>(null);
  const [gsiReady, setGsiReady] = useState(false);
  const [gsiFailed, setGsiFailed] = useState(false);

  const googleBtnRef = useRef<HTMLButtonElement | null>(null);
  const gsiContainerRef = useRef<HTMLDivElement | null>(null);
  const rawNonceRef = useRef<string>('');
  const signInTokenRef = useRef(signInWithGoogleIdToken);
  signInTokenRef.current = signInWithGoogleIdToken;

  const isBusy = isRedirecting || isVerifyingToken;

  useEffect(() => {
    if (isAuthModalOpen) {
      setIsRedirecting(false);
      setIsVerifyingToken(false);
      setLocalError(null);
      setGsiReady(false);
      setGsiFailed(false);
      if (!googleClientId) {
        const id = window.setTimeout(() => googleBtnRef.current?.focus(), 60);
        return () => window.clearTimeout(id);
      }
    }
  }, [isAuthModalOpen, googleClientId]);

  useEffect(() => {
    if (!isAuthModalOpen) return;
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        if (isBusy) return;
        clearAuthError();
        closeAuthModal();
      }
    };
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [isAuthModalOpen, isBusy, closeAuthModal, clearAuthError]);

  const initAndRenderGsi = useCallback(async () => {
    if (!isAuthModalOpen || !googleClientId) return;

    const loaded = await ensureGoogleIdentityLoaded();
    if (!loaded || !window.google?.accounts?.id) {
      setGsiFailed(true);
      setGsiReady(false);
      return;
    }

    let rawNonce = '';
    let hashedNonce = '';
    try {
      const pair = await createGoogleNoncePair();
      rawNonce = pair.rawNonce;
      hashedNonce = pair.hashedNonce;
      rawNonceRef.current = rawNonce;
    } catch {
      rawNonceRef.current = '';
    }

    const container = gsiContainerRef.current;
    if (!container) return;

    const gsi = window.google.accounts.id;
    try {
      gsi.initialize({
        client_id: googleClientId,
        ...(hashedNonce ? { nonce: hashedNonce } : {}),
        ux_mode: 'popup',
        context: 'signin',
        itp_support: true,
        callback: async (response: GoogleCredentialResponse) => {
          const credential = response?.credential;
          if (!credential) {
            setLocalError(
              lang === 'bn'
                ? 'গুগল থেকে প্রমাণীকরণ টোকেন পাওয়া যায়নি।'
                : 'Did not receive a valid Google sign-in token.'
            );
            return;
          }

          const usedNonce = rawNonceRef.current;
          setLocalError(null);
          clearAuthError();
          setIsVerifyingToken(true);

          const res = await signInTokenRef.current(credential, usedNonce || undefined);
          if (!res.success) {
            setIsVerifyingToken(false);
            setLocalError(
              res.error ||
                (lang === 'bn'
                  ? 'গুগল দিয়ে প্রবেশ করা যায়নি। অনুগ্রহ করে আবার চেষ্টা করুন।'
                  : 'Could not complete Google sign-in. Please try again.')
            );
            // Rotate nonce for any retry
            try {
              const nextPair = await createGoogleNoncePair();
              rawNonceRef.current = nextPair.rawNonce;
              gsi.initialize({
                client_id: googleClientId,
                nonce: nextPair.hashedNonce,
                ux_mode: 'popup',
                context: 'signin',
                itp_support: true,
                callback: async (retryRes: GoogleCredentialResponse) => {
                  if (!retryRes?.credential) return;
                  setIsVerifyingToken(true);
                  const r = await signInTokenRef.current(
                    retryRes.credential,
                    rawNonceRef.current || undefined
                  );
                  if (!r.success) {
                    setIsVerifyingToken(false);
                    setLocalError(r.error || null);
                  }
                },
              });
            } catch {}
          }
        },
      });

      container.innerHTML = '';
      const width = Math.max(240, Math.min(360, container.offsetWidth || 336));
      gsi.renderButton(container, {
        type: 'standard',
        theme: isDark ? 'filled_black' : 'outline',
        size: 'large',
        text: 'continue_with',
        shape: 'rectangular',
        logo_alignment: 'center',
        width,
        locale: lang,
      });
      setGsiReady(true);
      setGsiFailed(false);
    } catch {
      setGsiFailed(true);
      setGsiReady(false);
    }
  }, [isAuthModalOpen, googleClientId, isDark, lang, clearAuthError]);

  useEffect(() => {
    if (!isAuthModalOpen || !googleClientId) return;
    let active = true;
    const raf = window.requestAnimationFrame(() => {
      if (active) {
        void initAndRenderGsi();
      }
    });
    return () => {
      active = false;
      window.cancelAnimationFrame(raf);
    };
  }, [isAuthModalOpen, googleClientId, initAndRenderGsi]);

  if (!isAuthModalOpen) return null;

  const displayedError = localError || authError;

  const handleClose = () => {
    if (isBusy) return;
    clearAuthError();
    closeAuthModal();
  };

  const handleGoogleOAuthFallback = async () => {
    if (isBusy) return;
    setLocalError(null);
    clearAuthError();
    setIsRedirecting(true);

    const res = await signInWithGoogle();
    if (!res.success) {
      setIsRedirecting(false);
      setLocalError(
        res.error ||
          (lang === 'bn'
            ? 'গুগল দিয়ে প্রবেশ করা যায়নি। অনুগ্রহ করে আবার চেষ্টা করুন।'
            : 'Could not start Google sign-in. Please try again.')
      );
    }
  };

  const useDirectGsi = Boolean(googleClientId && !gsiFailed);

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="auth-modal-title"
      aria-describedby="auth-modal-desc"
      className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-xs animate-backdrop-in"
    >
      {/* Backdrop */}
      <div className="fixed inset-0" onClick={handleClose} />

      <div className="relative w-full max-w-sm bg-[var(--surface)] text-[var(--ink)] rounded-2xl shadow-2xl border border-[var(--line)] overflow-hidden z-10 flex flex-col animate-scale-in">
        {/* Header */}
        <div className="px-6 pt-5 pb-4 flex items-center justify-between border-b border-[var(--line)]">
          <div className="flex items-center gap-2.5 min-w-0">
            <BrandLogo variant="badge" className="w-9 h-9 shrink-0" />
            <div className="min-w-0">
              <h2
                id="auth-modal-title"
                className="text-base sm:text-lg font-bold text-[var(--ink)] tracking-tight font-display truncate"
              >
                {t.auth?.signInTitle || (lang === 'bn' ? 'প্রবেশ করুন' : 'Sign In')}
              </h2>
            </div>
          </div>

          <button
            type="button"
            onClick={handleClose}
            disabled={isBusy}
            className="w-9 h-9 vector-dock-control flex items-center justify-center cursor-pointer shrink-0 disabled:opacity-50"
            aria-label={t.states.close}
          >
            <svg className="w-5 h-5" fill="none" viewBox="0 0 24 24" stroke="currentColor" aria-hidden="true">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M6 18L18 6M6 6l12 12" />
            </svg>
          </button>
        </div>

        {/* Body */}
        <div className="p-6 flex flex-col gap-5">
          <p id="auth-modal-desc" className="text-sm text-[var(--muted)] leading-relaxed">
            {t.auth?.signInSubtitle ||
              (lang === 'bn'
                ? 'পড়ার অগ্রগতি, নোটবুক, সেভ করা বই ও বুকলিস্ট সংরক্ষণে আপনার গুগল অ্যাকাউন্ট দিয়ে প্রবেশ করুন।'
                : 'Continue with your Google account to sync reading progress, notebooks, bookmarks, and booklists.')}
          </p>

          {displayedError && (
            <div
              role="alert"
              className="p-3.5 text-xs sm:text-sm rounded-xl border border-[var(--danger)]/25 bg-[var(--danger-bg)] text-[var(--danger)] flex items-start gap-2.5"
            >
              <svg className="w-4 h-4 shrink-0 mt-0.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" aria-hidden="true">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-3L13.732 4c-.77-1.333-2.694-1.333-3.464 0L3.34 16c-.77 1.333.192 3 1.732 3z" />
              </svg>
              <span>{displayedError}</span>
            </div>
          )}

          {useDirectGsi ? (
            <div className="relative w-full min-h-[44px] flex items-center justify-center">
              <div
                ref={gsiContainerRef}
                className={`w-full flex items-center justify-center transition-opacity ${
                  gsiReady && !isVerifyingToken ? 'opacity-100' : 'opacity-0 pointer-events-none'
                }`}
              />
              {(!gsiReady || isVerifyingToken) && (
                <div className="absolute inset-0 rounded-xl border border-[var(--line)] bg-[var(--surface)] text-[var(--ink)] font-semibold text-sm flex items-center justify-center gap-3 shadow-xs">
                  <span
                    className="w-4 h-4 rounded-full border-2 border-[var(--line)] border-t-[var(--brand)] animate-spin shrink-0"
                    aria-hidden="true"
                  />
                  <span>
                    {isVerifyingToken
                      ? t.auth?.googleVerifying || (lang === 'bn' ? 'প্রবেশ করা হচ্ছে...' : 'Signing in...')
                      : t.auth?.continueWithGoogle || (lang === 'bn' ? 'গুগল দিয়ে এগিয়ে যান' : 'Continue with Google')}
                  </span>
                </div>
              )}
            </div>
          ) : (
            <button
              ref={googleBtnRef}
              type="button"
              onClick={handleGoogleOAuthFallback}
              disabled={isBusy}
              className="w-full min-h-[48px] px-4 py-3 rounded-xl border border-[var(--line)] bg-[var(--surface)] hover:bg-[var(--surface-subtle)] active:scale-[0.99] text-[var(--ink)] font-semibold text-sm flex items-center justify-center gap-3 shadow-xs transition-all cursor-pointer focus-visible:outline-hidden focus-visible:ring-2 focus-visible:ring-[var(--brand)] disabled:opacity-70 disabled:cursor-wait"
            >
              {isRedirecting ? (
                <span
                  className="w-5 h-5 rounded-full border-2 border-[var(--line)] border-t-[var(--brand)] animate-spin shrink-0"
                  aria-hidden="true"
                />
              ) : (
                <GoogleMark className="w-5 h-5 shrink-0" />
              )}
              <span>
                {isRedirecting
                  ? (t.auth?.googleRedirecting ||
                      (lang === 'bn' ? 'গুগলে নেওয়া হচ্ছে...' : 'Redirecting to Google...'))
                  : (t.auth?.continueWithGoogle ||
                      (lang === 'bn' ? 'গুগল দিয়ে এগিয়ে যান' : 'Continue with Google'))}
              </span>
            </button>
          )}

          <p className="text-[11px] text-[var(--muted)] text-center leading-relaxed">
            {t.auth?.googlePrivacyNote ||
              (lang === 'bn'
                ? 'কোনো আলাদা পাসওয়ার্ড বা ইউজারনেম প্রয়োজন নেই। এক ক্লিকেই আপনার পাঠক প্রোফাইলে নিরাপদে প্রবেশ করুন।'
                : 'No separate password or username required. One click signs in or creates your reader profile automatically.')}
          </p>

          <div className="pt-3 border-t border-[var(--line-subtle)] flex flex-wrap items-center justify-center gap-x-4 gap-y-1 text-[11px] text-[var(--muted)]">
            {([
              { href: '/terms', label: t.legal.terms },
              { href: '/privacy', label: t.legal.privacy },
              { href: '/dmca', label: t.legal.dmca },
            ] as const).map((item) => (
              <a
                key={item.href}
                href={item.href}
                onClick={(e) => {
                  if (e.metaKey || e.ctrlKey || e.shiftKey || e.altKey || e.button !== 0) return;
                  e.preventDefault();
                  if (!isBusy) {
                    guardNavigation(() => {
                      clearAuthError();
                      closeAuthModal();
                      navigate(item.href);
                    });
                  }
                }}
                className="whitespace-nowrap hover:text-[var(--ink)] underline-offset-2 hover:underline transition-colors"
              >
                {item.label}
              </a>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
};
