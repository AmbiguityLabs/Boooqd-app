/**
 * Cloudflare Pages Function — Dynamic SEO Sitemap Index (https://boooqd.com/sitemap.xml)
 * Serves a Google-compliant <sitemapindex> pointing to root-level sub-sitemaps:
 *  - /sitemap-pages.xml
 *  - /sitemap-books-1.xml (auto-paginates as library scales)
 *  - /sitemap-authors.xml
 *  - /sitemap-collections.xml
 */

import { buildSitemapIndexXml } from '../src/seo/sitemapBuilder';

interface PagesEnv {
  VITE_SUPABASE_URL?: string;
  VITE_SUPABASE_ANON_KEY?: string;
  VITE_WORKER_URL?: string;
  APP_URL?: string;
}

interface PagesContext {
  request: Request;
  env: PagesEnv;
}

const DEFAULT_ORIGIN = 'https://boooqd.com';
const DEFAULT_API_ORIGIN = 'https://api.boooqd.com';
const DEFAULT_SUPABASE_URL = 'https://msuetondmaoivismldpy.supabase.co';
const DEFAULT_SUPABASE_ANON_KEY =
  'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Im1zdWV0b25kbWFvaXZpc21sZHB5Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTI5MTgwODMsImV4cCI6MjEwODQ5NDA4M30.WfZtHf2N6mV7uGnXQIVWRbSjK4jEcgPN_z_TrNgMpWo';

async function handleSitemapIndex(context: PagesContext): Promise<Response> {
  const { request, env } = context;
  const reqUrl = new URL(request.url);
  const envOrigin = env.APP_URL?.trim().replace(/\/+$/, '');
  const origin =
    envOrigin && /^https?:\/\//i.test(envOrigin)
      ? envOrigin
      : reqUrl.hostname === 'www.boooqd.com' || reqUrl.hostname === 'boooqd.com'
        ? DEFAULT_ORIGIN
        : reqUrl.origin;

  const xml = await buildSitemapIndexXml({
    origin,
    apiOrigin: (env.VITE_WORKER_URL || DEFAULT_API_ORIGIN).replace(/\/+$/, ''),
    supabaseUrl: (env.VITE_SUPABASE_URL || DEFAULT_SUPABASE_URL).replace(/\/+$/, ''),
    anonKey: env.VITE_SUPABASE_ANON_KEY || DEFAULT_SUPABASE_ANON_KEY,
  });

  const isHead = request.method.toUpperCase() === 'HEAD';
  return new Response(isHead ? null : xml, {
    status: 200,
    headers: {
      'Content-Type': 'application/xml; charset=utf-8',
      'Cache-Control': 'public, max-age=600, s-maxage=1800, stale-while-revalidate=3600',
      'X-Robots-Tag': 'noindex, follow',
    },
  });
}

export async function onRequestGet(context: PagesContext): Promise<Response> {
  return handleSitemapIndex(context);
}

export async function onRequestHead(context: PagesContext): Promise<Response> {
  return handleSitemapIndex(context);
}
