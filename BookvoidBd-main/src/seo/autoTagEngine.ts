/**
 * Isomorphic Bilingual (EN + BN) & Geo-Localized SEO / Auto-Tag Engine
 * Used identically across:
 *  - Cloudflare Pages Edge Middleware (/functions/_middleware.ts)
 *  - Node / Express Server (/server.ts)
 *  - Dynamic Sitemaps (/src/seo/sitemapBuilder.ts)
 *  - Vite React SPA (/src/utils/seo.ts, /src/App.tsx, UploadScreen, BookDetailScreen)
 *
 * Zero external runtime dependencies. Deterministic, fast, and crawler-safe.
 */

export const SITE_BRAND = 'boooqd';
export const SITE_ORIGIN_DEFAULT = 'https://boooqd.com';
export const SITE_API_ORIGIN_DEFAULT = 'https://api.boooqd.com';

export interface GeoSeoProfile {
  countryCode: string;
  countryNameEn: string;
  countryNameLocal: string;
  regionTag: string;
  primaryLocale: string; // BCP-47 e.g. bn-BD, en-US
  ogLocale: string; // e.g. bn_BD, en_US
  ogLocaleAlternates: string[];
  uiLang: 'en' | 'bn' | 'local';
  geoRegionMeta: string;
  geoPlacenameMeta: string;
  localKeywords: string[];
  ctaReadDownload: string;
  ctaBrowse: string;
}

export interface GeoSeoContextInput {
  countryHeader?: string | null;
  acceptLanguage?: string | null;
  queryLang?: string | null;
  uiLang?: 'en' | 'bn' | null;
  bookLanguage?: string | null;
  textHints?: Array<string | null | undefined>;
}

const COUNTRY_PROFILES: Record<string, GeoSeoProfile> = {
  BD: {
    countryCode: 'BD',
    countryNameEn: 'Worldwide',
    countryNameLocal: 'বিশ্বব্যাপী',
    regionTag: 'Global',
    primaryLocale: 'bn-BD',
    ogLocale: 'bn_BD',
    ogLocaleAlternates: ['en_US', 'bn_IN'],
    uiLang: 'bn',
    geoRegionMeta: 'GLOBAL',
    geoPlacenameMeta: 'Global',
    localKeywords: [
      'Bangla books',
      'Digital library',
      'বাংলা বই',
      'অনলাইন লাইব্রেরি',
    ],
    ctaReadDownload: 'boooqd-এ অনলাইনে পড়ুন',
    ctaBrowse: 'বাংলা ও আন্তর্জাতিক বই এবং প্রকাশনার ডিজিটাল সংগ্রহ',
  },
  IN: {
    countryCode: 'IN',
    countryNameEn: 'Worldwide',
    countryNameLocal: 'বিশ্বব্যাপী',
    regionTag: 'Global',
    primaryLocale: 'bn-IN',
    ogLocale: 'bn_IN',
    ogLocaleAlternates: ['en_IN', 'bn_BD', 'en_US'],
    uiLang: 'bn',
    geoRegionMeta: 'GLOBAL',
    geoPlacenameMeta: 'Global',
    localKeywords: [
      'Bengali books',
      'Bangla digital books',
      'বাংলা বই',
      'বাংলা ও ইংরেজি ই-বুক',
    ],
    ctaReadDownload: 'boooqd-এ অনলাইনে পড়ুন',
    ctaBrowse: 'বাংলা ও আন্তর্জাতিক বইয়ের ডিজিটাল সংগ্রহ',
  },
  PK: {
    countryCode: 'PK',
    countryNameEn: 'Pakistan',
    countryNameLocal: 'پاکستان',
    regionTag: 'South Asia',
    primaryLocale: 'en-PK',
    ogLocale: 'en_PK',
    ogLocaleAlternates: ['ur_PK', 'en_US', 'bn_BD'],
    uiLang: 'en',
    geoRegionMeta: 'PK',
    geoPlacenameMeta: 'Pakistan',
    localKeywords: ['Digital books', 'Online library', 'پی ڈی ایف کتب'],
    ctaReadDownload: 'Read online on boooqd',
    ctaBrowse: 'Explore digital books and study guides on boooqd',
  },
  US: {
    countryCode: 'US',
    countryNameEn: 'United States',
    countryNameLocal: 'United States',
    regionTag: 'North America',
    primaryLocale: 'en-US',
    ogLocale: 'en_US',
    ogLocaleAlternates: ['bn_BD', 'es_US', 'en_GB'],
    uiLang: 'en',
    geoRegionMeta: 'US',
    geoPlacenameMeta: 'United States',
    localKeywords: ['Digital library', 'Online books', 'Read online'],
    ctaReadDownload: 'Read online on boooqd',
    ctaBrowse: 'Discover and read digital books and publications online',
  },
  GB: {
    countryCode: 'GB',
    countryNameEn: 'United Kingdom',
    countryNameLocal: 'United Kingdom',
    regionTag: 'Europe',
    primaryLocale: 'en-GB',
    ogLocale: 'en_GB',
    ogLocaleAlternates: ['en_US', 'bn_BD'],
    uiLang: 'en',
    geoRegionMeta: 'GB',
    geoPlacenameMeta: 'United Kingdom',
    localKeywords: ['Digital library', 'Online reading', 'Books archive'],
    ctaReadDownload: 'Read online on boooqd',
    ctaBrowse: 'Explore digital books and archives across genres',
  },
  CA: {
    countryCode: 'CA',
    countryNameEn: 'Canada',
    countryNameLocal: 'Canada',
    regionTag: 'North America',
    primaryLocale: 'en-CA',
    ogLocale: 'en_CA',
    ogLocaleAlternates: ['fr_CA', 'bn_BD', 'en_US'],
    uiLang: 'en',
    geoRegionMeta: 'CA',
    geoPlacenameMeta: 'Canada',
    localKeywords: ['Digital library', 'Online books'],
    ctaReadDownload: 'Read online on boooqd',
    ctaBrowse: 'Explore open-access books and publications on boooqd',
  },
  AU: {
    countryCode: 'AU',
    countryNameEn: 'Australia',
    countryNameLocal: 'Australia',
    regionTag: 'Oceania',
    primaryLocale: 'en-AU',
    ogLocale: 'en_AU',
    ogLocaleAlternates: ['en_US', 'bn_BD'],
    uiLang: 'en',
    geoRegionMeta: 'AU',
    geoPlacenameMeta: 'Australia',
    localKeywords: ['Digital library', 'Online reading'],
    ctaReadDownload: 'Read online on boooqd',
    ctaBrowse: 'Explore curated books and publications on boooqd',
  },
  SA: {
    countryCode: 'SA',
    countryNameEn: 'Saudi Arabia',
    countryNameLocal: 'السعودية',
    regionTag: 'Middle East',
    primaryLocale: 'ar-SA',
    ogLocale: 'ar_SA',
    ogLocaleAlternates: ['en_US', 'bn_BD'],
    uiLang: 'local',
    geoRegionMeta: 'SA',
    geoPlacenameMeta: 'Saudi Arabia',
    localKeywords: ['مكتبة رقمية', 'كتب إلكترونية', 'boooqd library'],
    ctaReadDownload: 'اقرأ عبر الإنترنت على boooqd',
    ctaBrowse: 'تصفح المكتبة الرقمية للكتب والمنشورات',
  },
  AE: {
    countryCode: 'AE',
    countryNameEn: 'United Arab Emirates',
    countryNameLocal: 'الإمارات',
    regionTag: 'Middle East',
    primaryLocale: 'ar-AE',
    ogLocale: 'ar_AE',
    ogLocaleAlternates: ['en_US', 'bn_BD'],
    uiLang: 'local',
    geoRegionMeta: 'AE',
    geoPlacenameMeta: 'United Arab Emirates',
    localKeywords: ['مكتبة كتب إلكترونية', 'القراءة عبر الإنترنت', 'boooqd library'],
    ctaReadDownload: 'اقرأ عبر الإنترنت على boooqd',
    ctaBrowse: 'مكتبة رقمية لقراءة الكتب والمنشورات',
  },
  DE: {
    countryCode: 'DE',
    countryNameEn: 'Germany',
    countryNameLocal: 'Deutschland',
    regionTag: 'Europe',
    primaryLocale: 'de-DE',
    ogLocale: 'de_DE',
    ogLocaleAlternates: ['en_US', 'bn_BD'],
    uiLang: 'local',
    geoRegionMeta: 'DE',
    geoPlacenameMeta: 'Deutschland',
    localKeywords: ['Digitale Bibliothek', 'Bücher online lesen'],
    ctaReadDownload: 'Online lesen auf boooqd',
    ctaBrowse: 'Digitale Bibliothek: Bücher entdecken und lesen',
  },
  FR: {
    countryCode: 'FR',
    countryNameEn: 'France',
    countryNameLocal: 'France',
    regionTag: 'Europe',
    primaryLocale: 'fr-FR',
    ogLocale: 'fr_FR',
    ogLocaleAlternates: ['en_US', 'bn_BD'],
    uiLang: 'local',
    geoRegionMeta: 'FR',
    geoPlacenameMeta: 'France',
    localKeywords: ['Bibliothèque numérique', 'Lire des livres en ligne'],
    ctaReadDownload: 'Lire en ligne sur boooqd',
    ctaBrowse: 'Bibliothèque numérique de livres et publications',
  },
  ES: {
    countryCode: 'ES',
    countryNameEn: 'Spain',
    countryNameLocal: 'España',
    regionTag: 'Europe',
    primaryLocale: 'es-ES',
    ogLocale: 'es_ES',
    ogLocaleAlternates: ['en_US', 'bn_BD'],
    uiLang: 'local',
    geoRegionMeta: 'ES',
    geoPlacenameMeta: 'España',
    localKeywords: ['Biblioteca digital', 'Leer libros digitales online'],
    ctaReadDownload: 'Leer en línea en boooqd',
    ctaBrowse: 'Explora libros y publicaciones digitales en boooqd',
  },
  ID: {
    countryCode: 'ID',
    countryNameEn: 'Indonesia',
    countryNameLocal: 'Indonesia',
    regionTag: 'Southeast Asia',
    primaryLocale: 'id-ID',
    ogLocale: 'id_ID',
    ogLocaleAlternates: ['en_US', 'bn_BD'],
    uiLang: 'local',
    geoRegionMeta: 'ID',
    geoPlacenameMeta: 'Indonesia',
    localKeywords: ['Perpustakaan digital', 'Baca buku online'],
    ctaReadDownload: 'Baca online di boooqd',
    ctaBrowse: 'Perpustakaan buku digital di boooqd',
  },
  MY: {
    countryCode: 'MY',
    countryNameEn: 'Malaysia',
    countryNameLocal: 'Malaysia',
    regionTag: 'Southeast Asia',
    primaryLocale: 'ms-MY',
    ogLocale: 'ms_MY',
    ogLocaleAlternates: ['en_MY', 'bn_BD', 'en_US'],
    uiLang: 'en',
    geoRegionMeta: 'MY',
    geoPlacenameMeta: 'Malaysia',
    localKeywords: ['Perpustakaan digital', 'Digital library Malaysia'],
    ctaReadDownload: 'Read online on boooqd',
    ctaBrowse: 'Explore digital books and magazines on boooqd',
  },
  JP: {
    countryCode: 'JP',
    countryNameEn: 'Japan',
    countryNameLocal: '日本',
    regionTag: 'East Asia',
    primaryLocale: 'ja-JP',
    ogLocale: 'ja_JP',
    ogLocaleAlternates: ['en_US', 'bn_BD'],
    uiLang: 'local',
    geoRegionMeta: 'JP',
    geoPlacenameMeta: 'Japan',
    localKeywords: ['デジタル図書館', 'オンライン読書 boooqd'],
    ctaReadDownload: 'boooqdでオンライン読書',
    ctaBrowse: 'デジタル図書館・書籍カタログ',
  },
  GLOBAL: {
    countryCode: 'GLOBAL',
    countryNameEn: 'Worldwide',
    countryNameLocal: 'Worldwide',
    regionTag: 'Global',
    primaryLocale: 'en-US',
    ogLocale: 'en_US',
    ogLocaleAlternates: ['bn_BD', 'bn_IN'],
    uiLang: 'en',
    geoRegionMeta: 'GLOBAL',
    geoPlacenameMeta: 'Global',
    localKeywords: [
      'boooqd digital library',
      'Bangla and international books',
      'বাংলা ও আন্তর্জাতিক বই',
      'Read books online',
    ],
    ctaReadDownload: 'Read online on boooqd',
    ctaBrowse: 'Discover and read books, magazines, and curated booklists on boooqd',
  },
};

const BENGALI_CHAR_RE = /[\u0980-\u09FF]/;
const BENGALI_DIGITS: Record<string, string> = {
  '০': '0',
  '১': '1',
  '২': '2',
  '৩': '3',
  '৪': '4',
  '৫': '5',
  '৬': '6',
  '৭': '7',
  '৮': '8',
  '৯': '9',
};

const BENGALI_MONTHS_EN: Array<{ en: string; bn: string; aliases?: string[] }> = [
  { en: 'january', bn: 'জানুয়ারি', aliases: ['jan'] },
  { en: 'february', bn: 'ফেব্রুয়ারি', aliases: ['feb'] },
  { en: 'march', bn: 'মার্চ', aliases: ['mar'] },
  { en: 'april', bn: 'এপ্রিল', aliases: ['apr'] },
  { en: 'may', bn: 'মে' },
  { en: 'june', bn: 'জুন', aliases: ['jun'] },
  { en: 'july', bn: 'জুলাই', aliases: ['jul'] },
  { en: 'august', bn: 'আগস্ট', aliases: ['aug'] },
  { en: 'september', bn: 'সেপ্টেম্বর', aliases: ['sep', 'sept'] },
  { en: 'october', bn: 'অক্টোবর', aliases: ['oct'] },
  { en: 'november', bn: 'নভেম্বর', aliases: ['nov'] },
  { en: 'december', bn: 'ডিসেম্বর', aliases: ['dec'] },
];

/**
 * Curated bilingual EN <-> BN <-> Banglish taxonomy & cultural vocabulary dictionary
 * Ensures every book/magazine/topic gets natural bilingual search tags automatically.
 */
const BILINGUAL_TOPIC_MAP: Array<{ keys: string[]; en: string; bn: string }> = [
  { keys: ['bigganchinta', 'biggan chinta', 'বিজ্ঞানচিন্তা', 'bijnanchinta'], en: 'Bigganchinta Magazine', bn: 'বিজ্ঞানচিন্তা' },
  { keys: ['kishor alo', 'kishore alo', 'কিশোর আলো'], en: 'Kishor Alo', bn: 'কিশোর আলো' },
  { keys: ['science', 'scientific', 'biggan', 'bijnan', 'বিজ্ঞান'], en: 'Science', bn: 'বিজ্ঞান' },
  { keys: ['fiction', 'story', 'stories', 'golpo', 'গল্প', 'কথাসাহিত্য'], en: 'Fiction', bn: 'কথাসাহিত্য' },
  { keys: ['novel', 'uponyas', 'uponnash', 'উপন্যাস'], en: 'Novel', bn: 'উপন্যাস' },
  { keys: ['poetry', 'poem', 'kobita', 'কবিতা'], en: 'Poetry', bn: 'কবিতা' },
  { keys: ['history', 'itihas', 'ইতিহাস', 'মুক্তিযুদ্ধ', 'liberation war'], en: 'History', bn: 'ইতিহাস' },
  { keys: ['philosophy', 'dorshon', 'দর্শন'], en: 'Philosophy', bn: 'দর্শন' },
  { keys: ['biography', 'jiboni', 'জীবনী', 'আত্মজীবনী'], en: 'Biography', bn: 'জীবনী' },
  { keys: ['religion', 'islamic', 'islam', 'quran', 'hadith', 'ইসলামিক', 'ইসলাম'], en: 'Islamic Books', bn: 'ইসলামিক বই' },
  { keys: ['programming', 'coding', 'computer', 'software', 'python', 'javascript', 'প্রোগ্রামিং', 'কম্পিউটার'], en: 'Programming', bn: 'প্রোগ্রামিং' },
  { keys: ['math', 'mathematics', 'gonit', 'গণিত', 'অঙ্ক'], en: 'Mathematics', bn: 'গণিত' },
  { keys: ['physics', 'podartho', 'পদার্থবিজ্ঞান'], en: 'Physics', bn: 'পদার্থবিজ্ঞান' },
  { keys: ['chemistry', 'rosayon', 'রসায়ন'], en: 'Chemistry', bn: 'রসায়ন' },
  { keys: ['biology', 'jibbiggan', 'জীববিজ্ঞান'], en: 'Biology', bn: 'জীববিজ্ঞান' },
  { keys: ['astronomy', 'space', 'মহাকাশ', 'জ্যোতির্বিজ্ঞান'], en: 'Astronomy', bn: 'মহাকাশ বিজ্ঞান' },
  { keys: ['technology', 'tech', 'ai', 'প্রযুক্তি'], en: 'Technology', bn: 'প্রযুক্তি' },
  { keys: ['academic', 'textbook', 'guide', 'bcs', 'ssc', 'hsc', 'admission', 'পাঠ্যবই', 'বিসিএস', 'ভর্তি'], en: 'Academic Study', bn: 'শিক্ষা ও পাঠ্যবই' },
  { keys: ['self-help', 'motivation', 'productivity', 'আত্মউন্নয়ন'], en: 'Self Improvement', bn: 'আত্মউন্নয়ন' },
  { keys: ['children', 'kids', 'shishu', 'শিশু', 'কিশোর', 'ছড়া'], en: 'Children Literature', bn: 'শিশু-কিশোর সাহিত্য' },
  { keys: ['thriller', 'mystery', 'detective', 'গোয়েন্দা', 'থ্রিলার', 'রহস্য'], en: 'Mystery Thriller', bn: 'রহস্য ও গোয়েন্দা' },
  { keys: ['magazine', 'periodical', 'পত্রিকা', 'ম্যাগাজিন', 'সংখ্যা'], en: 'Magazine', bn: 'ম্যাগাজিন' },
  { keys: ['translation', 'translated', 'onubad', 'অনুবাদ'], en: 'Translated Book', bn: 'অনুবাদ বই' },
  { keys: ['essay', 'probondho', 'প্রবন্ধ'], en: 'Essays', bn: 'প্রবন্ধ' },
  { keys: ['drama', 'natok', 'নাটক'], en: 'Drama', bn: 'নাটক' },
  { keys: ['travel', 'bhromon', 'ভ্রমণ'], en: 'Travelogue', bn: 'ভ্রমণকাহিনী' },
  { keys: ['classic', 'somogro', 'rachanabali', 'সমগ্র', 'রচনাবলী'], en: 'Classic Collection', bn: 'রচনাবলী ও সমগ্র' },
  { keys: ['bangla', 'bengali', 'বাংলা'], en: 'Bangla Book', bn: 'বাংলা বই' },
  { keys: ['english', 'ইংরেজি'], en: 'English Book', bn: 'ইংরেজি বই' },
];

const STOPWORDS = new Set([
  'the', 'and', 'for', 'with', 'from', 'that', 'this', 'your', 'about', 'book', 'books',
  'pdf', 'ebook', 'ebooks', 'read', 'download', 'free', 'online', 'boooqd', 'com', 'volume',
  'vol', 'part', 'edition', 'by', 'in', 'of', 'on', 'to', 'at', 'or', 'an', 'a', 'is', 'are',
  'বই', 'পিডিএফ', 'পড়ুন', 'পড়ুন', 'ডাউনলোড', 'অনলাইন', 'ফ্রি', 'এবং', 'ও', 'থেকে', 'জন্য',
  'একটি', 'এই', 'তার', 'করা', 'হয়', 'হয়েছে', 'সকল', 'নিয়ে',
]);

/**
 * Clean URL slug generator matching Unicode letters/marks + ASCII digits safely.
 * Example: "Bigganchinta April 23" -> "bigganchinta-april-23"
 */
export function slugifySegment(raw: string | null | undefined, maxLen = 72): string {
  if (!raw) return '';
  return String(raw)
    .normalize('NFKC')
    .trim()
    .toLowerCase()
    .replace(/['’"`.,:;!?()[\]{}]+/g, '')
    .replace(/[^\p{L}\p{M}\p{N}]+/gu, '-')
    .replace(/^-+|-+$/g, '')
    .slice(0, maxLen)
    .replace(/-+$/g, '');
}

/**
 * Phonetic Bengali-to-Latin transliterator so Bengali titles resolve smoothly
 * even if searched or linked using Romanized/Banglish tokens.
 */
export function transliterateBnToLatin(raw: string | null | undefined): string {
  if (!raw) return '';
  const map: Record<string, string> = {
    'অ': 'o', 'আ': 'a', 'ই': 'i', 'ঈ': 'i', 'উ': 'u', 'ঊ': 'u', 'ঋ': 'ri',
    'এ': 'e', 'ঐ': 'oi', 'ও': 'o', 'ঔ': 'ou',
    'ক': 'k', 'খ': 'kh', 'গ': 'g', 'ঘ': 'gh', 'ঙ': 'ng',
    'চ': 'ch', 'ছ': 'chh', 'জ': 'j', 'ঝ': 'jh', 'ঞ': 'n',
    'ট': 't', 'ঠ': 'th', 'ড': 'd', 'ঢ': 'dh', 'ণ': 'n',
    'ত': 't', 'থ': 'th', 'দ': 'd', 'ধ': 'dh', 'ন': 'n',
    'প': 'p', 'ফ': 'f', 'ব': 'b', 'ভ': 'bh', 'ম': 'm',
    'য': 'j', 'র': 'r', 'ল': 'l', 'শ': 'sh', 'ষ': 'sh', 'স': 's', 'হ': 'h',
    'ড়': 'r', 'ঢ়': 'rh', 'য়': 'y', 'ৎ': 't', 'ং': 'ng', 'ঃ': 'h', 'ঁ': 'n',
    'া': 'a', 'ি': 'i', 'ী': 'i', 'ু': 'u', 'ূ': 'u', 'ৃ': 'ri',
    'ে': 'e', 'ৈ': 'oi', 'ো': 'o', 'ৌ': 'ou', '্': '',
    '০': '0', '১': '1', '২': '2', '৩': '3', '৪': '4',
    '৫': '5', '৬': '6', '৭': '7', '৮': '8', '৯': '9',
  };
  // Handle decomposed nukta pairs & phala conjuncts (ya-phala ্য, ra-phala ্র)
  const prepared = String(raw)
    .normalize('NFKC')
    .replace(/\u09AF\u09BC/g, 'y')
    .replace(/\u09A1\u09BC/g, 'r')
    .replace(/\u09A2\u09BC/g, 'rh')
    .replace(/\u09CD\u09AF/g, 'y')
    .replace(/\u09CD\u09B0/g, 'r')
    .replace(/\u09BC/g, '');
  let out = '';
  for (const ch of prepared) {
    if (map[ch] !== undefined) out += map[ch];
    else out += ch;
  }
  return out;
}

export function buildCleanBookSlug(book: {
  id?: string | null;
  slug?: string | null;
  title?: string | null;
}): string {
  const explicit = book.slug ? slugifySegment(book.slug) : '';
  if (explicit) return explicit;
  const fromTitle = book.title ? slugifySegment(book.title) : '';
  if (fromTitle) return fromTitle;
  return String(book.id || 'book').trim();
}

export function containsBengali(str: string | null | undefined): boolean {
  return Boolean(str && BENGALI_CHAR_RE.test(str));
}

export function detectGeoSeoContext(input: GeoSeoContextInput = {}): GeoSeoProfile {
  const qLang = (input.queryLang || '').trim().toLowerCase();
  const countryRaw = (input.countryHeader || '').trim().toUpperCase();
  const acceptRaw = (input.acceptLanguage || '').trim().toLowerCase();
  const bookLang = (input.bookLanguage || '').trim().toLowerCase();
  const combinedText = (input.textHints || []).filter(Boolean).join(' ');
  const hasBengaliText = containsBengali(combinedText);

  let chosenCountry = countryRaw && COUNTRY_PROFILES[countryRaw] ? countryRaw : '';

  if (!chosenCountry) {
    if (qLang === 'bn' || qLang === 'bn-bd' || input.uiLang === 'bn') chosenCountry = 'BD';
    else if (qLang === 'bn-in' || acceptRaw.includes('bn-in')) chosenCountry = 'IN';
    else if (acceptRaw.includes('bn-bd') || acceptRaw.startsWith('bn')) chosenCountry = 'BD';
    else if (acceptRaw.includes('en-bd')) chosenCountry = 'BD';
    else if (acceptRaw.includes('en-in') || acceptRaw.includes('hi-in')) chosenCountry = 'IN';
    else if (acceptRaw.includes('en-gb')) chosenCountry = 'GB';
    else if (acceptRaw.includes('en-ca') || acceptRaw.includes('fr-ca')) chosenCountry = 'CA';
    else if (acceptRaw.includes('en-au')) chosenCountry = 'AU';
    else if (acceptRaw.includes('ar-sa')) chosenCountry = 'SA';
    else if (acceptRaw.includes('ar-ae')) chosenCountry = 'AE';
    else if (acceptRaw.includes('de')) chosenCountry = 'DE';
    else if (acceptRaw.includes('fr')) chosenCountry = 'FR';
    else if (acceptRaw.includes('es')) chosenCountry = 'ES';
    else if (acceptRaw.includes('id')) chosenCountry = 'ID';
    else if (acceptRaw.includes('ja')) chosenCountry = 'JP';
    else if (bookLang === 'bn' || hasBengaliText) chosenCountry = 'BD';
    else chosenCountry = 'GLOBAL';
  }

  const base = COUNTRY_PROFILES[chosenCountry] || COUNTRY_PROFILES.GLOBAL;

  // Fine-tune locale if query param or user preference strongly asks for en/bn while geo stays intact
  let primaryLocale = base.primaryLocale;
  let ogLocale = base.ogLocale;
  if (qLang === 'bn') {
    primaryLocale = base.countryCode === 'IN' ? 'bn-IN' : 'bn-BD';
    ogLocale = base.countryCode === 'IN' ? 'bn_IN' : 'bn_BD';
  } else if (qLang === 'en') {
    primaryLocale = base.countryCode === 'BD' ? 'en-BD' : base.countryCode === 'GB' ? 'en-GB' : 'en-US';
    ogLocale = primaryLocale.replace('-', '_');
  } else if (bookLang === 'bn' || hasBengaliText) {
    const acceptsBn = acceptRaw.includes('bn');
    const explicitNonBnGeo = Boolean(
      (countryRaw && countryRaw !== 'BD' && countryRaw !== 'IN' && !acceptsBn) ||
        (!acceptsBn && acceptRaw.startsWith('en'))
    );
    if (base.countryCode === 'GLOBAL' && !explicitNonBnGeo) {
      primaryLocale = 'bn-BD';
      ogLocale = 'bn_BD';
    } else if (!explicitNonBnGeo && acceptsBn) {
      primaryLocale = base.countryCode === 'IN' ? 'bn-IN' : 'bn-BD';
      ogLocale = base.countryCode === 'IN' ? 'bn_IN' : 'bn_BD';
    }
  }

  const alternates = Array.from(
    new Set([
      ...base.ogLocaleAlternates,
      'bn_BD',
      'en_US',
      'en_BD',
      'bn_IN',
    ].filter((loc) => loc !== ogLocale))
  );

  return {
    ...base,
    primaryLocale,
    ogLocale,
    ogLocaleAlternates: alternates,
  };
}

export interface AutoTagInput {
  title?: string | null;
  author?: string | null;
  category?: string | null;
  description?: string | null;
  language?: string | null;
  publishedYear?: number | null;
  editionLabel?: string | null;
  existingTags?: string[] | null;
  geo?: GeoSeoProfile;
}

export interface GeneratedSeoTags {
  /** Concise, clean human-readable tags for UI chips & UploadScreen form suggestions (max 8) */
  uiSuggestions: string[];
  /** Rich bilingual + geo-aware crawler keywords for <meta name="keywords"> & JSON-LD */
  crawlerKeywords: string[];
  /** OpenGraph book:tag values */
  bookTags: string[];
  /** Geo & linguistic identity descriptors */
  geoTags: string[];
}

function normalizeTokenForDedup(val: string): string {
  return val
    .trim()
    .toLowerCase()
    .replace(/^#+/, '')
    .replace(/\s+/g, ' ');
}

function pushUnique(target: string[], seen: Set<string>, val: string | null | undefined, maxLen = 48): void {
  if (!val) return;
  const clean = String(val).replace(/\s+/g, ' ').replace(/^#+/, '').trim();
  if (!clean || clean.length < 2 || clean.length > maxLen) return;
  const key = normalizeTokenForDedup(clean);
  if (!key || STOPWORDS.has(key) || seen.has(key)) return;
  seen.add(key);
  target.push(clean);
}

/**
 * Generates natural, bilingual (EN + BN + transliterated) & geo-localized tags
 * from any book or hub metadata without external AI latency.
 */
export function generateNaturalSeoTags(input: AutoTagInput): GeneratedSeoTags {
  const geo = input.geo || detectGeoSeoContext({
    bookLanguage: input.language,
    textHints: [input.title, input.author, input.category, input.description],
  });

  const title = (input.title || '').trim();
  const author = (input.author || '').trim();
  const category = (input.category || '').trim();
  const description = (input.description || '').trim();
  const lang = (input.language || '').trim().toLowerCase();

  const fullTextLower = `${title} ${author} ${category} ${description}`
    .replace(/[০-৯]/g, (d) => BENGALI_DIGITS[d] || d)
    .toLowerCase();

  const uiTags: string[] = [];
  const uiSeen = new Set<string>();

  const crawlerTags: string[] = [];
  const crawlerSeen = new Set<string>();

  // 1. Always respect user-authored tags first
  if (Array.isArray(input.existingTags)) {
    for (const tg of input.existingTags) {
      pushUnique(uiTags, uiSeen, tg, 32);
      pushUnique(crawlerTags, crawlerSeen, tg, 48);
    }
  }

  // 2. Category / Topic (plus bilingual synonym match)
  if (category) {
    pushUnique(uiTags, uiSeen, category, 32);
    pushUnique(crawlerTags, crawlerSeen, category, 48);
  }

  // 3. Bilingual subject / cultural lexicon matching across title, category, description
  for (const entry of BILINGUAL_TOPIC_MAP) {
    if (entry.keys.some((k) => fullTextLower.includes(k))) {
      pushUnique(uiTags, uiSeen, entry.en, 32);
      pushUnique(uiTags, uiSeen, entry.bn, 32);
      pushUnique(crawlerTags, crawlerSeen, entry.en, 48);
      pushUnique(crawlerTags, crawlerSeen, entry.bn, 48);
    }
  }

  // 4. Month & year awareness (great for magazines & periodicals like "Bigganchinta April 23")
  for (const m of BENGALI_MONTHS_EN) {
    const matched =
      fullTextLower.includes(m.en) ||
      fullTextLower.includes(m.bn) ||
      (m.aliases ? m.aliases.some((a) => new RegExp(`\\b${a}\\b`, 'i').test(fullTextLower)) : false);
    if (matched) {
      const capEn = m.en.charAt(0).toUpperCase() + m.en.slice(1);
      pushUnique(crawlerTags, crawlerSeen, capEn, 32);
      pushUnique(crawlerTags, crawlerSeen, m.bn, 32);
      if (title) {
        pushUnique(crawlerTags, crawlerSeen, `${capEn} ${m.bn}`, 40);
      }
    }
  }

  if (input.publishedYear && input.publishedYear >= 1000) {
    pushUnique(uiTags, uiSeen, String(input.publishedYear), 12);
    pushUnique(crawlerTags, crawlerSeen, `${title} ${input.publishedYear} PDF`, 64);
  }

  if (input.editionLabel) {
    pushUnique(uiTags, uiSeen, input.editionLabel, 32);
    pushUnique(crawlerTags, crawlerSeen, input.editionLabel, 48);
  }

  // 5. Author + Author PDF discovery phrases
  if (author && !/unknown|অজানা/i.test(author)) {
    pushUnique(uiTags, uiSeen, author, 32);
    pushUnique(crawlerTags, crawlerSeen, author, 48);
    pushUnique(crawlerTags, crawlerSeen, `${author} PDF`, 56);
    pushUnique(crawlerTags, crawlerSeen, `${author} বই`, 56);
    if (containsBengali(author)) {
      const latinAuthor = slugifySegment(transliterateBnToLatin(author), 40).replace(/-/g, ' ');
      if (latinAuthor.length >= 3) {
        pushUnique(crawlerTags, crawlerSeen, latinAuthor, 48);
      }
    }
  }

  // 6. Title clean tokens + bilingual search queries
  if (title) {
    pushUnique(crawlerTags, crawlerSeen, `${title} PDF`, 64);
    pushUnique(crawlerTags, crawlerSeen, `${title} book`, 72);
    pushUnique(crawlerTags, crawlerSeen, `${title} বই`, 72);
    pushUnique(crawlerTags, crawlerSeen, `Read ${title} online`, 72);

    const words = title
      .normalize('NFKC')
      .split(/[\s\-_:,;!?()[\]{}"'’“”]+/)
      .map((w) => w.trim())
      .filter((w) => w.length >= 3 && !STOPWORDS.has(w.toLowerCase()));

    for (const w of words.slice(0, 6)) {
      if (/^\d+$/.test(w)) continue;
      pushUnique(uiTags, uiSeen, w, 28);
      pushUnique(crawlerTags, crawlerSeen, w, 40);
    }

    if (containsBengali(title)) {
      const roman = slugifySegment(transliterateBnToLatin(title), 48).replace(/-/g, ' ');
      if (roman.length >= 4) {
        pushUnique(crawlerTags, crawlerSeen, `${roman} book`, 60);
      }
    }
  }

  // 7. Language alignment
  if (lang === 'bn' || containsBengali(title) || geo.uiLang === 'bn') {
    pushUnique(uiTags, uiSeen, 'বাংলা বই', 32);
    pushUnique(uiTags, uiSeen, 'PDF', 16);
    pushUnique(crawlerTags, crawlerSeen, 'Bangla book', 48);
    pushUnique(crawlerTags, crawlerSeen, 'বাংলা বই', 48);
  } else {
    pushUnique(uiTags, uiSeen, 'Ebook', 24);
    pushUnique(crawlerTags, crawlerSeen, 'Digital book', 48);
  }

  const geoTags: string[] = [];
  const geoSeen = new Set<string>();
  pushUnique(geoTags, geoSeen, geo.countryNameEn, 40);
  if (geo.countryNameLocal !== geo.countryNameEn) {
    pushUnique(geoTags, geoSeen, geo.countryNameLocal, 40);
  }
  pushUnique(geoTags, geoSeen, geo.regionTag, 32);
  for (const lk of geo.localKeywords) {
    pushUnique(geoTags, geoSeen, lk, 56);
    pushUnique(crawlerTags, crawlerSeen, lk, 56);
  }

  return {
    uiSuggestions: uiTags.slice(0, 8),
    crawlerKeywords: crawlerTags.slice(0, 22),
    bookTags: crawlerTags.slice(0, 10),
    geoTags,
  };
}

export interface HreflangEntry {
  hreflang: string;
  href: string;
}

export interface DynamicSeoBundle {
  htmlLang: string;
  title: string;
  description: string;
  keywords: string;
  canonicalUrl: string;
  ogType: 'website' | 'book' | 'profile';
  ogLocale: string;
  ogLocaleAlternates: string[];
  bookTags: string[];
  image: string;
  robots: string;
  geoRegion: string;
  geoPlacename: string;
  contentLanguage: string;
  hreflangs: HreflangEntry[];
  jsonLd?: Record<string, unknown>;
  noscriptHtml?: string;
}

export function buildHreflangsForCanonical(canonicalUrl: string): HreflangEntry[] {
  let clean = canonicalUrl;
  try {
    const u = new URL(canonicalUrl);
    u.searchParams.delete('hl');
    clean = u.toString();
  } catch {
    clean = canonicalUrl;
  }
  const sep = clean.includes('?') ? '&' : '?';
  return [
    { hreflang: 'x-default', href: clean },
    { hreflang: 'en', href: clean },
    { hreflang: 'bn', href: `${clean}${sep}hl=bn` },
    { hreflang: 'bn-BD', href: `${clean}${sep}hl=bn` },
    { hreflang: 'bn-IN', href: `${clean}${sep}hl=bn` },
    { hreflang: 'en-BD', href: `${clean}${sep}hl=en` },
    { hreflang: 'en-US', href: `${clean}${sep}hl=en` },
  ];
}

export interface BookSeoInput {
  id: string;
  slug?: string | null;
  title: string;
  author?: string | null;
  description?: string | null;
  category?: string | null;
  language?: string | null;
  coverUrl?: string | null;
  pages?: number | null;
  publishedYear?: number | null;
  editionLabel?: string | null;
  tags?: string[] | null;
  ratingAvg?: number | null;
  ratingCount?: number | null;
  isPrivate?: boolean | null;
}

function escapeText(str: string): string {
  return String(str).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
}

function escapeAttr(str: string): string {
  return escapeText(str).replace(/"/g, '&quot;');
}

/**
 * Generates complete crawler-ready, bilingual, geo-aware SEO metadata for a book or reader route.
 */
export function buildBookSeoBundle(
  book: BookSeoInput,
  opts: {
    origin: string;
    mode?: 'book' | 'read';
    imageUrl: string;
    geo?: GeoSeoProfile;
  }
): DynamicSeoBundle {
  const origin = opts.origin.replace(/\/+$/, '');
  const mode = opts.mode || 'book';
  const geo =
    opts.geo ||
    detectGeoSeoContext({
      bookLanguage: book.language,
      textHints: [book.title, book.author, book.category, book.description],
    });

  const cleanSlug = buildCleanBookSlug(book);
  const canonicalUrl = `${origin}/book/${encodeURIComponent(cleanSlug)}`;
  const generated = generateNaturalSeoTags({
    title: book.title,
    author: book.author,
    category: book.category,
    description: book.description,
    language: book.language,
    publishedYear: book.publishedYear,
    editionLabel: book.editionLabel,
    existingTags: book.tags,
    geo,
  });

  const seoTitle =
    mode === 'read'
      ? `Read ${book.title}${book.author ? ` — ${book.author}` : ''} | ${SITE_BRAND}`
      : `${book.title}${book.author ? ` — ${book.author}` : ''}${book.category ? ` · ${book.category}` : ''} | ${SITE_BRAND}`;

  const rawDesc = (book.description || '').replace(/\s+/g, ' ').trim();
  const baseLead = rawDesc
    ? rawDesc
    : `${[book.title, book.author, book.category].filter(Boolean).join(' · ')}. ${geo.ctaReadDownload}.`;
  const seoDesc = baseLead.slice(0, 160);

  const inLanguages = Array.from(
    new Set([book.language || 'en', geo.primaryLocale, 'en', 'bn'].filter(Boolean))
  );

  const bookNode: Record<string, unknown> = {
    '@type': 'Book',
    '@id': canonicalUrl,
    name: book.title,
    url: canonicalUrl,
    image: opts.imageUrl,
    description: rawDesc ? rawDesc.slice(0, 320) : seoDesc,
    bookFormat: 'https://schema.org/EBook',
    isAccessibleForFree: true,
    inLanguage: inLanguages,
    keywords: generated.crawlerKeywords.join(', '),
    ...(book.author
      ? {
          author: {
            '@type': 'Person',
            name: book.author,
            url: `${origin}/author/${encodeURIComponent(book.author)}`,
          },
        }
      : {}),
    ...(book.category ? { genre: book.category } : {}),
    ...(book.pages && book.pages > 0 ? { numberOfPages: book.pages } : {}),
    ...(book.publishedYear ? { datePublished: String(book.publishedYear) } : {}),
    ...(book.editionLabel ? { bookEdition: book.editionLabel } : {}),
    ...(book.ratingCount && book.ratingCount > 0 && book.ratingAvg
      ? {
          aggregateRating: {
            '@type': 'AggregateRating',
            ratingValue: Number(book.ratingAvg).toFixed(1),
            ratingCount: book.ratingCount,
            bestRating: '5',
            worstRating: '1',
          },
        }
      : {}),
    potentialAction: {
      '@type': 'ReadAction',
      target: `${origin}/read/${encodeURIComponent(cleanSlug)}`,
    },
  };

  const breadcrumbs = {
    '@type': 'BreadcrumbList',
    itemListElement: [
      { '@type': 'ListItem', position: 1, name: 'Home', item: `${origin}/` },
      { '@type': 'ListItem', position: 2, name: 'Browse', item: `${origin}/browse` },
      { '@type': 'ListItem', position: 3, name: book.title, item: canonicalUrl },
    ],
  };

  const tagLinks = generated.uiSuggestions
    .map(
      (tg) =>
        `<a href="/browse?tag=${encodeURIComponent(tg.toLowerCase().replace(/\s+/g, '-'))}">#${escapeText(tg)}</a>`
    )
    .join(' · ');

  const noscriptHtml =
    `<main style="max-width:720px;margin:2rem auto;padding:1.5rem;font-family:sans-serif;line-height:1.6;">` +
    `<h1>${escapeText(book.title)}</h1>` +
    (book.author
      ? `<p><strong>Author:</strong> <a href="/author/${escapeAttr(book.author)}">${escapeText(book.author)}</a></p>`
      : '') +
    (book.category
      ? `<p><strong>Category:</strong> <a href="/browse?cat=${escapeAttr(book.category)}">${escapeText(book.category)}</a></p>`
      : '') +
    `<p>${escapeText(seoDesc)}</p>` +
    (tagLinks ? `<p><strong>Tags:</strong> ${tagLinks}</p>` : '') +
    `<p><a href="${escapeAttr(`/read/${encodeURIComponent(cleanSlug)}`)}">Read Online</a> · <a href="/browse">Browse books on ${SITE_BRAND}</a></p>` +
    `</main>`;

  const robots =
    book.isPrivate
      ? 'noindex, nofollow'
      : mode === 'read'
        ? 'noindex, follow'
        : 'index, follow, max-image-preview:large, max-snippet:-1';

  return {
    htmlLang: geo.primaryLocale,
    title: seoTitle,
    description: seoDesc,
    keywords: generated.crawlerKeywords.join(', '),
    canonicalUrl,
    ogType: 'book',
    ogLocale: geo.ogLocale,
    ogLocaleAlternates: geo.ogLocaleAlternates,
    bookTags: generated.bookTags,
    image: opts.imageUrl,
    robots,
    geoRegion: geo.geoRegionMeta,
    geoPlacename: geo.geoPlacenameMeta,
    contentLanguage: 'en, bn',
    hreflangs: buildHreflangsForCanonical(canonicalUrl),
    jsonLd: {
      '@context': 'https://schema.org',
      '@graph': [bookNode, breadcrumbs],
    },
    noscriptHtml,
  };
}

export function buildHubSeoBundle(opts: {
  origin: string;
  canonicalPath: string;
  title: string;
  description: string;
  imageUrl: string;
  ogType?: 'website' | 'profile';
  robots?: string;
  entityTitle?: string | null;
  entityAuthor?: string | null;
  entityCategory?: string | null;
  geo?: GeoSeoProfile;
  jsonLd?: Record<string, unknown>;
  noscriptHtml?: string;
}): DynamicSeoBundle {
  const origin = opts.origin.replace(/\/+$/, '');
  const cleanPath = opts.canonicalPath.startsWith('/') ? opts.canonicalPath : `/${opts.canonicalPath}`;
  const canonicalUrl = `${origin}${cleanPath === '/' ? '/' : cleanPath}`;
  const geo = opts.geo || detectGeoSeoContext();

  const generated = generateNaturalSeoTags({
    title: opts.entityTitle || opts.title,
    author: opts.entityAuthor,
    category: opts.entityCategory,
    description: opts.description,
    geo,
  });

  return {
    htmlLang: geo.primaryLocale,
    title: opts.title,
    description: opts.description.replace(/\s+/g, ' ').trim().slice(0, 160),
    keywords: generated.crawlerKeywords.join(', '),
    canonicalUrl,
    ogType: opts.ogType || 'website',
    ogLocale: geo.ogLocale,
    ogLocaleAlternates: geo.ogLocaleAlternates,
    bookTags: [],
    image: opts.imageUrl,
    robots: opts.robots || 'index, follow, max-image-preview:large, max-snippet:-1',
    geoRegion: geo.geoRegionMeta,
    geoPlacename: geo.geoPlacenameMeta,
    contentLanguage: 'en, bn',
    hreflangs: buildHreflangsForCanonical(canonicalUrl),
    jsonLd: opts.jsonLd,
    noscriptHtml: opts.noscriptHtml,
  };
}

function safeJsonLdSerialize(data: unknown): string {
  return JSON.stringify(data).replace(/</g, '\\u003c');
}

/**
 * Applies a DynamicSeoBundle into index.html cleanly for Cloudflare Edge / Express SSR.
 * Replaces existing title, meta description, keywords, geo tags, hreflang alternates,
 * OpenGraph, book:tag metas, Twitter Cards, JSON-LD, and <noscript> content without duplicates.
 */
export function applySeoBundleToHtml(html: string, seo: DynamicSeoBundle): string {
  let out = html
    .replace(/<html\s+lang="[^"]*"/i, `<html lang="${escapeAttr(seo.htmlLang)}"`)
    .replace(/<title>[^<]*<\/title>/i, `<title>${escapeText(seo.title)}</title>`)
    .replace(
      /<meta\s+name="description"\s+content="[^"]*"\s*\/?>/i,
      `<meta name="description" content="${escapeAttr(seo.description)}" />`
    )
    .replace(
      /<meta\s+name="robots"\s+content="[^"]*"\s*\/?>/i,
      `<meta name="robots" content="${escapeAttr(seo.robots)}" />`
    )
    .replace(
      /<meta\s+property="og:type"\s+content="[^"]*"\s*\/?>/i,
      `<meta property="og:type" content="${escapeAttr(seo.ogType)}" />`
    )
    .replace(
      /<meta\s+property="og:locale"\s+content="[^"]*"\s*\/?>/i,
      `<meta property="og:locale" content="${escapeAttr(seo.ogLocale)}" />`
    )
    .replace(
      /<meta\s+property="og:title"\s+content="[^"]*"\s*\/?>/i,
      `<meta property="og:title" content="${escapeAttr(seo.title)}" />`
    )
    .replace(
      /<meta\s+property="og:description"\s+content="[^"]*"\s*\/?>/i,
      `<meta property="og:description" content="${escapeAttr(seo.description)}" />`
    )
    .replace(
      /<meta\s+property="og:url"\s+content="[^"]*"\s*\/?>/i,
      `<meta property="og:url" content="${escapeAttr(seo.canonicalUrl)}" />`
    )
    .replace(
      /<meta\s+property="og:image"\s+content="[^"]*"\s*\/?>/i,
      `<meta property="og:image" content="${escapeAttr(seo.image)}" />`
    )
    .replace(
      /<meta\s+property="og:image:alt"\s+content="[^"]*"\s*\/?>/i,
      `<meta property="og:image:alt" content="${escapeAttr(seo.title)}" />`
    )
    .replace(
      /<meta\s+name="twitter:card"\s+content="[^"]*"\s*\/?>/i,
      `<meta name="twitter:card" content="summary_large_image" />`
    )
    .replace(
      /<meta\s+name="twitter:title"\s+content="[^"]*"\s*\/?>/i,
      `<meta name="twitter:title" content="${escapeAttr(seo.title)}" />`
    )
    .replace(
      /<meta\s+name="twitter:description"\s+content="[^"]*"\s*\/?>/i,
      `<meta name="twitter:description" content="${escapeAttr(seo.description)}" />`
    )
    .replace(
      /<meta\s+name="twitter:image"\s+content="[^"]*"\s*\/?>/i,
      `<meta name="twitter:image" content="${escapeAttr(seo.image)}" />`
    )
    .replace(
      /<meta\s+name="twitter:image:alt"\s+content="[^"]*"\s*\/?>/i,
      `<meta name="twitter:image:alt" content="${escapeAttr(seo.title)}" />`
    );

  // Strip default 1200x630 OG image dimensions if a custom book/entity cover image is active
  if (!seo.image.endsWith('/og-image.png')) {
    out = out
      .replace(/\s*<meta\s+property="og:image:(?:width|height|type)"\s+content="[^"]*"\s*\/?>/gi, '');
  }

  // Keywords meta
  if (/<meta\s+name="keywords"/i.test(out)) {
    out = out.replace(
      /<meta\s+name="keywords"\s+content="[^"]*"\s*\/?>/i,
      `<meta name="keywords" content="${escapeAttr(seo.keywords)}" />`
    );
  } else {
    out = out.replace(
      '</head>',
      `  <meta name="keywords" content="${escapeAttr(seo.keywords)}" />\n  </head>`
    );
  }

  // Canonical link
  if (/<link\s+rel="canonical"/i.test(out)) {
    out = out.replace(
      /<link\s+rel="canonical"\s+href="[^"]*"\s*\/?>/i,
      `<link rel="canonical" href="${escapeAttr(seo.canonicalUrl)}" />`
    );
  } else {
    out = out.replace(
      '</head>',
      `  <link rel="canonical" href="${escapeAttr(seo.canonicalUrl)}" />\n  </head>`
    );
  }

  // Replace stale alternate hreflang, og:locale:alternate, geo.*, content-language, book:tag, and previous route JSON-LD
  out = out
    .replace(/\s*<link\s+rel="alternate"\s+hreflang="[^"]*"\s+href="[^"]*"\s*\/?>/gi, '')
    .replace(/\s*<meta\s+property="og:locale:alternate"\s+content="[^"]*"\s*\/?>/gi, '')
    .replace(/\s*<meta\s+property="book:tag"\s+content="[^"]*"\s*\/?>/gi, '')
    .replace(/\s*<meta\s+name="geo\.(?:region|placename)"\s+content="[^"]*"\s*\/?>/gi, '')
    .replace(/\s*<meta\s+http-equiv="content-language"\s+content="[^"]*"\s*\/?>/gi, '')
    .replace(/\s*<script\s+type="application\/ld\+json"\s+id="boooqd-route-jsonld">[\s\S]*?<\/script>/gi, '');

  const dynamicHeadTags: string[] = [
    `<meta http-equiv="content-language" content="${escapeAttr(seo.contentLanguage)}" />`,
    `<meta name="geo.region" content="${escapeAttr(seo.geoRegion)}" />`,
    `<meta name="geo.placename" content="${escapeAttr(seo.geoPlacename)}" />`,
    ...seo.hreflangs.map(
      (h) => `<link rel="alternate" hreflang="${escapeAttr(h.hreflang)}" href="${escapeAttr(h.href)}" />`
    ),
    ...seo.ogLocaleAlternates.map(
      (loc) => `<meta property="og:locale:alternate" content="${escapeAttr(loc)}" />`
    ),
    ...seo.bookTags.map(
      (tag) => `<meta property="book:tag" content="${escapeAttr(tag)}" />`
    ),
  ];

  if (seo.jsonLd) {
    dynamicHeadTags.push(
      `<script type="application/ld+json" id="boooqd-route-jsonld">${safeJsonLdSerialize(seo.jsonLd)}</script>`
    );
  }

  out = out.replace('</head>', `  ${dynamicHeadTags.join('\n  ')}\n  </head>`);

  if (seo.noscriptHtml) {
    out = out.replace(
      /<noscript>\s*<main[\s\S]*?<\/main>\s*<\/noscript>/i,
      `<noscript>${seo.noscriptHtml}</noscript>`
    );
  }

  return out;
}

