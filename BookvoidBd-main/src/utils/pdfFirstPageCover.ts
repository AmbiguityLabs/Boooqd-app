/**
 * Client-side PDF Page 1 -> Book Cover Extractor
 * Uses pdfjs-dist range transport over File.slice() so only the bytes
 * needed for page 1 are read into memory — safe even for large 500 MB PDFs.
 */

import * as pdfjsLib from 'pdfjs-dist';
import pdfWorkerUrl from 'pdfjs-dist/build/pdf.worker.min.mjs?url';
import { quickCrop, type ImageEditorResult } from './image';

export interface ExtractedPdfCover {
  cover: ImageEditorResult;
  sourceFile: File;
  pageCount: number;
}

let workerConfigured = false;
function ensurePdfWorker() {
  if (!workerConfigured) {
    pdfjsLib.GlobalWorkerOptions.workerSrc = pdfWorkerUrl;
    workerConfigured = true;
  }
}

export async function extractPdfFirstPageCover(
  file: File,
  signal?: AbortSignal
): Promise<ExtractedPdfCover | null> {
  if (typeof window === 'undefined' || !file || file.size <= 0) return null;
  if (signal?.aborted) return null;

  ensurePdfWorker();

  const CHUNK_SIZE = 65536;
  const rangeTransport = new pdfjsLib.PDFDataRangeTransport(file.size, null);
  rangeTransport.requestDataRange = (begin: number, end: number) => {
    if (signal?.aborted) {
      rangeTransport.abort();
      return;
    }
    const clampedEnd = Math.min(file.size, end);
    file
      .slice(begin, clampedEnd)
      .arrayBuffer()
      .then((buf) => {
        if (!signal?.aborted) {
          rangeTransport.onDataRange(begin, new Uint8Array(buf));
        }
      })
      .catch(() => {
        try {
          rangeTransport.abort();
        } catch {}
      });
  };

  const loadingTask = pdfjsLib.getDocument({
    range: rangeTransport,
    rangeChunkSize: CHUNK_SIZE,
    disableAutoFetch: true,
    disableStream: true,
  });

  let doc: pdfjsLib.PDFDocumentProxy | null = null;
  let page: pdfjsLib.PDFPageProxy | null = null;
  let canvas: HTMLCanvasElement | null = null;
  let renderTask: ReturnType<pdfjsLib.PDFPageProxy['render']> | null = null;
  let timeoutId: number | null = null;

  const onAbort = () => {
    try {
      renderTask?.cancel();
    } catch {}
    try {
      rangeTransport.abort();
    } catch {}
    loadingTask.destroy().catch(() => {});
  };

  signal?.addEventListener('abort', onAbort, { once: true });

  try {
    const timeoutPromise = new Promise<never>((_, reject) => {
      timeoutId = window.setTimeout(() => {
        reject(new Error('PDF first page timeout'));
      }, 18_000);
    });

    doc = await Promise.race([loadingTask.promise, timeoutPromise]);
    if (signal?.aborted || !doc || doc.numPages < 1) return null;

    page = await Promise.race([doc.getPage(1), timeoutPromise]);
    if (signal?.aborted || !page) return null;

    const baseViewport = page.getViewport({ scale: 1 });
    const baseW = baseViewport.width > 0 ? baseViewport.width : 595;
    const baseH = baseViewport.height > 0 ? baseViewport.height : 842;

    // Sharp enough for 400x600 WebP output & manual crop adjustment while capping canvas RAM
    const desiredScale = Math.max(800 / baseW, 1200 / baseH);
    const maxSafeScale = 1600 / Math.max(baseW, baseH);
    const scale = Math.max(0.35, Math.min(3.0, desiredScale, maxSafeScale));
    const viewport = page.getViewport({ scale });

    canvas = document.createElement('canvas');
    canvas.width = Math.max(1, Math.round(viewport.width));
    canvas.height = Math.max(1, Math.round(viewport.height));

    const ctx = canvas.getContext('2d', { alpha: false });
    if (!ctx) return null;

    ctx.fillStyle = '#ffffff';
    ctx.fillRect(0, 0, canvas.width, canvas.height);

    renderTask = page.render({
      canvasContext: ctx,
      viewport,
      canvas,
    });

    await Promise.race([renderTask.promise, timeoutPromise]);
    if (signal?.aborted) return null;

    let rawBlob = await new Promise<Blob | null>((resolve) =>
      canvas?.toBlob(resolve, 'image/webp', 0.92)
    );
    if (!rawBlob || rawBlob.type !== 'image/webp') {
      rawBlob = await new Promise<Blob | null>((resolve) =>
        canvas?.toBlob(resolve, 'image/jpeg', 0.92)
      );
    }
    if (!rawBlob || signal?.aborted) return null;

    const ext = rawBlob.type === 'image/webp' ? 'webp' : 'jpg';
    const sourceFile = new File([rawBlob], `pdf_page1_${Date.now()}.${ext}`, {
      type: rawBlob.type,
    });
    const cover = await quickCrop(rawBlob, 400, 600, 0.86, 'cover');

    if (signal?.aborted) {
      if (cover.previewUrl) URL.revokeObjectURL(cover.previewUrl);
      return null;
    }

    return {
      cover,
      sourceFile,
      pageCount: doc.numPages,
    };
  } catch {
    return null;
  } finally {
    if (timeoutId !== null) {
      window.clearTimeout(timeoutId);
    }
    signal?.removeEventListener('abort', onAbort);
    if (canvas) {
      canvas.width = 0;
      canvas.height = 0;
      canvas = null;
    }
    if (page) {
      try {
        page.cleanup();
      } catch {}
      page = null;
    }
    if (doc) {
      try {
        doc.cleanup();
      } catch {}
      doc = null;
    }
    loadingTask.destroy().catch(() => {});
  }
}
