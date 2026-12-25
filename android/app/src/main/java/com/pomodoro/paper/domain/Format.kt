package com.pomodoro.paper.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

private val WEEKDAYS = arrayOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

fun pad2(n: Int): String = if (n < 10) "0$n" else n.toString()

/** 剩余时间：不足 1 小时 mm:ss；1 小时及以上 h:mm:ss。向上取整到秒。 */
fun formatClock(sec: Int): String {
    val s = max(0, ceil(sec.toDouble()).toInt())
    val h = s / 3600
    val m = (s % 3600) / 60
    val r = s % 60
    return if (h > 0) "$h:${pad2(m)}:${pad2(r)}" else "${pad2(m)}:${pad2(r)}"
}

fun formatDurationCN(min: Int): String {
    val m = max(0, min)
    if (m < 60) return "$m 分钟"
    val h = m / 60
    val r = m % 60
    return if (r > 0) "$h 小时 $r 分" else "$h 小时"
}

/** 专注时长展示：0 → 0 分钟；不足 1 分钟 → 不足 1 分钟；其余按分钟四舍五入为中文时长。 */
fun formatFocusDuration(sec: Int): String {
    val s = max(0, sec)
    return when {
        s == 0 -> "0 分钟"
        s < 60 -> "不足 1 分钟"
        else -> formatDurationCN((s / 60.0).roundToInt())
    }
}

fun formatMinSecCN(sec: Int): String {
    val s = max(0, sec)
    if (s < 60) return "$s 秒"
    val m = s / 60
    val r = s % 60
    return if (r > 0) "$m 分 $r 秒" else "$m 分"
}

fun formatSecondsCN(sec: Int): String = formatMinSecCN(sec)

fun formatDateLabel(ms: Long): String {
    val c = Calendar.getInstance().apply { timeInMillis = ms }
    val dow = c.get(Calendar.DAY_OF_WEEK)
    val idx = if (dow == Calendar.SUNDAY) 6 else dow - Calendar.MONDAY
    return "${c.get(Calendar.MONTH) + 1}月${c.get(Calendar.DAY_OF_MONTH)}日 ${WEEKDAYS[idx]}"
}

fun formatMonthDay(ms: Long): String {
    val c = Calendar.getInstance().apply { timeInMillis = ms }
    return "${c.get(Calendar.MONTH) + 1}月${c.get(Calendar.DAY_OF_MONTH)}日"
}

fun formatTimeHM(ms: Long): String {
    val c = Calendar.getInstance().apply { timeInMillis = ms }
    return "${pad2(c.get(Calendar.HOUR_OF_DAY))}:${pad2(c.get(Calendar.MINUTE))}"
}

fun formatClockEnd(remainSec: Int, nowMs: Long = System.currentTimeMillis()): String {
    return formatTimeHM(nowMs + remainSec * 1000L)
}

fun formatTimeRange(startMs: Long, endMs: Long): String = "${formatTimeHM(startMs)}–${formatTimeHM(endMs)}"

fun formatDateTime(ms: Long): String {
    val f = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
    return f.format(Date(ms))
}

/** 当天 00:00 的时间戳。 */
fun startOfDay(ms: Long): Long {
    val c = Calendar.getInstance().apply {
        timeInMillis = ms
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return c.timeInMillis
}

fun dayKey(ms: Long): String {
    val f = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return f.format(Date(ms))
}

fun mondayOfWeek(ms: Long): Long {
    val c = Calendar.getInstance().apply {
        timeInMillis = startOfDay(ms)
        firstDayOfWeek = Calendar.MONDAY
        val dow = get(Calendar.DAY_OF_WEEK)
        val diff = if (dow == Calendar.SUNDAY) -6 else Calendar.MONDAY - dow
        add(Calendar.DAY_OF_MONTH, diff)
    }
    return c.timeInMillis
}

fun addDays(ms: Long, days: Int): Long {
    val c = Calendar.getInstance().apply {
        timeInMillis = ms
        add(Calendar.DAY_OF_MONTH, days)
    }
    return c.timeInMillis
}

/* ---------- 颜色与对比度（与原型 A 相同的算法） ---------- */

fun hexToRgb(hex: String): IntArray {
    var h = hex.trim().removePrefix("#")
    if (h.length == 3) h = h.map { "$it$it" }.joinToString("")
    val n = h.toLongOrNull(16) ?: return intArrayOf(0, 0, 0)
    return intArrayOf(((n shr 16) and 0xFF).toInt(), ((n shr 8) and 0xFF).toInt(), (n and 0xFF).toInt())
}

fun rgbToHex(r: Int, g: Int, b: Int): String {
    fun c(v: Int) = v.coerceIn(0, 255).toString(16).padStart(2, '0')
    return "#${c(r)}${c(g)}${c(b)}"
}

fun luminance(hex: String): Double {
    val c = hexToRgb(hex).map {
        val v = it / 255.0
        if (v <= 0.03928) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
    }
    return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2]
}

fun contrastRatio(a: String, b: String): Double {
    val l1 = luminance(a)
    val l2 = luminance(b)
    return (max(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
}

fun readableOn(hex: String): String = if (luminance(hex) > 0.42) "#15130f" else "#ffffff"

/** 把主色朝与背景相反的方向调整，直到与背景对比度 ≥ ratio。 */
fun ensureContrast(accent: String, bg: String, ratio: Double = 3.0): String {
    val bgLum = luminance(bg)
    val towardWhite = bgLum < 0.4
    var c = hexToRgb(accent)
    var i = 0
    while (i < 40 && contrastRatio(rgbToHex(c[0], c[1], c[2]), bg) < ratio) {
        c = if (towardWhite) {
            intArrayOf(
                (c[0] + (255 - c[0]) * 0.08).roundToInt(),
                (c[1] + (255 - c[1]) * 0.08).roundToInt(),
                (c[2] + (255 - c[2]) * 0.08).roundToInt(),
            )
        } else {
            intArrayOf(
                (c[0] * 0.92).roundToInt(),
                (c[1] * 0.92).roundToInt(),
                (c[2] * 0.92).roundToInt(),
            )
        }
        i++
    }
    return rgbToHex(c[0], c[1], c[2])
}
