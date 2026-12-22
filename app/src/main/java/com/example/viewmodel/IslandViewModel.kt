package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AmbientAudioEngine
import com.example.data.PreferencesRepository
import com.example.model.CallState
import com.example.model.ClockSubTab
import com.example.model.CutoutAnchor
import com.example.model.CutoutMetrics
import com.example.model.FavoriteContact
import com.example.model.IdleStyle
import com.example.model.IslandAccent
import com.example.model.IslandActivityMode
import com.example.model.IslandPreferences
import com.example.model.IslandTab
import com.example.model.IslandUiState
import com.example.model.MotionStyle
import com.example.model.StopwatchState
import com.example.model.TimerState
import com.example.model.TrackItem
import com.example.notifications.IslandNotificationHelper
import com.example.service.ExternalLiveBus
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.sin

class IslandViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PreferencesRepository(application)
    private val audioEngine = AmbientAudioEngine(application)
    val notificationHelper = IslandNotificationHelper(application)

    private val _uiState = MutableStateFlow(
        IslandUiState(
            notificationsGranted = notificationHelper.hasPermission(),
            listenerEnabled = ExternalLiveBus.isListenerEnabled(application),
        )
    )
    val uiState: StateFlow<IslandUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var stopwatchJob: Job? = null
    private var callDurationJob: Job? = null
    private var lastCompletedCount = 0
    private var lastExternalCallKey: String? = null
    private var lastExternalMediaPlaying = false

    init {
        ExternalLiveBus.updateEnabledStatus(application)
        observePreferences()
        observeFavorites()
        observeAudio()
        observeExternalBus()
        startSystemClock()
    }

    private fun observePreferences() {
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                _uiState.update { state ->
                    val clearExternal = !prefs.syncExternalApps && state.music.isShowingExternal
                    state.copy(
                        preferences = prefs,
                        music = if (clearExternal) state.music.copy(externalTrack = null, isPlaying = false) else state.music,
                    )
                }
                refreshFormattedClock()
            }
        }
    }

    private fun observeFavorites() {
        viewModelScope.launch {
            prefsRepo.favoritesFlow.collect { contacts ->
                _uiState.update { state -> state.copy(favorites = contacts) }
            }
        }
    }

    private fun observeAudio() {
        viewModelScope.launch {
            audioEngine.snapshot.collect { snap ->
                // External MediaSession takes priority when enabled and active
                if (_uiState.value.music.isShowingExternal) return@collect
                val finishedNow = snap.completedCount > lastCompletedCount
                if (finishedNow) {
                    lastCompletedCount = snap.completedCount
                    nextTrack(autoPlay = true)
                    return@collect
                }
                _uiState.update { state ->
                    state.copy(
                        music = state.music.copy(
                            isPlaying = snap.isPlaying,
                            positionMs = snap.positionMs,
                            durationMs = snap.durationMs,
                            audioLevels = snap.levels,
                        )
                    )
                }
            }
        }
    }

    private fun observeExternalBus() {
        viewModelScope.launch {
            ExternalLiveBus.state.collect { bus ->
                val syncEnabled = _uiState.value.preferences.syncExternalApps
                val extCall = if (syncEnabled) bus.call else null
                val extMedia = if (syncEnabled) bus.media else null

                // Handle real external call notifications
                if (extCall != null) {
                    val isNewCall = extCall.key != lastExternalCallKey
                    lastExternalCallKey = extCall.key
                    val contact = FavoriteContact(
                        id = extCall.key,
                        name = extCall.callerName,
                        phoneNumber = extCall.subtitle,
                        roleLabel = "${extCall.appLabel} · ${extCall.subtitle}",
                        avatarRes = null,
                    )
                    val elapsedSec = if (extCall.isOngoing && !extCall.isRinging) {
                        ((System.currentTimeMillis() - extCall.postedAtMillis) / 1000L).toInt().coerceAtLeast(0)
                    } else 0

                    _uiState.update { state ->
                        state.copy(
                            listenerEnabled = bus.isListenerEnabled,
                            listenerConnected = bus.isServiceConnected,
                            externalClockAlert = bus.clockAlertText,
                            recentExternalEvents = bus.recentEvents,
                            activityMode = if (extCall.isRinging) IslandActivityMode.CALL_RINGING else IslandActivityMode.CALL_ACTIVE,
                            isIslandExpanded = if (isNewCall) true else state.isIslandExpanded,
                            call = CallState(
                                contact = contact,
                                isRinging = extCall.isRinging,
                                isActive = !extCall.isRinging,
                                durationSeconds = elapsedSec,
                                isExternalCall = true,
                                externalAppLabel = extCall.appLabel,
                            ),
                        )
                    }
                    if (isNewCall && !extCall.isRinging) {
                        startCallDurationCounter(elapsedSec)
                    }
                    return@collect
                } else if (lastExternalCallKey != null) {
                    lastExternalCallKey = null
                    callDurationJob?.cancel()
                    _uiState.update { state ->
                        state.copy(
                            call = CallState(),
                            activityMode = if (state.call.isExternalCall) IslandActivityMode.CLOCK else state.activityMode,
                            isIslandExpanded = if (state.call.isExternalCall) false else state.isIslandExpanded,
                        )
                    }
                }

                // Handle real external music/media sessions
                if (extMedia != null && (extMedia.isPlaying || _uiState.value.music.isShowingExternal)) {
                    if (extMedia.isPlaying && !lastExternalMediaPlaying) {
                        // Gently pause built-in synth if user starts Spotify/YouTube Music
                        audioEngine.pause()
                    }
                    lastExternalMediaPlaying = extMedia.isPlaying
                    val t = extMedia.positionMs / 1000.0
                    val levels = if (extMedia.isPlaying) {
                        listOf(
                            0.28f + 0.62f * abs(sin(t * 2.9)).toFloat(),
                            0.34f + 0.58f * abs(sin(t * 3.7 + 0.7)).toFloat(),
                            0.42f + 0.54f * abs(sin(t * 4.3 + 1.5)).toFloat(),
                            0.30f + 0.60f * abs(sin(t * 3.1 + 2.3)).toFloat(),
                            0.24f + 0.56f * abs(sin(t * 2.4 + 3.0)).toFloat(),
                        )
                    } else {
                        listOf(0.22f, 0.28f, 0.34f, 0.26f, 0.22f)
                    }
                    val track = TrackItem(
                        id = "ext_${extMedia.packageName}",
                        title = extMedia.title,
                        artist = "${extMedia.artist} · ${extMedia.appLabel}",
                        durationMs = extMedia.durationMs,
                        artworkBitmap = extMedia.artwork,
                        isExternalSource = true,
                        sourceAppLabel = extMedia.appLabel,
                        accentHint = _uiState.value.preferences.accent,
                    )
                    _uiState.update { state ->
                        val showMusicMode = extMedia.isPlaying &&
                            state.activityMode != IslandActivityMode.CALL_RINGING &&
                            state.activityMode != IslandActivityMode.CALL_ACTIVE
                        state.copy(
                            listenerEnabled = bus.isListenerEnabled,
                            listenerConnected = bus.isServiceConnected,
                            externalClockAlert = bus.clockAlertText,
                            recentExternalEvents = bus.recentEvents,
                            activityMode = if (showMusicMode) IslandActivityMode.MUSIC else state.activityMode,
                            music = state.music.copy(
                                externalTrack = track,
                                isPlaying = extMedia.isPlaying,
                                positionMs = extMedia.positionMs,
                                durationMs = extMedia.durationMs,
                                audioLevels = levels,
                            ),
                        )
                    }
                } else {
                    lastExternalMediaPlaying = false
                    _uiState.update { state ->
                        val clearing = state.music.isShowingExternal
                        state.copy(
                            listenerEnabled = bus.isListenerEnabled,
                            listenerConnected = bus.isServiceConnected,
                            externalClockAlert = bus.clockAlertText,
                            recentExternalEvents = bus.recentEvents,
                            music = if (clearing) state.music.copy(externalTrack = null, isPlaying = false) else state.music,
                        )
                    }
                }
            }
        }
    }

    private fun startSystemClock() {
        refreshFormattedClock()
        viewModelScope.launch {
            while (isActive) {
                refreshFormattedClock()
                delay(1000L)
            }
        }
    }

    private fun refreshFormattedClock() {
        val now = Date()
        val use24h = _uiState.value.preferences.use24HourClock
        val timeFmt = SimpleDateFormat(if (use24h) "HH:mm" else "h:mm", Locale.getDefault())
        val secFmt = SimpleDateFormat(if (use24h) "HH:mm:ss" else "h:mm:ss", Locale.getDefault())
        val amPmFmt = SimpleDateFormat("a", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        _uiState.update { state ->
            state.copy(
                formattedTime = timeFmt.format(now),
                formattedTimeWithSeconds = secFmt.format(now),
                amPmLabel = if (use24h) "" else amPmFmt.format(now),
                formattedDate = dateFmt.format(now),
            )
        }
    }

    fun updateCutoutMetrics(metrics: CutoutMetrics) {
        _uiState.update { it.copy(cutoutMetrics = metrics) }
    }

    fun refreshPermissionsAndListener() {
        val notifGranted = notificationHelper.hasPermission()
        val app = getApplication<Application>()
        ExternalLiveBus.updateEnabledStatus(app)
        val listenerEnabled = ExternalLiveBus.isListenerEnabled(app)
        _uiState.update {
            it.copy(
                notificationsGranted = notifGranted,
                listenerEnabled = listenerEnabled,
                listenerConnected = ExternalLiveBus.state.value.isServiceConnected,
            )
        }
    }

    fun openNotificationListenerSettings() {
        ExternalLiveBus.openNotificationListenerSettings(getApplication())
    }

    fun selectTab(tab: IslandTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun selectClockSubTab(subTab: ClockSubTab) {
        _uiState.update { it.copy(clockSubTab = subTab) }
    }

    fun toggleIslandExpanded() {
        _uiState.update { it.copy(isIslandExpanded = !it.isIslandExpanded) }
    }

    fun setIslandExpanded(expanded: Boolean) {
        _uiState.update { it.copy(isIslandExpanded = expanded) }
    }

    fun setDeskClockMode(enabled: Boolean) {
        _uiState.update { it.copy(isDeskClockMode = enabled, isIslandExpanded = false) }
    }

    fun setActivityMode(mode: IslandActivityMode, expand: Boolean = false) {
        _uiState.update {
            it.copy(
                activityMode = mode,
                isIslandExpanded = if (mode == IslandActivityMode.IDLE) false else expand,
            )
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun postStatusMessage(msg: String) {
        _uiState.update { it.copy(statusMessage = msg) }
    }

    // ---- Music Controls (routes to live MediaController when external source is active) ----
    fun toggleMusicPlayPause() {
        if (_uiState.value.music.isShowingExternal) {
            ExternalLiveBus.mediaPlayPause()
            return
        }
        val track = _uiState.value.music.currentTrack
        audioEngine.togglePlayPause(track)
        val willPlay = !_uiState.value.music.isPlaying
        if (willPlay) {
            _uiState.update { it.copy(activityMode = IslandActivityMode.MUSIC) }
        }
        if (_uiState.value.preferences.syncNotifications && notificationHelper.hasPermission()) {
            notificationHelper.postMusicUpdate(
                title = track.title,
                artist = track.artist,
                progress = (_uiState.value.music.positionMs / 1000L).toInt(),
                max = (track.durationMs / 1000L).toInt().coerceAtLeast(1),
                isPlaying = willPlay,
            )
        }
    }

    fun selectTrack(index: Int, autoPlay: Boolean = true) {
        val tracks = _uiState.value.music.tracks
        val safeIdx = index.coerceIn(0, tracks.lastIndex)
        val track = tracks[safeIdx]
        _uiState.update {
            it.copy(
                activityMode = IslandActivityMode.MUSIC,
                music = it.music.copy(
                    externalTrack = null,
                    currentIndex = safeIdx,
                    positionMs = 0L,
                    durationMs = track.durationMs,
                ),
            )
        }
        if (autoPlay) {
            audioEngine.loadAndPlay(track)
            if (_uiState.value.preferences.syncNotifications && notificationHelper.hasPermission()) {
                notificationHelper.postMusicUpdate(
                    title = track.title,
                    artist = track.artist,
                    progress = 0,
                    max = (track.durationMs / 1000L).toInt().coerceAtLeast(1),
                    isPlaying = true,
                )
            }
        }
    }

    fun nextTrack(autoPlay: Boolean = _uiState.value.music.isPlaying) {
        if (_uiState.value.music.isShowingExternal) {
            ExternalLiveBus.mediaNext()
            return
        }
        val count = _uiState.value.music.tracks.size
        val nextIdx = (_uiState.value.music.currentIndex + 1) % count
        selectTrack(nextIdx, autoPlay = autoPlay)
    }

    fun previousTrack() {
        if (_uiState.value.music.isShowingExternal) {
            ExternalLiveBus.mediaPrevious()
            return
        }
        val count = _uiState.value.music.tracks.size
        val prevIdx = if (_uiState.value.music.currentIndex - 1 < 0) count - 1 else _uiState.value.music.currentIndex - 1
        selectTrack(prevIdx, autoPlay = _uiState.value.music.isPlaying)
    }

    fun seekMusicTo(positionMs: Long) {
        if (_uiState.value.music.isShowingExternal) {
            ExternalLiveBus.mediaSeekTo(positionMs)
            return
        }
        audioEngine.seekTo(positionMs)
    }

    fun importLocalAudio(uri: Uri) {
        val app = getApplication<Application>()
        runCatching {
            app.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        viewModelScope.launch {
            val (title, durationMs) = audioEngine.resolveLocalAudioMeta(uri)
            val newTrack = TrackItem(
                id = "local_${UUID.randomUUID()}",
                title = title,
                artist = "Local Audio File",
                durationMs = durationMs,
                artworkRes = null,
                localUri = uri.toString(),
                accentHint = _uiState.value.preferences.accent,
            )
            _uiState.update { state ->
                val updatedList = state.music.tracks + newTrack
                state.copy(
                    activityMode = IslandActivityMode.MUSIC,
                    isIslandExpanded = true,
                    music = state.music.copy(
                        externalTrack = null,
                        tracks = updatedList,
                        currentIndex = updatedList.lastIndex,
                        positionMs = 0L,
                        durationMs = durationMs,
                    ),
                    statusMessage = "Loaded \"$title\"",
                )
            }
            audioEngine.loadAndPlay(newTrack)
        }
    }

    // ---- Timer Controls ----
    fun setTimerPreset(seconds: Int) {
        timerJob?.cancel()
        val safe = seconds.coerceAtLeast(10)
        _uiState.update {
            it.copy(
                timer = TimerState(
                    totalSeconds = safe,
                    remainingSeconds = safe,
                    isRunning = false,
                    completedBannerVisible = false,
                )
            )
        }
    }

    fun adjustTimerSeconds(delta: Int) {
        val current = _uiState.value.timer
        val next = (current.remainingSeconds + delta).coerceIn(10, 3600)
        val nextTotal = if (!current.isRunning) next else maxOf(current.totalSeconds, next)
        _uiState.update {
            it.copy(
                timer = current.copy(
                    totalSeconds = nextTotal,
                    remainingSeconds = next,
                    completedBannerVisible = false,
                )
            )
        }
    }

    fun toggleTimer() {
        val current = _uiState.value.timer
        if (current.isRunning) pauseTimer() else startTimer()
    }

    private fun startTimer() {
        val initialRemaining = _uiState.value.timer.remainingSeconds.takeIf { it > 0 }
            ?: _uiState.value.timer.totalSeconds
        _uiState.update {
            it.copy(
                activityMode = IslandActivityMode.TIMER,
                timer = it.timer.copy(
                    remainingSeconds = initialRemaining,
                    isRunning = true,
                    completedBannerVisible = false,
                ),
            )
        }
        if (_uiState.value.preferences.syncNotifications && notificationHelper.hasPermission()) {
            notificationHelper.postTimerUpdate(
                remainingMs = initialRemaining * 1000L,
                totalMs = _uiState.value.timer.totalSeconds * 1000L,
                isRunning = true,
            )
        }
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val nowState = _uiState.value.timer
                if (!nowState.isRunning) break
                val next = nowState.remainingSeconds - 1
                if (next <= 0) {
                    _uiState.update {
                        it.copy(
                            activityMode = IslandActivityMode.TIMER,
                            isIslandExpanded = true,
                            timer = it.timer.copy(
                                remainingSeconds = 0,
                                isRunning = false,
                                completedBannerVisible = true,
                            ),
                            statusMessage = "Timer finished",
                        )
                    }
                    notificationHelper.cancelLiveUpdate()
                    break
                } else {
                    _uiState.update { it.copy(timer = it.timer.copy(remainingSeconds = next)) }
                }
            }
        }
    }

    fun pauseTimer() {
        timerJob?.cancel()
        _uiState.update { it.copy(timer = it.timer.copy(isRunning = false)) }
        if (_uiState.value.preferences.syncNotifications && notificationHelper.hasPermission()) {
            notificationHelper.postTimerUpdate(
                remainingMs = _uiState.value.timer.remainingSeconds * 1000L,
                totalMs = _uiState.value.timer.totalSeconds * 1000L,
                isRunning = false,
            )
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        _uiState.update {
            it.copy(
                timer = it.timer.copy(
                    remainingSeconds = it.timer.totalSeconds,
                    isRunning = false,
                    completedBannerVisible = false,
                )
            )
        }
        notificationHelper.cancelLiveUpdate()
    }

    // ---- Stopwatch Controls ----
    fun toggleStopwatch() {
        if (_uiState.value.stopwatch.isRunning) {
            stopwatchJob?.cancel()
            _uiState.update { it.copy(stopwatch = it.stopwatch.copy(isRunning = false)) }
        } else {
            val baseElapsed = _uiState.value.stopwatch.elapsedMillis
            val startedAt = System.currentTimeMillis() - baseElapsed
            _uiState.update {
                it.copy(
                    activityMode = IslandActivityMode.STOPWATCH,
                    stopwatch = it.stopwatch.copy(isRunning = true),
                )
            }
            stopwatchJob?.cancel()
            stopwatchJob = viewModelScope.launch {
                while (isActive) {
                    delay(40L)
                    _uiState.update {
                        it.copy(
                            stopwatch = it.stopwatch.copy(
                                elapsedMillis = System.currentTimeMillis() - startedAt
                            )
                        )
                    }
                }
            }
        }
    }

    fun recordStopwatchLap() {
        val elapsed = _uiState.value.stopwatch.elapsedMillis
        if (elapsed <= 0L) return
        _uiState.update {
            it.copy(stopwatch = it.stopwatch.copy(laps = listOf(elapsed) + it.stopwatch.laps))
        }
    }

    fun resetStopwatch() {
        stopwatchJob?.cancel()
        _uiState.update { it.copy(stopwatch = StopwatchState()) }
    }

    // ---- Call Actions (real PendingIntent for external calls, preview otherwise) ----
    fun triggerIncomingCallPreview(contact: FavoriteContact? = null, alsoPostNotification: Boolean = false) {
        callDurationJob?.cancel()
        val target = contact ?: _uiState.value.favorites.firstOrNull() ?: CallState().contact
        _uiState.update {
            it.copy(
                activityMode = IslandActivityMode.CALL_RINGING,
                isIslandExpanded = true,
                call = CallState(
                    contact = target,
                    isRinging = true,
                    isActive = false,
                    durationSeconds = 0,
                    isExternalCall = false,
                ),
            )
        }
        if (alsoPostNotification && notificationHelper.hasPermission()) {
            notificationHelper.postCallPreview(target.name, target.roleLabel)
        }
    }

    fun answerPreviewCall() {
        if (_uiState.value.call.isExternalCall) {
            ExternalLiveBus.triggerAnswerCall()
            return
        }
        _uiState.update {
            it.copy(
                activityMode = IslandActivityMode.CALL_ACTIVE,
                isIslandExpanded = true,
                call = it.call.copy(isRinging = false, isActive = true, durationSeconds = 0),
            )
        }
        startCallDurationCounter(0)
    }

    private fun startCallDurationCounter(initialSeconds: Int) {
        callDurationJob?.cancel()
        callDurationJob = viewModelScope.launch {
            var secs = initialSeconds
            while (isActive) {
                delay(1000L)
                secs += 1
                _uiState.update { it.copy(call = it.call.copy(durationSeconds = secs)) }
            }
        }
    }

    fun declineOrEndPreviewCall() {
        if (_uiState.value.call.isExternalCall) {
            ExternalLiveBus.triggerDeclineCall()
        }
        callDurationJob?.cancel()
        val fallbackMode = when {
            _uiState.value.music.isPlaying -> IslandActivityMode.MUSIC
            _uiState.value.timer.isRunning -> IslandActivityMode.TIMER
            _uiState.value.stopwatch.isRunning -> IslandActivityMode.STOPWATCH
            else -> IslandActivityMode.CLOCK
        }
        _uiState.update {
            it.copy(
                activityMode = fallbackMode,
                isIslandExpanded = false,
                call = CallState(),
            )
        }
    }

    fun toggleCallMute() {
        _uiState.update { it.copy(call = it.call.copy(isMuted = !it.call.isMuted)) }
    }

    fun toggleCallSpeaker() {
        _uiState.update { it.copy(call = it.call.copy(isSpeaker = !it.call.isSpeaker)) }
    }

    fun addFavoriteContact(name: String, phone: String, role: String, avatarUri: String?) {
        val cleanName = name.trim()
        val cleanPhone = phone.trim()
        if (cleanName.isEmpty() || cleanPhone.isEmpty()) return
        val newContact = FavoriteContact(
            id = "fav_${UUID.randomUUID()}",
            name = cleanName,
            phoneNumber = cleanPhone,
            roleLabel = role.trim().ifEmpty { "Favorite" },
            avatarRes = null,
            avatarUri = avatarUri,
        )
        val updated = _uiState.value.favorites + newContact
        _uiState.update { it.copy(favorites = updated, statusMessage = "Added $cleanName") }
        viewModelScope.launch { prefsRepo.saveFavorites(updated) }
    }

    fun removeFavoriteContact(id: String) {
        val updated = _uiState.value.favorites.filterNot { it.id == id }
        _uiState.update { it.copy(favorites = updated) }
        viewModelScope.launch { prefsRepo.saveFavorites(updated) }
    }

    // ---- Notifications ----
    fun sendStatusBarPing() {
        val state = _uiState.value
        if (!notificationHelper.hasPermission()) {
            postStatusMessage("Enable notifications to send status-bar alerts.")
            return
        }
        when (state.activityMode) {
            IslandActivityMode.MUSIC -> notificationHelper.postMusicUpdate(
                title = state.music.currentTrack.title,
                artist = state.music.currentTrack.artist,
                progress = (state.music.positionMs / 1000L).toInt(),
                max = (state.music.durationMs / 1000L).toInt().coerceAtLeast(1),
                isPlaying = state.music.isPlaying,
            )
            IslandActivityMode.TIMER -> notificationHelper.postTimerUpdate(
                remainingMs = state.timer.remainingSeconds * 1000L,
                totalMs = state.timer.totalSeconds * 1000L,
                isRunning = state.timer.isRunning,
            )
            IslandActivityMode.CALL_RINGING, IslandActivityMode.CALL_ACTIVE -> {
                notificationHelper.postCallPreview(state.call.contact.name, state.call.contact.roleLabel)
            }
            else -> notificationHelper.postClockPing(state.formattedTime, state.formattedDate)
        }
        postStatusMessage("Status bar update sent — no overlay needed")
    }

    // ---- Preferences ----
    fun updatePreferences(transform: (IslandPreferences) -> IslandPreferences) {
        val updated = transform(_uiState.value.preferences)
        _uiState.update { it.copy(preferences = updated) }
        refreshFormattedClock()
        viewModelScope.launch { prefsRepo.savePreferences(updated) }
    }

    fun updateOffsetX(value: Float) = updatePreferences { it.copy(offsetXDp = value) }
    fun updateOffsetY(value: Float) = updatePreferences { it.copy(offsetYDp = value) }
    fun updatePillHeight(value: Float) = updatePreferences { it.copy(pillHeightDp = value) }
    fun updateWidthScale(value: Float) = updatePreferences { it.copy(widthScale = value) }
    fun updateAccent(accent: IslandAccent) = updatePreferences { it.copy(accent = accent) }
    fun updateIdleStyle(style: IdleStyle) = updatePreferences { it.copy(idleStyle = style) }
    fun updateAnchor(anchor: CutoutAnchor) = updatePreferences { it.copy(anchor = anchor) }
    fun updateMotionStyle(style: MotionStyle) = updatePreferences { it.copy(motionStyle = style) }

    fun resetPreferences() {
        _uiState.update {
            it.copy(
                preferences = IslandPreferences(),
                statusMessage = "Calibration reset to defaults",
            )
        }
        viewModelScope.launch { prefsRepo.resetPreferences() }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        stopwatchJob?.cancel()
        callDurationJob?.cancel()
        audioEngine.release()
    }
}
