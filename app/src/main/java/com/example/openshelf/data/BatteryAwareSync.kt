package com.example.openshelf.data

import android.content.Context
import android.net.ConnectivityManager
import android.os.BatteryManager
import android.os.PowerManager
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.openshelf.model.BookSort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * Evaluates system battery saver, charge level, and background data restriction
 * policies so background catalog pre-warming and update checks stay gentle on battery.
 */
object BatteryAwarePolicy {

    fun isPowerSaveMode(context: Context): Boolean = runCatching {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        pm?.isPowerSaveMode == true
    }.getOrDefault(false)

    fun isBatteryLow(context: Context): Boolean = runCatching {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager ?: return false
        val capacity = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val isCharging = bm.isCharging
        capacity in 1..15 && !isCharging
    }.getOrDefault(false)

    fun isBackgroundDataRestricted(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        cm.isActiveNetworkMetered &&
            cm.restrictBackgroundStatus == ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED
    }.getOrDefault(false)

    fun shouldRunBackgroundWork(context: Context): Boolean =
        !isPowerSaveMode(context) &&
            !isBatteryLow(context) &&
            !isBackgroundDataRestricted(context)

    fun shouldRunStartupPrefetch(context: Context): Boolean =
        !isPowerSaveMode(context) && !isBatteryLow(context)
}

class CatalogBackgroundSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        if (!BatteryAwarePolicy.shouldRunBackgroundWork(applicationContext)) {
            return@withContext Result.success()
        }

        val store = LocalShelfStore(applicationContext)
        val api = OpenShelfApiClient(applicationContext.cacheDir)

        val synced = runCatching {
            val existing = store.loadHomeSnapshot()
            coroutineScope {
                val trendingDef = async {
                    runCatching { api.fetchBooks(sort = BookSort.POPULAR, limit = 10, offset = 0) }
                        .getOrDefault(existing?.trending.orEmpty())
                }
                val newestDef = async {
                    runCatching { api.fetchBooks(sort = BookSort.NEWEST, limit = 10, offset = 0) }
                        .getOrDefault(existing?.newest.orEmpty())
                }
                val catsDef = async {
                    runCatching { api.fetchCategories() }
                        .getOrDefault(existing?.categories.orEmpty())
                }
                val reqsDef = async {
                    runCatching { api.fetchBookRequests(limit = 16) }
                        .getOrDefault(existing?.requests.orEmpty())
                }
                val updateDef = async {
                    if (AppUpdateChecker.isConfigured()) {
                        runCatching { AppUpdateChecker.checkLatestRelease(applicationContext) }
                    }
                }

                val trending = trendingDef.await()
                val newest = newestDef.await()
                val categories = catsDef.await()
                val requests = reqsDef.await()
                updateDef.await()

                if (trending.isNotEmpty() || newest.isNotEmpty()) {
                    store.saveHomeSnapshot(
                        LocalShelfStore.HomeCatalogSnapshot(
                            trending = trending,
                            newest = newest,
                            categories = categories,
                            collections = existing?.collections.orEmpty(),
                            requests = requests,
                        ),
                    )
                }
            }
        }

        if (synced.isSuccess) {
            Result.success()
        } else if (runAttemptCount < 2) {
            Result.retry()
        } else {
            Result.success()
        }
    }
}

object BatteryAwareSyncScheduler {
    private const val UNIQUE_WORK_NAME = "boooqd_battery_aware_sync"

    fun schedulePeriodicSync(context: Context) {
        runCatching {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build()

            val request = PeriodicWorkRequestBuilder<CatalogBackgroundSyncWorker>(
                6,
                TimeUnit.HOURS,
                1,
                TimeUnit.HOURS,
            )
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
