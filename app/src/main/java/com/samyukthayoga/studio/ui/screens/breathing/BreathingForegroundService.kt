package com.samyukthayoga.studio.ui.screens.breathing

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.samyukthayoga.studio.MainActivity
import com.samyukthayoga.studio.R

class BreathingForegroundService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                BreathingSessionManager.getInstance(applicationContext).stopFromNotification()
                releaseWakeLock()
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_PAUSE -> {
                BreathingSessionManager.getInstance(applicationContext).pauseFromNotification()
                return START_STICKY
            }
            ACTION_RESUME -> {
                BreathingSessionManager.getInstance(applicationContext).resumeFromNotification()
                return START_STICKY
            }
        }

        val exerciseName = intent?.getStringExtra(EXTRA_EXERCISE_NAME) ?: "Breathing Session"
        val statusText = intent?.getStringExtra(EXTRA_STATUS_TEXT) ?: "Guided session active"
        val isPaused = intent?.getBooleanExtra(EXTRA_IS_PAUSED, false) ?: false

        createNotificationChannel()

        if (isPaused) {
            releaseWakeLock()
        } else {
            acquireWakeLock()
        }

        val notification = buildNotification(
            exerciseName = exerciseName,
            statusText = statusText,
            isPaused = isPaused
        )

        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)

        return START_STICKY
    }

    override fun onDestroy() {
        releaseWakeLock()
        super.onDestroy()
    }

    private fun buildNotification(
        exerciseName: String,
        statusText: String,
        isPaused: Boolean
    ): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            REQ_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleIntent = Intent(this, BreathingForegroundService::class.java).apply {
            setAction(if (isPaused) ACTION_RESUME else ACTION_PAUSE)
        }
        val togglePendingIntent = PendingIntent.getService(
            this,
            REQ_TOGGLE_PAUSE,
            toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val toggleIcon = if (isPaused) {
            android.R.drawable.ic_media_play
        } else {
            android.R.drawable.ic_media_pause
        }
        val toggleLabel = getString(
            if (isPaused) R.string.breathing_notification_resume else R.string.breathing_notification_pause
        )

        val stopIntent = Intent(this, BreathingForegroundService::class.java).apply {
            setAction(ACTION_STOP)
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            REQ_STOP,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("${getString(R.string.app_name)} • $exerciseName")
            .setContentText(statusText)
            .setSmallIcon(R.drawable.ic_breathing_notification)
            .setContentIntent(openPendingIntent)
            .addAction(toggleIcon, toggleLabel, togglePendingIntent)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                getString(R.string.breathing_notification_stop),
                stopPendingIntent
            )
            .setOngoing(!isPaused)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun acquireWakeLock() {
        val lock = wakeLock ?: run {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)?.apply {
                setReferenceCounted(false)
            }?.also { wakeLock = it }
        }
        if (lock != null && !lock.isHeld) {
            runCatching { lock.acquire(MAX_WAKE_LOCK_MS) }
        }
    }

    private fun releaseWakeLock() {
        val lock = wakeLock ?: return
        if (lock.isHeld) {
            runCatching { lock.release() }
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.breathing_notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.breathing_notification_channel_desc)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "breathing_session_channel"
        const val NOTIFICATION_ID = 1001
        const val EXTRA_EXERCISE_NAME = "extra_exercise_name"
        const val EXTRA_STATUS_TEXT = "extra_status_text"
        const val EXTRA_IS_PAUSED = "extra_is_paused"
        const val ACTION_START_OR_UPDATE = "com.samyukthayoga.member.ACTION_START_OR_UPDATE_BREATHING"
        const val ACTION_PAUSE = "com.samyukthayoga.member.ACTION_PAUSE_BREATHING"
        const val ACTION_RESUME = "com.samyukthayoga.member.ACTION_RESUME_BREATHING"
        const val ACTION_STOP = "com.samyukthayoga.member.ACTION_STOP_BREATHING"

        private const val REQ_OPEN_APP = 100
        private const val REQ_TOGGLE_PAUSE = 101
        private const val REQ_STOP = 102
        private const val WAKE_LOCK_TAG = "SamyukthaYoga:BreathingSessionWakeLock"
        private const val MAX_WAKE_LOCK_MS = 65L * 60L * 1000L

        fun startOrUpdate(
            context: Context,
            exerciseName: String,
            statusText: String,
            isPaused: Boolean
        ) {
            val intent = Intent(context, BreathingForegroundService::class.java).apply {
                setAction(ACTION_START_OR_UPDATE)
                putExtra(EXTRA_EXERCISE_NAME, exerciseName)
                putExtra(EXTRA_STATUS_TEXT, statusText)
                putExtra(EXTRA_IS_PAUSED, isPaused)
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stopService(context: Context) {
            val intent = Intent(context, BreathingForegroundService::class.java)
            runCatching {
                context.stopService(intent)
            }
        }
    }
}
