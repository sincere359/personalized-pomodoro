package com.pomodoro.paper

import com.pomodoro.paper.domain.contrastRatio
import com.pomodoro.paper.domain.ensureContrast
import com.pomodoro.paper.domain.formatClock
import com.pomodoro.paper.domain.formatDurationCN
import com.pomodoro.paper.domain.formatMinSecCN
import com.pomodoro.paper.domain.formatTimeRange
import com.pomodoro.paper.domain.luminance
import com.pomodoro.paper.domain.readableOn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class FormatTest {

    @Test
    fun clockFormatUnderAndOverOneHour() {
        assertEquals("25:00", formatClock(1500))
        assertEquals("00:01", formatClock(1))
        assertEquals("00:00", formatClock(-5))
        assertEquals("1:00:00", formatClock(3600))
        assertEquals("1:05:09", formatClock(3909))
        assertEquals("2:00:00", formatClock(7200))
    }

    @Test
    fun durationChineseFormat() {
        assertEquals("25 分钟", formatDurationCN(25))
        assertEquals("1 小时", formatDurationCN(60))
        assertEquals("1 小时 35 分", formatDurationCN(95))
        assertEquals("48 秒", formatMinSecCN(48))
        assertEquals("2 分 10 秒", formatMinSecCN(130))
        assertEquals("2 分", formatMinSecCN(120))
    }

    @Test
    fun nearBackgroundAccentIsDarkenedToContrastAtLeast3() {
        val bg = "#F5F0E6"
        val raw = "#F2EDE3"
        val adjusted = ensureContrast(raw, bg, 3.0)
        assertTrue(contrastRatio(adjusted, bg) >= 3.0)
        assertTrue(contrastRatio(raw, bg) < 3.0)
        // 浅色主题往暗调
        assertTrue(luminance(adjusted) < luminance(raw))
        assertEquals("#ffffff", readableOn(adjusted))
    }

    @Test
    fun darkThemeAccentIsBrightened() {
        val bg = "#181613"
        val raw = "#3A2A28"
        val adjusted = ensureContrast(raw, bg, 3.0)
        assertTrue(contrastRatio(adjusted, bg) >= 3.0)
        assertTrue(luminance(adjusted) > luminance(raw))
    }

    @Test
    fun presetAccentsAlreadyPassContrast() {
        val bg = "#F5F0E6"
        listOf("#E5484D", "#F26B38", "#1FA37A", "#4C7DF0", "#D4809A", "#5C6675").forEach { hex ->
            assertTrue("$hex should keep or reach 3:1", contrastRatio(ensureContrast(hex, bg, 3.0), bg) >= 3.0)
        }
    }

    @Test
    fun hexFormattingIsSixDigitLowerCase() {
        val bg = "#F5F0E6"
        // 番茄红本身已满足 3:1，应原样返回（锁定十六进制补零，避免 #2297277 这类错误）
        assertEquals("#e5484d", ensureContrast("#E5484D", bg, 3.0))
        val adjusted = ensureContrast("#F2EDE3", bg, 3.0)
        assertEquals(7, adjusted.length)
        assertTrue(adjusted.startsWith("#"))
        assertEquals("#ffffff", readableOn(adjusted))
    }

    @Test
    fun readableOnPicksBlackOrWhite() {
        assertEquals("#15130f", readableOn("#F3EDE1"))
        assertEquals("#ffffff", readableOn("#231F19"))
    }

    @Test
    fun timeRangeFormat() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 25, 14, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        assertEquals("14:00–14:25", formatTimeRange(start, start + 25 * 60 * 1000L))
    }
}
