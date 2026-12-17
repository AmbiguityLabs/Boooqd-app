package com.example.openshelf.data

import com.example.openshelf.model.AppLang
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.CancellationException

/**
 * Typed backend/API failure carrying HTTP status, PostgREST/Worker error code, and raw detail.
 */
class AppApiException(
    val statusCode: Int = 0,
    val code: String? = null,
    val detail: String? = null,
    message: String? = detail,
    cause: Throwable? = null,
) : Exception(message ?: detail ?: "API error ($statusCode)", cause)

/**
 * Exact Kotlin port of `src/utils/errorMessage.ts`:
 * Converts technical PostgREST, SQL, HTTP, Worker, and network errors into calm Bengali/English copy.
 */
object HumanMessages {
    private val TECHNICAL_NOISE_RE = Regex(
        "(syntaxerror|typeerror|referenceerror|rangeerror|unexpected token|unexpected end of json|" +
            "json\\.parse|is not valid json|cannot read propert|cannot set propert|undefined is not|null is not|" +
            "pgrst\\d*|sqlstate|postgresql|postgres|supabase|cloudflare|hugging\\s*face|worker|cors|" +
            "econnrefused|enotfound|etimedout|err_network|invalid input syntax|violates|constraint|" +
            "relation\\s+\"|column\\s+\"|schema cache|row-level security|stack trace|internal server error|" +
            "bad gateway|gateway timeout)",
        RegexOption.IGNORE_CASE,
    )
    private val AUTH_CREDENTIAL_RE = Regex("(invalid login credentials|invalid_credentials|user not found)", RegexOption.IGNORE_CASE)
    private val EMAIL_UNCONFIRMED_RE = Regex("(email not confirmed|email_not_confirmed)", RegexOption.IGNORE_CASE)
    private val ALREADY_EXISTS_AUTH_RE = Regex("(already registered|already exists|duplicate|23505|unique)", RegexOption.IGNORE_CASE)
    private val WEAK_PASSWORD_RE = Regex("(password should be at least|weak_password)", RegexOption.IGNORE_CASE)
    private val INVALID_EMAIL_RE = Regex("(invalid email|unable to validate email|invalid format)", RegexOption.IGNORE_CASE)
    private val SESSION_EXPIRED_RE = Regex("(jwt|session.*expired|token.*expired|not authenticated|unauthorized|invalid claim)", RegexOption.IGNORE_CASE)
    private val PERMISSION_RE = Regex("(permission denied|not allowed|forbidden|row-level security|42501)", RegexOption.IGNORE_CASE)
    private val RATE_LIMIT_RE = Regex("(rate limit|too many requests|quota|limit exceeded|p0001)", RegexOption.IGNORE_CASE)
    private val NETWORK_RE = Regex("(failed to fetch|load failed|networkerror|network request failed|network error|internet|offline|timed?\\s*out|timeout|aborted|unable to resolve host)", RegexOption.IGNORE_CASE)
    private val NOT_FOUND_RE = Regex("(not found|could not find|pgrst116|does not exist)", RegexOption.IGNORE_CASE)
    private val RAW_STATUS_RE = Regex("^\\s*(error|err|status)\\s*[:=]", RegexOption.IGNORE_CASE)
    private val STACK_TRACE_RE = Regex("\\bat\\s+[a-z0-9_$.]+\\s*\\(", RegexOption.IGNORE_CASE)
    private val BENGALI_CHAR_RE = Regex("[\\u0980-\\u09FF]")
    private val WHITESPACE_RE = Regex("\\s+")

    private fun defaultFallback(lang: AppLang): String =
        if (lang == AppLang.BN) {
            "কাজটি সম্পন্ন করা যায়নি। অনুগ্রহ করে কিছুক্ষণ পর আবার চেষ্টা করুন।"
        } else {
            "Something went wrong. Please try again in a moment."
        }

    private fun translateKnownServerDetail(trimmed: String, lang: AppLang): String? {
        if (lang == AppLang.BN) return null
        return when {
            trimmed == "অনুমতি নেই" ->
                "Permission denied. Please sign out and sign in again, or verify your account profile."
            trimmed.contains("আপনার অ্যাকাউন্ট নিষিদ্ধ") ->
                "Your account is restricted and cannot perform this action."
            trimmed.contains("বট যাচাই") ->
                "Security verification is required for this action."
            trimmed.contains("প্রাইভেট বই") ->
                "This book is private."
            trimmed.contains("অনুমোদনের অপেক্ষায়") ->
                "This book is still awaiting approval."
            trimmed.contains("দৈনিক সীমা শেষ") || trimmed.contains("আপলোডের সীমা শেষ") ->
                "Daily limit reached. Please try again tomorrow."
            trimmed.contains("অনেক বেশি অনুরোধ") || trimmed.contains("অনেক আপলোড চলছে") ->
                "Too many requests right now. Please wait a moment and try again."
            trimmed.contains("লগইন মেয়াদোত্তীর্ণ") || trimmed.contains("লগইন ভুল") ->
                "Your session has expired. Please sign in again."
            trimmed.contains("লগইন করুন") || trimmed.contains("সাইন ইন করুন") ->
                "Please sign in to continue."
            trimmed.contains("বইটি আগে থেকেই আছে") ->
                "This book already exists in the library."
            trimmed.contains("খুঁজে পাওয়া যায়নি") || trimmed.contains("বই পাওয়া যায়নি") ->
                "The requested book could not be found."
            trimmed.contains("আইপি মেলেনি") || trimmed.contains("টিকেট") ->
                "Your reading ticket expired. Please reopen the book."
            trimmed.contains("পাসওয়ার্ড-সুরক্ষিত") || trimmed.contains("পাসওয়ার্ড-সুরক্ষিত") ->
                "Password-protected PDFs cannot be uploaded. Please unlock the file first."
            trimmed.contains("ফাইলের আকার") ->
                "The file exceeds the maximum allowed size."
            trimmed.contains("বৈধ PDF") || trimmed.contains("PDF ফাইল নয়") ->
                "The selected file is not a valid PDF."
            trimmed.contains("স্টোরেজে সমস্যা") ->
                "Temporary storage issue. Please try again shortly."
            else -> null
        }
    }

    fun sanitizeReadableDetail(detail: String?, lang: AppLang): String? {
        if (detail.isNullOrBlank()) return null
        val trimmed = detail.replace(WHITESPACE_RE, " ").trim()
        if (trimmed.isEmpty() || trimmed.length > 220) return null
        translateKnownServerDetail(trimmed, lang)?.let { return it }
        if (TECHNICAL_NOISE_RE.containsMatchIn(trimmed)) return null
        if (RAW_STATUS_RE.containsMatchIn(trimmed)) return null
        if (STACK_TRACE_RE.containsMatchIn(trimmed)) return null
        if (lang == AppLang.BN && !BENGALI_CHAR_RE.containsMatchIn(trimmed)) {
            return null
        }
        if (lang == AppLang.EN && BENGALI_CHAR_RE.containsMatchIn(trimmed)) {
            return null
        }
        return trimmed
    }

    fun toUserFriendlyError(
        err: Throwable?,
        lang: AppLang = AppLang.BN,
        isOffline: Boolean = false,
        fallback: String? = null,
    ): String {
        val safeFallback = fallback ?: defaultFallback(lang)

        if (isOffline) {
            return if (lang == AppLang.BN) {
                "ইন্টারনেট সংযোগ বিচ্ছিন্ন রয়েছে। সংযোগ ঠিক করে আবার চেষ্টা করুন।"
            } else {
                "You appear to be offline. Check your connection and try again."
            }
        }

        if (err is CancellationException) {
            return if (lang == AppLang.BN) "কাজটি বাতিল করা হয়েছে।" else "Action was cancelled."
        }

        val apiErr = err as? AppApiException
        val status = apiErr?.statusCode ?: 0
        val code = apiErr?.code.orEmpty()
        val rawDetail = apiErr?.detail.orEmpty()
        val rawMessage = err?.message.orEmpty()
        val combined = "$code $rawDetail $rawMessage".trim()

        if (err is UnknownHostException || err is SocketTimeoutException || (status == 0 && (err is IOException || NETWORK_RE.containsMatchIn(combined)))) {
            return if (lang == AppLang.BN) {
                "ইন্টারনেট সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।"
            } else {
                "Please check your internet connection and try again."
            }
        }

        if (NETWORK_RE.containsMatchIn(rawMessage)) {
            return if (lang == AppLang.BN) {
                "সার্ভারের সাথে সংযোগ করা যাচ্ছে না। কিছুক্ষণ পর আবার চেষ্টা করুন।"
            } else {
                "Could not reach the server. Please try again shortly."
            }
        }

        if (status == 401 || SESSION_EXPIRED_RE.containsMatchIn(combined)) {
            return if (lang == AppLang.BN) {
                "আপনার লগইন সেশনের মেয়াদ শেষ হয়েছে। অনুগ্রহ করে আবার সাইন ইন করুন।"
            } else {
                "Your session has expired. Please sign in again."
            }
        }

        if (status == 403 || code == "42501" || PERMISSION_RE.containsMatchIn(combined)) {
            sanitizeReadableDetail(rawDetail, lang)?.let { return it }
            return if (lang == AppLang.BN) {
                "এই কাজটি করার অনুমতি আপনার নেই।"
            } else {
                "You do not have permission to perform this action."
            }
        }

        if (status == 409 || code == "23505") {
            return if (lang == AppLang.BN) {
                "এই তথ্যটি ইতিমধ্যেই সংরক্ষিত রয়েছে।"
            } else {
                "This item already exists."
            }
        }

        if (status == 410) {
            sanitizeReadableDetail(rawDetail, lang)?.let { return it }
            return if (lang == AppLang.BN) {
                "সেশন বা লিংকের মেয়াদ শেষ হয়েছে। অনুগ্রহ করে আবার চেষ্টা করুন।"
            } else {
                "Your session expired. Please try again."
            }
        }

        if (status == 413) {
            return if (lang == AppLang.BN) {
                "ফাইলের আকার নির্ধারিত সীমার চেয়ে বেশি।"
            } else {
                "The file exceeds the maximum allowed size."
            }
        }

        if (status == 415 || status == 422) {
            return if (lang == AppLang.BN) {
                "ফাইলটি সঠিক ফরম্যাটে নেই বা ক্ষতিগ্রস্ত হতে পারে।"
            } else {
                "The file format is unsupported or appears damaged."
            }
        }

        if (status == 429 || code.equals("P0001", ignoreCase = true) || RATE_LIMIT_RE.containsMatchIn(combined)) {
            sanitizeReadableDetail(rawDetail, lang)?.let { return it }
            return if (lang == AppLang.BN) {
                "দৈনিক সীমা বা অনুমোদিত চেষ্টার সংখ্যা পূর্ণ হয়েছে। অনুগ্রহ করে কিছুক্ষণ পর চেষ্টা করুন।"
            } else {
                "Daily limit or rate limit reached. Please try again later."
            }
        }

        if (status == 404 || code.equals("PGRST116", ignoreCase = true)) {
            return if (lang == AppLang.BN) {
                "কাঙ্ক্ষিত তথ্যটি খুঁজে পাওয়া যায়নি।"
            } else {
                "The requested item could not be found."
            }
        }

        if (status >= 500) {
            return if (lang == AppLang.BN) {
                "সার্ভারে সাময়িক সমস্যা দেখা দিয়েছে। অনুগ্রহ করে একটু পর চেষ্টা করুন।"
            } else {
                "Temporary server issue. Please try again shortly."
            }
        }

        if (AUTH_CREDENTIAL_RE.containsMatchIn(combined)) {
            return if (lang == AppLang.BN) "ইমেইল অথবা পাসওয়ার্ড সঠিক নয়।" else "Incorrect email or password."
        }
        if (EMAIL_UNCONFIRMED_RE.containsMatchIn(combined)) {
            return if (lang == AppLang.BN) {
                "আপনার ইমেইল ঠিকানা এখনো যাচাই করা হয়নি। ইনবক্স দেখুন।"
            } else {
                "Your email is not verified yet. Please check your inbox."
            }
        }
        if (WEAK_PASSWORD_RE.containsMatchIn(combined)) {
            return if (lang == AppLang.BN) {
                "পাসওয়ার্ড অন্তত ৬ অক্ষরের হতে হবে।"
            } else {
                "Password must be at least 6 characters long."
            }
        }
        if (INVALID_EMAIL_RE.containsMatchIn(combined)) {
            return if (lang == AppLang.BN) {
                "অনুগ্রহ করে সঠিক ইমেইল ঠিকানা লিখুন।"
            } else {
                "Please enter a valid email address."
            }
        }
        if (ALREADY_EXISTS_AUTH_RE.containsMatchIn(combined)) {
            return if (lang == AppLang.BN) {
                "এই তথ্যটি ইতিমধ্যেই ব্যবহৃত হয়েছে।"
            } else {
                "This record already exists."
            }
        }
        if (NOT_FOUND_RE.containsMatchIn(combined) && !TECHNICAL_NOISE_RE.containsMatchIn(combined)) {
            return if (lang == AppLang.BN) "তথ্যটি খুঁজে পাওয়া যায়নি।" else "Could not find the requested item."
        }

        sanitizeReadableDetail(rawDetail, lang)?.let { return it }
        sanitizeReadableDetail(rawMessage, lang)?.let { return it }
        return safeFallback
    }

    fun fromThrowable(
        throwable: Throwable?,
        lang: AppLang = AppLang.BN,
        fallbackEn: String? = null,
        fallbackBn: String? = null,
        isOffline: Boolean = false,
    ): String {
        val fallback = if (lang == AppLang.BN) fallbackBn ?: fallbackEn else fallbackEn ?: fallbackBn
        return toUserFriendlyError(
            err = throwable,
            lang = lang,
            isOffline = isOffline,
            fallback = fallback,
        )
    }
}
