package com.pomodoro.paper.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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

@Entity(tableName = "sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val taskNameSnapshot: String,
    val colorSnapshot: Int? = null,
    val startedAt: Long,
    val endedAt: Long = 0,
    val plannedFocusSec: Int,
    val actualFocusSec: Int = 0,
    val status: String = "active",
    val leaveCount: Int = 0,
    val leaveSec: Int = 0,
    val cyclePosition: Int = 1,
)

@Entity(tableName = "sound_combos")
data class SoundComboEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val tracks: String,
    val createdAt: Long = 0,
)

@Entity(tableName = "block_rules", primaryKeys = ["packageName", "listType"])
data class BlockRuleEntity(
    val packageName: String,
    val listType: String,
)

@Entity(tableName = "active_session")
data class ActiveSessionEntity(
    @PrimaryKey val id: Int = 1,
    val state: String,
    val phase: String,
    val sessionId: Long = 0,
    val taskId: Long = 0,
    val taskName: String = "",
    val colorIndex: Int? = null,
    val plannedSec: Int = 0,
    val elapsedAccumSec: Int = 0,
    val runningSinceElapsed: Long = 0,
    val pauseStartedAtElapsed: Long = 0,
    val cyclePosition: Int = 1,
    val cycleTotal: Int = 4,
    val leaveCount: Int = 0,
    val leaveSec: Int = 0,
    val leaveStartedAtElapsed: Long = 0,
    val heartbeatAt: Long = 0,
    val startedAtWall: Long = 0,
    val cfgFocusMin: Int = 25,
    val cfgShortMin: Int = 5,
    val cfgLongMin: Int = 15,
    val cfgLongEvery: Int = 4,
    val cfgAutoStart: Boolean = false,
    val tracksJson: String = "[]",
    val restTracksJson: String = "[]",
    val pauseNoticeSent: Boolean = false,
    val bootCount: Int = 0,
)
