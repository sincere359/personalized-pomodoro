package com.pomodoro.paper.service

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process

data class ForegroundResult(
    val packageName: String?,
    val source: String,
    val eventAt: Long,
    val eventsPkg: String?,
    val eventsAt: Long,
    val statsPkg: String?,
    val statsAt: Long,
)

/** 读取当前前台应用：同时查询 queryEvents 与 queryUsageStats，取时间更新者。 */
class ForegroundDetector(private val context: Context) {
    private val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

    fun hasPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= 29) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun detect(now: Long = System.currentTimeMillis()): ForegroundResult {
        var eventsPkg: String? = null
        var eventsAt = 0L
        try {
            val begin = now - 10_000
            val events = usm.queryEvents(begin, now)
            val e = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(e)
                val type = e.eventType
                if (type == UsageEvents.Event.ACTIVITY_RESUMED || type == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                    if (e.timeStamp >= eventsAt) {
                        eventsAt = e.timeStamp
                        eventsPkg = e.packageName
                    }
                }
            }
        } catch (_: Exception) {
        }

        var statsPkg: String? = null
        var statsAt = 0L
        try {
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 60_000, now)
            stats?.forEach { s ->
                if (s.lastTimeUsed > statsAt && s.lastTimeUsed <= now + 1000) {
                    statsAt = s.lastTimeUsed
                    statsPkg = s.packageName
                }
            }
        } catch (_: Exception) {
        }

        val useEvents = eventsPkg != null && (statsPkg == null || eventsAt >= statsAt)
        return if (useEvents) {
            ForegroundResult(eventsPkg, "events", eventsAt, eventsPkg, eventsAt, statsPkg, statsAt)
        } else {
            ForegroundResult(statsPkg, "stats", statsAt, eventsPkg, eventsAt, statsPkg, statsAt)
        }
    }
}
