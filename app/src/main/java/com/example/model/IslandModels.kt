package com.example.model

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.service.ExternalEventLog
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberGlow
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCoralGlow
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentCyanGlow
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentEmeraldGlow

enum class IslandTab(val label: String) {
    STUDIO("Island"),
    MUSIC("Music"),
    CLOCK("Clock"),
    CALLS("Calls"),
    SETTINGS("Tune"),
}

enum class IslandActivityMode(val label: String) {
    IDLE("Idle"),
    MUSIC("Music"),
    CLOCK("Clock"),
    TIMER("Timer"),
    STOPWATCH("Stopwatch"),
    CALL_RINGING("Incoming"),
    CALL_ACTIVE("On Call"),
}

enum class IslandAccent(
    val displayName: String,
    val primaryColor: Color,
    val glowColor: Color,
) {
    CYAN("Cyan", AccentCyan, AccentCyanGlow),
    CORAL("Coral", AccentCoral, AccentCoralGlow),
    AMBER("Amber", AccentAmber, AccentAmberGlow),
    EMERALD("Emerald", AccentEmerald, AccentEmeraldGlow),
}

enum class IdleStyle(val displayName: String) {
    COMPACT_PILL("Capsule"),
    CLOCK_PILL("Clock"),
    MINIMAL_DOT("Dot"),
}

enum class CutoutAnchor(val displayName: String) {
    AUTO("Auto"),
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right"),
}

enum class MotionStyle(val displayName: String) {
    PLAYFUL("Playful"),
    SMOOTH("Smooth"),
    SNAPPY("Snappy"),
}

enum class ClockSubTab(val displayName: String) {
    CLOCK("Clock"),
    TIMER("Timer"),
    STOPWATCH("Stopwatch"),
}

@Immutable
data class TrackItem(
    val id: String,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val artworkRes: Int? = null,
    val artworkBitmap: Bitmap? = null,
    val localUri: String? = null,
    val isExternalSource: Boolean = false,
    val sourceAppLabel: String? = null,
    val rootFreqHz: Double = 220.0,
    val chordRatios: List<Double> = listOf(1.0, 1.25, 1.5),
    val accentHint: IslandAccent = IslandAccent.CYAN,
)

@Immutable
data class FavoriteContact(
    val id: String,
    val name: String,
    val phoneNumber: String,
    val roleLabel: String,
    val avatarRes: Int? = R.drawable.img_contact_avatar,
    val avatarUri: String? = null,
)

@Immutable
data class CutoutMetrics(
    val hasHardwareCutout: Boolean = false,
    val widthDp: Float = 30f,
    val heightDp: Float = 30f,
    val topDp: Float = 10f,
    val centerOffsetFromCenterDp: Float = 0f,
    val description: String = "Adaptive top center anchor",
)

@Immutable
data class IslandPreferences(
    val offsetXDp: Float = 0f,
    val offsetYDp: Float = 0f,
    val pillHeightDp: Float = 36f,
    val widthScale: Float = 1.0f,
    val accent: IslandAccent = IslandAccent.CYAN,
    val idleStyle: IdleStyle = IdleStyle.CLOCK_PILL,
    val anchor: CutoutAnchor = CutoutAnchor.AUTO,
    val motionStyle: MotionStyle = MotionStyle.PLAYFUL,
    val glowHaloEnabled: Boolean = true,
    val use24HourClock: Boolean = false,
    val showSeconds: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val syncNotifications: Boolean = true,
    val syncExternalApps: Boolean = true,
)

@Immutable
data class CallState(
    val contact: FavoriteContact = DefaultCatalog.defaultContacts.first(),
    val isRinging: Boolean = false,
    val isActive: Boolean = false,
    val isMuted: Boolean = false,
    val isSpeaker: Boolean = false,
    val durationSeconds: Int = 0,
    val isExternalCall: Boolean = false,
    val externalAppLabel: String? = null,
)

@Immutable
data class TimerState(
    val totalSeconds: Int = 300,
    val remainingSeconds: Int = 300,
    val isRunning: Boolean = false,
    val completedBannerVisible: Boolean = false,
)

@Immutable
data class StopwatchState(
    val elapsedMillis: Long = 0L,
    val isRunning: Boolean = false,
    val laps: List<Long> = emptyList(),
)

@Immutable
data class MusicState(
    val tracks: List<TrackItem> = DefaultCatalog.builtInTracks,
    val currentIndex: Int = 0,
    val externalTrack: TrackItem? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = DefaultCatalog.builtInTracks.first().durationMs,
    val audioLevels: List<Float> = listOf(0.28f, 0.55f, 0.85f, 0.42f, 0.68f),
) {
    val currentTrack: TrackItem
        get() = externalTrack ?: tracks.getOrElse(currentIndex) { tracks.first() }
    val isShowingExternal: Boolean
        get() = externalTrack != null
}

@Immutable
data class IslandUiState(
    val currentTab: IslandTab = IslandTab.STUDIO,
    val clockSubTab: ClockSubTab = ClockSubTab.CLOCK,
    val activityMode: IslandActivityMode = IslandActivityMode.CLOCK,
    val isIslandExpanded: Boolean = false,
    val isDeskClockMode: Boolean = false,
    val formattedTime: String = "09:41",
    val formattedTimeWithSeconds: String = "09:41:00",
    val amPmLabel: String = "AM",
    val formattedDate: String = "Tue, Dec 22",
    val cutoutMetrics: CutoutMetrics = CutoutMetrics(),
    val preferences: IslandPreferences = IslandPreferences(),
    val music: MusicState = MusicState(),
    val timer: TimerState = TimerState(),
    val stopwatch: StopwatchState = StopwatchState(),
    val call: CallState = CallState(),
    val favorites: List<FavoriteContact> = DefaultCatalog.defaultContacts,
    val notificationsGranted: Boolean = false,
    val listenerEnabled: Boolean = false,
    val listenerConnected: Boolean = false,
    val externalClockAlert: String? = null,
    val recentExternalEvents: List<ExternalEventLog> = emptyList(),
    val statusMessage: String? = null,
)

object DefaultCatalog {
    val builtInTracks = listOf(
        TrackItem(
            id = "midnight_horizon",
            title = "Midnight Horizon",
            artist = "Orbit Ambient · 432Hz Pad",
            durationMs = 180_000L,
            artworkRes = R.drawable.img_album_midnight,
            rootFreqHz = 196.0,
            chordRatios = listOf(1.0, 1.189, 1.498, 1.782),
            accentHint = IslandAccent.CYAN,
        ),
        TrackItem(
            id = "solar_drift",
            title = "Solar Drift",
            artist = "Warm Glass · Lo-Fi Drone",
            durationMs = 165_000L,
            artworkRes = R.drawable.img_album_solar,
            rootFreqHz = 220.0,
            chordRatios = listOf(1.0, 1.26, 1.498, 1.888),
            accentHint = IslandAccent.AMBER,
        ),
        TrackItem(
            id = "rain_on_glass",
            title = "Rain on Glass",
            artist = "Emerald Mist · Calm Waves",
            durationMs = 210_000L,
            artworkRes = R.drawable.img_album_rain,
            rootFreqHz = 174.61,
            chordRatios = listOf(1.0, 1.2, 1.5, 2.0),
            accentHint = IslandAccent.EMERALD,
        ),
    )

    val defaultContacts = listOf(
        FavoriteContact(
            id = "maya_chen",
            name = "Maya Chen",
            phoneNumber = "+1 415 555 0194",
            roleLabel = "Design Studio",
            avatarRes = R.drawable.img_contact_avatar,
        ),
        FavoriteContact(
            id = "home_line",
            name = "Home Desk",
            phoneNumber = "+1 415 555 0142",
            roleLabel = "Landline",
            avatarRes = null,
        ),
        FavoriteContact(
            id = "alex_rivera",
            name = "Alex Rivera",
            phoneNumber = "+1 415 555 0168",
            roleLabel = "Mobile",
            avatarRes = null,
        ),
    )
}
