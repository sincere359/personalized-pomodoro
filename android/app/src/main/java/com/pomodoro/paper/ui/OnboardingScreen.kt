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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.pomodoro.paper.PomodoroApp
import com.pomodoro.paper.R
import com.pomodoro.paper.ui.components.IconBtn
import com.pomodoro.paper.ui.components.PaperCard
import com.pomodoro.paper.ui.components.PrimaryButton
import com.pomodoro.paper.ui.components.TextAction
import com.pomodoro.paper.ui.components.bodyStyle
import com.pomodoro.paper.ui.components.displayStyle
import com.pomodoro.paper.ui.theme.LocalPaper
import com.pomodoro.paper.util.PERM_ITEMS
import com.pomodoro.paper.util.PermKey
import com.pomodoro.paper.util.PermStatus
import com.pomodoro.paper.util.Permissions
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    app: PomodoroApp,
    startAtPermissions: Boolean = false,
    onDone: () -> Unit,
) {
    val p = LocalPaper.current
    val scope = rememberCoroutineScope()
    var step by remember { mutableStateOf(if (startAtPermissions) 1 else 0) }

    fun finish() {
        scope.launch {
            app.prefs.setOnboardingDone(true)
            onDone()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(p.bg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        if (step == 0) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
            ) {
                Spacer(Modifier.height(56.dp))
                Box(
                    Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(p.accentSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_tomato),
                        contentDescription = null,
                        tint = p.accent,
                        modifier = Modifier.size(32.dp),
                    )
                }
                Spacer(Modifier.height(22.dp))
                Text("只属于你的番茄钟", style = displayStyle(36.sp, FontWeight.SemiBold, 1.1.sp, p.ink))
                Spacer(Modifier.height(10.dp))
                Text(
                    "安静、可靠、完全离线。\n开始只需要三步：写任务、选时长、点开始。",
                    style = displayStyle(15.sp, FontWeight.Normal, 0.8.sp, p.ink2).copy(lineHeight = 28.sp),
                )
                Spacer(Modifier.height(28.dp))
                FeatureRow(R.drawable.ic_tomato, "常亮大时钟", "专注时屏幕保持常亮，一眼看清剩余时间")
                Spacer(Modifier.height(10.dp))
                FeatureRow(R.drawable.ic_lock, "封锁其他 App", "专注中挡住会让你分心的应用，并记录离开")
                Spacer(Modifier.height(10.dp))
                FeatureRow(R.drawable.ic_volume, "离线环境音", "12 种内置音效可混音，数据只存在本机")
                Spacer(Modifier.height(36.dp))
                PrimaryButton(
                    "开始设置",
                    onClick = { step = 1 },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TextAction("稍后再说", onClick = { finish() }, color = p.ink3, size = 13.sp)
                }
                Spacer(Modifier.height(24.dp))
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    IconBtn(
                        R.drawable.ic_chev_right,
                        "返回",
                        onClick = {
                            if (startAtPermissions) finish() else step = 0
                        },
                        tint = p.ink2,
                        rotate = 180f,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("权限引导", style = bodyStyle(12.sp, p.ink3, FontWeight.Medium))
                }
                Spacer(Modifier.height(4.dp))
                Text("把权限交给它之前", style = displayStyle(28.sp, FontWeight.SemiBold, 1.2.sp, p.ink))
                Spacer(Modifier.height(6.dp))
                Text(
                    "以下权限只用于本地计时、提醒与封锁。可以跳过，之后在 设置 → 应用封锁 → 权限检查 补齐。",
                    style = bodyStyle(12.5.sp, p.ink2).copy(lineHeight = 19.sp),
                )
                Spacer(Modifier.height(10.dp))
                PermissionList(app)
                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    "完成，进入首页",
                    onClick = { finish() },
                    modifier = Modifier.fillMaxWidth(),
                    height = 54.dp,
                    showArrow = false,
                    textSize = 16.sp,
                )
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TextAction("稍后设置", onClick = { finish() }, color = p.ink3, size = 13.sp)
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun FeatureRow(icon: Int, title: String, desc: String) {
    val p = LocalPaper.current
    PaperCard(Modifier.fillMaxWidth(), contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(p.surface2),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(icon), contentDescription = null, tint = p.accent, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = bodyStyle(14.sp, p.ink, FontWeight.SemiBold))
                Text(desc, style = bodyStyle(11.5.sp, p.ink3).copy(lineHeight = 16.sp))
            }
        }
    }
}

@Composable
fun rememberPermissionTick(): Int {
    val lifecycleOwner = LocalLifecycleOwner.current
    var tick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) tick++
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }
    return tick
}

@Composable
fun PermissionList(app: PomodoroApp) {
    val p = LocalPaper.current
    val context = LocalContext.current
    val tick = rememberPermissionTick()
    var groups = PERM_ITEMS.map { it.group }.distinct()
    groups.forEach { group ->
        Text(
            group,
            style = bodyStyle(11.sp, p.ink3, FontWeight.Medium).copy(letterSpacing = 1.6.sp),
            modifier = Modifier.padding(start = 6.dp, top = 8.dp, bottom = 4.dp),
        )
        PaperCard(Modifier.fillMaxWidth(), contentPadding = 0.dp, radius = 16.dp) {
            val items = PERM_ITEMS.filter { it.group == group }
            items.forEachIndexed { idx, item ->
                val status = remember(tick, item.key) { Permissions.status(context, item.key) }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(item.name, style = bodyStyle(13.5.sp, p.ink, FontWeight.Medium))
                        Text(item.desc, style = bodyStyle(11.sp, p.ink3).copy(lineHeight = 15.sp))
                        if (status == PermStatus.UNKNOWN) {
                            Text("路径：${item.path}", style = bodyStyle(10.5.sp, p.ink3).copy(lineHeight = 14.sp))
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    when (status) {
                        PermStatus.GRANTED -> Text(
                            "已授权",
                            style = bodyStyle(11.5.sp, p.ok, FontWeight.SemiBold),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(p.ok.copy(alpha = 0.12f))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                        PermStatus.DENIED -> Text(
                            "去设置",
                            style = bodyStyle(11.5.sp, p.accent, FontWeight.SemiBold),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .border(1.dp, p.accent.copy(alpha = 0.6f), RoundedCornerShape(999.dp))
                                .clickable { Permissions.open(context, item.key) }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                        PermStatus.UNKNOWN -> Text(
                            "去确认",
                            style = bodyStyle(11.5.sp, p.ink2, FontWeight.Medium),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .border(1.dp, p.lineStrong, RoundedCornerShape(999.dp))
                                .clickable { Permissions.open(context, item.key) }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
                if (idx < items.lastIndex) {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(1.dp).background(p.line.copy(alpha = 0.6f)))
                }
            }
        }
    }
}

/** 权限检查全屏页（设置 → 应用封锁 → 权限检查）。 */
@Composable
fun PermissionCenterScreen(
    app: PomodoroApp,
    onBack: () -> Unit,
    onOpenGuide: () -> Unit,
) {
    val p = LocalPaper.current
    val context = LocalContext.current
    val tick = rememberPermissionTick()
    val blockReady = remember(tick) { Permissions.blockReady(context) }
    val missingBlock = remember(tick) { Permissions.missingBlockCount(context) }
    Column(
        Modifier
            .fillMaxSize()
            .background(p.bg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBtn(
                R.drawable.ic_chev_right,
                "返回",
                onClick = onBack,
                tint = p.ink2,
                rotate = 180f,
            )
            Spacer(Modifier.width(2.dp))
            Text("权限检查", style = displayStyle(20.sp, FontWeight.SemiBold, 0.8.sp, p.ink), modifier = Modifier.weight(1f))
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        ) {
            PaperCard(
                Modifier.fillMaxWidth(),
                color = if (blockReady) p.surface else p.accentSoft,
                contentPadding = 14.dp,
            ) {
                Text(
                    if (blockReady) "封锁功能：正常" else "封锁功能：缺少 $missingBlock 项权限",
                    style = bodyStyle(14.sp, if (blockReady) p.ok else p.accent, FontWeight.SemiBold),
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    if (blockReady) "计时、环境音、提醒与封锁均可用" else "计时、环境音与提醒照常可用，封锁暂不生效",
                    style = bodyStyle(11.5.sp, p.ink2),
                )
            }
            Spacer(Modifier.height(4.dp))
            PermissionList(app)
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onOpenGuide() }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("重新查看权限引导", style = bodyStyle(13.sp, p.accent, FontWeight.Medium))
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
