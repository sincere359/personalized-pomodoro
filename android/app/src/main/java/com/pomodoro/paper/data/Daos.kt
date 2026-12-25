package com.pomodoro.paper.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE isDeleted = 0 ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY sortOrder ASC, id ASC")
    suspend fun getAll(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: Long): TaskEntity?

    @Query("SELECT * FROM tasks WHERE isDeleted = 0 AND name = :name LIMIT 1")
    suspend fun findActiveByName(name: String): TaskEntity?

    @Query("SELECT MIN(sortOrder) FROM tasks WHERE isDeleted = 0")
    suspend fun minSortOrder(): Int?

    @Insert
    suspend fun insert(task: TaskEntity): Long

    @Update
    suspend fun update(task: TaskEntity)

    @Query("DELETE FROM tasks")
    suspend fun clear()
}

@Dao
interface SessionDao {
    @Query("SELECT * FROM sessions ORDER BY startedAt DESC, id DESC")
    fun observeAll(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM sessions ORDER BY startedAt DESC, id DESC")
    suspend fun getAll(): List<FocusSessionEntity>

    @Query("SELECT * FROM sessions WHERE id = :id")
    suspend fun getById(id: Long): FocusSessionEntity?

    @Insert
    suspend fun insert(session: FocusSessionEntity): Long

    @Update
    suspend fun update(session: FocusSessionEntity)

    @Query("DELETE FROM sessions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM sessions")
    suspend fun clear()
}

@Dao
interface ComboDao {
    @Query("SELECT * FROM sound_combos ORDER BY createdAt ASC, id ASC")
    fun observeAll(): Flow<List<SoundComboEntity>>

    @Query("SELECT * FROM sound_combos ORDER BY createdAt ASC, id ASC")
    suspend fun getAll(): List<SoundComboEntity>

    @Insert
    suspend fun insert(combo: SoundComboEntity): Long

    @Query("DELETE FROM sound_combos WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM sound_combos")
    suspend fun clear()
}

@Dao
interface BlockRuleDao {
    @Query("SELECT * FROM block_rules")
    fun observeAll(): Flow<List<BlockRuleEntity>>

    @Query("SELECT * FROM block_rules")
    suspend fun getAll(): List<BlockRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: BlockRuleEntity)

    @Query("DELETE FROM block_rules WHERE packageName = :pkg AND listType = :type")
    suspend fun delete(pkg: String, type: String)

    @Query("DELETE FROM block_rules")
    suspend fun clear()
}

@Dao
interface ActiveSessionDao {
    @Query("SELECT * FROM active_session WHERE id = 1")
    suspend fun get(): ActiveSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(session: ActiveSessionEntity)

    @Query("DELETE FROM active_session")
    suspend fun clear()
}
