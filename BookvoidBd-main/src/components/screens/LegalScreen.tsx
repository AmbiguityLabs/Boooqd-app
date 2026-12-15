import React from 'react';
import { ArrowLeft } from 'lucide-react';
import { useI18n } from '../../context/I18nContext';

export type LegalDocKind = 'privacy' | 'dmca' | 'terms';

interface LegalScreenProps {
  doc: LegalDocKind;
  onNavigateDoc: (doc: LegalDocKind) => void;
  onBackHome: () => void;
}

interface LegalSection {
  heading: string;
  paragraphs: string[];
  bullets?: string[];
}

interface LegalDocumentContent {
  title: string;
  updated: string;
  intro: string;
  sections: LegalSection[];
}

const LEGAL_CONTENT: Record<'en' | 'bn', Record<LegalDocKind, LegalDocumentContent>> = {
  en: {
    privacy: {
      title: 'Privacy Policy',
      updated: 'Effective Date: December 2026',
      intro:
        'boooqd ("we", "our", or "the platform") respects your privacy. This Privacy Policy explains what information is collected when you visit or use boooqd.com, how it is used, and the choices you have.',
      sections: [
        {
          heading: '1. Information We Collect',
          paragraphs: [
            'You can browse and read public books without creating an account. When you sign in using Google or interact with library features, we process only the information needed to provide the service:',
          ],
          bullets: [
            'Account Profile: Name, email address, and profile image provided through Google Sign-In, plus any optional display name, bio, or avatar you update.',
            'Reading & Library Activity: Bookmarks, reading progress, page marks, annotations, book requests, reviews, and curated booklists saved to your account.',
            'Uploaded Contributions: PDF files, cover images, book metadata, and contributor attribution submitted by you.',
            'Technical & Security Data: Standard request metadata (such as IP-based rate limiting and abuse protection checks) required to keep uploads and downloads reliable.',
          ],
        },
        {
          heading: '2. Browser Storage & Preferences',
          paragraphs: [
            'We store essential session tokens and your interface preferences—such as language, dark/light theme, mood colors, and optional offline reader caches—in your browser local storage or session storage so the site works smoothly across visits.',
          ],
        },
        {
          heading: '3. How We Use Your Information',
          paragraphs: ['We use collected information strictly to operate and protect boooqd:'],
          bullets: [
            'Authenticate your reader account and sync your library, bookmarks, and reading progress across devices.',
            'Display public contributor profiles, uploaded books, reviews, and booklists.',
            'Enforce moderation, daily quotas, spam filtering, and copyright compliance.',
            'Respond to user support inquiries, bug reports, and legal or DMCA takedown requests.',
          ],
        },
        {
          heading: '4. Third-Party Infrastructure',
          paragraphs: [
            'boooqd relies on trusted infrastructure providers to run authentication, database storage, and content delivery—including Google Identity Services (sign-in), Supabase (database and user authentication), and Cloudflare (edge CDN, security, and object storage). We do not sell your personal information to advertisers or third-party data brokers.',
          ],
        },
        {
          heading: '5. Data Retention & Your Rights',
          paragraphs: [
            'You may edit your profile information, remove your uploaded content (subject to moderation policies), or clear your reading history from within your account. To request full account deletion or raise a privacy question, contact us at support@boooqd.com.',
          ],
        },
      ],
    },
    dmca: {
      title: 'DMCA & Copyright Policy',
      updated: 'Effective Date: December 2026',
      intro:
        'boooqd respects the intellectual property rights of authors, publishers, and creators. All users uploading content must ensure they hold the rights or legal authorization to share that material. We respond promptly to valid copyright infringement notices in accordance with the Digital Millennium Copyright Act (17 U.S.C. § 512).',
      sections: [
        {
          heading: '1. Submitting a DMCA Takedown Notice',
          paragraphs: [
            'If you believe that material hosted on or accessible through boooqd.com infringes your copyright, please send a written takedown notice containing all of the following details:',
          ],
          bullets: [
            'A physical or electronic signature of the copyright owner or a person authorized to act on their behalf.',
            'Identification of the copyrighted work claimed to have been infringed.',
            'The exact URL(s) on boooqd.com (for example, https://boooqd.com/book/...) where the allegedly infringing material is located.',
            'Your contact information, including full name, organization (if applicable), email address, and phone number.',
            'A statement that you have a good-faith belief that the disputed use is not authorized by the copyright owner, its agent, or the law.',
            'A statement, made under penalty of perjury, that the information in your notice is accurate and that you are the copyright owner or authorized to act on their behalf.',
          ],
        },
        {
          heading: '2. Where to Send Copyright Notices',
          paragraphs: [
            'Send complete DMCA takedown notices to dmca@boooqd.com. You may also flag a specific listing directly using the "Report" option on any book detail page for urgent review.',
            'Upon receiving a valid notice, we promptly disable public access to the reported file and notify the uploader.',
          ],
        },
        {
          heading: '3. Counter-Notification',
          paragraphs: [
            'If you uploaded material that was removed due to a mistake or misidentification, you may submit a written counter-notice to dmca@boooqd.com containing your name, contact information, identification of the removed URL, a statement under penalty of perjury that the removal was the result of mistake or misidentification, and consent to appropriate legal jurisdiction.',
          ],
        },
        {
          heading: '4. Repeat Infringer Policy',
          paragraphs: [
            'In accordance with our Terms of Service and applicable law, boooqd reserves the right to restrict uploads or permanently suspend accounts of users who repeatedly submit infringing or unauthorized copyrighted content.',
          ],
        },
      ],
    },
    terms: {
      title: 'Terms of Service',
      updated: 'Effective Date: December 2026',
      intro:
        'By accessing or using boooqd.com, you agree to be bound by these Terms of Service ("Terms"). If you do not agree to these Terms, please discontinue using the platform.',
      sections: [
        {
          heading: '1. Platform Purpose & Eligibility',
          paragraphs: [
            'boooqd provides an online library for discovering, reading, and sharing public-domain, open-access, educational, and properly authorized PDF books and curated booklists. You must comply with all applicable local and international laws when using the service.',
          ],
        },
        {
          heading: '2. User Accounts',
          paragraphs: [
            'To upload files, manage booklists, or sync reading progress, you may sign in with a valid Google account. You are responsible for activity under your account. We reserve the right to suspend or restrict accounts involved in abuse, spam, or policy violations.',
          ],
        },
        {
          heading: '3. User Uploads & Content Rules',
          paragraphs: [
            'When uploading a PDF, cover image, or metadata to boooqd, you represent and warrant that you own the copyright, hold explicit permission, or that the work is in the public domain or under an appropriate open license. You agree not to upload or share:',
          ],
          bullets: [
            'Pirated or unauthorized copyrighted books, textbooks, or commercial publications.',
            'Malicious files, scripts, spam, hate speech, harassment, or illegal content.',
            'Automated scraping, DDoS attempts, or circumvention of reading/download rate limits.',
          ],
        },
        {
          heading: '4. License & Moderation',
          paragraphs: [
            'You retain ownership of original works you upload. By submitting public content to boooqd, you grant us a non-exclusive, worldwide, royalty-free license to host, index, format, and display that content and its metadata on the platform. All submissions may undergo moderation review, and we may remove or hide any content at our discretion.',
          ],
        },
        {
          heading: '5. Disclaimers & Limitation of Liability',
          paragraphs: [
            'boooqd is provided on an "as is" and "as available" basis without warranties of any kind. We do not guarantee uninterrupted availability, nor do we verify the accuracy, completeness, or legality of third-party user submissions. To the maximum extent permitted by law, boooqd shall not be liable for any indirect, incidental, or consequential damages arising from your use of the site.',
          ],
        },
        {
          heading: '6. Changes & Contact',
          paragraphs: [
            'We may update these Terms from time to time. Continued use of boooqd after updates constitutes acceptance of the revised Terms. For questions regarding these Terms, contact support@boooqd.com.',
          ],
        },
      ],
    },
  },
  bn: {
    privacy: {
      title: 'প্রাইভেসি পলিসি (Privacy Policy)',
      updated: 'সর্বশেষ হালনাগাদ: ডিসেম্বর ২০২৬',
      intro:
        'boooqd আপনার ব্যক্তিগত তথ্যের গোপনীয়তাকে সর্বোচ্চ গুরুত্ব দেয়। আপনি যখন boooqd.com ব্যবহার করেন, তখন কী কী তথ্য সংগ্রহ করা হয়, কীভাবে তা ব্যবহৃত হয় এবং আপনার কী কী অধিকার রয়েছে তা এই নীতিমালায় বর্ণনা করা হয়েছে।',
      sections: [
        {
          heading: '১. আমরা যেসব তথ্য সংগ্রহ করি',
          paragraphs: [
            'অ্যাকাউন্ট ছাড়াই আপনি উন্মুক্ত বই পড়তে ও ডাউনলোড করতে পারেন। তবে গুগল দিয়ে সাইন ইন করলে বা লাইব্রেরি ফিচার ব্যবহার করলে সেবাদানের জন্য প্রয়োজনীয় তথ্য প্রক্রিয়াজাত করা হয়:',
          ],
          bullets: [
            'অ্যাকাউন্ট তথ্য: গুগল সাইন-ইন থেকে প্রাপ্ত আপনার নাম, ইমেইল এবং প্রোফাইল ছবি (এছাড়া প্রোফাইলে যুক্ত করা বায়ো বা ছবি)।',
            'পড়ার তথ্য: আপনার সেভ করা বুকমার্ক, শেষ পড়া পৃষ্ঠা, পৃষ্ঠার নোট, রিভিউ, বইয়ের চাহিদা এবং বুকলিস্ট।',
            'আপলোড করা কনটেন্ট: আপনার জমা দেওয়া পিডিএফ ফাইল, প্রচ্ছদ ও বই সম্পর্কিত তথ্য।',
            'নিরাপত্তা ও কারিগরি তথ্য: স্প্যাম ও অতিরিক্ত রিকোয়েস্ট প্রতিরোধে ব্যবহৃত সাধারণ সার্ভার নিরাপত্তা তথ্য।',
          ],
        },
        {
          heading: '২. ব্রাউজার স্টোরেজ ও পছন্দসমূহ',
          paragraphs: [
            'আপনার পছন্দের ভাষা, লাইট/ডার্ক থিম, মুড অনুযায়ী রঙের সেটিংস এবং সেশন তথ্য আপনার ব্রাউজারের localStorage/sessionStorage-এ সংরক্ষিত থাকে, যাতে প্রতিবার ওয়েবসাইটে ঢুকলে অভিজ্ঞতাটি অক্ষুণ্ণ থাকে।',
          ],
        },
        {
          heading: '৩. তথ্যের ব্যবহার',
          paragraphs: ['সংগ্রহ করা তথ্য শুধুমাত্র নিচের উদ্দেশ্যে ব্যবহৃত হয়:'],
          bullets: [
            'আপনার অ্যাকাউন্ট যাচাই এবং বিভিন্ন ডিভাইসে পড়ার অগ্রগতি ও বুকমার্ক সিঙ্ক রাখা।',
            'ক্রিয়েটর প্রোফাইল, আপলোড করা বই, রিভিউ এবং বুকলিস্ট প্রদর্শন করা।',
            'মডারেশন, কপিরাইট যাচাই এবং অনাকাঙ্ক্ষিত স্প্যাম বা অপব্যবহার রোধ করা।',
            'ব্যবহারকারীর সহায়তা ও ডিএমসিএ (DMCA) অনুরোধের উত্তর দেওয়া।',
          ],
        },
        {
          heading: '৪. তৃতীয় পক্ষের সেবা',
          paragraphs: [
            'সাইন-ইন, ডেটাবেজ এবং ফাইল ডেলিভারির জন্য boooqd নির্ভরযোগ্য সেবা (যেমন Google Identity, Supabase এবং Cloudflare) ব্যবহার করে। আমরা কোনো বিজ্ঞাপনদাতা বা তৃতীয় পক্ষের কাছে আপনার ব্যক্তিগত তথ্য বিক্রি বা ভাড়া দিই না।',
          ],
        },
        {
          heading: '৫. তথ্য মুছে ফেলা ও যোগাযোগ',
          paragraphs: [
            'আপনি যেকোনো সময় প্রোফাইলের তথ্য পরিবর্তন করতে, নিজের পড়ার ইতিহাস মুছতে বা অ্যাকাউন্ট-সংক্রান্ত সহায়তা চাইতে পারেন। সম্পূর্ণ অ্যাকাউন্ট বা তথ্য মুছে ফেলার অনুরোধের জন্য support@boooqd.com ঠিকানায় ইমেইল করুন।',
          ],
        },
      ],
    },
    dmca: {
      title: 'ডিএমসিএ (DMCA) ও কপিরাইট নীতিমালা',
      updated: 'সর্বশেষ হালনাগাদ: ডিসেম্বর ২০২৬',
      intro:
        'boooqd লেখক, প্রকাশক ও স্রষ্টাদের মেধাস্বত্বের প্রতি পূর্ণ সম্মান প্রদর্শন করে। কপিরাইটযুক্ত কোনো বই বা ফাইল অনুমতি ছাড়া আপলোড করা সম্পূর্ণ নিষিদ্ধ। বৈধ কপিরাইট অভিযোগ পেলে আমরা দ্রুত ব্যবস্থা গ্রহণ করি।',
      sections: [
        {
          heading: '১. ডিএমসিএ টেকডাউন নোটিশ পাঠানোর নিয়ম',
          paragraphs: [
            'যদি আপনার মনে হয় boooqd.com-এ থাকা কোনো কনটেন্ট আপনার কপিরাইট লঙ্ঘন করছে, তাহলে অনুগ্রহ করে নিচের তথ্যসহ একটি লিখিত অভিযোগ পাঠান:',
          ],
          bullets: [
            'কপিরাইট মালিক বা তার অনুমোদিত প্রতিনিধির স্বাক্ষর।',
            'যে কপিরাইটযুক্ত কর্মটির স্বত্ব লঙ্ঘিত হয়েছে তার স্পষ্ট বিবরণ।',
            'boooqd.com-এ থাকা সংশ্লিষ্ট বই বা ফাইলের নির্দিষ্ট লিংক (যেমন: https://boooqd.com/book/...)।',
            'আপনার নাম, প্রতিষ্ঠান (যদি থাকে), ইমেইল ও যোগাযোগের ঠিকানা।',
            'আপনি সৎ বিশ্বাসে মনে করেন যে কনটেন্টটির ব্যবহার কপিরাইট মালিক বা আইন দ্বারা অনুমোদিত নয়—এ মর্মে একটি বিবৃতি।',
            'আইনগত দায়বদ্ধতার অধীনে আপনার প্রদত্ত সব তথ্য সঠিক এবং আপনি অভিযোগ করার অধিকারী—এ মর্মে প্রত্যয়ন।',
          ],
        },
        {
          heading: '২. অভিযোগ পাঠানোর ঠিকানা',
          paragraphs: [
            'সম্পূর্ণ কপিরাইট বা DMCA নোটিশ পাঠান dmca@boooqd.com ঠিকানায়। এছাড়া দ্রুত পর্যালোচনার জন্য প্রতিটি বইয়ের বিস্তারিত পাতায় থাকা "রিপোর্ট" বাটনের মাধ্যমেও সরাসরি অভিযোগ জানাতে পারেন।',
            'বৈধ অভিযোগ যাচাইয়ের পরপরই সংশ্লিষ্ট ফাইলটির প্রকাশ্য অ্যাক্সেস সরিয়ে ফেলা হবে।',
          ],
        },
        {
          heading: '৩. কাউন্টার-নোটিশ (Counter-Notification)',
          paragraphs: [
            'ভুলবশত আপনার বৈধ কনটেন্ট সরানো হয়ে থাকলে প্রয়োজনীয় প্রমাণ ও যোগাযোগের তথ্যসহ dmca@boooqd.com-এ লিখিত কাউন্টার-নোটিশ পাঠাতে পারেন।',
          ],
        },
        {
          heading: '৪. বারবার কপিরাইট লঙ্ঘন নীতি',
          paragraphs: [
            'বারবার কপিরাইট লঙ্ঘনকারী ফাইল আপলোড করলে সংশ্লিষ্ট ব্যবহারকারীর আপলোড সুবিধা বা অ্যাকাউন্ট স্থায়ীভাবে বন্ধ করে দেওয়া হতে পারে।',
          ],
        },
      ],
    },
    terms: {
      title: 'ব্যবহারের শর্তাবলি (Terms of Service)',
      updated: 'সর্বশেষ হালনাগাদ: ডিসেম্বর ২০২৬',
      intro:
        'boooqd.com ব্যবহার করার মাধ্যমে আপনি নিচের শর্তাবলিতে সম্মতি প্রদান করছেন। আপনি যদি এই শর্তাবলির সাথে একমত না হন, তবে অনুগ্রহ করে ওয়েবসাইটটি ব্যবহার করা থেকে বিরত থাকুন।',
      sections: [
        {
          heading: '১. সেবার উদ্দেশ্য',
          paragraphs: [
            'boooqd মূলত পাবলিক ডোমেইন, ওপেন-অ্যাক্সেস, শিক্ষামূলক এবং লেখক/স্বত্বাধিকারীর অনুমোদিত পিডিএফ বই পড়া ও সংরক্ষণের একটি অনলাইন লাইব্রেরি।',
          ],
        },
        {
          heading: '২. ব্যবহারকারীর অ্যাকাউন্ট',
          paragraphs: [
            'বই আপলোড, বুকলিস্ট তৈরি বা পড়ার অগ্রগতি সেভ রাখতে গুগল অ্যাকাউন্ট দিয়ে সাইন ইন করতে হয়। নিজের অ্যাকাউন্টের সকল কার্যক্রমের দায়িত্ব ব্যবহারকারীর। নীতিমালা লঙ্ঘন করলে কর্তৃপক্ষ অ্যাকাউন্ট সীমিত বা স্থগিত করার অধিকার রাখে।',
          ],
        },
        {
          heading: '৩. আপলোড ও নিষিদ্ধ কার্যক্রম',
          paragraphs: [
            'কোনো বই আপলোড করার মাধ্যমে আপনি নিশ্চিত করছেন যে ফাইলটি শেয়ার করার বৈধ অধিকার বা অনুমতি আপনার রয়েছে। নিচের কাজগুলো সম্পূর্ণ নিষিদ্ধ:',
          ],
          bullets: [
            'অনুমতিবিহীন পাইরেটেড বা কপিরাইটযুক্ত বাণিজ্যিক বই আপলোড করা।',
            'ক্ষতিকর ফাইল, ম্যালওয়্যার, স্প্যাম, বিদ্বেষমূলক বক্তব্য বা বেআইনি কনটেন্ট ছড়ানো।',
            'স্বয়ংক্রিয় স্ক্র্যাপিং, সার্ভারের ওপর অযথা চাপ সৃষ্টি বা নিরাপত্তা সীমা এড়ানোর চেষ্টা করা।',
          ],
        },
        {
          heading: '৪. কনটেন্ট লাইসেন্স ও মডারেশন',
          paragraphs: [
            'আপনার মৌলিক কর্মের স্বত্ব আপনারই থাকে; তবে boooqd-এ পাবলিক হিসেবে প্রকাশ করলে তা প্ল্যাটফর্মে প্রদর্শন ও সংরক্ষণের সাধারণ অনুমতি প্রদান করেন। সকল আপলোড মডারেশনের অধীন এবং যেকোনো সময় কর্তৃপক্ষ তা পর্যালোচনা বা অপসারণ করতে পারে।',
          ],
        },
        {
          heading: '৫. দায়বদ্ধতার সীমা',
          paragraphs: [
            'boooqd "যেমন আছে" (as-is) ভিত্তিতে সেবা প্রদান করে। ব্যবহারকারীদের আপলোডকৃত তথ্যের শতভাগ নির্ভুলতা বা নিরবচ্ছিন্ন সার্ভার প্রাপ্যতার কোনো নিশ্চয়তা প্রদান করা হয় না। ওয়েবসাইট ব্যবহারের ফলে সৃষ্ট কোনো পরোক্ষ ক্ষতির জন্য boooqd দায়ী থাকবে না।',
          ],
        },
        {
          heading: '৬. পরিবর্তন ও যোগাযোগ',
          paragraphs: [
            'প্রয়োজনে এই শর্তাবলি সময়ে সময়ে হালনাগাদ করা হতে পারে। পরিবর্তনের পর ওয়েবসাইট ব্যবহার অব্যাহত রাখলে নতুন শর্তাবলি গৃহীত হয়েছে বলে গণ্য হবে। যেকোনো প্রশ্নে যোগাযোগ করুন: support@boooqd.com।',
          ],
        },
      ],
    },
  },
};

export const LegalScreen: React.FC<LegalScreenProps> = ({
  doc,
  onNavigateDoc,
  onBackHome,
}) => {
  const { lang, t } = useI18n();
  const locale = lang === 'bn' ? 'bn' : 'en';
  const content = LEGAL_CONTENT[locale][doc];

  const tabs: Array<{ id: LegalDocKind; label: string; href: string }> = [
    { id: 'privacy', label: t.legal.privacy, href: '/privacy' },
    { id: 'dmca', label: t.legal.dmca, href: '/dmca' },
    { id: 'terms', label: t.legal.terms, href: '/terms' },
  ];

  return (
    <div className="max-w-3xl mx-auto px-4 sm:px-6 pt-3 pb-10 flex flex-col gap-6 animate-fade-in">
      {/* Top Back + Legal Doc Switcher */}
      <div
        data-nosnippet
        className="flex flex-wrap items-center justify-between gap-3 pb-3 border-b border-[var(--line-subtle)]"
      >
        <button
          type="button"
          onClick={onBackHome}
          className="inline-flex items-center gap-1.5 text-sm font-medium text-[var(--muted)] hover:text-[var(--ink)] transition-colors cursor-pointer"
        >
          <ArrowLeft className="w-4 h-4" aria-hidden="true" />
          <span>{t.legal.backHome}</span>
        </button>

        <nav
          aria-label="Legal documents"
          className="inline-flex items-center p-1 rounded-xl bg-[var(--surface-subtle)] border border-[var(--line)] text-xs font-medium overflow-x-auto max-w-full"
        >
          {tabs.map((tab) => {
            const active = doc === tab.id;
            return (
              <a
                key={tab.id}
                href={tab.href}
                onClick={(e) => {
                  e.preventDefault();
                  onNavigateDoc(tab.id);
                }}
                aria-current={active ? 'page' : undefined}
                className={`min-h-[34px] px-3 rounded-lg inline-flex items-center transition-colors whitespace-nowrap shrink-0 ${
                  active
                    ? 'bg-[var(--surface)] text-[var(--ink)] font-semibold shadow-2xs'
                    : 'text-[var(--muted)] hover:text-[var(--ink)]'
                }`}
              >
                {tab.label}
              </a>
            );
          })}
        </nav>
      </div>

      {/* Document Body */}
      <article className="vector-panel p-6 sm:p-8 flex flex-col gap-6">
        <header className="flex flex-col gap-2 pb-5 border-b border-[var(--line-subtle)]">
          <h1 className="text-2xl sm:text-3xl font-display font-bold text-[var(--ink)] tracking-tight">
            {content.title}
          </h1>
          <p data-nosnippet className="text-xs text-[var(--muted)]">{content.updated}</p>
          <p className="mt-2 text-sm sm:text-[15px] text-[var(--ink)]/90 leading-relaxed">
            {content.intro}
          </p>
        </header>

        <div className="flex flex-col gap-6">
          {content.sections.map((section) => (
            <section
              key={section.heading}
              className="flex flex-col gap-2.5 pb-5 border-b border-[var(--line-subtle)] last:border-b-0 last:pb-0"
            >
              <h2 className="text-base sm:text-lg font-display font-semibold text-[var(--ink)]">
                {section.heading}
              </h2>
              {section.paragraphs.map((p, idx) => (
                <p
                  key={idx}
                  className="text-sm text-[var(--muted)] leading-relaxed"
                >
                  {p}
                </p>
              ))}
              {section.bullets && section.bullets.length > 0 && (
                <ul className="list-disc pl-5 flex flex-col gap-1.5 text-sm text-[var(--muted)] leading-relaxed">
                  {section.bullets.map((item, idx) => (
                    <li key={idx}>{item}</li>
                  ))}
                </ul>
              )}
            </section>
          ))}
        </div>
      </article>
    </div>
  );
};
