package com.virtualcam.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.virtualcam.app.R

/**
 * Just a visible reminder that the fake camera is turned on — the actual
 * frame swapping happens inside whichever app LSPosed injects the hook
 * into, independently of whether this service (or even this app) is
 * running.
 */
class VirtualCameraService : Service() {

    companion object {
        private const val CHANNEL_ID = "virtualcam_status"
        private const val NOTIFICATION_ID = 1
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // No foregroundServiceType here on purpose: this service never touches
        // the camera itself, it just shows a status notification. Declaring
        // the "camera" type would make Android 14 require CAMERA permission
        // before startForeground() is even allowed to run.
        startForeground(NOTIFICATION_ID, buildNotification())
        return START_STICKY
    }

    private fun buildNotification(): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "VirtualCam status", NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.status_on))
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .build()
    }
}
