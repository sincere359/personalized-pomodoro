package com.pomodoro.paper.service

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.ServiceCompat
import com.pomodoro.paper.PomodoroApp

/** 计时、环境音与封锁的统一前台服务。状态与逻辑由 SessionManager 承载，服务负责前台存活与通知。 */
class PomodoroService : Service() {

    private val session get() = (application as PomodoroApp).session

    override fun onCreate() {
        super.onCreate()
        NotificationHelper(this).ensureChannels()
        session.onServiceCreated()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START
        val notif = session.buildForegroundNotification()
        try {
            ServiceCompat.startForeground(
                this,
                NotificationHelper.NOTIF_TIMER,
                notif,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE or
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            )
        } catch (e: Exception) {
            android.util.Log.w("PomodoroService", "startForeground failed", e)
        }
        session.onServiceStart(action)
        return START_STICKY
    }

    override fun onDestroy() {
        session.onServiceDestroyed()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.pomodoro.paper.action.START"
        const val ACTION_PAUSE = "com.pomodoro.paper.action.PAUSE"
        const val ACTION_RESUME = "com.pomodoro.paper.action.RESUME"
        const val ACTION_ABANDON = "com.pomodoro.paper.action.ABANDON"
        const val ACTION_SKIP_BREAK = "com.pomodoro.paper.action.SKIP_BREAK"
        const val ACTION_START_BREAK = "com.pomodoro.paper.action.START_BREAK"
        const val ACTION_START_NEXT = "com.pomodoro.paper.action.START_NEXT"
        const val ACTION_SKIP_BREAK_FROM_END = "com.pomodoro.paper.action.SKIP_BREAK_FROM_END"
        const val ACTION_LATER = "com.pomodoro.paper.action.LATER"
        const val ACTION_RESUME_AUDIO = "com.pomodoro.paper.action.RESUME_AUDIO"
        const val ACTION_ALARM_FIRED = "com.pomodoro.paper.action.ALARM_FIRED"
    }
}
