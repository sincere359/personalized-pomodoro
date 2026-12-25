package com.pomodoro.paper.domain

import kotlin.math.roundToInt

/** 计时与统计口径的纯函数，供状态机调用与 JVM 单元测试。 */
object TimerRules {

    /** 新开始的专注在本轮长休周期中的序号（1..N）。 */
    fun roundPosition(cycleDone: Int, longEvery: Int): Int {
        val n = longEvery.coerceAtLeast(1)
        return (cycleDone.coerceAtLeast(0) % n) + 1
    }

    /** 完成第 cycleDoneAfter 个专注后是否进入长休。 */
    fun isLongBreakAfter(cycleDoneAfter: Int, longEvery: Int): Boolean {
        val n = longEvery.coerceAtLeast(1)
        return cycleDoneAfter > 0 && cycleDoneAfter % n == 0
    }

    /** 完成第 cycleDoneAfter 个专注后，在周期内的位置（1..N）。 */
    fun positionInCycleAfter(cycleDoneAfter: Int, longEvery: Int): Int {
        val n = longEvery.coerceAtLeast(1)
        if (cycleDoneAfter <= 0) return 1
        return ((cycleDoneAfter - 1) % n) + 1
    }

    /** 完成会话的专注时长按设定时长计。 */
    fun completedFocusSec(plannedSec: Int): Int = plannedSec.coerceAtLeast(0)

    /** 放弃会话的专注时长按实际有效时长（不含暂停）计。 */
    fun abandonedFocusSec(elapsedSec: Double): Int = elapsedSec.coerceAtLeast(0.0).roundToInt()

    /** 仅完成状态计入番茄数。 */
    fun countsAsPomodoro(status: String): Boolean = status == "completed"

    /** 统计口径的专注秒数：完成=设定时长，放弃=实际有效时长。 */
    fun effectiveFocusSec(status: String, plannedSec: Int, actualSec: Int): Int =
        if (status == "completed") plannedSec.coerceAtLeast(0) else actualSec.coerceAtLeast(0)

    /** 会话按开始时间所在自然日归属（跨天不拆分）。 */
    fun attributionDayStart(startedAt: Long): Long = startOfDay(startedAt)

    /** 严格模式仅作用于专注段：严格模式下专注段不可暂停；休息段始终可暂停。 */
    fun canPause(strict: Boolean, phase: Phase): Boolean = !(strict && phase == Phase.FOCUS)

    /** 严格模式放弃需长按 3 秒；普通模式短按即可弹确认。 */
    fun requiresLongPressAbandon(strict: Boolean, phase: Phase): Boolean = strict && phase == Phase.FOCUS

    /** 每日目标首次达成判定：当日完成数达到目标且当日尚未庆祝过。 */
    fun goalJustReached(goalOn: Boolean, todayDone: Int, goal: Int, celebratedDay: String, todayKey: String): Boolean {
        return goalOn && goal >= 1 && todayDone == goal && celebratedDay != todayKey
    }

    /** 异常结束补记：按已落盘的实际专注时长记为放弃。 */
    fun abnormalRecoverySec(persistedElapsedSec: Int): Int = persistedElapsedSec.coerceAtLeast(0)

    /** 剩余秒数（向上取整，不小于 0）。 */
    fun remainingSec(plannedSec: Int, elapsedSec: Double): Int =
        kotlin.math.ceil(plannedSec - elapsedSec).toInt().coerceAtLeast(0)

    /** 预计结束时刻：当前系统时间 + 剩余时长。 */
    fun expectedEndAt(nowMs: Long, remainSec: Int): Long = nowMs + remainSec.coerceAtLeast(0) * 1000L

    /** 当前段是否已到点。 */
    fun isSegmentFinished(elapsedSec: Double, plannedSec: Int): Boolean = elapsedSec >= plannedSec

    /** 暂停满 30 分钟提醒（每次暂停仅一次）。 */
    fun shouldNotifyPauseTimeout(paused: Boolean, alreadySent: Boolean, pausedDurationMs: Long): Boolean =
        paused && !alreadySent && pausedDurationMs >= 30 * 60 * 1000L

    /** 新会话是否应按任务默认配置回退到全局模板。 */
    fun resolveTimerConfig(override: TimerConfig?, global: TimerConfig): TimerConfig = override ?: global
}
