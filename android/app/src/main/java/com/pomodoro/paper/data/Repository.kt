package com.pomodoro.paper.data

import com.pomodoro.paper.domain.TimerConfig
import com.pomodoro.paper.domain.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class Repository(private val db: AppDatabase) {

    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = false
    }

    val tasks: Flow<List<TaskEntity>> = db.taskDao().observeAll()
    val sessions: Flow<List<FocusSessionEntity>> = db.sessionDao().observeAll()
    val combos: Flow<List<SoundComboEntity>> = db.comboDao().observeAll()
    val blockRules: Flow<List<BlockRuleEntity>> = db.blockRuleDao().observeAll()

    /* ---------- JSON 帮助 ---------- */

    fun tracksToJson(tracks: List<Track>): String = json.encodeToString(tracks)

    fun parseTracks(text: String?): List<Track> {
        if (text.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<Track>>(text) }.getOrDefault(emptyList())
    }

    fun timerToJson(cfg: TimerConfig): String = json.encodeToString(cfg)

    fun parseTimer(text: String?): TimerConfig? {
        if (text.isNullOrBlank()) return null
        return runCatching { json.decodeFromString<TimerConfig>(text) }.getOrNull()
    }

    /* ---------- 任务 ---------- */

    suspend fun getAllTasks(): List<TaskEntity> = db.taskDao().getAll()

    suspend fun getTask(id: Long): TaskEntity? = db.taskDao().getById(id)

    suspend fun findActiveTaskByName(name: String): TaskEntity? = db.taskDao().findActiveByName(name)

    suspend fun createTask(
        name: String,
        colorIndex: Int? = null,
        note: String? = null,
        timerOverride: String? = null,
        defaultTracks: String = "[]",
    ): Long {
        val now = System.currentTimeMillis()
        val top = (db.taskDao().minSortOrder() ?: 0) - 1
        return db.taskDao().insert(
            TaskEntity(
                name = name,
                colorIndex = colorIndex,
                note = note?.takeIf { it.isNotBlank() },
                timerOverride = timerOverride,
                defaultTracks = defaultTracks,
                sortOrder = top,
                createdAt = now,
                updatedAt = now,
            ),
        )
    }

    /** 找到未删除同名任务（含归档）；不存在则自动入库并插入顶部。 */
    suspend fun ensureTaskForName(name: String): TaskEntity {
        db.taskDao().findActiveByName(name)?.let { return it }
        val id = createTask(name)
        return db.taskDao().getById(id)!!
    }

    suspend fun updateTask(task: TaskEntity) {
        db.taskDao().update(task.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun setArchived(task: TaskEntity, archived: Boolean) {
        db.taskDao().update(task.copy(isArchived = archived, updatedAt = System.currentTimeMillis()))
    }

    suspend fun softDeleteTask(id: Long) {
        val t = db.taskDao().getById(id) ?: return
        db.taskDao().update(t.copy(isDeleted = true, updatedAt = System.currentTimeMillis()))
    }

    suspend fun reorderTasks(orderedIds: List<Long>) {
        val all = db.taskDao().getAll().associateBy { it.id }
        orderedIds.forEachIndexed { index, id ->
            all[id]?.let { t ->
                if (t.sortOrder != index) db.taskDao().update(t.copy(sortOrder = index))
            }
        }
    }

    suspend fun touchTaskFocused(taskId: Long, at: Long) {
        val t = db.taskDao().getById(taskId) ?: return
        db.taskDao().update(t.copy(lastFocusedAt = at))
    }

    /* ---------- 会话 ---------- */

    suspend fun getAllSessions(): List<FocusSessionEntity> = db.sessionDao().getAll()

    suspend fun getSession(id: Long): FocusSessionEntity? = db.sessionDao().getById(id)

    suspend fun insertSession(s: FocusSessionEntity): Long = db.sessionDao().insert(s)

    suspend fun updateSession(s: FocusSessionEntity) = db.sessionDao().update(s)

    suspend fun deleteSession(id: Long) = db.sessionDao().deleteById(id)

    suspend fun clearSessions() = db.sessionDao().clear()

    /* ---------- 组合 ---------- */

    suspend fun getAllCombos(): List<SoundComboEntity> = db.comboDao().getAll()

    suspend fun insertCombo(name: String, tracks: List<Track>): Long =
        db.comboDao().insert(
            SoundComboEntity(
                name = name.take(12),
                tracks = tracksToJson(tracks.take(3)),
                createdAt = System.currentTimeMillis(),
            ),
        )

    suspend fun deleteCombo(id: Long) = db.comboDao().deleteById(id)

    suspend fun clearCombos() = db.comboDao().clear()

    /* ---------- 封锁名单 ---------- */

    suspend fun getAllBlockRules(): List<BlockRuleEntity> = db.blockRuleDao().getAll()

    suspend fun setBlockRule(pkg: String, listType: String, selected: Boolean) {
        if (selected) db.blockRuleDao().insert(BlockRuleEntity(pkg, listType))
        else db.blockRuleDao().delete(pkg, listType)
    }

    suspend fun clearBlockRules() = db.blockRuleDao().clear()

    /* ---------- 进行中快照 ---------- */

    suspend fun getActive(): ActiveSessionEntity? = db.activeSessionDao().get()

    suspend fun saveActive(a: ActiveSessionEntity) = db.activeSessionDao().save(a)

    suspend fun clearActive() = db.activeSessionDao().clear()

    /* ---------- 全量覆盖（导入） ---------- */

    suspend fun replaceAll(
        newTasks: List<TaskEntity>,
        newSessions: List<FocusSessionEntity>,
        newCombos: List<SoundComboEntity>,
        newRules: List<BlockRuleEntity>,
    ) {
        withContext(Dispatchers.IO) {
            // clearAllTables 是阻塞 API，必须在后台线程执行
            db.clearAllTables()
            // 保持原 id 写入，历史关联不断
            newTasks.forEach { db.taskDao().insert(it) }
            newSessions.forEach { db.sessionDao().insert(it) }
            newCombos.forEach { db.comboDao().insert(it) }
            newRules.forEach { db.blockRuleDao().insert(it) }
        }
    }
}
