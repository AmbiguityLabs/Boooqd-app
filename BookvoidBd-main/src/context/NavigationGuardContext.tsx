/**
 * Global Navigation & Browser-Unload Stoppage Guard
 *
 * - Attaches a browser `beforeunload` handler whenever an active upload or
 *   unsaved note edit is registered, blocking accidental tab closes / reloads.
 * - Provides `guardNavigation(proceed)` and `confirmDiscardPrompt(...)` using
 *   an in-app ConfirmWarningModal (safe inside iframes; never uses window.confirm).
 */

import React, {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
} from 'react';
import { ConfirmWarningModal, type SensitiveWarningTone } from '../components/ui/ConfirmWarningModal';
import { useI18n } from './I18nContext';

export type GuardKind = 'upload' | 'unsaved_note';

export interface GuardEntry {
  id: string;
  kind: GuardKind;
  title?: string;
  description?: string;
  targetLabel?: string | null;
  confirmLabel?: string;
  cancelLabel?: string;
  tone?: SensitiveWarningTone;
  onConfirmLeave?: () => void | Promise<void>;
}

export interface DiscardPromptOptions {
  kind?: GuardKind;
  title?: string;
  description?: string;
  targetLabel?: string | null;
  confirmLabel?: string;
  cancelLabel?: string;
  tone?: SensitiveWarningTone;
  onConfirm: () => void | Promise<void>;
}

interface PendingModalState {
  kind: GuardKind;
  title?: string;
  description?: string;
  targetLabel?: string | null;
  confirmLabel?: string;
  cancelLabel?: string;
  tone?: SensitiveWarningTone;
  onConfirm: () => void | Promise<void>;
}

interface NavigationGuardContextValue {
  hasActiveGuards: boolean;
  isPromptOpen: boolean;
  getPrimaryGuard: () => GuardEntry | null;
  registerGuard: (entry: GuardEntry) => void;
  unregisterGuard: (id: string) => void;
  guardNavigation: (proceed: () => void | Promise<void>) => boolean;
  confirmAction: (opts: DiscardPromptOptions) => void;
  runBypassingGuards: (fn: () => void | Promise<void>) => Promise<void>;
}

const NavigationGuardContext = createContext<NavigationGuardContextValue | null>(null);

export const NavigationGuardProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { lang } = useI18n();
  const guardsRef = useRef<Map<string, GuardEntry>>(new Map());
  const [guardCount, setGuardCount] = useState(0);
  const [pendingModal, setPendingModal] = useState<PendingModalState | null>(null);
  const [confirmLoading, setConfirmLoading] = useState(false);
  const bypassRef = useRef(false);

  const registerGuard = useCallback((entry: GuardEntry) => {
    const prevSize = guardsRef.current.size;
    guardsRef.current.set(entry.id, entry);
    if (guardsRef.current.size !== prevSize) {
      setGuardCount(guardsRef.current.size);
    }
  }, []);

  const unregisterGuard = useCallback((id: string) => {
    if (guardsRef.current.delete(id)) {
      setGuardCount(guardsRef.current.size);
    }
  }, []);

  const getPrimaryGuard = useCallback((): GuardEntry | null => {
    if (bypassRef.current || guardsRef.current.size === 0) return null;
    const all = Array.from(guardsRef.current.values());
    return all.find((g) => g.kind === 'upload') || all[0] || null;
  }, []);

  // Browser tab-close / reload / external navigation stoppage
  useEffect(() => {
    if (guardCount === 0) return;

    const handleBeforeUnload = (e: BeforeUnloadEvent) => {
      if (bypassRef.current || guardsRef.current.size === 0) return;
      e.preventDefault();
      e.returnValue = '';
      return '';
    };

    window.addEventListener('beforeunload', handleBeforeUnload);
    return () => {
      window.removeEventListener('beforeunload', handleBeforeUnload);
    };
  }, [guardCount]);

  const runBypassingGuards = useCallback(async (fn: () => void | Promise<void>) => {
    bypassRef.current = true;
    try {
      await fn();
    } finally {
      window.setTimeout(() => {
        bypassRef.current = false;
      }, 0);
    }
  }, []);

  const confirmAction = useCallback((opts: DiscardPromptOptions) => {
    setPendingModal({
      kind: opts.kind || 'unsaved_note',
      title: opts.title,
      description: opts.description,
      targetLabel: opts.targetLabel,
      confirmLabel: opts.confirmLabel,
      cancelLabel: opts.cancelLabel,
      tone: opts.tone,
      onConfirm: opts.onConfirm,
    });
  }, []);

  const guardNavigation = useCallback(
    (proceed: () => void | Promise<void>): boolean => {
      const primary = getPrimaryGuard();
      if (!primary) {
        void proceed();
        return true;
      }

      setPendingModal({
        kind: primary.kind,
        title: primary.title,
        description: primary.description,
        targetLabel: primary.targetLabel,
        confirmLabel: primary.confirmLabel,
        cancelLabel: primary.cancelLabel,
        tone: primary.tone,
        onConfirm: async () => {
          const allGuards = Array.from(guardsRef.current.values());
          await runBypassingGuards(async () => {
            for (const g of allGuards) {
              try {
                await g.onConfirmLeave?.();
              } catch {
                // Ignore cleanup errors when confirmed
              }
            }
            guardsRef.current.clear();
            setGuardCount(0);
            await proceed();
          });
        },
      });
      return false;
    },
    [getPrimaryGuard, runBypassingGuards]
  );

  const handleCloseModal = useCallback(() => {
    if (confirmLoading) return;
    setPendingModal(null);
  }, [confirmLoading]);

  const handleConfirmModal = useCallback(async () => {
    if (!pendingModal || confirmLoading) return;
    const action = pendingModal.onConfirm;
    setConfirmLoading(true);
    try {
      await action();
      setPendingModal(null);
    } finally {
      setConfirmLoading(false);
    }
  }, [pendingModal, confirmLoading]);

  const resolvedCopy = useMemo(() => {
    if (!pendingModal) return null;
    if (pendingModal.kind === 'upload') {
      return {
        title:
          pendingModal.title ||
          (lang === 'bn' ? 'আপলোড এখনো চলছে' : 'Upload in progress'),
        description:
          pendingModal.description ||
          (lang === 'bn'
            ? 'এই পাতা থেকে সরে গেলে চলমান আপলোড থেমে যাবে। আপনি কি নিশ্চিতভাবে থামিয়ে বেরোতে চান?'
            : 'Leaving now will interrupt your active upload. Are you sure you want to stop and leave?'),
        confirmLabel:
          pendingModal.confirmLabel ||
          (lang === 'bn' ? 'হ্যাঁ, থামিয়ে বেরোন' : 'Stop upload & leave'),
        cancelLabel:
          pendingModal.cancelLabel ||
          (lang === 'bn' ? 'আপলোড চালিয়ে যান' : 'Keep uploading'),
        tone: pendingModal.tone || 'warning',
      };
    }

    return {
      title:
        pendingModal.title ||
        (lang === 'bn' ? 'অসংরক্ষিত নোট পরিবর্তন' : 'Unsaved note edits'),
      description:
        pendingModal.description ||
        (lang === 'bn'
          ? 'আপনার সম্পাদিত নোট এখনো সংরক্ষণ করা হয়নি। এগিয়ে গেলে পরিবর্তনগুলো মুছে যাবে।'
          : 'You have unsaved edits to your note. Continuing will discard those changes.'),
      confirmLabel:
        pendingModal.confirmLabel ||
        (lang === 'bn' ? 'পরিবর্তন বাদ দিন' : 'Discard edits'),
      cancelLabel:
        pendingModal.cancelLabel ||
        (lang === 'bn' ? 'সম্পাদনায় থাকুন' : 'Keep editing'),
      tone: pendingModal.tone || 'warning',
    };
  }, [pendingModal, lang]);

  const value = useMemo<NavigationGuardContextValue>(
    () => ({
      hasActiveGuards: guardCount > 0,
      isPromptOpen: Boolean(pendingModal),
      getPrimaryGuard,
      registerGuard,
      unregisterGuard,
      guardNavigation,
      confirmAction,
      runBypassingGuards,
    }),
    [
      guardCount,
      pendingModal,
      getPrimaryGuard,
      registerGuard,
      unregisterGuard,
      guardNavigation,
      confirmAction,
      runBypassingGuards,
    ]
  );

  return (
    <NavigationGuardContext.Provider value={value}>
      {children}
      {pendingModal && resolvedCopy && (
        <ConfirmWarningModal
          isOpen
          onClose={handleCloseModal}
          onConfirm={handleConfirmModal}
          title={resolvedCopy.title}
          description={resolvedCopy.description}
          targetLabel={pendingModal.targetLabel}
          confirmLabel={resolvedCopy.confirmLabel}
          cancelLabel={resolvedCopy.cancelLabel}
          tone={resolvedCopy.tone}
          isLoading={confirmLoading}
          zClassName="z-[80]"
        />
      )}
    </NavigationGuardContext.Provider>
  );
};

export function useNavigationGuard(): NavigationGuardContextValue {
  const ctx = useContext(NavigationGuardContext);
  if (!ctx) {
    throw new Error('useNavigationGuard must be used within NavigationGuardProvider');
  }
  return ctx;
}

export function useRegisterStoppageGuard(
  id: string,
  active: boolean,
  config: Omit<GuardEntry, 'id'>
): void {
  const { registerGuard, unregisterGuard } = useNavigationGuard();
  const configRef = useRef(config);
  configRef.current = config;

  useEffect(() => {
    if (!active) {
      unregisterGuard(id);
      return;
    }

    registerGuard({
      id,
      kind: configRef.current.kind,
      title: configRef.current.title,
      description: configRef.current.description,
      targetLabel: configRef.current.targetLabel,
      confirmLabel: configRef.current.confirmLabel,
      cancelLabel: configRef.current.cancelLabel,
      tone: configRef.current.tone,
      onConfirmLeave: () => configRef.current.onConfirmLeave?.(),
    });

    return () => {
      unregisterGuard(id);
    };
  }, [
    id,
    active,
    config.kind,
    config.title,
    config.description,
    config.targetLabel,
    registerGuard,
    unregisterGuard,
  ]);
}
