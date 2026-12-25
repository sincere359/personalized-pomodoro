package com.pomodoro.paper.service

import android.app.AlarmManager
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import com.pomodoro.paper.MainActivity
import com.pomodoro.paper.data.ActiveSessionEntity
import com.pomodoro.paper.data.FocusSessionEntity
import com.pomodoro.paper.data.Prefs
import com.pomodoro.paper.data.Repository
import com.pomodoro.paper.data.SettingsState
import com.pomodoro.paper.data.SoundComboEntity
import com.pomodoro.paper.data.TaskEntity
import com.pomodoro.paper.domain.HomeTimerConfig
import com.pomodoro.paper.domain.PendingEnd
import com.pomodoro.paper.domain.Phase
import com.pomodoro.paper.domain.RunState
import com.pomodoro.paper.domain.Stats
import com.pomodoro.paper.domain.Track
import com.pomodoro.paper.domain.dayKey
import com.pomodoro.paper.domain.ensureContrast
import com.pomodoro.paper.domain.formatClock
import com.pomodoro.paper.domain.formatTimeHM
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlin.math.ceil
import kotlin.math.roundToInt

data class SessionUi(
    val active: Boolean = false,
    val state: RunState = RunState.FOCUS,
    val phase: Phase = Phase.FOCUS,
    val taskId: Long = 0,
    val taskName: String = "",
    val colorIndex: Int? = null,
    val roundPos: Int = 1,
    val roundTotal: Int = 4,
    val plannedSec: Int = 1500,
    val remainSec: Int = 1500,
    val elapsedSec: Int = 0,
    val paused: Boolean = false,
    val leaveCount: Int = 0,
    val leaveSec: Int = 0,
    val tracks: List<Track> = emptyList(),
    val restTracks: List<Track> = emptyList(),
    val audioPaused: Boolean = false,
    val autoTip: String? = null,
    val pending: PendingEnd? = null,
    val abnormalTip: String? = null,
) {
    val isBreak: Boolean get() = phase == Phase.SHORT_BREAK || phase == Phase.LONG_BREAK
}

/**
 * 会话状态机与计时核心：单一进程内实例，Activity 与 Service 共用。
 * 计时基准 SystemClock.elapsedRealtime()；所有状态变化立即落盘 ActiveSession，60 秒心跳。
 */
class SessionManager(
    private val app: Context,
    private val repo: Repository,
    private val prefs: Prefs,
    private val scope: CoroutineScope,
) : BlockerListener {

    private val audio = AudioEngine(app, scope)
    private val detector = ForegroundDetector(app)
    private val overlay = OverlayController(app) { onOverlayReturn() }
    private val notif = NotificationHelper(app).also { it.ensureChannels() }
    private val blocker = BlockerEngine(app, detector, overlay, scope, { blockerConfig() }, this)
    private val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private val _ui = MutableStateFlow(SessionUi())
    val ui: StateFlow<SessionUi> = _ui

    @Volatile
    private var current: ActiveSessionEntity? = null

    @Volatile
    private var settings: SettingsState = SettingsState()

    @Volatile
    private var allowSet: Set<String> = emptySet()

    @Volatile
    private var restrictSet: Set<String> = emptySet()

    private var tickerJob: Job? = null
    private var serviceAttached = false
    private var alarmIntent: PendingIntent? = null
    private var lastNotifRemain = -1

    init {
        audio.onInterrupted = {
            scope.launch { _ui.update { it.copy(audioPaused = true) } }
        }
        audio.onResumed = {
            scope.launch {
                _ui.update { it.copy(audioPaused = false) }
                notif.cancelAudioPaused()
            }
        }
        audio.onNoisy = {
            scope.launch {
                _ui.update { it.copy(audioPaused = true) }
                if (current != null) notif.notifyAudioPaused()
            }
        }
        scope.launch {
            prefs.flow.collect { st ->
                settings = st
                onSettingsChanged(st)
            }
        }
        scope.launch {
            repo.blockRules.collect { rules ->
                allowSet = rules.filter { it.listType == "allow" }.map { it.packageName }.toSet()
                restrictSet = rules.filter { it.listType == "restrict" }.map { it.packageName }.toSet()
            }
        }
    }

    /* ================= 生命周期 ================= */

    fun onServiceCreated() {
        serviceAttached = true
    }

    fun onServiceStart(action: String) {
        scope.launch {
            serviceAttached = true
            if (current == null) restoreFromDisk()
            when (action) {
                PomodoroService.ACTION_PAUSE -> pause()
                PomodoroService.ACTION_RESUME -> resume()
                PomodoroService.ACTION_ABANDON -> openMainForAbandon()
                PomodoroService.ACTION_SKIP_BREAK -> skipBreak()
                PomodoroService.ACTION_START_BREAK -> startBreakFromPending()
                PomodoroService.ACTION_START_NEXT -> startNextFromPending()
                PomodoroService.ACTION_SKIP_BREAK_FROM_END -> skipBreakFromPending()
                PomodoroService.ACTION_LATER -> laterFromPending()
                PomodoroService.ACTION_RESUME_AUDIO -> resumeAudio()
                PomodoroService.ACTION_ALARM_FIRED -> onAlarmFired()
                else -> Unit
            }
            if (current == null && _ui.value.pending == null) {
                notif.cancelTimer()
                app.stopService(Intent(app, PomodoroService::class.java))
            } else {
                updateNotification()
            }
        }
    }

    fun onServiceDestroyed() {
        serviceAttached = false
        tickerJob?.cancel()
        tickerJob = null
        blocker.stop()
        audio.stopAll(0)
        overlay.hide()
        cancelAlarm()
        Log.i(TAG, "service destroyed")
    }

    /** Activity 冷启动时调用：服务未运行但磁盘残留会话 → 按放弃补记。 */
    fun onMainActivityColdStart() {
        scope.launch {
            val snap = prefs.snapshot()
            settings = snap
            val pending = decodePending(snap.pendingEnd)
            if (pending != null && _ui.value.pending == null) {
                _ui.update { it.copy(pending = pending) }
            }
            if (!serviceAttached && current == null) {
                val residual = repo.getActive()
                if (residual != null) {
                    abnormalRecover(residual)
                }
            }
        }
    }

    private suspend fun restoreFromDisk() {
        val a = repo.getActive()
        if (a == null) {
            val snap = prefs.snapshot()
            settings = snap
            val p = decodePending(snap.pendingEnd)
            if (p != null) {
                _ui.update { it.copy(pending = p) }
                updateNotification()
            }
            return
        }
        if (a.bootCount != 0 && a.bootCount != currentBootCount()) {
            abnormalRecover(a)
            return
        }
        current = a
        restoreUiFromActive(a)
        startRuntime()
        Log.i(TAG, "restored session state=${a.state} phase=${a.phase} elapsed=${a.elapsedAccumSec}")
    }

    private suspend fun abnormalRecover(a: ActiveSessionEntity) {
        if (a.phase == "focus") {
            repo.getSession(a.sessionId)?.let { s ->
                if (s.status == "active") {
                    repo.updateSession(
                        s.copy(
                            status = "abandoned",
                            actualFocusSec = a.elapsedAccumSec.coerceAtLeast(0),
                            endedAt = System.currentTimeMillis(),
                            leaveCount = a.leaveCount,
                            leaveSec = a.leaveSec,
                        ),
                    )
                }
            }
            _ui.update { it.copy(active = false, abnormalTip = "上次专注未正常结束，已记为放弃") }
        } else if (a.phase == "longBreak") {
            prefs.setCycleDone(0)
        }
        current = null
        repo.clearActive()
        tickerJob?.cancel()
        tickerJob = null
        blocker.stop()
        audio.stopAll(0)
        overlay.hide()
        cancelAlarm()
        if (_ui.value.pending == null) notif.cancelTimer()
        Log.i(TAG, "abnormal recovered phase=${a.phase} elapsed=${a.elapsedAccumSec}")
    }

    private fun restoreUiFromActive(a: ActiveSessionEntity) {
        val nowElapsed = SystemClock.elapsedRealtime()
        val remain = remainSecOf(a, nowElapsed)
        val paused = a.state == "focusPaused" || a.state == "breakPaused"
        _ui.update {
            SessionUi(
                active = true,
                state = when (a.state) {
                    "focus" -> RunState.FOCUS
                    "focusPaused" -> RunState.FOCUS_PAUSED
                    "breakPaused" -> RunState.BREAK_PAUSED
                    else -> RunState.BREAK
                },
                phase = when (a.phase) {
                    "shortBreak" -> Phase.SHORT_BREAK
                    "longBreak" -> Phase.LONG_BREAK
                    else -> Phase.FOCUS
                },
                taskId = a.taskId,
                taskName = a.taskName,
                colorIndex = a.colorIndex,
                roundPos = a.cyclePosition,
                roundTotal = a.cycleTotal,
                plannedSec = a.plannedSec,
                remainSec = remain,
                elapsedSec = (a.plannedSec - remain).coerceAtLeast(0),
                paused = paused,
                leaveCount = a.leaveCount,
                leaveSec = a.leaveSec + leaveDisplaySec(a, nowElapsed),
                tracks = repo.parseTracks(a.tracksJson),
                restTracks = repo.parseTracks(a.restTracksJson),
            )
        }
    }

    /* ================= 计时辅助 ================= */

    private fun currentBootCount(): Int = try {
        Settings.Global.getInt(app.contentResolver, "boot_count", 0)
    } catch (_: Exception) {
        0
    }

    private fun elapsedSecOf(a: ActiveSessionEntity, nowElapsed: Long = SystemClock.elapsedRealtime()): Double {
        val extra = if (a.runningSinceElapsed > 0 && nowElapsed >= a.runningSinceElapsed) {
            (nowElapsed - a.runningSinceElapsed) / 1000.0
        } else 0.0
        return a.elapsedAccumSec + extra
    }

    private fun remainSecOf(a: ActiveSessionEntity, nowElapsed: Long = SystemClock.elapsedRealtime()): Int {
        return ceil(a.plannedSec - elapsedSecOf(a, nowElapsed)).toInt().coerceAtLeast(0)
    }

    private fun leaveDisplaySec(a: ActiveSessionEntity, nowElapsed: Long): Int {
        return if (a.leaveStartedAtElapsed > 0 && nowElapsed >= a.leaveStartedAtElapsed) {
            ((nowElapsed - a.leaveStartedAtElapsed) / 1000).toInt().coerceAtLeast(0)
        } else 0
    }

    private fun accentHex(): String {
        val bg = if (isDarkTheme()) "#181613" else "#F5F0E6"
        return ensureContrast(settings.accent, bg, 3.0)
    }

    private fun isDarkTheme(): Boolean {
        return when (settings.theme) {
            "dark" -> true
            "light" -> false
            else -> (app.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES
        }
    }

    /* ================= 开始专注 ================= */

    suspend fun startFocusFromHome(taskName: String, config: HomeTimerConfig, tracks: List<Track>) {
        val name = taskName.trim()
        if (name.isEmpty()) return
        val task = repo.ensureTaskForName(name)
        val timerJson = repo.json.encodeToString(config)
        prefs.setLastTimer(timerJson)
        prefs.setLastTracks(repo.tracksToJson(tracks))
        beginFocus(task, config.focusMin, config.shortMin, config.longMin, config.longEvery, config.autoStart, tracks)
    }

    suspend fun startFocusFromTask(task: TaskEntity, config: HomeTimerConfig, tracks: List<Track>) {
        val timerJson = repo.json.encodeToString(config)
        prefs.setLastTimer(timerJson)
        prefs.setLastTracks(repo.tracksToJson(tracks))
        beginFocus(task, config.focusMin, config.shortMin, config.longMin, config.longEvery, config.autoStart, tracks)
    }

    private suspend fun beginFocus(
        task: TaskEntity,
        focusMin: Int,
        shortMin: Int,
        longMin: Int,
        longEvery: Int,
        autoStart: Boolean,
        tracks: List<Track>,
        autoTip: String? = null,
    ) {
        val now = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        val snap = prefs.snapshot()
        val cycleDone = snap.cycleDone
        val roundPos = com.pomodoro.paper.domain.TimerRules.roundPosition(cycleDone, longEvery)
        val sessionId = repo.insertSession(
            FocusSessionEntity(
                taskId = task.id,
                taskNameSnapshot = task.name,
                colorSnapshot = task.colorIndex,
                startedAt = now,
                plannedFocusSec = focusMin * 60,
                actualFocusSec = 0,
                status = "active",
                cyclePosition = roundPos,
            ),
        )
        repo.touchTaskFocused(task.id, now)
        val a = ActiveSessionEntity(
            id = 1,
            state = "focus",
            phase = "focus",
            sessionId = sessionId,
            taskId = task.id,
            taskName = task.name,
            colorIndex = task.colorIndex,
            plannedSec = focusMin * 60,
            elapsedAccumSec = 0,
            runningSinceElapsed = nowElapsed,
            pauseStartedAtElapsed = 0,
            cyclePosition = roundPos,
            cycleTotal = longEvery,
            leaveCount = 0,
            leaveSec = 0,
            leaveStartedAtElapsed = 0,
            heartbeatAt = now,
            startedAtWall = now,
            cfgFocusMin = focusMin,
            cfgShortMin = shortMin,
            cfgLongMin = longMin,
            cfgLongEvery = longEvery,
            cfgAutoStart = autoStart,
            tracksJson = repo.tracksToJson(tracks),
            restTracksJson = "[]",
            pauseNoticeSent = false,
            bootCount = currentBootCount(),
        )
        current = a
        repo.saveActive(a)
        prefs.setPendingEnd("")
        _ui.update {
            SessionUi(
                active = true,
                state = RunState.FOCUS,
                phase = Phase.FOCUS,
                taskId = a.taskId,
                taskName = a.taskName,
                colorIndex = a.colorIndex,
                roundPos = roundPos,
                roundTotal = longEvery,
                plannedSec = a.plannedSec,
                remainSec = a.plannedSec,
                elapsedSec = 0,
                paused = false,
                tracks = tracks,
                autoTip = autoTip,
            )
        }
        ensureService()
        startRuntime()
        if (autoTip != null) scheduleClearTip()
        Log.i(TAG, "focus start task=${task.name} min=$focusMin pos=$roundPos/$longEvery")
    }

    /* ================= 运行时控制 ================= */

    private fun startRuntime() {
        val a = current ?: return
        startTicker()
        val running = a.state == "focus" || a.state == "break"
        if (running) {
            val tracks = if (a.phase == "focus") repo.parseTracks(a.tracksJson) else repo.parseTracks(a.restTracksJson)
            if (tracks.isNotEmpty()) audio.playTracks(tracks) else audio.stopAll(0)
            scheduleAlarmForCurrent()
        } else {
            audio.stopAll(0)
            cancelAlarm()
        }
        if (a.state == "focus") blocker.start() else blocker.stop()
        updateNotification()
    }

    private fun startTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            var lastHeartbeat = SystemClock.elapsedRealtime()
            var lastShown = -1
            while (isActive) {
                val a = current ?: break
                val nowElapsed = SystemClock.elapsedRealtime()
                val elapsed = elapsedSecOf(a, nowElapsed)
                val remain = ceil(a.plannedSec - elapsed).toInt().coerceAtLeast(0)
                val running = a.state == "focus" || a.state == "break"
                if (running && elapsed >= a.plannedSec) {
                    finishSegment()
                    break
                }
                if (!running && a.pauseStartedAtElapsed > 0 && !a.pauseNoticeSent &&
                    nowElapsed - a.pauseStartedAtElapsed >= 30 * 60 * 1000L
                ) {
                    val upd = a.copy(pauseNoticeSent = true)
                    current = upd
                    repo.saveActive(upd)
                    notif.notifyPauseReminder()
                }
                if (nowElapsed - lastHeartbeat >= 60_000L) {
                    lastHeartbeat = nowElapsed
                    val cur = current ?: break
                    val e = elapsedSecOf(cur, nowElapsed).toInt()
                    val upd = if (cur.runningSinceElapsed > 0) {
                        cur.copy(elapsedAccumSec = e, runningSinceElapsed = nowElapsed, heartbeatAt = System.currentTimeMillis())
                    } else {
                        cur.copy(heartbeatAt = System.currentTimeMillis())
                    }
                    current = upd
                    repo.saveActive(upd)
                }
                if (remain != lastShown) {
                    lastShown = remain
                    val leaveSec = a.leaveSec + leaveDisplaySec(a, nowElapsed)
                    _ui.update {
                        it.copy(
                            remainSec = remain,
                            elapsedSec = (a.plannedSec - remain).coerceAtLeast(0),
                            leaveSec = leaveSec,
                            paused = !running,
                        )
                    }
                    updateNotificationThrottled(remain)
                }
                delay(200)
            }
        }
    }

    private fun updateNotificationThrottled(remain: Int) {
        if (remain == lastNotifRemain) return
        lastNotifRemain = remain
        updateNotification()
    }

    private fun scheduleClearTip() {
        scope.launch {
            delay(2000)
            _ui.update { it.copy(autoTip = null) }
        }
    }

    fun clearAbnormalTip() {
        _ui.update { it.copy(abnormalTip = null) }
    }

    fun clearAutoTip() {
        _ui.update { it.copy(autoTip = null) }
    }

    private fun ensureService() {
        try {
            ContextCompat.startForegroundService(
                app,
                Intent(app, PomodoroService::class.java).setAction(PomodoroService.ACTION_START),
            )
        } catch (e: Exception) {
            Log.w(TAG, "start service failed", e)
        }
    }

    /* ================= 暂停 / 继续 / 放弃 / 跳过 ================= */

    suspend fun pause() {
        val a = current ?: return
        if (a.phase == "focus" && settings.strict) return
        if (a.state != "focus" && a.state != "break") return
        val nowElapsed = SystemClock.elapsedRealtime()
        val elapsed = elapsedSecOf(a, nowElapsed).toInt()
        val upd = a.copy(
            state = if (a.state == "focus") "focusPaused" else "breakPaused",
            elapsedAccumSec = elapsed,
            runningSinceElapsed = 0,
            pauseStartedAtElapsed = nowElapsed,
            pauseNoticeSent = false,
            heartbeatAt = System.currentTimeMillis(),
        )
        current = upd
        repo.saveActive(upd)
        blocker.stop()
        audio.stopAll(1500)
        cancelAlarm()
        _ui.update { it.copy(paused = true, state = if (upd.state == "focusPaused") RunState.FOCUS_PAUSED else RunState.BREAK_PAUSED, remainSec = (upd.plannedSec - elapsed).coerceAtLeast(0)) }
        updateNotification()
        Log.i(TAG, "paused elapsed=$elapsed")
    }

    suspend fun resume() {
        val a = current ?: return
        if (a.state != "focusPaused" && a.state != "breakPaused") return
        val nowElapsed = SystemClock.elapsedRealtime()
        val upd = a.copy(
            state = if (a.state == "focusPaused") "focus" else "break",
            runningSinceElapsed = nowElapsed,
            pauseStartedAtElapsed = 0,
            pauseNoticeSent = false,
            heartbeatAt = System.currentTimeMillis(),
        )
        current = upd
        repo.saveActive(upd)
        if (upd.state == "focus") blocker.start()
        val tracks = if (upd.phase == "focus") repo.parseTracks(upd.tracksJson) else repo.parseTracks(upd.restTracksJson)
        if (tracks.isNotEmpty()) audio.playTracks(tracks) else audio.stopAll(0)
        scheduleAlarmForCurrent()
        _ui.update { it.copy(paused = false, state = if (upd.state == "focus") RunState.FOCUS else RunState.BREAK) }
        updateNotification()
        Log.i(TAG, "resumed state=${upd.state}")
    }

    suspend fun abandon() {
        val a = current ?: return
        if (a.phase != "focus") return
        val nowElapsed = SystemClock.elapsedRealtime()
        blocker.endLeaveNow()
        val elapsed = elapsedSecOf(a, nowElapsed).roundToInt().coerceAtLeast(0)
        val extraLeave = leaveDisplaySec(a, nowElapsed)
        val leaveSec = a.leaveSec + extraLeave
        repo.getSession(a.sessionId)?.let { s ->
            repo.updateSession(
                s.copy(
                    status = "abandoned",
                    actualFocusSec = elapsed,
                    endedAt = System.currentTimeMillis(),
                    leaveCount = a.leaveCount,
                    leaveSec = leaveSec,
                ),
            )
        }
        current = null
        repo.clearActive()
        stopRuntime()
        prefs.setPendingEnd("")
        _ui.update { SessionUi() }
        stopServiceIfIdle()
        Log.i(TAG, "abandoned actualSec=$elapsed leaveCount=${a.leaveCount} leaveSec=$leaveSec")
    }

    suspend fun skipBreak() {
        val a = current ?: return
        if (a.phase == "focus") return
        val wasLong = a.phase == "longBreak"
        val autoStart = a.cfgAutoStart
        if (wasLong) prefs.setCycleDone(0)
        current = null
        repo.clearActive()
        stopRuntime()
        prefs.setPendingEnd("")
        if (autoStart) {
            val task = repo.getTask(a.taskId) ?: repo.ensureTaskForName(a.taskName)
            val cfg = TimerCfg(a.cfgFocusMin, a.cfgShortMin, a.cfgLongMin, a.cfgLongEvery)
            beginFocus(
                task, cfg.focus, cfg.short, cfg.long, cfg.every, true,
                repo.parseTracks(a.tracksJson), autoTip = "已自动开始下一个番茄",
            )
        } else {
            _ui.update { SessionUi() }
            stopServiceIfIdle()
        }
        Log.i(TAG, "break skipped wasLong=$wasLong")
    }

    private data class TimerCfg(val focus: Int, val short: Int, val long: Int, val every: Int)

    private suspend fun finishSegment() {
        val a = current ?: return
        val now = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        blocker.endLeaveNow()
        val extraLeave = leaveDisplaySec(a, nowElapsed)
        val leaveSec = a.leaveSec + extraLeave
        val snap = prefs.snapshot()
        if (a.phase == "focus") {
            repo.getSession(a.sessionId)?.let { s ->
                repo.updateSession(
                    s.copy(
                        status = "completed",
                        actualFocusSec = a.plannedSec,
                        endedAt = now,
                        leaveCount = a.leaveCount,
                        leaveSec = leaveSec,
                    ),
                )
            }
            val newCycleDone = snap.cycleDone + 1
            prefs.setCycleDone(newCycleDone)
            val sessions = repo.getAllSessions()
            val todayDone = Stats.todayStats(sessions, now).completed
            val todayKey = dayKey(now)
            val goalHit = com.pomodoro.paper.domain.TimerRules.goalJustReached(
                snap.goalOn, todayDone, snap.goal, snap.goalCelebratedDay, todayKey,
            )
            if (goalHit) prefs.setGoalCelebratedDay(todayKey)
            val isLong = com.pomodoro.paper.domain.TimerRules.isLongBreakAfter(newCycleDone, a.cfgLongEvery)
            val posInCycle = com.pomodoro.paper.domain.TimerRules.positionInCycleAfter(newCycleDone, a.cfgLongEvery)
            val pending = PendingEnd(
                kind = "focusDone",
                taskId = a.taskId,
                taskName = a.taskName,
                colorIndex = a.colorIndex,
                focusMin = a.cfgFocusMin,
                leaveCount = a.leaveCount,
                leaveSec = leaveSec,
                isLong = isLong,
                goalHit = goalHit,
                goal = snap.goal,
                doneToday = todayDone,
                nextFocusMin = a.cfgFocusMin,
                breakMin = if (isLong) a.cfgLongMin else a.cfgShortMin,
                completedInCycle = if (isLong) a.cfgLongEvery else posInCycle,
                longEvery = a.cfgLongEvery,
                focusTracks = repo.parseTracks(a.tracksJson),
                shortMin = a.cfgShortMin,
                longMin = a.cfgLongMin,
                autoStart = a.cfgAutoStart,
            )
            current = null
            repo.clearActive()
            tickerJob?.cancel()
            tickerJob = null
            blocker.stop()
            cancelAlarm()
            overlay.hide()
            audio.stopAll(1500)
            audio.playAlert(snap.alertSound)
            if (snap.vibrate) audio.vibrate()
            if (a.cfgAutoStart) {
                startBreakInternal(pending, if (isLong) "已自动开始长休" else "已自动开始短休")
            } else {
                savePending(pending)
                _ui.update { SessionUi(pending = pending) }
                updateNotification()
            }
            Log.i(TAG, "focus complete cycleDone=$newCycleDone isLong=$isLong goalHit=$goalHit leave=${a.leaveCount}/$leaveSec")
        } else {
            if (a.phase == "longBreak") prefs.setCycleDone(0)
            val pending = PendingEnd(
                kind = "breakDone",
                taskId = a.taskId,
                taskName = a.taskName,
                colorIndex = a.colorIndex,
                focusMin = a.cfgFocusMin,
                nextFocusMin = a.cfgFocusMin,
                breakMin = if (a.phase == "longBreak") a.cfgLongMin else a.cfgShortMin,
                completedInCycle = a.cyclePosition,
                longEvery = a.cfgLongEvery,
                focusTracks = repo.parseTracks(a.tracksJson),
                shortMin = a.cfgShortMin,
                longMin = a.cfgLongMin,
                autoStart = a.cfgAutoStart,
            )
            current = null
            repo.clearActive()
            tickerJob?.cancel()
            tickerJob = null
            blocker.stop()
            cancelAlarm()
            overlay.hide()
            audio.stopAll(1500)
            audio.playAlert(snap.alertSound)
            if (snap.vibrate) audio.vibrate()
            if (a.cfgAutoStart) {
                startFocusInternal(pending, "已自动开始下一个番茄")
            } else {
                savePending(pending)
                _ui.update { SessionUi(pending = pending) }
                updateNotification()
            }
            Log.i(TAG, "break complete phase=${a.phase}")
        }
    }

    private fun stopRuntime() {
        tickerJob?.cancel()
        tickerJob = null
        blocker.stop()
        audio.stopAll(1500)
        cancelAlarm()
        overlay.hide()
    }

    private fun stopServiceIfIdle() {
        if (current == null && _ui.value.pending == null) {
            notif.cancelTimer()
            try {
                app.stopService(Intent(app, PomodoroService::class.java))
            } catch (_: Exception) {
            }
        }
    }

    /* ================= 结束提醒页的下一步 ================= */

    suspend fun startBreakFromPending() {
        val p = _ui.value.pending ?: decodePending(prefs.snapshot().pendingEnd) ?: return
        if (p.kind != "focusDone") return
        startBreakInternal(p, null)
    }

    private suspend fun startBreakInternal(p: PendingEnd, autoTip: String?) {
        val now = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        val snap = prefs.snapshot()
        val isLong = p.isLong
        val combos = repo.getAllCombos()
        val restTracks = restTracksFor(snap.restSound, combos, snap.defaultVol)
        val plannedSec = p.breakMin * 60
        val a = ActiveSessionEntity(
            id = 1,
            state = "break",
            phase = if (isLong) "longBreak" else "shortBreak",
            sessionId = 0,
            taskId = p.taskId,
            taskName = p.taskName,
            colorIndex = p.colorIndex,
            plannedSec = plannedSec,
            elapsedAccumSec = 0,
            runningSinceElapsed = nowElapsed,
            pauseStartedAtElapsed = 0,
            cyclePosition = p.completedInCycle,
            cycleTotal = p.longEvery,
            leaveCount = 0,
            leaveSec = 0,
            leaveStartedAtElapsed = 0,
            heartbeatAt = now,
            startedAtWall = now,
            cfgFocusMin = p.nextFocusMin,
            cfgShortMin = p.shortMin,
            cfgLongMin = p.longMin,
            cfgLongEvery = p.longEvery,
            cfgAutoStart = p.autoStart,
            tracksJson = repo.tracksToJson(p.focusTracks),
            restTracksJson = repo.tracksToJson(restTracks),
            pauseNoticeSent = false,
            bootCount = currentBootCount(),
        )
        current = a
        repo.saveActive(a)
        clearPending()
        _ui.update {
            SessionUi(
                active = true,
                state = RunState.BREAK,
                phase = if (isLong) Phase.LONG_BREAK else Phase.SHORT_BREAK,
                taskId = a.taskId,
                taskName = a.taskName,
                colorIndex = a.colorIndex,
                roundPos = p.completedInCycle,
                roundTotal = p.longEvery,
                plannedSec = plannedSec,
                remainSec = plannedSec,
                paused = false,
                tracks = p.focusTracks,
                restTracks = restTracks,
                autoTip = autoTip,
            )
        }
        ensureService()
        startRuntime()
        if (autoTip != null) scheduleClearTip()
        Log.i(TAG, "break start phase=${a.phase} min=${p.breakMin} restTracks=${restTracks.size}")
    }

    suspend fun startNextFromPending() {
        val p = _ui.value.pending ?: decodePending(prefs.snapshot().pendingEnd) ?: return
        if (p.kind != "breakDone") return
        startFocusInternal(p, null)
    }

    private suspend fun startFocusInternal(p: PendingEnd, autoTip: String?) {
        val task = repo.getTask(p.taskId)?.takeIf { !it.isDeleted } ?: repo.ensureTaskForName(p.taskName)
        beginFocus(
            task,
            p.nextFocusMin,
            p.shortMin,
            p.longMin,
            p.longEvery,
            p.autoStart,
            p.focusTracks,
            autoTip,
        )
    }

    suspend fun skipBreakFromPending() {
        val p = _ui.value.pending ?: decodePending(prefs.snapshot().pendingEnd) ?: return
        if (p.kind != "focusDone") return
        clearPending()
        _ui.update { SessionUi() }
        stopServiceIfIdle()
    }

    suspend fun laterFromPending() {
        val p = _ui.value.pending ?: decodePending(prefs.snapshot().pendingEnd) ?: return
        if (p.kind != "breakDone") return
        clearPending()
        _ui.update { SessionUi() }
        stopServiceIfIdle()
    }

    suspend fun onAlarmFired() {
        val a = current ?: return
        if (a.state == "focus" || a.state == "break") {
            val nowElapsed = SystemClock.elapsedRealtime()
            if (elapsedSecOf(a, nowElapsed) >= a.plannedSec) {
                finishSegment()
            } else {
                scheduleAlarmForCurrent()
            }
        }
    }

    /* ================= 环境音快捷操作 ================= */

    suspend fun setActiveTrackVolume(soundId: String, volume: Int) {
        val a = current ?: return
        val v = volume.coerceIn(0, 100)
        if (a.phase == "focus") {
            val tracks = repo.parseTracks(a.tracksJson).map { if (it.soundId == soundId) it.copy(volume = v) else it }
            val upd = a.copy(tracksJson = repo.tracksToJson(tracks))
            current = upd
            repo.saveActive(upd)
            audio.setVolume(soundId, v)
            _ui.update { it.copy(tracks = tracks) }
        } else {
            val tracks = repo.parseTracks(a.restTracksJson).map { if (it.soundId == soundId) it.copy(volume = v) else it }
            val upd = a.copy(restTracksJson = repo.tracksToJson(tracks))
            current = upd
            repo.saveActive(upd)
            audio.setVolume(soundId, v)
            _ui.update { it.copy(restTracks = tracks) }
        }
    }

    suspend fun removeActiveTrack(soundId: String) {
        val a = current ?: return
        if (a.phase == "focus") {
            val tracks = repo.parseTracks(a.tracksJson).filter { it.soundId != soundId }
            val upd = a.copy(tracksJson = repo.tracksToJson(tracks))
            current = upd
            repo.saveActive(upd)
            audio.removeTrack(soundId)
            _ui.update { it.copy(tracks = tracks) }
        } else {
            val tracks = repo.parseTracks(a.restTracksJson).filter { it.soundId != soundId }
            val upd = a.copy(restTracksJson = repo.tracksToJson(tracks))
            current = upd
            repo.saveActive(upd)
            audio.removeTrack(soundId)
            _ui.update { it.copy(restTracks = tracks) }
        }
    }

    suspend fun applyComboToActive(tracks: List<Track>) {
        val a = current ?: return
        val list = tracks.take(3)
        if (a.phase == "focus") {
            val upd = a.copy(tracksJson = repo.tracksToJson(list))
            current = upd
            repo.saveActive(upd)
            audio.playTracks(list)
            _ui.update { it.copy(tracks = list, audioPaused = false) }
        } else {
            val upd = a.copy(restTracksJson = repo.tracksToJson(list))
            current = upd
            repo.saveActive(upd)
            audio.playTracks(list)
            _ui.update { it.copy(restTracks = list, audioPaused = false) }
        }
        notif.cancelAudioPaused()
    }

    suspend fun muteActive() {
        val a = current ?: return
        if (a.phase == "focus") {
            val upd = a.copy(tracksJson = "[]")
            current = upd
            repo.saveActive(upd)
            audio.stopAll(1500)
            _ui.update { it.copy(tracks = emptyList()) }
        } else {
            val upd = a.copy(restTracksJson = "[]")
            current = upd
            repo.saveActive(upd)
            audio.stopAll(1500)
            _ui.update { it.copy(restTracks = emptyList()) }
        }
    }

    suspend fun setBreakRestSound(soundId: String?) {
        val a = current ?: return
        if (a.phase == "focus") return
        val snap = prefs.snapshot()
        val tracks = if (soundId == null) emptyList() else listOf(Track(soundId, snap.defaultVol))
        val upd = a.copy(restTracksJson = repo.tracksToJson(tracks))
        current = upd
        repo.saveActive(upd)
        if (tracks.isEmpty()) audio.stopAll(1500) else audio.playTracks(tracks)
        _ui.update { it.copy(restTracks = tracks) }
    }

    fun resumeAudio() {
        scope.launch {
            val a = current ?: return@launch
            if (a.state != "focus" && a.state != "break") return@launch
            val tracks = if (a.phase == "focus") repo.parseTracks(a.tracksJson) else repo.parseTracks(a.restTracksJson)
            if (tracks.isEmpty()) return@launch
            if (audio.isPlaying) {
                audio.resume()
            } else {
                audio.playTracks(tracks)
            }
            _ui.update { it.copy(audioPaused = false) }
            notif.cancelAudioPaused()
        }
    }

    fun previewSound(soundId: String, volume: Int) {
        audio.preview(soundId, volume)
    }

    fun stopPreview() {
        audio.stopPreview()
    }

    fun previewAlert(setting: String) {
        audio.playAlert(setting)
    }

    /* ================= 通知 ================= */

    fun buildForegroundNotification(): Notification {
        val a = current
        val s = settings
        if (a != null) {
            return buildTimerNotificationFor(a, s)
        }
        val p = _ui.value.pending
        if (p != null) {
            return buildPendingNotificationFor(p, s)
        }
        return notif.buildTimerNotification("番茄钟", "计时准备中", 0, emptyList())
    }

    fun updateNotification() {
        val a = current
        val s = settings
        if (a != null) {
            notif.notifyTimer(buildTimerNotificationFor(a, s))
        } else {
            val p = _ui.value.pending
            if (p != null) notif.notifyTimer(buildPendingNotificationFor(p, s)) else notif.cancelTimer()
        }
    }

    private fun buildTimerNotificationFor(a: ActiveSessionEntity, s: SettingsState): Notification {
        val remain = remainSecOf(a)
        val progress = ((a.plannedSec - remain) * 100 / a.plannedSec.coerceAtLeast(1)).coerceIn(0, 100)
        val paused = a.state == "focusPaused" || a.state == "breakPaused"
        return when {
            a.phase == "focus" && paused -> notif.buildTimerNotification(
                "专注已暂停 · ${a.taskName}",
                "剩余 ${formatClock(remain)} · 已暂停",
                progress,
                listOf("继续" to PomodoroService.ACTION_RESUME, "放弃" to PomodoroService.ACTION_ABANDON),
            )
            a.phase == "focus" -> {
                val actions = buildList {
                    if (!s.strict) add("暂停" to PomodoroService.ACTION_PAUSE)
                    add("放弃" to PomodoroService.ACTION_ABANDON)
                }
                val endAt = formatTimeHM(System.currentTimeMillis() + remain * 1000L)
                notif.buildTimerNotification(
                    "专注中 · ${a.taskName}",
                    "剩余 ${formatClock(remain)} · 预计 $endAt 结束",
                    progress,
                    actions,
                )
            }
            paused -> notif.buildTimerNotification(
                "${if (a.phase == "longBreak") "长休" else "短休"}已暂停",
                "剩余 ${formatClock(remain)} · 已暂停",
                progress,
                listOf("继续" to PomodoroService.ACTION_RESUME, "跳过休息" to PomodoroService.ACTION_SKIP_BREAK),
            )
            else -> {
                val label = if (a.phase == "longBreak") "长休" else "短休"
                notif.buildTimerNotification(
                    "${label}中 · 剩余 ${formatClock(remain)}",
                    "${a.taskName} · 已完成 ${a.cyclePosition}/${a.cycleTotal} 个番茄",
                    progress,
                    listOf("暂停" to PomodoroService.ACTION_PAUSE, "跳过休息" to PomodoroService.ACTION_SKIP_BREAK),
                )
            }
        }
    }

    private fun buildPendingNotificationFor(p: PendingEnd, s: SettingsState): Notification {
        return if (p.kind == "focusDone") {
            val leaveText = if (p.leaveCount > 0) {
                "本次离开 ${p.leaveCount} 次 · 共 ${formatLeaveDuration(p.leaveSec)}"
            } else {
                "全程专注，没有离开"
            }
            notif.buildPendingNotification(
                "专注完成 · ${p.taskName}",
                leaveText,
                listOf("开始休息" to PomodoroService.ACTION_START_BREAK, "跳过休息" to PomodoroService.ACTION_SKIP_BREAK_FROM_END),
                fullScreen = s.fullscreen,
            )
        } else {
            notif.buildPendingNotification(
                "休息结束",
                "完成下一段专注，继续今天的节奏",
                listOf("开始下一个番茄" to PomodoroService.ACTION_START_NEXT, "稍后" to PomodoroService.ACTION_LATER),
                fullScreen = s.fullscreen,
            )
        }
    }

    private fun formatLeaveDuration(sec: Int): String {
        if (sec < 60) return "$sec 秒"
        val m = sec / 60
        val r = sec % 60
        return if (r > 0) "$m 分 $r 秒" else "$m 分"
    }

    /* ================= 闹钟兜底 ================= */

    private fun scheduleAlarmForCurrent() {
        val a = current ?: return
        if (a.state != "focus" && a.state != "break") return
        val remainMs = (a.plannedSec - elapsedSecOf(a)).coerceAtLeast(0.0).let { (it * 1000).toLong() }
        val triggerAt = System.currentTimeMillis() + remainMs
        val pi = PendingIntent.getBroadcast(
            app, 900,
            Intent(app, AlarmReceiver::class.java).setAction("com.pomodoro.paper.ALARM"),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmIntent = pi
        try {
            if (Build.VERSION.SDK_INT >= 31 && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
            Log.i(TAG, "alarm set in ${remainMs}ms")
        } catch (e: Exception) {
            Log.w(TAG, "alarm set failed", e)
        }
    }

    private fun cancelAlarm() {
        alarmIntent?.let {
            try {
                alarmManager.cancel(it)
            } catch (_: Exception) {
            }
        }
        alarmIntent = null
    }

    /* ================= 遮罩交互 ================= */

    override fun onLeaveStart(nowElapsed: Long) {
        scope.launch {
            val a = current ?: return@launch
            if (a.phase != "focus") return@launch
            val upd = a.copy(leaveCount = a.leaveCount + 1, leaveStartedAtElapsed = nowElapsed)
            current = upd
            repo.saveActive(upd)
            _ui.update { it.copy(leaveCount = upd.leaveCount) }
            Log.i(TAG, "leave start count=${upd.leaveCount}")
        }
    }

    override fun onLeaveEnd(deltaSec: Int) {
        scope.launch {
            val a = current ?: return@launch
            if (a.leaveStartedAtElapsed == 0L && deltaSec == 0) return@launch
            val upd = a.copy(leaveSec = a.leaveSec + deltaSec, leaveStartedAtElapsed = 0)
            current = upd
            repo.saveActive(upd)
            _ui.update { it.copy(leaveSec = upd.leaveSec, leaveCount = upd.leaveCount) }
            Log.i(TAG, "leave end total=${upd.leaveSec}s")
        }
    }

    override fun onOverlayReturn() {
        blocker.endLeaveNow()
        val intent = Intent(app, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            putExtra(MainActivity.EXTRA_OPEN_FOCUS, true)
        }
        app.startActivity(intent)
    }

    private fun openMainForAbandon() {
        val intent = Intent(app, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            putExtra(MainActivity.EXTRA_ABANDON_CONFIRM, true)
        }
        app.startActivity(intent)
    }

    private fun blockerConfig(): BlockerConfig? {
        val a = current ?: return null
        val s = settings
        if (a.state != "focus" || a.phase != "focus" || !s.blockOn) return null
        val nowElapsed = SystemClock.elapsedRealtime()
        return BlockerConfig(
            listMode = s.listMode,
            allow = allowSet,
            restrict = restrictSet,
            taskName = a.taskName,
            roundPos = a.cyclePosition,
            roundTotal = a.cycleTotal,
            remainSec = remainSecOf(a, nowElapsed),
            accentHex = accentHex(),
            leaveCount = a.leaveCount,
            leaveSecDisplay = a.leaveSec + leaveDisplaySec(a, nowElapsed),
        )
    }

    /* ================= 待选择状态 ================= */

    private fun decodePending(raw: String): PendingEnd? {
        if (raw.isBlank()) return null
        return runCatching { repo.json.decodeFromString<PendingEnd>(raw) }.getOrNull()
    }

    private suspend fun savePending(p: PendingEnd) {
        prefs.setPendingEnd(repo.json.encodeToString(p))
        _ui.update { it.copy(pending = p) }
    }

    private suspend fun clearPending() {
        prefs.setPendingEnd("")
        _ui.update { it.copy(pending = null) }
    }

    private fun onSettingsChanged(s: SettingsState) {
        if (current != null || _ui.value.pending != null) {
            updateNotification()
        }
    }

    /* ================= 工具 ================= */

    fun restTracksFor(restSound: String, combos: List<SoundComboEntity>, defaultVol: Int): List<Track> {
        return when {
            restSound.isBlank() || restSound == "none" -> emptyList()
            restSound.startsWith("sound:") -> listOf(Track(restSound.removePrefix("sound:"), defaultVol))
            restSound.startsWith("combo:") -> {
                val id = restSound.removePrefix("combo:").toLongOrNull()
                combos.firstOrNull { it.id == id }?.let { repo.parseTracks(it.tracks) } ?: emptyList()
            }
            else -> emptyList()
        }
    }

    companion object {
        private const val TAG = "SessionManager"
    }
}
