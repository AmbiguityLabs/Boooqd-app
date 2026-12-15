import { useEffect, useState } from 'react';
import { invalidate } from '../api/cache';
import { normalizeWorkerCoverUrl } from '../api/config';
import { getCleanReadRequest, getFreshAccessToken } from '../api/readerTransport';
import { getBookByKey } from '../api/supabase';
import { requestPdfTicket, WorkerApiError } from '../api/worker';
import { makePdfCacheKey, PDF_CACHE_CHUNK_SIZE, putCachedChunk } from './pdfCache';
import type { Book } from '../types';

export const NEWLY_UPLOADED_WINDOW_MS = 2.5 * 60_000; // 150 seconds (~1–2 min processing window)
const STORAGE_KEY = 'ebookbd_newly_uploaded_v1';
const STORAGE_RETENTION_MS = 10 * 60_000;
const RETRY_DELAYS_MS = [5_000, 8_000, 12_000, 15_000, 18_000, 20_000, 22_000];

export type ProcessingStatus = 'idle' | 'pending_review' | 'processing' | 'ready';

export interface TrackedUploadRecord {
  bookId: string;
  title?: string;
  status: ProcessingStatus;
  bookStatus?: Book['status'];
  createdAtMs: number;
  updatedAtMs: number;
  attempts: number;
  lastErrorStatus?: number;
}

export interface NewlyUploadedUiState {
  isNewlyUploaded: boolean;
  isProcessing: boolean;
  isReady: boolean;
  status: ProcessingStatus;
  attempts: number;
  elapsedSec: number;
}

export function getProcessingStandbyMessage(lang: 'bn' | 'en'): string {
  return lang === 'bn'
    ? 'নতুন আপলোড করা ফাইল প্রসেস হতে ১ থেকে ২ মিনিট সময় লাগতে পারে। অনুগ্রহ করে একটু অপেক্ষা করুন।'
    : 'Newly uploaded files can take one to two minutes to process. Please stand by.';
}

export function getProcessingStandbyShortLabel(lang: 'bn' | 'en'): string {
  return lang === 'bn' ? 'প্রসেসিং (১–২ মি.)' : 'Processing (1–2 min)';
}

const memoryRecords = new Map<string, TrackedUploadRecord>();
const activeProcessors = new Map<string, Promise<boolean>>();
const listeners = new Map<string, Set<() => void>>();
let storageHydrated = false;

function notifyBookListeners(bookId: string): void {
  const key = bookId.toLowerCase();
  const set = listeners.get(key);
  if (!set) return;
  for (const cb of [...set]) {
    try {
      cb();
    } catch {
      // ignore listener failures
    }
  }
}

function hydrateStorageOnce(): void {
  if (storageHydrated || typeof window === 'undefined') return;
  storageHydrated = true;
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    if (!raw) return;
    const parsed = JSON.parse(raw) as Record<string, TrackedUploadRecord>;
    if (!parsed || typeof parsed !== 'object') return;
    const now = Date.now();
    for (const [k, rec] of Object.entries(parsed)) {
      if (!rec || typeof rec.bookId !== 'string') continue;
      if (now - (rec.updatedAtMs || rec.createdAtMs || 0) > STORAGE_RETENTION_MS) continue;
      memoryRecords.set(k.toLowerCase(), {
        ...rec,
        bookId: rec.bookId.toLowerCase(),
      });
    }
  } catch {
    // ignore storage errors
  }
}

function persistStorage(): void {
  if (typeof window === 'undefined') return;
  try {
    const now = Date.now();
    const out: Record<string, TrackedUploadRecord> = {};
    for (const [k, rec] of memoryRecords.entries()) {
      if (now - (rec.updatedAtMs || rec.createdAtMs) <= STORAGE_RETENTION_MS) {
        out[k] = rec;
      } else {
        memoryRecords.delete(k);
      }
    }
    window.localStorage.setItem(STORAGE_KEY, JSON.stringify(out));
  } catch {
    // ignore storage quota errors
  }
}

function upsertRecord(bookId: string, patch: Partial<TrackedUploadRecord>): TrackedUploadRecord {
  hydrateStorageOnce();
  const key = bookId.toLowerCase();
  const prev = memoryRecords.get(key);
  const now = Date.now();
  const next: TrackedUploadRecord = {
    bookId: key,
    title: patch.title ?? prev?.title,
    status: patch.status ?? prev?.status ?? 'processing',
    bookStatus: patch.bookStatus ?? prev?.bookStatus,
    createdAtMs: patch.createdAtMs ?? prev?.createdAtMs ?? now,
    updatedAtMs: now,
    attempts: patch.attempts ?? prev?.attempts ?? 0,
    lastErrorStatus: patch.lastErrorStatus ?? prev?.lastErrorStatus,
  };
  memoryRecords.set(key, next);
  persistStorage();
  notifyBookListeners(key);
  return next;
}

export function getTrackedUploadRecord(bookId?: string | null): TrackedUploadRecord | null {
  if (!bookId) return null;
  hydrateStorageOnce();
  const key = bookId.toLowerCase();
  const rec = memoryRecords.get(key);
  if (!rec) return null;
  if (Date.now() - rec.updatedAtMs > STORAGE_RETENTION_MS) {
    memoryRecords.delete(key);
    persistStorage();
    return null;
  }
  return rec;
}

function parseTimestampMs(raw?: string | null): number | null {
  if (!raw) return null;
  const ts = Date.parse(raw);
  return Number.isFinite(ts) && ts > 0 ? ts : null;
}

export type NewlyUploadedBookInput =
  Pick<Book, 'id'> &
  Partial<Pick<Book, 'slug' | 'title' | 'author' | 'cover_url' | 'size_bytes' | 'sha256' | 'status' | 'created_at' | 'approved_at'>>;

export function isNewlyUploadedBook(
  book?: NewlyUploadedBookInput | null
): boolean {
  if (!book?.id) return false;
  const rec = getTrackedUploadRecord(book.id);
  const now = Date.now();
  if (rec) {
    if (rec.status === 'ready') return false;
    if (now - rec.createdAtMs <= NEWLY_UPLOADED_WINDOW_MS) return true;
  }

  const createdMs = parseTimestampMs(book.created_at);
  const approvedMs = parseTimestampMs(book.approved_at);
  const latestMs = Math.max(createdMs || 0, approvedMs || 0);
  if (latestMs > 0 && now - latestMs <= NEWLY_UPLOADED_WINDOW_MS) {
    return true;
  }
  return false;
}

export function isTransientProcessingError(err: unknown): boolean {
  if (err instanceof WorkerApiError) {
    return (
      err.status === 404 ||
      err.status === 409 ||
      err.status === 422 ||
      err.status === 429 ||
      err.status === 0 ||
      (err.status >= 500 && err.status < 600)
    );
  }
  const status = Number((err as { status?: number })?.status);
  if (
    Number.isFinite(status) &&
    ([404, 409, 422, 429, 0].includes(status) || (status >= 500 && status < 600))
  ) {
    return true;
  }
  return false;
}

export function markBookNewlyUploaded(input: {
  bookId: string;
  title?: string;
  bookStatus?: Book['status'];
  createdAt?: string | null;
}): TrackedUploadRecord {
  const createdAtMs = parseTimestampMs(input.createdAt) ?? Date.now();
  return upsertRecord(input.bookId, {
    title: input.title,
    bookStatus: input.bookStatus,
    status: 'processing',
    createdAtMs,
    attempts: 0,
  });
}

export function markBookProcessingReady(bookId: string): void {
  if (!bookId) return;
  upsertRecord(bookId, { status: 'ready' });
}

export function subscribeProcessingBook(bookId: string, listener: () => void): () => void {
  const key = bookId.toLowerCase();
  let set = listeners.get(key);
  if (!set) {
    set = new Set();
    listeners.set(key, set);
  }
  set.add(listener);
  return () => {
    const cur = listeners.get(key);
    if (!cur) return;
    cur.delete(listener);
    if (cur.size === 0) listeners.delete(key);
  };
}

function warmCoverImageUrl(coverUrl?: string | null): void {
  if (typeof Image === 'undefined') return;
  const resolved = normalizeWorkerCoverUrl(coverUrl);
  if (!resolved) return;
  try {
    const img = new Image();
    img.referrerPolicy = 'no-referrer';
    img.src = resolved;
  } catch {
    // ignore preload errors
  }
}

function sleep(ms: number): Promise<void> {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

export interface ProcessNewlyUploadedOptions {
  token?: string | null;
  turnstileRead?: boolean;
  warmStream?: boolean;
  force?: boolean;
}

/**
 * On-demand UI processor for newly uploaded / recently approved books.
 * Runs only when triggered by an active UI view (UploadScreen, AdminScreen, BookDetailScreen, PdfReaderScreen).
 * Warms catalog metadata and cover image for all viewers, and when authorized (`warmStream`),
 * probes the Worker edge/R2 stream + browser IndexedDB chunk 0 with calm retries across 1–2 min.
 */
export function processNewlyUploadedBook(
  bookOrId: string | NewlyUploadedBookInput,
  options: ProcessNewlyUploadedOptions = {}
): Promise<boolean> {
  const bookObj = typeof bookOrId === 'string' ? null : bookOrId;
  const bookId = (typeof bookOrId === 'string' ? bookOrId : bookOrId.id || '').toLowerCase();
  if (!bookId) return Promise.resolve(false);

  const existingRec = getTrackedUploadRecord(bookId);
  if (!options.force && existingRec?.status === 'ready') {
    return Promise.resolve(true);
  }

  const inflight = activeProcessors.get(bookId);
  if (inflight) return inflight;

  const createdMs =
    existingRec?.createdAtMs ||
    Math.max(parseTimestampMs(bookObj?.created_at) || 0, parseTimestampMs(bookObj?.approved_at) || 0) ||
    Date.now();

  upsertRecord(bookId, {
    title: bookObj?.title,
    bookStatus: bookObj?.status,
    status: bookObj?.status === 'pending' ? 'pending_review' : 'processing',
    createdAtMs: createdMs,
  });

  const job = (async () => {
    try {
      invalidate(`book:${bookId}`, false);
      if (bookObj?.slug) {
        invalidate(`book:slug:${bookObj.slug}`, false);
      }

      const freshBook =
        (await getBookByKey(bookId).catch(() => null)) || bookObj;
      if (freshBook?.cover_url) {
        warmCoverImageUrl(freshBook.cover_url);
      }

      const resolvedStatus = freshBook?.status ?? bookObj?.status;
      if (resolvedStatus === 'pending') {
        upsertRecord(bookId, {
          status: 'pending_review',
          bookStatus: 'pending',
        });
        return false;
      }

      // Skip background /download/ticket probes if Turnstile is gated, stream warming wasn't requested,
      // or visitor is unauthenticated — metadata & cover stay warmed while reader retries handle standby cleanly.
      const shouldWarmStream = options.warmStream !== false && !options.turnstileRead;
      const freshToken = shouldWarmStream ? await getFreshAccessToken(options.token) : null;
      if (!shouldWarmStream || !freshToken) {
        await sleep(1_200);
        const currentRec = getTrackedUploadRecord(bookId);
        if (currentRec?.status !== 'ready') {
          upsertRecord(bookId, {
            status: 'idle',
            bookStatus: resolvedStatus,
          });
        }
        return true;
      }

      const totalAttempts = RETRY_DELAYS_MS.length + 1;
      for (let attempt = 0; attempt < totalAttempts; attempt++) {
        if (attempt > 0) {
          await sleep(RETRY_DELAYS_MS[attempt - 1] || 15_000);
        }

        upsertRecord(bookId, {
          status: 'processing',
          attempts: attempt + 1,
        });

        try {
          const ticket = await requestPdfTicket(bookId, 'read', freshToken, '');
          const cleanReq = getCleanReadRequest(ticket, bookId);
          if (!cleanReq.url) {
            throw new WorkerApiError(502, 'File stream URL pending');
          }

          const resolvedSize = ticket.size_bytes || freshBook?.size_bytes || 0;
          const probeEnd =
            resolvedSize > 0
              ? Math.min(resolvedSize - 1, PDF_CACHE_CHUNK_SIZE - 1)
              : PDF_CACHE_CHUNK_SIZE - 1;

          const res = await fetch(cleanReq.url, {
            method: 'GET',
            headers: {
              ...cleanReq.ticketHeaders,
              Range: `bytes=0-${probeEnd}`,
            },
          });

          if (res.status === 206 || res.status === 200) {
            const bytes = new Uint8Array(await res.arrayBuffer());
            if (bytes.byteLength > 0 && (ticket.device_cache_sec ?? 604800) > 0) {
              const cacheKey = makePdfCacheKey(bookId, ticket.sha256 || freshBook?.sha256);
              await putCachedChunk(
                {
                  cacheKey,
                  bookId,
                  sha256: ticket.sha256 || freshBook?.sha256 || 'default',
                  title: ticket.title || freshBook?.title || 'Book',
                  author: ticket.author || freshBook?.author || '',
                  sizeBytes: resolvedSize || bytes.byteLength,
                  ttlSec: ticket.device_cache_sec ?? 604800,
                },
                0,
                bytes.byteLength > PDF_CACHE_CHUNK_SIZE
                  ? bytes.subarray(0, PDF_CACHE_CHUNK_SIZE)
                  : bytes
              ).catch(() => {});
            }
            upsertRecord(bookId, {
              status: 'ready',
              bookStatus: resolvedStatus || 'approved',
              attempts: attempt + 1,
            });
            return true;
          }

          await res.body?.cancel().catch(() => {});
          if (res.status === 401 || res.status === 403 || res.status === 429) {
            upsertRecord(bookId, {
              status: res.status === 403 ? 'pending_review' : 'idle',
              lastErrorStatus: res.status,
              attempts: attempt + 1,
            });
            return false;
          }

          upsertRecord(bookId, {
            status: 'processing',
            lastErrorStatus: res.status,
            attempts: attempt + 1,
          });
        } catch (err) {
          if (err instanceof WorkerApiError && (err.status === 401 || err.status === 403 || err.status === 429)) {
            upsertRecord(bookId, {
              status: err.status === 403 ? 'pending_review' : 'idle',
              lastErrorStatus: err.status,
              attempts: attempt + 1,
            });
            return false;
          }
          upsertRecord(bookId, {
            status: 'processing',
            lastErrorStatus: err instanceof WorkerApiError ? err.status : 0,
            attempts: attempt + 1,
          });
          if (!isTransientProcessingError(err) && attempt >= 1) {
            break;
          }
        }
      }

      upsertRecord(bookId, { status: 'idle' });
      return false;
    } finally {
      activeProcessors.delete(bookId);
    }
  })();

  activeProcessors.set(bookId, job);
  return job;
}

export function getNewlyUploadedUiState(
  book?: NewlyUploadedBookInput | null
): NewlyUploadedUiState {
  if (!book?.id) {
    return {
      isNewlyUploaded: false,
      isProcessing: false,
      isReady: true,
      status: 'idle',
      attempts: 0,
      elapsedSec: 0,
    };
  }

  const rec = getTrackedUploadRecord(book.id);
  const now = Date.now();
  const createdMs = parseTimestampMs(book.created_at);
  const approvedMs = parseTimestampMs(book.approved_at);
  const latestBookMs = Math.max(createdMs || 0, approvedMs || 0);

  if (rec) {
    if (rec.status === 'ready') {
      return {
        isNewlyUploaded: false,
        isProcessing: false,
        isReady: true,
        status: 'ready',
        attempts: rec.attempts,
        elapsedSec: Math.max(0, Math.round((now - rec.createdAtMs) / 1000)),
      };
    }

    const baseMs = Math.max(rec.createdAtMs, latestBookMs);
    const inWindow = now - baseMs <= NEWLY_UPLOADED_WINDOW_MS;
    const elapsedSec = Math.max(0, Math.round((now - baseMs) / 1000));
    const isProcessing = rec.status === 'processing' && inWindow;

    return {
      isNewlyUploaded: inWindow,
      isProcessing,
      isReady: !inWindow,
      status: isProcessing ? 'processing' : rec.status,
      attempts: rec.attempts,
      elapsedSec,
    };
  }

  const isFresh = latestBookMs > 0 && now - latestBookMs <= NEWLY_UPLOADED_WINDOW_MS;

  return {
    isNewlyUploaded: isFresh,
    isProcessing: isFresh && activeProcessors.has(book.id.toLowerCase()),
    isReady: !isFresh,
    status: isFresh ? (book.status === 'pending' ? 'pending_review' : 'processing') : 'idle',
    attempts: 0,
    elapsedSec: isFresh ? Math.max(0, Math.round((now - latestBookMs) / 1000)) : 0,
  };
}

export function useNewlyUploadedBookState(
  book?: NewlyUploadedBookInput | null
): NewlyUploadedUiState {
  const bookId = book?.id || '';
  const [, setVersion] = useState(0);

  useEffect(() => {
    if (!bookId) return;
    return subscribeProcessingBook(bookId, () => setVersion((v) => v + 1));
  }, [bookId]);

  const state = getNewlyUploadedUiState(book);

  // Auto-refresh when the 1–2 minute window finishes so any UI notice clears cleanly
  useEffect(() => {
    if (!bookId || !state.isNewlyUploaded) return;
    const rec = getTrackedUploadRecord(bookId);
    const baseMs = Math.max(
      rec?.createdAtMs || 0,
      parseTimestampMs(book?.created_at) || 0,
      parseTimestampMs(book?.approved_at) || 0
    ) || Date.now();
    const remaining = Math.max(1_000, NEWLY_UPLOADED_WINDOW_MS - (Date.now() - baseMs) + 250);
    const tId = window.setTimeout(() => setVersion((v) => v + 1), remaining);
    return () => window.clearTimeout(tId);
  }, [bookId, state.isNewlyUploaded, book?.created_at, book?.approved_at]);

  return state;
}
