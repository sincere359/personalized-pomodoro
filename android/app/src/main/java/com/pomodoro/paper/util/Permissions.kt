package com.pomodoro.paper.util

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import com.pomodoro.paper.service.ForegroundDetector

enum class PermKey { NOTIFY, FULLSCREEN, OVERLAY, USAGE, POPUP, AUTOSTART, BATTERY }

enum class PermStatus { GRANTED, DENIED, UNKNOWN }

data class PermItem(
    val key: PermKey,
    val group: String,
    val name: String,
    val desc: String,
    val path: String,
)

val PERM_ITEMS = listOf(
    PermItem(PermKey.NOTIFY, "计时提醒", "通知", "前台服务常驻通知与结束提醒", "系统权限弹窗"),
    PermItem(PermKey.FULLSCREEN, "计时提醒", "全屏通知", "在锁屏或其他应用上弹出结束提醒页", "应用信息 → 权限管理 → 全屏通知"),
    PermItem(PermKey.OVERLAY, "应用封锁", "显示在其他应用上层", "展示封锁遮罩", "应用信息 → 权限管理 → 显示在其他应用上层"),
    PermItem(PermKey.USAGE, "应用封锁", "使用情况访问", "读取当前前台应用，判断是否放行", "设置 → 应用设置 → 特殊应用权限 → 使用情况访问"),
    PermItem(PermKey.POPUP, "HyperOS 后台保活", "后台弹出界面", "后台弹出遮罩与结束页", "应用信息 → 权限管理 → 后台弹出界面（允许）"),
    PermItem(PermKey.AUTOSTART, "HyperOS 后台保活", "自启动", "被清理后恢复前台服务", "手机管家 → 应用管理 → 自启动"),
    PermItem(PermKey.BATTERY, "HyperOS 后台保活", "省电策略 → 无限制", "防止计时与封锁被休眠", "手机管家/设置 → 应用设置 → 应用管理 → 番茄钟 → 省电策略 → 无限制"),
)

object Permissions {

    fun status(context: Context, key: PermKey): PermStatus {
        return try {
            when (key) {
                PermKey.NOTIFY -> if (NotificationManagerCompat.from(context).areNotificationsEnabled()) PermStatus.GRANTED else PermStatus.DENIED
                PermKey.FULLSCREEN -> if (Build.VERSION.SDK_INT >= 34) {
                    val nm = context.getSystemService(NotificationManager::class.java)
                    if (nm.canUseFullScreenIntent()) PermStatus.GRANTED else PermStatus.DENIED
                } else PermStatus.GRANTED
                PermKey.OVERLAY -> if (Settings.canDrawOverlays(context)) PermStatus.GRANTED else PermStatus.DENIED
                PermKey.USAGE -> if (ForegroundDetector(context).hasPermission()) PermStatus.GRANTED else PermStatus.DENIED
                PermKey.BATTERY -> {
                    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                    if (pm.isIgnoringBatteryOptimizations(context.packageName)) PermStatus.GRANTED else PermStatus.DENIED
                }
                PermKey.POPUP, PermKey.AUTOSTART -> PermStatus.UNKNOWN
            }
        } catch (_: Exception) {
            PermStatus.UNKNOWN
        }
    }

    fun isGranted(context: Context, key: PermKey): Boolean = status(context, key) == PermStatus.GRANTED

    fun blockReady(context: Context): Boolean =
        isGranted(context, PermKey.OVERLAY) && isGranted(context, PermKey.USAGE)

    fun missingBlockCount(context: Context): Int =
        listOf(PermKey.OVERLAY, PermKey.USAGE).count { !isGranted(context, it) }

    fun canExactAlarm(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 31) return true
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return am.canScheduleExactAlarms()
    }

    fun isHyperOs(): Boolean {
        val brand = (Build.BRAND + " " + Build.MANUFACTURER).lowercase()
        if (!brand.contains("xiaomi") && !brand.contains("redmi")) return false
        return try {
            val cls = Class.forName("android.os.SystemProperties")
            val get = cls.getMethod("get", String::class.java)
            val v = get.invoke(null, "ro.miui.ui.version.name") as? String
            v.isNullOrBlank().not()
        } catch (_: Exception) {
            false
        }
    }

    fun open(context: Context, key: PermKey) {
        val pkg = context.packageName
        val intent = when (key) {
            PermKey.NOTIFY -> Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, pkg)
            PermKey.FULLSCREEN -> if (Build.VERSION.SDK_INT >= 34) {
                Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:$pkg"))
            } else appDetails(context)
            PermKey.OVERLAY -> Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$pkg"))
            PermKey.USAGE -> Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            PermKey.BATTERY -> Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            PermKey.POPUP -> appDetails(context)
            PermKey.AUTOSTART -> {
                if (isHyperOs()) {
                    Intent().setComponent(
                        ComponentName(
                            "com.miui.securitycenter",
                            "com.miui.permcenter.autostart.AutoStartManagementActivity",
                        ),
                    )
                } else appDetails(context)
            }
        }
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            try {
                context.startActivity(appDetails(context).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) {
            }
        }
    }

    fun appDetails(context: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
}
