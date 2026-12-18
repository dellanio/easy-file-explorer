package com.dellanio.easyfileexplorer.data.apps

import android.app.AppOpsManager
import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.graphics.drawable.Drawable
import android.os.Environment
import android.os.Process
import android.os.storage.StorageManager
import com.dellanio.easyfileexplorer.util.PackageCompat
import java.io.File

/**
 * Installed apps from PackageManager. Sizes come from StorageStatsManager, which Android only answers
 * once the user grants usage access in Settings; without it [load] returns apps with null sizes.
 */
class AppRepository(private val context: Context) {
    private val pm = context.packageManager

    fun hasUsageAccess(): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java) ?: return false
        return ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName) == AppOpsManager.MODE_ALLOWED
    }

    /** Installed apps; with [withSizes] (and usage access) each app's storage sizes too, which is slower. */
    fun load(withSizes: Boolean = hasUsageAccess()): List<AppInfo> {
        val stats = context.getSystemService(StorageStatsManager::class.java)
        return PackageCompat.installedApps(pm).mapNotNull { ai ->
            runCatching {
                val pi = PackageCompat.packageInfo(pm, ai.packageName)
                val sizes = if (withSizes && stats != null) runCatching {
                    val s = stats.queryStatsForPackage(StorageManager.UUID_DEFAULT, ai.packageName, Process.myUserHandle())
                    AppSizes(s.appBytes, (s.dataBytes - s.cacheBytes).coerceAtLeast(0), s.cacheBytes)
                }.getOrNull() else null
                AppInfo(
                    packageName = ai.packageName,
                    label = ai.loadLabel(pm).toString(),
                    versionName = pi.versionName,
                    system = ai.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0,
                    apkPath = ai.sourceDir,
                    splitCount = ai.splitSourceDirs?.size ?: 0,
                    sizes = sizes,
                )
            }.getOrNull()
        }
    }

    fun icon(pkg: String): Drawable? = runCatching { pm.getApplicationIcon(pkg) }.getOrNull()

    /** Copies base.apk to Download/EasyFileExplorer; returns the file written, or null on failure. */
    fun saveApk(app: AppInfo): File? = runCatching {
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "EasyFileExplorer").apply { mkdirs() }
        val out = AppList.target(dir, AppList.exportName(app.label, app.versionName))
        out.takeIf { AppList.copySafely(File(app.apkPath), it) }
    }.getOrNull()
}
