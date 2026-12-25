package com.pomodoro.paper

import com.pomodoro.paper.domain.Phase
import com.pomodoro.paper.domain.TimerConfig
import com.pomodoro.paper.domain.TimerRules
import com.pomodoro.paper.domain.dayKey
import com.pomodoro.paper.domain.startOfDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class TimerRulesTest {

    @Test
    fun fourthCompletionEntersLongBreak() {
        val every = 4
        // 连续完成 1..8 个专注
        assertFalse(TimerRules.isLongBreakAfter(1, every))
        assertFalse(TimerRules.isLongBreakAfter(2, every))
        assertFalse(TimerRules.isLongBreakAfter(3, every))
        assertTrue(TimerRules.isLongBreakAfter(4, every))
        assertFalse(TimerRules.isLongBreakAfter(5, every))
        assertTrue(TimerRules.isLongBreakAfter(8, every))
    }

    @Test
    fun roundPositionCycles() {
        assertEquals(1, TimerRules.roundPosition(0, 4))
        assertEquals(2, TimerRules.roundPosition(1, 4))
        assertEquals(4, TimerRules.roundPosition(3, 4))
        assertEquals(1, TimerRules.roundPosition(4, 4))
        assertEquals(1, TimerRules.positionInCycleAfter(1, 4))
        assertEquals(4, TimerRules.positionInCycleAfter(4, 4))
        assertEquals(1, TimerRules.positionInCycleAfter(5, 4))
    }

    @Test
    fun abandonDoesNotCountAsPomodoroButCountsActualFocusTime() {
        assertFalse(TimerRules.countsAsPomodoro("abandoned"))
        assertTrue(TimerRules.countsAsPomodoro("completed"))
        assertEquals(750, TimerRules.abandonedFocusSec(750.4))
        assertEquals(0, TimerRules.abandonedFocusSec(-3.0))
        assertEquals(1500, TimerRules.completedFocusSec(1500))
        // 统计口径：完成按设定时长，放弃按实际有效时长
        assertEquals(1500, TimerRules.effectiveFocusSec("completed", 1500, 900))
        assertEquals(900, TimerRules.effectiveFocusSec("abandoned", 1500, 900))
    }

    @Test
    fun strictModeOnlyAffectsFocusPhase() {
        assertFalse(TimerRules.canPause(strict = true, phase = Phase.FOCUS))
        assertTrue(TimerRules.canPause(strict = false, phase = Phase.FOCUS))
        assertTrue(TimerRules.canPause(strict = true, phase = Phase.SHORT_BREAK))
        assertTrue(TimerRules.canPause(strict = true, phase = Phase.LONG_BREAK))
        assertTrue(TimerRules.requiresLongPressAbandon(strict = true, phase = Phase.FOCUS))
        assertFalse(TimerRules.requiresLongPressAbandon(strict = false, phase = Phase.FOCUS))
        assertFalse(TimerRules.requiresLongPressAbandon(strict = true, phase = Phase.SHORT_BREAK))
    }

    @Test
    fun crossMidnightSessionBelongsToStartDay() {
        val cal = Calendar.getInstance()
        cal.set(2026, Calendar.DECEMBER, 25, 23, 50, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val startedAt = cal.timeInMillis
        val endedAt = startedAt + 25 * 60 * 1000L // 次日 00:15
        assertEquals(dayKey(startedAt), dayKey(TimerRules.attributionDayStart(startedAt)))
        assertEquals(startOfDay(startedAt), TimerRules.attributionDayStart(startedAt))
        // 整条归属开始日，不按结束日拆分
        assertTrue(dayKey(TimerRules.attributionDayStart(startedAt)) != dayKey(endedAt))
    }

    @Test
    fun goalCelebratesOnlyFirstTimePerDay() {
        val today = "2026-12-25"
        assertTrue(TimerRules.goalJustReached(true, 8, 8, "", today))
        assertFalse(TimerRules.goalJustReached(true, 8, 8, today, today))
        assertFalse(TimerRules.goalJustReached(true, 7, 8, "", today))
        assertFalse(TimerRules.goalJustReached(false, 8, 8, "", today))
        assertFalse(TimerRules.goalJustReached(true, 9, 8, "", today))
    }

    @Test
    fun abnormalRecoveryUsesPersistedElapsed() {
        assertEquals(432, TimerRules.abnormalRecoverySec(432))
        assertEquals(0, TimerRules.abnormalRecoverySec(-1))
    }

    @Test
    fun remainingAndFinishBoundary() {
        assertEquals(1500, TimerRules.remainingSec(1500, 0.0))
        assertEquals(1, TimerRules.remainingSec(1500, 1499.2))
        assertEquals(0, TimerRules.remainingSec(1500, 1500.0))
        assertEquals(0, TimerRules.remainingSec(1500, 1600.0))
        assertFalse(TimerRules.isSegmentFinished(1499.9, 1500))
        assertTrue(TimerRules.isSegmentFinished(1500.0, 1500))
        assertTrue(TimerRules.isSegmentFinished(1500.1, 1500))
    }

    @Test
    fun pauseTimeoutOnlyOnceAfter30Minutes() {
        val thirty = 30 * 60 * 1000L
        assertFalse(TimerRules.shouldNotifyPauseTimeout(true, false, thirty - 1))
        assertTrue(TimerRules.shouldNotifyPauseTimeout(true, false, thirty))
        assertFalse(TimerRules.shouldNotifyPauseTimeout(true, true, thirty * 3))
        assertFalse(TimerRules.shouldNotifyPauseTimeout(false, false, thirty * 3))
    }

    @Test
    fun timerConfigFallsBackToGlobal() {
        val global = TimerConfig(25, 5, 15, 4)
        assertEquals(global, TimerRules.resolveTimerConfig(null, global))
        val override = TimerConfig(45, 10, 20, 4)
        assertEquals(override, TimerRules.resolveTimerConfig(override, global))
    }
}
