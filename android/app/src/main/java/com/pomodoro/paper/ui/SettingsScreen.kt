package com.pomodoro.paper.ui

import android.graphics.Color as AndroidColor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pomodoro.paper.BuildConfig
import com.pomodoro.paper.PomodoroApp
import com.pomodoro.paper.R
import com.pomodoro.paper.data.SettingsState
import com.pomodoro.paper.data.SoundComboEntity
import com.pomodoro.paper.domain.ACCENT_PRESETS
import com.pomodoro.paper.domain.Backup
import com.pomodoro.paper.domain.BackupData
import com.pomodoro.paper.domain.BackupSettings
import com.pomodoro.paper.domain.SOUNDS
import com.pomodoro.paper.domain.formatDurationCN
import com.pomodoro.paper.domain.rgbToHex
import com.pomodoro.paper.service.SessionUi
import com.pomodoro.paper.ui.components.ConfirmDialog
import com.pomodoro.paper.ui.components.Eyebrow
import com.pomodoro.paper.ui.components.LocalToast
import com.pomodoro.paper.ui.components.PaperDialog
import com.pomodoro.paper.ui.components.PaperSheet
import com.pomodoro.paper.ui.components.PaperSwitch
import com.pomodoro.paper.ui.components.PaperTextField
import com.pomodoro.paper.ui.components.SectionTitle
import com.pomodoro.paper.ui.components.Segmented
import com.pomodoro.paper.ui.components.SettingCard
import com.pomodoro.paper.ui.components.SettingDivider
import com.pomodoro.paper.ui.components.SettingRow
import com.pomodoro.paper.ui.components.Stepper
import com.pomodoro.paper.ui.components.bodyStyle
import com.pomodoro.paper.ui.components.displayStyle
import com.pomodoro.paper.ui.theme.LocalPaper
import com.pomodoro.paper.ui.theme.parseHexColor
import com.pomodoro.paper.util.PERM_ITEMS
import com.pomodoro.paper.util.Permissions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun SettingsState.toBackupSettings(): BackupSettings = BackupSettings(
    focusMin = focusMin, shortMin = shortMin, longMin = longMin, longEvery = longEvery,
    autoStart = autoStart, alertSound = alertSound, vibrate = vibrate, fullscreen = fullscreen,
    keepOn = keepOn, clockStyle = clockStyle, restSound = restSound, defaultVol = defaultVol,
    blockOn = blockOn, listMode = listMode, strict = strict, goalOn = goalOn, goal = goal,
    theme = theme, accent = accent, accentName = accentName, lastTimer = lastTimer,
    lastTracks = lastTracks, cycleDone = cycleDone, goalCelebratedDay = goalCelebratedDay,
)

@Composable
fun SettingsScreen(
    app: PomodoroApp,
    settings: SettingsState,
    sessionUi: SessionUi,
    combos: List<SoundComboEntity>,
    rules: List<com.pomodoro.paper.data.BlockRuleEntity>,
    onOpenPermissionCenter: () -> Unit,
    onOpenPermissionGuide: () -> Unit,
    onOpenAppPicker: (String) -> Unit,
) {
    val p = LocalPaper.current
    val toast = LocalToast.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val permTick = rememberPermissionTick()

    var alertSheet by remember { mutableStateOf(false) }
    var restSheet by remember { mutableStateOf(false) }
    var listModeSheet by remember { mutableStateOf(false) }
    var accentDialog by remember { mutableStateOf(false) }
    var aboutPermSheet by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var importConfirm by remember { mutableStateOf<BackupData?>(null) }

    val busy = sessionUi.active || sessionUi.pending != null
    val blockReady = remember(permTick) { Permissions.blockReady(context) }
    val missingBlock = remember(permTick) { Permissions.missingBlockCount(context) }
    val allowCount = rules.count { it.listType == "allow" }
    val restrictCount = rules.count { it.listType == "restrict" }

    // SAF 导出 / 导入
    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val snap = app.prefs.snapshot()
                        val data = Backup.buildBackup(
                            tasks = app.repo.getAllTasks(),
                            sessions = app.repo.getAllSessions(),
                            combos = app.repo.getAllCombos(),
                            rules = app.repo.getAllBlockRules(),
                            settings = snap.toBackupSettings(),
                        )
                        app.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(Backup.toJson(data).toByteArray(Charsets.UTF_8))
                        } ?: error("no stream")
                    }.isSuccess
                }
                toast(if (ok) "已导出 JSON 备份" else "导出失败，请重试")
            }
        }
    }
    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val sessions = app.repo.getAllSessions()
                        app.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(Backup.toCsv(sessions).toByteArray(Charsets.UTF_8))
                        } ?: error("no stream")
                    }.isSuccess
                }
                toast(if (ok) "已导出 CSV 历史" else "导出失败，请重试")
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        app.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    }.getOrNull()
                }
                val data = text?.let { Backup.parseAndValidate(it) }
                if (data == null) {
                    toast("文件格式不正确，未导入任何数据")
                } else {
                    importConfirm = data
                }
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp),
    ) {
        Spacer(Modifier.height(14.dp))
        Text("设置", style = displayStyle(28.sp, FontWeight.SemiBold, 1.7.sp, p.ink))
        Spacer(Modifier.height(4.dp))

        // ===== 计时 =====
        SectionTitle("计时")
        SettingCard {
            TimerSettingRow("专注时长", settings.focusMin, 1..180, "分钟") { scope.launch { app.prefs.setFocusMin(it) } }
            SettingDivider()
            TimerSettingRow("短休时长", settings.shortMin, 1..60, "分钟") { scope.launch { app.prefs.setShortMin(it) } }
            SettingDivider()
            TimerSettingRow("长休时长", settings.longMin, 1..120, "分钟") { scope.launch { app.prefs.setLongMin(it) } }
            SettingDivider()
            TimerSettingRow("长休间隔", settings.longEvery, 2..8, "轮") { scope.launch { app.prefs.setLongEvery(it) } }
            SettingDivider()
            SettingRow(
                title = "自动开始下一段",
                subtitle = "开启后专注结束自动进入休息，休息结束自动开始下一个专注",
                trailing = { PaperSwitch(checked = settings.autoStart, onChange = { scope.launch { app.prefs.setAutoStart(it) } }) },
            )
        }

        // ===== 提醒 =====
        SectionTitle("提醒")
        SettingCard {
            SettingRow(
                title = "结束提示音",
                subtitle = "走系统闹钟音频流，只播一遍；系统铃声最长 10 秒",
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(settings.alertSound, style = bodyStyle(13.sp, p.ink2))
                        Spacer(Modifier.width(2.dp))
                        com.pomodoro.paper.ui.components.ChevronRight()
                    }
                },
                onClick = { alertSheet = true },
            )
            SettingDivider()
            SettingRow(
                title = "震动",
                subtitle = "两短一长",
                trailing = { PaperSwitch(checked = settings.vibrate, onChange = { scope.launch { app.prefs.setVibrate(it) } }) },
            )
            SettingDivider()
            SettingRow(
                title = "全屏提醒",
                subtitle = "在锁屏或其他应用上弹出结束提醒页",
                trailing = { PaperSwitch(checked = settings.fullscreen, onChange = { scope.launch { app.prefs.setFullscreen(it) } }) },
            )
        }

        // ===== 专注显示 =====
        SectionTitle("专注显示")
        SettingCard {
            SettingRow(
                title = "专注时保持常亮",
                subtitle = "关闭后专注页跟随系统息屏",
                trailing = { PaperSwitch(checked = settings.keepOn, onChange = { scope.launch { app.prefs.setKeepOn(it) } }) },
            )
            SettingDivider()
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("时钟样式", style = bodyStyle(14.sp, p.ink, FontWeight.Medium))
                Spacer(Modifier.height(8.dp))
                Segmented(
                    options = listOf("圆环 + 数字", "纯数字极简"),
                    selected = if (settings.clockStyle == "minimal") 1 else 0,
                    onSelect = { scope.launch { app.prefs.setClockStyle(if (it == 1) "minimal" else "ring") } },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // ===== 环境音 =====
        SectionTitle("环境音")
        SettingCard {
            SettingRow(
                title = "休息音轨",
                subtitle = "休息段播放的音轨，默认静音",
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            restSoundLabel(settings.restSound, combos),
                            style = bodyStyle(13.sp, p.ink2),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(110.dp),
                        )
                        com.pomodoro.paper.ui.components.ChevronRight()
                    }
                },
                onClick = { restSheet = true },
            )
            SettingDivider()
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("默认音量", style = bodyStyle(14.sp, p.ink, FontWeight.Medium), modifier = Modifier.weight(1f))
                    Text(
                        "${settings.defaultVol}%",
                        style = bodyStyle(12.5.sp, p.ink2).copy(fontFeatureSettings = "tnum"),
                    )
                }
                Text("新加入音轨的初始音量", style = bodyStyle(11.sp, p.ink3))
                Slider(
                    value = settings.defaultVol.toFloat(),
                    onValueChange = { v -> scope.launch { app.prefs.setDefaultVol(v.toInt()) } },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = p.accent,
                        activeTrackColor = p.accent,
                        inactiveTrackColor = p.line,
                    ),
                )
            }
        }

        // ===== 应用封锁 =====
        SectionTitle("应用封锁")
        SettingCard {
            SettingRow(
                title = "专注时封锁其他 App",
                subtitle = if (blockReady) "权限已就绪" else "未生效：缺少 $missingBlock 项权限（悬浮窗 / 使用情况访问）",
                subtitleColor = if (blockReady) null else p.accent,
                trailing = { PaperSwitch(checked = settings.blockOn, onChange = { scope.launch { app.prefs.setBlockOn(it) } }) },
            )
            SettingDivider()
            SettingRow(
                title = "名单模式",
                subtitle = if (settings.listMode == "whitelist") "白名单：仅放行名单与强制放行项可用" else "黑名单：仅拦截限制名单内的应用",
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (settings.listMode == "whitelist") "白名单" else "黑名单", style = bodyStyle(13.sp, p.ink2))
                        com.pomodoro.paper.ui.components.ChevronRight()
                    }
                },
                onClick = { listModeSheet = true },
            )
            SettingDivider()
            SettingRow(
                title = "放行名单",
                subtitle = if (allowCount == 0) "空（仅强制放行）" else "已选择 $allowCount 个应用",
                trailing = { com.pomodoro.paper.ui.components.ChevronRight() },
                onClick = { onOpenAppPicker("allow") },
            )
            SettingDivider()
            SettingRow(
                title = "限制名单",
                subtitle = when {
                    settings.listMode == "blacklist" && restrictCount == 0 -> "限制名单为空，当前不会拦截任何应用"
                    restrictCount == 0 -> "空"
                    else -> "已选择 $restrictCount 个应用"
                },
                subtitleColor = if (settings.listMode == "blacklist" && restrictCount == 0) p.accent else null,
                trailing = { com.pomodoro.paper.ui.components.ChevronRight() },
                onClick = { onOpenAppPicker("restrict") },
            )
            SettingDivider()
            SettingRow(
                title = "严格模式",
                subtitle = "隐藏暂停按钮；放弃需长按 3 秒；休息段不受影响",
                trailing = { PaperSwitch(checked = settings.strict, onChange = { scope.launch { app.prefs.setStrict(it) } }) },
            )
            SettingDivider()
            SettingRow(
                title = "权限检查",
                subtitle = if (blockReady) "封锁功能：正常" else "封锁功能：缺少 $missingBlock 项权限",
                subtitleColor = if (blockReady) p.ok else p.accent,
                trailing = { com.pomodoro.paper.ui.components.ChevronRight() },
                onClick = onOpenPermissionCenter,
            )
        }

        // ===== 统计与目标 =====
        SectionTitle("统计与目标")
        SettingCard {
            SettingRow(
                title = "每日目标",
                subtitle = "首页与统计显示目标进度",
                trailing = { PaperSwitch(checked = settings.goalOn, onChange = { scope.launch { app.prefs.setGoalOn(it) } }) },
            )
            SettingDivider()
            TimerSettingRow("每日目标值", settings.goal, 1..24, "个") { scope.launch { app.prefs.setGoal(it) } }
        }

        // ===== 外观 =====
        SectionTitle("外观")
        SettingCard {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("主题", style = bodyStyle(14.sp, p.ink, FontWeight.Medium))
                Spacer(Modifier.height(8.dp))
                val themeIndex = when (settings.theme) {
                    "light" -> 0
                    "dark" -> 1
                    else -> 2
                }
                Segmented(
                    options = listOf("浅色", "深色", "跟随系统"),
                    selected = themeIndex,
                    onSelect = { scope.launch { app.prefs.setTheme(listOf("light", "dark", "system")[it]) } },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            SettingDivider()
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("主色", style = bodyStyle(14.sp, p.ink, FontWeight.Medium), modifier = Modifier.weight(1f))
                    Text(settings.accentName, style = bodyStyle(12.sp, p.ink3))
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    ACCENT_PRESETS.forEach { preset ->
                        val selected = settings.accent.equals(preset.hex, ignoreCase = true)
                        Box(
                            Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(preset.hex))
                                .border(if (selected) 2.dp else 1.dp, if (selected) p.ink else p.lineStrong, CircleShape)
                                .clickable {
                                    scope.launch { app.prefs.setAccent(preset.hex, preset.name) }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(Color.White))
                            }
                        }
                    }
                    // 自定义取色
                    Box(
                        Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(p.surface2)
                            .border(1.dp, p.lineStrong, CircleShape)
                            .clickable { accentDialog = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_edit),
                            contentDescription = "自定义主色",
                            tint = p.ink2,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("选接近背景色的主色会自动调整到对比度 ≥ 3:1", style = bodyStyle(11.sp, p.ink3))
            }
        }

        // ===== 数据 =====
        SectionTitle("数据")
        SettingCard {
            SettingRow(
                title = "导出 JSON",
                subtitle = "全量备份：任务、组合、设置、历史与名单",
                trailing = { com.pomodoro.paper.ui.components.ChevronRight() },
                onClick = { exportJsonLauncher.launch(Backup.defaultJsonFileName()) },
            )
            SettingDivider()
            SettingRow(
                title = "导出 CSV",
                subtitle = "仅历史记录（UTF-8 带 BOM，可用 Excel 打开）",
                trailing = { com.pomodoro.paper.ui.components.ChevronRight() },
                onClick = { exportCsvLauncher.launch(Backup.defaultCsvFileName()) },
            )
            SettingDivider()
            SettingRow(
                title = "导入 JSON",
                subtitle = "全量覆盖，二次确认；专注或休息进行中不可用",
                titleColor = if (busy) p.ink3 else null,
                trailing = { com.pomodoro.paper.ui.components.ChevronRight() },
                onClick = {
                    if (busy) toast("请先结束当前专注") else importLauncher.launch(arrayOf("*/*"))
                },
            )
            SettingDivider()
            SettingRow(
                title = "清空全部历史记录",
                subtitle = "删除全部专注记录与统计，不影响任务、组合、设置与名单",
                titleColor = if (busy) p.ink3 else p.danger,
                trailing = { com.pomodoro.paper.ui.components.ChevronRight() },
                onClick = {
                    if (busy) toast("请先结束当前专注") else confirmClear = true
                },
            )
        }

        // ===== 关于 =====
        SectionTitle("关于")
        SettingCard {
            SettingRow(
                title = "版本",
                trailing = { Text("${BuildConfig.VERSION_NAME}（${BuildConfig.VERSION_CODE}）", style = bodyStyle(13.sp, p.ink2)) },
            )
            SettingDivider()
            SettingRow(
                title = "权限说明",
                subtitle = "7 项权限用途与已知边界",
                trailing = { com.pomodoro.paper.ui.components.ChevronRight() },
                onClick = { aboutPermSheet = true },
            )
        }
        Spacer(Modifier.height(24.dp))
        Text(
            "全部数据仅保存在本机 · 不联网、无统计与广告 SDK",
            style = bodyStyle(11.sp, p.ink3),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(24.dp))
    }

    if (alertSheet) {
        SingleSelectSheet(
            title = "结束提示音",
            options = listOf(
                "内置 1" to "双音上行",
                "内置 2" to "三音风铃",
                "内置 3" to "木鱼钟声",
                "系统铃声" to "使用系统闹钟铃声，最长 10 秒",
            ),
            selected = settings.alertSound,
            onSelect = { value ->
                scope.launch { app.prefs.setAlertSound(value) }
                app.session.previewAlert(value)
                alertSheet = false
            },
            onDismiss = { alertSheet = false },
        )
    }

    if (restSheet) {
        val options = buildList {
            add("none" to "无（静音）")
            SOUNDS.forEach { add("sound:${it.id}" to it.name) }
            combos.forEach { add("combo:${it.id}" to "组合 · ${it.name}") }
        }
        SingleSelectSheet(
            title = "休息音轨",
            options = options,
            selected = settings.restSound,
            onSelect = { value ->
                scope.launch { app.prefs.setRestSound(value) }
                restSheet = false
            },
            onDismiss = { restSheet = false },
        )
    }

    if (listModeSheet) {
        SingleSelectSheet(
            title = "名单模式",
            options = listOf(
                "whitelist" to "白名单：仅强制放行项 + 放行名单内的 App 可用，其余全部拦截",
                "blacklist" to "黑名单：仅拦截限制名单内的 App，强制放行项始终放行",
            ),
            selected = settings.listMode,
            onSelect = { value ->
                scope.launch { app.prefs.setListMode(value) }
                listModeSheet = false
            },
            onDismiss = { listModeSheet = false },
        )
    }

    if (accentDialog) {
        AccentPickerDialog(
            initialHex = settings.accent,
            onApply = { hex, name -> scope.launch { app.prefs.setAccent(hex, name) } },
            onDismiss = { accentDialog = false },
        )
    }

    if (aboutPermSheet) {
        PaperSheet(title = "权限说明", onDismiss = { aboutPermSheet = false }) {
            Column(Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState())) {
                PERM_ITEMS.forEach { item ->
                    Text(item.name, style = bodyStyle(13.5.sp, p.ink, FontWeight.Medium), modifier = Modifier.padding(top = 8.dp))
                    Text("${item.desc}。路径：${item.path}", style = bodyStyle(11.5.sp, p.ink3).copy(lineHeight = 17.sp))
                }
                Spacer(Modifier.height(14.dp))
                Text("已知边界（不做拦截）", style = bodyStyle(12.sp, p.ink2, FontWeight.Medium))
                Spacer(Modifier.height(4.dp))
                Text(
                    "下拉或使用通知栏、下拉控制中心、关机或重启、进入系统设置关闭权限或强停应用、分屏或小窗、系统弹窗与系统级界面。应用通过个人自律与记录约束，不做无法解除的硬锁。",
                    style = bodyStyle(12.sp, p.ink2).copy(lineHeight = 19.sp),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "本应用不声明网络权限，无第三方统计、广告或崩溃上报 SDK；系统云备份已关闭，数据仅通过手动导出的 JSON 迁移。",
                    style = bodyStyle(12.sp, p.ink2).copy(lineHeight = 19.sp),
                )
                Spacer(Modifier.height(16.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(p.surface2)
                        .clickable { aboutPermSheet = false }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("知道了", style = bodyStyle(14.sp, p.ink, FontWeight.Medium))
                }
            }
        }
    }

    if (confirmClear) {
        ConfirmDialog(
            title = "清空全部历史记录",
            message = "将删除全部专注记录与统计，不影响任务、环境音组合、设置与名单，且不可恢复。",
            confirmText = "清空",
            danger = true,
            onConfirm = {
                confirmClear = false
                scope.launch {
                    app.repo.clearSessions()
                    toast("已清空全部历史记录")
                }
            },
            onDismiss = { confirmClear = false },
        )
    }

    importConfirm?.let { data ->
        ConfirmDialog(
            title = "导入 JSON",
            message = "导入将覆盖当前全部任务、设置与历史记录，且不可撤销。",
            confirmText = "覆盖导入",
            danger = true,
            onConfirm = {
                importConfirm = null
                scope.launch {
                    val (t, s, c) = Backup.toEntities(data)
                    app.repo.replaceAll(t, s, c, Backup.rulesFrom(data))
                    app.prefs.applyBackup(data.settings)
                    app.prefs.setOnboardingDone(true)
                    toast("已恢复：${t.size} 个任务、${s.size} 条记录")
                }
            },
            onDismiss = { importConfirm = null },
        )
    }
}

@Composable
private fun TimerSettingRow(
    label: String,
    value: Int,
    range: IntRange,
    unit: String,
    onChange: (Int) -> Unit,
) {
    val p = LocalPaper.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = bodyStyle(14.sp, p.ink, FontWeight.Medium))
            Text("${range.first}–${range.last} $unit", style = bodyStyle(11.sp, p.ink3))
        }
        Stepper(
            valueText = "$value",
            onDec = { onChange((value - 1).coerceIn(range.first, range.last)) },
            onInc = { onChange((value + 1).coerceIn(range.first, range.last)) },
            canDec = value > range.first,
            canInc = value < range.last,
        )
    }
}

@Composable
private fun SingleSelectSheet(
    title: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val p = LocalPaper.current
    PaperSheet(title = title, onDismiss = onDismiss) {
        Column(Modifier.fillMaxWidth().heightIn(max = 500.dp).verticalScroll(rememberScrollState())) {
            options.forEach { (value, label) ->
                val on = value == selected
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(value) }
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        label,
                        style = bodyStyle(14.sp, if (on) p.accent else p.ink, if (on) FontWeight.SemiBold else FontWeight.Normal),
                        modifier = Modifier.weight(1f),
                    )
                    if (on) {
                        Icon(
                            painterResource(R.drawable.ic_check),
                            contentDescription = "已选中",
                            tint = p.accent,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Spacer(Modifier.height(1.dp))
            }
        }
    }
}

@Composable
private fun AccentPickerDialog(
    initialHex: String,
    onApply: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val p = LocalPaper.current
    val hsv = remember(initialHex) {
        FloatArray(3).also {
            try {
                AndroidColor.colorToHSV(AndroidColor.parseColor(initialHex), it)
            } catch (_: Exception) {
                it[0] = 0f; it[1] = 80f; it[2] = 90f
            }
        }
    }
    var hue by remember { mutableFloatStateOf(hsv[0]) }
    var sat by remember { mutableFloatStateOf(hsv[1]) }
    var value by remember { mutableFloatStateOf(hsv[2]) }
    var hexText by remember { mutableStateOf(initialHex.removePrefix("#").uppercase()) }

    fun currentHex(): String {
        val c = AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))
        return rgbToHex(AndroidColor.red(c), AndroidColor.green(c), AndroidColor.blue(c))
    }
    fun applyHex(hex: String) {
        onApply(hex, "自定义")
    }

    PaperDialog(onDismiss = onDismiss) {
        Text("自定义主色", style = displayStyle(19.sp, FontWeight.SemiBold, 0.6.sp, p.ink))
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (hexText.length == 6) parseHexColor("#$hexText") else parseHexColor(currentHex()))
                    .border(1.dp, p.lineStrong, RoundedCornerShape(12.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Text("#", style = bodyStyle(15.sp, p.ink3, FontWeight.Medium))
            Spacer(Modifier.width(4.dp))
            PaperTextField(
                value = hexText,
                onValueChange = { v ->
                    val raw = v.removePrefix("#").filter { it.isDigit() || it.lowercaseChar() in 'a'..'f' }.uppercase().take(6)
                    hexText = raw
                    if (raw.length == 6) {
                        try {
                            AndroidColor.colorToHSV(AndroidColor.parseColor("#$raw"), hsv)
                            hue = hsv[0]; sat = hsv[1]; value = hsv[2]
                            applyHex("#$raw")
                        } catch (_: Exception) {
                        }
                    }
                },
                modifier = Modifier.weight(1f),
                placeholder = "E5484D",
                maxLength = 6,
            )
        }
        Spacer(Modifier.height(10.dp))
        SliderRow("色相", hue, 0f..360f, onValueChange = { hue = it; hexText = currentHex().removePrefix("#") }, onFinished = { applyHex(currentHex()) })
        SliderRow("饱和度", sat, 0f..100f, onValueChange = { sat = it; hexText = currentHex().removePrefix("#") }, onFinished = { applyHex(currentHex()) })
        SliderRow("明度", value, 0f..100f, onValueChange = { value = it; hexText = currentHex().removePrefix("#") }, onFinished = { applyHex(currentHex()) })
        Spacer(Modifier.height(6.dp))
        Text("实际生效主色会自动保证与背景对比度 ≥ 3:1", style = bodyStyle(11.sp, p.ink3))
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(p.surface2)
                    .clickable { onDismiss() },
                contentAlignment = Alignment.Center,
            ) {
                Text("完成", style = bodyStyle(14.sp, p.ink, FontWeight.Medium))
            }
        }
    }
}

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onFinished: () -> Unit,
) {
    val p = LocalPaper.current
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = bodyStyle(12.sp, p.ink2), modifier = Modifier.weight(1f))
            Text("${value.toInt()}", style = bodyStyle(11.5.sp, p.ink3).copy(fontFeatureSettings = "tnum"))
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onFinished,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = p.accent,
                activeTrackColor = p.accent,
                inactiveTrackColor = p.line,
            ),
        )
    }
}

fun restSoundLabel(restSound: String, combos: List<SoundComboEntity>): String = when {
    restSound.isBlank() || restSound == "none" -> "无（静音）"
    restSound.startsWith("sound:") -> SOUNDS.firstOrNull { it.id == restSound.removePrefix("sound:") }?.name ?: "无（静音）"
    restSound.startsWith("combo:") -> {
        val id = restSound.removePrefix("combo:").toLongOrNull()
        combos.firstOrNull { it.id == id }?.let { "组合 · ${it.name}" } ?: "无（静音）"
    }
    else -> "无（静音）"
}
