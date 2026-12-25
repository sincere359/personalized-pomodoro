package com.pomodoro.paper.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

/** 精确闹钟兜底：到点拉起前台服务，由 SessionManager 结束本段并展示结束提醒。 */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        try {
            val i = Intent(context, PomodoroService::class.java).apply {
                action = PomodoroService.ACTION_ALARM_FIRED
            }
            ContextCompat.startForegroundService(context, i)
        } catch (_: Exception) {
        }
    }
}
