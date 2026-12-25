package com.pomodoro.paper.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pomodoro.paper.PomodoroApp
import com.pomodoro.paper.data.FocusSessionEntity
import com.pomodoro.paper.data.SettingsState
import com.pomodoro.paper.data.TaskEntity
import com.pomodoro.paper.domain.Stats
import com.pomodoro.paper.domain.addDays
import com.pomodoro.paper.domain.dayKey
import com.pomodoro.paper.domain.effectiveFocusSec
import com.pomodoro.paper.domain.formatDateLabel
import com.pomodoro.paper.domain.formatDurationCN
import com.pomodoro.paper.domain.formatFocusDuration
import com.pomodoro.paper.domain.formatMinSecCN
import com.pomodoro.paper.domain.formatMonthDay
import com.pomodoro.paper.domain.formatTimeRange
import com.pomodoro.paper.domain.startOfDay
import com.pomodoro.paper.ui.components.ColorDot
import com.pomodoro.paper.ui.components.ConfirmDialog
import com.pomodoro.paper.ui.components.EmptyState
import com.pomodoro.paper.ui.components.LocalToast
import com.pomodoro.paper.ui.components.PaperCard
import com.pomodoro.paper.ui.components.PaperDialog
import com.pomodoro.paper.ui.components.PaperSheet
import com.pomodoro.paper.ui.components.Segmented
import com.pomodoro.paper.ui.components.bodyStyle
import com.pomodoro.paper.ui.components.displayStyle
import com.pomodoro.paper.ui.theme.LocalPaper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val PAGE_SIZE = 30

@Composable
fun StatsScreen(
    app: PomodoroApp,
    settings: SettingsState,
    sessions: List<FocusSessionEntity>,
    tasks: List<TaskEntity>,
) {
    val p = LocalPaper.current
    val toast = LocalToast.current
    val scope = rememberCoroutineScope()
    val lifecycleTick = rememberPermissionTick()
    var segment by remember { mutableIntStateOf(0) }
    val now by produceState(System.currentTimeMillis(), lifecycleTick) {
        value = System.currentTimeMillis()
        while (true) {
            delay(15_000)
            value = System.currentTimeMillis()
        }
    }
    var detailDay by remember { mutableStateOf<Long?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        Text("统计", style = displayStyle(28.sp, FontWeight.SemiBold, 1.7.sp, p.ink))
        Spacer(Modifier.height(10.dp))
        Segmented(
            options = listOf("概览", "趋势", "任务", "历史"),
            selected = segment,
            onSelect = { segment = it },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        when (segment) {
            0 -> OverviewTab(
                sessions = sessions,
                settings = settings,
                now = now,
                onDayClick = { detailDay = it },
                modifier = Modifier.weight(1f),
            )
            1 -> TrendTab(
                sessions = sessions,
                now = now,
                onDayClick = { detailDay = it },
                modifier = Modifier.weight(1f),
            )
            2 -> TaskTab(
                sessions = sessions,
                tasks = tasks,
                now = now,
                modifier = Modifier.weight(1f),
            )
            else -> HistoryTab(
                sessions = sessions,
                onDelete = { id ->
                    scope.launch {
                        app.repo.deleteSession(id)
                        toast("已删除记录")
                    }
                },
                modifier = Modifier.weight(1f),
            )
        }
    }

    detailDay?.let { day ->
        DayDetailDialog(dayStart = day, sessions = sessions, onDismiss = { detailDay = null })
    }
}

/* ================= 概览 ================= */

@Composable
private fun OverviewTab(
    sessions: List<FocusSessionEntity>,
    settings: SettingsState,
    now: Long,
    onDayClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPaper.current
    val today = Stats.todayStats(sessions, now)
    val hasAnyToday = today.completed > 0 || today.abandoned > 0 || today.focusSec > 0
    val heatmap = Stats.heatmap(sessions, now)

    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        // 2×2 卡片
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            StatCard(
                label = "今日番茄",
                value = if (settings.goalOn) "${today.completed}/${settings.goal}" else "${today.completed}",
                sub = if (settings.goalOn) null else "目标已关闭",
                modifier = Modifier.weight(1f),
            ) {
                if (settings.goalOn) {
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(p.line),
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth((today.completed.toFloat() / settings.goal.coerceAtLeast(1)).coerceIn(0f, 1f))
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(p.accent),
                        )
                    }
                }
            }
            StatCard(
                label = "专注时长",
                value = formatFocusDuration(today.focusSec),
                sub = null,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            StatCard(
                label = "放弃次数",
                value = "${today.abandoned}",
                sub = "次",
                modifier = Modifier.weight(1f),
            )
            StatCard(
                label = "封锁离开",
                value = "${today.leaveCount} 次",
                sub = formatMinSecCN(today.leaveSec),
                modifier = Modifier.weight(1f),
            )
        }
        if (!hasAnyToday) {
            Spacer(Modifier.height(10.dp))
            PaperCard(Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                Text(
                    "今天还没有完成的番茄，去首页开始第一个吧",
                    style = bodyStyle(12.5.sp, p.ink2),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("近 12 周", style = bodyStyle(12.sp, p.ink2, FontWeight.Medium))
        Spacer(Modifier.height(8.dp))
        PaperCard(Modifier.fillMaxWidth(), contentPadding = 14.dp) {
            // 7 行（周一..周日）× 12 列
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (row in 0 until 7) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                        for (col in 0 until 12) {
                            val cell = heatmap[col][row]
                            val color = when {
                                cell.inFuture -> p.surface2.copy(alpha = 0.45f)
                                cell.level == 0 -> p.surface2
                                else -> p.accent.copy(alpha = listOf(0f, 0.28f, 0.5f, 0.75f, 1f)[cell.level])
                            }
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(20.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(color)
                                    .clickable(enabled = !cell.inFuture) { onDayClick(cell.dayStart) },
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("少", style = bodyStyle(10.5.sp, p.ink3))
                Spacer(Modifier.width(6.dp))
                listOf(0f, 0.28f, 0.5f, 0.75f, 1f).forEach { a ->
                    Box(
                        Modifier
                            .size(12.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (a == 0f) p.surface2 else p.accent.copy(alpha = a)),
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text("多", style = bodyStyle(10.5.sp, p.ink3))
                Spacer(Modifier.weight(1f))
                Text("点击格子查看当日详情", style = bodyStyle(10.5.sp, p.ink3))
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    sub: String?,
    modifier: Modifier = Modifier,
    extra: @Composable () -> Unit = {},
) {
    val p = LocalPaper.current
    PaperCard(modifier = modifier, contentPadding = 14.dp) {
        Text(label, style = bodyStyle(11.sp, p.ink3, FontWeight.Medium).copy(letterSpacing = 1.sp))
        Spacer(Modifier.height(6.dp))
        Text(
            value,
            style = displayStyle(24.sp, FontWeight.SemiBold, 0.2.sp, p.ink).copy(fontFeatureSettings = "tnum"),
            maxLines = 1,
        )
        if (sub != null) {
            Text(sub, style = bodyStyle(11.sp, p.ink3))
        }
        extra()
    }
}

/* ================= 趋势 ================= */

@Composable
private fun TrendTab(
    sessions: List<FocusSessionEntity>,
    now: Long,
    onDayClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPaper.current
    var range by remember { mutableIntStateOf(0) }
    val days = if (range == 0) Stats.weekDays(now) else Stats.monthDays(now)
    val bars = Stats.dayBars(sessions, days)
    val maxCount = bars.maxOfOrNull { it.count } ?: 0
    val totalCompleted = bars.sumOf { it.count }
    val totalFocus = bars.sumOf { it.focusSec }
    val totalAbandoned = bars.sumOf { it.abandoned }
    val todayStart = startOfDay(now)

    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Segmented(
            options = listOf("本周", "本月"),
            selected = range,
            onSelect = { range = it },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        PaperCard(Modifier.fillMaxWidth(), contentPadding = 12.dp) {
            if (maxCount == 0) {
                EmptyState("所选范围内还没有专注记录")
            } else {
                Row(
                    Modifier.fillMaxWidth().height(170.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    bars.forEach { bar ->
                        val fraction = if (maxCount > 0) bar.count.toFloat() / maxCount else 0f
                        Column(
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .clickable { onDayClick(bar.dayStart) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                        ) {
                            Text(
                                if (bar.count > 0) "${bar.count}" else "",
                                style = bodyStyle(9.5.sp, p.ink2).copy(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                            )
                            Spacer(Modifier.height(2.dp))
                            Box(
                                Modifier
                                    .fillMaxWidth(0.62f)
                                    .height((fraction * 120f).dp.coerceAtLeast(if (bar.count > 0) 3.dp else 0.dp))
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(if (bar.count > 0) p.accent else Color.Transparent),
                            )
                            Spacer(Modifier.height(5.dp))
                            val showLabel = if (range == 0) true else {
                                val d = bar.dayOfMonth
                                d == 1 || d % 5 == 0 || d == bars.last().dayOfMonth
                            }
                            Text(
                                when {
                                    range == 0 -> listOf("一", "二", "三", "四", "五", "六", "日")[bars.indexOf(bar)]
                                    showLabel -> "${bar.dayOfMonth}"
                                    else -> ""
                                },
                                style = bodyStyle(9.5.sp, if (bar.dayStart == todayStart) p.accent else p.ink3),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        if (maxCount > 0) {
            Text(
                "共 $totalCompleted 个番茄 · 专注 ${formatFocusDuration(totalFocus)} · 放弃 $totalAbandoned 次",
                style = bodyStyle(12.sp, p.ink2),
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text("点击柱体查看当日详情", style = bodyStyle(11.sp, p.ink3), modifier = Modifier.padding(horizontal = 4.dp))
        }
        Spacer(Modifier.height(16.dp))
    }
}

/* ================= 任务汇总 ================= */

@Composable
private fun TaskTab(
    sessions: List<FocusSessionEntity>,
    tasks: List<TaskEntity>,
    now: Long,
    modifier: Modifier = Modifier,
) {
    val p = LocalPaper.current
    var range by remember { mutableIntStateOf(0) }
    val (start, end) = when (range) {
        0 -> {
            val w = Stats.weekDays(now)
            w.first() to addDays(w.last(), 1)
        }
        1 -> {
            val m = Stats.monthDays(now)
            m.first() to addDays(m.last(), 1)
        }
        else -> 0L to Long.MAX_VALUE
    }
    val list = Stats.taskSummaries(sessions, tasks, start, end)

    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Segmented(
            options = listOf("本周", "本月", "全部"),
            selected = range,
            onSelect = { range = it },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        if (list.isEmpty()) {
            EmptyState("所选范围内还没有专注记录")
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                list.forEach { item ->
                    PaperCard(Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ColorDot(item.colorIndex, 10.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        item.name,
                                        style = bodyStyle(14.sp, p.ink, FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (item.isDeleted) {
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "已删除",
                                            style = bodyStyle(10.sp, p.ink3),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(p.surface2)
                                                .padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "最近专注 ${item.lastFocusedAt?.let { formatMonthDay(it) } ?: "—"}",
                                    style = bodyStyle(11.sp, p.ink3),
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "${item.completed} 个",
                                    style = displayStyle(17.sp, FontWeight.SemiBold, 0.sp, p.ink).copy(fontFeatureSettings = "tnum"),
                                )
                                Text(
                                    formatFocusDuration(item.focusSec),
                                    style = bodyStyle(11.sp, p.ink3),
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

/* ================= 历史明细 ================= */

@Composable
private fun HistoryTab(
    sessions: List<FocusSessionEntity>,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPaper.current
    val counted = Stats.historyCounted(sessions)
    var pages by remember { mutableIntStateOf(1) }
    var actionRecord by remember { mutableStateOf<FocusSessionEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<FocusSessionEntity?>(null) }
    val shown = counted.take(pages * PAGE_SIZE)
    val hasMore = shown.size < counted.size

    if (counted.isEmpty()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            EmptyState("暂无历史记录")
        }
    } else {
        LazyColumn(modifier = modifier.fillMaxWidth()) {
            item {
                Text(
                    "长按单条记录可删除",
                    style = bodyStyle(11.sp, p.ink3),
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                )
            }
            val grouped = shown.groupBy { dayKey(it.startedAt) }
            grouped.forEach { (_, list) ->
                val dayStart = startOfDay(list.first().startedAt)
                val dayCompleted = Stats.dayStats(sessions, dayStart).completed
                item(key = "header_${dayKey(dayStart)}") {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp, start = 4.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(formatDateLabel(dayStart), style = bodyStyle(12.5.sp, p.ink, FontWeight.SemiBold))
                        Spacer(Modifier.width(8.dp))
                        Text("$dayCompleted 个番茄", style = bodyStyle(11.sp, p.ink3))
                    }
                }
                items(list, key = { it.id }) { record ->
                    HistoryRow(record = record, onClick = {}, onLongClick = { actionRecord = record })
                }
            }
            if (hasMore) {
                item {
                    LaunchedEffect(pages, shown.size) {
                        delay(120)
                        pages += 1
                    }
                    Text(
                        "加载更多…",
                        style = bodyStyle(11.sp, p.ink3),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                    )
                }
            } else {
                item {
                    Text(
                        "没有更早的记录了",
                        style = bodyStyle(11.sp, p.ink3),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                    )
                }
            }
        }
    }

    actionRecord?.let { record ->
        PaperSheet(title = "记录操作", onDismiss = { actionRecord = null }) {
            Column(Modifier.fillMaxWidth()) {
                Text(record.taskNameSnapshot, style = bodyStyle(13.5.sp, p.ink, FontWeight.Medium))
                Text(
                    "${formatTimeRange(record.startedAt, record.endedAt)} · ${formatFocusDuration(record.effectiveFocusSec())}",
                    style = bodyStyle(11.5.sp, p.ink3),
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            deleteTarget = record
                            actionRecord = null
                        }
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                ) {
                    Text("删除记录", style = bodyStyle(14.5.sp, p.danger, FontWeight.Medium))
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    deleteTarget?.let { record ->
        ConfirmDialog(
            title = "删除记录",
            message = "删除后统计与图表将同步更新，且不可恢复。",
            confirmText = "删除",
            danger = true,
            onConfirm = {
                val id = record.id
                deleteTarget = null
                onDelete(id)
            },
            onDismiss = { deleteTarget = null },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryRow(
    record: FocusSessionEntity,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val p = LocalPaper.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(p.surface)
            .border(1.dp, p.line.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ColorDot(record.colorSnapshot, 10.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                record.taskNameSnapshot,
                style = bodyStyle(13.5.sp, p.ink, FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "${formatTimeRange(record.startedAt, record.endedAt)} · ${formatFocusDuration(record.effectiveFocusSec())}",
                style = bodyStyle(11.sp, p.ink3),
            )
            if (record.leaveCount > 0) {
                Text(
                    "离开 ${record.leaveCount} 次",
                    style = bodyStyle(10.5.sp, p.accent),
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            if (record.status == "completed") "完成" else "放弃",
            style = bodyStyle(11.sp, if (record.status == "completed") p.accent else p.ink3, FontWeight.SemiBold),
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(if (record.status == "completed") p.accentSoft else p.surface2)
                .padding(horizontal = 9.dp, vertical = 4.dp),
        )
    }
}

/* ================= 当日详情 ================= */

@Composable
private fun DayDetailDialog(
    dayStart: Long,
    sessions: List<FocusSessionEntity>,
    onDismiss: () -> Unit,
) {
    val p = LocalPaper.current
    val st = Stats.dayStats(sessions, dayStart)
    PaperDialog(onDismiss = onDismiss) {
        Text(formatDateLabel(dayStart), style = displayStyle(19.sp, FontWeight.SemiBold, 0.6.sp, p.ink))
        Spacer(Modifier.height(12.dp))
        DetailRow("番茄数", "${st.completed} 个")
        DetailRow("专注时长", formatFocusDuration(st.focusSec))
        DetailRow("放弃次数", "${st.abandoned} 次")
        DetailRow("离开次数", "${st.leaveCount} 次")
        DetailRow("离开时长", formatMinSecCN(st.leaveSec))
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(p.surface2)
                .clickable { onDismiss() }
                .padding(vertical = 11.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("关闭", style = bodyStyle(13.5.sp, p.ink, FontWeight.Medium))
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    val p = LocalPaper.current
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Text(label, style = bodyStyle(13.sp, p.ink2), modifier = Modifier.weight(1f))
        Text(value, style = bodyStyle(13.sp, p.ink, FontWeight.Medium))
    }
}
