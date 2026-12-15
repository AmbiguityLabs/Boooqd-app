/**
 * Auth Context for OpenShelf / boooqd.com
 * 100% Real Supabase Google OAuth (PKCE) & Session Management
 * Direct integration with https://msuetondmaoivismldpy.supabase.co
 * Provides real user profile, genuine JWT token for Worker, and role state.
 */

import React, { createContext, useContext, useState, useEffect, useCallback, useMemo, useRef } from 'react';
import { supabase, getProfile, updateProfilePreferences } from '../api/supabase';
import { invalidate, invalidateUserCaches, setAuthCacheScope, userCacheKey } from '../api/cache';
import { getActiveLang, toUserFriendlyError } from '../utils/errorMessage';
import type { Profile, UserRole, UserPreferences } from '../types';

interface AuthContextType {
  user: Profile | null;
  supabaseUser: any | null;
  token: string | null;
  role: UserRole;
  isAdminOrMod: boolean;
  isAdmin: boolean;
  isLoading: boolean;
  isAuthModalOpen: boolean;
  authModalMode: 'signin' | 'signup';
  authError: string | null;
  clearAuthError: () => void;
  openAuthModal: (mode?: 'signin' | 'signup') => void;
  closeAuthModal: () => void;
  signInWithGoogle: () => Promise<{ success: boolean; error?: string }>;
  signInWithGoogleIdToken: (
    idToken: string,
    nonce?: string
  ) => Promise<{ success: boolean; error?: string }>;
  signOut: () => Promise<void>;
  updatePreferences: (prefs: Partial<UserPreferences>) => Promise<void>;
  updateProfileDetails: (details: { display_name?: string; bio?: string }) => Promise<{ success: boolean; error?: string }>;
  refreshProfile: () => Promise<void>;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

function dispatchAuthChanged(uid: string | null) {
  if (typeof window !== 'undefined') {
    window.dispatchEvent(new CustomEvent('ebookbd:auth_changed', { detail: { uid } }));
  }
}

function buildSafeOAuthRedirectUrl(): string {
  if (typeof window === 'undefined') return 'https://boooqd.com/';
  try {
    const current = new URL(window.location.href);
    current.searchParams.delete('code');
    current.searchParams.delete('error');
    current.searchParams.delete('error_code');
    current.searchParams.delete('error_description');
    current.hash = '';
    return current.toString();
  } catch {
    return `${window.location.origin}/`;
  }
}

function cleanOAuthParamsFromUrl(): { errorDescription: string | null } {
  if (typeof window === 'undefined') return { errorDescription: null };
  try {
    const url = new URL(window.location.href);
    const err = url.searchParams.get('error');
    const errDesc = url.searchParams.get('error_description');
    const hasAuthParams =
      url.searchParams.has('code') ||
      url.searchParams.has('error') ||
      url.searchParams.has('error_code') ||
      url.searchParams.has('error_description');

    if (hasAuthParams) {
      url.searchParams.delete('code');
      url.searchParams.delete('error');
      url.searchParams.delete('error_code');
      url.searchParams.delete('error_description');
      const cleaned = `${url.pathname}${url.search}${url.hash}`;
      window.history.replaceState(window.history.state, '', cleaned || '/');
    }

    if (err || errDesc) {
      return { errorDescription: errDesc || err };
    }
  } catch {
    // Ignore malformed URL edge cases
  }
  return { errorDescription: null };
}

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [supabaseUser, setSupabaseUser] = useState<any | null>(null);
  const [user, setUser] = useState<Profile | null>(null);
  const [token, setToken] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [isAuthModalOpen, setIsAuthModalOpen] = useState(false);
  const [authModalMode, setAuthModalMode] = useState<'signin' | 'signup'>('signin');
  const [authError, setAuthError] = useState<string | null>(null);

  const inflightRef = useRef<Map<string, Promise<void>>>(new Map());
  const currentUidRef = useRef<string | null>(null);
  const bootstrappedRef = useRef(false);
  const userRef = useRef<Profile | null>(null);
  userRef.current = user;

  const clearAuthError = useCallback(() => {
    setAuthError(null);
  }, []);

  const openAuthModal = useCallback((mode: 'signin' | 'signup' = 'signin') => {
    setAuthModalMode(mode);
    setIsAuthModalOpen(true);
  }, []);

  const closeAuthModal = useCallback(() => {
    setIsAuthModalOpen(false);
  }, []);

  // Fetch full profile from Supabase with in-flight deduplication
  const loadProfile = useCallback((userId: string, email?: string, userMetadata?: any): Promise<void> => {
    const hit = inflightRef.current.get(userId);
    if (hit) return hit;

    const p = (async () => {
      try {
        const fetchedProfile = await getProfile(userId);
        if (currentUidRef.current !== userId) return;
        if (fetchedProfile) {
          setUser({
            ...fetchedProfile,
            email: email || fetchedProfile.email,
            avatar_url: fetchedProfile.avatar_url || userMetadata?.avatar_url || userMetadata?.picture || null,
          });
        } else {
          const fallbackName =
            userMetadata?.full_name ||
            userMetadata?.name ||
            userMetadata?.display_name ||
            (email ? email.split('@')[0] : 'Reader');
          const fallbackProfile: Profile = {
            id: userId,
            email: email,
            username: userMetadata?.username || (email ? email.split('@')[0] : 'reader'),
            display_name: String(fallbackName).slice(0, 60),
            avatar_url: userMetadata?.avatar_url || userMetadata?.picture || null,
            bio: null,
            // Never trust client-side user metadata for privileged roles
            role: 'user',
            banned: false,
            preferences: {
              theme: 'light',
              palette: 'indigo',
              bengali_digits: false,
              notifications_enabled: true,
            },
            created_at: new Date().toISOString(),
          };
          setUser(fallbackProfile);
        }
      } catch (err) {
        console.warn('Error loading profile from Supabase:', err);
      }
    })().finally(() => inflightRef.current.delete(userId));

    inflightRef.current.set(userId, p);
    return p;
  }, []);

  // Initialize session and listen for auth state changes cleanly without init/listener races
  useEffect(() => {
    let mounted = true;

    const applySession = async (session: any | null, fromInitialBoot = false) => {
      if (!mounted) return;
      const nextUid = session?.user?.id ?? null;
      const prevUid = currentUidRef.current;
      const uidChanged = nextUid !== prevUid;

      if (!session?.user) {
        if (prevUid !== null || fromInitialBoot) {
          setAuthCacheScope(null);
          if (prevUid !== null) {
            invalidateUserCaches();
          }
          currentUidRef.current = null;
          setSupabaseUser(null);
          setUser(null);
          setToken(null);
          if (!fromInitialBoot && prevUid !== null) {
            dispatchAuthChanged(null);
          }
        }
        if (mounted) setIsLoading(false);
        return;
      }

      setToken(session.access_token);
      setAuthError(null);

      if (!uidChanged && bootstrappedRef.current) {
        if (mounted) setIsLoading(false);
        return;
      }

      if (uidChanged) {
        setAuthCacheScope(nextUid);
        invalidateUserCaches();
      }
      currentUidRef.current = nextUid;
      setSupabaseUser(session.user);

      await loadProfile(session.user.id, session.user.email, session.user.user_metadata);
      if (mounted) {
        setIsLoading(false);
        setIsAuthModalOpen(false);
        if (!fromInitialBoot && uidChanged) {
          dispatchAuthChanged(nextUid);
        }
      }
    };

    async function initSession() {
      try {
        const { data: { session }, error } = await supabase.auth.getSession();
        if (error) {
          console.warn('Supabase getSession error:', error.message);
        }
        const { errorDescription } = cleanOAuthParamsFromUrl();
        if (errorDescription && !session && mounted) {
          const lang = getActiveLang();
          setAuthError(
            toUserFriendlyError(
              { message: errorDescription },
              lang,
              lang === 'bn'
                ? 'গুগল লগইন সম্পন্ন করা যায়নি। অনুগ্রহ করে আবার চেষ্টা করুন।'
                : 'Google sign-in could not be completed. Please try again.'
            )
          );
          setIsAuthModalOpen(true);
        }
        await applySession(session, true);
      } catch (err) {
        console.warn('Auth init error:', err);
        if (mounted) setIsLoading(false);
      } finally {
        bootstrappedRef.current = true;
      }
    }

    initSession();

    const { data: authListener } = supabase.auth.onAuthStateChange(
      (event, session) => {
        if (!mounted) return;
        if (event === 'INITIAL_SESSION') return;
        if (event === 'SIGNED_IN') {
          cleanOAuthParamsFromUrl();
        }
        if (event === 'TOKEN_REFRESHED' && session?.user?.id === currentUidRef.current) {
          setToken(session.access_token);
          return;
        }
        void applySession(session, false);
      }
    );

    return () => {
      mounted = false;
      authListener?.subscription?.unsubscribe();
    };
  }, [loadProfile]);

  // Google OAuth (PKCE) Sign-In via Supabase Auth
  const signInWithGoogle = useCallback(async (): Promise<{ success: boolean; error?: string }> => {
    const lang = getActiveLang();
    setAuthError(null);
    try {
      const redirectTo = buildSafeOAuthRedirectUrl();
      const { error } = await supabase.auth.signInWithOAuth({
        provider: 'google',
        options: {
          redirectTo,
          queryParams: {
            prompt: 'select_account',
          },
        },
      });

      if (error) {
        const raw = String(error.message || '').toLowerCase();
        let msg: string;
        if (raw.includes('provider is not enabled') || raw.includes('unsupported provider')) {
          msg =
            lang === 'bn'
              ? 'গুগল লগইন এখনো চালু করা হয়নি। Supabase Dashboard থেকে Google provider সক্রিয় করুন।'
              : 'Google sign-in is not enabled yet in Supabase Auth settings.';
        } else {
          msg = toUserFriendlyError(
            error,
            lang,
            lang === 'bn'
              ? 'গুগল দিয়ে প্রবেশ করা যায়নি। অনুগ্রহ করে আবার চেষ্টা করুন।'
              : 'Could not start Google sign-in. Please try again.'
          );
        }
        setAuthError(msg);
        return { success: false, error: msg };
      }

      return { success: true };
    } catch (err: any) {
      const msg = toUserFriendlyError(
        err,
        lang,
        lang === 'bn'
          ? 'নেটওয়ার্ক সংযোগে ত্রুটি দেখা দিয়েছে।'
          : 'Network connection issue. Please try again.'
      );
      setAuthError(msg);
      return { success: false, error: msg };
    }
  }, []);

  // Domain-direct Google Sign-In via GIS ID Token (bypasses supabase.co consent URL)
  const signInWithGoogleIdToken = useCallback(
    async (
      idToken: string,
      nonce?: string
    ): Promise<{ success: boolean; error?: string }> => {
      const lang = getActiveLang();
      setAuthError(null);
      try {
        const { error } = await supabase.auth.signInWithIdToken({
          provider: 'google',
          token: idToken,
          ...(nonce ? { nonce } : {}),
        });

        if (error) {
          const msg = toUserFriendlyError(
            error,
            lang,
            lang === 'bn'
              ? 'গুগল দিয়ে প্রবেশ সম্পন্ন করা যায়নি। অনুগ্রহ করে আবার চেষ্টা করুন।'
              : 'Google sign-in could not be completed. Please try again.'
          );
          setAuthError(msg);
          return { success: false, error: msg };
        }

        return { success: true };
      } catch (err: any) {
        const msg = toUserFriendlyError(
          err,
          lang,
          lang === 'bn'
            ? 'নেটওয়ার্ক সংযোগে ত্রুটি দেখা দিয়েছে।'
            : 'Network connection issue. Please try again.'
        );
        setAuthError(msg);
        return { success: false, error: msg };
      }
    },
    []
  );

  // Sign Out
  const signOut = useCallback(async () => {
    try {
      await supabase.auth.signOut();
    } catch (err) {
      console.warn('Sign out error:', err);
    } finally {
      setAuthCacheScope(null);
      invalidateUserCaches();
      currentUidRef.current = null;
      setSupabaseUser(null);
      setUser(null);
      setToken(null);
      setAuthError(null);
      dispatchAuthChanged(null);
    }
  }, []);

  // Update preferences
  const updatePreferences = useCallback(async (prefs: Partial<UserPreferences>) => {
    const currentUser = userRef.current;
    if (!currentUser) return;
    const newPrefs = { ...currentUser.preferences, ...prefs };
    const updatedUser: Profile = { ...currentUser, preferences: newPrefs };
    userRef.current = updatedUser;
    setUser(updatedUser);
    if (currentUser.id) {
      await updateProfilePreferences(currentUser.id, newPrefs);
    }
  }, []);

  // Update profile details
  const updateProfileDetails = useCallback(async (details: { display_name?: string; bio?: string }) => {
    if (!user) return { success: false, error: 'লগইন করা নেই।' };

    try {
      const { error } = await supabase
        .from('profiles')
        .update({
          display_name: details.display_name?.trim() || user.display_name,
          bio: details.bio?.trim() ?? user.bio,
        })
        .eq('id', user.id);

      if (error) throw error;

      invalidate('profile:');
      invalidate(userCacheKey(user.id, 'profile'));
      invalidate('collections:owner:');

      setUser(prev => prev ? {
        ...prev,
        display_name: details.display_name?.trim() || prev.display_name,
        bio: details.bio?.trim() ?? prev.bio,
      } : null);

      return { success: true };
    } catch (err: any) {
      const lang = getActiveLang();
      return {
        success: false,
        error: toUserFriendlyError(
          err,
          lang,
          lang === 'bn' ? 'প্রোফাইল আপডেট ব্যর্থ হয়েছে।' : 'Profile update failed.'
        ),
      };
    }
  }, [user]);

  const refreshProfile = useCallback(async () => {
    if (user?.id) {
      invalidate('profile:');
      invalidate(userCacheKey(user.id, 'profile'));
      invalidate('collections:owner:');
      await loadProfile(user.id, user.email, supabaseUser?.user_metadata);
    }
  }, [user, supabaseUser, loadProfile]);

  const role: UserRole = user?.role || 'user';
  const isAdmin = role === 'admin';
  const isAdminOrMod = role === 'admin' || role === 'moderator';

  const value = useMemo(
    () => ({
      user,
      supabaseUser,
      token,
      role,
      isAdminOrMod,
      isAdmin,
      isLoading,
      isAuthModalOpen,
      authModalMode,
      authError,
      clearAuthError,
      openAuthModal,
      closeAuthModal,
      signInWithGoogle,
      signInWithGoogleIdToken,
      signOut,
      updatePreferences,
      updateProfileDetails,
      refreshProfile,
    }),
    [
      user,
      supabaseUser,
      token,
      role,
      isAdminOrMod,
      isAdmin,
      isLoading,
      isAuthModalOpen,
      authModalMode,
      authError,
      clearAuthError,
      openAuthModal,
      closeAuthModal,
      signInWithGoogle,
      signInWithGoogleIdToken,
      signOut,
      updatePreferences,
      updateProfileDetails,
      refreshProfile,
    ]
  );
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) throw new Error('useAuth must be used within AuthProvider');
  return context;
}
