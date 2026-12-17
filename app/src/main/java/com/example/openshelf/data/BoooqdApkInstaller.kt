package com.example.openshelf.data

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.concurrent.atomic.AtomicInteger

enum class InstallStage {
    IDLE,
    STAGING_APK,
    AWAITING_CONFIRMATION,
    INSTALLING,
    SUCCEEDED,
    FAILED,
}

@Immutable
data class InstallProgressState(
    val stage: InstallStage = InstallStage.IDLE,
    val progress: Float = 0f,
    val sessionId: Int = -1,
    val message: String? = null,
    val pendingConfirmIntent: Intent? = null,
    val canFallbackToSystem: Boolean = false,
)

/**
 * boooqd's built-in in-app APK installer powered by Android [PackageInstaller].
 * Once the user grants `REQUEST_INSTALL_PACKAGES`, updates stage, commit, and track
 * progress right inside the app's own update sheet instead of immediately handing off
 * to an external browser/chooser.
 */
object BoooqdApkInstaller {
    internal const val ACTION_INSTALL_RESULT = "com.example.openshelf.ACTION_INSTALL_UPDATE_RESULT"

    private val _state = MutableStateFlow(InstallProgressState())
    val state: StateFlow<InstallProgressState> = _state.asStateFlow()

    private val nextRequestCode = AtomicInteger(9200)
    private var activeCallback: PackageInstaller.SessionCallback? = null
    private var activePackageInstaller: PackageInstaller? = null

    @Volatile
    private var foregroundUiActive: Boolean = false

    fun setForegroundUiActive(active: Boolean) {
        foregroundUiActive = active
    }

    fun reset() {
        unregisterSessionCallback()
        _state.value = InstallProgressState()
    }

    fun consumePendingConfirmIntent(): Intent? = synchronized(this) {
        val current = _state.value
        val intent = current.pendingConfirmIntent ?: return null
        _state.value = current.copy(pendingConfirmIntent = null)
        intent
    }

    fun clearPendingConfirmIntent() {
        consumePendingConfirmIntent()
    }

    fun markConfirmationLaunchFailed(reason: String? = null) {
        unregisterSessionCallback()
        val cur = _state.value
        _state.value = InstallProgressState(
            stage = InstallStage.FAILED,
            progress = 0f,
            sessionId = cur.sessionId,
            message = reason?.takeIf { it.isNotBlank() }
                ?: "Could not open Android package installer confirmation.",
            canFallbackToSystem = true,
        )
    }

    private fun unregisterSessionCallback() {
        val pi = activePackageInstaller
        val cb = activeCallback
        if (pi != null && cb != null) {
            runCatching { pi.unregisterSessionCallback(cb) }
        }
        activeCallback = null
        activePackageInstaller = null
    }

    suspend fun installApk(
        context: Context,
        apkFile: File,
        isBn: Boolean = false,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        runCatching {
            check(apkFile.exists() && apkFile.length() > 100_000L) {
                if (isBn) "ডাউনলোড করা APK ফাইলটি পাওয়া যায়নি।" else "Downloaded APK file is missing."
            }
            check(AppUpdateChecker.canRequestPackageInstalls(appContext)) {
                if (isBn) "অ্যাপ ইনস্টলের অনুমতি চালু করা নেই।" else "Install permission is not granted yet."
            }

            unregisterSessionCallback()
            _state.value = InstallProgressState(
                stage = InstallStage.STAGING_APK,
                progress = 0.04f,
                message = if (isBn) "আপডেট প্যাকেজ প্রস্তুত করা হচ্ছে..." else "Preparing update package...",
            )

            val packageInstaller = appContext.packageManager.packageInstaller
            runCatching {
                packageInstaller.mySessions.forEach { info ->
                    val isSealed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) info.isSealed else false
                    if (!info.isActive && !isSealed) {
                        runCatching { packageInstaller.abandonSession(info.sessionId) }
                    }
                }
            }

            val params = PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL,
            ).apply {
                setAppPackageName(appContext.packageName)
                setSize(apkFile.length())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    setInstallReason(PackageManager.INSTALL_REASON_USER)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val isSelfInstaller = runCatching {
                        appContext.packageManager
                            .getInstallSourceInfo(appContext.packageName)
                            .installingPackageName == appContext.packageName
                    }.getOrDefault(false)
                    setRequireUserAction(
                        if (isSelfInstaller) {
                            PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED
                        } else {
                            PackageInstaller.SessionParams.USER_ACTION_REQUIRED
                        },
                    )
                }
            }

            val sessionId = packageInstaller.createSession(params)
            val callback = object : PackageInstaller.SessionCallback() {
                override fun onCreated(sid: Int) {}
                override fun onBadgingChanged(sid: Int) {}
                override fun onActiveChanged(sid: Int, active: Boolean) {}

                override fun onProgressChanged(sid: Int, progress: Float) {
                    if (sid != sessionId) return
                    val cur = _state.value
                    if (cur.stage == InstallStage.INSTALLING ||
                        cur.stage == InstallStage.STAGING_APK ||
                        cur.stage == InstallStage.AWAITING_CONFIRMATION
                    ) {
                        val mapped = (0.35f + progress.coerceIn(0f, 1f) * 0.65f).coerceIn(0.35f, 0.99f)
                        _state.value = cur.copy(
                            stage = InstallStage.INSTALLING,
                            progress = maxOf(cur.progress, mapped),
                            sessionId = sid,
                        )
                    }
                }

                override fun onFinished(sid: Int, success: Boolean) {
                    if (sid != sessionId) return
                    val cur = _state.value
                    if (success && cur.stage != InstallStage.FAILED) {
                        _state.value = cur.copy(
                            stage = InstallStage.SUCCEEDED,
                            progress = 1f,
                            pendingConfirmIntent = null,
                        )
                    }
                }
            }

            activePackageInstaller = packageInstaller
            activeCallback = callback
            withContext(Dispatchers.Main) {
                packageInstaller.registerSessionCallback(callback, Handler(Looper.getMainLooper()))
            }

            _state.value = _state.value.copy(sessionId = sessionId)

            var session: PackageInstaller.Session? = null
            try {
                session = packageInstaller.openSession(sessionId)
                val totalBytes = apkFile.length().coerceAtLeast(1L)
                val buffer = ByteArray(128 * 1024)
                var copied = 0L
                var lastTick = 0L

                session.openWrite("base.apk", 0L, totalBytes).use { out ->
                    FileInputStream(apkFile).use { input ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            out.write(buffer, 0, read)
                            copied += read
                            val now = System.currentTimeMillis()
                            if (now - lastTick >= 60L) {
                                lastTick = now
                                val frac = (copied.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                _state.value = _state.value.copy(
                                    stage = InstallStage.STAGING_APK,
                                    progress = (0.04f + frac * 0.30f).coerceIn(0.04f, 0.34f),
                                )
                            }
                        }
                    }
                    session.fsync(out)
                }

                _state.value = _state.value.copy(
                    stage = InstallStage.INSTALLING,
                    progress = 0.36f,
                    message = if (isBn) "ইনস্টল শুরু হচ্ছে..." else "Installing update...",
                )

                val resultIntent = Intent(appContext, UpdateInstallReceiver::class.java).apply {
                    action = ACTION_INSTALL_RESULT
                    putExtra(PackageInstaller.EXTRA_SESSION_ID, sessionId)
                }
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
                val pendingIntent = PendingIntent.getBroadcast(
                    appContext,
                    nextRequestCode.incrementAndGet(),
                    resultIntent,
                    flags,
                )

                session.commit(pendingIntent.intentSender)
            } catch (t: Throwable) {
                runCatching { session?.abandon() }
                runCatching { packageInstaller.abandonSession(sessionId) }
                unregisterSessionCallback()
                _state.value = InstallProgressState(
                    stage = InstallStage.FAILED,
                    progress = 0f,
                    sessionId = sessionId,
                    message = t.message?.takeIf { it.isNotBlank() }
                        ?: if (isBn) "অ্যাপ ইনস্টলার চালু করা যায়নি।" else "Couldn't start update installation.",
                    canFallbackToSystem = true,
                )
                throw t
            } finally {
                runCatching { session?.close() }
            }
        }
    }

    internal fun handleReceiverResult(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, Int.MIN_VALUE)
        val sessionId = intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1)
        val rawMsg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()

        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmIntent = extractParcelableIntent(intent, Intent.EXTRA_INTENT)
                if (confirmIntent != null) {
                    if (foregroundUiActive) {
                        // Let the foreground AppUpdateAvailableDialog launch confirmIntent once
                        // from its Activity context so PackageInstaller is never opened twice
                        // or pushed into a separate NEW_TASK that backs the user out.
                        _state.value = _state.value.copy(
                            stage = InstallStage.AWAITING_CONFIRMATION,
                            sessionId = sessionId,
                            pendingConfirmIntent = confirmIntent,
                            message = "Please confirm to finish installing the update.",
                        )
                    } else {
                        val launched = runCatching {
                            val launchCopy = Intent(confirmIntent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(launchCopy)
                            true
                        }.getOrDefault(false)
                        _state.value = _state.value.copy(
                            stage = InstallStage.AWAITING_CONFIRMATION,
                            sessionId = sessionId,
                            pendingConfirmIntent = if (launched) null else confirmIntent,
                            message = "Please confirm to finish installing the update.",
                        )
                    }
                } else {
                    unregisterSessionCallback()
                    _state.value = InstallProgressState(
                        stage = InstallStage.FAILED,
                        sessionId = sessionId,
                        message = "Android did not provide an update confirmation dialog.",
                        canFallbackToSystem = true,
                    )
                }
            }

            PackageInstaller.STATUS_SUCCESS -> {
                unregisterSessionCallback()
                _state.value = InstallProgressState(
                    stage = InstallStage.SUCCEEDED,
                    progress = 1f,
                    sessionId = sessionId,
                    message = "Update installed successfully.",
                )
            }

            PackageInstaller.STATUS_FAILURE_ABORTED -> {
                unregisterSessionCallback()
                _state.value = InstallProgressState(
                    stage = InstallStage.FAILED,
                    progress = 0f,
                    sessionId = sessionId,
                    message = "Installation was cancelled. Tap Retry to install anytime.",
                    canFallbackToSystem = false,
                )
            }

            PackageInstaller.STATUS_FAILURE_CONFLICT -> {
                unregisterSessionCallback()
                _state.value = InstallProgressState(
                    stage = InstallStage.FAILED,
                    progress = 0f,
                    sessionId = sessionId,
                    message = "App signature differs from your installed version. Please uninstall your current boooqd app first, then install this update.",
                    canFallbackToSystem = false,
                )
            }

            PackageInstaller.STATUS_FAILURE_STORAGE -> {
                unregisterSessionCallback()
                _state.value = InstallProgressState(
                    stage = InstallStage.FAILED,
                    progress = 0f,
                    sessionId = sessionId,
                    message = "Not enough storage space to install this update.",
                    canFallbackToSystem = false,
                )
            }

            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> {
                unregisterSessionCallback()
                _state.value = InstallProgressState(
                    stage = InstallStage.FAILED,
                    progress = 0f,
                    sessionId = sessionId,
                    message = "This update package isn't compatible with your device.",
                    canFallbackToSystem = true,
                )
            }

            PackageInstaller.STATUS_FAILURE_BLOCKED,
            PackageInstaller.STATUS_FAILURE_INVALID,
            PackageInstaller.STATUS_FAILURE,
            -> {
                unregisterSessionCallback()
                val human = when {
                    rawMsg.contains("signature", ignoreCase = true) ||
                        rawMsg.contains("signatures", ignoreCase = true) ->
                        "App signature mismatch — please uninstall the older app first."
                    rawMsg.contains("downgrade", ignoreCase = true) ->
                        "A newer or equal version is already installed."
                    rawMsg.isNotBlank() ->
                        "Installation could not finish ($rawMsg)."
                    else ->
                        "Installation could not finish. Please try again."
                }
                _state.value = InstallProgressState(
                    stage = InstallStage.FAILED,
                    progress = 0f,
                    sessionId = sessionId,
                    message = human,
                    canFallbackToSystem = true,
                )
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun extractParcelableIntent(source: Intent, key: String): Intent? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            source.getParcelableExtra(key, Intent::class.java)
        } else {
            source.getParcelableExtra(key)
        }
    }
}

class UpdateInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == BoooqdApkInstaller.ACTION_INSTALL_RESULT) {
            BoooqdApkInstaller.handleReceiverResult(context.applicationContext, intent)
        }
    }
}
