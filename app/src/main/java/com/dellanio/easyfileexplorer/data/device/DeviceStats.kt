package com.dellanio.easyfileexplorer.data.device

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import com.dellanio.easyfileexplorer.util.PackageCompat
import android.os.BatteryManager

data class DeviceSnapshot(
    val ramUsed: Long,
    val ramTotal: Long,
    val batteryPercent: Int,
    val charging: Boolean,
    val appsCount: Int,       // apps you can open from the launcher
    val userAppsCount: Int,   // apps you installed
)

class DeviceStats(private val context: Context) {
    fun snapshot(): DeviceSnapshot {
        val am = context.getSystemService(ActivityManager::class.java)
        val mem = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val pm = context.packageManager
        val launchable = PackageCompat.launcherActivities(pm).map { it.activityInfo.packageName }.toSet()
        val user = PackageCompat.installedApps(pm)
            .count { it.flags and ApplicationInfo.FLAG_SYSTEM == 0 }
        return DeviceSnapshot(
            ramUsed = mem.totalMem - mem.availMem,
            ramTotal = mem.totalMem,
            batteryPercent = if (level >= 0 && scale > 0) level * 100 / scale else -1,
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL,
            appsCount = launchable.size,
            userAppsCount = user,
        )
    }
}
