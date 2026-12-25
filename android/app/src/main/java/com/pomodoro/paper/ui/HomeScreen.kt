package com.pomodoro.paper.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pomodoro.paper.PomodoroApp
import com.pomodoro.paper.R
import com.pomodoro.paper.data.FocusSessionEntity
import com.pomodoro.paper.data.SettingsState
import com.pomodoro.paper.data.SoundComboEntity
import com.pomodoro.paper.data.TaskEntity
import com.pomodoro.paper.domain.HomeTimerConfig
import com.pomodoro.paper.domain.SOUNDS
import com.pomodoro.paper.domain.Stats
import com.pomodoro.paper.domain.TASK_COLORS
import com.pomodoro.paper.domain.TimerConfig
import com.pomodoro.paper.domain.Track
import com.pomodoro.paper.domain.formatClock
import com.pomodoro.paper.domain.formatDateLabel
import com.pomodoro.paper.domain.formatDurationCN
import com.pomodoro.paper.domain.soundName
import com.pomodoro.paper.service.SessionUi
import com.pomodoro.paper.ui.components.ColorDot
import com.pomodoro.paper.ui.components.ConfirmDialog
import com.pomodoro.paper.ui.components.Eyebrow
import com.pomodoro.paper.ui.components.GhostButton
import com.pomodoro.paper.ui.components.IconBtn
import com.pomodoro.paper.ui.components.LocalToast
import com.pomodoro.paper.ui.components.PaperCard
import com.pomodoro.paper.ui.components.PaperDialog
import com.pomodoro.paper.ui.components.PaperSheet
import com.pomodoro.paper.ui.components.PaperSwitch
import com.pomodoro.paper.ui.components.PaperTextField
import com.pomodoro.paper.ui.components.PrimaryButton
import com.pomodoro.paper.ui.components.SoundGridItem
import com.pomodoro.paper.ui.components.Stepper
import com.pomodoro.paper.ui.components.TextAction
import com.pomodoro.paper.ui.components.TrackRow
import com.pomodoro.paper.ui.components.bodyStyle
import com.pomodoro.paper.ui.components.displayStyle
import com.pomodoro.paper.ui.theme.LocalPaper
import com.pomodoro.paper.util.Permissions
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 首页草稿状态：跨 Tab 保留，不随页面切换丢失。 */
class HomeDraft {
    var taskName by mutableStateOf("")
    var cfg by mutableStateOf<HomeTimerConfig?>(null)
    var tracks by mutableStateOf<List<Track>?>(null)
    var bannerDismissed by mutableStateOf(false)
}

private sealed class HomeSheet {
    data object TaskPicker : HomeSheet()
    data object CustomDuration : HomeSheet()
    data object TimerConfig : HomeSheet()
    data object SoundPicker : HomeSheet()
    data class SaveTask(val update: Boolean) : HomeSheet()
}

fun taskConfigSummary(task: TaskEntity, app: PomodoroApp): String {
    val timer = app.repo.parseTimer(task.timerOverride)
    val tracks = app.repo.parseTracks(task.defaultTracks)
    val parts = mutableListOf<String>()
    parts += if (timer != null) "默认 ${timer.focusMin} 分钟" else "跟随全局"
    if (tracks.isNotEmpty()) {
        val first = soundName(tracks[0].soundId)
        parts += if (tracks.size > 1) "$first 等 ${tracks.size} 条环境音" else first
    }
    return parts.joinToString(" · ")
}

@Composable
fun HomeScreen(
    app: PomodoroApp,
    settings: SettingsState,
    sessionUi: SessionUi,
    tasks: List<TaskEntity>,
    sessions: List<FocusSessionEntity>,
    combos: List<SoundComboEntity>,
    draft: HomeDraft,
    onOpenFocus: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPermissionCenter: () -> Unit,
) {
    val p = LocalPaper.current
    val toast = LocalToast.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = app.repo
    val density = LocalDensity.current

    // 初始化与同步「上次配置」
    LaunchedEffect(settings.lastTimer, settings.lastTracks, settings.focusMin, settings.shortMin, settings.longMin, settings.longEvery, settings.autoStart) {
        if (!sessionUi.active) {
            if (settings.lastTimer.isNotBlank()) {
                runCatching { repo.json.decodeFromString<HomeTimerConfig>(settings.lastTimer) }.getOrNull()?.let { draft.cfg = it }
            } else {
                draft.cfg = HomeTimerConfig(settings.focusMin, settings.shortMin, settings.longMin, settings.longEvery, settings.autoStart)
            }
            draft.tracks = repo.parseTracks(settings.lastTracks)
        }
    }
    if (draft.cfg == null) {
        draft.cfg = if (settings.lastTimer.isNotBlank()) {
            runCatching { repo.json.decodeFromString<HomeTimerConfig>(settings.lastTimer) }.getOrNull()
                ?: HomeTimerConfig(settings.focusMin, settings.shortMin, settings.longMin, settings.longEvery, settings.autoStart)
        } else {
            HomeTimerConfig(settings.focusMin, settings.shortMin, settings.longMin, settings.longEvery, settings.autoStart)
        }
    }
    if (draft.tracks == null) draft.tracks = repo.parseTracks(settings.lastTracks)
    val cfg = draft.cfg!!
    val tracks = draft.tracks!!

    var sheet by remember { mutableStateOf<HomeSheet?>(null) }
    val focusRequester = remember { FocusRequester() }
    val shake = remember { Animatable(0f) }
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000)
            now = System.currentTimeMillis()
        }
    }

    val todayStats = Stats.todayStats(sessions, now)
    val activeTask = tasks.firstOrNull { it.name == draft.taskName.trim() }
    val locked = sessionUi.active
    val blockMissing = settings.blockOn && !Permissions.blockReady(context)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        // ① 顶栏
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier.weight(1f).clickable { onOpenStats() }.padding(vertical = 4.dp),
            ) {
                Text(
                    formatDateLabel(now),
                    style = displayStyle(14.5.sp, FontWeight.SemiBold, 1.2.sp, p.ink2),
                )
                Spacer(Modifier.height(4.dp))
                if (settings.goalOn) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${todayStats.completed}/${settings.goal}",
                            style = displayStyle(21.sp, FontWeight.SemiBold, 0.sp, p.ink).copy(fontFeatureSettings = "tnum"),
                        )
                        Spacer(Modifier.width(10.dp))
                        Box(
                            Modifier
                                .width(64.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(p.line),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth((todayStats.completed.toFloat() / settings.goal.coerceAtLeast(1)).coerceIn(0f, 1f))
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(p.accent),
                            )
                        }
                    }
                } else {
                    Text(
                        "今日 ${todayStats.completed} 个番茄",
                        style = displayStyle(19.sp, FontWeight.SemiBold, 0.5.sp, p.ink),
                    )
                }
            }
            IconBtn(R.drawable.ic_settings, "设置", onClick = onOpenSettings, tint = p.ink2)
        }

        // 权限缺失横幅（封锁未生效）
        if (blockMissing && !draft.bannerDismissed && !locked) {
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.accentSoft)
                    .clickable { onOpenPermissionCenter() }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painterResource(R.drawable.ic_lock),
                    contentDescription = null,
                    tint = p.accent,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "应用封锁未生效：缺少权限 · 去设置",
                    style = bodyStyle(12.sp, p.accent, FontWeight.Medium),
                    modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier.size(24.dp).clip(CircleShape).clickable { draft.bannerDismissed = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_close),
                        contentDescription = "关闭",
                        tint = p.accent,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }

        // ② 进行中横幅
        if (locked) {
            Spacer(Modifier.height(10.dp))
            PaperCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenFocus,
                color = p.surface,
                contentPadding = 12.dp,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(p.accent))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (sessionUi.isBreak) "休息中" else "专注中",
                            style = bodyStyle(10.5.sp, p.accent, FontWeight.SemiBold).copy(letterSpacing = 1.4.sp),
                        )
                        Text(
                            if (sessionUi.isBreak) "休息" else sessionUi.taskName,
                            style = bodyStyle(13.5.sp, p.ink, FontWeight.Medium),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        formatClock(sessionUi.remainSec),
                        style = displayStyle(19.sp, FontWeight.SemiBold, 0.sp, p.ink).copy(fontFeatureSettings = "tnum"),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "返回",
                        style = bodyStyle(12.5.sp, p.accent, FontWeight.SemiBold),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, p.accent.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .clickable { onOpenFocus() }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }

        // ③ 当前任务
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Eyebrow("当前任务")
            Spacer(Modifier.weight(1f))
            TextAction(
                text = if (activeTask != null) "更新常用配置" else "保存为常用",
                onClick = {
                    if (draft.taskName.isBlank()) {
                        toast("请先输入任务名")
                    } else {
                        sheet = HomeSheet.SaveTask(update = activeTask != null)
                    }
                },
                color = p.accent,
                enabled = !locked,
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .offset { androidx.compose.ui.unit.IntOffset(shake.value.toInt(), 0) }
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PaperTextField(
                value = draft.taskName,
                onValueChange = { if (!locked) draft.taskName = it.trimStart() },
                modifier = Modifier.weight(1f).height(54.dp),
                placeholder = "要专注做什么？",
                singleLine = true,
                maxLength = 20,
                textStyle = displayStyle(22.sp, FontWeight.SemiBold, 0.3.sp, p.ink),
                contentPadding = 14.dp,
                focusRequester = focusRequester,
            )
            Spacer(Modifier.width(8.dp))
            GhostButton(
                text = "选择",
                onClick = { sheet = HomeSheet.TaskPicker },
                modifier = Modifier.width(74.dp),
                height = 54.dp,
                enabled = !locked,
            )
        }

        // ④ 时长设置
        Spacer(Modifier.height(14.dp))
        Eyebrow("时长")
        Spacer(Modifier.height(8.dp))
        val presets = listOf(25, 45, 60)
        val isPreset = cfg.focusMin in presets
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            presets.forEach { m ->
                DurationChip(
                    label = "$m 分钟",
                    selected = cfg.focusMin == m,
                    enabled = !locked,
                    onClick = { draft.cfg = cfg.copy(focusMin = m) },
                    modifier = Modifier.weight(1f),
                )
            }
            DurationChip(
                label = if (isPreset) "自定义" else "自定义 · ${cfg.focusMin} 分钟",
                selected = !isPreset,
                enabled = !locked,
                onClick = { sheet = HomeSheet.CustomDuration },
                modifier = Modifier.weight(1.35f),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = !locked) { sheet = HomeSheet.TimerConfig }
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "短休 ${cfg.shortMin} 分钟 · ${cfg.longEvery} 轮后长休 ${cfg.longMin} 分钟" +
                    if (cfg.autoStart) " · 自动开始下一段" else "",
                style = bodyStyle(12.sp, p.ink2),
                modifier = Modifier.weight(1f),
            )
            Icon(
                painterResource(R.drawable.ic_chev_right),
                contentDescription = null,
                tint = p.ink3,
                modifier = Modifier.size(14.dp),
            )
        }

        // ⑤ 环境音
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Eyebrow("环境音")
            Spacer(Modifier.weight(1f))
            TextAction(
                text = "选择",
                onClick = { sheet = HomeSheet.SoundPicker },
                color = p.accent,
                enabled = !locked,
            )
        }
        Spacer(Modifier.height(4.dp))
        if (tracks.isEmpty()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, p.lineStrong, RoundedCornerShape(16.dp))
                    .clickable(enabled = !locked) { sheet = HomeSheet.SoundPicker },
                contentAlignment = Alignment.Center,
            ) {
                Text("静音开始 · 点击选择环境音", style = bodyStyle(12.5.sp, p.ink3))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                tracks.forEach { t ->
                    TrackRow(
                        track = t,
                        onVolume = { v ->
                            draft.tracks = tracks.map { if (it.soundId == t.soundId) it.copy(volume = v) else it }
                        },
                        onRemove = { draft.tracks = tracks.filter { it.soundId != t.soundId } },
                        showRemove = !locked,
                    )
                }
            }
        }

        // ⑥ 主按钮
        Spacer(Modifier.height(16.dp))
        PrimaryButton(
            text = if (locked) "返回专注" else "开始专注",
            onClick = {
                if (locked) {
                    onOpenFocus()
                } else {
                    val name = draft.taskName.trim()
                    if (name.isEmpty()) {
                        scope.launch {
                            focusRequester.requestFocus()
                            val amp = with(density) { 9.dp.toPx() }
                            val seq = listOf(-amp, amp, -amp * 0.7f, amp * 0.7f, -amp * 0.4f, 0f)
                            for (v in seq) shake.animateTo(v, tween(36))
                            toast("请输入或选择任务名")
                        }
                    } else {
                        draft.taskName = name
                        scope.launch {
                            app.session.startFocusFromHome(name, draft.cfg!!, draft.tracks ?: emptyList())
                            onOpenFocus()
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))
    }

    when (val s = sheet) {
        null -> Unit
        HomeSheet.TaskPicker -> TaskPickerSheet(
            app = app,
            tasks = tasks,
            onDismiss = { sheet = null },
            onPick = { task ->
                draft.taskName = task.name
                app.repo.parseTimer(task.timerOverride)?.let { t ->
                    draft.cfg = (draft.cfg ?: HomeTimerConfig()).copy(
                        focusMin = t.focusMin, shortMin = t.shortMin, longMin = t.longMin, longEvery = t.longEvery,
                    )
                }
                val tt = app.repo.parseTracks(task.defaultTracks)
                if (tt.isNotEmpty()) draft.tracks = tt
                sheet = null
            },
        )
        HomeSheet.CustomDuration -> CustomDurationSheet(
            initial = cfg.focusMin,
            onDismiss = { sheet = null },
            onConfirm = { m ->
                draft.cfg = (draft.cfg ?: HomeTimerConfig()).copy(focusMin = m.coerceIn(1, 180))
                sheet = null
            },
        )
        HomeSheet.TimerConfig -> TimerConfigSheet(
            cfg = cfg,
            onChange = { draft.cfg = it },
            onDismiss = { sheet = null },
        )
        HomeSheet.SoundPicker -> SoundPickerSheet(
            app = app,
            tracks = tracks,
            combos = combos,
            defaultVol = settings.defaultVol,
            allowPreview = true,
            onTracksChange = { draft.tracks = it },
            onDismiss = { sheet = null },
        )
        is HomeSheet.SaveTask -> SaveTaskSheet(
            app = app,
            update = s.update,
            initialName = draft.taskName.trim(),
            cfg = cfg,
            tracks = tracks,
            existingTask = activeTask,
            onDismiss = { sheet = null },
            onSaved = { savedName ->
                draft.taskName = savedName
                sheet = null
            },
        )
    }
}

@Composable
private fun DurationChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPaper.current
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(shape)
            .background(if (selected) p.accentSoft else p.surface)
            .border(1.dp, if (selected) p.accent else p.line, shape)
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = bodyStyle(12.5.sp, if (selected) p.accent else p.ink2, if (selected) FontWeight.SemiBold else FontWeight.Normal),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

/* ================= 选择常用任务弹层 ================= */

@Composable
fun TaskPickerSheet(
    app: PomodoroApp,
    tasks: List<TaskEntity>,
    onDismiss: () -> Unit,
    onPick: (TaskEntity) -> Unit,
) {
    val p = LocalPaper.current
    var query by remember { mutableStateOf("") }
    val available = tasks.filter { !it.isArchived && !it.isDeleted }
    val recent = available.filter { it.lastFocusedAt != null }
        .sortedByDescending { it.lastFocusedAt }
        .take(5)
    val q = query.trim()
    val all = if (q.isEmpty()) available.filter { t -> recent.none { it.id == t.id } }
    else available.filter { it.name.contains(q, ignoreCase = true) || (it.note ?: "").contains(q, ignoreCase = true) }
    val recentFiltered = if (q.isEmpty()) recent else recent.filter { it.name.contains(q, ignoreCase = true) || (it.note ?: "").contains(q, ignoreCase = true) }

    PaperSheet(title = "选择常用任务", onDismiss = onDismiss) {
        PaperTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = "搜索任务名称或备注",
            leadingIcon = R.drawable.ic_search,
            maxLength = 20,
        )
        Spacer(Modifier.height(10.dp))
        Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
            if (recentFiltered.isNotEmpty()) {
                SectionLabel("最近使用")
                recentFiltered.forEach { t -> TaskPickRow(t, app) { onPick(t) } }
            }
            if (all.isNotEmpty()) {
                SectionLabel(if (q.isEmpty()) "全部任务" else "搜索结果")
                all.forEach { t -> TaskPickRow(t, app) { onPick(t) } }
            }
            if (recentFiltered.isEmpty() && all.isEmpty()) {
                Text(
                    if (available.isEmpty()) "任务库还是空的，直接输入任务名开始吧" else "没有匹配的任务",
                    style = bodyStyle(12.5.sp, p.ink3),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    val p = LocalPaper.current
    Text(
        text,
        style = bodyStyle(11.sp, p.ink3, FontWeight.Medium).copy(letterSpacing = 1.4.sp),
        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
    )
}

@Composable
private fun TaskPickRow(task: TaskEntity, app: PomodoroApp, onClick: () -> Unit) {
    val p = LocalPaper.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 4.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ColorDot(task.colorIndex, 10.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(task.name, style = bodyStyle(14.sp, p.ink, FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!task.note.isNullOrBlank()) {
                Text(
                    task.note!!,
                    style = bodyStyle(11.5.sp, p.ink3),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(taskConfigSummary(task, app), style = bodyStyle(11.sp, p.ink3), maxLines = 1)
        }
    }
}

/* ================= 自定义时长弹层 ================= */

@Composable
fun CustomDurationSheet(
    initial: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    val p = LocalPaper.current
    var value by remember { mutableStateOf(initial.coerceIn(1, 180)) }
    var text by remember { mutableStateOf(value.toString()) }
    fun setValue(v: Int) {
        value = v.coerceIn(1, 180)
        text = value.toString()
    }
    val step = if (value >= 60) 5 else 1

    PaperSheet(title = "自定义专注时长", onDismiss = onDismiss) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(4.dp))
            Text(
                "$value",
                style = displayStyle(56.sp, FontWeight.SemiBold, 0.sp, p.ink).copy(fontFeatureSettings = "tnum"),
            )
            Text("分钟（1–180）", style = bodyStyle(12.sp, p.ink3))
            Spacer(Modifier.height(12.dp))
            Stepper(
                valueText = "$value",
                onDec = { setValue(value - step) },
                onInc = { setValue(value + step) },
                canDec = value > 1,
                canInc = value < 180,
            )
            Spacer(Modifier.height(12.dp))
            PaperTextField(
                value = text,
                onValueChange = { v ->
                    val digits = v.filter { it.isDigit() }.take(3)
                    text = digits
                    digits.toIntOrNull()?.let { n ->
                        value = n.coerceIn(1, 180)
                    }
                },
                modifier = Modifier.width(110.dp),
                placeholder = "输入分钟",
                keyboardType = KeyboardType.Number,
                textStyle = bodyStyle(15.sp, p.ink, FontWeight.Medium),
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GhostButton("取消", onClick = onDismiss, modifier = Modifier.weight(1f), height = 50.dp)
                PrimaryButton(
                    "确定", onClick = {
                        val v = text.toIntOrNull()?.coerceIn(1, 180) ?: value
                        onConfirm(v)
                    },
                    modifier = Modifier.weight(1f), height = 50.dp, showArrow = false, textSize = 15.sp,
                )
            }
        }
    }
}

/* ================= 本轮计时配置弹层 ================= */

@Composable
fun TimerConfigSheet(
    cfg: HomeTimerConfig,
    onChange: (HomeTimerConfig) -> Unit,
    onDismiss: () -> Unit,
) {
    val p = LocalPaper.current
    PaperSheet(title = "本轮计时配置", onDismiss = onDismiss) {
        Text("仅对本次专注生效，不改全局默认与任务默认", style = bodyStyle(11.5.sp, p.ink3))
        Spacer(Modifier.height(8.dp))
        TimerStepperRow("专注时长", cfg.focusMin, 1..180, "分钟") { onChange(cfg.copy(focusMin = it)) }
        TimerStepperRow("短休时长", cfg.shortMin, 1..60, "分钟") { onChange(cfg.copy(shortMin = it)) }
        TimerStepperRow("长休时长", cfg.longMin, 1..120, "分钟") { onChange(cfg.copy(longMin = it)) }
        TimerStepperRow("长休间隔", cfg.longEvery, 2..8, "轮") { onChange(cfg.copy(longEvery = it)) }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("自动开始下一段", style = bodyStyle(14.sp, p.ink, FontWeight.Medium))
                Text("专注结束自动进入休息，休息结束自动开始下一个专注", style = bodyStyle(11.sp, p.ink3))
            }
            PaperSwitch(checked = cfg.autoStart, onChange = { onChange(cfg.copy(autoStart = it)) })
        }
        Spacer(Modifier.height(8.dp))
        PrimaryButton("完成", onClick = onDismiss, modifier = Modifier.fillMaxWidth(), height = 52.dp, showArrow = false, textSize = 15.sp)
    }
}

@Composable
fun TimerStepperRow(
    label: String,
    value: Int,
    range: IntRange,
    unit: String,
    onChange: (Int) -> Unit,
) {
    val p = LocalPaper.current
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("$label（$unit）", style = bodyStyle(13.5.sp, p.ink, FontWeight.Medium), modifier = Modifier.weight(1f))
        Stepper(
            valueText = "$value",
            onDec = { onChange((value - 1).coerceIn(range.first, range.last)) },
            onInc = { onChange((value + 1).coerceIn(range.first, range.last)) },
            canDec = value > range.first,
            canInc = value < range.last,
        )
    }
}

/* ================= 选择环境音弹层（首页与任务编辑共用） ================= */

@Composable
fun SoundPickerSheet(
    app: PomodoroApp,
    tracks: List<Track>,
    combos: List<SoundComboEntity>,
    defaultVol: Int,
    allowPreview: Boolean,
    onTracksChange: (List<Track>) -> Unit,
    onDismiss: () -> Unit,
) {
    val p = LocalPaper.current
    val toast = LocalToast.current
    val scope = rememberCoroutineScope()
    var previewId by remember { mutableStateOf<String?>(null) }
    var saveCombo by remember { mutableStateOf(false) }
    var deleteCombo by remember { mutableStateOf<SoundComboEntity?>(null) }
    var dupName by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { app.session.stopPreview() }
    }

    PaperSheet(title = "选择环境音", onDismiss = onDismiss) {
        Column(Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState())) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("已选音轨", style = bodyStyle(12.sp, p.ink2, FontWeight.Medium))
                Spacer(Modifier.width(6.dp))
                Text("${tracks.size}/3", style = bodyStyle(12.sp, p.accent, FontWeight.SemiBold))
                Spacer(Modifier.weight(1f))
                TextAction("清空", onClick = { onTracksChange(emptyList()) }, color = p.ink3, enabled = tracks.isNotEmpty())
            }
            Spacer(Modifier.height(4.dp))
            if (tracks.isEmpty()) {
                Text("还没有选择音效，从下方音效库中挑选 1–3 条", style = bodyStyle(12.sp, p.ink3), modifier = Modifier.padding(vertical = 8.dp))
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    tracks.forEach { t ->
                        TrackRow(
                            track = t,
                            onVolume = { v -> onTracksChange(tracks.map { if (it.soundId == t.soundId) it.copy(volume = v) else it }) },
                            onRemove = { onTracksChange(tracks.filter { it.soundId != t.soundId }) },
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text("音效库", style = bodyStyle(12.sp, p.ink2, FontWeight.Medium))
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SOUNDS.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { def ->
                            val selected = tracks.any { it.soundId == def.id }
                            SoundGridItem(
                                def = def,
                                selected = selected,
                                onToggle = {
                                    if (selected) {
                                        onTracksChange(tracks.filter { it.soundId != def.id })
                                    } else {
                                        if (tracks.size >= 3) {
                                            toast("最多同时播放 3 种环境音")
                                        } else {
                                            onTracksChange(tracks + Track(def.id, defaultVol))
                                        }
                                    }
                                },
                                onPreview = if (allowPreview) {
                                    {
                                        if (previewId == def.id) {
                                            app.session.stopPreview()
                                            previewId = null
                                        } else {
                                            app.session.previewSound(def.id, defaultVol)
                                            previewId = def.id
                                        }
                                    }
                                } else null,
                                previewing = previewId == def.id,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("我的组合", style = bodyStyle(12.sp, p.ink2, FontWeight.Medium))
            Spacer(Modifier.height(6.dp))
            if (combos.isEmpty()) {
                Text("还没有保存的组合，选好音轨后可保存为组合", style = bodyStyle(12.sp, p.ink3), modifier = Modifier.padding(vertical = 6.dp))
            } else {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    combos.forEach { combo ->
                        val comboName = combo.name
                        Row(
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(p.bg)
                                .border(1.dp, p.line, RoundedCornerShape(12.dp))
                                .clickable {
                                    val tt = app.repo.parseTracks(combo.tracks)
                                    if (tt.isNotEmpty()) {
                                        onTracksChange(tt)
                                        toast("已应用组合「$comboName」")
                                    }
                                }
                                .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(comboName, style = bodyStyle(12.5.sp, p.ink, FontWeight.Medium))
                            Spacer(Modifier.width(6.dp))
                            Box(
                                Modifier.size(22.dp).clip(CircleShape).clickable { deleteCombo = combo },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_close),
                                    contentDescription = "删除组合",
                                    tint = p.ink3,
                                    modifier = Modifier.size(11.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            GhostButton(
                text = "保存为组合",
                onClick = {
                    if (tracks.isEmpty()) toast("请先选择至少 1 条环境音")
                    else if (combos.size >= 8) toast("最多保存 8 个组合，请先删除一个")
                    else saveCombo = true
                },
                modifier = Modifier.fillMaxWidth(),
                height = 46.dp,
                enabled = tracks.isNotEmpty(),
            )
        }
    }

    if (saveCombo) {
        ComboNameDialog(
            onDismiss = { saveCombo = false },
            onConfirm = { name ->
                val trimmed = name.trim()
                if (trimmed.isEmpty()) {
                    toast("请输入组合名称")
                } else if (combos.any { it.name == trimmed }) {
                    saveCombo = false
                    dupName = trimmed
                } else {
                    scope.launch {
                        app.repo.insertCombo(trimmed, tracks)
                        saveCombo = false
                        toast("已保存组合「$trimmed」")
                    }
                }
            },
        )
    }
    dupName?.let { name ->
        ConfirmDialog(
            title = "存在同名组合",
            message = "已存在同名组合「$name」，仍要保存吗？",
            confirmText = "仍要保存",
            onConfirm = {
                scope.launch {
                    app.repo.insertCombo(name, tracks)
                    dupName = null
                    toast("已保存组合「$name」")
                }
            },
            onDismiss = { dupName = null },
        )
    }
    deleteCombo?.let { combo ->
        ConfirmDialog(
            title = "删除组合",
            message = "确定删除组合「${combo.name}」吗？",
            confirmText = "删除",
            danger = true,
            onConfirm = {
                scope.launch {
                    app.repo.deleteCombo(combo.id)
                    deleteCombo = null
                    toast("已删除组合")
                }
            },
            onDismiss = { deleteCombo = null },
        )
    }
}

@Composable
fun ComboNameDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    val p = LocalPaper.current
    var name by remember { mutableStateOf("") }
    PaperDialog(onDismiss = onDismiss) {
        Text("保存为组合", style = displayStyle(19.sp, FontWeight.SemiBold, 0.6.sp, p.ink))
        Spacer(Modifier.height(6.dp))
        Text("名称最多 12 个字", style = bodyStyle(12.sp, p.ink3))
        Spacer(Modifier.height(10.dp))
        PaperTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = "例如：雨夜书房",
            maxLength = 12,
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("取消", onClick = onDismiss, modifier = Modifier.weight(1f), height = 46.dp)
            PrimaryButton(
                "保存", onClick = { onConfirm(name) }, modifier = Modifier.weight(1f),
                height = 46.dp, showArrow = false, textSize = 14.sp,
            )
        }
    }
}

/* ================= 保存为常用 / 更新常用配置 ================= */

@Composable
private fun SaveTaskSheet(
    app: PomodoroApp,
    update: Boolean,
    initialName: String,
    cfg: HomeTimerConfig,
    tracks: List<Track>,
    existingTask: TaskEntity?,
    onDismiss: () -> Unit,
    onSaved: (String) -> Unit,
) {
    val p = LocalPaper.current
    val toast = LocalToast.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(initialName) }
    var colorIndex by remember { mutableStateOf<Int?>(existingTask?.colorIndex) }
    var note by remember { mutableStateOf(existingTask?.note ?: "") }
    var saveTimer by remember { mutableStateOf(true) }
    var saveTracks by remember { mutableStateOf(tracks.isNotEmpty()) }
    var conflict by remember { mutableStateOf<TaskEntity?>(null) }

    val trimmed = name.trim()
    val sameNameTask = app.repo.let { _ -> existingTask?.takeIf { it.name == trimmed } }
    val isUpdateMode = update || sameNameTask != null

    if (update && existingTask != null) {
        // R3 更新常用配置：确认将覆盖的项
        PaperSheet(title = "更新常用配置", onDismiss = onDismiss) {
            Text("将用当前首页配置覆盖「${existingTask.name}」的默认配置：", style = bodyStyle(13.sp, p.ink2))
            Spacer(Modifier.height(10.dp))
            PaperCard(Modifier.fillMaxWidth()) {
                Text("默认计时配置", style = bodyStyle(11.sp, p.ink3))
                Spacer(Modifier.height(3.dp))
                Text(
                    "专注 ${cfg.focusMin} 分钟 · 短休 ${cfg.shortMin} 分钟 · 长休 ${cfg.longMin} 分钟 · ${cfg.longEvery} 轮",
                    style = bodyStyle(13.sp, p.ink, FontWeight.Medium),
                )
                Spacer(Modifier.height(8.dp))
                Text("默认环境音", style = bodyStyle(11.sp, p.ink3))
                Spacer(Modifier.height(3.dp))
                Text(
                    if (tracks.isEmpty()) "无（跟随首页当前）" else tracks.joinToString(" · ") { "${soundName(it.soundId)} ${it.volume}%" },
                    style = bodyStyle(13.sp, p.ink, FontWeight.Medium),
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton("取消", onClick = onDismiss, modifier = Modifier.weight(1f), height = 48.dp)
                PrimaryButton(
                    "确认更新", onClick = {
                        scope.launch {
                            app.repo.updateTask(
                                existingTask.copy(
                                    timerOverride = app.repo.timerToJson(TimerConfig(cfg.focusMin, cfg.shortMin, cfg.longMin, cfg.longEvery)),
                                    defaultTracks = app.repo.tracksToJson(tracks),
                                    isArchived = false,
                                ),
                            )
                            toast("已更新常用配置")
                            onSaved(existingTask.name)
                        }
                    },
                    modifier = Modifier.weight(1f), height = 48.dp, showArrow = false, textSize = 14.sp,
                )
            }
        }
    } else {
        PaperSheet(title = "保存为常用任务", onDismiss = onDismiss) {
            Column(Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState())) {
                Text("名称", style = bodyStyle(12.sp, p.ink2, FontWeight.Medium))
                Spacer(Modifier.height(4.dp))
                PaperTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "任务名称（≤20 字）",
                    maxLength = 20,
                )
                Spacer(Modifier.height(12.dp))
                Text("色标", style = bodyStyle(12.sp, p.ink2, FontWeight.Medium))
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    ColorSwatch(null, selected = colorIndex == null) { colorIndex = null }
                    TASK_COLORS.forEachIndexed { i, hex ->
                        ColorSwatch(hex, selected = colorIndex == i) { colorIndex = i }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("备注（可选，≤100 字）", style = bodyStyle(12.sp, p.ink2, FontWeight.Medium))
                Spacer(Modifier.height(4.dp))
                PaperTextField(
                    value = note,
                    onValueChange = { note = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "例如：第 4 章 · 结构化并发",
                    singleLine = false,
                    maxLength = 100,
                    minHeight = 72.dp,
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("保存当前计时配置为默认", style = bodyStyle(13.5.sp, p.ink, FontWeight.Medium))
                        Text("专注 ${cfg.focusMin} 分钟 · 短休 ${cfg.shortMin} 分钟 · 长休 ${cfg.longMin} 分钟 · ${cfg.longEvery} 轮", style = bodyStyle(11.sp, p.ink3))
                    }
                    PaperSwitch(checked = saveTimer, onChange = { saveTimer = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("保存当前混音为默认环境音", style = bodyStyle(13.5.sp, p.ink, FontWeight.Medium))
                        Text(
                            if (tracks.isEmpty()) "当前为静音" else tracks.joinToString(" · ") { "${soundName(it.soundId)} ${it.volume}%" },
                            style = bodyStyle(11.sp, p.ink3),
                        )
                    }
                    PaperSwitch(checked = saveTracks, onChange = { saveTracks = it })
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GhostButton("取消", onClick = onDismiss, modifier = Modifier.weight(1f), height = 48.dp)
                    PrimaryButton(
                        text = if (isUpdateMode) "更新配置" else "保存",
                        onClick = {
                            val n = name.trim()
                            if (n.isEmpty()) {
                                toast("请输入任务名称")
                                return@PrimaryButton
                            }
                            val existing = app.repo.let { _ -> existingTask?.takeIf { it.name == n } }
                            if (existing != null) {
                                conflict = existing
                            } else {
                                scope.launch {
                                    val dup = app.repo.findActiveTaskByName(n)
                                    if (dup != null) {
                                        conflict = dup
                                    } else {
                                        app.repo.createTask(
                                            name = n,
                                            colorIndex = colorIndex,
                                            note = note.trim().ifEmpty { null },
                                            timerOverride = if (saveTimer) app.repo.timerToJson(TimerConfig(cfg.focusMin, cfg.shortMin, cfg.longMin, cfg.longEvery)) else null,
                                            defaultTracks = if (saveTracks) app.repo.tracksToJson(tracks) else "[]",
                                        )
                                        toast("已保存为常用任务")
                                        onSaved(n)
                                    }
                                }
                            }
                        },
                        modifier = Modifier.weight(1f), height = 48.dp, showArrow = false, textSize = 14.sp,
                    )
                }
            }
        }
    }

    conflict?.let { task ->
        ConfirmDialog(
            title = "已存在同名任务",
            message = "已存在同名任务「${task.name}」，是否改为更新它的配置？",
            confirmText = "更新配置",
            cancelText = "改名",
            onConfirm = {
                scope.launch {
                    app.repo.updateTask(
                        task.copy(
                            colorIndex = colorIndex,
                            note = note.trim().ifEmpty { null },
                            timerOverride = app.repo.timerToJson(TimerConfig(cfg.focusMin, cfg.shortMin, cfg.longMin, cfg.longEvery)),
                            defaultTracks = app.repo.tracksToJson(tracks),
                            isArchived = false,
                        ),
                    )
                    conflict = null
                    toast("已更新「${task.name}」的配置")
                    onSaved(task.name)
                }
            },
            onDismiss = { conflict = null },
        )
    }
}

@Composable
private fun ColorSwatch(hex: String?, selected: Boolean, onClick: () -> Unit) {
    val p = LocalPaper.current
    val c = if (hex == null) p.surface else com.pomodoro.paper.ui.theme.parseHexColor(hex)
    Box(
        Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(c)
            .border(if (selected) 2.dp else 1.dp, if (selected) p.ink else p.lineStrong, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        if (hex == null) {
            Text("无", style = bodyStyle(9.sp, p.ink3))
        } else if (selected) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(Color.White))
        }
    }
}
