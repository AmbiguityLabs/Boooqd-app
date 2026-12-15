const env = (typeof import.meta !== 'undefined' && import.meta.env) ? import.meta.env : ((typeof process !== 'undefined' && process.env) ? process.env : {}) as any;

export const WORKER_BASE_URL = String(
  env.VITE_WORKER_URL || 'https://api.boooqd.com'
)
  .trim()
  .replace(/\/+$/, '');

export const SUPABASE_URL = 
  env.VITE_SUPABASE_URL || 'https://msuetondmaoivismldpy.supabase.co';

export const SUPABASE_ANON_KEY = 
  env.VITE_SUPABASE_ANON_KEY || 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Im1zdWV0b25kbWFvaXZpc21sZHB5Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTI5MTgwODMsImV4cCI6MjEwODQ5NDA4M30.WfZtHf2N6mV7uGnXQIVWRbSjK4jEcgPN_z_TrNgMpWo';

export const GOOGLE_CLIENT_ID = String(env.VITE_GOOGLE_CLIENT_ID || '').trim();

export function resolveGoogleClientId(
  siteClientId?: string | null,
  workerClientId?: string | null
): string {
  const candidates = [siteClientId, workerClientId, GOOGLE_CLIENT_ID];
  for (const c of candidates) {
    const trimmed = typeof c === 'string' ? c.trim() : '';
    if (trimmed) return trimmed;
  }
  return '';
}

/**
 * Rewrites legacy *.workers.dev/cover(s)/... or mistaken /covers/... URLs to active WORKER_BASE_URL/cover/...
 */
export function normalizeWorkerCoverUrl(rawUrl?: string | null): string | null {
  if (!rawUrl) return null;
  const trimmed = String(rawUrl).trim();
  if (!trimmed) return null;
  try {
    const u = new URL(trimmed);
    const fixedPath = u.pathname.replace(/^\/covers\//i, '/cover/');
    const isCoverPath = /^\/cover\/[0-9a-f-]{36}$/i.test(fixedPath);
    if (isCoverPath && u.hostname.endsWith('.workers.dev')) {
      return `${WORKER_BASE_URL}${fixedPath}${u.search}`;
    }
    if (isCoverPath && u.hostname === new URL(WORKER_BASE_URL).hostname) {
      return `${WORKER_BASE_URL}${fixedPath}${u.search}`;
    }
    if (u.protocol === 'http:' && u.hostname === 'api.boooqd.com') {
      u.protocol = 'https:';
      u.pathname = fixedPath;
      return u.toString();
    }
    return trimmed;
  } catch {
    return trimmed;
  }
}
