package com.pomodoro.paper.domain

import com.pomodoro.paper.data.BlockRuleEntity
import com.pomodoro.paper.data.FocusSessionEntity
import com.pomodoro.paper.data.SoundComboEntity
import com.pomodoro.paper.data.TaskEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

@Serializable
data class BackupTask(
    val id: Long,
    val name: String,
    val colorIndex: Int? = null,
    val note: String? = null,
    val timerOverride: String? = null,
    val defaultTracks: String = "[]",
    val sortOrder: Int = 0,
    val isArchived: Boolean = false,
    val isDeleted: Boolean = false,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
    val lastFocusedAt: Long? = null,
)

@Serializable
data class BackupSession(
    val id: Long,
    val taskId: Long,
    val taskNameSnapshot: String,
    val colorSnapshot: Int? = null,
    val startedAt: Long,
    val endedAt: Long = 0,
    val plannedFocusSec: Int,
    val actualFocusSec: Int = 0,
    val status: String = "completed",
    val leaveCount: Int = 0,
    val leaveSec: Int = 0,
    val cyclePosition: Int = 1,
)

@Serializable
data class BackupCombo(
    val id: Long,
    val name: String,
    val tracks: String,
    val createdAt: Long = 0,
)

@Serializable
data class BackupSettings(
    val focusMin: Int = 25,
    val shortMin: Int = 5,
    val longMin: Int = 15,
    val longEvery: Int = 4,
    val autoStart: Boolean = false,
    val alertSound: String = "内置 1",
    val vibrate: Boolean = true,
    val fullscreen: Boolean = true,
    val keepOn: Boolean = true,
    val clockStyle: String = "ring",
    val restSound: String = "none",
    val defaultVol: Int = 60,
    val blockOn: Boolean = true,
    val listMode: String = "whitelist",
    val strict: Boolean = false,
    val goalOn: Boolean = true,
    val goal: Int = 8,
    val theme: String = "system",
    val accent: String = "#E5484D",
    val accentName: String = "番茄红",
    val lastTimer: String = "",
    val lastTracks: String = "[]",
    val cycleDone: Int = 0,
    val goalCelebratedDay: String = "",
)

@Serializable
data class BackupBlockRules(
    val allow: List<String> = emptyList(),
    val restrict: List<String> = emptyList(),
)

@Serializable
data class BackupData(
    val version: Int = 1,
    val exportedAt: Long = 0,
    val tasks: List<BackupTask> = emptyList(),
    val soundCombos: List<BackupCombo> = emptyList(),
    val settings: BackupSettings = BackupSettings(),
    val sessions: List<BackupSession> = emptyList(),
    val blockRules: BackupBlockRules = BackupBlockRules(),
)

object Backup {

    private val json = Json {
        ignoreUnknownKeys = false
        encodeDefaults = true
        prettyPrint = true
    }

    private val requiredTopKeys = listOf("version", "exportedAt", "tasks", "soundCombos", "settings", "sessions", "blockRules")
    private val requiredSettingsKeys = listOf("focusMin", "shortMin", "longMin", "longEvery", "goal", "theme", "accent")

    fun buildBackup(
        tasks: List<TaskEntity>,
        sessions: List<FocusSessionEntity>,
        combos: List<SoundComboEntity>,
        rules: List<BlockRuleEntity>,
        settings: BackupSettings,
        now: Long = System.currentTimeMillis(),
    ): BackupData = BackupData(
        version = 1,
        exportedAt = now,
        tasks = tasks.map {
            BackupTask(
                id = it.id, name = it.name, colorIndex = it.colorIndex, note = it.note,
                timerOverride = it.timerOverride, defaultTracks = it.defaultTracks,
                sortOrder = it.sortOrder, isArchived = it.isArchived, isDeleted = it.isDeleted,
                createdAt = it.createdAt, updatedAt = it.updatedAt, lastFocusedAt = it.lastFocusedAt,
            )
        },
        soundCombos = combos.map { BackupCombo(it.id, it.name, it.tracks, it.createdAt) },
        settings = settings,
        sessions = sessions.filter { it.status != "active" }.map {
            BackupSession(
                id = it.id, taskId = it.taskId, taskNameSnapshot = it.taskNameSnapshot,
                colorSnapshot = it.colorSnapshot, startedAt = it.startedAt, endedAt = it.endedAt,
                plannedFocusSec = it.plannedFocusSec, actualFocusSec = it.actualFocusSec,
                status = it.status, leaveCount = it.leaveCount, leaveSec = it.leaveSec,
                cyclePosition = it.cyclePosition,
            )
        },
        blockRules = BackupBlockRules(
            allow = rules.filter { it.listType == "allow" }.map { it.packageName },
            restrict = rules.filter { it.listType == "restrict" }.map { it.packageName },
        ),
    )

    fun toJson(data: BackupData): String = json.encodeToString(data)

    /** 校验并解析导入文件；非法返回 null（调用方不得改动现有数据）。 */
    fun parseAndValidate(text: String): BackupData? {
        return try {
            val root = json.parseToJsonElement(text) as? JsonObject ?: return null
            for (k in requiredTopKeys) {
                if (!root.containsKey(k)) return null
            }
            val version = root["version"]?.jsonPrimitive?.intOrNull ?: return null
            if (version != 1) return null
            val settingsObj = root["settings"] as? JsonObject ?: return null
            for (k in requiredSettingsKeys) {
                if (!settingsObj.containsKey(k)) return null
            }
            val data = json.decodeFromString<BackupData>(text)
            // 基本合法性：任务名非空、会话状态合法
            if (data.tasks.any { it.name.isBlank() }) return null
            if (data.sessions.any { it.status != "completed" && it.status != "abandoned" }) return null
            data
        } catch (_: Exception) {
            null
        }
    }

    fun toEntities(data: BackupData): Triple<List<TaskEntity>, List<FocusSessionEntity>, List<SoundComboEntity>> {
        val tasks = data.tasks.map {
            TaskEntity(
                id = it.id, name = it.name, colorIndex = it.colorIndex, note = it.note,
                timerOverride = it.timerOverride, defaultTracks = it.defaultTracks,
                sortOrder = it.sortOrder, isArchived = it.isArchived, isDeleted = it.isDeleted,
                createdAt = it.createdAt, updatedAt = it.updatedAt, lastFocusedAt = it.lastFocusedAt,
            )
        }
        val sessions = data.sessions.map {
            FocusSessionEntity(
                id = it.id, taskId = it.taskId, taskNameSnapshot = it.taskNameSnapshot,
                colorSnapshot = it.colorSnapshot, startedAt = it.startedAt, endedAt = it.endedAt,
                plannedFocusSec = it.plannedFocusSec, actualFocusSec = it.actualFocusSec,
                status = it.status, leaveCount = it.leaveCount, leaveSec = it.leaveSec,
                cyclePosition = it.cyclePosition,
            )
        }
        val combos = data.soundCombos.map { SoundComboEntity(it.id, it.name, it.tracks, it.createdAt) }
        return Triple(tasks, sessions, combos)
    }

    fun rulesFrom(data: BackupData): List<BlockRuleEntity> {
        val list = mutableListOf<BlockRuleEntity>()
        data.blockRules.allow.forEach { list.add(BlockRuleEntity(it, "allow")) }
        data.blockRules.restrict.forEach { list.add(BlockRuleEntity(it, "restrict")) }
        return list
    }

    /* ---------- CSV ---------- */

    const val CSV_HEADER = "任务名称,开始时间,结束时间,计划专注时长(秒),实际专注时长(秒),状态,离开次数,离开时长(秒)"

    private fun csvEscape(v: String): String {
        val needsQuote = v.contains(',') || v.contains('"') || v.contains('\n') || v.contains('\r')
        return if (needsQuote) "\"" + v.replace("\"", "\"\"") + "\"" else v
    }

    fun toCsv(sessions: List<FocusSessionEntity>): String {
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.append(CSV_HEADER).append("\r\n")
        val rows = sessions.filter { it.isCounted() }.sortedBy { it.startedAt }
        for (s in rows) {
            val status = if (s.status == "completed") "完成" else "放弃"
            sb.append(csvEscape(s.taskNameSnapshot)).append(',')
            sb.append(formatDateTime(s.startedAt)).append(',')
            sb.append(formatDateTime(s.endedAt)).append(',')
            sb.append(s.plannedFocusSec).append(',')
            sb.append(s.actualFocusSec).append(',')
            sb.append(status).append(',')
            sb.append(s.leaveCount).append(',')
            sb.append(s.leaveSec).append("\r\n")
        }
        return sb.toString()
    }

    fun defaultJsonFileName(now: Long = System.currentTimeMillis()): String {
        val f = java.text.SimpleDateFormat("yyyyMMdd-HHmm", java.util.Locale.US)
        return "番茄钟备份-${f.format(java.util.Date(now))}.json"
    }

    fun defaultCsvFileName(now: Long = System.currentTimeMillis()): String {
        val f = java.text.SimpleDateFormat("yyyyMMdd-HHmm", java.util.Locale.US)
        return "番茄钟历史-${f.format(java.util.Date(now))}.csv"
    }
}
