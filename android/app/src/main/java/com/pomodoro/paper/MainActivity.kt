package com.pomodoro.paper

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pomodoro.paper.data.SettingsState
import com.pomodoro.paper.ui.AppRoot
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_OPEN_END = "open_end"
        const val EXTRA_OPEN_FOCUS = "open_focus"
        const val EXTRA_ABANDON_CONFIRM = "abandon_confirm"
    }

    private val app by lazy { application as PomodoroApp }
    private val navEvents = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        app.session.onMainActivityColdStart()
        handleIntent(intent)

        setContent {
            val settingsOrNull by app.prefs.flow.collectAsStateWithLifecycle(initialValue = null)
            val sessionUi by app.session.ui.collectAsStateWithLifecycle()
            val settings = settingsOrNull ?: SettingsState()
            val systemDark = isSystemInDarkTheme()
            val dark = when (settings.theme) {
                "dark" -> true
                "light" -> false
                else -> systemDark
            }

            // 状态栏 / 导航栏图标深浅
            LaunchedEffect(dark) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }

            // 结束提醒页：锁屏上显示并点亮屏幕；专注/休息页按设置保持常亮
            LaunchedEffect(sessionUi.active, sessionUi.pending, settings.keepOn) {
                if (sessionUi.pending != null) {
                    setShowWhenLocked(true)
                    setTurnScreenOn(true)
                } else {
                    setShowWhenLocked(false)
                    setTurnScreenOn(false)
                }
                if (sessionUi.active && settings.keepOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            AppRoot(
                app = app,
                settingsOrNull = settingsOrNull,
                navEvents = navEvents,
                onNavEventConsumed = { navEvents.value = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        when {
            intent.getBooleanExtra(EXTRA_ABANDON_CONFIRM, false) -> {
                intent.removeExtra(EXTRA_ABANDON_CONFIRM)
                navEvents.value = "abandon_confirm"
            }
            intent.getBooleanExtra(EXTRA_OPEN_END, false) -> {
                intent.removeExtra(EXTRA_OPEN_END)
                navEvents.value = "open_end"
            }
            intent.getBooleanExtra(EXTRA_OPEN_FOCUS, false) -> {
                intent.removeExtra(EXTRA_OPEN_FOCUS)
                navEvents.value = "open_focus"
            }
        }
    }
}
