package com.pomodoro.paper

import com.pomodoro.paper.data.BlockRuleEntity
import com.pomodoro.paper.data.FocusSessionEntity
import com.pomodoro.paper.data.SoundComboEntity
import com.pomodoro.paper.data.TaskEntity
import com.pomodoro.paper.domain.Backup
import com.pomodoro.paper.domain.BackupSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupTest {

    private val tasks = listOf(
        TaskEntity(
            id = 1, name = "学习 Kotlin", colorIndex = 0, note = "第 4 章",
            timerOverride = """{"focusMin":45,"shortMin":10,"longMin":20,"longEvery":4}""",
            defaultTracks = """[{"soundId":"rain","volume":70}]""", sortOrder = -2,
            isArchived = false, isDeleted = false, createdAt = 100, updatedAt = 200, lastFocusedAt = 300,
        ),
        TaskEntity(id = 2, name = "已删除", isDeleted = true, sortOrder = -1),
    )
    private val sessions = listOf(
        FocusSessionEntity(
            id = 10, taskId = 1, taskNameSnapshot = "学习 Kotlin", colorSnapshot = 0,
            startedAt = 1000, endedAt = 2000, plannedFocusSec = 1500, actualFocusSec = 1500,
            status = "completed", leaveCount = 2, leaveSec = 60, cyclePosition = 1,
        ),
        FocusSessionEntity(
            id = 11, taskId = 2, taskNameSnapshot = "已删除", colorSnapshot = null,
            startedAt = 3000, endedAt = 4000, plannedFocusSec = 1500, actualFocusSec = 720,
            status = "abandoned", leaveCount = 1, leaveSec = 25, cyclePosition = 2,
        ),
        FocusSessionEntity(
            id = 12, taskId = 1, taskNameSnapshot = "进行中", startedAt = 5000,
            plannedFocusSec = 1500, actualFocusSec = 0, status = "active",
        ),
    )
    private val combos = listOf(
        SoundComboEntity(id = 5, name = "雨夜书房", tracks = """[{"soundId":"rain","volume":70},{"soundId":"pages","volume":40}]""", createdAt = 50),
    )
    private val rules = listOf(
        BlockRuleEntity("com.tencent.mm", "allow"),
        BlockRuleEntity("com.ss.android.ugc.aweme", "restrict"),
    )
    private val settings = BackupSettings(
        focusMin = 30, shortMin = 8, longMin = 20, longEvery = 3, autoStart = true,
        alertSound = "内置 2", vibrate = false, fullscreen = true, keepOn = false,
        clockStyle = "minimal", restSound = "sound:rain", defaultVol = 45,
        blockOn = true, listMode = "blacklist", strict = true, goalOn = true, goal = 6,
        theme = "dark", accent = "#4C7DF0", accentName = "雾霾蓝",
        lastTimer = """{"focusMin":30,"shortMin":8,"longMin":20,"longEvery":3,"autoStart":true}""",
        lastTracks = """[{"soundId":"rain","volume":60}]""",
        cycleDone = 2, goalCelebratedDay = "2026-12-25",
    )

    @Test
    fun jsonRoundTripPreservesAllData() {
        val data = Backup.buildBackup(tasks, sessions, combos, rules, settings, now = 123456L)
        assertEquals(1, data.version)
        assertEquals(123456L, data.exportedAt)
        // active 会话不导出
        assertEquals(2, data.sessions.size)

        val json = Backup.toJson(data)
        val parsed = Backup.parseAndValidate(json)
        assertNotNull(parsed)
        assertEquals(data, parsed)

        val (t, s, c) = Backup.toEntities(parsed!!)
        assertEquals(tasks, t)
        assertEquals(2, s.size)
        assertEquals(sessions[0], s[0])
        assertEquals(sessions[1], s[1])
        assertEquals(combos, c)
        val restoredRules = Backup.rulesFrom(parsed)
        assertEquals(rules.toSet(), restoredRules.toSet())
        assertEquals(settings, parsed.settings)
    }

    @Test
    fun invalidJsonIsRejected() {
        assertNull(Backup.parseAndValidate("not json"))
        assertNull(Backup.parseAndValidate("{}"))
        assertNull(Backup.parseAndValidate("[]"))
        assertNull(Backup.parseAndValidate("""{"version":2}"""))

        val valid = Backup.buildBackup(tasks, sessions, combos, rules, settings)
        val json = Backup.toJson(valid)
        // 缺字段
        assertNull(Backup.parseAndValidate(json.replace("\"tasks\"", "\"tasksX\"")))
        // 版本不对
        assertNull(Backup.parseAndValidate(json.replace("\"version\": 1", "\"version\": 9")))
        // 缺 settings 关键字段
        assertNull(Backup.parseAndValidate(json.replace("\"focusMin\"", "\"focusMinX\"")))
        // 非法会话状态
        assertNull(Backup.parseAndValidate(json.replace("\"completed\"", "\"weird\"")))
    }

    @Test
    fun csvHasBomHeaderOrderAndEscaping() {
        val tricky = listOf(
            FocusSessionEntity(
                id = 1, taskId = 1, taskNameSnapshot = "写\"周报\", 第 2 版", startedAt = 2000, endedAt = 3000,
                plannedFocusSec = 1500, actualFocusSec = 1500, status = "completed", leaveCount = 1, leaveSec = 30,
            ),
            FocusSessionEntity(
                id = 2, taskId = 2, taskNameSnapshot = "阅读", startedAt = 1000, endedAt = 1500,
                plannedFocusSec = 1500, actualFocusSec = 600, status = "abandoned", leaveCount = 0, leaveSec = 0,
            ),
            FocusSessionEntity(
                id = 3, taskId = 1, taskNameSnapshot = "进行中", startedAt = 500, plannedFocusSec = 1500, status = "active",
            ),
        )
        val csv = Backup.toCsv(tricky)
        assertTrue(csv.startsWith("\uFEFF"))
        val lines = csv.removePrefix("\uFEFF").split("\r\n").filter { it.isNotEmpty() }
        assertEquals(Backup.CSV_HEADER, lines[0])
        assertEquals(3, lines.size) // header + 2 条（active 不导出）
        // 按开始时间升序：先 abandoned(1000) 后 completed(2000)
        assertTrue(lines[1].startsWith("阅读,1970-01-01"))
        assertTrue(lines[1].contains(",放弃,0,0"))
        assertTrue(lines[2].startsWith("\"写\"\"周报\"\", 第 2 版\","))
        assertTrue(lines[2].contains(",完成,1,30"))
        assertEquals(8, lines[0].split(",").size)
    }

    @Test
    fun defaultFileNames() {
        assertTrue(Backup.defaultJsonFileName(0).startsWith("番茄钟备份-"))
        assertTrue(Backup.defaultJsonFileName(0).endsWith(".json"))
        assertTrue(Backup.defaultCsvFileName(0).startsWith("番茄钟历史-"))
        assertTrue(Backup.defaultCsvFileName(0).endsWith(".csv"))
    }
}
