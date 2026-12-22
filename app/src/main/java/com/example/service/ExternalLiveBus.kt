package com.example.service

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ExternalMediaState(
    val packageName: String,
    val appLabel: String,
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val artwork: Bitmap? = null,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

data class ExternalCallState(
    val key: String,
    val packageName: String,
    val appLabel: String,
    val callerName: String,
    val subtitle: String,
    val isRinging: Boolean,
    val isOngoing: Boolean,
    val postedAtMillis: Long,
    val canAnswer: Boolean,
    val canDecline: Boolean,
)

data class ExternalEventLog(
    val id: String,
    val category: String,
    val appLabel: String,
    val summary: String,
    val timestampLabel: String,
)

data class ExternalBusSnapshot(
    val isListenerEnabled: Boolean = false,
    val isServiceConnected: Boolean = false,
    val media: ExternalMediaState? = null,
    val call: ExternalCallState? = null,
    val clockAlertText: String? = null,
    val recentEvents: List<ExternalEventLog> = emptyList(),
)

object ExternalLiveBus {
    private val _state = MutableStateFlow(ExternalBusSnapshot())
    val state: StateFlow<ExternalBusSnapshot> = _state.asStateFlow()

    @Volatile
    private var activeMediaController: MediaController? = null

    @Volatile
    private var answerAction: PendingIntent? = null

    @Volatile
    private var declineAction: PendingIntent? = null

    @Volatile
    private var callContentIntent: PendingIntent? = null

    fun isListenerEnabled(context: Context): Boolean {
        return runCatching {
            NotificationManagerCompat.getEnabledListenerPackages(context)
                .contains(context.packageName)
        }.getOrDefault(false)
    }

    fun openNotificationListenerSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun updateEnabledStatus(context: Context) {
        val enabled = isListenerEnabled(context)
        _state.update {
            it.copy(
                isListenerEnabled = enabled,
                isServiceConnected = if (!enabled) false else it.isServiceConnected,
                media = if (!enabled) null else it.media,
                call = if (!enabled) null else it.call,
            )
        }
    }

    fun setServiceConnected(connected: Boolean) {
        _state.update {
            it.copy(
                isServiceConnected = connected,
                media = if (!connected) null else it.media,
                call = if (!connected) null else it.call,
            )
        }
        if (!connected) {
            activeMediaController = null
            answerAction = null
            declineAction = null
            callContentIntent = null
        }
    }

    fun setMediaController(controller: MediaController?) {
        activeMediaController = controller
    }

    fun publishMedia(media: ExternalMediaState?, logEvent: Boolean = false) {
        val prev = _state.value.media
        _state.update { current ->
            val updatedLogs = if (logEvent && media != null && media.title != prev?.title) {
                prependLog(
                    current.recentEvents,
                    category = "Music",
                    appLabel = media.appLabel,
                    summary = "${media.title} — ${media.artist}",
                )
            } else {
                current.recentEvents
            }
            current.copy(media = media, recentEvents = updatedLogs)
        }
    }

    fun publishCall(
        call: ExternalCallState?,
        answerPendingIntent: PendingIntent?,
        declinePendingIntent: PendingIntent?,
        openPendingIntent: PendingIntent?,
    ) {
        answerAction = answerPendingIntent
        declineAction = declinePendingIntent
        callContentIntent = openPendingIntent
        val prev = _state.value.call
        _state.update { current ->
            val updatedLogs = if (call != null && call.key != prev?.key) {
                prependLog(
                    current.recentEvents,
                    category = if (call.isRinging) "Incoming Call" else "Call",
                    appLabel = call.appLabel,
                    summary = call.callerName,
                )
            } else {
                current.recentEvents
            }
            current.copy(call = call, recentEvents = updatedLogs)
        }
    }

    fun publishClockAlert(appLabel: String, summary: String?) {
        _state.update { current ->
            val updatedLogs = if (summary != null) {
                prependLog(current.recentEvents, category = "Clock", appLabel = appLabel, summary = summary)
            } else {
                current.recentEvents
            }
            current.copy(clockAlertText = summary, recentEvents = updatedLogs)
        }
    }

    // ---- Remote Media Transport Controls ----
    fun mediaPlayPause() {
        val controller = activeMediaController ?: return
        val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
        runCatching {
            if (playing) controller.transportControls.pause() else controller.transportControls.play()
        }
    }

    fun mediaNext() {
        runCatching { activeMediaController?.transportControls?.skipToNext() }
    }

    fun mediaPrevious() {
        runCatching { activeMediaController?.transportControls?.skipToPrevious() }
    }

    fun mediaSeekTo(positionMs: Long) {
        runCatching { activeMediaController?.transportControls?.seekTo(positionMs.coerceAtLeast(0L)) }
    }

    // ---- Remote Call Notification Actions ----
    fun triggerAnswerCall(): Boolean {
        val intent = answerAction ?: callContentIntent ?: return false
        return runCatching {
            intent.send()
            true
        }.getOrDefault(false)
    }

    fun triggerDeclineCall(): Boolean {
        val intent = declineAction ?: return false
        return runCatching {
            intent.send()
            true
        }.getOrDefault(false)
    }

    fun buildMediaState(
        packageName: String,
        appLabel: String,
        metadata: MediaMetadata?,
        playbackState: PlaybackState?,
    ): ExternalMediaState {
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?.takeIf { it.isNotBlank() }
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: "Playing Audio"
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?.takeIf { it.isNotBlank() }
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: appLabel
        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(1L) ?: 180_000L
        val pos = playbackState?.position?.coerceAtLeast(0L) ?: 0L
        val isPlaying = playbackState?.state == PlaybackState.STATE_PLAYING ||
            playbackState?.state == PlaybackState.STATE_BUFFERING
        val art = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        return ExternalMediaState(
            packageName = packageName,
            appLabel = appLabel,
            title = title,
            artist = artist,
            isPlaying = isPlaying,
            positionMs = pos.coerceAtMost(duration),
            durationMs = duration,
            artwork = art,
        )
    }

    fun matchesAction(action: Notification.Action, keywords: List<String>): Boolean {
        val label = action.title?.toString()?.lowercase(Locale.getDefault()).orEmpty()
        return keywords.any { label.contains(it) }
    }

    private fun prependLog(
        existing: List<ExternalEventLog>,
        category: String,
        appLabel: String,
        summary: String,
    ): List<ExternalEventLog> {
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val entry = ExternalEventLog(
            id = "${System.currentTimeMillis()}_${existing.size}",
            category = category,
            appLabel = appLabel,
            summary = summary,
            timestampLabel = timeFmt.format(Date()),
        )
        return (listOf(entry) + existing).take(10)
    }
}
