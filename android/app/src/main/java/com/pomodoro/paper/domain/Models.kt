package com.pomodoro.paper.domain

import kotlinx.serialization.Serializable

@Serializable
data class Track(val soundId: String, val volume: Int = 60)

@Serializable
data class TimerConfig(
    val focusMin: Int = 25,
    val shortMin: Int = 5,
    val longMin: Int = 15,
    val longEvery: Int = 4,
)

@Serializable
data class HomeTimerConfig(
    val focusMin: Int = 25,
    val shortMin: Int = 5,
    val longMin: Int = 15,
    val longEvery: Int = 4,
    val autoStart: Boolean = false,
)

enum class Phase { FOCUS, SHORT_BREAK, LONG_BREAK }

enum class RunState { FOCUS, FOCUS_PAUSED, BREAK, BREAK_PAUSED }

enum class PendingKind { FOCUS_DONE, BREAK_DONE }

/** 结束提醒待选择状态（持久化，重新打开仍回到结束页）。 */
@Serializable
data class PendingEnd(
    val kind: String, // focusDone / breakDone
    val taskId: Long = 0,
    val taskName: String = "",
    val colorIndex: Int? = null,
    val focusMin: Int = 25,
    val leaveCount: Int = 0,
    val leaveSec: Int = 0,
    val isLong: Boolean = false,
    val goalHit: Boolean = false,
    val goal: Int = 8,
    val doneToday: Int = 0,
    val nextFocusMin: Int = 25,
    val breakMin: Int = 5,
    val completedInCycle: Int = 0,
    val longEvery: Int = 4,
    val focusTracks: List<Track> = emptyList(),
    val shortMin: Int = 5,
    val longMin: Int = 15,
    val autoStart: Boolean = false,
)

data class AccentPreset(val name: String, val hex: String)

val ACCENT_PRESETS = listOf(
    AccentPreset("番茄红", "#E5484D"),
    AccentPreset("落日橙", "#F26B38"),
    AccentPreset("薄荷绿", "#1FA37A"),
    AccentPreset("雾霾蓝", "#4C7DF0"),
    AccentPreset("藕粉", "#D4809A"),
    AccentPreset("石墨灰", "#5C6675"),
)

val TASK_COLORS = listOf(
    "#E5484D", "#F26B38", "#1FA37A", "#4C7DF0", "#D4809A", "#5C6675", "#B08968", "#2F3437",
)
