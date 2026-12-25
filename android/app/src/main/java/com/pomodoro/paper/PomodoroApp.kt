package com.pomodoro.paper

import android.app.Application
import com.pomodoro.paper.data.AppDatabase
import com.pomodoro.paper.data.Prefs
import com.pomodoro.paper.data.Repository
import com.pomodoro.paper.service.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class PomodoroApp : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    lateinit var db: AppDatabase
    lateinit var prefs: Prefs
    lateinit var repo: Repository
    lateinit var session: SessionManager

    override fun onCreate() {
        super.onCreate()
        db = AppDatabase.build(this)
        prefs = Prefs(this)
        repo = Repository(db)
        session = SessionManager(this, repo, prefs, appScope)
    }
}
