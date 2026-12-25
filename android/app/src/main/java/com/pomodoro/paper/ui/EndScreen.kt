package com.pomodoro.paper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pomodoro.paper.PomodoroApp
import com.pomodoro.paper.R
import com.pomodoro.paper.domain.PendingEnd
import com.pomodoro.paper.domain.formatClock
import com.pomodoro.paper.domain.formatMinSecCN
import com.pomodoro.paper.ui.components.bodyStyle
import com.pomodoro.paper.ui.components.displayStyle
import com.pomodoro.paper.ui.theme.LocalPaper
import kotlinx.coroutines.launch

@Composable
fun EndScreen(
    app: PomodoroApp,
    pending: PendingEnd,
) {
    val p = LocalPaper.current
    val scope = rememberCoroutineScope()
    val isFocusDone = pending.kind == "focusDone"
    val accent = p.accent

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF26211A), Color(0xFF1B1813)))),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(0.7f))
            // 徽章
            Box(
                Modifier
                    .size(68.dp)
                    .clip(if (isFocusDone) CircleShape else RoundedCornerShape(22.dp))
                    .border(1.dp, accent, if (isFocusDone) CircleShape else RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(if (isFocusDone) R.drawable.ic_check else R.drawable.ic_leaf),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                if (isFocusDone) "FOCUS COMPLETE" else "BREAK OVER",
                style = bodyStyle(11.sp, p.endInk2).copy(letterSpacing = 2.2.sp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                if (isFocusDone) "专注完成" else "休息结束",
                style = displayStyle(36.sp, FontWeight.SemiBold, 2.2.sp, p.endInk),
            )
            Spacer(Modifier.height(12.dp))

            if (isFocusDone) {
                Text(
                    pending.taskName,
                    style = bodyStyle(15.sp, p.endInk, FontWeight.Medium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    "${pending.focusMin} 分钟 · 刚刚完成",
                    style = bodyStyle(12.sp, p.endInk2),
                )
                if (pending.goalHit) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "今日目标达成 ${pending.doneToday}/${pending.goal}",
                        style = bodyStyle(12.sp, accent, FontWeight.SemiBold),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    if (pending.leaveCount > 0) {
                        "本次离开 ${pending.leaveCount} 次 · 共 ${formatMinSecCN(pending.leaveSec)}"
                    } else {
                        "全程专注，没有离开"
                    },
                    style = bodyStyle(12.5.sp, p.endInk2),
                )
            } else {
                Text(
                    "完成下一段专注，继续今天的节奏",
                    style = bodyStyle(13.sp, p.endInk2),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    pending.taskName,
                    style = bodyStyle(15.sp, p.endInk, FontWeight.Medium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    "已完成 ${pending.completedInCycle}/${pending.longEvery} 个番茄",
                    style = bodyStyle(12.sp, p.endInk2),
                )
            }

            Spacer(Modifier.weight(1f))

            // 主按钮
            val primaryText = if (isFocusDone) {
                "开始休息 ${formatClock(pending.breakMin * 60)}"
            } else {
                "开始下一个番茄 ${formatClock(pending.nextFocusMin * 60)}"
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(p.endBtnBg)
                    .clickable {
                        scope.launch {
                            if (isFocusDone) app.session.startBreakFromPending()
                            else app.session.startNextFromPending()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    primaryText,
                    style = displayStyle(17.sp, FontWeight.SemiBold, 1.2.sp, p.endBtnInk),
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(10.dp))
            // 次按钮
            val secondaryText = if (isFocusDone) "跳过休息" else "稍后"
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, Color(0x55F4EFE6), RoundedCornerShape(16.dp))
                    .clickable {
                        scope.launch {
                            if (isFocusDone) app.session.skipBreakFromPending()
                            else app.session.laterFromPending()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    secondaryText,
                    style = bodyStyle(14.sp, p.endInk2, FontWeight.Medium),
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
