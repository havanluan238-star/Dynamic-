package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

class IslandNotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_LIVE_ID = "orbit_live_updates"
        const val CHANNEL_CALL_ID = "orbit_call_preview"
        const val NOTIF_LIVE_ID = 4101
        const val NOTIF_CALL_ID = 4102
    }

    init {
        ensureChannels()
    }

    fun hasPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    private fun ensureChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val liveChannel = NotificationChannel(
                CHANNEL_LIVE_ID,
                context.getString(R.string.notif_channel_live_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = context.getString(R.string.notif_channel_live_desc)
                setShowBadge(false)
            }
            val callChannel = NotificationChannel(
                CHANNEL_CALL_ID,
                context.getString(R.string.notif_channel_call_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.notif_channel_call_desc)
                enableVibration(true)
            }
            manager.createNotificationChannel(liveChannel)
            manager.createNotificationChannel(callChannel)
        }
    }

    private fun openAppIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun postMusicUpdate(title: String, artist: String, progress: Int, max: Int, isPlaying: Boolean) {
        if (!hasPermission()) return
        val notification = NotificationCompat.Builder(context, CHANNEL_LIVE_ID)
            .setSmallIcon(R.drawable.ic_island_notif)
            .setContentTitle(title)
            .setContentText(if (isPlaying) "Playing · $artist" else "Paused · $artist")
            .setOngoing(isPlaying)
            .setSilent(true)
            .setProgress(max.coerceAtLeast(1), progress.coerceIn(0, max.coerceAtLeast(1)), false)
            .setContentIntent(openAppIntent())
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_LIVE_ID, notification)
        }
    }

    fun postTimerUpdate(remainingMs: Long, totalMs: Long, isRunning: Boolean) {
        if (!hasPermission()) return
        val elapsed = (totalMs - remainingMs).coerceAtLeast(0L)
        val builder = NotificationCompat.Builder(context, CHANNEL_LIVE_ID)
            .setSmallIcon(R.drawable.ic_island_notif)
            .setContentTitle(if (isRunning) "Orbit Timer Running" else "Orbit Timer Paused")
            .setContentText(formatSecondsShort(remainingMs / 1000L) + " remaining")
            .setOngoing(isRunning)
            .setSilent(true)
            .setProgress((totalMs / 1000L).toInt().coerceAtLeast(1), (elapsed / 1000L).toInt(), false)
            .setContentIntent(openAppIntent())
            .setCategory(NotificationCompat.CATEGORY_ALARM)
        if (isRunning) {
            builder.setUsesChronometer(true)
                .setWhen(System.currentTimeMillis() + remainingMs)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                builder.setChronometerCountDown(true)
            }
        }
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_LIVE_ID, builder.build())
        }
    }

    fun postClockPing(timeLabel: String, dateLabel: String) {
        if (!hasPermission()) return
        val notification = NotificationCompat.Builder(context, CHANNEL_LIVE_ID)
            .setSmallIcon(R.drawable.ic_island_notif)
            .setContentTitle("Orbit Island · $timeLabel")
            .setContentText("$dateLabel · Live camera capsule active")
            .setSilent(true)
            .setOngoing(false)
            .setContentIntent(openAppIntent())
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_LIVE_ID, notification)
        }
    }

    fun postCallPreview(callerName: String, roleLabel: String) {
        if (!hasPermission()) return
        val notification = NotificationCompat.Builder(context, CHANNEL_CALL_ID)
            .setSmallIcon(R.drawable.ic_island_notif)
            .setContentTitle("Incoming Call Preview · $callerName")
            .setContentText("$roleLabel · Tap to return to Orbit Island")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent())
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_CALL_ID, notification)
        }
    }

    fun cancelLiveUpdate() {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIF_LIVE_ID)
        }
    }

    private fun formatSecondsShort(seconds: Long): String {
        val clamped = seconds.coerceAtLeast(0L)
        val m = clamped / 60
        val s = clamped % 60
        return "%02d:%02d".format(m, s)
    }
}
