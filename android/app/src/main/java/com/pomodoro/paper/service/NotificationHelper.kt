package com.pomodoro.paper.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.pomodoro.paper.MainActivity
import com.pomodoro.paper.R

class NotificationHelper(private val context: Context) {

    private val nm = context.getSystemService(NotificationManager::class.java)

    fun ensureChannels() {
        val timer = NotificationChannel(CH_TIMER, "计时状态", NotificationManager.IMPORTANCE_LOW).apply {
            description = "专注与休息期间的常驻计时通知"
            setShowBadge(false)
        }
        val alert = NotificationChannel(CH_ALERT, "结束提醒", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "专注完成与休息结束提醒"
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setSound(null, null)
            enableVibration(false)
            setShowBadge(true)
        }
        val reminder = NotificationChannel(CH_REMINDER, "暂停与音频提醒", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "暂停满 30 分钟提醒、环境音被暂停提醒"
        }
        nm.createNotificationChannel(timer)
        nm.createNotificationChannel(alert)
        nm.createNotificationChannel(reminder)
    }

    private fun contentIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context, 100, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun serviceAction(action: String, requestCode: Int, extra: String? = null): PendingIntent {
        val intent = Intent(context, PomodoroService::class.java).apply {
            this.action = action
            if (extra != null) putExtra("arg", extra)
        }
        return PendingIntent.getService(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun buildTimerNotification(
        title: String,
        text: String,
        progress: Int,
        actions: List<Pair<String, String>>, // label to action
    ): Notification {
        val b = NotificationCompat.Builder(context, CH_TIMER)
            .setSmallIcon(R.drawable.ic_stat_tomato)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(contentIntent())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setProgress(100, progress.coerceIn(0, 100), false)
        actions.forEachIndexed { i, (label, action) ->
            b.addAction(0, label, serviceAction(action, 200 + i))
        }
        return b.build()
    }

    fun buildPendingNotification(
        title: String,
        text: String,
        actions: List<Pair<String, String>>,
        fullScreen: Boolean,
        requestCodeBase: Int = 300,
    ): Notification {
        val b = NotificationCompat.Builder(context, CH_ALERT)
            .setSmallIcon(R.drawable.ic_stat_tomato)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(contentIntent())
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setSilent(true)
        actions.forEachIndexed { i, (label, action) ->
            b.addAction(0, label, serviceAction(action, requestCodeBase + i))
        }
        if (fullScreen) {
            val fsIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN_END, true)
            }
            val fs = PendingIntent.getActivity(
                context, 400, fsIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            b.setFullScreenIntent(fs, true)
        }
        return b.build()
    }

    fun buildPauseReminder(): Notification {
        return NotificationCompat.Builder(context, CH_REMINDER)
            .setSmallIcon(R.drawable.ic_stat_tomato)
            .setContentTitle("已暂停 30 分钟")
            .setContentText("继续或放弃")
            .setContentIntent(contentIntent())
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
    }

    fun buildAudioPaused(): Notification {
        val resume = serviceAction(PomodoroService.ACTION_RESUME_AUDIO, 500)
        return NotificationCompat.Builder(context, CH_REMINDER)
            .setSmallIcon(R.drawable.ic_stat_tomato)
            .setContentTitle("环境音已暂停")
            .setContentText("点击继续")
            .setContentIntent(contentIntent())
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .addAction(0, "继续", resume)
            .build()
    }

    fun notifyTimer(n: Notification) {
        nm.notify(NOTIF_TIMER, n)
    }

    fun cancelTimer() {
        nm.cancel(NOTIF_TIMER)
    }

    fun notifyPauseReminder() {
        nm.notify(NOTIF_PAUSE_REMINDER, buildPauseReminder())
    }

    fun notifyAudioPaused() {
        nm.notify(NOTIF_AUDIO_PAUSED, buildAudioPaused())
    }

    fun cancelAudioPaused() {
        nm.cancel(NOTIF_AUDIO_PAUSED)
    }

    companion object {
        const val CH_TIMER = "timer"
        const val CH_ALERT = "alert"
        const val CH_REMINDER = "reminder"
        const val NOTIF_TIMER = 1001
        const val NOTIF_PAUSE_REMINDER = 1002
        const val NOTIF_AUDIO_PAUSED = 1003
    }
}
