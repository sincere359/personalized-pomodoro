package com.pomodoro.paper.domain

import com.pomodoro.paper.data.FocusSessionEntity
import com.pomodoro.paper.data.TaskEntity
import java.util.Calendar

data class DayStats(
    val completed: Int = 0,
    val focusSec: Int = 0,
    val abandoned: Int = 0,
    val leaveCount: Int = 0,
    val leaveSec: Int = 0,
)

data class DayCell(
    val dayStart: Long,
    val count: Int,
    val level: Int, // 0..4
    val inFuture: Boolean = false,
)

data class DayBar(
    val dayStart: Long,
    val dayOfMonth: Int,
    val count: Int,
    val focusSec: Int,
    val abandoned: Int,
    val leaveCount: Int,
    val leaveSec: Int,
)

data class TaskSummary(
    val taskId: Long,
    val name: String,
    val colorIndex: Int?,
    val completed: Int,
    val focusSec: Int,
    val lastFocusedAt: Long?,
    val isDeleted: Boolean,
)

/** 会话口径：只有 completed / abandoned 计入统计；active 不计。 */
fun FocusSessionEntity.isCounted(): Boolean = status == "completed" || status == "abandoned"

fun FocusSessionEntity.effectiveFocusSec(): Int =
    if (status == "completed") plannedFocusSec else actualFocusSec

object Stats {

    fun dayRange(dayStart: Long): Pair<Long, Long> = dayStart to addDays(dayStart, 1)

    fun statsForRange(sessions: List<FocusSessionEntity>, startMs: Long, endMsExclusive: Long): DayStats {
        var completed = 0
        var focusSec = 0
        var abandoned = 0
        var leaveCount = 0
        var leaveSec = 0
        for (s in sessions) {
            if (!s.isCounted()) continue
            if (s.startedAt < startMs || s.startedAt >= endMsExclusive) continue
            if (s.status == "completed") completed++ else abandoned++
            focusSec += s.effectiveFocusSec()
            leaveCount += s.leaveCount
            leaveSec += s.leaveSec
        }
        return DayStats(completed, focusSec, abandoned, leaveCount, leaveSec)
    }

    fun todayStats(sessions: List<FocusSessionEntity>, now: Long): DayStats {
        val start = startOfDay(now)
        return statsForRange(sessions, start, addDays(start, 1))
    }

    fun dayStats(sessions: List<FocusSessionEntity>, dayStart: Long): DayStats {
        return statsForRange(sessions, dayStart, addDays(dayStart, 1))
    }

    fun dayBars(sessions: List<FocusSessionEntity>, days: List<Long>): List<DayBar> {
        return days.map { d ->
            val st = dayStats(sessions, d)
            val c = Calendar.getInstance().apply { timeInMillis = d }
            DayBar(d, c.get(Calendar.DAY_OF_MONTH), st.completed, st.focusSec, st.abandoned, st.leaveCount, st.leaveSec)
        }
    }

    /** 本周（周一到周日）7 天。 */
    fun weekDays(now: Long): List<Long> {
        val mon = mondayOfWeek(now)
        return (0..6).map { addDays(mon, it) }
    }

    /** 本月 1 号到月末。 */
    fun monthDays(now: Long): List<Long> {
        val c = Calendar.getInstance().apply {
            timeInMillis = startOfDay(now)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val first = c.timeInMillis
        val days = c.getActualMaximum(Calendar.DAY_OF_MONTH)
        return (0 until days).map { addDays(first, it) }
    }

    fun levelFor(count: Int): Int = when {
        count <= 0 -> 0
        count <= 2 -> 1
        count <= 4 -> 2
        count <= 6 -> 3
        else -> 4
    }

    /**
     * 近 12 周热力图：7 行（周一至周日）× 12 列（最右为本周）。
     * 返回按列优先：columns[col][row]，col 0 = 11 周前，col 11 = 本周。
     */
    fun heatmap(sessions: List<FocusSessionEntity>, now: Long): List<List<DayCell>> {
        val thisMonday = mondayOfWeek(now)
        val startMonday = addDays(thisMonday, -11 * 7)
        val today = startOfDay(now)
        val result = ArrayList<List<DayCell>>(12)
        for (col in 0 until 12) {
            val column = ArrayList<DayCell>(7)
            for (row in 0 until 7) {
                val day = addDays(startMonday, col * 7 + row)
                val count = dayStats(sessions, day).completed
                column.add(DayCell(day, count, levelFor(count), day > today))
            }
            result.add(column)
        }
        return result
    }

    fun taskSummaries(
        sessions: List<FocusSessionEntity>,
        tasks: List<TaskEntity>,
        startMs: Long,
        endMsExclusive: Long,
    ): List<TaskSummary> {
        val taskMap = tasks.associateBy { it.id }
        val grouped = LinkedHashMap<Long, MutableList<FocusSessionEntity>>()
        for (s in sessions) {
            if (!s.isCounted()) continue
            if (s.startedAt < startMs || s.startedAt >= endMsExclusive) continue
            grouped.getOrPut(s.taskId) { mutableListOf() }.add(s)
        }
        return grouped.map { (taskId, list) ->
            val task = taskMap[taskId]
            val latestSnapshot = list.maxByOrNull { it.startedAt }!!
            val deleted = task == null || task.isDeleted
            val name = if (task != null && !task.isDeleted) task.name else latestSnapshot.taskNameSnapshot
            val color = if (task != null && !task.isDeleted) task.colorIndex else latestSnapshot.colorSnapshot
            TaskSummary(
                taskId = taskId,
                name = name,
                colorIndex = color,
                completed = list.count { it.status == "completed" },
                focusSec = list.sumOf { it.effectiveFocusSec() },
                lastFocusedAt = list.maxOfOrNull { it.startedAt },
                isDeleted = deleted,
            )
        }.sortedWith(compareByDescending<TaskSummary> { it.completed }.thenByDescending { it.focusSec })
    }

    fun historyCounted(sessions: List<FocusSessionEntity>): List<FocusSessionEntity> =
        sessions.filter { it.isCounted() }.sortedWith(compareByDescending<FocusSessionEntity> { it.startedAt }.thenByDescending { it.id })
}
