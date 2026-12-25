package com.pomodoro.paper

import com.pomodoro.paper.data.FocusSessionEntity
import com.pomodoro.paper.data.TaskEntity
import com.pomodoro.paper.domain.Stats
import com.pomodoro.paper.domain.addDays
import com.pomodoro.paper.domain.mondayOfWeek
import com.pomodoro.paper.domain.startOfDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class StatsTest {

    private val now: Long = Calendar.getInstance().apply {
        set(2026, Calendar.DECEMBER, 25, 16, 0, 0) // 周五
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private val todayStart = startOfDay(now)

    private fun session(
        id: Long,
        taskId: Long,
        name: String,
        startedAt: Long,
        planned: Int,
        actual: Int,
        status: String,
        leaveCount: Int = 0,
        leaveSec: Int = 0,
        color: Int? = 0,
    ) = FocusSessionEntity(
        id = id, taskId = taskId, taskNameSnapshot = name, colorSnapshot = color,
        startedAt = startedAt, endedAt = startedAt + 1000, plannedFocusSec = planned,
        actualFocusSec = actual, status = status, leaveCount = leaveCount, leaveSec = leaveSec,
    )

    private val sessions = listOf(
        session(1, 1, "学习 Kotlin", todayStart + 9 * 3600_000L, 1500, 1500, "completed", 2, 60),
        session(2, 2, "整理周报", todayStart + 10 * 3600_000L, 1500, 720, "abandoned", 1, 25),
        session(3, 1, "学习 Kotlin", addDays(todayStart, -1) + 9 * 3600_000L, 2700, 2700, "completed"),
        session(4, 3, "已删除任务", addDays(todayStart, -2) + 9 * 3600_000L, 1500, 1500, "completed", 3, 120),
        session(5, 1, "进行中", todayStart + 11 * 3600_000L, 1500, 300, "active"),
    )

    @Test
    fun todayOverviewMatchesDefinition() {
        val st = Stats.todayStats(sessions, now)
        assertEquals(1, st.completed) // 进行中不计
        assertEquals(1500 + 720, st.focusSec) // 完成按设定 + 放弃按实际
        assertEquals(1, st.abandoned)
        assertEquals(2 + 1, st.leaveCount) // 完成与放弃都计离开
        assertEquals(60 + 25, st.leaveSec)
    }

    @Test
    fun heatmapIs12WeeksBy7DaysMondayFirst() {
        val map = Stats.heatmap(sessions, now)
        assertEquals(12, map.size)
        map.forEach { assertEquals(7, it.size) }
        // 最右列本周：周一为第 0 行；2026-12-25 是周五 → 第 4 行
        val thisWeek = map[11]
        assertEquals(mondayOfWeek(now), thisWeek[0].dayStart)
        assertEquals(todayStart, thisWeek[4].dayStart)
        assertEquals(1, thisWeek[4].count)
        assertEquals(1, thisWeek[4].level)
        // 昨天（周四）1 个完成
        assertEquals(1, thisWeek[3].count)
        // 未来日期标记
        assertTrue(thisWeek[5].inFuture)
        assertFalse(thisWeek[4].inFuture)
        // 最早一列是 11 周前
        assertEquals(addDays(mondayOfWeek(now), -11 * 7), map[0][0].dayStart)
    }

    @Test
    fun heatmapLevels() {
        assertEquals(0, Stats.levelFor(0))
        assertEquals(1, Stats.levelFor(1))
        assertEquals(1, Stats.levelFor(2))
        assertEquals(2, Stats.levelFor(3))
        assertEquals(2, Stats.levelFor(4))
        assertEquals(3, Stats.levelFor(5))
        assertEquals(3, Stats.levelFor(6))
        assertEquals(4, Stats.levelFor(7))
        assertEquals(4, Stats.levelFor(12))
    }

    @Test
    fun weekAndMonthDays() {
        val week = Stats.weekDays(now)
        assertEquals(7, week.size)
        assertEquals(mondayOfWeek(now), week[0])
        assertEquals(todayStart, week[4])
        val month = Stats.monthDays(now)
        assertEquals(31, month.size)
        assertEquals(1, Calendar.getInstance().apply { timeInMillis = month[0] }.get(Calendar.DAY_OF_MONTH))
        assertEquals(31, Calendar.getInstance().apply { timeInMillis = month.last() }.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun trendBarsMatchDayStats() {
        val bars = Stats.dayBars(sessions, Stats.weekDays(now))
        assertEquals(7, bars.size)
        assertEquals(1, bars[4].count) // 周五今日
        assertEquals(1, bars[3].count) // 周四
        assertEquals(0, bars[0].count)
        assertEquals(1500 + 720, bars[4].focusSec)
        assertEquals(1, bars[4].abandoned)
    }

    @Test
    fun taskSummaryUsesDeletedSnapshotAndSortsByCompletedDesc() {
        val tasks = listOf(
            TaskEntity(id = 1, name = "学习 Kotlin", colorIndex = 0),
            TaskEntity(id = 2, name = "整理周报", colorIndex = 1),
            TaskEntity(id = 3, name = "已删除任务", colorIndex = 2, isDeleted = true),
        )
        val from = addDays(todayStart, -30)
        val to = addDays(todayStart, 1)
        val list = Stats.taskSummaries(sessions, tasks, from, to)
        assertEquals(3, list.size)
        assertEquals(1, list[0].taskId)
        assertEquals(2, list[0].completed)
        assertEquals(1500 + 2700, list[0].focusSec)
        assertEquals(todayStart + 9 * 3600_000L, list[0].lastFocusedAt)
        val deleted = list.first { it.taskId == 3L }
        assertEquals("已删除任务", deleted.name)
        assertTrue(deleted.isDeleted)
        assertEquals(1, deleted.completed)
    }

    @Test
    fun historyExcludesActiveAndSortsDesc() {
        val h = Stats.historyCounted(sessions)
        assertEquals(4, h.size)
        assertTrue(h.none { it.status == "active" })
        assertTrue(h[0].startedAt >= h[1].startedAt)
    }

    @Test
    fun rangeFilterIsHalfOpenByStartTime() {
        val day = Stats.dayStats(sessions, todayStart)
        assertEquals(1, day.completed)
        // 明天 00:00 起不计入今天
        val next = Stats.statsForRange(sessions, addDays(todayStart, 1), addDays(todayStart, 2))
        assertEquals(0, next.completed)
        assertEquals(0, next.focusSec)
    }
}
