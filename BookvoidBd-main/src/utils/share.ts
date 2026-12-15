/**
 * Web Share API Payload Builders
 * Produces clean, global, non-promotional share titles, text excerpts, and canonical URLs.
 */

import type { Book, BookCollection } from '../types';
import {
  buildAbsoluteUrl,
  buildAuthorPath,
  buildBookPath,
  buildCollectionPath,
  buildProfilePath,
} from './router';

export interface WebSharePayload {
  title: string;
  text: string;
  url: string;
}

export function cleanShareText(raw?: string | null, maxLen = 140): string {
  if (!raw) return '';
  const normalized = String(raw)
    .replace(/\[BOOOQD_META\][\s\S]*$/i, '')
    .replace(/\s+/g, ' ')
    .trim();
  if (!normalized) return '';
  if (normalized.length <= maxLen) return normalized;
  return `${normalized.slice(0, maxLen - 1).trimEnd()}…`;
}

export function buildBookSharePayload(
  book: Book,
  lang: 'en' | 'bn' = 'en'
): WebSharePayload {
  const url = buildAbsoluteUrl(buildBookPath(book));
  const title = book.author ? `${book.title} — ${book.author}` : book.title;
  const excerpt = cleanShareText(book.description, 140);
  const metaParts = [
    book.category || null,
    book.pages && book.pages > 0
      ? `${book.pages} ${lang === 'bn' ? 'পৃষ্ঠা' : 'pp'}`
      : null,
  ].filter(Boolean);
  const metaLine = metaParts.join(' · ');

  const text = excerpt
    ? `${title}\n${excerpt}`
    : metaLine
      ? `${title} (${metaLine})`
      : title;

  return { title, text, url };
}

export function buildCollectionSharePayload(
  collection: Pick<BookCollection, 'id' | 'slug' | 'name' | 'description' | 'author_focus' | 'book_count'>,
  booksLabel?: string
): WebSharePayload {
  const url = buildAbsoluteUrl(buildCollectionPath(collection.slug || collection.id));
  const title = collection.name;
  const excerpt = cleanShareText(collection.description, 140);
  const fallbackParts = [collection.name, collection.author_focus, booksLabel].filter(Boolean);
  const text = excerpt ? `${title}\n${excerpt}` : fallbackParts.join(' · ');
  return { title, text, url };
}

export function buildAuthorSharePayload(
  authorName: string,
  bio?: string | null
): WebSharePayload {
  const url = buildAbsoluteUrl(buildAuthorPath(authorName));
  const excerpt = cleanShareText(bio, 140);
  const text = excerpt ? `${authorName}\n${excerpt}` : authorName;
  return { title: authorName, text, url };
}

export function buildProfileSharePayload(
  displayName: string,
  profileKey: string,
  bio?: string | null,
  fallbackPath = '/profile'
): WebSharePayload {
  const url = profileKey
    ? buildAbsoluteUrl(buildProfilePath(profileKey))
    : buildAbsoluteUrl(fallbackPath);
  const cleanHandle = profileKey ? profileKey.replace(/^@/, '') : '';
  const excerpt = cleanShareText(bio, 140);
  const fallback = cleanHandle && cleanHandle !== displayName
    ? `${displayName} (@${cleanHandle})`
    : displayName;
  const text = excerpt ? `${displayName}\n${excerpt}` : fallback;
  return { title: displayName, text, url };
}
