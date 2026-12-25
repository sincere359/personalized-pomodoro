package com.pomodoro.paper.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class SettingsState(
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
    val onboardingDone: Boolean = false,
    val lastTimer: String = "",
    val lastTracks: String = "[]",
    val cycleDone: Int = 0,
    val goalCelebratedDay: String = "",
    val pendingEnd: String = "",
)

class Prefs(context: Context) {
    private val appContext = context.applicationContext
    private val store: DataStore<Preferences> =
        PreferenceDataStoreFactory.create(produceFile = { appContext.preferencesDataStoreFile("settings") })

    val flow: Flow<SettingsState> = store.data.map { p ->
        SettingsState(
            focusMin = p[K_FOCUS] ?: 25,
            shortMin = p[K_SHORT] ?: 5,
            longMin = p[K_LONG] ?: 15,
            longEvery = p[K_EVERY] ?: 4,
            autoStart = p[K_AUTO] ?: false,
            alertSound = p[K_ALERT] ?: "内置 1",
            vibrate = p[K_VIBRATE] ?: true,
            fullscreen = p[K_FULLSCREEN] ?: true,
            keepOn = p[K_KEEPON] ?: true,
            clockStyle = p[K_CLOCK] ?: "ring",
            restSound = p[K_REST] ?: "none",
            defaultVol = p[K_VOL] ?: 60,
            blockOn = p[K_BLOCK] ?: true,
            listMode = p[K_LISTMODE] ?: "whitelist",
            strict = p[K_STRICT] ?: false,
            goalOn = p[K_GOALON] ?: true,
            goal = p[K_GOAL] ?: 8,
            theme = p[K_THEME] ?: "system",
            accent = p[K_ACCENT] ?: "#E5484D",
            accentName = p[K_ACCENTNAME] ?: "番茄红",
            onboardingDone = p[K_ONBOARD] ?: false,
            lastTimer = p[K_LASTTIMER] ?: "",
            lastTracks = p[K_LASTTRACKS] ?: "[]",
            cycleDone = p[K_CYCLEDONE] ?: 0,
            goalCelebratedDay = p[K_GOALDAY] ?: "",
            pendingEnd = p[K_PENDING] ?: "",
        )
    }.distinctUntilChanged()

    suspend fun snapshot(): SettingsState = flow.first()

    private suspend fun edit(block: (MutablePreferences) -> Unit) {
        store.edit { block(it) }
    }

    suspend fun setFocusMin(v: Int) = edit { it[K_FOCUS] = v }
    suspend fun setShortMin(v: Int) = edit { it[K_SHORT] = v }
    suspend fun setLongMin(v: Int) = edit { it[K_LONG] = v }
    suspend fun setLongEvery(v: Int) = edit { it[K_EVERY] = v }
    suspend fun setAutoStart(v: Boolean) = edit { it[K_AUTO] = v }
    suspend fun setAlertSound(v: String) = edit { it[K_ALERT] = v }
    suspend fun setVibrate(v: Boolean) = edit { it[K_VIBRATE] = v }
    suspend fun setFullscreen(v: Boolean) = edit { it[K_FULLSCREEN] = v }
    suspend fun setKeepOn(v: Boolean) = edit { it[K_KEEPON] = v }
    suspend fun setClockStyle(v: String) = edit { it[K_CLOCK] = v }
    suspend fun setRestSound(v: String) = edit { it[K_REST] = v }
    suspend fun setDefaultVol(v: Int) = edit { it[K_VOL] = v }
    suspend fun setBlockOn(v: Boolean) = edit { it[K_BLOCK] = v }
    suspend fun setListMode(v: String) = edit { it[K_LISTMODE] = v }
    suspend fun setStrict(v: Boolean) = edit { it[K_STRICT] = v }
    suspend fun setGoalOn(v: Boolean) = edit { it[K_GOALON] = v }
    suspend fun setGoal(v: Int) = edit { it[K_GOAL] = v }
    suspend fun setTheme(v: String) = edit { it[K_THEME] = v }
    suspend fun setAccent(hex: String, name: String) = edit {
        it[K_ACCENT] = hex
        it[K_ACCENTNAME] = name
    }
    suspend fun setOnboardingDone(v: Boolean) = edit { it[K_ONBOARD] = v }
    suspend fun setLastTimer(v: String) = edit { it[K_LASTTIMER] = v }
    suspend fun setLastTracks(v: String) = edit { it[K_LASTTRACKS] = v }
    suspend fun setCycleDone(v: Int) = edit { it[K_CYCLEDONE] = v }
    suspend fun setGoalCelebratedDay(v: String) = edit { it[K_GOALDAY] = v }
    suspend fun setPendingEnd(v: String) = edit { it[K_PENDING] = v }

    suspend fun applyBackup(s: com.pomodoro.paper.domain.BackupSettings) = edit { p ->
        p[K_FOCUS] = s.focusMin
        p[K_SHORT] = s.shortMin
        p[K_LONG] = s.longMin
        p[K_EVERY] = s.longEvery
        p[K_AUTO] = s.autoStart
        p[K_ALERT] = s.alertSound
        p[K_VIBRATE] = s.vibrate
        p[K_FULLSCREEN] = s.fullscreen
        p[K_KEEPON] = s.keepOn
        p[K_CLOCK] = s.clockStyle
        p[K_REST] = s.restSound
        p[K_VOL] = s.defaultVol
        p[K_BLOCK] = s.blockOn
        p[K_LISTMODE] = s.listMode
        p[K_STRICT] = s.strict
        p[K_GOALON] = s.goalOn
        p[K_GOAL] = s.goal
        p[K_THEME] = s.theme
        p[K_ACCENT] = s.accent
        p[K_ACCENTNAME] = s.accentName
        p[K_LASTTIMER] = s.lastTimer
        p[K_LASTTRACKS] = s.lastTracks
        p[K_CYCLEDONE] = s.cycleDone
        p[K_GOALDAY] = s.goalCelebratedDay
    }

    companion object {
        private val K_FOCUS = intPreferencesKey("focus_min")
        private val K_SHORT = intPreferencesKey("short_min")
        private val K_LONG = intPreferencesKey("long_min")
        private val K_EVERY = intPreferencesKey("long_every")
        private val K_AUTO = booleanPreferencesKey("auto_start")
        private val K_ALERT = stringPreferencesKey("alert_sound")
        private val K_VIBRATE = booleanPreferencesKey("vibrate")
        private val K_FULLSCREEN = booleanPreferencesKey("fullscreen")
        private val K_KEEPON = booleanPreferencesKey("keep_on")
        private val K_CLOCK = stringPreferencesKey("clock_style")
        private val K_REST = stringPreferencesKey("rest_sound")
        private val K_VOL = intPreferencesKey("default_vol")
        private val K_BLOCK = booleanPreferencesKey("block_on")
        private val K_LISTMODE = stringPreferencesKey("list_mode")
        private val K_STRICT = booleanPreferencesKey("strict")
        private val K_GOALON = booleanPreferencesKey("goal_on")
        private val K_GOAL = intPreferencesKey("goal")
        private val K_THEME = stringPreferencesKey("theme")
        private val K_ACCENT = stringPreferencesKey("accent")
        private val K_ACCENTNAME = stringPreferencesKey("accent_name")
        private val K_ONBOARD = booleanPreferencesKey("onboarding_done")
        private val K_LASTTIMER = stringPreferencesKey("last_timer")
        private val K_LASTTRACKS = stringPreferencesKey("last_tracks")
        private val K_CYCLEDONE = intPreferencesKey("cycle_done")
        private val K_GOALDAY = stringPreferencesKey("goal_celebrated_day")
        private val K_PENDING = stringPreferencesKey("pending_end")
    }
}
