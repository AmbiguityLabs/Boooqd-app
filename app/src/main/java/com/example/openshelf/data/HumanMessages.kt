package com.example.openshelf.data

import com.example.openshelf.model.AppLang
import java.io.EOFException
import java.io.FileNotFoundException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.text.Normalizer
import java.util.Locale
import javax.net.ssl.SSLException

/**
 * Translates technical exceptions, HTTP status codes, and low-level failures into
 * warm, clear, production-grade human messages in English and Bengali.
 *
 * Ensures end users never see raw exception names, HTTP status codes, or internal
 * service names (such as PDFGate, Supabase, Cloudflare, or SHA-1 diagnostics).
 */
object HumanMessages {
    private val ERROR_CODE_REGEX = Regex("""\b\d{3}\b""")

    private val technicalMarkers = listOf(
        "http ",
        "status ",
        "pdfgate",
        "supabase",
        "cloudflare",
        "postgrest",
        "gotrue",
        "workers.dev",
        "unknownhost",
        "sockettimeout",
        "connectexception",
        "sslexception",
        "errnoexception",
        "eofexception",
        "jsonexception",
        "nullpointer",
        "illegalstate",
        "illegalargument",
        "failed to connect",
        "unable to resolve host",
        "chain validation",
        "unexpected credential",
        "read_strict_range",
        "out of bounds",
        "200 ok",
        "sha-1",
        "sha1",
        "signing key",
        "turnstile",
        "jwt",
        "pkce",
        "oauth",
        "block ",
    )

    fun fromThrowable(
        throwable: Throwable?,
        lang: AppLang,
        fallbackEn: String = "Something went wrong. Please try again.",
        fallbackBn: String = "কিছু একটা সমস্যা হয়েছে। অনুগ্রহ করে আবার চেষ্টা করুন।",
    ): String {
        val isBn = lang == AppLang.BN
        if (throwable == null) return if (isBn) fallbackBn else fallbackEn

        if (throwable is DuplicateBookUploadException) {
            return if (isBn) {
                "এই বইটি ইতিমধ্যেই ডাটাবেসে রয়েছে। নিচে থেকে সরাসরি খুলুন ও পড়ুন।"
            } else {
                "This book is already in the database. Open or read it directly below."
            }
        }

        if (throwable is OpenShelfApiException) {
            return fromApiStatus(throwable.statusCode, throwable.message, lang, fallbackEn, fallbackBn)
        }

        val root = unwrapCause(throwable)
        return when (root) {
            is UnknownHostException, is ConnectException -> if (isBn) {
                "ইন্টারনেট সংযোগ পাওয়া যাচ্ছে না। নেটওয়ার্ক যাচাই করে আবার চেষ্টা করুন।"
            } else {
                "No internet connection. Please check your network and try again."
            }

            is SocketTimeoutException -> if (isBn) {
                "সার্ভার থেকে সাড়া পেতে বেশি সময় লাগছে। একটু পরে আবার চেষ্টা করুন।"
            } else {
                "The connection took too long. Please try again in a moment."
            }

            is SSLException -> if (isBn) {
                "নিরাপদ সংযোগ স্থাপন করা যায়নি। আপনার ফোনের তারিখ ও নেটওয়ার্ক যাচাই করুন।"
            } else {
                "Couldn't establish a secure connection. Check your network or device clock."
            }

            is SocketException, is EOFException -> if (isBn) {
                "নেটওয়ার্ক সংযোগ বিচ্ছিন্ন হয়ে গেছে। অনুগ্রহ করে আবার চেষ্টা করুন।"
            } else {
                "Connection was interrupted. Please try again."
            }

            is FileNotFoundException -> if (isBn) {
                "ফাইলটি আর খুঁজে পাওয়া যাচ্ছে না।"
            } else {
                "We couldn't find that file anymore."
            }

            is SecurityException -> if (isBn) {
                "ফাইলটি পড়ার অনুমতি পাওয়া যায়নি। আবার নির্বাচন করে চেষ্টা করুন।"
            } else {
                "Permission to read this file was denied. Please select it again."
            }

            is IOException -> {
                val safe = sanitizeUserMessage(root.message)
                safe ?: if (isBn) {
                    "নেটওয়ার্ক বা ফাইল লোড করতে সমস্যা হয়েছে। আবার চেষ্টা করুন।"
                } else {
                    "Couldn't load the file right now. Please check your connection and try again."
                }
            }

            else -> {
                val safe = sanitizeUserMessage(throwable.message)
                safe ?: if (isBn) fallbackBn else fallbackEn
            }
        }
    }

    fun fromApiStatus(
        statusCode: Int,
        rawMessage: String?,
        lang: AppLang,
        fallbackEn: String = "Something went wrong. Please try again.",
        fallbackBn: String = "কিছু একটা সমস্যা হয়েছে। অনুগ্রহ করে আবার চেষ্টা করুন।",
    ): String {
        val isBn = lang == AppLang.BN
        val low = rawMessage.orEmpty().lowercase(Locale.US)

        if (low.contains("invalid login") || low.contains("invalid credentials") || low.contains("incorrect password")) {
            return if (isBn) "ইমেইল বা পাসওয়ার্ড সঠিক নয়।" else "Incorrect email or password."
        }
        if (low.contains("email not confirmed") || low.contains("verify your email")) {
            return if (isBn) {
                "অ্যাকাউন্ট তৈরি হয়েছে! ইনবক্স থেকে ইমেইল ভেরিফাই করে সাইন ইন করুন।"
            } else {
                "Account created! Please check your inbox to verify your email, then sign in."
            }
        }
        if ((low.contains("already exists") || low.contains("already exist") || low.contains("duplicate") || statusCode == 409) &&
            !low.contains("email") &&
            !low.contains("account") &&
            !low.contains("user") &&
            !low.contains("already registered")
        ) {
            return if (isBn) {
                "এই বইটি ইতিমধ্যেই ডাটাবেসে রয়েছে। নিচে থেকে সরাসরি খুলুন ও পড়ুন।"
            } else {
                "This book is already in the database. Open or read it directly below."
            }
        }
        if (low.contains("already registered") || low.contains("already exists")) {
            return if (isBn) "এই ইমেইল দিয়ে আগেই অ্যাকাউন্ট রয়েছে।" else "An account with this email already exists."
        }
        if (low.contains("quota") || low.contains("limit") || statusCode == 429) {
            return if (isBn) {
                "আপনি সাময়িক সীমায় পৌঁছে গেছেন। কিছুক্ষণ পর আবার চেষ্টা করুন।"
            } else {
                "You've reached the temporary limit. Please try again in a little while."
            }
        }

        val normalizedMsg = Normalizer.normalize(rawMessage.orEmpty(), Normalizer.Form.NFC)
        val normalizedLow = normalizedMsg.lowercase(Locale.US)
        if (normalizedMsg.contains("PDF ফাইল নয়", ignoreCase = true) ||
            normalizedMsg.contains("PDF ফাইল নয়", ignoreCase = true) ||
            normalizedLow.contains("not a valid pdf") ||
            normalizedLow.contains("invalid pdf")
        ) {
            return if (isBn) {
                "এটি বৈধ PDF ফাইল নয়।"
            } else {
                "This file was rejected as not a valid PDF. Please verify or re-export the PDF and try again."
            }
        }

        // Keep clean, human-authored messages that contain no technical jargon
        val clean = sanitizeUserMessage(rawMessage)
        if (clean != null && statusCode !in 500..599) {
            return clean
        }

        return when (statusCode) {
            202 -> clean ?: if (isBn) {
                "অ্যাকাউন্ট তৈরি হয়েছে! ইমেইল যাচাই করে সাইন ইন করুন।"
            } else {
                "Account created! Please check your email, then sign in."
            }
            400, 422 -> if (isBn) {
                "তথ্যটি সঠিক নয়। অনুগ্রহ করে যাচাই করে আবার চেষ্টা করুন।"
            } else {
                "Please check your details and try again."
            }
            401 -> if (isBn) {
                "চালিয়ে যেতে অনুগ্রহ করে সাইন ইন করুন।"
            } else {
                "Please sign in to continue."
            }
            403 -> if (isBn) {
                "এই কাজটি করার অনুমতি বর্তমানে নেই।"
            } else {
                "You don't have permission to do that right now."
            }
            404 -> if (isBn) {
                "কাঙ্ক্ষিত বই বা তথ্যটি পাওয়া যায়নি।"
            } else {
                "We couldn't find what you were looking for."
            }
            408 -> if (isBn) {
                "সংযোগে বেশি সময় লাগছে। আবার চেষ্টা করুন।"
            } else {
                "The request timed out. Please try again."
            }
            410 -> if (isBn) {
                "এই লিংকটির মেয়াদ শেষ হয়েছে। অনুগ্রহ করে বইটি আবার খুলুন।"
            } else {
                "Your reading link expired. Please reopen the book."
            }
            413 -> if (isBn) {
                "ফাইলটি অনেক বড়। একটু ছোট ফাইল বেছে নিন।"
            } else {
                "This file is too large. Please choose a smaller file."
            }
            in 500..599 -> if (isBn) {
                "আমাদের সার্ভারে সাময়িক সমস্যা চলছে। একটু পর আবার চেষ্টা করুন।"
            } else {
                "Our library service is having a brief hiccup. Please try again in a moment."
            }
            else -> if (isBn) fallbackBn else fallbackEn
        }
    }

    fun googleSignInError(throwable: Throwable?, lang: AppLang): String {
        val isBn = lang == AppLang.BN
        val low = throwable?.message.orEmpty().lowercase(Locale.US)
        return when {
            low.contains("network") || throwable is UnknownHostException || throwable is SocketTimeoutException ->
                fromThrowable(throwable, lang)
            low.contains("unavailable") || low.contains("no credential") || low.contains("sha") ->
                if (isBn) {
                    "এই মুহূর্তে Google সাইন-ইন পাওয়া যাচ্ছে না। ইমেইল ও পাসওয়ার্ড দিয়ে চালিয়ে যেতে পারেন।"
                } else {
                    "Google Sign-In isn't available on this device right now. You can sign in with email instead."
                }
            else ->
                if (isBn) {
                    "Google সাইন-ইন সম্পন্ন করা যায়নি। আবার চেষ্টা করুন বা ইমেইল ব্যবহার করুন।"
                } else {
                    "Couldn't complete Google Sign-In. Please try again or use your email."
                }
        }
    }

    fun pdfOpenError(throwable: Throwable?, lang: AppLang): String {
        val isBn = lang == AppLang.BN
        val root = throwable?.let(::unwrapCause)
        val low = throwable?.message.orEmpty().lowercase(Locale.US)
        return when {
            throwable is SecurityException || root is SecurityException ||
                low.contains("password") || low.contains("পাসওয়ার্ড") || low.contains("encrypted") ->
                if (isBn) "পাসওয়ার্ড-সুরক্ষিত বই এখনই খোলা যাবে না।"
                else "Password-protected PDFs aren't supported yet."
            low.contains("no pages") || low.contains("কোনো পাতা") ->
                if (isBn) "এই ফাইলটিতে পড়ার মতো কোনো পৃষ্ঠা পাওয়া যায়নি।"
                else "This file doesn't have any readable pages."
            low.contains("corrupt") || low.contains("header") || low.contains("ক্ষতিগ্রস্ত") ->
                if (isBn) "ফাইলটি সঠিক PDF নয় বা ক্ষতিগ্রস্ত মনে হচ্ছে।"
                else "This file seems damaged or isn't a valid PDF."
            else -> fromThrowable(
                throwable = throwable,
                lang = lang,
                fallbackEn = "We couldn't open this book right now. Please try again.",
                fallbackBn = "এই মুহূর্তে বইটি খোলা যায়নি। অনুগ্রহ করে আবার চেষ্টা করুন।",
            )
        }
    }

    internal fun sanitizeUserMessage(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.length > 180) return null
        if (trimmed.startsWith("{") || trimmed.startsWith("<") || trimmed.contains("\n")) return null
        val low = trimmed.lowercase(Locale.US)
        if (technicalMarkers.any { low.contains(it) }) return null
        if (ERROR_CODE_REGEX.containsMatchIn(low) && (low.contains("error") || low.contains("fail"))) {
            return null
        }
        return trimmed
    }

    private fun unwrapCause(t: Throwable): Throwable {
        var cur: Throwable = t
        var depth = 0
        while (cur.cause != null && cur.cause !== cur && depth < 6) {
            if (cur is UnknownHostException || cur is SocketTimeoutException || cur is ConnectException || cur is SSLException) {
                return cur
            }
            cur = cur.cause!!
            depth++
        }
        return cur
    }
}
