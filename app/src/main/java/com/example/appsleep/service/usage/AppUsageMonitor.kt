package com.example.appsleep.service.usage

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.os.Build
import com.example.appsleep.domain.model.AppUsageSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppUsageMonitor(
    private val usageStatsManager: UsageStatsManager
) {

    private val lock = Any()
    private val lastForegroundByPackage = mutableMapOf<String, Long>()
    private val lastBackgroundByPackage = mutableMapOf<String, Long>()

    private var lastProcessedTimestamp: Long = 0L
    private var currentForegroundPackage: String? = null
    private var currentForegroundAt: Long = 0L

    suspend fun getSnapshot(packageName: String): AppUsageSnapshot = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()

        synchronized(lock) {
            val start = if (lastProcessedTimestamp == 0L) {
                now - INITIAL_BOOTSTRAP_LOOKBACK_MILLIS
            } else {
                (lastProcessedTimestamp - OVERLAP_MILLIS).coerceAtLeast(0L)
            }

            ingestEvents(start, now)
            lastProcessedTimestamp = now

            val lastForegroundAt = lastForegroundByPackage[packageName]
            val lastBackgroundAt = lastBackgroundByPackage[packageName]
            val usageStats = usageStatsManager.queryAndAggregateUsageStats(
                now - USAGE_STATS_LOOKBACK_MILLIS,
                now
            )[packageName]

            val lastTimeUsedAt = listOfNotNull(
                usageStats?.lastTimeUsed,
                lastForegroundAt,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) usageStats?.lastTimeVisible else null
            ).maxOrNull()

            val isForegroundFromGlobalTracker = currentForegroundPackage == packageName
            val isForegroundFromOwnEvents =
                lastForegroundAt != null &&
                    (lastBackgroundAt == null || lastForegroundAt >= lastBackgroundAt) &&
                    (currentForegroundPackage == null || currentForegroundPackage == packageName)

            AppUsageSnapshot(
                packageName = packageName,
                isForeground = isForegroundFromGlobalTracker || isForegroundFromOwnEvents,
                lastTimeUsedAt = lastTimeUsedAt,
                lastForegroundAt = lastForegroundAt,
                lastBackgroundAt = lastBackgroundAt
            )
        }
    }

    private fun ingestEvents(start: Long, end: Long) {
        val usageEvents = usageStatsManager.queryEvents(start, end)
        val event = UsageEvents.Event()

        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(event)
            val packageName = event.packageName ?: continue

            // There is no perfect "app closed" callback for third-party apps.
            // We reconstruct the last package that truly took foreground across
            // the whole device. This is more stable for apps like WhatsApp,
            // where internal activity transitions can emit stop/pause events
            // that do not mean the user actually left the app.
            when (event.eventType) {
                UsageEvents.Event.MOVE_TO_FOREGROUND,
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    lastForegroundByPackage[packageName] = maxOf(
                        lastForegroundByPackage[packageName] ?: 0L,
                        event.timeStamp
                    )
                    if (event.timeStamp >= currentForegroundAt) {
                        currentForegroundPackage = packageName
                        currentForegroundAt = event.timeStamp
                    }
                }

                UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                    lastBackgroundByPackage[packageName] = maxOf(
                        lastBackgroundByPackage[packageName] ?: 0L,
                        event.timeStamp
                    )
                    if (currentForegroundPackage == packageName &&
                        event.timeStamp >= currentForegroundAt
                    ) {
                        currentForegroundPackage = null
                    }
                }
            }
        }
    }

    private companion object {
        const val INITIAL_BOOTSTRAP_LOOKBACK_MILLIS = 60 * 60 * 1000L
        const val USAGE_STATS_LOOKBACK_MILLIS = 24 * 60 * 60 * 1000L
        const val OVERLAP_MILLIS = 1_000L
    }
}
