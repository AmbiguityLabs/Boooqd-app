import React, { useEffect, useRef, useState } from 'react';
import { Check, X } from 'lucide-react';
import { MOOD_PRESETS, useTheme } from '../../context/ThemeContext';
import { useI18n } from '../../context/I18nContext';
import type { MoodId } from '../../types';

export const MoodCheckInModal: React.FC = () => {
  const { lang, t } = useI18n();
  const { isDark, mood, setMood, isMoodPromptOpen, dismissMoodPrompt } = useTheme();

  const [justPickedMood, setJustPickedMood] = useState<MoodId | null>(null);
  const closeTimerRef = useRef<number | null>(null);

  useEffect(() => {
    if (!isMoodPromptOpen) {
      setJustPickedMood(null);
      return;
    }

    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        dismissMoodPrompt();
      }
    };

    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [isMoodPromptOpen, dismissMoodPrompt]);

  useEffect(() => {
    return () => {
      if (closeTimerRef.current !== null) {
        window.clearTimeout(closeTimerRef.current);
      }
    };
  }, []);

  if (!isMoodPromptOpen) return null;

  const handleSelectMood = (moodId: MoodId) => {
    if (closeTimerRef.current !== null) {
      window.clearTimeout(closeTimerRef.current);
    }
    setJustPickedMood(moodId);
    setMood(moodId);
    closeTimerRef.current = window.setTimeout(() => {
      dismissMoodPrompt();
    }, 200);
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="mood-checkin-title"
      className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/45 backdrop-blur-xs animate-backdrop-in"
    >
      <div
        className="absolute inset-0"
        onClick={dismissMoodPrompt}
        aria-hidden="true"
      />

      <div className="relative z-10 w-full max-w-[276px] bg-[var(--surface)] text-[var(--ink)] rounded-2xl shadow-[var(--shadow-elevated)] border border-[var(--line)] p-4 animate-scale-in">
        <div className="flex items-center justify-between gap-2 mb-3.5">
          <h2
            id="mood-checkin-title"
            className="text-sm font-display font-bold text-[var(--ink)]"
          >
            {t.settings.moodQuestion}
          </h2>
          <button
            type="button"
            onClick={dismissMoodPrompt}
            aria-label={t.states.close}
            className="w-7 h-7 rounded-full flex items-center justify-center text-[var(--muted)] hover:text-[var(--ink)] hover:bg-[var(--surface-subtle)] transition-colors cursor-pointer"
          >
            <X className="w-3.5 h-3.5" aria-hidden="true" />
          </button>
        </div>

        <div className="grid grid-cols-4 gap-3 place-items-center">
          {MOOD_PRESETS.map((preset) => {
            const swatch = isDark ? preset.darkSwatch : preset.lightSwatch;
            const isSelected = (justPickedMood ?? mood) === preset.id;
            const label = lang === 'bn' ? preset.labelBn : preset.labelEn;

            return (
              <button
                key={preset.id}
                type="button"
                onClick={() => handleSelectMood(preset.id)}
                aria-label={label}
                aria-pressed={isSelected}
                title={label}
                className={`w-11 h-11 rounded-full flex items-center justify-center transition-transform hover:scale-110 active:scale-95 cursor-pointer focus-visible:outline-2 focus-visible:outline-[var(--brand)] ${
                  isSelected
                    ? 'ring-2 ring-offset-2 ring-offset-[var(--surface)] ring-[var(--ink)] scale-105'
                    : 'ring-1 ring-black/10 dark:ring-white/15'
                }`}
                style={{
                  backgroundColor: swatch,
                  color: isDark ? '#0B0E11' : '#FFFFFF',
                }}
              >
                {isSelected && <Check className="w-4 h-4 stroke-[2.5]" aria-hidden="true" />}
              </button>
            );
          })}
        </div>
      </div>
    </div>
  );
};
