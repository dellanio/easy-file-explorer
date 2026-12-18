package com.dellanio.easyfileexplorer.util

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build

/** PackageManager calls that changed signature in Android 13; minSdk is 30 (Android 11). */
object PackageCompat {
    private val tiramisu get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    fun packageInfo(pm: PackageManager, pkg: String): PackageInfo =
        if (tiramisu) pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
        else @Suppress("DEPRECATION") pm.getPackageInfo(pkg, 0)

    fun archiveInfo(pm: PackageManager, path: String): PackageInfo? =
        if (tiramisu) pm.getPackageArchiveInfo(path, PackageManager.PackageInfoFlags.of(0))
        else @Suppress("DEPRECATION") pm.getPackageArchiveInfo(path, 0)

    fun launcherActivities(pm: PackageManager): List<ResolveInfo> {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return if (tiramisu) pm.queryIntentActivities(i, PackageManager.ResolveInfoFlags.of(0))
        else @Suppress("DEPRECATION") pm.queryIntentActivities(i, 0)
    }

    fun installedApps(pm: PackageManager): List<ApplicationInfo> =
        if (tiramisu) pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
        else @Suppress("DEPRECATION") pm.getInstalledApplications(0)
}
