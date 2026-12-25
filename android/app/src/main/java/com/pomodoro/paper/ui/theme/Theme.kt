package com.pomodoro.paper.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.pomodoro.paper.data.SettingsState
import com.pomodoro.paper.domain.ensureContrast
import com.pomodoro.paper.domain.readableOn

@Immutable
data class PaperColors(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    val line: Color,
    val lineStrong: Color,
    val ok: Color,
    val btnBg: Color,
    val btnInk: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentInk: Color,
    val danger: Color,
    val ringTrack: Color,
    val toastBg: Color,
    val toastInk: Color,
    val isDark: Boolean,
    // 结束提醒页固定暖墨深色
    val endBg: Color = Color(0xFF1B1813),
    val endInk: Color = Color(0xFFF4EFE6),
    val endInk2: Color = Color(0xB8F4EFE6),
    val endBtnBg: Color = Color(0xFFF4EFE6),
    val endBtnInk: Color = Color(0xFF1B1813),
)

val LightPaper = PaperColors(
    bg = Color(0xFFF5F0E6),
    surface = Color(0xFFFFFDF8),
    surface2 = Color(0xFFEFE7D9),
    ink = Color(0xFF221F1A),
    ink2 = Color(0xFF6F675B),
    ink3 = Color(0xFFA39886),
    line = Color(0xFFE4DAC9),
    lineStrong = Color(0xFFCFC1AC),
    ok = Color(0xFF3E8A6C),
    btnBg = Color(0xFF231F19),
    btnInk = Color(0xFFFBF7EE),
    accent = Color(0xFFE5484D),
    accentSoft = Color(0x1FE5484D),
    accentInk = Color(0xFFFFFFFF),
    danger = Color(0xFFC4382F),
    ringTrack = Color(0xFFE7DDCC),
    toastBg = Color(0xFF231F19),
    toastInk = Color(0xFFFBF7EE),
    isDark = false,
)

val DarkPaper = PaperColors(
    bg = Color(0xFF181613),
    surface = Color(0xFF221F1B),
    surface2 = Color(0xFF2B2722),
    ink = Color(0xFFF3EDE1),
    ink2 = Color(0xFFB7AD9D),
    ink3 = Color(0xFF867C6F),
    line = Color(0xFF373129),
    lineStrong = Color(0xFF4E463A),
    ok = Color(0xFF63B58F),
    btnBg = Color(0xFFF3EDE1),
    btnInk = Color(0xFF1B1814),
    accent = Color(0xFFE5484D),
    accentSoft = Color(0x1FE5484D),
    accentInk = Color(0xFFFFFFFF),
    danger = Color(0xFFE06A60),
    ringTrack = Color(0xFF332E27),
    toastBg = Color(0xFFF3EDE1),
    toastInk = Color(0xFF1B1814),
    isDark = true,
)

fun paperColorsFor(settings: SettingsState, systemDark: Boolean): PaperColors {
    val dark = when (settings.theme) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }
    val base = if (dark) DarkPaper else LightPaper
    val bgHex = if (dark) "#181613" else "#F5F0E6"
    val effective = ensureContrast(settings.accent, bgHex, 3.0)
    val accentColor = parseHexColor(effective)
    val inkHex = readableOn(effective)
    return base.copy(
        accent = accentColor,
        accentSoft = accentColor.copy(alpha = 0.13f),
        accentInk = parseHexColor(inkHex),
    )
}

fun parseHexColor(hex: String): Color {
    val h = hex.trim().removePrefix("#")
    val full = if (h.length == 3) h.map { "$it$it" }.joinToString("") else h
    val n = full.toLongOrNull(16) ?: return Color(0xFFE5484D)
    return Color(0xFF000000 or n)
}

val LocalPaper = staticCompositionLocalOf { LightPaper }

val PaperDisplay = FontFamily.Serif
val PaperBody = FontFamily.SansSerif

val PaperTypography = Typography(
    bodyLarge = TextStyle(fontFamily = PaperBody, fontSize = 15.sp, color = Color.Unspecified),
    bodyMedium = TextStyle(fontFamily = PaperBody, fontSize = 13.sp, color = Color.Unspecified),
    bodySmall = TextStyle(fontFamily = PaperBody, fontSize = 11.sp, color = Color.Unspecified),
    titleLarge = TextStyle(fontFamily = PaperDisplay, fontSize = 28.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.7.sp),
)

@Composable
fun PaperTheme(settings: SettingsState, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val p = paperColorsFor(settings, systemDark)
    val scheme = if (p.isDark) {
        darkColorScheme(
            primary = p.accent, onPrimary = p.accentInk, background = p.bg, onBackground = p.ink,
            surface = p.surface, onSurface = p.ink, surfaceVariant = p.surface2, onSurfaceVariant = p.ink2,
            outline = p.lineStrong, error = p.danger,
        )
    } else {
        lightColorScheme(
            primary = p.accent, onPrimary = p.accentInk, background = p.bg, onBackground = p.ink,
            surface = p.surface, onSurface = p.ink, surfaceVariant = p.surface2, onSurfaceVariant = p.ink2,
            outline = p.lineStrong, error = p.danger,
        )
    }
    CompositionLocalProvider(LocalPaper provides p) {
        MaterialTheme(colorScheme = scheme, typography = PaperTypography, content = content)
    }
}
