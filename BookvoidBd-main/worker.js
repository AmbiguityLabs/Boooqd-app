/**
 * PDFGate v5.1.1 — Ultra-Low-Latency Edition (Cloudflare Worker)
 * Optimized for maximum speed without a custom domain (*.workers.dev & custom domains).
 * Zero security compromises: preserves all signatures, IP/ASN lock, KV revocation,
 * Turnstile, rate limits, private books, strict ranges, daily quotas, and zero-orphan purge.
 */

const DEFAULTS = {
  HF_REPO: "mdmahbub2024/e-bookBd",
  ALLOW_ANON: "false",
  ALLOWED_ORIGINS: "*",
  BOOK_PAGE_URL: "https://boooqd.com/book/{id}",
  SUPABASE_URL: "https://msuetondmaoivismldpy.supabase.co",
  SUPABASE_ANON_KEY: "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Im1zdWV0b25kbWFvaXZpc21sZHB5Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTI5MTgwODMsImV4cCI6MjEwODQ5NDA4M30.WfZtHf2N6mV7uGnXQIVWRbSjK4jEcgPN_z_TrNgMpWo",
};

const LFS = "application/vnd.git-lfs+json";
const HEX64 = /^[0-9a-f]{64}$/;
const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;
const DIGITS = /^\d+$/;
const enc = new TextEncoder();

const r2Warming = new Set();
const r2Cooldown = new Map();
const hmacKeyCache = new Map();
const tokKeyCache = new Map();
const authCache = new Map();
const authInflight = new Map();
const jwksCache = new Map();
const jwksInflight = new Map();
const jwksLastRefresh = new Map();
const jwkKeyCache = new Map();
const hfConfInflight = new Map();
const hfSignedCache = new Map();
const hfResolveInflight = new Map();
const hfUrlKvMiss = new Map();
const hfUrlKvWritten = new Map();
const approvedBookCache = new Map();
const eventProfileCache = new Map();
const tokenCache = new Map();
const localRevokedBooks = new Map();
const kvBookRevokeCache = new Map();
const kvBookRevokeInflight = new Map();
const hotBookCache = new Map();
const localQuotaInflight = new Map();

// L1 Bounded In-Isolate RAM LRU Chunk Cache (0.1ms warm reads on *.workers.dev)
const memChunkCache = new Map();
let memChunkBytes = 0;

let hasPrivateCol = true;

const AUTH_CACHE_MS = 60 * 1000;
const JWKS_CACHE_MS = 60 * 60 * 1000;
const JWKS_REFRESH_COOLDOWN_MS = 60 * 1000;
const HF_SIGNED_TTL_MS = 4 * 60 * 1000;
const HF_URL_KV_MISS_MS = 30 * 1000;
const R2_FAIL_COOLDOWN_MS = 10 * 60 * 1000;
const APPROVED_CACHE_MS = 60 * 1000;
const EVENT_PROFILE_CACHE_MS = 30 * 1000;
const TOKEN_CACHE_MS = 5 * 60 * 1000;
const HOT_BOOK_CACHE_MS = 5 * 60 * 1000;
const KV_ACCOUNT_TTL_SEC = 3600;
const KV_REVOKED_SYNC_MS = 30 * 1000;
const MAX_MEM_CHUNK_SIZE = 1024 * 1024;       // Max 1 MB per cached slice
const MAX_MEM_CHUNK_TOTAL = 16 * 1024 * 1024; // Max 16 MB total isolate cache budget
const MEM_CHUNK_TTL_MS = 3 * 60 * 1000;

function cacheSet(map, key, val, max = 500) {
  if (map.has(key)) map.delete(key);
  else if (map.size >= max) map.delete(map.keys().next().value);
  map.set(key, val);
}

function memChunkGet(key) {
  const entry = memChunkCache.get(key);
  if (!entry) return null;
  if (entry.exp <= Date.now()) {
    memChunkCache.delete(key);
    memChunkBytes = Math.max(0, memChunkBytes - entry.bytes.byteLength);
    return null;
  }
  memChunkCache.delete(key);
  memChunkCache.set(key, entry);
  return entry;
}

function memChunkSet(key, bytes, status, contentRange, etag) {
  if (!bytes || !bytes.byteLength || bytes.byteLength > MAX_MEM_CHUNK_SIZE) return;
  const old = memChunkCache.get(key);
  if (old) {
    memChunkCache.delete(key);
    memChunkBytes = Math.max(0, memChunkBytes - old.bytes.byteLength);
  }
  while (memChunkBytes + bytes.byteLength > MAX_MEM_CHUNK_TOTAL && memChunkCache.size > 0) {
    const oldestKey = memChunkCache.keys().next().value;
    const oldestVal = memChunkCache.get(oldestKey);
    memChunkCache.delete(oldestKey);
    if (oldestVal) memChunkBytes = Math.max(0, memChunkBytes - oldestVal.bytes.byteLength);
  }
  memChunkCache.set(key, {
    bytes,
    status,
    contentRange,
    etag,
    exp: Date.now() + MEM_CHUNK_TTL_MS,
  });
  memChunkBytes += bytes.byteLength;
}

function purgeBookMemChunks(bid) {
  const prefix = bid.toLowerCase() + "|";
  for (const [k, v] of memChunkCache) {
    if (k.startsWith(prefix)) {
      memChunkCache.delete(k);
      memChunkBytes = Math.max(0, memChunkBytes - v.bytes.byteLength);
    }
  }
}

const wrapResult = (p) => p.then((val) => ({ ok: true, val }), (err) => ({ ok: false, err }));

function runBg(ctx, p) {
  if (ctx && typeof ctx.waitUntil === "function") {
    ctx.waitUntil(Promise.resolve(p).catch(() => {}));
    return null;
  }
  return Promise.resolve(p).catch(() => {});
}

class HttpError extends Error {
  constructor(code, detail) {
    super(detail);
    this.code = code;
    this.detail = detail;
  }
}

const J = (code, body, h = {}) =>
  new Response(JSON.stringify(body), {
    status: code,
    headers: { "Content-Type": "application/json", ...h },
  });

const limitEnv = (v, def) => {
  const t = String(v ?? "").trim().toLowerCase();
  if (t === "0" || t === "unlimited") return Infinity;
  const n = parseInt(t);
  return n > 0 ? n : def;
};

function conf(env) {
  const dc = parseInt(env.DEVICE_CACHE_SEC);
  const ec = parseInt(env.EDGE_CACHE_SEC);
  const chunkMb = parseFloat(env.READ_CHUNK_MB);
  // Default 1 MB (matches MAX_MEM_CHUNK_SIZE so every chunk hits the 0.1ms L1 RAM cache)
  const validChunkMb = Number.isFinite(chunkMb) && chunkMb > 0 ? Math.max(0.5, chunkMb) : 1;
  const r2MaxMbRaw = env.R2_MAX_MB === undefined ? 100 : parseInt(env.R2_MAX_MB);
  const r2MaxBytes = Number.isFinite(r2MaxMbRaw) ? (r2MaxMbRaw <= 0 ? 0 : r2MaxMbRaw * 1024 * 1024) : 100 * 1024 * 1024;
  const coverMaxMb = parseInt(env.COVER_MAX_MB);
  return {
    ep: (env.HF_ENDPOINT || "https://huggingface.co").replace(/\/+$/, ""),
    repo: env.HF_REPO || DEFAULTS.HF_REPO,
    token: env.HF_TOKEN,
    maxBytes: (parseInt(env.MAX_UPLOAD_MB) || 500) * 1024 * 1024,
    coverMaxBytes: (Number.isFinite(coverMaxMb) && coverMaxMb > 0 ? coverMaxMb : 5) * 1024 * 1024,
    coverPublicUrl: (env.COVER_PUBLIC_URL || "").trim().replace(/\/+$/, ""),
    workerPublicUrl: (env.PUBLIC_WORKER_URL || env.WORKER_PUBLIC_URL || "").trim().replace(/\/+$/, ""),
    strictEOF: (env.STRICT_EOF || "true").toLowerCase() === "true",
    origins: (env.ALLOWED_ORIGINS || "*").split(",").map((s) => s.trim().replace(/\/+$/, "")).filter(Boolean),
    allowAnon: (env.ALLOW_ANON || "false").toLowerCase() === "true",
    sessionSec: parseInt(env.UPLOAD_TTL_SEC) || 6 * 3600,
    proxyMax: (parseInt(env.PROXY_MAX_MB) || 95) * 1024 * 1024,
    dlSec: parseInt(env.DL_TTL_SEC) || 12 * 3600,
    readSec: parseInt(env.READ_TTL_SEC) || 2 * 3600,
    devCacheSec: Number.isFinite(dc) && dc >= 0 ? dc : 7 * 24 * 3600,
    edgeCache: String(env.EDGE_CACHE || "on").toLowerCase() !== "off",
    edgeCacheSec: Number.isFinite(ec) && ec > 0 ? ec : 7 * 24 * 3600,
    readStrict: String(env.READ_STRICT_RANGE || "on").toLowerCase() !== "off",
    readMaxChunk: Math.round(validChunkMb * 1024 * 1024),
    readTurnstile: String(env.READ_TURNSTILE || "off").toLowerCase() === "on" && !!env.TURNSTILE_SECRET,
    dlPerDay: limitEnv(env.DL_PER_DAY, 30),
    viewPerDay: limitEnv(env.VIEW_PER_DAY, 100),
    upHour: parseInt(env.UPLOADS_PER_HOUR) || 100,
    upDay: parseInt(env.UPLOADS_PER_DAY) || 1000,
    upUserDay: parseInt(env.UPLOADS_PER_USER_DAY) || 20,
    r2Promote: Number.isFinite(parseInt(env.R2_PROMOTE_HITS)) && parseInt(env.R2_PROMOTE_HITS) >= 0 ? parseInt(env.R2_PROMOTE_HITS) : 5,
    r2IdleDays: parseInt(env.R2_IDLE_DAYS) > 0 ? parseInt(env.R2_IDLE_DAYS) : 30,
    r2MaxBytes,
  };
}

// ───────── HMAC-SHA256 Token Helpers ─────────
const b64u = (buf) =>
  btoa(String.fromCharCode(...new Uint8Array(buf)))
    .replace(/\+/g, "-")
    .replace(/\//g, "_")
    .replace(/=+$/, "");

const unb64u = (s) =>
  Uint8Array.from(atob(s.replace(/-/g, "+").replace(/_/g, "/")), (c) => c.charCodeAt(0));

const hmacKey = (secret, usage) => {
  const k = `${secret}|${usage.join(",")}`;
  let p = hmacKeyCache.get(k);
  if (!p) {
    p = crypto.subtle.importKey(
      "raw",
      enc.encode(secret),
      { name: "HMAC", hash: "SHA-256" },
      false,
      usage
    );
    cacheSet(hmacKeyCache, k, p, 32);
  }
  return p;
};

async function sign(env, payload) {
  const body = b64u(enc.encode(JSON.stringify(payload)));
  const sig = await crypto.subtle.sign(
    "HMAC",
    await hmacKey(env.SIGN_KEY, ["sign"]),
    enc.encode(body)
  );
  return body + "." + b64u(sig);
}

async function unsign(env, tok) {
  const [body, sig] = String(tok || "").split(".");
  if (!body || !sig) throw new HttpError(400, "সেশন টোকেন ভুল");
  let ok = false;
  try {
    ok = await crypto.subtle.verify(
      "HMAC",
      await hmacKey(env.SIGN_KEY, ["verify"]),
      unb64u(sig),
      enc.encode(body)
    );
  } catch {}
  if (!ok) throw new HttpError(400, "সেশন টোকেন ভুল");
  const p = JSON.parse(new TextDecoder().decode(unb64u(body)));
  if (Date.now() / 1000 > p.exp) throw new HttpError(410, "সেশনের মেয়াদ শেষ, আবার শুরু করুন");
  return p;
}

// ───────── Revocation Helpers (Per-Book Atomic KV + Isolate Cache) ─────────
async function markBookRevoked(env, c, bid, mode) {
  const bidLower = bid.toLowerCase();
  const nowMs = Date.now();
  const ttlSec = Math.max(c.dlSec, c.readSec, 3600);
  const entry = { mode, at: Math.floor(nowMs / 1000), exp: nowMs + ttlSec * 1000 };
  cacheSet(localRevokedBooks, bidLower, entry, 1000);
  cacheSet(kvBookRevokeCache, bidLower, { entry, until: nowMs + KV_REVOKED_SYNC_MS }, 2000);
  purgeBookMemChunks(bidLower);
  hotBookCache.delete(bidLower);
  if (env.KV && typeof env.KV.put === "function") {
    try {
      await env.KV.put(`rev:${bidLower}`, JSON.stringify(entry), { expirationTtl: ttlSec });
    } catch (e) {
      console.log("KV revoke ব্যর্থ:", String(e).slice(0, 120));
    }
  }
}

async function clearBookRevoked(env, bid) {
  const bidLower = bid.toLowerCase();
  localRevokedBooks.delete(bidLower);
  kvBookRevokeCache.delete(bidLower);
  if (env.KV && typeof env.KV.delete === "function") {
    await env.KV.delete(`rev:${bidLower}`).catch(() => {});
  }
}

function getLocalRevocationEntry(bid) {
  const bidLower = bid.toLowerCase();
  const nowMs = Date.now();
  const local = localRevokedBooks.get(bidLower);
  if (local && local.exp > nowMs) return local;
  if (local) localRevokedBooks.delete(bidLower);
  return null;
}

async function getRevocationEntry(env, bid) {
  const bidLower = bid.toLowerCase();
  const local = getLocalRevocationEntry(bidLower);
  if (local) return local;

  const nowMs = Date.now();
  if (env.KV && typeof env.KV.get === "function") {
    const cached = kvBookRevokeCache.get(bidLower);
    if (cached && cached.until > nowMs) {
      if (cached.entry && cached.entry.exp > nowMs) return cached.entry;
      return null;
    }

    let inflight = kvBookRevokeInflight.get(bidLower);
    if (!inflight) {
      inflight = (async () => {
        try {
          const parsed = await env.KV.get(`rev:${bidLower}`, "json");
          const entry = parsed && parsed.exp > Date.now() ? parsed : null;
          cacheSet(kvBookRevokeCache, bidLower, { entry, until: Date.now() + KV_REVOKED_SYNC_MS }, 2000);
          return entry;
        } catch {
          cacheSet(kvBookRevokeCache, bidLower, { entry: null, until: Date.now() + 5000 }, 2000);
          return null;
        }
      })().finally(() => kvBookRevokeInflight.delete(bidLower));
      kvBookRevokeInflight.set(bidLower, inflight);
    }
    return inflight;
  }
  return null;
}

function assertRevokedSync(revoked, p) {
  if (!revoked) return;
  if (revoked.mode === "deleted") {
    purgeBookMemChunks(p.bid);
    throw new HttpError(404, "বইটি স্থায়ীভাবে মুছে ফেলা হয়েছে");
  }
  if (revoked.mode === "private") {
    purgeBookMemChunks(p.bid);
    if (!p.own && (p.iat || 0) <= revoked.at) {
      throw new HttpError(403, "বইটি প্রাইভেট করা হয়েছে");
    }
  }
}

// ───────── Upload-part tickets (fallback proxy authorisation) ─────────
async function partSigner(env) {
  const key = await hmacKey(env.SIGN_KEY, ["sign"]);
  return async (url, exp) => b64u(await crypto.subtle.sign("HMAC", key, enc.encode(`part|${exp}|${url}`)));
}

const HOP_HEADERS = new Set([
  "host", "content-length", "connection", "transfer-encoding", "keep-alive", "upgrade", "te", "trailer",
  "expect", "origin", "referer", "cookie", "user-agent", "accept-encoding",
]);

// ───────── Authentication (Stateless HS256 / JWKS ES256 & RS256 + L2 KV JWKS + API Fallback) ─────────
function parseJwtParts(token) {
  const parts = String(token || "").split(".");
  if (parts.length !== 3 || !parts[0] || !parts[1] || !parts[2]) return null;
  try {
    const hdr = JSON.parse(new TextDecoder().decode(unb64u(parts[0])));
    const pl = JSON.parse(new TextDecoder().decode(unb64u(parts[1])));
    return { hdr, pl, signingInput: parts[0] + "." + parts[1], sig: parts[2] };
  } catch {
    return null;
  }
}

async function fetchJwks(sbUrl, env, ctx, force = false) {
  const base = sbUrl.replace(/\/+$/, "");
  if (!force) {
    const hit = jwksCache.get(base);
    if (hit && hit.until > Date.now()) return hit.keys;
  } else {
    const last = jwksLastRefresh.get(base) || 0;
    if (Date.now() - last < JWKS_REFRESH_COOLDOWN_MS) {
      const hit = jwksCache.get(base);
      if (hit) return hit.keys;
    }
    jwksLastRefresh.set(base, Date.now());
  }

  let inflight = jwksInflight.get(base);
  if (!inflight) {
    inflight = (async () => {
      try {
        if (!force && env && env.KV && typeof env.KV.get === "function") {
          const kvKeys = await env.KV.get(`jwks:${base}`, "json").catch(() => null);
          if (Array.isArray(kvKeys) && kvKeys.length) {
            cacheSet(jwksCache, base, { keys: kvKeys, until: Date.now() + JWKS_CACHE_MS }, 8);
            return kvKeys;
          }
        }
        const r = await fetch(`${base}/auth/v1/.well-known/jwks.json`);
        if (!r.ok) {
          if (r.body) await r.body.cancel().catch(() => {});
          cacheSet(jwksCache, base, { keys: [], until: Date.now() + 5 * 60 * 1000 }, 8);
          return [];
        }
        const j = await r.json().catch(() => ({}));
        const keys = Array.isArray(j.keys) ? j.keys : [];
        cacheSet(jwksCache, base, { keys, until: Date.now() + JWKS_CACHE_MS }, 8);
        if (keys.length && env && env.KV && typeof env.KV.put === "function") {
          runBg(ctx, env.KV.put(`jwks:${base}`, JSON.stringify(keys), { expirationTtl: 3600 }));
        }
        return keys;
      } catch {
        return [];
      }
    })().finally(() => jwksInflight.delete(base));
    jwksInflight.set(base, inflight);
  }
  return inflight;
}

function importJwkCached(alg, jwk) {
  const cacheId = `${alg}|${jwk.kid || jwk.x || jwk.n || ""}`;
  let p = jwkKeyCache.get(cacheId);
  if (!p) {
    if (alg === "ES256" && jwk.kty === "EC" && jwk.crv === "P-256") {
      p = crypto.subtle.importKey("jwk", jwk, { name: "ECDSA", namedCurve: "P-256" }, false, ["verify"]);
    } else if (alg === "RS256" && jwk.kty === "RSA") {
      p = crypto.subtle.importKey("jwk", jwk, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["verify"]);
    } else {
      return null;
    }
    p = p.catch((e) => {
      jwkKeyCache.delete(cacheId);
      throw e;
    });
    cacheSet(jwkKeyCache, cacheId, p, 32);
  }
  return p;
}

async function verifyJwtWithJwks(env, parsed, ctx) {
  const alg = parsed.hdr && parsed.hdr.alg;
  if (alg !== "ES256" && alg !== "RS256") return null;
  let keys = await fetchJwks(env.SUPABASE_URL, env, ctx, false);
  const kid = parsed.hdr.kid;
  if (kid && !keys.some((k) => k.kid === kid)) {
    keys = await fetchJwks(env.SUPABASE_URL, env, ctx, true);
  }
  if (!keys.length) return null;

  const candidates = kid
    ? keys.filter((k) => k.kid === kid)
    : keys.filter((k) => (alg === "ES256" ? k.kty === "EC" : k.kty === "RSA"));
  if (!candidates.length) return false;

  const sigBytes = unb64u(parsed.sig);
  const dataBytes = enc.encode(parsed.signingInput);
  const verifyAlgo = alg === "ES256" ? { name: "ECDSA", hash: "SHA-256" } : { name: "RSASSA-PKCS1-v1_5" };

  for (const jwk of candidates) {
    try {
      const keyP = importJwkCached(alg, jwk);
      if (!keyP) continue;
      if (await crypto.subtle.verify(verifyAlgo, await keyP, sigBytes, dataBytes)) {
        return true;
      }
    } catch {}
  }
  return false;
}

async function authUser(req, env, c, ctx = null) {
  if (c.allowAnon && !(req.headers.get("Authorization") || "").startsWith("Bearer ")) return "anon";
  if (!env.SUPABASE_URL) {
    if (c.allowAnon) return "anon";
    throw new HttpError(500, "সার্ভার কনফিগ অসম্পূর্ণ (SUPABASE_URL)");
  }
  const auth = req.headers.get("Authorization") || "";
  if (!auth.startsWith("Bearer ")) throw new HttpError(401, "লগইন করুন");
  const jwt = auth.slice(7).trim();
  const parsed = parseJwtParts(jwt);
  const nowSec = Math.floor(Date.now() / 1000);
  if (parsed && parsed.pl) {
    if (typeof parsed.pl.exp === "number" && parsed.pl.exp <= nowSec) {
      throw new HttpError(401, "লগইন মেয়াদোত্তীর্ণ বা ভুল");
    }
    if (typeof parsed.pl.nbf === "number" && parsed.pl.nbf > nowSec + 30) {
      throw new HttpError(401, "লগইন মেয়াদোত্তীর্ণ বা ভুল");
    }
  }

  const strictApi = String(env.AUTH_STRICT_API || "").toLowerCase() === "true";

  if (!strictApi && parsed && parsed.hdr && parsed.pl && typeof parsed.pl.sub === "string" && parsed.pl.sub) {
    const sub = String(parsed.pl.sub).trim();
    const expectedIss = `${String(env.SUPABASE_URL || "").replace(/\/+$/, "")}/auth/v1`;
    const issOk = !parsed.pl.iss || String(parsed.pl.iss).replace(/\/+$/, "") === expectedIss;
    const roleOk = parsed.pl.role === "authenticated";
    if (!UUID.test(sub) || !issOk || !roleOk) {
      throw new HttpError(401, "লগইন মেয়াদোত্তীর্ণ বা ভুল");
    }

    if (env.SUPABASE_JWT_SECRET && parsed.hdr.alg === "HS256") {
      let ok = false;
      try {
        ok = await crypto.subtle.verify(
          "HMAC",
          await hmacKey(env.SUPABASE_JWT_SECRET, ["verify"]),
          unb64u(parsed.sig),
          enc.encode(parsed.signingInput)
        );
      } catch {}
      if (!ok) throw new HttpError(401, "লগইন মেয়াদোত্তীর্ণ বা ভুল");
      return sub;
    }

    if (parsed.hdr.alg === "ES256" || parsed.hdr.alg === "RS256") {
      const jwksOk = await verifyJwtWithJwks(env, parsed, ctx);
      if (jwksOk === true) return sub;
      if (jwksOk === false) throw new HttpError(401, "লগইন মেয়াদোত্তীর্ণ বা ভুল");
    }
  }

  const th = Array.from(new Uint8Array(await crypto.subtle.digest("SHA-256", enc.encode(jwt))))
    .map((x) => x.toString(16).padStart(2, "0"))
    .join("");
  const hit = authCache.get(th);
  if (hit && hit.until > Date.now()) return hit.uid;

  let inflight = authInflight.get(th);
  if (!inflight) {
    inflight = (async () => {
      const r = await fetch(env.SUPABASE_URL.replace(/\/+$/, "") + "/auth/v1/user", {
        headers: { Authorization: auth, apikey: env.SUPABASE_ANON_KEY || DEFAULTS.SUPABASE_ANON_KEY },
      });
      if (!r.ok) {
        if (r.body) await r.body.cancel().catch(() => {});
        throw new HttpError(401, "লগইন মেয়াদোত্তীর্ণ বা ভুল");
      }
      const u = await r.json();
      if (!u.id) throw new HttpError(401, "লগইন ভুল");
      const expMs = parsed && parsed.pl && typeof parsed.pl.exp === "number"
        ? parsed.pl.exp * 1000
        : Date.now() + AUTH_CACHE_MS;
      cacheSet(authCache, th, { uid: u.id, until: Math.min(Date.now() + AUTH_CACHE_MS, expMs) }, 1000);
      return u.id;
    })().finally(() => authInflight.delete(th));
    authInflight.set(th, inflight);
  }
  return inflight;
}

// ───────── Supabase REST (service_role) ─────────
async function sb(env, path, init = {}) {
  const key = env.SUPABASE_SERVICE_KEY;
  return fetch(env.SUPABASE_URL.replace(/\/+$/, "") + "/rest/v1/" + path, {
    ...init,
    headers: {
      apikey: key,
      Authorization: "Bearer " + key,
      "Content-Type": "application/json",
      ...(init.headers || {}),
    },
  });
}

async function sbDiscard(env, path, init = {}) {
  const r = await sb(env, path, {
    ...init,
    headers: { Prefer: "return=minimal", ...(init.headers || {}) },
  });
  if (!r.ok) {
    const text = await r.text().catch(() => "");
    return { ok: false, status: r.status, text };
  }
  if (r.body) await r.body.cancel().catch(() => {});
  return { ok: true, status: r.status, text: "" };
}

async function sbGet(env, path) {
  const r = await sb(env, path);
  if (!r.ok) throw new Error(`Supabase ${r.status} ${(await r.text()).slice(0, 200)}`);
  return r.json();
}

async function sbGetBook(env, filter, cols) {
  if (hasPrivateCol) {
    const r = await sb(env, `books?${filter}&select=${cols},is_private&limit=1`);
    if (r.ok) return (await r.json())[0] || null;
    const txt = await r.text();
    if (r.status === 400 && txt.includes("is_private")) {
      hasPrivateCol = false;
    } else {
      throw new Error(`Supabase ${r.status} ${txt.slice(0, 200)}`);
    }
  }
  const rows = await sbGet(env, `books?${filter}&select=${cols}&limit=1`);
  return rows[0] || null;
}

// ───────── Multi-account Hugging Face storage ─────────
const REPO_RE = /^[A-Za-z0-9._-]+\/[A-Za-z0-9._-]+$/;
const GIB = 1024 ** 3;

function tokKey(env, usage) {
  const secret = env.TOKEN_KEY || env.SIGN_KEY;
  const k = `${secret}|${usage.join(",")}`;
  let p = tokKeyCache.get(k);
  if (!p) {
    p = (async () => {
      const raw = await crypto.subtle.digest("SHA-256", enc.encode("hf-token|" + secret));
      return crypto.subtle.importKey("raw", raw, "AES-GCM", false, usage);
    })().catch((e) => {
      tokKeyCache.delete(k);
      throw e;
    });
    cacheSet(tokKeyCache, k, p, 16);
  }
  return p;
}

async function encryptToken(env, token) {
  const iv = crypto.getRandomValues(new Uint8Array(12));
  const ct = await crypto.subtle.encrypt({ name: "AES-GCM", iv }, await tokKey(env, ["encrypt"]), enc.encode(token));
  return "v1." + b64u(iv) + "." + b64u(ct);
}

async function decryptToken(env, s) {
  const [v, iv, ct] = String(s || "").split(".");
  if (v !== "v1" || !iv || !ct) throw new Error("token_enc ফরম্যাট ভুল");
  const pt = await crypto.subtle.decrypt({ name: "AES-GCM", iv: unb64u(iv) }, await tokKey(env, ["decrypt"]), unb64u(ct));
  return new TextDecoder().decode(pt);
}

function getSecretAccountsMap(env) {
  if (!env.HF_ACCOUNTS_JSON) return null;
  try {
    const m = JSON.parse(env.HF_ACCOUNTS_JSON);
    return m && typeof m === "object" && !Array.isArray(m) ? m : null;
  } catch {
    return null;
  }
}

async function hfConfFor(env, c, repo, ctx = null) {
  repo = repo || c.repo;
  if (!REPO_RE.test(repo)) throw new HttpError(400, "স্টোরেজ রেপো ভুল");
  const hit = tokenCache.get(repo);
  if (hit && hit.until > Date.now()) return { ...c, repo, token: hit.token };

  let p = hfConfInflight.get(repo);
  if (!p) {
    p = (async () => {
      const secretMap = getSecretAccountsMap(env);
      if (secretMap && typeof secretMap[repo] === "string" && secretMap[repo].trim()) {
        const token = secretMap[repo].trim();
        cacheSet(tokenCache, repo, { token, until: Date.now() + TOKEN_CACHE_MS }, 100);
        return token;
      }

      const kvKey = `hf_acc:${repo}`;
      if (env.KV && typeof env.KV.get === "function") {
        try {
          const kvVal = await env.KV.get(kvKey);
          if (kvVal === "__none__") {
            if (repo === c.repo && c.token) {
              cacheSet(tokenCache, repo, { token: c.token, until: Date.now() + TOKEN_CACHE_MS }, 100);
              return c.token;
            }
          } else if (kvVal) {
            const token = await decryptToken(env, kvVal);
            cacheSet(tokenCache, repo, { token, until: Date.now() + TOKEN_CACHE_MS }, 100);
            return token;
          }
        } catch (e) {
          console.log("KV পড়া যায়নি:", String(e).slice(0, 120));
        }
      }

      let row = null, qerr = false;
      try {
        [row] = await sbGet(env, `hf_accounts?repo=eq.${encodeURIComponent(repo)}&select=token_enc&limit=1`);
      } catch (e) {
        qerr = true;
        console.log("hf_accounts পড়া যায়নি:", String(e).slice(0, 150));
      }

      let token = null;
      if (row) {
        token = await decryptToken(env, row.token_enc);
        if (env.KV && typeof env.KV.put === "function") {
          runBg(ctx, env.KV.put(kvKey, row.token_enc, { expirationTtl: KV_ACCOUNT_TTL_SEC }));
        }
      } else if (repo === c.repo && c.token) {
        token = c.token;
        if (!qerr && env.KV && typeof env.KV.put === "function") {
          runBg(ctx, env.KV.put(kvKey, "__none__", { expirationTtl: KV_ACCOUNT_TTL_SEC }));
        }
      } else if (qerr) {
        throw new Error("hf_accounts পড়া যায়নি");
      }

      if (!token) throw new HttpError(404, "এই বইয়ের স্টোরেজ অ্যাকাউন্ট নিবন্ধিত নেই");
      cacheSet(tokenCache, repo, { token, until: Date.now() + TOKEN_CACHE_MS }, 100);
      return token;
    })().finally(() => hfConfInflight.delete(repo));
    hfConfInflight.set(repo, p);
  }
  return { ...c, repo, token: await p };
}

async function pickAccount(env, c, size) {
  let rows = [];
  try {
    rows = await sbGet(env, "hf_accounts?active=eq.true&select=repo,used_bytes,capacity_bytes");
  } catch (e) {
    console.log("hf_accounts তালিকা পড়া যায়নি, পুরনো অ্যাকাউন্ট ব্যবহার হচ্ছে:", String(e).slice(0, 150));
  }
  if (!rows.length) return c.repo;
  const free = (r) => Number(r.capacity_bytes) - Number(r.used_bytes);
  const best = rows.filter((r) => free(r) >= size).sort((a, b) => free(b) - free(a))[0];
  if (!best) throw new HttpError(503, "স্টোরেজ এখন ভরে গেছে, অ্যাডমিনের সাথে যোগাযোগ করুন");
  return best.repo;
}

async function adminOnly(req, env, c, ctx = null) {
  const uid = await authUser(req, env, c, ctx);
  if (uid === "anon") throw new HttpError(401, "লগইন করুন");
  const [me] = await sbGet(env, `profiles?id=eq.${uid}&select=role,banned&limit=1`);
  if (!me || me.banned || me.role !== "admin") throw new HttpError(403, "শুধু অ্যাডমিন");
  return uid;
}

async function verifyHfAccount(c, repo, token) {
  const acc = { ...c, repo, token };
  const who = await hfFetch(acc, `${c.ep}/api/whoami-v2`);
  if (!who.ok) {
    if (who.body) await who.body.cancel().catch(() => {});
    throw new HttpError(400, "HF টোকেন ভুল বা মেয়াদোত্তীর্ণ");
  }
  const me = await who.json().catch(() => ({}));
  const [ns, name] = repo.split("/");
  const r = await hfFetch(acc, `${c.ep}/api/datasets/${repo}`);
  if (r.body) await r.body.cancel().catch(() => {});
  if (r.status === 404) {
    const body = { type: "dataset", name, private: true };
    if (me.name && me.name !== ns) body.organization = ns;
    const mk = await hfFetch(acc, `${c.ep}/api/repos/create`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body),
    });
    const t = await mk.text().catch(() => "");
    if (!mk.ok && mk.status !== 409) {
      console.log("HF repo create ব্যর্থ", mk.status, t.slice(0, 200));
      throw new HttpError(400, `ডেটাসেট বানানো যায়নি (${mk.status})`);
    }
  } else if (!r.ok) {
    throw new HttpError(400, `ডেটাসেটে অ্যাক্সেস নেই (${r.status})`);
  }
  const probe = Array.from(new Uint8Array(await crypto.subtle.digest("SHA-256", enc.encode("probe"))))
    .map((x) => x.toString(16).padStart(2, "0")).join("");
  try {
    await lfsBatch(acc, probe, 5);
  } catch (e) {
    console.log("write probe ব্যর্থ", String(e).slice(0, 200));
    throw new HttpError(400, "টোকেনে এই ডেটাসেটে লেখার (Write) অনুমতি নেই");
  }
}

async function hfAccountList(req, env, c, ctx) {
  await adminOnly(req, env, c, ctx);
  const rows = await sbGet(env, "hf_accounts?select=repo,label,used_bytes,capacity_bytes,active,created_at&order=id.asc");
  return J(200, {
    ok: true,
    accounts: rows.map((r) => ({
      ...r,
      used_gb: +(Number(r.used_bytes) / GIB).toFixed(2),
      free_gb: +((Number(r.capacity_bytes) - Number(r.used_bytes)) / GIB).toFixed(2),
    })),
  });
}

async function hfAccountSave(req, env, c, ctx) {
  const [adminRes, bRes] = await Promise.all([
    wrapResult(adminOnly(req, env, c, ctx)),
    wrapResult(readJSON(req)),
  ]);
  if (!adminRes.ok) throw adminRes.err;
  if (!bRes.ok) throw bRes.err;
  const b = bRes.val;

  const repo = String(b.repo || "").trim();
  if (!REPO_RE.test(repo)) throw new HttpError(400, "repo ভুল (username/dataset-নাম)");
  const gb = (v, name, min) => {
    if (v === undefined || v === null) return undefined;
    const n = Number(v);
    if (!Number.isFinite(n) || n < min) throw new HttpError(400, name + " ভুল");
    return Math.round(n * GIB);
  };
  const patch = {};
  const cap = gb(b.capacity_gb, "capacity_gb", 0.001);
  const used = gb(b.used_gb, "used_gb", 0);
  if (cap !== undefined) patch.capacity_bytes = cap;
  if (used !== undefined) patch.used_bytes = used;
  if (b.label !== undefined) patch.label = clip(b.label, 60);
  if (b.active !== undefined) {
    if (typeof b.active !== "boolean") throw new HttpError(400, "active ভুল");
    patch.active = b.active;
  }
  let row;
  if (b.token !== undefined) {
    const token = String(b.token).trim();
    if (token.length < 10 || token.length > 300 || /\s/.test(token)) throw new HttpError(400, "token ভুল");
    await verifyHfAccount(c, repo, token);
    patch.repo = repo;
    patch.token_enc = await encryptToken(env, token);
    const r = await sb(env, "hf_accounts?on_conflict=repo", {
      method: "POST",
      headers: { Prefer: "resolution=merge-duplicates,return=representation" },
      body: JSON.stringify(patch),
    });
    if (!r.ok) throw new Error(`Supabase hf_accounts ${r.status} ${(await r.text()).slice(0, 200)}`);
    row = (await r.json())[0];
  } else {
    if (!Object.keys(patch).length) throw new HttpError(400, "বদলানোর কিছু দেওয়া হয়নি");
    const r = await sb(env, `hf_accounts?repo=eq.${encodeURIComponent(repo)}`, {
      method: "PATCH",
      headers: { Prefer: "return=representation" },
      body: JSON.stringify(patch),
    });
    if (!r.ok) throw new Error(`Supabase hf_accounts ${r.status} ${(await r.text()).slice(0, 200)}`);
    row = (await r.json())[0];
    if (!row) throw new HttpError(404, "এই অ্যাকাউন্ট নিবন্ধিত নেই");
  }
  tokenCache.delete(repo);
  if (env.KV && typeof env.KV.delete === "function") {
    await env.KV.delete(`hf_acc:${repo}`).catch(() => {});
  }
  return J(200, {
    ok: true,
    repo,
    active: row.active,
    used_gb: +(Number(row.used_bytes) / GIB).toFixed(2),
    capacity_gb: +(Number(row.capacity_bytes) / GIB).toFixed(2),
  });
}

async function findBySha(env, oid) {
  const rows = await sbGet(env, `books?sha256=eq.${oid}&select=id,status&limit=1`);
  return rows[0] || null;
}

async function insertBook(env, c, s, total) {
  const row = {
    title: s.meta.title || s.name.replace(/\.pdf$/i, ""),
    author: s.meta.author || null,
    category: s.cname || s.meta.category || null,
    category_id: s.cid || null,
    description: s.meta.description || null,
    size_bytes: total,
    sha256: s.oid,
    file_url: `${c.ep}/datasets/${c.repo}/resolve/main/${s.path}`,
    source_type: "file",
    status: "pending",
    uploader_id: s.uid === "anon" ? null : s.uid,
    hf_repo: c.repo,
    hf_path: s.path,
    rights_confirmed: true,
  };
  if (s.priv && hasPrivateCol) row.is_private = true;

  let r = await sb(env, "books", {
    method: "POST",
    headers: { Prefer: "return=representation" },
    body: JSON.stringify(row),
  });
  if (!r.ok && row.is_private) {
    const errTxt = await r.text();
    if (r.status === 400 && errTxt.includes("is_private")) {
      hasPrivateCol = false;
      delete row.is_private;
      r = await sb(env, "books", {
        method: "POST",
        headers: { Prefer: "return=representation" },
        body: JSON.stringify(row),
      });
    } else {
      throw new Error(`Supabase insert ${r.status} ${errTxt.slice(0, 300)}`);
    }
  }
  if (r.status === 409) throw new HttpError(409, "এই বইটি আগে থেকেই আছে");
  if (!r.ok) throw new Error(`Supabase insert ${r.status} ${(await r.text()).slice(0, 300)}`);
  const book = (await r.json())[0];
  if (s.tids && s.tids.length) {
    const tr = await sbDiscard(env, "book_tags", {
      method: "POST",
      headers: { Prefer: "resolution=ignore-duplicates,return=minimal" },
      body: JSON.stringify(s.tids.map((t) => ({ book_id: book.id, tag_id: t }))),
    });
    if (!tr.ok) console.log("ট্যাগ বসেনি", tr.text);
  }
  return book;
}

// ───────── Hugging Face LFS & Storage ─────────
async function hfFetch(c, url, init = {}, auth = true) {
  const headers = { ...(init.headers || {}) };
  if (auth && c.token) headers.Authorization = "Bearer " + c.token;
  return fetch(url, { ...init, headers });
}

async function hfJSON(c, url, body, headers, auth = true) {
  const r = await hfFetch(
    c,
    url,
    {
      method: "POST",
      headers: { "Content-Type": LFS, Accept: LFS, ...headers },
      body: JSON.stringify(body),
    },
    auth
  );
  if (!r.ok) throw new Error(`HF ${r.status} ${(await r.text()).slice(0, 300)}`);
  const t = await r.text();
  return t ? JSON.parse(t) : null;
}

async function lfsBatch(c, oid, size) {
  const out = await hfJSON(c, `${c.ep}/datasets/${c.repo}.git/info/lfs/objects/batch`, {
    operation: "upload",
    transfers: ["basic", "multipart"],
    objects: [{ oid, size }],
    hash_algo: "sha256",
    ref: { name: "main" },
  });
  const o = out && out.objects && out.objects[0];
  if (!o) throw new Error("HF LFS: খালি রেসপন্স");
  if (o.error) throw new Error(`HF LFS: ${o.error.code} ${o.error.message}`);
  return o;
}

function planFrom(o, size) {
  const up = o.actions && o.actions.upload;
  if (!up) return { plan: { mode: "exists" }, multi: false, completeHref: null };
  const h = up.header || {};
  if (h.chunk_size !== undefined) {
    const chunk = parseInt(h.chunk_size);
    if (!(chunk > 0)) throw new Error("HF LFS: chunk_size ভুল");
    const urls = Object.keys(h)
      .filter((k) => /^\d+$/.test(k))
      .sort((a, b) => a - b)
      .map((k) => String(h[k]));
    const need = Math.ceil(size / chunk);
    if (urls.length < need) throw new Error("HF LFS: পার্টের সংখ্যা অপর্যাপ্ত");
    return { plan: { mode: "multi", chunk, urls: urls.slice(0, need) }, multi: true, completeHref: up.href };
  }
  const headers = {};
  for (const [k, v] of Object.entries(h)) headers[k] = String(v);
  return { plan: { mode: "single", url: up.href, headers }, multi: false, completeHref: null };
}

async function lfsFinish(c, s, etags) {
  if (s.multi) {
    const parts = etags.map((etag, i) => ({ partNumber: i + 1, etag }));
    await hfJSON(c, s.completeHref, { oid: s.oid, parts }, {}, false);
  }
  if (s.verify) await hfJSON(c, s.verify.href, { oid: s.oid, size: s.size }, s.verify.header || {}, false);
}

async function commitOps(c, msg, ...ops) {
  const body =
    [{ key: "header", value: { summary: msg, description: "" } }, ...ops]
      .map((o) => JSON.stringify(o))
      .join("\n") + "\n";
  let last;
  for (let i = 0; i < 6; i++) {
    const r = await hfFetch(c, `${c.ep}/api/datasets/${c.repo}/commit/main`, {
      method: "POST",
      headers: { "Content-Type": "application/x-ndjson" },
      body,
    });
    if (r.ok) {
      if (r.body) await r.body.cancel().catch(() => {});
      return;
    }
    const errText = (await r.text()).slice(0, 200);
    last = `HF commit ${r.status} ${errText}`;
    if (r.status === 429) throw new HttpError(429, "সার্ভার এখন ব্যস্ত, কিছুক্ষণ পরে আবার চেষ্টা করুন");
    if (![409, 412, 429, 500, 502, 503].includes(r.status)) break;
    await new Promise((res) => setTimeout(res, 400 * 2 ** i + Math.random() * 300));
  }
  throw new Error(last);
}

const commitLFS = (c, path, oid, size) =>
  commitOps(c, "add " + path, { key: "lfsFile", value: { path, algo: "sha256", oid, size } });

const deleteFile = (c, path) =>
  commitOps(c, "remove " + path, { key: "deletedFile", value: { path } });

async function deleteFileSafe(c, path) {
  try {
    await deleteFile(c, path);
    return { ok: true, missing: false };
  } catch (e) {
    const msg = String(e).toLowerCase();
    if (msg.includes(" 404 ") || msg.includes("not found") || msg.includes("does not exist") || msg.includes("doesn't exist")) {
      return { ok: true, missing: true };
    }
    throw e;
  }
}

async function superSquash(c, branch = "main") {
  let last;
  for (let i = 0; i < 4; i++) {
    const r = await hfFetch(c, `${c.ep}/api/datasets/${c.repo}/super-squash/${encodeURIComponent(branch)}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ message: "Permanent purge of deleted book history" }),
    });
    if (r.ok) {
      if (r.body) await r.body.cancel().catch(() => {});
      return true;
    }
    last = `HF super-squash ${r.status} ${(await r.text()).slice(0, 200)}`;
    if (![409, 412, 429, 500, 502, 503].includes(r.status)) break;
    await new Promise((res) => setTimeout(res, 500 * 2 ** i + Math.random() * 300));
  }
  throw new Error(last);
}

async function readUpTo(resp, n) {
  const reader = resp.body.getReader();
  const chunks = [];
  let got = 0;
  while (got < n) {
    const { done, value } = await reader.read();
    if (done) break;
    chunks.push(value);
    got += value.length;
  }
  reader.cancel().catch(() => {});
  const out = new Uint8Array(Math.min(got, n));
  let o = 0;
  for (const ch of chunks) {
    const part = ch.subarray(0, out.length - o);
    out.set(part, o);
    o += part.length;
    if (o >= out.length) break;
  }
  return out;
}

async function peek(c, path) {
  const url = `${c.ep}/datasets/${c.repo}/resolve/main/${path}`;
  const get = async (rng) => {
    const r = await hfFetch(c, url, { headers: { Range: rng } });
    if (r.status !== 200 && r.status !== 206) {
      if (r.body) await r.body.cancel().catch(() => {});
      throw new Error(`HF peek ${r.status}`);
    }
    return { r, b: await readUpTo(r, 1024) };
  };
  const tailP = get("bytes=-1024");
  tailP.catch(() => {});
  const { r, b: head } = await get("bytes=0-1023");
  let total = 0;
  const cr = r.headers.get("Content-Range");
  if (r.status === 206 && cr && cr.includes("/")) total = parseInt(cr.split("/").pop());
  else total = parseInt(r.headers.get("Content-Length") || "0");
  if (!(total > 0)) throw new Error("সাইজ জানা যায়নি");
  if (total <= 1024) return { head, tail: head, total };
  const t = await tailP;
  return { head, tail: t.r.status === 206 ? t.b : null, total };
}

// ───────── Validation & Bounded Stream Helpers ─────────
const has = (buf, str) => {
  const n = enc.encode(str);
  outer: for (let i = 0; i + n.length <= buf.length; i++) {
    for (let j = 0; j < n.length; j++) if (buf[i + j] !== n[j]) continue outer;
    return true;
  }
  return false;
};

function validatePDF(head, tail, strictEOF) {
  if (!has(head.subarray(0, 1024), "%PDF-")) return "এটি PDF ফাইল নয়";
  if (strictEOF && tail && !has(tail, "%%EOF")) return "PDF অসম্পূর্ণ বা নষ্ট (শেষ অংশ পাওয়া যায়নি)";
  return null;
}

const validName = (n) =>
  typeof n === "string" && n.length > 4 && n.length <= 255 && n.toLowerCase().endsWith(".pdf");
const clip = (s, n) => Array.from(String(s ?? "").trim()).slice(0, n).join("");
const randId = () => b64u(crypto.getRandomValues(new Uint8Array(12))).replace(/[-_]/g, "x");

async function readBodyUpTo(req, maxBytes, tooBigMsg) {
  if (!req.body) return new Uint8Array(0);
  const reader = req.body.getReader();
  const chunks = [];
  let total = 0;
  while (true) {
    const { done, value } = await reader.read();
    if (done) break;
    total += value.byteLength;
    if (total > maxBytes) {
      reader.cancel().catch(() => {});
      throw new HttpError(413, tooBigMsg);
    }
    chunks.push(value);
  }
  const out = new Uint8Array(total);
  let off = 0;
  for (const ch of chunks) {
    out.set(ch, off);
    off += ch.byteLength;
  }
  return out;
}

async function readJSON(req) {
  const clRaw = (req.headers.get("content-length") || "").trim();
  if (clRaw && DIGITS.test(clRaw) && Number(clRaw) > 65536) {
    throw new HttpError(413, "অনুরোধ বড়");
  }
  const bytes = await readBodyUpTo(req, 65536, "অনুরোধ বড়");
  const t = new TextDecoder().decode(bytes);
  let v;
  try {
    v = JSON.parse(t);
  } catch {
    throw new HttpError(400, "অনুরোধ ভুল");
  }
  if (!v || typeof v !== "object" || Array.isArray(v)) throw new HttpError(400, "অনুরোধ ভুল");
  return v;
}

function normalizeReadRange(rng, maxChunk) {
  if (!rng) return null;
  const m = rng.match(/^bytes=(\d+)-(\d+)$/);
  if (m) {
    const start = Number(m[1]), end = Number(m[2]);
    if (!Number.isSafeInteger(start) || !Number.isSafeInteger(end) || end < start) return null;
    const clampedEnd = Math.min(end, start + maxChunk - 1);
    return `bytes=${start}-${clampedEnd}`;
  }
  const open = rng.match(/^bytes=(\d+)-$/);
  if (open) {
    const start = Number(open[1]);
    if (!Number.isSafeInteger(start)) return null;
    return `bytes=${start}-${start + maxChunk - 1}`;
  }
  const suf = rng.match(/^bytes=-(\d+)$/);
  if (suf) {
    const n = Number(suf[1]);
    if (!Number.isSafeInteger(n) || n <= 0) return null;
    return `bytes=-${Math.min(n, maxChunk)}`;
  }
  return null;
}

function clampRangeToSize(rng, size) {
  if (!rng || !(size > 0)) return { range: rng, unsatisfiable: false };
  const m = rng.match(/^bytes=(\d+)-(\d+)$/);
  if (m) {
    const start = Number(m[1]), end = Number(m[2]);
    if (start >= size) return { range: rng, unsatisfiable: true };
    return { range: `bytes=${start}-${Math.min(end, size - 1)}`, unsatisfiable: false };
  }
  const open = rng.match(/^bytes=(\d+)-$/);
  if (open) {
    const start = Number(open[1]);
    if (start >= size) return { range: rng, unsatisfiable: true };
    return { range: `bytes=${start}-${size - 1}`, unsatisfiable: false };
  }
  const suf = rng.match(/^bytes=-(\d+)$/);
  if (suf) {
    const n = Number(suf[1]);
    const start = Math.max(0, size - n);
    return { range: `bytes=${start}-${size - 1}`, unsatisfiable: false };
  }
  return { range: rng, unsatisfiable: false };
}

// ───────── Upload budget (site-wide + per-user) ─────────
function fetchUploadBudgetQueries(env, c, uid, withUser) {
  const since = (ms) => encodeURIComponent(new Date(Date.now() - ms).toISOString());
  const q = (ms, extra, max) => sbGet(env, `books?created_at=gt.${since(ms)}${extra}&select=id&limit=${max}`);
  return Promise.all([
    q(3600 * 1000, "", c.upHour),
    q(86400 * 1000, "", c.upDay),
    withUser && uid !== "anon" ? q(86400 * 1000, `&uploader_id=eq.${uid}`, c.upUserDay) : null,
  ]);
}

function assertUploadBudget([h, d, u], c, checkUser = true) {
  if (h.length >= c.upHour) throw new HttpError(429, "এই মুহূর্তে অনেক আপলোড চলছে, ১০-১৫ মিনিট পরে আবার চেষ্টা করুন");
  if (d.length >= c.upDay) throw new HttpError(429, "আজকের মতো আপলোডের সীমা শেষ, কাল আবার চেষ্টা করুন");
  if (checkUser && u && u.length >= c.upUserDay) throw new HttpError(429, "আপনার দৈনিক আপলোড সীমা শেষ, কাল আবার চেষ্টা করুন");
}

// ───────── App Helpers: /app/config & /me/quota ─────────
function isCustomDomainEdgeCache(env, c, reqUrl) {
  if (!c.edgeCache) return false;
  if (typeof caches === "undefined" || !caches.default) return false;
  try {
    return !new URL(reqUrl).hostname.toLowerCase().endsWith(".workers.dev");
  } catch {
    return false;
  }
}

function appConfig(env, c, reqUrl) {
  const emb = embedCfg(env);
  return J(200, {
    ok: true,
    version: "PDFGate v5.1.1",
    max_upload_mb: Math.floor(c.maxBytes / 1048576),
    max_cover_mb: Math.floor(c.coverMaxBytes / 1048576),
    proxy_max_mb: Math.floor(c.proxyMax / 1048576),
    allow_anon: c.allowAnon,
    edge_cache: isCustomDomainEdgeCache(env, c, reqUrl),
    device_cache_sec: c.devCacheSec,
    turnstile_sitekey: env.TURNSTILE_SITEKEY || null,
    google_client_id: env.GOOGLE_CLIENT_ID || null,
    turnstile_download: !!env.TURNSTILE_SECRET,
    turnstile_read: c.readTurnstile,
    turnstile_upload: String(env.UPLOAD_TURNSTILE || "off").toLowerCase() === "on" && !!env.TURNSTILE_SECRET,
    resumable: {
      upload_ttl_sec: c.sessionSec,
      download_ttl_sec: c.dlSec,
    },
    read: {
      strict_range: c.readStrict,
      max_chunk_mb: +(c.readMaxChunk / 1048576).toFixed(2),
      ticket_ttl_sec: c.readSec,
    },
    quotas: {
      dl_per_day: Number.isFinite(c.dlPerDay) ? c.dlPerDay : null,
      view_per_day: Number.isFinite(c.viewPerDay) ? c.viewPerDay : null,
      uploads_per_user_day: c.upUserDay,
      max_pending: parseInt(env.MAX_PENDING) || 10,
    },
    embed: { enabled: emb.on, guest_ready: guestReady(env) },
  });
}

async function meQuota(req, env, c, ctx) {
  const uid = await authUser(req, env, c, ctx);
  if (uid === "anon") throw new HttpError(401, "লগইন করুন");
  const since = encodeURIComponent(new Date(Date.now() - 86400 * 1000).toISOString());
  const maxPending = parseInt(env.MAX_PENDING) || 10;
  const [[me], pend, ups, dls, views] = await Promise.all([
    sbGet(env, `profiles?id=eq.${uid}&select=role,banned&limit=1`),
    sbGet(env, `books?uploader_id=eq.${uid}&status=eq.pending&select=id&limit=${maxPending}`),
    sbGet(env, `books?uploader_id=eq.${uid}&created_at=gt.${since}&select=id&limit=${c.upUserDay}`),
    countQuota(env, uid, "download", c.dlPerDay),
    countQuota(env, uid, "view", c.viewPerDay),
  ]);
  if (!me) throw new HttpError(404, "প্রোফাইল পাওয়া যায়নি");
  const staff = ["admin", "moderator"].includes(me.role);
  return J(200, {
    ok: true,
    user_id: uid,
    role: me.role,
    banned: !!me.banned,
    unlimited: staff,
    downloads: { used: dls, limit: staff || !Number.isFinite(c.dlPerDay) ? null : c.dlPerDay },
    views: { used: views, limit: staff || !Number.isFinite(c.viewPerDay) ? null : c.viewPerDay },
    uploads: { used: ups.length, limit: staff ? null : c.upUserDay },
    pending: { count: pend.length, limit: staff ? null : maxPending },
  });
}

// ───────── Route: /upload/init ─────────
async function uploadInit(req, env, c, ctx) {
  const ip = clientIP(req);
  const [rlIpOk, uidRes, bRes] = await Promise.all([
    checkRateLimit(env, "RL_IP", ipKey(ip)),
    wrapResult(authUser(req, env, c, ctx)),
    wrapResult(readJSON(req)),
  ]);
  if (!rlIpOk) throw new HttpError(429, "অনেক বেশি অনুরোধ, একটু পরে চেষ্টা করুন");
  if (!uidRes.ok) throw uidRes.err;
  const uid = uidRes.val;
  if (!bRes.ok) throw bRes.err;
  const b = bRes.val;

  const size = b.size;
  if (!validName(b.name)) throw new HttpError(400, "শুধু .pdf ফাইল গ্রহণযোগ্য");
  if (!Number.isInteger(size) || size <= 0) throw new HttpError(400, "ফাইল খালি বা সাইজ ভুল");
  if (size > c.maxBytes) throw new HttpError(413, `ফাইল সর্বোচ্চ ${Math.floor(c.maxBytes / 1048576)} MB পর্যন্ত`);
  const oid = String(b.sha256 || "").toLowerCase();
  if (!HEX64.test(oid)) throw new HttpError(400, "sha256 ভুল");
  if (b.head) {
    let hb;
    try {
      hb = Uint8Array.from(atob(b.head), (ch) => ch.charCodeAt(0));
    } catch {
      hb = new Uint8Array();
    }
    if (validatePDF(hb, null, false)) throw new HttpError(415, "এটি PDF ফাইল নয়");
  }
  if (b.rights_confirmed !== true) throw new HttpError(400, "আপলোডের অধিকার/কপিরাইট নিশ্চিত করতে হবে");
  if (b.category_id !== undefined && b.category_id !== null) {
    if (!Number.isInteger(b.category_id) || b.category_id <= 0) throw new HttpError(400, "category_id ভুল");
  }
  let tids = [];
  if (b.tag_ids !== undefined && b.tag_ids !== null) {
    if (!Array.isArray(b.tag_ids) || b.tag_ids.length > 5 || !b.tag_ids.every((n) => Number.isInteger(n) && n > 0)) {
      throw new HttpError(400, "tag_ids ভুল (সর্বোচ্চ ৫টি)");
    }
    tids = [...new Set(b.tag_ids)];
  }
  const priv = b.is_private === true;
  if (priv && uid === "anon") throw new HttpError(401, "প্রাইভেট বই আপলোডের জন্য লগইন করুন");

  const useTurnstile = String(env.UPLOAD_TURNSTILE || "off").toLowerCase() === "on";
  const hasCat = b.category_id !== undefined && b.category_id !== null;
  const maxPending = parseInt(env.MAX_PENDING) || 10;

  const [rlUserOk, , dup, catRows, tagRows, meRows, pend, acct, budgetRes] = await Promise.all([
    uid !== "anon" ? checkRateLimit(env, "RL_USER", uid) : Promise.resolve(true),
    useTurnstile ? verifyTurnstile(env, b.turnstile, ip) : Promise.resolve(),
    findBySha(env, oid),
    hasCat ? sbGet(env, `categories?id=eq.${b.category_id}&is_active=eq.true&select=id,name&limit=1`) : null,
    tids.length ? sbGet(env, `tags?id=in.(${tids.join(",")})&select=id`) : null,
    uid !== "anon" ? sbGet(env, `profiles?id=eq.${uid}&select=role,banned&limit=1`) : null,
    uid !== "anon"
      ? sbGet(env, `books?uploader_id=eq.${uid}&status=eq.pending&select=id&limit=${maxPending}`)
      : null,
    pickAccount(env, c, size),
    fetchUploadBudgetQueries(env, c, uid, true),
  ]);

  if (!rlUserOk) throw new HttpError(429, "অনেক বেশি অনুরোধ, একটু পরে চেষ্টা করুন");
  if (dup) throw new HttpError(409, "এই বইটি আগে থেকেই আছে");

  let cid = null, cname = null;
  if (hasCat) {
    const cat = catRows[0];
    if (!cat) throw new HttpError(400, "ক্যাটাগরি পাওয়া যায়নি");
    cid = cat.id;
    cname = cat.name;
  }
  if (tids.length && tagRows.length !== tids.length) throw new HttpError(400, "কোনো ট্যাগ পাওয়া যায়নি");

  if (uid !== "anon") {
    const me = meRows[0];
    if (me && me.banned) throw new HttpError(403, "আপনার অ্যাকাউন্ট নিষিদ্ধ");
    if (!me || !["admin", "moderator"].includes(me.role)) {
      if (pend.length >= maxPending) throw new HttpError(429, `অনুমোদনের অপেক্ষায় ${maxPending}টি বই আছে; অনুমোদন হলে আবার আপলোড করুন`);
    }
  }

  const staffUp = uid !== "anon" && meRows[0] && ["admin", "moderator"].includes(meRows[0].role);
  assertUploadBudget(budgetRes, c, !staffUp);

  const cr = await hfConfFor(env, c, acct, ctx);
  const o = await lfsBatch(cr, oid, size);
  const { plan, multi, completeHref } = planFrom(o, size);
  const id = randId();
  const exp = Math.floor(Date.now() / 1000) + c.sessionSec;

  plan.pexp = exp;
  if (plan.mode === "multi") {
    plan.canProxy = plan.chunk <= c.proxyMax;
    if (plan.canProxy) {
      const signUrl = await partSigner(env);
      plan.psigs = await Promise.all(plan.urls.map((u) => signUrl(u, exp)));
    }
  } else if (plan.mode === "single") {
    plan.canProxy = size <= c.proxyMax;
    if (plan.canProxy) plan.psig = await (await partSigner(env))(plan.url, exp);
  }
  plan.proxyMax = c.proxyMax;

  const session = {
    typ: "up",
    uid,
    hr: acct,
    oid,
    size,
    multi,
    completeHref,
    parts: plan.urls ? plan.urls.length : 0,
    verify: o.actions && o.actions.verify ? { href: o.actions.verify.href, header: o.actions.verify.header || {} } : null,
    cid,
    cname,
    tids,
    priv: priv ? 1 : undefined,
    path: `pdf/${id.slice(0, 2)}/${id}.pdf`,
    name: clip(b.name, 255),
    meta: {
      title: clip(b.title, 200),
      author: clip(b.author, 100),
      category: clip(b.category, 50),
      description: clip(b.description, 1000),
    },
    exp,
  };
  return J(200, { token: await sign(env, session), session_exp: exp, plan });
}

// ───────── Route: PUT /upload/part (fallback streaming proxy to storage) ─────────
async function uploadPart(req, env, c) {
  const ip = clientIP(req);
  const [rlIpOk, key] = await Promise.all([
    checkRateLimit(env, "RL_IP", ipKey(ip)),
    hmacKey(env.SIGN_KEY, ["verify"]),
  ]);
  if (!rlIpOk) throw new HttpError(429, "অনেক বেশি অনুরোধ, একটু পরে চেষ্টা করুন");

  const q = new URL(req.url).searchParams;
  const target = q.get("u") || "";
  const sig = q.get("s") || "";
  const expStr = (q.get("e") || "").trim();
  if (!target || !sig || !DIGITS.test(expStr)) throw new HttpError(400, "অনুরোধ ভুল");
  const exp = Number(expStr);
  if (Date.now() / 1000 > exp) throw new HttpError(410, "সেশনের মেয়াদ শেষ, আবার শুরু করুন");

  let ok = false;
  try {
    ok = await crypto.subtle.verify("HMAC", key, unb64u(sig), enc.encode(`part|${exp}|${target}`));
  } catch {}
  if (!ok) throw new HttpError(403, "আপলোড অনুমতি ভুল");

  let t;
  try {
    t = new URL(target);
  } catch {
    throw new HttpError(400, "স্টোরেজ ঠিকানা ভুল");
  }
  if (t.protocol !== "https:") throw new HttpError(400, "স্টোরেজ ঠিকানা ভুল");

  const lenStr = (req.headers.get("content-length") || "").trim();
  if (!DIGITS.test(lenStr)) throw new HttpError(411, "Content-Length প্রয়োজন");
  const len = Number(lenStr);
  if (!(len > 0)) throw new HttpError(411, "Content-Length প্রয়োজন");
  if (len > c.proxyMax || len > c.maxBytes) {
    throw new HttpError(413, `প্রক্সি দিয়ে একবারে সর্বোচ্চ ${Math.floor(c.proxyMax / 1048576)} MB পাঠানো যায়`);
  }
  if (!req.body) throw new HttpError(400, "খালি অনুরোধ");

  const fh = {};
  const raw = req.headers.get("x-forward-headers");
  if (raw && raw.length <= 8192) {
    try {
      const p = JSON.parse(raw);
      if (p && typeof p === "object" && !Array.isArray(p)) {
        for (const [k, v] of Object.entries(p)) {
          const lk = k.toLowerCase();
          if (HOP_HEADERS.has(lk) || lk.startsWith("cf-") || lk.startsWith("x-forwarded")) continue;
          if (v === null || typeof v === "object") continue;
          fh[k] = String(v);
        }
      }
    } catch {}
  }
  if (!Object.keys(fh).some((k) => k.toLowerCase() === "content-type")) fh["Content-Type"] = "application/octet-stream";

  let body = req.body;
  if (typeof FixedLengthStream === "function") {
    const f = new FixedLengthStream(len);
    req.body.pipeTo(f.writable).catch(() => {});
    body = f.readable;
  } else {
    fh["Content-Length"] = String(len);
  }

  const r = await fetch(t.href, { method: "PUT", headers: fh, body, redirect: "manual", duplex: "half" });
  if (r.status >= 200 && r.status < 300) {
    if (r.body) await r.body.cancel().catch(() => {});
    const h = { "Content-Type": "application/json" };
    const et = r.headers.get("ETag");
    if (et) h.ETag = et;
    return new Response(JSON.stringify({ ok: true, etag: et || null }), { status: 200, headers: h });
  }
  const txt = (await r.text().catch(() => "")).slice(0, 300);
  console.log("পার্ট আপলোড ব্যর্থ", r.status, txt);
  throw new HttpError(r.status >= 400 && r.status < 600 ? r.status : 502, `স্টোরেজে পার্ট আপলোড ব্যর্থ (${r.status})`);
}

// ───────── Route: /upload/complete ─────────
async function uploadComplete(req, env, c, ctx) {
  const [uidRes, bRes] = await Promise.all([
    wrapResult(authUser(req, env, c, ctx)),
    wrapResult(readJSON(req)),
  ]);
  if (!uidRes.ok) throw uidRes.err;
  if (!bRes.ok) throw bRes.err;
  const uid = uidRes.val;
  const b = bRes.val;

  const s = await unsign(env, b.token);
  if (s.typ !== undefined && s.typ !== "up") throw new HttpError(403, "টোকেনের ধরন ভুল");
  if (s.uid !== uid) throw new HttpError(403, "এই সেশন আপনার নয়");

  const [cr, done] = await Promise.all([
    hfConfFor(env, c, s.hr || c.repo, ctx),
    sbGetBook(env, `hf_path=eq.${s.path}`, "id,status,file_url,size_bytes"),
  ]);
  c = cr;

  const doneResp = (d) =>
    J(200, {
      ok: true, book_id: d.id, status: d.status, is_private: !!d.is_private, repo: c.repo, path: s.path,
      size: d.size_bytes, sha256: s.oid, name: s.name, meta: s.meta, url: d.file_url,
    });
  if (done) return doneResp(done);

  const etags = Array.isArray(b.etags) ? b.etags.map(String) : [];
  if (s.multi && etags.length !== s.parts) throw new HttpError(400, "পার্টের ETag সংখ্যা মেলেনি");

  const maxPending = parseInt(env.MAX_PENDING) || 10;
  const [meRows, pend, dupSha, budgetRes] = await Promise.all([
    uid !== "anon" ? sbGet(env, `profiles?id=eq.${uid}&select=role,banned&limit=1`) : null,
    uid !== "anon"
      ? sbGet(env, `books?uploader_id=eq.${uid}&status=eq.pending&select=id&limit=${maxPending}`)
      : null,
    findBySha(env, s.oid),
    fetchUploadBudgetQueries(env, c, uid, true),
  ]);

  if (dupSha) throw new HttpError(409, "এই বইটি আগে থেকেই আছে");

  let staffUp = false;
  if (uid !== "anon") {
    const me = meRows && meRows[0];
    if (me && me.banned) throw new HttpError(403, "আপনার অ্যাকাউন্ট নিষিদ্ধ");
    staffUp = !!(me && ["admin", "moderator"].includes(me.role));
    if (!staffUp && pend && pend.length >= maxPending) {
      throw new HttpError(429, `অনুমোদনের অপেক্ষায় ${maxPending}টি বই আছে; অনুমোদন হলে আবার আপলোড করুন`);
    }
  }
  assertUploadBudget(budgetRes, c, !staffUp);

  await lfsFinish(c, s, etags);
  await commitLFS(c, s.path, s.oid, s.size);
  const { head, tail, total } = await peek(c, s.path);
  let bad = null;
  if (total !== s.size) bad = "সাইজ মেলেনি, আপলোড অসম্পূর্ণ";
  else bad = validatePDF(head, tail, c.strictEOF);
  if (bad) {
    try {
      await deleteFileSafe(c, s.path);
    } catch (e) {
      console.log("খারাপ ফাইল মোছা যায়নি", s.path, String(e));
    }
    throw new HttpError(422, bad);
  }
  let book;
  try {
    book = await insertBook(env, c, s, total);
  } catch (e) {
    let existing = null, verified = true;
    try {
      existing = await sbGetBook(env, `hf_path=eq.${s.path}`, "id,status,file_url,size_bytes");
    } catch {
      verified = false;
    }
    if (existing) return doneResp(existing);
    if (verified) {
      try {
        await deleteFileSafe(c, s.path);
      } catch (e2) {
        console.log("রোলব্যাকে ফাইল মোছা যায়নি", s.path, String(e2));
      }
    }
    throw e;
  }

  runBg(
    ctx,
    sbDiscard(env, "rpc/hf_usage_add", { method: "POST", body: JSON.stringify({ p_repo: c.repo, p_delta: total }) })
      .then((ur) => { if (!ur.ok) console.log("স্টোরেজ ব্যবহার গণনা ব্যর্থ", ur.status); })
  );

  return J(200, {
    ok: true,
    book_id: book.id,
    status: book.status,
    is_private: !!book.is_private,
    repo: c.repo,
    path: s.path,
    size: total,
    sha256: s.oid,
    name: s.name,
    meta: s.meta,
    url: book.file_url,
  });
}

// ───────── Bot protection: IP-bound signed tickets ─────────
function clientIP(req) {
  const ip = (req.headers.get("CF-Connecting-IP") || "").trim();
  if (!ip) throw new HttpError(400, "IP শনাক্ত করা যায়নি");
  return ip;
}

function ipKey(ip) {
  const m = ip.match(/^::ffff:(\d+\.\d+\.\d+\.\d+)$/i);
  if (m) return m[1];
  if (!ip.includes(":")) return ip;
  const [h, t] = ip.toLowerCase().split("::");
  const a = h ? h.split(":") : [];
  const b = t ? t.split(":") : [];
  const g = [...a, ...Array(Math.max(0, 8 - a.length - b.length)).fill("0"), ...b];
  return g.slice(0, 4).map((x) => (parseInt(x || "0", 16) || 0).toString(16)).join(":");
}

async function checkRateLimit(env, binding, key) {
  const b = env[binding];
  if (!b || typeof b.limit !== "function") return true;
  const { success } = await b.limit({ key });
  return !!success;
}

async function rateLimit(env, binding, key) {
  if (!(await checkRateLimit(env, binding, key))) {
    throw new HttpError(429, "অনেক বেশি অনুরোধ, একটু পরে চেষ্টা করুন");
  }
}

async function verifyTurnstile(env, token, ip) {
  if (!env.TURNSTILE_SECRET) return;
  if (typeof token !== "string" || !token || token.length > 2048) throw new HttpError(403, "বট যাচাই প্রয়োজন");
  const fd = new FormData();
  fd.append("secret", env.TURNSTILE_SECRET);
  fd.append("response", token);
  fd.append("remoteip", ip);
  let j = null;
  try {
    const r = await fetch("https://challenges.cloudflare.com/turnstile/v0/siteverify", { method: "POST", body: fd });
    j = await r.json();
  } catch {}
  if (!j || j.success !== true) throw new HttpError(403, "বট যাচাই ব্যর্থ");
}

async function countQuota(env, uid, action, max) {
  const limit = Number.isFinite(max) ? max : 1000;
  const since = encodeURIComponent(new Date(Date.now() - 86400 * 1000).toISOString());
  const q = `user_id=eq.${uid}&action=eq.${action}&created_at=gt.${since}&select=id&limit=${limit}`;
  let rows;
  try {
    rows = await sbGet(env, `file_tickets?${q}`);
  } catch (e) {
    console.log("file_tickets পড়া যায়নি, history দিয়ে চলছে (SQL চালান):", String(e).slice(0, 120));
    rows = await sbGet(env, `history?${q}`);
  }
  return rows.length;
}

function recordAnalyticsBg(env, uid, bid, action, ctx) {
  const since = encodeURIComponent(new Date(Date.now() - 3600 * 1000).toISOString());
  const work = (async () => {
    const [hr, dup] = await Promise.all([
      sbDiscard(env, "history", {
        method: "POST",
        body: JSON.stringify({ user_id: uid, book_id: bid, action, last_page: null }),
      }),
      sbGet(
        env,
        `history?user_id=eq.${uid}&book_id=eq.${bid}&action=eq.${action}&created_at=gt.${since}&select=id&limit=2`
      ).catch(() => null),
    ]);
    if (!hr.ok) console.log("history লেখা যায়নি", hr.status);
    if (dup && dup.length <= 1) {
      const col = action === "view" ? "view_count" : "download_count";
      const rr = await sbDiscard(env, "rpc/inc_book_counter", { method: "POST", body: JSON.stringify({ bid, col }) });
      if (!rr.ok) console.log("কাউন্টার বাড়েনি", rr.text);
    }
  })().catch((e) => console.log("অ্যানালিটিক্স ব্যর্থ:", String(e)));

  return runBg(ctx, work);
}

// ───────── Route: POST /download/ticket ─────────
async function downloadTicket(req, env, c, ctx) {
  const ip = clientIP(req);
  const [rlIpOk, uidRes, bRes] = await Promise.all([
    checkRateLimit(env, "RL_IP", ipKey(ip)),
    wrapResult(authUser(req, env, c, ctx)),
    wrapResult(readJSON(req)),
  ]);
  if (!rlIpOk) throw new HttpError(429, "অনেক বেশি অনুরোধ, একটু পরে চেষ্টা করুন");
  if (!uidRes.ok) throw uidRes.err;
  const uid = uidRes.val;
  if (uid === "anon") throw new HttpError(401, "লগইন করুন");
  if (!bRes.ok) throw bRes.err;
  const b = bRes.val;

  const bid = String(b.book_id || "").toLowerCase();
  if (!UUID.test(bid)) throw new HttpError(400, "book_id ভুল");
  if (b.scope !== "download" && b.scope !== "read") throw new HttpError(400, "scope ভুল");

  const action = b.scope === "download" ? "download" : "view";
  const maxQuota = action === "download" ? c.dlPerDay : c.viewPerDay;
  const requireTurnstile = b.scope === "download" || c.readTurnstile;
  const hotCachedPre = hotBookCache.get(bid);
  const r2ConfirmedHot = !!(hotCachedPre && hotCachedPre.exp > Date.now() && hotCachedPre.confirmed && !r2Warming.has(bid));

  const [rlUserOk, , [me], bk, hist, usedQuota, r2HeadObj] = await Promise.all([
    checkRateLimit(env, "RL_USER", uid),
    requireTurnstile ? verifyTurnstile(env, b.turnstile, ip) : Promise.resolve(),
    sbGet(env, `profiles?id=eq.${uid}&select=role,banned&limit=1`),
    sbGetBook(env, `id=eq.${bid}`, "id,status,uploader_id,title,author,size_bytes,sha256,hf_repo,hf_path,file_url"),
    b.scope === "read"
      ? sbGet(env, `history?user_id=eq.${uid}&book_id=eq.${bid}&action=eq.read&order=created_at.desc&limit=1&select=last_page`).catch(() => [])
      : Promise.resolve([]),
    Number.isFinite(maxQuota) ? countQuota(env, uid, action, maxQuota) : Promise.resolve(0),
    env.BUCKET && !r2ConfirmedHot ? env.BUCKET.head(r2Key(bid)).catch(() => null) : Promise.resolve(null),
  ]);

  if (!rlUserOk) throw new HttpError(429, "অনেক বেশি অনুরোধ, একটু পরে চেষ্টা করুন");
  if (!me || me.banned) throw new HttpError(403, "অনুমতি নেই");
  if (!bk) throw new HttpError(404, "বইটি খুঁজে পাওয়া যায়নি");

  const isOwner = bk.uploader_id === uid;
  if (bk.is_private === true && !isOwner) {
    throw new HttpError(403, "এটি একটি প্রাইভেট বই");
  }

  const staff = ["admin", "moderator"].includes(me.role);
  const pv = staff || isOwner;
  if (bk.status !== "approved" && !pv) throw new HttpError(403, "বইটি এখনও অনুমোদনের অপেক্ষায় আছে");

  const hs = hfSource(c, bk);
  if (!hs.path) throw new HttpError(404, "ফাইল পাথ পাওয়া যায়নি");

  const qKey = `${uid}|${action}`;
  const inflightQ = localQuotaInflight.get(qKey) || 0;
  const effectiveUsed = usedQuota + inflightQ;
  if (!staff && Number.isFinite(maxQuota) && effectiveUsed >= maxQuota) {
    throw new HttpError(429, "দৈনিক সীমা শেষ, কাল আবার চেষ্টা করুন");
  }

  // Defer quota insert only when safely below daily limit; enforce synchronously near limit
  const canDeferQuota = staff || !Number.isFinite(maxQuota) || (maxQuota > 5 && effectiveUsed < maxQuota - 3);
  if (canDeferQuota) {
    if (!staff && Number.isFinite(maxQuota)) {
      localQuotaInflight.set(qKey, inflightQ + 1);
    }
    const ftWork = sbDiscard(env, "file_tickets", {
      method: "POST",
      body: JSON.stringify({ user_id: uid, book_id: bid, action }),
    })
      .then((ft) => { if (!ft.ok) console.log("file_tickets লেখা যায়নি", ft.status); })
      .finally(() => {
        if (!staff && Number.isFinite(maxQuota)) {
          const cur = localQuotaInflight.get(qKey) || 0;
          if (cur <= 1) localQuotaInflight.delete(qKey);
          else localQuotaInflight.set(qKey, cur - 1);
        }
      });
    runBg(ctx, ftWork);
  } else {
    const ft = await sbDiscard(env, "file_tickets", {
      method: "POST",
      body: JSON.stringify({ user_id: uid, book_id: bid, action }),
    });
    if (!ft.ok) console.log("file_tickets লেখা যায়নি", ft.status);
  }

  recordAnalyticsBg(env, uid, bid, action, ctx);

  const sizeBytes = Number(bk.size_bytes) > 0 ? Number(bk.size_bytes) : null;
  const tooBigForR2 = c.r2MaxBytes > 0 && sizeBytes && sizeBytes > c.r2MaxBytes;
  const canUseR2 = !!(env.BUCKET && !tooBigForR2 && !bk.is_private);
  const hotCached = hotBookCache.get(bid);
  const hasR2 = !!(r2HeadObj || (canUseR2 && r2ConfirmedHot));
  const isHotKnown = !!(
    hasR2 ||
    c.r2Promote === 0 ||
    (hotCached && hotCached.exp > Date.now() && hotCached.r2)
  );
  const r2Eligible = !!(canUseR2 && isHotKnown);

  if (r2HeadObj) {
    cacheSet(hotBookCache, bid, { r2: true, confirmed: true, exp: Date.now() + HOT_BOOK_CACHE_MS }, 500);
  }

  let hcP;
  const hc = () => (hcP ||= hfConfFor(env, c, hs.repo, ctx));

  if (env.BUCKET && c.r2Promote > 0 && !hasR2) {
    runBg(
      ctx,
      bookHit(env, c, bid).then((hot) => {
        if (hot.r2) {
          cacheSet(hotBookCache, bid, { r2: true, confirmed: false, exp: Date.now() + HOT_BOOK_CACHE_MS }, 500);
          if (canUseR2 && !r2Warming.has(bid) && (r2Cooldown.get(bid) || 0) <= Date.now()) {
            return warmR2(env, hc, bid, hs.repo, hs.path, c.r2MaxBytes).catch(() => {});
          }
        }
      })
    );
  } else if (r2Eligible && !hasR2 && !r2Warming.has(bid) && (r2Cooldown.get(bid) || 0) <= Date.now()) {
    runBg(ctx, warmR2(env, hc, bid, hs.repo, hs.path, c.r2MaxBytes));
  }

  if (!hasR2) {
    const cacheKey = `${hs.repo}|${hs.path}`;
    const cached = hfSignedCache.get(cacheKey);
    if (!cached || cached.exp <= Date.now()) {
      runBg(
        ctx,
        hc().then((acc) => resolveHfSignedUrl(acc, hs.repo, hs.path, false, env, ctx))
      );
    }
  }

  const iat = Math.floor(Date.now() / 1000);
  const exp = iat + (b.scope === "download" ? c.dlSec : c.readSec);
  const t = await sign(env, {
    typ: "dl", sc: b.scope, uid, bid, ip: ipKey(ip), asn: Number(req.cf && req.cf.asn) || 0, pv, iat, exp,
    own: isOwner ? 1 : undefined,
    prv: bk.is_private === true ? 1 : undefined,
    r2: r2Eligible ? 1 : undefined,
    sz: sizeBytes || undefined,
    sh: bk.sha256 || undefined,
    hr: hs.repo === c.repo ? undefined : hs.repo, hp: hs.path, ti: String(bk.title || "book").slice(0, 80),
  });
  const u = new URL(req.url);
  const lastPage =
    b.scope === "read" && hist && hist[0] && Number.isInteger(hist[0].last_page) && hist[0].last_page >= 1
      ? hist[0].last_page
      : 1;

  return J(200, {
    ok: true,
    scope: b.scope,
    book_id: bid,
    title: bk.title || "book",
    author: bk.author || null,
    is_private: !!bk.is_private,
    size_bytes: sizeBytes,
    sha256: bk.sha256 || null,
    last_page: b.scope === "read" ? lastPage : undefined,
    read_strict: b.scope === "read" ? c.readStrict : undefined,
    max_chunk_bytes: b.scope === "read" && c.readStrict ? c.readMaxChunk : undefined,
    device_cache_sec: b.scope === "read" ? c.devCacheSec : undefined,
    exp,
    url: `${u.origin}/file/${bid}?t=${t}${b.scope === "download" ? "&dl=1" : ""}`,
  });
}

// ───────── HF Signed URL Resolution, Cross-Isolate L2 KV Cache & Zero-Probe Streaming ─────────
function computeSignedUrlExpMs(urlStr) {
  const nowMs = Date.now();
  const fallback = nowMs + HF_SIGNED_TTL_MS;
  try {
    const sp = new URL(urlStr).searchParams;
    const amzDate = sp.get("X-Amz-Date") || sp.get("x-amz-date");
    const amzExp = parseInt(sp.get("X-Amz-Expires") || sp.get("x-amz-expires") || "", 10);
    if (amzDate && Number.isFinite(amzExp) && amzExp > 0) {
      const m = amzDate.match(/^(\d{4})(\d{2})(\d{2})T(\d{2})(\d{2})(\d{2})Z$/);
      if (m) {
        const issuedMs = Date.UTC(+m[1], +m[2] - 1, +m[3], +m[4], +m[5], +m[6]);
        const validUntil = issuedMs + (amzExp - 60) * 1000;
        if (validUntil > nowMs + 30000) {
          return Math.min(validUntil, nowMs + 15 * 60 * 1000);
        }
      }
    }
    const expSec = parseInt(sp.get("Expires") || sp.get("expires") || sp.get("exp") || "", 10);
    if (Number.isFinite(expSec) && expSec > Math.floor(nowMs / 1000) + 90) {
      return Math.min((expSec - 60) * 1000, nowMs + 15 * 60 * 1000);
    }
  } catch {}
  return fallback;
}

function storeHfSignedEntry(key, entry, env, ctx) {
  cacheSet(hfSignedCache, key, entry, 500);
  if (!entry.auth && entry.exp > Date.now() && env && env.KV && typeof env.KV.put === "function") {
    const ttlSec = Math.floor((entry.exp - Date.now()) / 1000);
    if (ttlSec >= 90 && (hfUrlKvWritten.get(key) || 0) <= Date.now()) {
      cacheSet(hfUrlKvWritten, key, entry.exp - 30000, 500);
      hfUrlKvMiss.delete(key);
      runBg(ctx, env.KV.put(`hf_url:${key}`, JSON.stringify(entry), { expirationTtl: Math.max(60, ttlSec) }));
    }
  }
}

async function getHfUrlFromKv(env, repo, path) {
  if (!env || !env.KV || typeof env.KV.get !== "function") return null;
  const key = `${repo}|${path}`;
  if ((hfUrlKvMiss.get(key) || 0) > Date.now()) return null;
  try {
    const parsed = await env.KV.get(`hf_url:${key}`, "json");
    if (parsed && parsed.url && parsed.auth === false && parsed.exp > Date.now() + 5000) {
      cacheSet(hfSignedCache, key, parsed, 500);
      return parsed;
    }
  } catch {}
  cacheSet(hfUrlKvMiss, key, Date.now() + HF_URL_KV_MISS_MS, 500);
  return null;
}

function invalidateHfUrlCache(key, env, ctx) {
  hfSignedCache.delete(key);
  hfUrlKvWritten.delete(key);
  cacheSet(hfUrlKvMiss, key, Date.now() + HF_URL_KV_MISS_MS, 500);
  if (env && env.KV && typeof env.KV.delete === "function") {
    runBg(ctx, env.KV.delete(`hf_url:${key}`));
  }
}

async function resolveHfSignedUrl(acc, repo, path, forceRefresh = false, env = null, ctx = null) {
  const key = `${repo}|${path}`;
  if (!forceRefresh) {
    const hit = hfSignedCache.get(key);
    if (hit && hit.exp > Date.now()) return hit;
  } else {
    hfSignedCache.delete(key);
  }

  let inflight = hfResolveInflight.get(key);
  if (!inflight) {
    inflight = (async () => {
      if (!forceRefresh) {
        const kvEntry = await getHfUrlFromKv(env, repo, path);
        if (kvEntry) return kvEntry;
      }
      let curUrl = `${acc.ep}/datasets/${repo}/resolve/main/${path}`;
      let sendAuth = true;
      const epOrigin = new URL(acc.ep).origin;
      for (let hop = 0; hop < 4; hop++) {
        const r = await hfFetch(
          acc,
          curUrl,
          { headers: { Range: "bytes=0-0" }, redirect: "manual" },
          sendAuth
        );
        if (r.body) await r.body.cancel().catch(() => {});
        if (r.status >= 300 && r.status < 400) {
          const loc = r.headers.get("Location");
          if (!loc) break;
          const next = new URL(loc, curUrl);
          sendAuth = next.origin === epOrigin;
          curUrl = next.href;
          if (!sendAuth) {
            const entry = { url: curUrl, auth: false, exp: computeSignedUrlExpMs(curUrl) };
            storeHfSignedEntry(key, entry, env, ctx);
            return entry;
          }
          continue;
        }
        if (r.ok || r.status === 206) {
          const entry = { url: curUrl, auth: sendAuth, exp: Date.now() + HF_SIGNED_TTL_MS };
          storeHfSignedEntry(key, entry, env, ctx);
          return entry;
        }
        throw new HttpError(r.status, "হাগিং ফেস প্রাইভেট স্টোরেজ থেকে ফাইল লোড করা যায়নি");
      }
      return { url: `${acc.ep}/datasets/${repo}/resolve/main/${path}`, auth: true, exp: 0 };
    })().finally(() => {
      if (hfResolveInflight.get(key) === inflight) hfResolveInflight.delete(key);
    });
    hfResolveInflight.set(key, inflight);
  }
  return inflight;
}

function validateNonPartialLimit(r, rangeHeader, maxNonPartialBytes) {
  if (rangeHeader && r.status === 200 && maxNonPartialBytes > 0) {
    const cl = Number(r.headers.get("Content-Length") || 0);
    if (cl > maxNonPartialBytes) return false;
  }
  return true;
}

async function resolveAndStreamOnce(acc, repo, path, rangeHeader, maxNonPartialBytes, forceRefresh, env, ctx) {
  const key = `${repo}|${path}`;
  if (forceRefresh) hfSignedCache.delete(key);

  const cached = !forceRefresh ? hfSignedCache.get(key) : null;
  if (cached && cached.exp > Date.now()) {
    const headers = rangeHeader ? { Range: rangeHeader } : {};
    const r = await hfFetch(acc, cached.url, { headers }, cached.auth);
    return { r, fromCache: true, cacheExp: cached.exp };
  }

  if (!forceRefresh) {
    const kvEntry = await getHfUrlFromKv(env, repo, path);
    if (kvEntry) {
      const headers = rangeHeader ? { Range: rangeHeader } : {};
      const r = await fetch(kvEntry.url, { headers });
      return { r, fromCache: true, cacheExp: kvEntry.exp };
    }
  }

  const existingInflight = hfResolveInflight.get(key);
  if (existingInflight) {
    const target = await existingInflight;
    const headers = rangeHeader ? { Range: rangeHeader } : {};
    const r = await hfFetch(acc, target.url, { headers }, target.auth);
    return { r, fromCache: target.exp > 0, cacheExp: target.exp };
  }

  let settleResolve, settleReject;
  const flight = new Promise((res, rej) => {
    settleResolve = res;
    settleReject = rej;
  });
  flight.catch(() => {});
  hfResolveInflight.set(key, flight);
  let settled = false;

  try {
    let curUrl = `${acc.ep}/datasets/${repo}/resolve/main/${path}`;
    let sendAuth = true;
    const epOrigin = new URL(acc.ep).origin;
    const reqHeaders = rangeHeader ? { Range: rangeHeader } : {};

    for (let hop = 0; hop < 4; hop++) {
      const r = await hfFetch(acc, curUrl, { headers: reqHeaders, redirect: "manual" }, sendAuth);
      if (r.status >= 300 && r.status < 400) {
        if (r.body) await r.body.cancel().catch(() => {});
        const loc = r.headers.get("Location");
        if (!loc) break;
        const next = new URL(loc, curUrl);
        sendAuth = next.origin === epOrigin;
        curUrl = next.href;
        if (!sendAuth) {
          const entry = { url: curUrl, auth: false, exp: computeSignedUrlExpMs(curUrl) };
          storeHfSignedEntry(key, entry, env, ctx);
          settled = true;
          settleResolve(entry);
          if (hfResolveInflight.get(key) === flight) hfResolveInflight.delete(key);
          const cdnRes = await fetch(curUrl, { headers: reqHeaders });
          return { r: cdnRes, fromCache: true, cacheExp: entry.exp };
        }
        continue;
      }
      if (r.ok || r.status === 206) {
        const entry = { url: curUrl, auth: sendAuth, exp: Date.now() + HF_SIGNED_TTL_MS };
        storeHfSignedEntry(key, entry, env, ctx);
        settled = true;
        settleResolve(entry);
        return { r, fromCache: false, cacheExp: entry.exp };
      }
      if (r.body) await r.body.cancel().catch(() => {});
      const err = new HttpError(r.status, "হাগিং ফেস প্রাইভেট স্টোরেজ থেকে ফাইল লোড করা যায়নি");
      settled = true;
      settleReject(err);
      throw err;
    }

    const fallback = { url: `${acc.ep}/datasets/${repo}/resolve/main/${path}`, auth: true, exp: 0 };
    settled = true;
    settleResolve(fallback);
    const r = await hfFetch(acc, fallback.url, { headers: reqHeaders }, true);
    return { r, fromCache: false, cacheExp: 0 };
  } catch (e) {
    if (!settled) {
      settled = true;
      settleReject(e);
    }
    throw e;
  } finally {
    if (hfResolveInflight.get(key) === flight) hfResolveInflight.delete(key);
  }
}

async function hfStreamFetch(acc, repo, path, rangeHeader, maxNonPartialBytes = 0, env = null, ctx = null, initialForce = false) {
  const key = `${repo}|${path}`;
  let lastStatus = 502;
  for (let attempt = 0; attempt < 3; attempt++) {
    const force = initialForce || attempt > 0;
    try {
      const { r, fromCache, cacheExp } = await resolveAndStreamOnce(
        acc, repo, path, rangeHeader, maxNonPartialBytes, force, env, ctx
      );
      if (r.ok || r.status === 206) {
        if (!validateNonPartialLimit(r, rangeHeader, maxNonPartialBytes)) {
          if (r.body) await r.body.cancel().catch(() => {});
          throw new HttpError(502, "স্টোরেজ সার্ভার রেঞ্জ সমর্থন করছে না");
        }
        return r;
      }
      if (r.body) await r.body.cancel().catch(() => {});
      if ((r.status === 401 || r.status === 403) && fromCache && cacheExp > 0) {
        invalidateHfUrlCache(key, env, ctx);
        continue;
      }
      lastStatus = r.status;
    } catch (e) {
      if (e instanceof HttpError) {
        if (e.code === 502 && e.detail === "স্টোরেজ সার্ভার রেঞ্জ সমর্থন করছে না") throw e;
        lastStatus = e.code;
      } else {
        lastStatus = 502;
      }
    }
    if (![429, 500, 502, 503, 504].includes(lastStatus)) break;
    await new Promise((res) => setTimeout(res, 150 * 2 ** attempt + Math.random() * 150));
  }
  throw new HttpError(lastStatus, "হাগিং ফেস প্রাইভেট স্টোরেজ থেকে ফাইল লোড করা যায়নি");
}

async function warmR2(env, hc, bid, repo, path, maxBytes) {
  if (!env.BUCKET || r2Warming.has(bid)) return false;
  if ((r2Cooldown.get(bid) || 0) > Date.now()) return false;
  r2Warming.add(bid);
  try {
    const ok = await ensureInR2(env, await hc(), bid, repo, path, maxBytes);
    if (ok) cacheSet(hotBookCache, bid, { r2: true, confirmed: true, exp: Date.now() + HOT_BOOK_CACHE_MS }, 500);
    return ok;
  } catch (e) {
    cacheSet(r2Cooldown, bid, Date.now() + R2_FAIL_COOLDOWN_MS, 500);
    throw e;
  } finally {
    r2Warming.delete(bid);
  }
}

// ───────── Multi-Tier Cache Helpers (L1 Isolate RAM + Custom Domain Edge Cache) ─────────
async function readStreamExact(stream, expectedLen, maxLen) {
  const reader = stream.getReader();
  const chunks = [];
  let got = 0;
  try {
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      got += value.byteLength;
      if (got > maxLen || got > expectedLen) {
        await reader.cancel().catch(() => {});
        return null;
      }
      chunks.push(value);
    }
  } catch {
    await reader.cancel().catch(() => {});
    return null;
  }
  if (got !== expectedLen) return null;
  const out = new Uint8Array(got);
  let off = 0;
  for (const ch of chunks) {
    out.set(ch, off);
    off += ch.byteLength;
  }
  return out;
}

function wrapResponseCaches(res, { memKey, canMemCache, edgeStore, edgeCacheReq, edgeCacheSec, maxEdgeBytes, headersOut, ctx, strongEtag }) {
  if (!res.body || (res.status !== 200 && res.status !== 206)) return res;
  const cl = Number(res.headers.get("Content-Length") || headersOut.get("Content-Length") || 0);
  if (!(cl > 0)) return res;

  const doMem = !!(canMemCache && memKey && cl <= MAX_MEM_CHUNK_SIZE);
  const doEdge = !!(edgeStore && edgeCacheReq && cl <= maxEdgeBytes);
  if (!doMem && !doEdge) return res;

  const [clientBody, cacheBody] = res.body.tee();
  const cr = res.headers.get("Content-Range") || headersOut.get("Content-Range") || null;
  const et = strongEtag || res.headers.get("ETag") || headersOut.get("ETag") || null;
  const origStatus = res.status;

  if (doMem) {
    const bgWork = readStreamExact(cacheBody, cl, MAX_MEM_CHUNK_SIZE).then((bytes) => {
      if (!bytes) return;
      memChunkSet(memKey, bytes, origStatus, cr, et);
      if (doEdge) {
        const cacheHdrs = new Headers({
          "Content-Type": "application/pdf",
          "Cache-Control": `public, max-age=${edgeCacheSec}`,
          "Content-Length": String(cl),
          "X-Orig-Status": String(origStatus),
        });
        if (cr) cacheHdrs.set("X-Orig-Content-Range", cr);
        if (et) cacheHdrs.set("X-Orig-ETag", et);
        return edgeStore.put(edgeCacheReq, new Response(bytes, { status: 200, headers: cacheHdrs })).catch(() => {});
      }
    });
    runBg(ctx, bgWork);
  } else if (doEdge) {
    const cacheHdrs = new Headers({
      "Content-Type": "application/pdf",
      "Cache-Control": `public, max-age=${edgeCacheSec}`,
      "Content-Length": String(cl),
      "X-Orig-Status": String(origStatus),
    });
    if (cr) cacheHdrs.set("X-Orig-Content-Range", cr);
    if (et) cacheHdrs.set("X-Orig-ETag", et);
    runBg(ctx, edgeStore.put(edgeCacheReq, new Response(cacheBody, { status: 200, headers: cacheHdrs })));
  }

  return new Response(clientBody, { status: origStatus, headers: headersOut });
}

// ───────── Route: /file/:book_id (Private Dataset Stream / Download / HEAD) ─────────
async function streamBookFile(req, env, c, bookId, isDownload, tok, tokFromHeader, ctx) {
  if (!UUID.test(bookId)) throw new HttpError(400, "বইয়ের আইডি সঠিক নয়");

  if (!tok) throw new HttpError(401, "ডাউনলোড টিকেট প্রয়োজন");
  const ip = clientIP(req);
  const p = await unsign(env, tok);
  if (p.typ !== "dl") throw new HttpError(403, "টিকেট ভুল");
  const bidLower = bookId.toLowerCase();
  if (p.bid !== bidLower) throw new HttpError(403, "টিকেট এই বইয়ের নয়");

  const localRev = getLocalRevocationEntry(bidLower);
  assertRevokedSync(localRev, p);

  const cur = ipKey(ip);
  if (p.ip !== cur) {
    const strict = String(env.IP_LOCK || "").toLowerCase() === "strict";
    const crossFamily = p.ip.includes(":") !== cur.includes(":");
    const asn = Number(req.cf && req.cf.asn) || 0;
    const sameIsp = !!p.asn && p.asn === asn;
    if (!(sameIsp && (!strict || crossFamily))) throw new HttpError(403, "আইপি মেলেনি, নতুন টিকেট নিন");
  }
  if (isDownload && p.sc !== "download") throw new HttpError(403, "টিকেটের ধরন ভুল");
  if (!p.hp) throw new HttpError(410, "টিকেট পুরনো, নতুন টিকেট নিন");

  const isHead = req.method === "HEAD";
  const rawRange = req.headers.get("Range");
  let effectiveRange = rawRange;

  if (p.sc === "read" && c.readStrict && !isHead) {
    const fetchDest = (req.headers.get("Sec-Fetch-Dest") || "").toLowerCase();
    if (["document", "iframe", "object", "embed"].includes(fetchDest)) {
      throw new HttpError(403, "সরাসরি ব্রাউজার ট্যাব বা আইফ্রেমে খোলা যাবে না, রিডার ব্যবহার করুন");
    }
    effectiveRange = normalizeReadRange(rawRange || "", c.readMaxChunk);
    if (!effectiveRange) {
      throw new HttpError(403, "শুধু রিডার দিয়ে নির্দিষ্ট রেঞ্জে পড়া যাবে");
    }
  }

  const revokeP = getRevocationEntry(env, bidLower);
  const checkRevoked = async (cleanupBody = null) => {
    const rev = await revokeP;
    try {
      assertRevokedSync(rev, p);
    } catch (e) {
      if (cleanupBody) await cleanupBody.cancel().catch(() => {});
      throw e;
    }
    return rev;
  };

  const repo = p.hr || c.repo;
  const path = p.hp;
  const title = p.ti || "book";
  let hcP;
  const hc = () => (hcP ||= hfConfFor(env, c, repo, ctx));

  const strongEtag = p.sh ? `"${p.sh}"` : null;
  const cacheControl =
    !tokFromHeader && !isDownload && p.sc === "read" && c.devCacheSec > 0
      ? `private, max-age=${c.devCacheSec}`
      : "private, no-store";

  const headers = new Headers({
    "Content-Type": "application/pdf",
    "Accept-Ranges": "bytes",
    "Cache-Control": cacheControl,
    "X-Content-Type-Options": "nosniff",
    "Referrer-Policy": "no-referrer",
  });
  if (strongEtag) headers.set("ETag", strongEtag);

  if (isDownload) {
    const cleanAscii = title.replace(/[^a-zA-Z0-9 ._-]+/g, "").trim();
    const fallbackName = /[a-zA-Z0-9]{2,}/.test(cleanAscii) ? cleanAscii : "book";
    const t = encodeURIComponent(title);
    headers.set("Content-Disposition", `attachment; filename="${fallbackName}.pdf"; filename*=UTF-8''${t}.pdf`);
  } else {
    headers.set("Content-Disposition", "inline");
  }

  if (!rawRange && strongEtag) {
    const inm = (req.headers.get("If-None-Match") || "").trim();
    if (inm === strongEtag || inm === `W/${strongEtag}`) {
      await checkRevoked();
      return new Response(null, { status: 304, headers });
    }
  }

  // Zero-Probe HEAD Fast Path using signed ticket size/hash
  if (isHead && Number(p.sz) > 0) {
    await checkRevoked();
    headers.set("Content-Length", String(p.sz));
    return new Response(null, { status: 200, headers });
  }

  let ignoreRange = false;
  const ifRange = (req.headers.get("If-Range") || "").trim();
  if (!isHead && p.sc === "download" && rawRange && ifRange && strongEtag && ifRange !== strongEtag && ifRange !== `W/${strongEtag}`) {
    ignoreRange = true;
  }

  if (!isHead && !ignoreRange && effectiveRange && Number(p.sz) > 0) {
    const clamped = clampRangeToSize(effectiveRange, Number(p.sz));
    if (clamped.unsatisfiable) {
      await checkRevoked();
      return new Response(null, { status: 416, headers: { "Content-Range": `bytes */${p.sz}` } });
    }
    effectiveRange = clamped.range;
  }

  const canMemCache = !isHead && !isDownload && p.sc === "read" && !p.prv && !!effectiveRange;
  const memKey = canMemCache ? `${bidLower}|${p.sh || "nohash"}|${effectiveRange}` : null;

  // ── Tier 0A: L1 In-Isolate RAM LRU Chunk Cache (0.1ms hit, still enforces KV revocation!) ──
  if (canMemCache) {
    const memHit = memChunkGet(memKey);
    if (memHit) {
      await checkRevoked();
      headers.set("Content-Length", String(memHit.bytes.byteLength));
      if (memHit.contentRange) headers.set("Content-Range", memHit.contentRange);
      if (!strongEtag && memHit.etag) headers.set("ETag", memHit.etag);
      return new Response(memHit.bytes, { status: memHit.status, headers });
    }
  }

  // ── Tier 0B: Cloudflare Edge Cache (Custom domains only, parallel with revocation check) ──
  const useEdgeCache = !isHead && !isDownload && p.sc === "read" && !!effectiveRange && isCustomDomainEdgeCache(env, c, req.url);
  let edgeCacheReq = null;
  const edgeStore = useEdgeCache ? caches.default : null;
  if (edgeStore) {
    const reqOrigin = new URL(req.url).origin;
    edgeCacheReq = new Request(
      `${reqOrigin}/__edge_cache/v1/${bidLower}/${p.sh || "nohash"}/${encodeURIComponent(effectiveRange)}`,
      { method: "GET" }
    );
    try {
      const hit = await edgeStore.match(edgeCacheReq);
      if (hit) {
        await checkRevoked(hit.body);
        const origStatus = parseInt(hit.headers.get("X-Orig-Status")) || 200;
        const cl = hit.headers.get("Content-Length");
        const cr = hit.headers.get("X-Orig-Content-Range");
        const et = hit.headers.get("X-Orig-ETag");
        if (cl) headers.set("Content-Length", cl);
        if (cr) headers.set("Content-Range", cr);
        if (!strongEtag && et) headers.set("ETag", et);
        const hitRes = new Response(hit.body, { status: origStatus, headers });
        return canMemCache
          ? wrapResponseCaches(hitRes, { memKey, canMemCache, edgeStore: null, edgeCacheReq: null, edgeCacheSec: 0, maxEdgeBytes: 0, headersOut: headers, ctx, strongEtag })
          : hitRes;
      }
    } catch (e) {
      if (e instanceof HttpError) throw e;
    }
  }

  // ── Tier 1: R2 (Overlapped in parallel with revocation check; skip while actively warming) ──
  const hotCached = hotBookCache.get(bidLower);
  const checkR2 = !!(
    env.BUCKET &&
    !p.prv &&
    (p.r2 || c.r2Promote === 0 || (hotCached && hotCached.exp > Date.now() && hotCached.r2))
  );
  if (checkR2 && !r2Warming.has(bidLower)) {
    const key = r2Key(bidLower);
    if (isHead) {
      const [, obj] = await Promise.all([revokeP, env.BUCKET.head(key).catch(() => null)]);
      await checkRevoked();
      if (obj) {
        headers.set("Content-Length", String(obj.size));
        if (!strongEtag && obj.httpEtag) headers.set("ETag", obj.httpEtag);
        return new Response(null, { status: 200, headers });
      }
    } else {
      const r2Opts = ignoreRange
        ? {}
        : effectiveRange
          ? { range: new Headers({ Range: effectiveRange }) }
          : {};
      const [, obj] = await Promise.all([revokeP, env.BUCKET.get(key, r2Opts).catch(() => null)]);
      await checkRevoked(obj && obj.body ? obj.body : null);
      if (obj) {
        cacheSet(hotBookCache, bidLower, { r2: true, confirmed: true, exp: Date.now() + HOT_BOOK_CACHE_MS }, 500);
        const size = obj.size;
        let off = 0, len = size;
        const r = obj.range;
        if (r) {
          if (r.suffix !== undefined) {
            len = Math.min(r.suffix, size);
            off = size - len;
          } else {
            off = r.offset || 0;
            len = Math.min(r.length === undefined ? size - off : r.length, size - off);
          }
          if (off >= size || len <= 0) {
            if (obj.body) await obj.body.cancel().catch(() => {});
            return new Response(null, { status: 416, headers: { "Content-Range": `bytes */${size}` } });
          }
          headers.set("Content-Range", `bytes ${off}-${off + len - 1}/${size}`);
        }
        headers.set("Content-Length", String(len));
        if (!strongEtag && obj.httpEtag) headers.set("ETag", obj.httpEtag);
        const r2Res = new Response(obj.body, { status: r ? 206 : 200, headers });
        return wrapResponseCaches(r2Res, {
          memKey,
          canMemCache,
          edgeStore,
          edgeCacheReq,
          edgeCacheSec: c.edgeCacheSec,
          maxEdgeBytes: c.readMaxChunk,
          headersOut: headers,
          ctx,
          strongEtag,
        });
      }

      const canWarmSize = !(c.r2MaxBytes > 0 && p.sz && p.sz > c.r2MaxBytes);
      if (p.r2 && canWarmSize && !r2Warming.has(bidLower) && (r2Cooldown.get(bidLower) || 0) <= Date.now()) {
        runBg(
          ctx,
          warmR2(env, hc, bidLower, repo, path, c.r2MaxBytes).catch((e) => console.log("R2 কপি ব্যর্থ:", String(e)))
        );
      }
    }
  }

  // ── Tier 2: Direct Private Hugging Face Stream (L1 RAM + L2 KV URL Cache overlapped with Revocation) ──
  if (isHead) {
    const [, hfRes] = await Promise.all([
      revokeP,
      hc().then((acc) => hfStreamFetch(acc, repo, path, "bytes=0-0", 0, env, ctx)),
    ]);
    await checkRevoked(hfRes && hfRes.body ? hfRes.body : null);
    if (hfRes.body) await hfRes.body.cancel().catch(() => {});
    const cr = hfRes.headers.get("Content-Range");
    const total = hfRes.status === 206 && cr && cr.includes("/") ? cr.split("/").pop() : hfRes.headers.get("Content-Length");
    if (total) headers.set("Content-Length", String(total));
    const et = hfRes.headers.get("ETag");
    if (!strongEtag && et) headers.set("ETag", et);
    return new Response(null, { status: 200, headers });
  }

  const reqRange = !ignoreRange && effectiveRange ? effectiveRange : null;
  const maxNonPartial = p.sc === "read" && c.readStrict ? c.readMaxChunk : 0;
  const hfKey = `${repo}|${path}`;
  let hfRes = null;
  let initialForce = false;

  const l1Cached = hfSignedCache.get(hfKey);
  if (l1Cached && l1Cached.exp > Date.now()) {
    const reqHeaders = reqRange ? { Range: reqRange } : {};
    const fetchP = l1Cached.auth
      ? hc().then((acc) => hfFetch(acc, l1Cached.url, { headers: reqHeaders }, true))
      : fetch(l1Cached.url, { headers: reqHeaders });
    const [, r] = await Promise.all([revokeP, fetchP.catch(() => null)]);
    await checkRevoked(r && r.body ? r.body : null);
    if (r && (r.ok || r.status === 206) && validateNonPartialLimit(r, reqRange, maxNonPartial)) {
      hfRes = r;
    } else {
      if (r && r.body) await r.body.cancel().catch(() => {});
      if (r && (r.status === 401 || r.status === 403)) {
        invalidateHfUrlCache(hfKey, env, ctx);
        initialForce = true;
      }
    }
  } else {
    const [, kvEntry] = await Promise.all([revokeP, getHfUrlFromKv(env, repo, path)]);
    await checkRevoked();
    if (kvEntry) {
      const reqHeaders = reqRange ? { Range: reqRange } : {};
      const r = await fetch(kvEntry.url, { headers: reqHeaders }).catch(() => null);
      if (r && (r.ok || r.status === 206) && validateNonPartialLimit(r, reqRange, maxNonPartial)) {
        hfRes = r;
      } else {
        if (r && r.body) await r.body.cancel().catch(() => {});
        if (r && (r.status === 401 || r.status === 403)) {
          invalidateHfUrlCache(hfKey, env, ctx);
          initialForce = true;
        }
      }
    }
  }

  if (!hfRes) {
    await checkRevoked();
    hfRes = await hfStreamFetch(await hc(), repo, path, reqRange, maxNonPartial, env, ctx, initialForce);
  }

  for (const k of ["Content-Length", "Content-Range", "ETag"]) {
    if (k === "ETag" && strongEtag) continue;
    const v = hfRes.headers.get(k);
    if (v) headers.set(k, v);
  }
  const outRes = new Response(hfRes.body, { status: hfRes.status, headers });
  return wrapResponseCaches(outRes, {
    memKey,
    canMemCache,
    edgeStore,
    edgeCacheReq,
    edgeCacheSec: c.edgeCacheSec,
    maxEdgeBytes: c.readMaxChunk,
    headersOut: headers,
    ctx,
    strongEtag,
  });
}

// ───────── R2 hot store helpers ─────────
const r2Key = (bid) => `books/${bid}.pdf`;

const hfSource = (c, bk) => {
  const repo = bk.hf_repo || c.repo;
  let path = bk.hf_path || (bk.file_url ? bk.file_url.split("/resolve/main/").pop() : null);
  if (!REPO_RE.test(repo) || !path || /(^|\/)\.\.?(\/|$)|^\/|[?#\\]/.test(path)) path = null;
  return { repo, path };
};

async function ensureInR2(env, c, bid, repo, path, maxBytes = 0) {
  const key = r2Key(bid);
  if (await env.BUCKET.head(key)) return true;
  const hfRes = await hfFetch(c, `${c.ep}/datasets/${repo}/resolve/main/${path}`);
  if (!hfRes.ok) {
    if (hfRes.body) await hfRes.body.cancel().catch(() => {});
    throw new Error(`HF ${hfRes.status}`);
  }
  const size = Number(hfRes.headers.get("Content-Length")) || 0;
  if (!size || (maxBytes > 0 && size > maxBytes)) {
    if (hfRes.body) await hfRes.body.cancel().catch(() => {});
    return false;
  }
  const { readable, writable } = new FixedLengthStream(size);
  await Promise.all([
    hfRes.body.pipeTo(writable),
    env.BUCKET.put(key, readable, { httpMetadata: { contentType: "application/pdf" } }),
  ]);
  return true;
}

// ───────── R2 Book Cover Upload / Worker CDN / Delete (Zero r2.dev) ─────────
const coverBucket = (env) => env.COVER_BUCKET || env.BUCKET;
const coverKey = (bid) => `covers/${bid}`;

function detectImageMime(b) {
  if (!b || b.length < 12) return null;
  if (b[0] === 0xff && b[1] === 0xd8 && b[2] === 0xff) return "image/jpeg";
  if (
    b[0] === 0x89 && b[1] === 0x50 && b[2] === 0x4e && b[3] === 0x47 &&
    b[4] === 0x0d && b[5] === 0x0a && b[6] === 0x1a && b[7] === 0x0a
  ) return "image/png";
  if (
    b[0] === 0x52 && b[1] === 0x49 && b[2] === 0x46 && b[3] === 0x46 &&
    b[8] === 0x57 && b[9] === 0x45 && b[10] === 0x42 && b[11] === 0x50
  ) return "image/webp";
  return null;
}

function purgeCoverEdgeCache(env, c, origin, bid, ctx) {
  if (!origin || !isCustomDomainEdgeCache(env, c, origin)) return;
  runBg(ctx, caches.default.delete(new Request(`${origin}/__edge_cache/cover/v1/${bid}?v=0`)));
}

// POST /cover/upload (multipart/form-data অথবা raw image + X-Book-Id হেডার)
async function uploadCover(req, env, c, ctx) {
  const bucket = coverBucket(env);
  if (!bucket) throw new HttpError(500, "R2 বাকেট (BUCKET) যুক্ত করা নেই");

  const ip = clientIP(req);
  const [rlIpOk, uidRes] = await Promise.all([
    checkRateLimit(env, "RL_IP", ipKey(ip)),
    wrapResult(authUser(req, env, c, ctx)),
  ]);
  if (!rlIpOk) throw new HttpError(429, "অনেক বেশি অনুরোধ, একটু পরে চেষ্টা করুন");
  if (!uidRes.ok) throw uidRes.err;
  const uid = uidRes.val;
  if (uid === "anon") throw new HttpError(401, "লগইন করুন");
  await rateLimit(env, "RL_USER", uid);

  const clRaw = (req.headers.get("content-length") || "").trim();
  const rawCt = req.headers.get("content-type") || "";
  const ct = rawCt.toLowerCase();
  const tooBigMsg = `কভার ইমেজ সর্বোচ্চ ${Math.floor(c.coverMaxBytes / 1048576)} MB পর্যন্ত`;
  let bid = "";
  let bytes;

  if (ct.includes("multipart/form-data")) {
    const maxFormBytes = c.coverMaxBytes + 65536;
    if (clRaw && DIGITS.test(clRaw) && Number(clRaw) > maxFormBytes) {
      throw new HttpError(413, tooBigMsg);
    }
    const rawFormBytes = await readBodyUpTo(req, maxFormBytes, tooBigMsg);
    let fd;
    try {
      fd = await new Request(req.url, {
        method: "POST",
        headers: { "Content-Type": rawCt },
        body: rawFormBytes,
      }).formData();
    } catch {
      throw new HttpError(400, "ফর্ম ডেটা ভুল");
    }
    bid = String(fd.get("book_id") || "").toLowerCase();
    const file = fd.get("file") || fd.get("cover");
    if (!file || typeof file === "string") throw new HttpError(400, "কভার ইমেজ ফাইল দিন");
    if (file.size <= 0) throw new HttpError(400, "ইমেজ ফাইল খালি");
    if (file.size > c.coverMaxBytes) throw new HttpError(413, tooBigMsg);
    bytes = new Uint8Array(await file.arrayBuffer());
  } else {
    const q = new URL(req.url).searchParams;
    bid = String(req.headers.get("X-Book-Id") || q.get("book_id") || "").toLowerCase();
    if (clRaw && DIGITS.test(clRaw) && Number(clRaw) > c.coverMaxBytes) {
      throw new HttpError(413, tooBigMsg);
    }
    bytes = await readBodyUpTo(req, c.coverMaxBytes, tooBigMsg);
    if (!bytes.length) throw new HttpError(400, "ইমেজ ফাইল খালি");
  }

  if (!UUID.test(bid)) throw new HttpError(400, "book_id ভুল");
  const mime = detectImageMime(bytes);
  if (!mime) throw new HttpError(415, "শুধু JPG, PNG বা WebP ইমেজ গ্রহণযোগ্য");

  const [[me], bk] = await Promise.all([
    sbGet(env, `profiles?id=eq.${uid}&select=role,banned&limit=1`),
    sbGetBook(env, `id=eq.${bid}`, "id,uploader_id,status"),
  ]);
  if (!me || me.banned) throw new HttpError(403, "অনুমতি নেই");
  if (!bk) throw new HttpError(404, "বই পাওয়া যায়নি");

  const staff = ["admin", "moderator"].includes(me.role);
  if (bk.uploader_id !== uid && !staff) {
    throw new HttpError(403, "শুধু বইয়ের মালিক বা অ্যাডমিন কভার আপলোড করতে পারবেন");
  }

  const key = coverKey(bid);
  const ver = Math.floor(Date.now() / 1000);
  await bucket.put(key, bytes, {
    httpMetadata: {
      contentType: mime,
      cacheControl: bk.is_private ? "private, no-store" : "public, max-age=31536000, immutable",
    },
    customMetadata: {
      book_id: bid,
      uploader_id: uid,
      updated_at: String(ver),
    },
  });

  const origin = new URL(req.url).origin;
  const publicOrigin = c.workerPublicUrl || origin;
  let usePublicR2 = Boolean(c.coverPublicUrl);
  if (usePublicR2) {
    try {
      const cu = new URL(c.coverPublicUrl);
      const pu = new URL(publicOrigin);
      if (cu.host === pu.host || cu.hostname.endsWith(".workers.dev")) {
        usePublicR2 = false;
      }
    } catch {
      usePublicR2 = false;
    }
  }
  const coverUrl = usePublicR2
    ? `${c.coverPublicUrl}/${key}?v=${ver}`
    : `${publicOrigin}/cover/${bid}?v=${ver}`;

  const ur = await sbDiscard(env, `books?id=eq.${bid}`, {
    method: "PATCH",
    body: JSON.stringify({ cover_url: coverUrl }),
  });
  if (!ur.ok) {
    await bucket.delete(key).catch(() => {});
    if (ur.status === 400 && ur.text.includes("cover_url")) {
      throw new HttpError(500, "ডাটাবেসে books টেবিলে cover_url কলাম নেই");
    }
    throw new Error(`Supabase cover_url ${ur.status} ${ur.text.slice(0, 200)}`);
  }

  purgeCoverEdgeCache(env, c, origin, bid, ctx);

  return J(200, {
    ok: true,
    book_id: bid,
    cover_url: coverUrl,
    content_type: mime,
    size: bytes.byteLength,
  });
}

// POST /cover/delete
async function deleteCoverRoute(req, env, c, ctx) {
  const bucket = coverBucket(env);
  if (!bucket) throw new HttpError(500, "R2 বাকেট (BUCKET) যুক্ত করা নেই");
  const [uidRes, bRes] = await Promise.all([
    wrapResult(authUser(req, env, c, ctx)),
    wrapResult(readJSON(req)),
  ]);
  if (!uidRes.ok) throw uidRes.err;
  const uid = uidRes.val;
  if (uid === "anon") throw new HttpError(401, "লগইন করুন");
  if (!bRes.ok) throw bRes.err;
  const b = bRes.val;

  const bid = String(b.book_id || "").toLowerCase();
  if (!UUID.test(bid)) throw new HttpError(400, "book_id ভুল");

  const [[me], bk] = await Promise.all([
    sbGet(env, `profiles?id=eq.${uid}&select=role,banned&limit=1`),
    sbGetBook(env, `id=eq.${bid}`, "id,uploader_id"),
  ]);
  if (!me || me.banned) throw new HttpError(403, "অনুমতি নেই");
  if (!bk) throw new HttpError(404, "বই পাওয়া যায়নি");
  if (bk.uploader_id !== uid && !["admin", "moderator"].includes(me.role)) {
    throw new HttpError(403, "অনুমতি নেই");
  }

  const [, ur] = await Promise.all([
    bucket.delete(coverKey(bid)).catch(() => {}),
    sbDiscard(env, `books?id=eq.${bid}`, {
      method: "PATCH",
      body: JSON.stringify({ cover_url: null }),
    }),
  ]);
  if (!ur.ok) {
    if (!(ur.status === 400 && ur.text.includes("cover_url"))) {
      throw new Error(`Supabase cover_url ${ur.status} ${ur.text.slice(0, 200)}`);
    }
  }

  purgeCoverEdgeCache(env, c, new URL(req.url).origin, bid, ctx);
  return J(200, { ok: true, book_id: bid, deleted: true });
}

// GET|HEAD /cover/:book_id (Parallel KV Revocation + Direct Private R2 -> Worker CDN)
async function serveBookCover(req, env, c, bookId, ctx) {
  if (!UUID.test(bookId)) throw new HttpError(400, "বইয়ের আইডি সঠিক নয়");
  const bucket = coverBucket(env);
  if (!bucket) throw new HttpError(500, "R2 বাকেট যুক্ত করা নেই");

  const bid = bookId.toLowerCase();
  const localRev = getLocalRevocationEntry(bid);
  if (localRev && localRev.mode === "deleted") {
    throw new HttpError(404, "বইটি স্থায়ীভাবে মুছে ফেলা হয়েছে");
  }

  const u = new URL(req.url);
  const ver = u.searchParams.get("v") || "0";
  const isHead = req.method === "HEAD";
  const revokeP = getRevocationEntry(env, bid);

  const useEdge = !isHead && !(localRev && localRev.mode === "private") && isCustomDomainEdgeCache(env, c, req.url);
  const edgeStore = useEdge ? caches.default : null;
  const edgeReq = edgeStore
    ? new Request(`${u.origin}/__edge_cache/cover/v1/${bid}?v=${encodeURIComponent(ver)}`, { method: "GET" })
    : null;

  if (edgeStore) {
    try {
      const [revoked, hit] = await Promise.all([revokeP, edgeStore.match(edgeReq).catch(() => null)]);
      if (revoked && revoked.mode === "deleted") {
        if (hit && hit.body) await hit.body.cancel().catch(() => {});
        throw new HttpError(404, "বইটি স্থায়ীভাবে মুছে ফেলা হয়েছে");
      }
      const isPrivateRevoked = !!(revoked && revoked.mode === "private");
      if (hit) {
        if (isPrivateRevoked) {
          if (hit.body) await hit.body.cancel().catch(() => {});
        } else {
          const cacheControl = ver !== "0" ? "public, max-age=31536000, immutable" : "public, max-age=86400";
          const et = hit.headers.get("ETag");
          const inm = (req.headers.get("If-None-Match") || "").trim();
          const headers = new Headers({
            "Content-Type": hit.headers.get("Content-Type") || "image/jpeg",
            "Cache-Control": cacheControl,
            "X-Content-Type-Options": "nosniff",
            "Cross-Origin-Resource-Policy": "cross-origin",
          });
          if (hit.headers.get("Content-Length")) headers.set("Content-Length", hit.headers.get("Content-Length"));
          if (et) headers.set("ETag", et);
          if (et && (inm === et || inm === `W/${et}`)) {
            if (hit.body) await hit.body.cancel().catch(() => {});
            return new Response(null, { status: 304, headers });
          }
          return new Response(hit.body, { status: 200, headers });
        }
      }
    } catch (e) {
      if (e instanceof HttpError) throw e;
    }
  }

  const key = coverKey(bid);
  const [revoked, obj] = await Promise.all([
    revokeP,
    (isHead ? bucket.head(key) : bucket.get(key)).catch(() => null),
  ]);
  if (revoked && revoked.mode === "deleted") {
    if (!isHead && obj && obj.body) await obj.body.cancel().catch(() => {});
    throw new HttpError(404, "বইটি স্থায়ীভাবে মুছে ফেলা হয়েছে");
  }
  if (!obj) throw new HttpError(404, "কভার ইমেজ পাওয়া যায়নি");

  const isPrivateRevoked = !!(revoked && revoked.mode === "private");
  const cacheControl = isPrivateRevoked
    ? "private, no-store"
    : ver !== "0"
      ? "public, max-age=31536000, immutable"
      : "public, max-age=86400";
  const edgeTtl = ver !== "0" ? Math.max(c.edgeCacheSec, 31536000) : c.edgeCacheSec;

  const contentType = (obj.httpMetadata && obj.httpMetadata.contentType) || "image/jpeg";
  const headers = new Headers({
    "Content-Type": contentType,
    "Content-Length": String(obj.size),
    "Cache-Control": cacheControl,
    "X-Content-Type-Options": "nosniff",
    "Cross-Origin-Resource-Policy": "cross-origin",
  });
  if (obj.httpEtag) headers.set("ETag", obj.httpEtag);

  const inm = (req.headers.get("If-None-Match") || "").trim();
  if (obj.httpEtag && (inm === obj.httpEtag || inm === `W/${obj.httpEtag}`)) {
    if (!isHead && obj.body) await obj.body.cancel().catch(() => {});
    return new Response(null, { status: 304, headers });
  }

  if (isHead) return new Response(null, { status: 200, headers });

  if (edgeStore && !isPrivateRevoked && obj.body && obj.size <= c.coverMaxBytes) {
    const [clientBody, cacheBody] = obj.body.tee();
    const cacheHdrs = new Headers({
      "Content-Type": contentType,
      "Cache-Control": `public, max-age=${edgeTtl}${ver !== "0" ? ", immutable" : ""}`,
      "Content-Length": String(obj.size),
    });
    if (obj.httpEtag) cacheHdrs.set("ETag", obj.httpEtag);
    runBg(ctx, edgeStore.put(edgeReq, new Response(cacheBody, { status: 200, headers: cacheHdrs })));
    return new Response(clientBody, { status: 200, headers });
  }

  return new Response(obj.body, { status: 200, headers });
}

// ───────── Route: /book/event (Analytics & Reading Progress — Non-blocking Write) ─────────
async function bookEvent(req, env, c, ctx) {
  const [uidRes, bRes] = await Promise.all([
    wrapResult(authUser(req, env, c, ctx)),
    wrapResult(readJSON(req)),
  ]);
  if (!uidRes.ok) throw uidRes.err;
  const uid = uidRes.val;
  if (uid === "anon") throw new HttpError(401, "লগইন করুন");
  if (!bRes.ok) throw bRes.err;
  const b = bRes.val;

  const bid = String(b.book_id || "").toLowerCase();
  if (!UUID.test(bid)) throw new HttpError(400, "book_id ভুল");
  if (!["view", "download", "read"].includes(b.action)) throw new HttpError(400, "action ভুল");
  if (b.action !== "read") return J(200, { ok: true, note: "recorded at ticket" });
  const page = b.last_page;
  if (!Number.isInteger(page) || page < 1 || page > 100000) throw new HttpError(400, "last_page ভুল");

  const profCached = (eventProfileCache.get(uid) || 0) > Date.now();
  const bkCached = (approvedBookCache.get(bid) || 0) > Date.now();
  const [revoked, meRows, bkRow] = await Promise.all([
    getRevocationEntry(env, bid),
    profCached ? Promise.resolve([{ banned: false }]) : sbGet(env, `profiles?id=eq.${uid}&select=banned&limit=1`),
    bkCached ? Promise.resolve(null) : sbGetBook(env, `id=eq.${bid}`, "id,status,uploader_id"),
  ]);

  if (revoked && revoked.mode === "deleted") {
    approvedBookCache.delete(bid);
    throw new HttpError(404, "বই পাওয়া যায়নি");
  }
  const me = meRows && meRows[0];
  if (!me || me.banned) {
    eventProfileCache.delete(uid);
    throw new HttpError(403, "অনুমতি নেই");
  }
  if (!profCached) cacheSet(eventProfileCache, uid, Date.now() + EVENT_PROFILE_CACHE_MS, 500);

  let bk = bkRow;
  if (bkCached) {
    if (revoked && revoked.mode === "private") {
      approvedBookCache.delete(bid);
      bk = await sbGetBook(env, `id=eq.${bid}`, "id,status,uploader_id");
    } else {
      bk = { id: bid, status: "approved", is_private: false, uploader_id: uid };
    }
  }

  if (!bk) throw new HttpError(404, "বই পাওয়া যায়নি");
  const isOwner = bk.uploader_id === uid;
  if (bk.is_private === true && !isOwner) throw new HttpError(403, "অনুমতি নেই");
  if (!bkCached && bk.status !== "approved" && !isOwner) throw new HttpError(404, "বই পাওয়া যায়নি");
  if (bk.status === "approved" && !bk.is_private) {
    cacheSet(approvedBookCache, bid, Date.now() + APPROVED_CACHE_MS, 500);
  }

  runBg(
    ctx,
    sbDiscard(env, "history", {
      method: "POST",
      body: JSON.stringify({ user_id: uid, book_id: bid, action: b.action, last_page: page }),
    }).then((r) => {
      if (!r.ok) console.log("Supabase history ব্যর্থ:", r.status, r.text.slice(0, 120));
    })
  );
  return J(200, { ok: true });
}

// ───────── Route: POST /book/visibility (Owner Private/Public Toggle) ─────────
async function bookVisibility(req, env, c, ctx) {
  const [uidRes, bRes] = await Promise.all([
    wrapResult(authUser(req, env, c, ctx)),
    wrapResult(readJSON(req)),
  ]);
  if (!uidRes.ok) throw uidRes.err;
  const uid = uidRes.val;
  if (uid === "anon") throw new HttpError(401, "লগইন করুন");
  if (!bRes.ok) throw bRes.err;
  const b = bRes.val;

  const bid = String(b.book_id || "").toLowerCase();
  if (!UUID.test(bid)) throw new HttpError(400, "book_id ভুল");
  if (typeof b.is_private !== "boolean") throw new HttpError(400, "is_private ভুল (true/false দিন)");

  const [[me], bk] = await Promise.all([
    sbGet(env, `profiles?id=eq.${uid}&select=role,banned&limit=1`),
    sbGetBook(env, `id=eq.${bid}`, "id,status,uploader_id"),
  ]);
  if (!me || me.banned) throw new HttpError(403, "অনুমতি নেই");
  if (!bk) throw new HttpError(404, "বই পাওয়া যায়নি");
  if (bk.uploader_id !== uid && me.role !== "admin") {
    throw new HttpError(403, "শুধু বইয়ের মালিক বা অ্যাডমিন প্রাইভেসি বদলাতে পারবেন");
  }

  const r = await sb(env, `books?id=eq.${bid}`, {
    method: "PATCH",
    headers: { Prefer: "return=representation" },
    body: JSON.stringify({ is_private: b.is_private }),
  });
  if (!r.ok) {
    const txt = await r.text();
    if (r.status === 400 && txt.includes("is_private")) {
      throw new HttpError(500, "ডাটাবেসে is_private কলাম যোগ করা হয়নি");
    }
    throw new Error(`Supabase update ${r.status} ${txt.slice(0, 200)}`);
  }
  const [out] = await r.json();
  if (b.is_private) {
    approvedBookCache.delete(bid);
    await markBookRevoked(env, c, bid, "private");
    purgeCoverEdgeCache(env, c, new URL(req.url).origin, bid, ctx);
    if (env.BUCKET) {
      await Promise.resolve(env.BUCKET.delete(r2Key(bid))).catch(() => {});
    }
  } else {
    await clearBookRevoked(env, bid);
  }
  return J(200, { ok: true, book_id: out.id, is_private: !!out.is_private, status: out.status });
}

// ───────── Zero-Orphan Permanent Purge Core (Revoke + R2 + HF Delete -> DB Wipe -> Super-Squash) ─────────
async function purgeBookEverywhere(env, c, bk, bid, ctx, reqOrigin = null) {
  const hs = hfSource(c, bk);
  const hfKey = `${hs.repo}|${hs.path}`;

  await markBookRevoked(env, c, bid, "deleted");
  approvedBookCache.delete(bid);
  invalidateHfUrlCache(hfKey, env, ctx);
  purgeCoverEdgeCache(env, c, reqOrigin, bid, ctx);

  let r2Deleted = false;
  if (env.BUCKET) {
    try {
      await env.BUCKET.delete(r2Key(bid));
      r2Deleted = true;
    } catch (e) {
      console.log("R2 মোছা ব্যর্থ", String(e));
    }
  }
  const cBucket = coverBucket(env);
  if (cBucket) {
    await cBucket.delete(coverKey(bid)).catch(() => {});
  }

  let hfDeleted = false;
  let hc = null;
  if (hs.path) {
    hc = await hfConfFor(env, c, hs.repo, ctx);
    const delRes = await deleteFileSafe(hc, hs.path);
    hfDeleted = delRes.ok && !delRes.missing;
  }

  await Promise.all([
    sbDiscard(env, `book_tags?book_id=eq.${bid}`, { method: "DELETE" }).catch(() => {}),
    sbDiscard(env, `book_hot?book_id=eq.${bid}`, { method: "DELETE" }).catch(() => {}),
    sbDiscard(env, `file_tickets?book_id=eq.${bid}`, { method: "DELETE" }).catch(() => {}),
    sbDiscard(env, `history?book_id=eq.${bid}`, { method: "DELETE" }).catch(() => {}),
    sbDiscard(env, `embed_events?book_id=eq.${bid}`, { method: "DELETE" }).catch(() => {}),
  ]);
  const dr = await sbDiscard(env, `books?id=eq.${bid}`, { method: "DELETE" });
  if (!dr.ok) throw new Error(`Supabase delete ${dr.status} ${dr.text.slice(0, 200)}`);

  if (hfDeleted && Number(bk.size_bytes) > 0) {
    const ur = await sbDiscard(env, "rpc/hf_usage_add", {
      method: "POST",
      body: JSON.stringify({ p_repo: hs.repo, p_delta: -Number(bk.size_bytes) }),
    });
    if (!ur.ok) console.log("স্টোরেজ ব্যবহার কমানো যায়নি", ur.status);
  }

  let hfSquashed = false;
  if (hfDeleted && hc) {
    try {
      hfSquashed = await superSquash(hc, "main");
    } catch (se) {
      console.log("HF super-squash ব্যর্থ:", hs.repo, String(se));
    }
  }

  return {
    ok: true,
    book_id: bid,
    deleted: true,
    recoverable: false,
    r2_deleted: r2Deleted,
    hf_deleted: hfDeleted,
    hf_squashed: hfSquashed,
  };
}

// ───────── Route: /admin/approve, /admin/reject, /admin/delete & /book/delete ─────────
async function moderate(req, env, c, action, ctx) {
  const [uidRes, bRes] = await Promise.all([
    wrapResult(authUser(req, env, c, ctx)),
    wrapResult(readJSON(req)),
  ]);
  if (!uidRes.ok) throw uidRes.err;
  const uid = uidRes.val;
  if (uid === "anon") throw new HttpError(401, "লগইন করুন");
  if (!bRes.ok) throw bRes.err;
  const b = bRes.val;

  const bid = String(b.book_id || "").toLowerCase();
  if (!UUID.test(bid)) throw new HttpError(400, "book_id ভুল");

  const [[me], bk] = await Promise.all([
    sbGet(env, `profiles?id=eq.${uid}&select=role,banned&limit=1`),
    sbGetBook(env, `id=eq.${bid}`, "id,status,size_bytes,hf_repo,hf_path,file_url"),
  ]);
  if (!me || me.banned || !["admin", "moderator"].includes(me.role)) throw new HttpError(403, "অনুমতি নেই");
  if (!bk) throw new HttpError(404, "বই পাওয়া যায়নি");

  const now = new Date().toISOString();
  let patch;
  if (action === "approve") {
    patch = { status: "approved", reject_reason: null, approved_at: now, moderated_by: uid, moderated_at: now };
  } else {
    const reason = clip(b.reason, 500);
    if (!reason) throw new HttpError(400, "প্রত্যাখ্যানের কারণ লিখুন");
    patch = { status: "rejected", reject_reason: reason, moderated_by: uid, moderated_at: now };
  }
  const r = await sb(env, `books?id=eq.${bid}`, {
    method: "PATCH",
    headers: { Prefer: "return=representation" },
    body: JSON.stringify(patch),
  });
  if (!r.ok) throw new Error(`Supabase update ${r.status} ${(await r.text()).slice(0, 300)}`);
  const [out] = await r.json();
  const hs = hfSource(c, bk);
  if (action === "reject") {
    approvedBookCache.delete(bid);
    purgeBookMemChunks(bid);
    hotBookCache.delete(bid);
    if (env.BUCKET) {
      runBg(ctx, Promise.resolve(env.BUCKET.delete(r2Key(bid))).catch((e) => console.log("R2 মোছা ব্যর্থ", String(e))));
    }
  }
  const bkSize = Number(bk.size_bytes) || 0;
  const canWarm = !(c.r2MaxBytes > 0 && bkSize > c.r2MaxBytes) && !bk.is_private;
  if (action === "approve" && env.BUCKET && c.r2Promote === 0 && canWarm && hs.path) {
    runBg(
      ctx,
      hfConfFor(env, c, hs.repo, ctx)
        .then((hc) => warmR2(env, () => Promise.resolve(hc), bid, hs.repo, hs.path, c.r2MaxBytes))
        .catch((e) => console.log("R2 warm ব্যর্থ", String(e)))
    );
  }
  return J(200, { ok: true, book_id: out.id, status: out.status });
}

async function adminDeleteBook(req, env, c, ctx) {
  const [adminRes, bRes] = await Promise.all([
    wrapResult(adminOnly(req, env, c, ctx)),
    wrapResult(readJSON(req)),
  ]);
  if (!adminRes.ok) throw adminRes.err;
  if (!bRes.ok) throw bRes.err;
  const b = bRes.val;

  const bid = String(b.book_id || "").toLowerCase();
  if (!UUID.test(bid)) throw new HttpError(400, "book_id ভুল");
  const [bk] = await sbGet(env, `books?id=eq.${bid}&select=id,size_bytes,hf_repo,hf_path,file_url&limit=1`);
  if (!bk) throw new HttpError(404, "বই পাওয়া যায়নি");
  return J(200, await purgeBookEverywhere(env, c, bk, bid, ctx, new URL(req.url).origin));
}

async function ownerDeleteBook(req, env, c, ctx) {
  const [uidRes, bRes] = await Promise.all([
    wrapResult(authUser(req, env, c, ctx)),
    wrapResult(readJSON(req)),
  ]);
  if (!uidRes.ok) throw uidRes.err;
  const uid = uidRes.val;
  if (uid === "anon") throw new HttpError(401, "লগইন করুন");
  if (!bRes.ok) throw bRes.err;
  const b = bRes.val;

  const bid = String(b.book_id || "").toLowerCase();
  if (!UUID.test(bid)) throw new HttpError(400, "book_id ভুল");
  const [[me], [bk]] = await Promise.all([
    sbGet(env, `profiles?id=eq.${uid}&select=role,banned&limit=1`),
    sbGet(env, `books?id=eq.${bid}&select=id,uploader_id,size_bytes,hf_repo,hf_path,file_url&limit=1`),
  ]);
  if (!me || me.banned) throw new HttpError(403, "অনুমতি নেই");
  if (!bk) throw new HttpError(404, "বই পাওয়া যায়নি");
  if (bk.uploader_id !== uid && me.role !== "admin") {
    throw new HttpError(403, "শুধু নিজের আপলোড করা বই ডিলিট করতে পারবেন");
  }
  return J(200, await purgeBookEverywhere(env, c, bk, bid, ctx, new URL(req.url).origin));
}

// ───────── Embeddable download button (guest, no login) ─────────
const escHtml = (s) =>
  String(s ?? "").replace(/[&<>"']/g, (ch) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[ch]));

const embedCfg = (env) => ({
  on: String(env.EMBED_ENABLED || "on").toLowerCase() !== "off",
  perIpDay: limitEnv(env.EMBED_PER_IP_DAY, 3),
});

const bookPageUrl = (env, id) => {
  const t = String(env.BOOK_PAGE_URL || "");
  return /^https:\/\//i.test(t) ? t.split("{id}").join(id) : "";
};

const guestReady = (env) => !!(env.TURNSTILE_SECRET && env.TURNSTILE_SITEKEY);

async function ipHash(env, ip) {
  const key = await hmacKey(env.SIGN_KEY, ["sign"]);
  const sig = new Uint8Array(await crypto.subtle.sign("HMAC", key, enc.encode("ip|" + ipKey(ip))));
  return Array.from(sig.subarray(0, 16)).map((x) => x.toString(16).padStart(2, "0")).join("");
}

async function verifyTurnstileStrict(env, token, ip) {
  if (!guestReady(env)) throw new HttpError(503, "গেস্ট ডাউনলোড এখন চালু নেই");
  await verifyTurnstile(env, token, ip);
}

function embedScript(origin) {
  return `(function(){
var d=document,s=d.currentScript,O=${JSON.stringify(origin)};
function mk(el){
  if(el.getAttribute("data-eb-loaded"))return;
  var id=el.getAttribute("data-book");
  if(!id||!/^[0-9a-fA-F-]{36}$/.test(id))return;
  el.setAttribute("data-eb-loaded","1");
  var m=el.getAttribute("data-mode")||"",th=el.getAttribute("data-theme")||"light";
  var f=d.createElement("iframe");
  f.src=O+"/embed/"+id+"?h="+encodeURIComponent(location.hostname)+(m?"&m="+encodeURIComponent(m):"")+"&th="+encodeURIComponent(th);
  f.title="boooqd";f.loading="lazy";f.referrerPolicy="no-referrer";
  f.style.cssText="border:0;width:100%;max-width:420px;height:132px;display:block;background:transparent;color-scheme:normal";
  el.parentNode.insertBefore(f,el.nextSibling);
  addEventListener("message",function(e){
    if(e.source!==f.contentWindow||!e.data||e.data.ebookbd!==1)return;
    var h=parseInt(e.data.h);if(h>40&&h<600)f.style.height=h+"px";
  });
}
if(s&&s.getAttribute("data-book"))mk(s);
var a=d.querySelectorAll(".ebookbd-embed[data-book]");
for(var i=0;i<a.length;i++)mk(a[i]);
})();`;
}

const EMBED_CSS = `
:root{--bg:#fff;--fg:#1a1a1a;--mut:#666;--bd:#e2e2e2;--ac:#0b6b3a;--acfg:#fff}
body.dark{--bg:#17191c;--fg:#f1f1f1;--mut:#a0a0a0;--bd:#2c2f33;--ac:#2fb36b;--acfg:#06210f}
*{box-sizing:border-box}html,body{margin:0}
body{font:15px/1.45 system-ui,-apple-system,"Noto Sans Bengali","Segoe UI",sans-serif;background:transparent;color:var(--fg)}
.card{border:1px solid var(--bd);border-radius:12px;padding:12px 14px;background:var(--bg);max-width:420px}
.t{font-weight:600;margin:0 0 2px;word-break:break-word}
.s{color:var(--mut);font-size:13px;margin:0 0 10px}
.btn{display:block;width:100%;text-align:center;text-decoration:none;border:0;border-radius:9px;padding:10px 12px;font:inherit;font-weight:600;background:var(--ac);color:var(--acfg);cursor:pointer}
.btn[disabled]{opacity:.55;cursor:not-allowed}
.m{color:var(--mut);font-size:12.5px;min-height:1em;margin:8px 0 0}
.f{color:var(--mut);font-size:11px;margin-top:6px}
.cf-turnstile{margin-top:8px}
`;

function embedHtml({ nonce, dark, title, sub, body, script }) {
  return `<!doctype html><html lang="bn"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<meta name="robots" content="noindex"><title>${escHtml(title || "boooqd")}</title><style>${EMBED_CSS}</style></head>
<body class="${dark ? "dark" : ""}"><div class="card"><p class="t">${escHtml(title || "")}</p><p class="s">${escHtml(sub || "")}</p>${body}<div class="f">boooqd</div></div>${script || ""}</body></html>`;
}

function embedResponse(html, nonce, status = 200) {
  return new Response(html, {
    status,
    headers: {
      "Content-Type": "text/html; charset=utf-8",
      "Cache-Control": "no-store",
      "X-Content-Type-Options": "nosniff",
      "Referrer-Policy": "no-referrer",
      "Content-Security-Policy":
        `default-src 'none'; script-src 'nonce-${nonce}' https://challenges.cloudflare.com; ` +
        `frame-src https://challenges.cloudflare.com; connect-src 'self' https://challenges.cloudflare.com; ` +
        `style-src 'unsafe-inline'; img-src data:; base-uri 'none'; form-action 'none'; frame-ancestors *`,
    },
  });
}

async function embedPageRoute(req, env, c, bookId) {
  const e = embedCfg(env);
  const ip = clientIP(req);
  const q = new URL(req.url).searchParams;
  const nonce = randId() + randId();
  const dark = q.get("th") === "dark";
  const id = bookId.toLowerCase();
  const gone = (msg, st) => embedResponse(embedHtml({ nonce, dark, title: "boooqd", sub: msg, body: "" }), nonce, st);
  if (!e.on) {
    await rateLimit(env, "RL_IP", ipKey(ip));
    return gone("এম্বেড এখন বন্ধ আছে", 503);
  }

  const [rlIpOk, bk] = await Promise.all([
    checkRateLimit(env, "RL_IP", ipKey(ip)),
    sbGetBook(env, `id=eq.${id}&status=eq.approved`, "id,title,size_bytes,embed_allowed"),
  ]);
  if (!rlIpOk) throw new HttpError(429, "অনেক বেশি অনুরোধ, একটু পরে চেষ্টা করুন");
  if (!bk || bk.is_private === true) return gone("বইটি পাওয়া যায়নি", 404);

  const pageUrl = bookPageUrl(env, id);
  const want = String(q.get("m") || "").toLowerCase();
  let mode = want === "download" || want === "page" ? want : pageUrl ? "page" : "download";
  if (mode === "download" && (!bk.embed_allowed || !guestReady(env))) mode = pageUrl ? "page" : "none";
  if (mode === "page" && !pageUrl) mode = "none";
  if (mode === "none") return gone("এই বইয়ের এম্বেড বাটন চালু নেই", 403);

  const mb = bk.size_bytes ? (bk.size_bytes / 1048576).toFixed(1) + " MB · PDF" : "PDF";
  if (mode === "page") {
    const body = `<a class="btn" href="${escHtml(pageUrl)}" target="_blank" rel="noopener">বইটি দেখুন ও ডাউনলোড করুন</a>`;
    const script = `<script nonce="${nonce}">function p(){parent.postMessage({ebookbd:1,h:document.documentElement.scrollHeight},"*")}p();addEventListener("load",p)</script>`;
    return embedResponse(embedHtml({ nonce, dark, title: bk.title, sub: mb, body, script }), nonce);
  }

  const host = clip(q.get("h"), 100).toLowerCase().replace(/[^a-z0-9.\-:]/g, "");
  const body =
    `<button class="btn" id="b" disabled>ডাউনলোড</button>` +
    `<div class="cf-turnstile" data-sitekey="${escHtml(env.TURNSTILE_SITEKEY)}" data-callback="onTs" data-appearance="interaction-only"></div>` +
    `<p class="m" id="m"></p>`;
  const script =
    `<script src="https://challenges.cloudflare.com/turnstile/v0/api.js" async defer></script>` +
    `<script nonce="${nonce}">
var BID=${JSON.stringify(id)},HOST=${JSON.stringify(host)},tok="",b=document.getElementById("b"),m=document.getElementById("m");
function p(){parent.postMessage({ebookbd:1,h:document.documentElement.scrollHeight},"*")}
window.onTs=function(t){tok=t;b.disabled=false;m.textContent="";p()};
b.onclick=async function(){
  if(!tok)return;
  var t=tok;tok="";b.disabled=true;m.textContent="অপেক্ষা করুন…";
  try{
    var r=await fetch("/embed/ticket",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({book_id:BID,turnstile:t,host:HOST})});
    var j=await r.json().catch(function(){return{}});
    if(!r.ok||!j.url)throw new Error(j.detail||"ব্যর্থ হয়েছে, আবার চেষ্টা করুন");
    m.textContent="ডাউনলোড শুরু হচ্ছে…";
    location.href=j.url;
  }catch(e){m.textContent=e.message}
  try{turnstile.reset()}catch(_){}
  p();
};
if(window.ResizeObserver)new ResizeObserver(p).observe(document.body);p();
</script>`;
  return embedResponse(embedHtml({ nonce, dark, title: bk.title, sub: mb, body, script }), nonce);
}

async function embedTicket(req, env, c, ctx) {
  const e = embedCfg(env);
  if (!e.on) throw new HttpError(503, "এম্বেড এখন বন্ধ আছে");
  const ip = clientIP(req);
  const [rlIpOk, bRes, ih] = await Promise.all([
    checkRateLimit(env, "RL_IP", ipKey(ip)),
    wrapResult(readJSON(req)),
    ipHash(env, ip),
  ]);
  if (!rlIpOk) throw new HttpError(429, "অনেক বেশি অনুরোধ, একটু পরে চেষ্টা করুন");
  if (!bRes.ok) throw bRes.err;
  const b = bRes.val;

  const bid = String(b.book_id || "").toLowerCase();
  if (!UUID.test(bid)) throw new HttpError(400, "book_id ভুল");

  const since = encodeURIComponent(new Date(Date.now() - 86400 * 1000).toISOString());
  const hotCachedPre = hotBookCache.get(bid);
  const r2ConfirmedHot = !!(hotCachedPre && hotCachedPre.exp > Date.now() && hotCachedPre.confirmed && !r2Warming.has(bid));

  const [, bk, used, r2HeadObj] = await Promise.all([
    verifyTurnstileStrict(env, b.turnstile, ip),
    sbGetBook(
      env,
      `id=eq.${bid}&status=eq.approved&embed_allowed=eq.true`,
      "id,title,size_bytes,sha256,hf_repo,hf_path,file_url"
    ),
    Number.isFinite(e.perIpDay)
      ? sbGet(env, `embed_events?ip_hash=eq.${ih}&created_at=gt.${since}&select=id&limit=${e.perIpDay}`)
      : Promise.resolve([]),
    env.BUCKET && !r2ConfirmedHot ? env.BUCKET.head(r2Key(bid)).catch(() => null) : Promise.resolve(null),
  ]);

  if (!bk || bk.is_private === true) throw new HttpError(404, "এই বই গেস্ট ডাউনলোডের জন্য চালু নেই");
  const hs = hfSource(c, bk);
  if (!hs.path) throw new HttpError(404, "ফাইল পাথ পাওয়া যায়নি");
  if (Number.isFinite(e.perIpDay) && used.length >= e.perIpDay) {
    throw new HttpError(429, "আজকের গেস্ট ডাউনলোড সীমা শেষ। লগইন করে ডাউনলোড করুন");
  }

  const host = clip(b.host, 100).toLowerCase().replace(/[^a-z0-9.\-:]/g, "");
  const r = await sbDiscard(env, "embed_events", {
    method: "POST",
    body: JSON.stringify({ book_id: bid, ip_hash: ih, host: host || null }),
  });
  if (!r.ok) throw new Error(`Supabase embed_events ${r.status} ${r.text.slice(0, 200)}`);

  runBg(
    ctx,
    sbDiscard(env, "rpc/inc_book_counter", { method: "POST", body: JSON.stringify({ bid, col: "download_count" }) })
      .then((rr) => { if (!rr.ok) console.log("কাউন্টার বাড়েনি", rr.text); })
  );

  const sizeBytes = Number(bk.size_bytes) > 0 ? Number(bk.size_bytes) : null;
  const tooBigForR2 = c.r2MaxBytes > 0 && sizeBytes && sizeBytes > c.r2MaxBytes;
  const canUseR2 = !!(env.BUCKET && !tooBigForR2);
  const hotCached = hotBookCache.get(bid);
  const hasR2 = !!(r2HeadObj || (canUseR2 && r2ConfirmedHot));
  const isHotKnown = !!(
    hasR2 ||
    c.r2Promote === 0 ||
    (hotCached && hotCached.exp > Date.now() && hotCached.r2)
  );
  const r2Eligible = !!(canUseR2 && isHotKnown);

  if (r2HeadObj) {
    cacheSet(hotBookCache, bid, { r2: true, confirmed: true, exp: Date.now() + HOT_BOOK_CACHE_MS }, 500);
  }

  let hcP;
  const hc = () => (hcP ||= hfConfFor(env, c, hs.repo, ctx));

  if (env.BUCKET && c.r2Promote > 0 && !hasR2) {
    runBg(
      ctx,
      bookHit(env, c, bid).then((hot) => {
        if (hot.r2) {
          cacheSet(hotBookCache, bid, { r2: true, confirmed: false, exp: Date.now() + HOT_BOOK_CACHE_MS }, 500);
          if (canUseR2 && !r2Warming.has(bid) && (r2Cooldown.get(bid) || 0) <= Date.now()) {
            return warmR2(env, hc, bid, hs.repo, hs.path, c.r2MaxBytes).catch(() => {});
          }
        }
      })
    );
  } else if (r2Eligible && !hasR2 && !r2Warming.has(bid) && (r2Cooldown.get(bid) || 0) <= Date.now()) {
    runBg(ctx, warmR2(env, hc, bid, hs.repo, hs.path, c.r2MaxBytes));
  }

  if (!hasR2) {
    const cacheKey = `${hs.repo}|${hs.path}`;
    const cached = hfSignedCache.get(cacheKey);
    if (!cached || cached.exp <= Date.now()) {
      runBg(
        ctx,
        hc().then((acc) => resolveHfSignedUrl(acc, hs.repo, hs.path, false, env, ctx))
      );
    }
  }

  const iat = Math.floor(Date.now() / 1000);
  const exp = iat + c.dlSec;
  const t = await sign(env, {
    typ: "dl", sc: "download", uid: "guest", bid, ip: ipKey(ip), asn: Number(req.cf && req.cf.asn) || 0, pv: false, iat, exp,
    r2: r2Eligible ? 1 : undefined,
    sz: sizeBytes || undefined,
    sh: bk.sha256 || undefined,
    hr: hs.repo === c.repo ? undefined : hs.repo, hp: hs.path, ti: String(bk.title || "book").slice(0, 80),
  });
  return J(200, { ok: true, exp, url: `${new URL(req.url).origin}/file/${bid}?t=${t}&dl=1` });
}

// ───────── R2 tiering: hit counter + idle eviction ─────────
async function bookHit(env, c, bid) {
  if (!env.BUCKET) return { r2: false };
  if (c.r2Promote === 0) return { r2: true };
  try {
    const r = await sb(env, "rpc/book_hit", { method: "POST", body: JSON.stringify({ p_bid: bid, p_idle_days: c.r2IdleDays }) });
    if (!r.ok) throw new Error(`book_hit ${r.status} ${(await r.text()).slice(0, 150)}`);
    const rows = await r.json();
    const row = Array.isArray(rows) ? rows[0] : rows;
    return { r2: !!row && Number(row.hits) >= c.r2Promote };
  } catch (e) {
    console.log("hit গণনা ব্যর্থ:", String(e));
    return { r2: false };
  }
}

async function evictIdle(env, c) {
  const mode = String(env.R2_EVICT || "on").toLowerCase();
  if (!env.BUCKET || mode === "off") return { skipped: true };
  const dry = mode === "dry";
  const idleMs = c.r2IdleDays * 86400 * 1000;
  const now = Date.now();
  const MAX_CALLS = 40, CHUNK = 80;
  let cursor, calls = 0, listed = 0, removed = 0, kept = 0, more = false;
  do {
    const page = await env.BUCKET.list({ prefix: "books/", limit: 500, cursor });
    const objs = page.objects
      .map((o) => ({ key: o.key, id: (o.key.match(/^books\/([0-9a-f-]{36})\.pdf$/i) || [])[1], up: new Date(o.uploaded).getTime() || 0 }))
      .filter((o) => o.id);
    listed += objs.length;
    for (let i = 0; i < objs.length; i += CHUNK) {
      if (calls >= MAX_CALLS) { more = true; break; }
      const chunk = objs.slice(i, i + CHUNK);
      calls++;
      const rows = await sbGet(env, `book_hot?book_id=in.(${chunk.map((o) => o.id.toLowerCase()).join(",")})&select=book_id,last_hit_at`);
      const last = new Map(rows.map((r) => [String(r.book_id).toLowerCase(), new Date(r.last_hit_at).getTime() || 0]));
      const del = chunk.filter((o) => now - Math.max(last.get(o.id.toLowerCase()) || 0, o.up) > idleMs).map((o) => o.key);
      if (del.length && !dry) await env.BUCKET.delete(del);
      removed += del.length;
      kept += chunk.length - del.length;
    }
    cursor = page.truncated && !more ? page.cursor : undefined;
  } while (cursor);
  return { dry, listed, removed, kept, supabase_calls: calls, more_next_run: more };
}

// ───────── Cloudflare Worker Main Fetch Router ─────────
export default {
  async fetch(req, env0, ctx) {
    const env = { ...DEFAULTS, ...env0 };
    const c = conf(env);
    const rawOrigin = req.headers.get("Origin");
    const origin = rawOrigin ? rawOrigin.trim().replace(/\/+$/, "") : "";
    const okOrigin =
      Boolean(origin) &&
      (c.origins.includes("*") ||
        c.origins.some((allowed) => {
          if (allowed === origin) return true;
          if (allowed.includes("*")) {
            try {
              const rx = new RegExp(
                "^" + allowed.replace(/[.+?^${}()|[\]\\]/g, "\\$&").replace(/\\\*/g, "[^/]+") + "$",
                "i"
              );
              return rx.test(origin);
            } catch {
              return false;
            }
          }
          return false;
        }));
    const cors = okOrigin
      ? {
          "Access-Control-Allow-Origin": origin,
          Vary: "Origin",
          "Access-Control-Expose-Headers": "ETag, Content-Range, Content-Length, Content-Disposition, Accept-Ranges",
        }
      : {};
    const url = new URL(req.url);

    // Handle CORS Preflight
    if (req.method === "OPTIONS" && req.headers.get("Access-Control-Request-Method")) {
      if (!okOrigin) return new Response("Disallowed CORS origin", { status: 400 });
      return new Response(null, {
        status: 204,
        headers: {
          ...cors,
          "Access-Control-Allow-Methods": "GET, HEAD, POST, PUT, OPTIONS",
          "Access-Control-Allow-Headers": "Content-Type, Authorization, Range, If-Range, If-None-Match, X-Forward-Headers, X-Read-Ticket, X-Book-Id",
          "Access-Control-Expose-Headers": "Content-Range, Content-Length, Content-Disposition, ETag, Accept-Ranges",
          "Access-Control-Max-Age": "3600",
        },
      });
    }

    try {
      const missing = [
        !c.repo && "HF_REPO",
        !c.token && "HF_TOKEN",
        !env.SIGN_KEY && "SIGN_KEY",
        !env.SUPABASE_URL && "SUPABASE_URL",
        !env.SUPABASE_SERVICE_KEY && "SUPABASE_SERVICE_KEY",
      ].filter(Boolean);
      if (missing.length) throw new HttpError(500, "সার্ভার কনফিগ অসম্পূর্ণ, নেই: " + missing.join(", "));

      // Health Check
      if (req.method === "GET" && url.pathname === "/health") {
        const full = !env.HEALTH_KEY || url.searchParams.get("k") === env.HEALTH_KEY;
        if (!full) return J(200, { ok: true }, cors);
        return J(200, {
          ok: true,
          version: "PDFGate v5.1.1",
          edge_cache: isCustomDomainEdgeCache(env, c, req.url),
          mem_chunk_cache_bytes: memChunkBytes,
          device_cache_sec: c.devCacheSec,
          upload_ttl_sec: c.sessionSec,
          dl_ttl_sec: c.dlSec,
          read_strict: c.readStrict,
          read_chunk_mb: +(c.readMaxChunk / 1048576).toFixed(2),
          cover_max_mb: Math.floor(c.coverMaxBytes / 1048576),
          token_key: !!env.TOKEN_KEY,
          kv: !!env.KV,
          jwks_cache: jwksCache.size,
          ip_lock: (env.IP_LOCK || "isp").toLowerCase(),
          turnstile: !!env.TURNSTILE_SECRET,
          read_turnstile: c.readTurnstile,
          rl_ip: !!env.RL_IP,
          rl_user: !!env.RL_USER,
          r2: !!env.BUCKET,
          r2_promote_hits: c.r2Promote,
          r2_max_mb: c.r2MaxBytes > 0 ? Math.floor(c.r2MaxBytes / 1048576) : 0,
          r2_idle_days: c.r2IdleDays,
          r2_evict: (env.R2_EVICT || "on").toLowerCase(),
          embed: { on: embedCfg(env).on, guest_ready: guestReady(env), page_url: !!bookPageUrl(env, "x") },
          timestamp: new Date().toISOString(),
        }, cors);
      }

      // Public App Config
      if (req.method === "GET" && url.pathname === "/app/config") {
        const r = appConfig(env, c, req.url);
        Object.entries(cors).forEach(([k, v]) => r.headers.set(k, v));
        return r;
      }

      // Current User Quota & Limits
      if (req.method === "GET" && url.pathname === "/me/quota") {
        const r = await meQuota(req, env, c, ctx);
        Object.entries(cors).forEach(([k, v]) => r.headers.set(k, v));
        return r;
      }

      // Embed loader script
      if (req.method === "GET" && url.pathname === "/embed.js") {
        return new Response(embedScript(url.origin), {
          headers: {
            "Content-Type": "application/javascript; charset=utf-8",
            "Cache-Control": "public, max-age=3600",
            "X-Content-Type-Options": "nosniff",
          },
        });
      }

      // Embed iframe page
      const embedMatch = url.pathname.match(/^\/embed\/([0-9a-f-]{36})$/i);
      if (req.method === "GET" && embedMatch) {
        if (!UUID.test(embedMatch[1])) throw new HttpError(400, "বইয়ের আইডি সঠিক নয়");
        return await embedPageRoute(req, env, c, embedMatch[1]);
      }

      // Guest download ticket
      if (req.method === "POST" && url.pathname === "/embed/ticket") {
        const r = await embedTicket(req, env, c, ctx);
        Object.entries(cors).forEach(([k, v]) => r.headers.set(k, v));
        return r;
      }

      // Serve Book Cover Image from Private R2 via Worker CDN (GET|HEAD /cover/:book_id)
      const coverMatch = url.pathname.match(/^\/covers?\/([0-9a-f-]{36})$/i);
      if ((req.method === "GET" || req.method === "HEAD") && coverMatch) {
        const res = await serveBookCover(req, env, c, coverMatch[1], ctx);
        if (okOrigin) {
          Object.entries(cors).forEach(([k, v]) => res.headers.set(k, v));
        } else {
          res.headers.set("Access-Control-Allow-Origin", "*");
        }
        return res;
      }

      // Upload / Delete Book Cover to Private R2
      if (req.method === "POST" && url.pathname === "/cover/upload") {
        const r = await uploadCover(req, env, c, ctx);
        Object.entries(cors).forEach(([k, v]) => r.headers.set(k, v));
        return r;
      }
      if (req.method === "POST" && url.pathname === "/cover/delete") {
        const r = await deleteCoverRoute(req, env, c, ctx);
        Object.entries(cors).forEach(([k, v]) => r.headers.set(k, v));
        return r;
      }

      // Stream / Download / HEAD Book File (GET|HEAD /file/:book_id)
      const fileMatch = url.pathname.match(/^\/file\/([0-9a-f-]{36})$/i);
      if ((req.method === "GET" || req.method === "HEAD") && fileMatch) {
        const bookId = fileMatch[1];
        const isDownload = url.searchParams.get("dl") === "1" || url.searchParams.get("download") === "1";
        const qTok = url.searchParams.get("t");
        const hTok = req.headers.get("X-Read-Ticket");
        const tok = qTok || hTok;
        const tokFromHeader = !qTok && !!hTok;
        const res = await streamBookFile(req, env, c, bookId, isDownload, tok, tokFromHeader, ctx);
        Object.entries(cors).forEach(([k, v]) => res.headers.set(k, v));
        return res;
      }

      // Download / read ticket
      if (req.method === "POST" && url.pathname === "/download/ticket") {
        const r = await downloadTicket(req, env, c, ctx);
        Object.entries(cors).forEach(([k, v]) => r.headers.set(k, v));
        return r;
      }

      // Upload Init
      if (req.method === "POST" && url.pathname === "/upload/init") {
        const r = await uploadInit(req, env, c, ctx);
        Object.entries(cors).forEach(([k, v]) => r.headers.set(k, v));
        return r;
      }

      // Upload Part (fallback streaming proxy)
      if (req.method === "PUT" && url.pathname === "/upload/part") {
        const r = await uploadPart(req, env, c);
        Object.entries(cors).forEach(([k, v]) => r.headers.set(k, v));
        return r;
      }

      // Upload Complete
      if (req.method === "POST" && url.pathname === "/upload/complete") {
        const r = await uploadComplete(req, env, c, ctx);
        Object.entries(cors).forEach(([k, v]) => r.headers.set(k, v));
        return r;
      }

      // Owner Delete & Visibility (Private/Public)
      if (req.method === "POST" && url.pathname === "/book/delete") {
        const r = await ownerDeleteBook(req, env, c, ctx);
        Object.entries(cors).forEach(([k, v]) => r.headers.set(k, v));
        return r;
      }
      if (req.method === "POST" && url.pathname === "/book/visibility") {
        const r = await bookVisibility(req, env, c, ctx);
        Object.entries(cors).forEach(([k, v]) => r.headers.set(k, v));
        return r;
      }

      // Admin Moderation & Permanent Unrecoverable Delete
      if (req.method === "POST" && (url.pathname === "/admin/approve" || url.pathname === "/admin/reject")) {
        const r = await moderate(req, env, c, url.pathname.endsWith("approve") ? "approve" : "reject", ctx);
        Object.entries(cors).forEach(([k, v]) => r.headers.set(k, v));
        return r;
      }
      if (req.method === "POST" && url.pathname === "/admin/delete") {
        const r = await adminDeleteBook(req, env, c, ctx);
        Object.entries(cors).forEach(([k, v]) => r.headers.set(k, v));
        return r;
      }

      // HF storage accounts (admin only)
      if (req.method === "GET" && url.pathname === "/admin/hf-accounts") {
        const r = await hfAccountList(req, env, c, ctx);
        Object.entries(cors).forEach(([k, v]) => r.headers.set(k, v));
        return r;
      }
      if (req.method === "POST" && url.pathname === "/admin/hf-account") {
        const r = await hfAccountSave(req, env, c, ctx);
        Object.entries(cors).forEach(([k, v]) => r.headers.set(k, v));
        return r;
      }

      // Book Interaction Events
      if (req.method === "POST" && url.pathname === "/book/event") {
        const r = await bookEvent(req, env, c, ctx);
        Object.entries(cors).forEach(([k, v]) => r.headers.set(k, v));
        return r;
      }

      return J(404, { detail: "Not Found" }, cors);
    } catch (e) {
      if (e instanceof HttpError) return J(e.code, { detail: e.detail }, cors);
      console.log("এরর:", String(e));
      return J(502, { detail: "স্টোরেজে সমস্যা হয়েছে, কিছুক্ষণ পরে আবার চেষ্টা করুন" }, cors);
    }
  },

  async scheduled(event, env0, ctx) {
    const env = { ...DEFAULTS, ...env0 };
    ctx.waitUntil(
      evictIdle(env, conf(env))
        .then((r) => console.log("R2 eviction:", JSON.stringify(r)))
        .catch((e) => console.log("R2 eviction ব্যর্থ (কিছু মোছা হয়নি):", String(e)))
    );
  },
};