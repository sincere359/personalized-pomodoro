package com.pomodoro.paper.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import com.pomodoro.paper.R
import com.pomodoro.paper.domain.SoundDef
import com.pomodoro.paper.domain.TASK_COLORS
import com.pomodoro.paper.domain.Track
import com.pomodoro.paper.domain.soundName
import com.pomodoro.paper.ui.theme.LocalPaper
import com.pomodoro.paper.ui.theme.PaperBody
import com.pomodoro.paper.ui.theme.PaperDisplay
import com.pomodoro.paper.ui.theme.parseHexColor

val LocalToast = compositionLocalOf<(String) -> Unit> { {} }

@Composable
fun displayStyle(size: TextUnit, weight: FontWeight = FontWeight.SemiBold, letterSpacing: TextUnit = 0.5.sp, color: Color = Color.Unspecified) =
    TextStyle(
        fontFamily = PaperDisplay,
        fontSize = size,
        fontWeight = weight,
        letterSpacing = letterSpacing,
        color = color,
    )

@Composable
fun bodyStyle(size: TextUnit, color: Color = Color.Unspecified, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = PaperBody, fontSize = size, color = color, fontWeight = weight)

/* ---------------- 卡片 ---------------- */

@Composable
fun PaperCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color? = null,
    radius: Dp = 18.dp,
    contentPadding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalPaper.current
    val shape = RoundedCornerShape(radius)
    val base = modifier
        .shadow(4.dp, shape, clip = false, ambientColor = Color(0x1F3C2C18), spotColor = Color(0x1F3C2C18))
        .clip(shape)
        .background(color ?: p.surface)
        .border(1.dp, p.line.copy(alpha = 0.55f), shape)
    val clickMod = if (onClick != null) base.clickable { onClick() } else base
    Column(modifier = clickMod.padding(contentPadding), content = content)
}

/* ---------------- 按钮 ---------------- */

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showArrow: Boolean = true,
    height: Dp = 58.dp,
    bg: Color? = null,
    ink: Color? = null,
    textSize: TextUnit = 17.sp,
) {
    val p = LocalPaper.current
    val shape = RoundedCornerShape(18.dp)
    val bgColor = (bg ?: p.btnBg).let { if (enabled) it else it.copy(alpha = 0.38f) }
    val inkColor = (ink ?: p.btnInk).let { if (enabled) it else it.copy(alpha = 0.7f) }
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(bgColor)
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = displayStyle(textSize, FontWeight.SemiBold, 2.4.sp, inkColor),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = if (showArrow) 44.dp else 16.dp),
        )
        if (showArrow) {
            Text(
                text = "→",
                style = TextStyle(fontFamily = PaperBody, fontSize = 16.sp, color = inkColor.copy(alpha = 0.65f)),
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 22.dp),
            )
        }
    }
}

@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 54.dp,
    textColor: Color? = null,
) {
    val p = LocalPaper.current
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .border(1.dp, p.lineStrong.copy(alpha = if (enabled) 1f else 0.4f), shape)
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = bodyStyle(15.sp, (textColor ?: p.ink2).copy(alpha = if (enabled) 1f else 0.45f), FontWeight.Medium),
        )
    }
}

@Composable
fun TextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color? = null,
    size: TextUnit = 13.sp,
    enabled: Boolean = true,
) {
    val p = LocalPaper.current
    Box(
        modifier = modifier.clickable(enabled = enabled) { onClick() }.padding(horizontal = 4.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = bodyStyle(size, (color ?: p.ink2).copy(alpha = if (enabled) 1f else 0.4f), FontWeight.Medium),
        )
    }
}

/* ---------------- 标签 / 标题 ---------------- */

@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier) {
    val p = LocalPaper.current
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .width(16.dp)
                .height(1.dp)
                .background(p.ink3.copy(alpha = 0.7f)),
        )
        Spacer(Modifier.width(8.dp))
        Text(text, style = bodyStyle(11.sp, p.ink3, FontWeight.Medium).copy(letterSpacing = 1.8.sp))
    }
}

@Composable
fun TabHeader(title: String, modifier: Modifier = Modifier, action: @Composable RowScope.() -> Unit = {}) {
    val p = LocalPaper.current
    Row(
        modifier = modifier.fillMaxWidth().padding(top = 8.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = displayStyle(28.sp, FontWeight.SemiBold, 1.7.sp, p.ink), modifier = Modifier.weight(1f))
        action()
    }
}

@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier) {
    val p = LocalPaper.current
    Text(
        text = text,
        style = bodyStyle(12.5.sp, p.ink3),
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 16.dp),
    )
}

/* ---------------- 底部弹层 ---------------- */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaperSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalPaper.current
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = p.surface,
        contentColor = p.ink,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        scrimColor = Color(0x99000000),
        dragHandle = {
            Box(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(p.lineStrong),
                )
            }
        },
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                Text(title, style = displayStyle(19.sp, FontWeight.SemiBold, 0.6.sp, p.ink), modifier = Modifier.weight(1f))
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_close),
                        contentDescription = "关闭",
                        tint = p.ink3,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            content()
        }
    }
}

/* ---------------- 居中弹窗 ---------------- */

@Composable
fun PaperDialog(
    onDismiss: () -> Unit,
    dismissOnClickOutside: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalPaper.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = dismissOnClickOutside,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 32.dp), contentAlignment = Alignment.Center) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = p.surface,
                border = BorderStroke(1.dp, p.line.copy(alpha = 0.6f)),
                shadowElevation = 12.dp,
                modifier = Modifier.widthIn(max = 340.dp).fillMaxWidth(),
            ) {
                Column(Modifier.padding(22.dp), content = content)
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String = "确定",
    cancelText: String = "取消",
    danger: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val p = LocalPaper.current
    PaperDialog(onDismiss = onDismiss) {
        Text(title, style = displayStyle(19.sp, FontWeight.SemiBold, 0.6.sp, p.ink))
        Spacer(Modifier.height(10.dp))
        Text(message, style = bodyStyle(13.5.sp, p.ink2).copy(lineHeight = 21.sp))
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton(cancelText, onClick = onDismiss, modifier = Modifier.weight(1f), height = 46.dp)
            PrimaryButton(
                text = confirmText,
                onClick = onConfirm,
                modifier = Modifier.weight(1f),
                height = 46.dp,
                showArrow = false,
                textSize = 14.sp,
                bg = if (danger) p.danger else p.btnBg,
                ink = Color.White,
            )
        }
    }
}

/* ---------------- 表单控件 ---------------- */

@Composable
fun PaperSwitch(checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true, modifier: Modifier = Modifier) {
    val p = LocalPaper.current
    val track = if (checked) p.accent else p.lineStrong
    Box(
        modifier = modifier
            .size(44.dp, 26.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(track.copy(alpha = if (enabled) 1f else 0.5f))
            .clickable(enabled = enabled) { onChange(!checked) }
            .padding(3.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(Color.White)
                .shadow(1.dp, CircleShape),
        )
    }
}

@Composable
fun Stepper(
    valueText: String,
    onDec: () -> Unit,
    onInc: () -> Unit,
    canDec: Boolean = true,
    canInc: Boolean = true,
    modifier: Modifier = Modifier,
    valueWidth: Dp = 48.dp,
) {
    val p = LocalPaper.current
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        StepButton(R.drawable.ic_minus, enabled = canDec, onClick = onDec)
        Box(Modifier.width(valueWidth), contentAlignment = Alignment.Center) {
            Text(
                valueText,
                style = displayStyle(17.sp, FontWeight.SemiBold, 0.sp, p.ink).copy(fontFeatureSettings = "tnum"),
            )
        }
        StepButton(R.drawable.ic_plus, enabled = canInc, onClick = onInc)
    }
}

@Composable
private fun StepButton(iconRes: Int, enabled: Boolean, onClick: () -> Unit) {
    val p = LocalPaper.current
    Box(
        Modifier
            .size(36.dp)
            .clip(CircleShape)
            .border(1.dp, p.lineStrong.copy(alpha = if (enabled) 1f else 0.4f), CircleShape)
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(iconRes),
            contentDescription = null,
            tint = (if (enabled) p.ink2 else p.ink3.copy(alpha = 0.5f)),
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
fun Segmented(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPaper.current
    Row(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(p.surface2)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (on) p.surface else Color.Transparent)
                    .clickable { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = bodyStyle(13.sp, if (on) p.ink else p.ink2, if (on) FontWeight.SemiBold else FontWeight.Normal),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun ColorDot(colorIndex: Int?, size: Dp = 10.dp) {
    val p = LocalPaper.current
    if (colorIndex != null && colorIndex in TASK_COLORS.indices) {
        Box(Modifier.size(size).clip(CircleShape).background(parseHexColor(TASK_COLORS[colorIndex])))
    } else {
        Box(Modifier.size(size).clip(CircleShape).border(1.dp, p.lineStrong, CircleShape))
    }
}

@Composable
fun PaperTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    maxLength: Int? = null,
    textStyle: TextStyle? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    minHeight: Dp = 48.dp,
    contentPadding: Dp = 12.dp,
    leadingIcon: Int? = null,
    focusRequester: androidx.compose.ui.focus.FocusRequester? = null,
) {
    val p = LocalPaper.current
    val style = textStyle ?: bodyStyle(14.sp, p.ink)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(p.bg)
            .border(1.dp, p.line, RoundedCornerShape(14.dp))
            .heightIn(min = minHeight)
            .padding(horizontal = contentPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                painterResource(leadingIcon),
                contentDescription = null,
                tint = p.ink3,
                modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(placeholder, style = style.copy(color = p.ink3), maxLines = if (singleLine) 1 else 3, overflow = TextOverflow.Ellipsis)
            }
            BasicTextField(
                value = value,
                onValueChange = { v ->
                    val nv = if (maxLength != null) v.take(maxLength) else v
                    onValueChange(nv)
                },
                textStyle = style.copy(color = p.ink),
                singleLine = singleLine,
                cursorBrush = SolidColor(p.accent),
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (focusRequester != null) {
                            Modifier.focusRequester(focusRequester)
                        } else Modifier,
                    ),
            )
        }
    }
}

/* ---------------- 音轨与音效 ---------------- */

fun soundIconRes(id: String): Int = when (id) {
    "white" -> R.drawable.ic_snd_white
    "rain" -> R.drawable.ic_snd_rain
    "thunder" -> R.drawable.ic_snd_thunder
    "cafe" -> R.drawable.ic_snd_cafe
    "forest" -> R.drawable.ic_snd_forest
    "ocean" -> R.drawable.ic_snd_ocean
    "stream" -> R.drawable.ic_snd_stream
    "fire" -> R.drawable.ic_snd_fire
    "keys" -> R.drawable.ic_snd_keys
    "pages" -> R.drawable.ic_snd_pages
    "wind" -> R.drawable.ic_snd_wind
    "night" -> R.drawable.ic_snd_night
    else -> R.drawable.ic_volume
}

@Composable
fun TrackRow(
    track: Track,
    onVolume: (Int) -> Unit,
    onRemove: (() -> Unit)?,
    modifier: Modifier = Modifier,
    showRemove: Boolean = true,
    showPercent: Boolean = true,
) {
    val p = LocalPaper.current
    PaperCard(modifier = modifier.fillMaxWidth(), contentPadding = 10.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painterResource(soundIconRes(track.soundId)),
                contentDescription = null,
                tint = p.ink2,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                soundName(track.soundId),
                style = bodyStyle(13.sp, p.ink, FontWeight.Medium),
                maxLines = 1,
                modifier = Modifier.width(64.dp),
            )
            Slider(
                value = track.volume.toFloat(),
                onValueChange = { onVolume(it.toInt()) },
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = p.accent,
                    activeTrackColor = p.accent,
                    inactiveTrackColor = p.line,
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent,
                ),
                modifier = Modifier.weight(1f).height(36.dp),
            )
            if (showPercent) {
                Text(
                    "${track.volume}%",
                    style = bodyStyle(11.5.sp, p.ink2).copy(fontFeatureSettings = "tnum"),
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(38.dp),
                )
            }
            if (showRemove && onRemove != null) {
                Box(
                    Modifier.size(32.dp).clip(CircleShape).clickable { onRemove() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_close),
                        contentDescription = "移除",
                        tint = p.ink3,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun SoundGridItem(
    def: SoundDef,
    selected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    onPreview: (() -> Unit)? = null,
    previewing: Boolean = false,
) {
    val p = LocalPaper.current
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier
            .height(74.dp)
            .clip(shape)
            .background(if (selected) p.accentSoft else p.bg)
            .border(1.dp, if (selected) p.accent else p.line, shape)
            .clickable { onToggle() },
    ) {
        Column(
            Modifier.fillMaxWidth().padding(top = 12.dp, start = 4.dp, end = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                painterResource(soundIconRes(def.id)),
                contentDescription = null,
                tint = if (selected) p.accent else p.ink2,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.height(7.dp))
            Text(
                def.name,
                style = bodyStyle(11.5.sp, if (selected) p.accent else p.ink, if (selected) FontWeight.SemiBold else FontWeight.Normal),
                maxLines = 1,
            )
        }
        if (onPreview != null) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .size(26.dp)
                    .clip(CircleShape)
                    .clickable { onPreview() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(if (previewing) R.drawable.ic_pause else R.drawable.ic_play),
                    contentDescription = if (previewing) "停止试听" else "试听",
                    tint = if (previewing) p.accent else p.ink3,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
    }
}

/* ---------------- 设置项 ---------------- */

@Composable
fun SettingCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    PaperCard(modifier = modifier.fillMaxWidth(), radius = 18.dp, contentPadding = 0.dp) {
        Column(content = content)
    }
}

@Composable
fun SettingRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleColor: Color? = null,
    subtitleColor: Color? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val p = LocalPaper.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = bodyStyle(14.sp, titleColor ?: p.ink, FontWeight.Medium))
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = bodyStyle(11.5.sp, subtitleColor ?: p.ink3).copy(lineHeight = 16.sp))
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
    }
}

@Composable
fun SettingDivider() {
    val p = LocalPaper.current
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(p.line.copy(alpha = 0.7f)))
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    val p = LocalPaper.current
    Text(
        text,
        style = bodyStyle(11.sp, p.ink3, FontWeight.Medium).copy(letterSpacing = 1.6.sp),
        modifier = modifier.padding(start = 6.dp, top = 14.dp, bottom = 6.dp),
    )
}

@Composable
fun ChevronRight() {
    val p = LocalPaper.current
    Icon(
        painterResource(R.drawable.ic_chev_right),
        contentDescription = null,
        tint = p.ink3,
        modifier = Modifier.size(16.dp),
    )
}

@Composable
fun IconBtn(
    iconRes: Int,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    size: Dp = 20.dp,
    enabled: Boolean = true,
    rotate: Float = 0f,
) {
    val p = LocalPaper.current
    Box(
        modifier.size(44.dp).clip(CircleShape).clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(iconRes),
            contentDescription = contentDescription,
            tint = (tint ?: p.ink2).copy(alpha = if (enabled) 1f else 0.35f),
            modifier = Modifier.size(size).rotate(rotate),
        )
    }
}

/** 长按进度按钮：严格模式放弃（3 秒）。 */
@Composable
fun LongPressProgressButton(
    text: String,
    durationMs: Long = 3000,
    onComplete: () -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color? = null,
) {
    val p = LocalPaper.current
    val c = color ?: p.danger
    var progress by remember { mutableStateOf(0f) }
    var pressed by remember { mutableStateOf(false) }
    var completed by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(pressed) {
        if (pressed) {
            val start = System.currentTimeMillis()
            while (pressed) {
                val pr = ((System.currentTimeMillis() - start) / durationMs.toFloat()).coerceIn(0f, 1f)
                progress = pr
                if (pr >= 1f) {
                    completed = true
                    pressed = false
                    progress = 0f
                    onComplete()
                    break
                }
                kotlinx.coroutines.delay(30)
            }
        } else {
            progress = 0f
        }
    }

    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .pointerInput(durationMs) {
                detectTapGestures(
                    onPress = {
                        completed = false
                        pressed = true
                        val released = tryAwaitRelease()
                        val wasCompleted = completed
                        pressed = false
                        if (released && !wasCompleted) onTap()
                    },
                )
            }
            .border(1.dp, c.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(c.copy(alpha = 0.16f)),
        )
        Text(text, style = bodyStyle(13.sp, c, FontWeight.Medium))
    }
}
