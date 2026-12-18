package com.dellanio.easyfileexplorer.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.dellanio.easyfileexplorer.EasyApp
import com.dellanio.easyfileexplorer.MainActivity
import com.dellanio.easyfileexplorer.R
import com.dellanio.easyfileexplorer.ops.OpKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Keeps the process alive while an operation runs and shows its progress as a notification. */
class OperationService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, getString(R.string.notif_channel), NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        fun build(title: String, done: Long, total: Long) = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_fg)
            .setContentTitle(title)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setContentIntent(open)
            .setProgress(1000, if (total > 0) (done * 1000 / total).toInt() else 0, total <= 0)
            .build()
        ServiceCompat.startForeground(this, ID, build(getString(R.string.op_working), 0, 0), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        val manager = (application as EasyApp).operations
        scope.launch {
            manager.state.collect { s ->
                if (s == null || !s.running) {
                    ServiceCompat.stopForeground(this@OperationService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                    stopSelf()
                } else {
                    val title = getString(when (s.kind) {
                        OpKind.COPY -> R.string.op_copying; OpKind.MOVE -> R.string.op_moving
                        OpKind.ZIP -> R.string.op_compressing; OpKind.UNZIP -> R.string.op_extracting
                    })
                    nm.notify(ID, build(title, s.progress?.bytesDone ?: 0, s.progress?.bytesTotal ?: 0))
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() { scope.cancel(); super.onDestroy() }

    private companion object { const val CHANNEL = "operations"; const val ID = 7 }
}
