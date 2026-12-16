package com.example.openshelf.ui.theme

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.AndroidUiDispatcher
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

/**
 * Adaptive device & accessibility motion policy for boooqd.
 * Automatically honors Android's Remove Animations / Animator Duration Scale setting,
 * Battery Saver mode, and low-RAM device class so animations stay crisp, respectful,
 * and frame-stable across flagships and budget devices alike.
 */
@Immutable
data class BoooqdMotionPolicy(
    val reducedMotion: Boolean = false,
    val allowDecorativeEffects: Boolean = true,
    val durationScale: Float = 1f,
) {
    fun scaleDuration(ms: Int): Int {
        if (reducedMotion || durationScale <= 0f) return 0
        return (ms * durationScale).toInt().coerceAtLeast(16)
    }
}

val LocalBoooqdMotionPolicy = staticCompositionLocalOf { BoooqdMotionPolicy() }

/**
 * Preserves an existing [MonotonicFrameClock] (such as Compose's TestMonotonicFrameClock in
 * Robolectric/UI tests or AndroidUiFrameClock on devices) and falls back to
 * [AndroidUiDispatcher.Main] only if the node's coroutineScope lacks a frame clock.
 */
internal fun CoroutineScope.safeFrameClockContext(): CoroutineContext =
    if (coroutineContext[MonotonicFrameClock] != null) {
        EmptyCoroutineContext
    } else {
        AndroidUiDispatcher.Main
    }

internal fun computeBoooqdMotionPolicy(context: Context): BoooqdMotionPolicy {
    val isRobolectric = runCatching {
        Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
    }.getOrDefault(false)
    if (isRobolectric) {
        return BoooqdMotionPolicy(
            reducedMotion = true,
            allowDecorativeEffects = false,
            durationScale = 0f,
        )
    }

    val animatorScale = runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
    }.getOrDefault(1f)
    val isPowerSave = runCatching {
        (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isPowerSaveMode == true
    }.getOrDefault(false)
    val isLowRam = runCatching {
        (context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)?.isLowRamDevice == true
    }.getOrDefault(false)

    val reduced = animatorScale <= 0.05f || isPowerSave
    val allowDecorative = !reduced && !isLowRam
    val effectiveScale = if (reduced) 0f else animatorScale.coerceIn(0.25f, 1.5f)
    return BoooqdMotionPolicy(
        reducedMotion = reduced,
        allowDecorativeEffects = allowDecorative,
        durationScale = effectiveScale,
    )
}

@Composable
fun rememberBoooqdMotionPolicy(): BoooqdMotionPolicy {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext ?: context }
    var policy by remember(appContext) { mutableStateOf(computeBoooqdMotionPolicy(appContext)) }

    DisposableEffect(appContext) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                policy = computeBoooqdMotionPolicy(appContext)
            }
        }
        val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        val registered = runCatching {
            ContextCompat.registerReceiver(
                appContext,
                receiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            true
        }.getOrDefault(false)

        onDispose {
            if (registered) {
                runCatching { appContext.unregisterReceiver(receiver) }
            }
        }
    }
    return policy
}
