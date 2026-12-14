package com.englishlearning.app.usage

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

data class MeasuredDayUsage(
    val date: String,
    val appMinutes: Int,
    val phoneMinutes: Int
)

@Singleton
class ScreenTimeTracker @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun createUsageAccessIntent(): Intent {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (intent.resolveActivity(context.packageManager) != null) {
            intent
        } else {
            Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    fun queryTodayAndRecentDays(daysBack: Int = 14): List<MeasuredDayUsage> {
        if (!hasUsageStatsPermission()) return emptyList()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return emptyList()
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val result = mutableListOf<MeasuredDayUsage>()

        // Today: accurate event-level foreground tracking from 00:00 to now
        val startOfToday = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val nowMs = System.currentTimeMillis()
        val todayPair = measureDayWithEvents(usm, startOfToday, nowMs)
        result.add(MeasuredDayUsage(today.toString(), todayPair.first, todayPair.second))

        // Past days: queryUsageStats daily buckets
        for (offset in 1 until daysBack) {
            val d = today.minusDays(offset.toLong())
            val startMs = d.atStartOfDay(zone).toInstant().toEpochMilli()
            val endMs = d.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1L
            val pair = measureDayWithEvents(usm, startMs, endMs)
            if (pair.first > 0 || pair.second > 0) {
                result.add(MeasuredDayUsage(d.toString(), pair.first, pair.second))
            }
        }
        return result
    }

    private fun measureDayWithEvents(
        usm: UsageStatsManager,
        startMs: Long,
        endMs: Long
    ): Pair<Int, Int> {
        if (endMs <= startMs) return 0 to 0
        return try {
            val events = usm.queryEvents(startMs, endMs)
            val event = UsageEvents.Event()
            val activeStarts = mutableMapOf<String, Long>()
            var appTotalMs = 0L
            var phoneTotalMs = 0L
            val myPkg = context.packageName

            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val pkg = event.packageName ?: continue
                val key = "$pkg#${event.className ?: ""}"
                when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED,
                    @Suppress("DEPRECATION")
                    UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                        activeStarts[key] = event.timeStamp
                    }
                    UsageEvents.Event.ACTIVITY_PAUSED,
                    @Suppress("DEPRECATION")
                    UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                        val started = activeStarts.remove(key)
                        if (started != null && event.timeStamp >= started) {
                            val delta = (event.timeStamp - started).coerceAtMost(4 * 3600_000L)
                            phoneTotalMs += delta
                            if (pkg == myPkg) appTotalMs += delta
                        }
                    }
                }
            }
            // Close any still-foreground activity up to endMs
            for ((key, started) in activeStarts) {
                if (endMs > started) {
                    val delta = (endMs - started).coerceAtMost(4 * 3600_000L)
                    phoneTotalMs += delta
                    if (key.startsWith("$myPkg#")) appTotalMs += delta
                }
            }

            // Fallback to queryUsageStats if events are empty for older days
            if (phoneTotalMs == 0L) {
                val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startMs, endMs)
                if (!stats.isNullOrEmpty()) {
                    for (s in stats) {
                        val firstDay = Instant.ofEpochMilli(s.firstTimeStamp)
                            .atZone(ZoneId.systemDefault()).toLocalDate()
                        val targetDay = Instant.ofEpochMilli(startMs)
                            .atZone(ZoneId.systemDefault()).toLocalDate()
                        if (firstDay == targetDay || s.lastTimeStamp in startMs..endMs) {
                            phoneTotalMs += s.totalTimeInForeground
                            if (s.packageName == myPkg) appTotalMs += s.totalTimeInForeground
                        }
                    }
                }
            }

            val appMin = (appTotalMs / 60_000L).toInt().coerceIn(0, 24 * 60)
            val phoneMin = (phoneTotalMs / 60_000L).toInt().coerceIn(appMin, 24 * 60)
            appMin to phoneMin
        } catch (_: Exception) {
            0 to 0
        }
    }
}
