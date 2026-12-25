package com.pomodoro.paper.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pomodoro.paper.PomodoroApp
import com.pomodoro.paper.R
import com.pomodoro.paper.data.SettingsState
import com.pomodoro.paper.domain.Track
import com.pomodoro.paper.ui.components.LocalToast
import com.pomodoro.paper.ui.components.bodyStyle
import com.pomodoro.paper.ui.theme.LocalPaper
import com.pomodoro.paper.ui.theme.PaperTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private enum class FullScreen { TABS, ONBOARDING, FOCUS, END, PERMISSION_CENTER, PERMISSION_GUIDE, APP_PICKER }

@Composable
fun AppRoot(
    app: PomodoroApp,
    settingsOrNull: SettingsState?,
    navEvents: StateFlow<String?>,
    onNavEventConsumed: () -> Unit,
) {
    val settings = settingsOrNull ?: SettingsState()
    PaperTheme(settings) {
        val p = LocalPaper.current
        if (settingsOrNull == null) {
            Box(Modifier.fillMaxSize().background(p.bg))
            return@PaperTheme
        }

        val sessionUi by app.session.ui.collectAsStateWithLifecycle()
        val tasks by app.repo.tasks.collectAsStateWithLifecycle(initialValue = emptyList())
        val sessions by app.repo.sessions.collectAsStateWithLifecycle(initialValue = emptyList())
        val combos by app.repo.combos.collectAsStateWithLifecycle(initialValue = emptyList())
        val rules by app.repo.blockRules.collectAsStateWithLifecycle(initialValue = emptyList())
        val navEvent by navEvents.collectAsStateWithLifecycle()

        val scope = rememberCoroutineScope()
        val context = androidx.compose.ui.platform.LocalContext.current
        val showToast: (String) -> Unit = remember(context) {
            { msg -> android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show() }
        }

        val draft = remember { HomeDraft() }
        var tab by remember { mutableIntStateOf(0) }
        var fullScreen by remember { mutableStateOf(FullScreen.TABS) }
        var pickerType by remember { mutableStateOf("allow") }
        var requestAbandonConfirm by remember { mutableStateOf(false) }
        var tasksResetSignal by remember { mutableIntStateOf(0) }
        var bootstrapped by remember { mutableStateOf(false) }

        // 冷启动首屏路由
        LaunchedEffect(settingsOrNull, sessionUi.active, sessionUi.pending) {
            if (!bootstrapped) {
                bootstrapped = true
                fullScreen = when {
                    sessionUi.pending != null -> FullScreen.END
                    !settings.onboardingDone -> FullScreen.ONBOARDING
                    sessionUi.active -> FullScreen.FOCUS
                    else -> FullScreen.TABS
                }
            }
        }

        // 结束提醒待选择出现时强制进入结束页；选择完成后按状态切换
        LaunchedEffect(sessionUi.pending) {
            if (sessionUi.pending != null && fullScreen != FullScreen.ONBOARDING) {
                fullScreen = FullScreen.END
            }
        }
        LaunchedEffect(sessionUi.active, sessionUi.pending) {
            if (!sessionUi.active && sessionUi.pending == null) {
                if (fullScreen == FullScreen.FOCUS || fullScreen == FullScreen.END) fullScreen = FullScreen.TABS
            } else if (fullScreen == FullScreen.END && sessionUi.pending == null) {
                fullScreen = FullScreen.FOCUS
            }
        }

        // 来自通知 / 遮罩 / 启动 Intent 的导航事件
        LaunchedEffect(navEvent) {
            when (navEvent) {
                "open_focus" -> {
                    if (sessionUi.pending != null) fullScreen = FullScreen.END
                    else if (sessionUi.active) fullScreen = FullScreen.FOCUS
                }
                "open_end" -> {
                    if (sessionUi.pending != null) fullScreen = FullScreen.END
                    else if (sessionUi.active) fullScreen = FullScreen.FOCUS
                }
                "abandon_confirm" -> {
                    if (sessionUi.active && !sessionUi.isBreak) {
                        fullScreen = FullScreen.FOCUS
                        requestAbandonConfirm = true
                    }
                }
                "settings" -> {
                    fullScreen = FullScreen.TABS
                    tab = 3
                }
                "stats" -> {
                    fullScreen = FullScreen.TABS
                    tab = 2
                }
                "home" -> {
                    fullScreen = FullScreen.TABS
                    tab = 0
                }
                null -> Unit
            }
            if (navEvent != null) onNavEventConsumed()
        }

        // 返回键规则
        BackHandler(enabled = fullScreen == FullScreen.FOCUS) {
            fullScreen = FullScreen.TABS
            tab = 0
        }
        BackHandler(enabled = fullScreen == FullScreen.END) {
            val pending = sessionUi.pending
            if (pending != null) {
                scope.launch {
                    if (pending.kind == "focusDone") app.session.skipBreakFromPending()
                    else app.session.laterFromPending()
                }
            }
        }
        BackHandler(enabled = fullScreen == FullScreen.ONBOARDING) {
            scope.launch {
                app.prefs.setOnboardingDone(true)
                fullScreen = if (sessionUi.active) FullScreen.FOCUS else FullScreen.TABS
            }
        }
        BackHandler(enabled = fullScreen == FullScreen.PERMISSION_GUIDE) {
            fullScreen = FullScreen.PERMISSION_CENTER
        }
        BackHandler(enabled = fullScreen == FullScreen.PERMISSION_CENTER) {
            fullScreen = FullScreen.TABS
            tab = 3
        }
        BackHandler(enabled = fullScreen == FullScreen.TABS && tab != 0) {
            tab = 0
        }

        CompositionLocalProvider(LocalToast provides showToast) {
            Box(Modifier.fillMaxSize().background(p.bg)) {
                when (fullScreen) {
                    FullScreen.ONBOARDING -> OnboardingScreen(app = app, startAtPermissions = false) {
                        fullScreen = if (sessionUi.active) FullScreen.FOCUS else FullScreen.TABS
                    }
                    FullScreen.PERMISSION_GUIDE -> OnboardingScreen(app = app, startAtPermissions = true) {
                        fullScreen = FullScreen.PERMISSION_CENTER
                    }
                    FullScreen.PERMISSION_CENTER -> PermissionCenterScreen(
                        app = app,
                        onBack = {
                            fullScreen = FullScreen.TABS
                            tab = 3
                        },
                        onOpenGuide = { fullScreen = FullScreen.PERMISSION_GUIDE },
                    )
                    FullScreen.APP_PICKER -> AppPickerScreen(
                        app = app,
                        listType = pickerType,
                        rules = rules,
                        onBack = {
                            fullScreen = FullScreen.TABS
                            tab = 3
                        },
                    )
                    FullScreen.FOCUS -> FocusScreen(
                        app = app,
                        settings = settings,
                        sessionUi = sessionUi,
                        combos = combos,
                        requestAbandonConfirm = requestAbandonConfirm,
                        onConsumedAbandonRequest = { requestAbandonConfirm = false },
                        onMinimize = {
                            fullScreen = FullScreen.TABS
                            tab = 0
                        },
                    )
                    FullScreen.END -> {
                        val pending = sessionUi.pending
                        if (pending != null) {
                            EndScreen(app = app, pending = pending)
                        } else {
                            LaunchedEffect(Unit) {
                                fullScreen = if (sessionUi.active) FullScreen.FOCUS else FullScreen.TABS
                            }
                        }
                    }
                    FullScreen.TABS -> Column(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f).statusBarsPadding()) {
                            when (tab) {
                                0 -> HomeScreen(
                                    app = app,
                                    settings = settings,
                                    sessionUi = sessionUi,
                                    tasks = tasks,
                                    sessions = sessions,
                                    combos = combos,
                                    draft = draft,
                                    onOpenFocus = { fullScreen = FullScreen.FOCUS },
                                    onOpenStats = { tab = 2 },
                                    onOpenSettings = { tab = 3 },
                                    onOpenPermissionCenter = { fullScreen = FullScreen.PERMISSION_CENTER },
                                )
                                1 -> TasksScreen(
                                    app = app,
                                    settings = settings,
                                    sessionUi = sessionUi,
                                    tasks = tasks,
                                    sessions = sessions,
                                    combos = combos,
                                    homeTracks = draft.tracks ?: emptyList(),
                                    resetSignal = tasksResetSignal,
                                    onOpenFocus = { fullScreen = FullScreen.FOCUS },
                                    onOpenPermissionCenter = { fullScreen = FullScreen.PERMISSION_CENTER },
                                )
                                2 -> StatsScreen(
                                    app = app,
                                    settings = settings,
                                    sessions = sessions,
                                    tasks = tasks,
                                )
                                else -> SettingsScreen(
                                    app = app,
                                    settings = settings,
                                    sessionUi = sessionUi,
                                    combos = combos,
                                    rules = rules,
                                    onOpenPermissionCenter = { fullScreen = FullScreen.PERMISSION_CENTER },
                                    onOpenPermissionGuide = { fullScreen = FullScreen.PERMISSION_GUIDE },
                                    onOpenAppPicker = { type ->
                                        pickerType = type
                                        fullScreen = FullScreen.APP_PICKER
                                    },
                                )
                            }
                        }
                        BottomNav(
                            selected = tab,
                            onSelect = { newTab ->
                                if (newTab == tab && newTab == 1) tasksResetSignal++
                                tab = newTab
                            },
                        )
                    }
                }

                // 异常结束补记提示
                val abnormalTip = sessionUi.abnormalTip
                if (abnormalTip != null) {
                    com.pomodoro.paper.ui.components.PaperDialog(
                        onDismiss = { app.session.clearAbnormalTip() },
                    ) {
                        Text(
                            "上次专注未正常结束",
                            style = com.pomodoro.paper.ui.components.displayStyle(19.sp, FontWeight.SemiBold, 0.6.sp, p.ink),
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(abnormalTip, style = bodyStyle(13.5.sp, p.ink2).copy(lineHeight = 21.sp))
                        Spacer(Modifier.height(18.dp))
                        com.pomodoro.paper.ui.components.PrimaryButton(
                            text = "知道了",
                            onClick = { app.session.clearAbnormalTip() },
                            modifier = Modifier.fillMaxWidth(),
                            height = 48.dp,
                            showArrow = false,
                            textSize = 14.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomNav(selected: Int, onSelect: (Int) -> Unit) {
    val p = LocalPaper.current
    val items = listOf(
        "首页" to R.drawable.ic_home,
        "任务" to R.drawable.ic_tasks,
        "统计" to R.drawable.ic_stats,
        "设置" to R.drawable.ic_settings,
    )
    Column(Modifier.fillMaxWidth().background(p.bg).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
        Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 6.dp)) {
            items.forEachIndexed { i, (label, icon) ->
                val on = i == selected
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onSelect(i) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        painterResource(icon),
                        contentDescription = label,
                        tint = if (on) p.ink else p.ink3,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        label,
                        style = bodyStyle(10.5.sp, if (on) p.ink else p.ink3, if (on) FontWeight.Medium else FontWeight.Normal),
                    )
                    Spacer(Modifier.height(3.dp))
                    Box(
                        Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(if (on) p.accent else Color.Transparent),
                    )
                }
            }
        }
    }
}
