package com.pomodoro.paper.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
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
import com.pomodoro.paper.domain.TASK_COLORS
import com.pomodoro.paper.domain.TimerConfig
import com.pomodoro.paper.domain.Track
import com.pomodoro.paper.domain.soundName
import com.pomodoro.paper.service.SessionUi
import com.pomodoro.paper.ui.components.ColorDot
import com.pomodoro.paper.ui.components.ConfirmDialog
import com.pomodoro.paper.ui.components.GhostButton
import com.pomodoro.paper.ui.components.LocalToast
import com.pomodoro.paper.ui.components.PaperCard
import com.pomodoro.paper.ui.components.PaperSheet
import com.pomodoro.paper.ui.components.PaperSwitch
import com.pomodoro.paper.ui.components.PaperTextField
import com.pomodoro.paper.ui.components.PrimaryButton
import com.pomodoro.paper.ui.components.Segmented
import com.pomodoro.paper.ui.components.TextAction
import com.pomodoro.paper.ui.components.bodyStyle
import com.pomodoro.paper.ui.components.displayStyle
import com.pomodoro.paper.ui.theme.LocalPaper
import com.pomodoro.paper.ui.theme.parseHexColor
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class EditRequest(val task: TaskEntity?)

@Composable
fun TasksScreen(
    app: PomodoroApp,
    settings: SettingsState,
    sessionUi: SessionUi,
    tasks: List<TaskEntity>,
    sessions: List<FocusSessionEntity>,
    combos: List<SoundComboEntity>,
    homeTracks: List<Track>,
    resetSignal: Int = 0,
    onOpenFocus: () -> Unit,
    onOpenPermissionCenter: () -> Unit,
) {
    val p = LocalPaper.current
    val toast = LocalToast.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var query by remember { mutableStateOf("") }
    var segment by remember { mutableStateOf(0) }
    var actionTask by remember { mutableStateOf<TaskEntity?>(null) }
    var editRequest by remember { mutableStateOf<EditRequest?>(null) }
    var deleteTask by remember { mutableStateOf<TaskEntity?>(null) }
    var draggingId by remember { mutableStateOf<Long?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val scrollState = rememberScrollState()

    LaunchedEffect(resetSignal) {
        if (resetSignal > 0) {
            query = ""
            segment = 0
            scrollState.scrollTo(0)
        }
    }

    val activeTasks = tasks.filter { !it.isArchived }
    val archivedTasks = tasks.filter { it.isArchived }
    val baseList = if (segment == 0) activeTasks else archivedTasks
    val searching = query.isNotBlank()
    val filtered = if (!searching) baseList else baseList.filter {
        it.name.contains(query.trim(), ignoreCase = true) || (it.note ?: "").contains(query.trim(), ignoreCase = true)
    }
    var localOrder by remember { mutableStateOf<List<Long>>(emptyList()) }
    LaunchedEffect(baseList) {
        localOrder = baseList.map { it.id }
    }
    val displayList = if (searching) filtered else {
        val order = localOrder.ifEmpty { baseList.map { it.id } }
        order.mapNotNull { id -> baseList.firstOrNull { it.id == id } }
    }

    val busy = sessionUi.active || sessionUi.pending != null

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 22.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("任务", style = displayStyle(28.sp, FontWeight.SemiBold, 1.7.sp, p.ink), modifier = Modifier.weight(1f))
            TextAction("＋ 新建", onClick = { editRequest = EditRequest(null) }, color = p.accent, size = 14.sp)
        }
        Spacer(Modifier.height(10.dp))
        PaperTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = "搜索任务名称或备注",
            leadingIcon = R.drawable.ic_search,
            maxLength = 30,
        )
        if (searching) {
            Spacer(Modifier.height(6.dp))
            Text("搜索中 · 已禁用排序", style = bodyStyle(11.sp, p.ink3), modifier = Modifier.padding(start = 4.dp))
        }
        Spacer(Modifier.height(10.dp))
        Segmented(
            options = listOf("使用中 ${activeTasks.size}", "已归档 ${archivedTasks.size}"),
            selected = segment,
            onSelect = { segment = it },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))

        if (displayList.isEmpty()) {
            Text(
                when {
                    searching -> "没有匹配的任务"
                    segment == 0 -> "还没有任务，点右上角「＋ 新建」创建第一个吧"
                    else -> "没有已归档的任务"
                },
                style = bodyStyle(12.5.sp, p.ink3),
                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
            )
        } else {
            val rowPx = with(density) { 78.dp.toPx() }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                displayList.forEach { task ->
                    val count = sessions.count { it.taskId == task.id && it.status == "completed" }
                    TaskRow(
                        task = task,
                        completedCount = count,
                        subtitle = "累计 $count 个番茄 · ${taskConfigSummary(task, app)}",
                        showHandle = !searching && segment == 0,
                        dragging = draggingId == task.id,
                        onClick = { actionTask = task },
                        modifier = Modifier.pointerInput(task.id, searching, segment) {
                            if (!searching && segment == 0) {
                                detectDragGestures(
                                    onDragStart = {
                                        draggingId = task.id
                                        dragOffset = 0f
                                    },
                                    onDragEnd = {
                                        draggingId = null
                                        dragOffset = 0f
                                        val orderedActive = localOrder
                                        val archivedIds = archivedTasks.map { it.id }
                                        scope.launch { app.repo.reorderTasks(orderedActive + archivedIds) }
                                    },
                                    onDragCancel = {
                                        draggingId = null
                                        dragOffset = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val from = localOrder.indexOf(task.id)
                                        if (from < 0) return@detectDragGestures
                                        dragOffset += dragAmount.y
                                        val shift = (dragOffset / rowPx).roundToInt()
                                        if (shift != 0) {
                                            val to = (from + shift).coerceIn(0, localOrder.lastIndex)
                                            if (to != from) {
                                                val list = localOrder.toMutableList()
                                                list.removeAt(from)
                                                list.add(to, task.id)
                                                localOrder = list
                                                dragOffset -= shift * rowPx
                                            }
                                        }
                                    },
                                )
                            }
                        },
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    actionTask?.let { task ->
        TaskActionSheet(
            app = app,
            task = task,
            busy = busy,
            onDismiss = { actionTask = null },
            onStart = {
                actionTask = null
                if (busy) {
                    toast("当前有正在进行的专注")
                } else {
                    val global = TimerConfig(settings.focusMin, settings.shortMin, settings.longMin, settings.longEvery)
                    val cfg = app.repo.parseTimer(task.timerOverride) ?: global
                    val tracks = app.repo.parseTracks(task.defaultTracks)
                    scope.launch {
                        app.session.startFocusFromTask(
                            task,
                            HomeTimerConfig(cfg.focusMin, cfg.shortMin, cfg.longMin, cfg.longEvery, settings.autoStart),
                            tracks,
                        )
                        onOpenFocus()
                    }
                }
            },
            onEdit = {
                actionTask = null
                editRequest = EditRequest(task)
            },
            onArchive = {
                actionTask = null
                scope.launch {
                    app.repo.setArchived(task, !task.isArchived)
                    toast(if (task.isArchived) "已恢复任务" else "已归档任务")
                }
            },
            onDelete = {
                actionTask = null
                deleteTask = task
            },
        )
    }

    deleteTask?.let { task ->
        ConfirmDialog(
            title = "删除任务",
            message = "删除后任务将从列表移除，历史记录保留，且不可恢复。",
            confirmText = "删除",
            danger = true,
            onConfirm = {
                scope.launch {
                    app.repo.softDeleteTask(task.id)
                    deleteTask = null
                    toast("已删除任务，历史记录已保留")
                }
            },
            onDismiss = { deleteTask = null },
        )
    }

    editRequest?.let { req ->
        TaskEditSheet(
            app = app,
            settings = settings,
            task = req.task,
            combos = combos,
            homeTracks = homeTracks,
            onDismiss = { editRequest = null },
        )
    }
}

@Composable
private fun TaskRow(
    task: TaskEntity,
    completedCount: Int,
    subtitle: String,
    showHandle: Boolean,
    dragging: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPaper.current
    PaperCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = 12.dp,
        color = if (dragging) p.surface2 else p.surface,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ColorDot(task.colorIndex, 10.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    task.name,
                    style = bodyStyle(14.5.sp, p.ink, FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!task.note.isNullOrBlank()) {
                    Text(
                        task.note!!,
                        style = bodyStyle(11.5.sp, p.ink3),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = bodyStyle(11.sp, p.ink3),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (showHandle) {
                Spacer(Modifier.width(6.dp))
                Icon(
                    painterResource(R.drawable.ic_grip),
                    contentDescription = "拖拽排序",
                    tint = p.ink3,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun TaskActionSheet(
    app: PomodoroApp,
    task: TaskEntity,
    busy: Boolean,
    onDismiss: () -> Unit,
    onStart: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
) {
    val p = LocalPaper.current
    PaperSheet(title = task.name, onDismiss = onDismiss) {
        Column(Modifier.fillMaxWidth()) {
            if (!task.note.isNullOrBlank()) {
                Text(task.note!!, style = bodyStyle(12.5.sp, p.ink2), modifier = Modifier.padding(bottom = 4.dp))
            }
            Text(taskConfigSummary(task, app), style = bodyStyle(11.5.sp, p.ink3))
            Spacer(Modifier.height(12.dp))
            ActionRow("开始专注", subtitle = if (busy) "当前有正在进行的专注" else null, enabled = !busy, onClick = onStart)
            ActionRow("编辑", onClick = onEdit)
            ActionRow(if (task.isArchived) "恢复" else "归档", onClick = onArchive)
            ActionRow("删除", color = p.danger, onClick = onDelete)
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ActionRow(
    title: String,
    subtitle: String? = null,
    enabled: Boolean = true,
    color: Color? = null,
    onClick: () -> Unit,
) {
    val p = LocalPaper.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 8.dp, vertical = 12.dp),
    ) {
        Text(
            title,
            style = bodyStyle(14.5.sp, (color ?: p.ink).copy(alpha = if (enabled) 1f else 0.4f), FontWeight.Medium),
        )
        if (!subtitle.isNullOrBlank()) {
            Text(subtitle, style = bodyStyle(11.sp, p.ink3))
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(p.line.copy(alpha = 0.6f)))
}

@Composable
private fun TaskEditSheet(
    app: PomodoroApp,
    settings: SettingsState,
    task: TaskEntity?,
    combos: List<SoundComboEntity>,
    homeTracks: List<Track>,
    onDismiss: () -> Unit,
) {
    val p = LocalPaper.current
    val toast = LocalToast.current
    val scope = rememberCoroutineScope()

    val initialTimer = app.repo.parseTimer(task?.timerOverride)
    var name by remember { mutableStateOf(task?.name ?: "") }
    var colorIndex by remember { mutableStateOf(task?.colorIndex) }
    var note by remember { mutableStateOf(task?.note ?: "") }
    var useTimer by remember { mutableStateOf(initialTimer != null) }
    var focusMin by remember { mutableStateOf(initialTimer?.focusMin ?: settings.focusMin) }
    var shortMin by remember { mutableStateOf(initialTimer?.shortMin ?: settings.shortMin) }
    var longMin by remember { mutableStateOf(initialTimer?.longMin ?: settings.longMin) }
    var longEvery by remember { mutableStateOf(initialTimer?.longEvery ?: settings.longEvery) }
    var tracks by remember { mutableStateOf(app.repo.parseTracks(task?.defaultTracks)) }
    var showSoundPicker by remember { mutableStateOf(false) }
    var showDiscard by remember { mutableStateOf(false) }

    val original = TaskSnapshot(
        name = task?.name ?: "", colorIndex = task?.colorIndex, note = task?.note ?: "",
        useTimer = initialTimer != null,
        focusMin = initialTimer?.focusMin ?: settings.focusMin,
        shortMin = initialTimer?.shortMin ?: settings.shortMin,
        longMin = initialTimer?.longMin ?: settings.longMin,
        longEvery = initialTimer?.longEvery ?: settings.longEvery,
        tracks = app.repo.parseTracks(task?.defaultTracks),
    )
    val current = TaskSnapshot(name, colorIndex, note, useTimer, focusMin, shortMin, longMin, longEvery, tracks)
    val dirty = current != original

    fun requestDismiss() {
        if (dirty) showDiscard = true else onDismiss()
    }

    BackHandler(enabled = dirty) { showDiscard = true }

    PaperSheet(title = if (task == null) "新建任务" else "编辑任务", onDismiss = { requestDismiss() }) {
        Column(Modifier.fillMaxWidth().heightIn(max = 600.dp).verticalScroll(rememberScrollState())) {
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
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                TaskColorSwatch(null, selected = colorIndex == null) { colorIndex = null }
                TASK_COLORS.forEachIndexed { i, hex ->
                    TaskColorSwatch(hex, selected = colorIndex == i) { colorIndex = i }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("备注（可选，≤100 字）", style = bodyStyle(12.sp, p.ink2, FontWeight.Medium))
            Spacer(Modifier.height(4.dp))
            PaperTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = "只会在任务编辑、首页选择弹层与任务库展示",
                singleLine = false,
                maxLength = 100,
                minHeight = 68.dp,
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("为此任务单独设置计时", style = bodyStyle(14.sp, p.ink, FontWeight.Medium))
                    Text("关闭则跟随全局默认模板", style = bodyStyle(11.sp, p.ink3))
                }
                PaperSwitch(checked = useTimer, onChange = { useTimer = it })
            }
            if (useTimer) {
                TimerStepperRow("专注时长", focusMin, 1..180, "分钟") { focusMin = it }
                TimerStepperRow("短休时长", shortMin, 1..60, "分钟") { shortMin = it }
                TimerStepperRow("长休时长", longMin, 1..120, "分钟") { longMin = it }
                TimerStepperRow("长休间隔", longEvery, 2..8, "轮") { longEvery = it }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("默认环境音", style = bodyStyle(14.sp, p.ink, FontWeight.Medium))
                    Text(
                        if (tracks.isEmpty()) "无默认，跟随首页当前" else tracks.joinToString(" · ") { "${soundName(it.soundId)} ${it.volume}%" },
                        style = bodyStyle(11.sp, p.ink3),
                    )
                }
                TextAction("选择", onClick = { showSoundPicker = true }, color = p.accent)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                if (homeTracks.isNotEmpty()) {
                    TextAction("使用首页当前混音", onClick = { tracks = homeTracks }, color = p.ink2, size = 12.sp)
                }
                if (tracks.isNotEmpty()) {
                    TextAction("清除默认", onClick = { tracks = emptyList() }, color = p.ink3, size = 12.sp)
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton("取消", onClick = { requestDismiss() }, modifier = Modifier.weight(1f), height = 48.dp)
                PrimaryButton(
                    "保存",
                    onClick = {
                        val n = name.trim()
                        if (n.isEmpty()) {
                            toast("请输入任务名称")
                            return@PrimaryButton
                        }
                        scope.launch {
                            val dup = app.repo.findActiveTaskByName(n)
                            if (dup != null && dup.id != task?.id) {
                                toast("已存在同名任务「${dup.name}」")
                                return@launch
                            }
                            val timerJson = if (useTimer) {
                                app.repo.timerToJson(TimerConfig(focusMin, shortMin, longMin, longEvery))
                            } else null
                            val tracksJson = app.repo.tracksToJson(tracks)
                            if (task == null) {
                                app.repo.createTask(n, colorIndex, note.trim().ifEmpty { null }, timerJson, tracksJson)
                                toast("已创建任务")
                            } else {
                                app.repo.updateTask(
                                    task.copy(
                                        name = n,
                                        colorIndex = colorIndex,
                                        note = note.trim().ifEmpty { null },
                                        timerOverride = timerJson,
                                        defaultTracks = tracksJson,
                                    ),
                                )
                                toast("已保存任务")
                            }
                            onDismiss()
                        }
                    },
                    modifier = Modifier.weight(1f), height = 48.dp, showArrow = false, textSize = 14.sp,
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showSoundPicker) {
        SoundPickerSheet(
            app = app,
            tracks = tracks,
            combos = combos,
            defaultVol = settings.defaultVol,
            allowPreview = false,
            onTracksChange = { tracks = it },
            onDismiss = { showSoundPicker = false },
        )
    }

    if (showDiscard) {
        ConfirmDialog(
            title = "放弃修改？",
            message = "当前任务有未保存的修改，返回后将丢失。",
            confirmText = "放弃修改",
            cancelText = "继续编辑",
            danger = true,
            onConfirm = {
                showDiscard = false
                onDismiss()
            },
            onDismiss = { showDiscard = false },
        )
    }
}

private data class TaskSnapshot(
    val name: String,
    val colorIndex: Int?,
    val note: String,
    val useTimer: Boolean,
    val focusMin: Int,
    val shortMin: Int,
    val longMin: Int,
    val longEvery: Int,
    val tracks: List<Track>,
)

@Composable
private fun TaskColorSwatch(hex: String?, selected: Boolean, onClick: () -> Unit) {
    val p = LocalPaper.current
    val c = if (hex == null) p.surface else parseHexColor(hex)
    Box(
        Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(c)
            .border(if (selected) 2.dp else 1.dp, if (selected) p.ink else p.lineStrong, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        if (hex == null) {
            Text("无", style = bodyStyle(9.sp, p.ink3))
        } else if (selected) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(Color.White))
        }
    }
}
