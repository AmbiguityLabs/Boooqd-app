package com.example.openshelf.data

import android.app.Application
import android.content.Context
import android.os.Build
import com.example.BuildConfig
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

data class CrashLogEntry(
    val id: String,
    val timestampMs: Long,
    val formattedTime: String,
    val threadName: String,
    val exceptionName: String,
    val message: String,
    val appVersion: String,
    val deviceInfo: String,
    val lastScreen: String,
    val stackTrace: String,
    val isUnread: Boolean = true,
)

/**
 * Pure-Kotlin JSON codec & sanitizer for [CrashLogEntry] records.
 * Scrubs accidental auth tokens/credentials and enforces [MAX_LOGS].
 */
object CrashLogCodec {
    const val MAX_LOGS = 15

    private val bearerRegex = Regex("""(?i)\bBearer\s+[A-Za-z0-9\-._~+/]+=*""")
    private val jwtRegex = Regex("""eyJ[A-Za-z0-9_\-]{6,}\.[A-Za-z0-9_\-]{6,}(?:\.[A-Za-z0-9_\-]+)?""")
    private val apiKeyParamRegex = Regex("""(?i)((?:[?&\s]|^)(?:apikey|api_key|token|access_token|secret)=)[^&\s]+""")
    private val authHeaderRegex = Regex("""(?i)(Authorization:\s*)[^\r\n]+""")
    private val emailRegex = Regex("""[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}""")
    private val privatePathRegex = Regex("""/data/(?:user/\d+|data)/[A-Za-z0-9._\-]+""")

    fun sanitize(raw: String): String {
        if (raw.isBlank()) return ""
        return raw
            .replace(bearerRegex, "Bearer [REDACTED]")
            .replace(jwtRegex, "[REDACTED_TOKEN]")
            .replace(apiKeyParamRegex, "$1[REDACTED]")
            .replace(authHeaderRegex, "$1[REDACTED]")
            .replace(emailRegex, "[REDACTED_EMAIL]")
            .replace(privatePathRegex, "/data/[REDACTED_APP]")
    }

    fun encode(entries: List<CrashLogEntry>): String {
        val capped = entries
            .sortedByDescending { it.timestampMs }
            .take(MAX_LOGS)
        val arr = JSONArray()
        capped.forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("timestampMs", entry.timestampMs)
                    put("formattedTime", entry.formattedTime)
                    put("threadName", sanitize(entry.threadName))
                    put("exceptionName", sanitize(entry.exceptionName))
                    put("message", sanitize(entry.message))
                    put("appVersion", entry.appVersion)
                    put("deviceInfo", entry.deviceInfo)
                    put("lastScreen", sanitize(entry.lastScreen))
                    put("stackTrace", sanitize(entry.stackTrace))
                    put("isUnread", entry.isUnread)
                },
            )
        }
        return arr.toString()
    }

    fun decode(rawJson: String): List<CrashLogEntry> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return emptyList()
        return runCatching {
            val arr = JSONArray(trimmed)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").ifBlank { continue }
                    add(
                        CrashLogEntry(
                            id = id,
                            timestampMs = obj.optLong("timestampMs", 0L),
                            formattedTime = obj.optString("formattedTime", ""),
                            threadName = obj.optString("threadName", "main"),
                            exceptionName = obj.optString("exceptionName", "Throwable"),
                            message = obj.optString("message", ""),
                            appVersion = obj.optString("appVersion", ""),
                            deviceInfo = obj.optString("deviceInfo", ""),
                            lastScreen = obj.optString("lastScreen", ""),
                            stackTrace = obj.optString("stackTrace", ""),
                            isUnread = obj.optBoolean("isUnread", false),
                        ),
                    )
                }
            }.sortedByDescending { it.timestampMs }.take(MAX_LOGS)
        }.getOrDefault(emptyList())
    }

    fun formatForShare(entry: CrashLogEntry): String = buildString {
        appendLine("boooqd Crash Report")
        appendLine("================================")
        appendLine("Exception: ${entry.exceptionName}")
        if (entry.message.isNotBlank()) {
            appendLine("Message: ${entry.message}")
        }
        appendLine("Time: ${entry.formattedTime}")
        appendLine("Screen: ${entry.lastScreen.ifBlank { "Unknown" }}")
        appendLine("Thread: ${entry.threadName}")
        appendLine("App: ${entry.appVersion}")
        appendLine("Device: ${entry.deviceInfo}")
        appendLine("--------------------------------")
        appendLine(entry.stackTrace.ifBlank { "(No stack trace captured)" })
    }.trimEnd()
}

/**
 * Process-wide uncaught exception logger that synchronously persists sanitized crash
 * reports to internal storage before delegating to the Android OS crash handler.
 */
object CrashLogStore {
    private const val LOG_FILE_NAME = "boooqd_crash_logs.json"

    private val lock = Any()
    private val installed = AtomicBoolean(false)
    private var previousHandler: Thread.UncaughtExceptionHandler? = null
    private val crashDateFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
    }

    @Volatile
    private var lastScreen: String = "Tab: HOME"

    fun updateLastScreen(screen: String) {
        val clean = screen.trim()
        if (clean.isNotEmpty()) {
            lastScreen = clean.take(120)
        }
    }

    fun currentLastScreen(): String = lastScreen

    fun install(application: Application) {
        if (!installed.compareAndSet(false, true)) return
        val appContext = application.applicationContext ?: application
        previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                recordCrashSync(
                    context = appContext,
                    threadName = thread.name,
                    throwable = throwable,
                )
            }
            val prev = previousHandler
            if (prev != null) {
                prev.uncaughtException(thread, throwable)
            } else {
                android.os.Process.killProcess(android.os.Process.myPid())
            }
        }
    }

    fun recordCrashSync(
        context: Context,
        threadName: String,
        throwable: Throwable,
    ): CrashLogEntry? {
        return runCatching {
            val nowMs = System.currentTimeMillis()
            val formatted = runCatching {
                (crashDateFormat.get() ?: SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)).format(Date(nowMs))
            }.getOrDefault(nowMs.toString())

            val trace = runCatching {
                val sw = StringWriter(2048)
                PrintWriter(sw).use { pw -> throwable.printStackTrace(pw) }
                sw.toString()
            }.getOrDefault("${throwable::class.java.name}: ${throwable.message.orEmpty()}")

            val rootCause = generateSequence(throwable) { it.cause }.lastOrNull() ?: throwable
            val excName = rootCause::class.java.simpleName.ifBlank { rootCause::class.java.name }
            val topMsg = (rootCause.message ?: throwable.message).orEmpty()
            val appVer = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
            val device = "${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"

            val entry = CrashLogEntry(
                id = UUID.randomUUID().toString(),
                timestampMs = nowMs,
                formattedTime = formatted,
                threadName = CrashLogCodec.sanitize(threadName),
                exceptionName = CrashLogCodec.sanitize(excName),
                message = CrashLogCodec.sanitize(topMsg).take(600),
                appVersion = appVer,
                deviceInfo = device,
                lastScreen = CrashLogCodec.sanitize(lastScreen),
                stackTrace = CrashLogCodec.sanitize(trace).take(24_000),
                isUnread = true,
            )

            synchronized(lock) {
                val existing = loadLogsLocked(context)
                val updated = listOf(entry) + existing
                writeLogsLocked(context, updated)
            }
            entry
        }.getOrNull()
    }

    fun recordNonFatalError(
        context: Context,
        sourceTag: String,
        throwable: Throwable,
        markUnread: Boolean = false,
    ): CrashLogEntry? {
        return runCatching {
            val nowMs = System.currentTimeMillis()
            val formatted = runCatching {
                (crashDateFormat.get() ?: SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)).format(Date(nowMs))
            }.getOrDefault(nowMs.toString())

            val trace = runCatching {
                val sw = StringWriter(1024)
                PrintWriter(sw).use { pw -> throwable.printStackTrace(pw) }
                sw.toString()
            }.getOrDefault("${throwable::class.java.name}: ${throwable.message.orEmpty()}")

            val rootCause = generateSequence(throwable) { it.cause }.lastOrNull() ?: throwable
            val rawExcName = rootCause::class.java.simpleName.ifBlank { rootCause::class.java.name }
            val excName = if (sourceTag.isNotBlank()) "$sourceTag · $rawExcName" else rawExcName
            val topMsg = (throwable.message ?: rootCause.message).orEmpty()
            val appVer = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
            val device = "${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"

            val entry = CrashLogEntry(
                id = UUID.randomUUID().toString(),
                timestampMs = nowMs,
                formattedTime = formatted,
                threadName = CrashLogCodec.sanitize(Thread.currentThread().name),
                exceptionName = CrashLogCodec.sanitize(excName),
                message = CrashLogCodec.sanitize(topMsg).take(600),
                appVersion = appVer,
                deviceInfo = device,
                lastScreen = CrashLogCodec.sanitize(lastScreen),
                stackTrace = CrashLogCodec.sanitize(trace).take(24_000),
                isUnread = markUnread,
            )

            synchronized(lock) {
                val existing = loadLogsLocked(context)
                val updated = listOf(entry) + existing
                writeLogsLocked(context, updated)
            }
            entry
        }.getOrNull()
    }

    fun loadLogs(context: Context): List<CrashLogEntry> = synchronized(lock) {
        loadLogsLocked(context)
    }

    fun hasUnreadCrash(context: Context): Boolean = synchronized(lock) {
        loadLogsLocked(context).any { it.isUnread }
    }

    fun latestUnreadCrash(context: Context): CrashLogEntry? = synchronized(lock) {
        loadLogsLocked(context).firstOrNull { it.isUnread }
    }

    fun markAllRead(context: Context) {
        synchronized(lock) {
            val existing = loadLogsLocked(context)
            if (existing.any { it.isUnread }) {
                writeLogsLocked(context, existing.map { it.copy(isUnread = false) })
            }
        }
    }

    fun clearLogs(context: Context) {
        synchronized(lock) {
            runCatching {
                val file = logFile(context)
                if (file.exists()) file.delete()
            }
        }
    }

    private fun logFile(context: Context): File = File(context.filesDir, LOG_FILE_NAME)

    private fun loadLogsLocked(context: Context): List<CrashLogEntry> {
        return runCatching {
            val file = logFile(context)
            if (!file.exists()) return emptyList()
            CrashLogCodec.decode(file.readText(Charsets.UTF_8))
        }.getOrDefault(emptyList())
    }

    private fun writeLogsLocked(context: Context, entries: List<CrashLogEntry>) {
        runCatching {
            val file = logFile(context)
            file.parentFile?.mkdirs()
            val encoded = CrashLogCodec.encode(entries)
            val tmp = File(file.parentFile, "$LOG_FILE_NAME.tmp")
            tmp.writeText(encoded, Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(encoded, Charsets.UTF_8)
                runCatching { tmp.delete() }
            }
        }
    }
}
