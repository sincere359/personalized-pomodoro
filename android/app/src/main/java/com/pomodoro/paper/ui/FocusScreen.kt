package com.pomodoro.paper.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pomodoro.paper.PomodoroApp
import com.pomodoro.paper.R
import com.pomodoro.paper.data.SettingsState
import com.pomodoro.paper.data.SoundComboEntity
import com.pomodoro.paper.domain.SOUNDS
import com.pomodoro.paper.domain.Track
import com.pomodoro.paper.domain.formatClock
import com.pomodoro.paper.domain.formatTimeHM
import com.pomodoro.paper.domain.soundName
import com.pomodoro.paper.service.SessionUi
import com.pomodoro.paper.ui.components.ConfirmDialog
import com.pomodoro.paper.ui.components.GhostButton
import com.pomodoro.paper.ui.components.IconBtn
import com.pomodoro.paper.ui.components.LocalToast
import com.pomodoro.paper.ui.components.LongPressProgressButton
import com.pomodoro.paper.ui.components.PaperSheet
import com.pomodoro.paper.ui.components.PrimaryButton
import com.pomodoro.paper.ui.components.SoundGridItem
import com.pomodoro.paper.ui.components.TextAction
import com.pomodoro.paper.ui.components.TrackRow
import com.pomodoro.paper.ui.components.bodyStyle
import com.pomodoro.paper.ui.components.displayStyle
import com.pomodoro.paper.ui.theme.LocalPaper
import com.pomodoro.paper.util.Permissions
import kotlinx.coroutines.launch

@Composable
fun FocusScreen(
    app: PomodoroApp,
    settings: SettingsState,
    sessionUi: SessionUi,
    combos: List<SoundComboEntity>,
    requestAbandonConfirm: Boolean,
    onConsumedAbandonRequest: () -> Unit,
    onMinimize: () -> Unit,
) {
    val p = LocalPaper.current
    val toast = LocalToast.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showAbandon by remember { mutableStateOf(false) }
    var showEnvSheet by remember { mutableStateOf(false) }

    LaunchedEffect(requestAbandonConfirm) {
        if (requestAbandonConfirm) {
            showAbandon = true
            onConsumedAbandonRequest()
        }
    }

    val isBreak = sessionUi.isBreak
    val paused = sessionUi.paused
    val mainColor = if (isBreak) p.ok else p.accent
    val remain = sessionUi.remainSec
    val total = sessionUi.plannedSec.coerceAtLeast(1)
    val remainFraction = (remain.toFloat() / total).coerceIn(0f, 1f)
    val elapsedFraction = (1f - remainFraction).coerceIn(0f, 1f)
    val minimal = settings.clockStyle == "minimal"
    val blockMissing = !isBreak && settings.blockOn && !Permissions.blockReady(context)

    val bgBrush = if (p.isDark) {
        Brush.verticalGradient(listOf(Color(0xFF23201C), Color(0xFF181613)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFFCF8F0), Color(0xFFF5F0E6)))
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(bgBrush),
    ) {
        if (minimal) {
            // 纯数字极简：顶部全宽 2dp 进度线（随已过时间增长）
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(p.ringTrack),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(elapsedFraction)
                        .height(2.dp)
                        .background(mainColor),
                )
            }
        }
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 顶部栏
            Row(
                Modifier.fillMaxWidth().padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBtn(
                    R.drawable.ic_chev_down,
                    "最小化",
                    onClick = onMinimize,
                    tint = p.ink2,
                    size = 22.dp,
                )
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (isBreak) {
                        Text(
                            if (sessionUi.phase == com.pomodoro.paper.domain.Phase.LONG_BREAK) "长休" else "短休",
                            style = displayStyle(19.sp, FontWeight.SemiBold, 0.6.sp, p.ink),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "已完成 ${sessionUi.roundPos}/${sessionUi.roundTotal} 个番茄",
                            style = bodyStyle(10.5.sp, p.ink3).copy(letterSpacing = 1.6.sp),
                        )
                    } else {
                        Text(
                            sessionUi.taskName,
                            style = displayStyle(19.sp, FontWeight.SemiBold, 0.6.sp, p.ink),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "第 ${sessionUi.roundPos}/${sessionUi.roundTotal} 个番茄",
                            style = bodyStyle(10.5.sp, p.ink3).copy(letterSpacing = 1.6.sp),
                        )
                    }
                }
                Spacer(Modifier.width(44.dp))
            }

            // 自动开始下一段 2 秒提示
            Box(Modifier.height(30.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (sessionUi.autoTip != null) {
                    Text(
                        sessionUi.autoTip,
                        style = bodyStyle(12.sp, mainColor, FontWeight.SemiBold),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(mainColor.copy(alpha = 0.12f))
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }

            // 中央时钟
            Box(
                Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                if (minimal) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            formatClock(remain),
                            style = displayStyle(
                                if (remain >= 3600) 76.sp else 96.sp,
                                FontWeight.Medium,
                                0.sp,
                                if (paused) p.ink.copy(alpha = 0.32f) else p.ink,
                            ).copy(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(10.dp))
                        EndAtLabel(paused, remain, p.ink2)
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(260.dp), contentAlignment = Alignment.Center) {
                            Canvas(Modifier.fillMaxSize()) {
                                val stroke = 10.dp.toPx()
                                val inset = stroke / 2f
                                val arcSize = Size(size.width - stroke, size.height - stroke)
                                drawArc(
                                    color = p.ringTrack,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                                )
                                if (remainFraction > 0f) {
                                    drawArc(
                                        color = mainColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f * remainFraction,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                                    )
                                }
                            }
                            Text(
                                formatClock(remain),
                                style = displayStyle(
                                    if (remain >= 3600) 52.sp else 66.sp,
                                    FontWeight.Medium,
                                    0.2.sp,
                                    if (paused) p.ink.copy(alpha = 0.32f) else p.ink,
                                ).copy(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                        EndAtLabel(paused, remain, p.ink2)
                    }
                }
            }

            // 环境音状态
            if (blockMissing) {
                Text(
                    "封锁未生效：缺少权限",
                    style = bodyStyle(11.sp, p.accent),
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
            val activeTracks = if (isBreak) sessionUi.restTracks else sessionUi.tracks
            val envText = when {
                activeTracks.isEmpty() -> "静音"
                else -> activeTracks.joinToString(" · ") { "${soundName(it.soundId)} ${it.volume}%" }
            } + if (sessionUi.audioPaused) " · 已暂停" else ""
            Row(
                Modifier
                    .clip(RoundedCornerShape(22.dp))
                    .background(p.surface)
                    .border(1.dp, p.line, RoundedCornerShape(22.dp))
                    .clickable { showEnvSheet = true }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painterResource(R.drawable.ic_volume),
                    contentDescription = null,
                    tint = if (activeTracks.isEmpty()) p.ink3 else mainColor,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    envText,
                    style = bodyStyle(12.sp, if (activeTracks.isEmpty()) p.ink3 else p.ink2, FontWeight.Medium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 240.dp),
                )
            }
            if (sessionUi.audioPaused && activeTracks.isNotEmpty()) {
                TextAction("继续播放环境音", onClick = { app.session.resumeAudio() }, color = mainColor, size = 12.sp)
            }

            // 底部控制区
            Spacer(Modifier.height(18.dp))
            if (isBreak) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TextAction(
                        text = if (paused) "继续" else "暂停",
                        onClick = { scope.launch { if (paused) app.session.resume() else app.session.pause() } },
                        color = p.ink2,
                        size = 14.sp,
                        modifier = Modifier.width(64.dp),
                    )
                    PrimaryButton(
                        text = "跳过休息",
                        onClick = { scope.launch { app.session.skipBreak() } },
                        modifier = Modifier.weight(1f),
                        height = 56.dp,
                        showArrow = false,
                        textSize = 16.sp,
                    )
                }
            } else {
                Row(
                    Modifier.fillMaxWidth().height(84.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(Modifier.width(96.dp), contentAlignment = Alignment.CenterStart) {
                        if (settings.strict) {
                            LongPressProgressButton(
                                text = "长按放弃",
                                onComplete = {
                                    scope.launch {
                                        app.session.abandon()
                                        onMinimize()
                                    }
                                },
                                onTap = { toast("严格模式：长按 3 秒放弃") },
                                modifier = Modifier.width(92.dp),
                            )
                        } else {
                            TextAction(
                                text = "放弃",
                                onClick = { showAbandon = true },
                                color = p.ink3,
                                size = 14.sp,
                            )
                        }
                    }
                    if (!settings.strict) {
                        Box(
                            Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(p.btnBg)
                                .clickable {
                                    scope.launch { if (paused) app.session.resume() else app.session.pause() }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painterResource(if (paused) R.drawable.ic_play else R.drawable.ic_pause),
                                contentDescription = if (paused) "继续" else "暂停",
                                tint = p.btnInk,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    } else {
                        Spacer(Modifier.size(72.dp))
                    }
                    Box(Modifier.width(96.dp), contentAlignment = Alignment.CenterEnd) {
                        TextAction(
                            text = "声音",
                            onClick = { showEnvSheet = true },
                            color = p.ink2,
                            size = 14.sp,
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                if (isBreak) "休息一下，准备下一段专注" else "屏幕保持常亮 · 专注中封锁其他 App",
                style = bodyStyle(10.5.sp, p.ink3).copy(letterSpacing = 1.2.sp),
            )
            Spacer(Modifier.height(14.dp))
        }

        // 暂停标签（圆环/数字上方）
        if (paused) {
            Box(Modifier.fillMaxSize().padding(top = 86.dp), contentAlignment = Alignment.TopCenter) {
                Text(
                    "已暂停",
                    style = bodyStyle(11.sp, p.ink2, FontWeight.SemiBold).copy(letterSpacing = 1.4.sp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(p.surface2)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
        }
    }

    if (showAbandon) {
        ConfirmDialog(
            title = "放弃本次专注？",
            message = "放弃后记为「放弃」，不进入休息；已专注的实际时长会计入统计，本次不计番茄数。",
            confirmText = "放弃",
            cancelText = "继续专注",
            danger = true,
            onConfirm = {
                showAbandon = false
                scope.launch {
                    app.session.abandon()
                    onMinimize()
                }
            },
            onDismiss = { showAbandon = false },
        )
    }

    if (showEnvSheet) {
        FocusEnvSheet(
            app = app,
            settings = settings,
            sessionUi = sessionUi,
            combos = combos,
            onDismiss = { showEnvSheet = false },
        )
    }
}

@Composable
private fun EndAtLabel(paused: Boolean, remain: Int, color: Color) {
    if (paused) {
        Text("已暂停", style = displayStyle(13.sp, FontWeight.Normal, 0.8.sp, color))
    } else {
        val endAt = formatTimeHM(System.currentTimeMillis() + remain * 1000L)
        Text("预计 $endAt 结束", style = displayStyle(13.sp, FontWeight.Normal, 0.8.sp, color))
    }
}

@Composable
private fun FocusEnvSheet(
    app: PomodoroApp,
    settings: SettingsState,
    sessionUi: SessionUi,
    combos: List<SoundComboEntity>,
    onDismiss: () -> Unit,
) {
    val p = LocalPaper.current
    val scope = rememberCoroutineScope()
    val isBreak = sessionUi.isBreak
    val tracks = if (isBreak) sessionUi.restTracks else sessionUi.tracks
    PaperSheet(title = if (isBreak) "休息音轨" else "环境音", onDismiss = onDismiss) {
        Column(Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
            if (isBreak) {
                Text("休息段单选一条音轨，再点一次恢复静音", style = bodyStyle(11.5.sp, p.ink3))
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SOUNDS.chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            row.forEach { def ->
                                val selected = tracks.any { it.soundId == def.id }
                                SoundGridItem(
                                    def = def,
                                    selected = selected,
                                    onToggle = {
                                        scope.launch {
                                            app.session.setBreakRestSound(if (selected) null else def.id)
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            } else {
                Text("已选音轨（${tracks.size}/3）", style = bodyStyle(12.sp, p.ink2, FontWeight.Medium))
                Spacer(Modifier.height(6.dp))
                if (tracks.isEmpty()) {
                    Text("当前静音", style = bodyStyle(12.5.sp, p.ink3), modifier = Modifier.padding(vertical = 8.dp))
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        tracks.forEach { t ->
                            TrackRow(
                                track = t,
                                onVolume = { v -> scope.launch { app.session.setActiveTrackVolume(t.soundId, v) } },
                                onRemove = { scope.launch { app.session.removeActiveTrack(t.soundId) } },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("切换组合", style = bodyStyle(12.sp, p.ink2, FontWeight.Medium))
                Spacer(Modifier.height(6.dp))
                if (combos.isEmpty()) {
                    Text("还没有保存的组合", style = bodyStyle(12.sp, p.ink3))
                } else {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        combos.forEach { combo ->
                            Text(
                                combo.name,
                                style = bodyStyle(12.5.sp, p.ink, FontWeight.Medium),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(p.bg)
                                    .border(1.dp, p.line, RoundedCornerShape(12.dp))
                                    .clickable {
                                        val tt = app.repo.parseTracks(combo.tracks)
                                        if (tt.isNotEmpty()) scope.launch { app.session.applyComboToActive(tt) }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GhostButton(
                        "静音",
                        onClick = { scope.launch { app.session.muteActive() } },
                        modifier = Modifier.weight(1f),
                        height = 46.dp,
                        enabled = tracks.isNotEmpty(),
                    )
                    GhostButton("收起", onClick = onDismiss, modifier = Modifier.weight(1f), height = 46.dp)
                }
            }
        }
    }
}
