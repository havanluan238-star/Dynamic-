package com.example.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class OrbitNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaSessionManager: MediaSessionManager? = null
    private var activeController: MediaController? = null
    private var progressPollJob: Job? = null
    private var activeCallKey: String? = null

    private val componentName by lazy {
        ComponentName(this, OrbitNotificationListenerService::class.java)
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        bindBestMediaController(controllers)
    }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            emitCurrentController(logEvent = true)
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            emitCurrentController(logEvent = false)
            updateProgressPoller(state?.state == PlaybackState.STATE_PLAYING)
        }

        override fun onSessionDestroyed() {
            detachMediaController()
            refreshActiveSessions()
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        ExternalLiveBus.updateEnabledStatus(this)
        ExternalLiveBus.setServiceConnected(true)
        registerMediaSessionListener()
        scanExistingNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        unregisterMediaSessionListener()
        detachMediaController()
        ExternalLiveBus.setServiceConnected(false)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null || sbn.packageName == packageName) return
        inspectNotification(sbn)
        refreshActiveSessions()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        if (sbn == null || sbn.packageName == packageName) return
        if (sbn.key == activeCallKey) {
            activeCallKey = null
            ExternalLiveBus.publishCall(null, null, null, null)
        }
        if (sbn.notification.category == Notification.CATEGORY_ALARM) {
            ExternalLiveBus.publishClockAlert(resolveAppLabel(sbn.packageName), null)
        }
        refreshActiveSessions()
    }

    private fun registerMediaSessionListener() {
        runCatching {
            val mgr = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            mediaSessionManager = mgr
            mgr?.addOnActiveSessionsChangedListener(sessionsListener, componentName)
            refreshActiveSessions()
        }
    }

    private fun unregisterMediaSessionListener() {
        runCatching {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
        }
        mediaSessionManager = null
    }

    private fun refreshActiveSessions() {
        runCatching {
            val controllers = mediaSessionManager?.getActiveSessions(componentName)
            bindBestMediaController(controllers)
        }
    }

    private fun bindBestMediaController(controllers: List<MediaController>?) {
        val candidates = controllers.orEmpty().filter { it.packageName != packageName }
        val chosen = candidates.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: candidates.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_BUFFERING
        } ?: candidates.firstOrNull {
            it.metadata != null
        }

        if (chosen == null) {
            detachMediaController()
            return
        }

        if (activeController?.sessionToken == chosen.sessionToken) {
            emitCurrentController(logEvent = false)
            return
        }

        detachMediaController()
        activeController = chosen
        ExternalLiveBus.setMediaController(chosen)
        runCatching { chosen.registerCallback(controllerCallback) }
        emitCurrentController(logEvent = true)
        updateProgressPoller(chosen.playbackState?.state == PlaybackState.STATE_PLAYING)
    }

    private fun detachMediaController() {
        progressPollJob?.cancel()
        progressPollJob = null
        activeController?.let { ctrl ->
            runCatching { ctrl.unregisterCallback(controllerCallback) }
        }
        activeController = null
        ExternalLiveBus.setMediaController(null)
        ExternalLiveBus.publishMedia(null)
    }

    private fun emitCurrentController(logEvent: Boolean) {
        val ctrl = activeController ?: return
        val media = ExternalLiveBus.buildMediaState(
            packageName = ctrl.packageName,
            appLabel = resolveAppLabel(ctrl.packageName),
            metadata = ctrl.metadata,
            playbackState = ctrl.playbackState,
        )
        ExternalLiveBus.publishMedia(media, logEvent = logEvent)
    }

    private fun updateProgressPoller(isPlaying: Boolean) {
        progressPollJob?.cancel()
        if (!isPlaying) return
        progressPollJob = serviceScope.launch {
            while (isActive) {
                delay(500L)
                emitCurrentController(logEvent = false)
            }
        }
    }

    private fun scanExistingNotifications() {
        val current = runCatching { activeNotifications }.getOrNull().orEmpty()
        current.filter { it.packageName != packageName }.forEach { inspectNotification(it) }
    }

    private fun inspectNotification(sbn: StatusBarNotification) {
        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return
        val category = notification.category
        val appLabel = resolveAppLabel(sbn.packageName)

        // 1. Detect incoming/active call notifications from Phone, WhatsApp, Telegram, Meet, etc.
        if (category == Notification.CATEGORY_CALL) {
            val actions = notification.actions.orEmpty()
            val answerAction = actions.firstOrNull {
                ExternalLiveBus.matchesAction(it, listOf("answer", "accept", "pick up", "trả lời", "nhận"))
            }
            val declineAction = actions.firstOrNull {
                ExternalLiveBus.matchesAction(it, listOf("decline", "reject", "hang up", "end", "dismiss", "từ chối", "kết thúc"))
            }
            val caller = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
                ?.takeIf { it.isNotBlank() } ?: appLabel
            val subtitle = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
                ?.takeIf { it.isNotBlank() } ?: if (answerAction != null) "Incoming call" else "Ongoing call"
            val isRinging = answerAction != null ||
                subtitle.contains("incoming", ignoreCase = true) ||
                subtitle.contains("ringing", ignoreCase = true)
            val isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0

            activeCallKey = sbn.key
            ExternalLiveBus.publishCall(
                call = ExternalCallState(
                    key = sbn.key,
                    packageName = sbn.packageName,
                    appLabel = appLabel,
                    callerName = caller,
                    subtitle = subtitle,
                    isRinging = isRinging,
                    isOngoing = isOngoing,
                    postedAtMillis = sbn.postTime,
                    canAnswer = answerAction != null || notification.contentIntent != null,
                    canDecline = declineAction != null,
                ),
                answerPendingIntent = answerAction?.actionIntent,
                declinePendingIntent = declineAction?.actionIntent,
                openPendingIntent = notification.contentIntent,
            )
            return
        }

        // 2. Detect alarm/clock alerts
        if (category == Notification.CATEGORY_ALARM) {
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
            val summary = listOf(title, text).filter { it.isNotBlank() }.joinToString(" · ")
            if (summary.isNotBlank()) {
                ExternalLiveBus.publishClockAlert(appLabel, summary)
            }
        }

        // 3. Fallback media detection when notification exposes a MediaSession token
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasMedia = extras.containsKey(Notification.EXTRA_MEDIA_SESSION)
            if (hasMedia && activeController == null) {
                refreshActiveSessions()
            }
        } else if (extras.containsKey(Notification.EXTRA_MEDIA_SESSION) && activeController == null) {
            refreshActiveSessions()
        }
    }

    private fun resolveAppLabel(pkg: String): String {
        return runCatching {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() })
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterMediaSessionListener()
        detachMediaController()
        serviceScope.cancel()
    }
}
