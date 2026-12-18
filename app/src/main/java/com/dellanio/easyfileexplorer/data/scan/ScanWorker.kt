package com.dellanio.easyfileexplorer.data.scan

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.io.File

/** Scans one volume in the background; one unique job per volume id, so taps on "Scan now" never stack. */
class ScanWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val id = inputData.getString(KEY_ID) ?: return Result.failure()
        val root = File(inputData.getString(KEY_ROOT) ?: return Result.failure())
        if (!root.isDirectory) return Result.failure()
        return try {
            val result = VolumeScanner().scan(root, { n -> setProgressAsync(workDataOf(KEY_FILES to n)) }, { isStopped })
            ScanCache(cacheDir(applicationContext)).save(id, result)
            Result.success()
        } catch (_: ScanCancelled) {
            Result.failure()
        }
    }

    companion object {
        const val KEY_ID = "volume_id"
        const val KEY_ROOT = "root"
        const val KEY_FILES = "files"
        fun cacheDir(context: Context) = File(context.filesDir, "scans")
        fun uniqueName(volumeId: String) = "scan-$volumeId"

        fun enqueue(context: Context, volumeId: String, root: File) {
            val req = OneTimeWorkRequestBuilder<ScanWorker>()
                .setInputData(workDataOf(KEY_ID to volumeId, KEY_ROOT to root.absolutePath))
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(uniqueName(volumeId), ExistingWorkPolicy.KEEP, req)
        }
    }
}
