package com.pomodoro.paper.service

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.os.SystemClock
import android.provider.AlarmClock
import android.provider.Settings
import android.telecom.TelecomManager
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class BlockerConfig(
    val listMode: String, // whitelist / blacklist
    val allow: Set<String>,
    val restrict: Set<String>,
    val taskName: String,
    val roundPos: Int,
    val roundTotal: Int,
    val remainSec: Int,
    val accentHex: String,
    val leaveCount: Int,
    val leaveSecDisplay: Int,
)

interface BlockerListener {
    fun onLeaveStart(nowElapsed: Long)
    fun onLeaveEnd(deltaSec: Int)
    fun onOverlayReturn()
}

/**
 * 应用封锁引擎：500ms 轮询当前前台应用，命中非放行应用时展示悬浮窗遮罩并统计离开事件。
 * 仅在 configProvider 返回非空（专注中、未暂停、解锁亮屏、权限齐全）时运行。
 */
class BlockerEngine(
    private val context: Context,
    private val detector: ForegroundDetector,
    private val overlay: OverlayController,
    private val scope: CoroutineScope,
    private val configProvider: () -> BlockerConfig?,
    private val listener: BlockerListener,
) {
    private var job: Job? = null

    @Volatile
    private var leaving = false
    private var leaveStartedAt = 0L
    private var lastPkg: String? = null

    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    private val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
    private var forcedCache: Set<String>? = null

    fun start() {
        if (job?.isActive == true) return
        job = scope.launch(Dispatchers.Default) { loop() }
        Log.i(TAG, "blocker started")
    }

    fun stop() {
        job?.cancel()
        job = null
        endLeaveNow()
        Log.i(TAG, "blocker stopped")
    }

    /** 立即结束当前离开事件（返回番茄钟、暂停、休息、锁屏、结束）。 */
    fun endLeaveNow() {
        if (!leaving) {
            overlay.hide()
            return
        }
        leaving = false
        val delta = ((SystemClock.elapsedRealtime() - leaveStartedAt) / 1000).toInt().coerceAtLeast(0)
        leaveStartedAt = 0
        overlay.hide()
        listener.onLeaveEnd(delta)
        Log.i(TAG, "leave end deltaSec=$delta")
    }

    fun invalidateForcedCache() {
        forcedCache = null
    }

    private fun permissionsOk(): Boolean = overlay.canDrawOverlays() && detector.hasPermission()

    private suspend fun loop() {
        while (scope.isActive) {
            val cfg = configProvider()
            if (cfg == null || !permissionsOk()) {
                if (leaving) endLeaveNow() else overlay.hide()
                lastPkg = null
                delay(300)
                continue
            }
            val unlocked = powerManager.isInteractive && !keyguardManager.isKeyguardLocked
            if (!unlocked) {
                // 锁屏结束本次离开，不检测、不计数
                if (leaving) endLeaveNow() else overlay.hide()
                lastPkg = null
                delay(400)
                continue
            }
            val nowElapsed = SystemClock.elapsedRealtime()
            val res = detector.detect()
            val pkg = res.packageName
            val blocked = pkg != null && isBlocked(pkg, cfg)
            if (pkg != lastPkg) {
                Log.i(TAG, "fg=$pkg src=${res.source} blocked=$blocked leaving=$leaving")
                lastPkg = pkg
            }
            if (blocked) {
                val freshCfg = configProvider() ?: cfg
                if (!leaving) {
                    leaving = true
                    leaveStartedAt = nowElapsed
                    listener.onLeaveStart(nowElapsed)
                    val newCount = freshCfg.leaveCount + 1
                    overlay.show(
                        taskName = freshCfg.taskName,
                        roundPos = freshCfg.roundPos,
                        roundTotal = freshCfg.roundTotal,
                        remainSec = freshCfg.remainSec,
                        leaveCount = newCount,
                        accentHex = freshCfg.accentHex,
                    )
                    Log.i(TAG, "overlay show pkg=$pkg count=$newCount latency=${System.currentTimeMillis() - res.eventAt}ms")
                } else {
                    val sec = freshCfg.leaveSecDisplay + ((nowElapsed - leaveStartedAt) / 1000).toInt()
                    overlay.update(freshCfg.remainSec, freshCfg.leaveCount, sec)
                }
            } else if (leaving) {
                endLeaveNow()
            }
            delay(500)
        }
    }

    private fun isBlocked(pkg: String, cfg: BlockerConfig): Boolean {
        val forced = forcedCache ?: ForcedAllow.resolve(context).also { forcedCache = it }
        if (pkg in forced) return false
        return if (cfg.listMode == "blacklist") {
            pkg in cfg.restrict
        } else {
            pkg !in cfg.allow
        }
    }

    companion object {
        const val TAG = "Blocker"
    }
}

/** 强制放行：按系统角色动态解析（默认拨号、默认短信、闹钟、当前输入法、本应用、系统 UI）。 */
object ForcedAllow {
    fun resolve(context: Context): Set<String> {
        val set = mutableSetOf<String>()
        set += context.packageName
        set += "com.android.systemui"
        set += "com.android.permissioncontroller"
        set += "com.google.android.permissioncontroller"
        set += "com.android.packageinstaller"
        set += "com.google.android.packageinstaller"

        // 默认拨号（系统电话角色）
        try {
            val tm = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            tm.defaultDialerPackage?.let { set += it }
            val dial = context.packageManager.resolveActivity(Intent(Intent.ACTION_DIAL), 0)
            dial?.activityInfo?.packageName?.let { set += it }
        } catch (_: Exception) {
        }

        // 默认短信（系统短信角色）
        try {
            val sms = context.packageManager.resolveActivity(
                Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")), 0,
            )
            sms?.activityInfo?.packageName?.let { set += it }
        } catch (_: Exception) {
        }

        // 系统时钟闹钟响铃界面
        try {
            val alarmIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS)
            val resolved = context.packageManager.resolveActivity(alarmIntent, 0)
            resolved?.activityInfo?.packageName?.let { set += it }
        } catch (_: Exception) {
        }
        // 兼容常见时钟包名（系统时钟应用）
        set += "com.android.deskclock"
        set += "com.google.android.deskclock"
        set += "com.miui.clock"

        // 当前输入法
        try {
            val ime = Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
            if (!ime.isNullOrBlank()) {
                set += ime.substringBefore('/')
            }
        } catch (_: Exception) {
        }

        return set
    }
}
