package com.pomodoro.paper.ui

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.pomodoro.paper.PomodoroApp
import com.pomodoro.paper.R
import com.pomodoro.paper.data.BlockRuleEntity
import com.pomodoro.paper.ui.components.IconBtn
import com.pomodoro.paper.ui.components.PaperTextField
import com.pomodoro.paper.ui.components.bodyStyle
import com.pomodoro.paper.ui.components.displayStyle
import com.pomodoro.paper.ui.theme.LocalPaper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class InstalledApp(val packageName: String, val label: String)

@Composable
fun AppPickerScreen(
    app: PomodoroApp,
    listType: String,
    rules: List<BlockRuleEntity>,
    onBack: () -> Unit,
) {
    val p = LocalPaper.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pm = context.packageManager
    var query by remember { mutableStateOf("") }
    var apps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    val selected = remember(rules, listType) {
        rules.filter { it.listType == listType }.map { it.packageName }.toSet()
    }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            val list = mutableListOf<InstalledApp>()
            try {
                val infos = pm.getInstalledApplications(0)
                for (info in infos) {
                    if (info.packageName == context.packageName) continue
                    val label = runCatching { pm.getApplicationLabel(info).toString() }.getOrDefault(info.packageName)
                    if (label.isNotBlank()) list.add(InstalledApp(info.packageName, label))
                }
            } catch (_: Exception) {
            }
            list.sortedBy { it.label.lowercase() }
        }
    }

    BackHandler { onBack() }

    val filtered = if (query.isBlank()) apps else apps.filter {
        it.label.contains(query.trim(), ignoreCase = true) || it.packageName.contains(query.trim(), ignoreCase = true)
    }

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
            IconBtn(R.drawable.ic_chev_right, "返回", onClick = onBack, tint = p.ink2, rotate = 180f)
            Spacer(Modifier.width(2.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (listType == "allow") "放行名单" else "限制名单",
                    style = displayStyle(20.sp, FontWeight.SemiBold, 0.8.sp, p.ink),
                )
                Text(
                    if (listType == "allow") "白名单模式下仅放行名单与强制放行项可用"
                    else "黑名单模式下仅拦截限制名单内的应用",
                    style = bodyStyle(11.sp, p.ink3),
                )
            }
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            if (listType == "restrict" && selected.isEmpty()) {
                Text(
                    "限制名单为空，当前不会拦截任何应用",
                    style = bodyStyle(12.sp, p.accent, FontWeight.Medium),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                        .background(p.accentSoft)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
                Spacer(Modifier.height(8.dp))
            }
            PaperTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = "搜索应用名称或包名",
                leadingIcon = R.drawable.ic_search,
                maxLength = 40,
            )
            Spacer(Modifier.height(8.dp))
            Text("已选择 ${selected.size} 个应用（共 ${apps.size} 个已安装应用）", style = bodyStyle(11.sp, p.ink3))
            Spacer(Modifier.height(6.dp))
        }
        if (apps.isEmpty()) {
            Text("正在读取已安装应用…", style = bodyStyle(12.5.sp, p.ink3), modifier = Modifier.padding(24.dp))
        } else if (filtered.isEmpty()) {
            Text("没有匹配的应用", style = bodyStyle(12.5.sp, p.ink3), modifier = Modifier.padding(24.dp))
        } else {
            LazyColumn(
                Modifier.fillMaxWidth().weight(1f).padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(filtered, key = { it.packageName }) { item ->
                    val on = item.packageName in selected
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                            .background(p.surface)
                            .border(
                                1.dp,
                                if (on) p.accent.copy(alpha = 0.6f) else p.line.copy(alpha = 0.55f),
                                androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                            )
                            .clickable {
                                scope.launch {
                                    app.repo.setBlockRule(item.packageName, listType, !on)
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppIcon(packageName = item.packageName)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                item.label,
                                style = bodyStyle(13.5.sp, p.ink, FontWeight.Medium),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                item.packageName,
                                style = bodyStyle(10.5.sp, p.ink3),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (on) p.accent else p.surface2)
                                .border(1.dp, if (on) p.accent else p.lineStrong, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (on) {
                                Icon(
                                    painterResource(R.drawable.ic_check),
                                    contentDescription = "已选择",
                                    tint = p.accentInk,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun AppIcon(packageName: String) {
    val context = LocalContext.current
    val bitmap = remember(packageName) {
        runCatching {
            val d = context.packageManager.getApplicationIcon(packageName)
            d.toBitmap(96, 96).asImageBitmap()
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = Modifier.size(32.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp)),
        )
    } else {
        Box(
            Modifier.size(32.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp)).background(LocalPaper.current.surface2),
        )
    }
}
