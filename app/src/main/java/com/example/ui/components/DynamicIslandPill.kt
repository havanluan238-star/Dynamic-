package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CutoutAnchor
import com.example.model.IdleStyle
import com.example.model.IslandActivityMode
import com.example.model.IslandUiState
import com.example.model.MotionStyle
import com.example.ui.theme.CallAcceptGreen
import com.example.ui.theme.CallDeclineRed
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SurfaceGlassHigh
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DynamicIslandPill(
    state: IslandUiState,
    topAnchorDp: Dp,
    onToggleExpand: () -> Unit,
    onCollapse: () -> Unit,
    onEnterDeskClock: () -> Unit,
    onToggleMusic: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
    onSeekMusic: (Long) -> Unit,
    onToggleTimer: () -> Unit,
    onAddMinuteTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onToggleStopwatch: () -> Unit,
    onLapStopwatch: () -> Unit,
    onResetStopwatch: () -> Unit,
    onAnswerCall: () -> Unit,
    onDeclineOrEndCall: () -> Unit,
    onToggleCallMute: () -> Unit,
    onToggleCallSpeaker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val prefs = state.preferences
    val accent = prefs.accent.primaryColor
    val glow = prefs.accent.glowColor
    val haptics = LocalHapticFeedback.current
    val expanded = state.isIslandExpanded
    val mode = state.activityMode

    val damping = when (prefs.motionStyle) {
        MotionStyle.PLAYFUL -> Spring.DampingRatioMediumBouncy
        MotionStyle.SMOOTH -> Spring.DampingRatioLowBouncy
        MotionStyle.SNAPPY -> Spring.DampingRatioNoBouncy
    }
    val stiffness = when (prefs.motionStyle) {
        MotionStyle.PLAYFUL -> Spring.StiffnessMediumLow
        MotionStyle.SMOOTH -> Spring.StiffnessLow
        MotionStyle.SNAPPY -> Spring.StiffnessHigh
    }

    val ringPulseTransition = rememberInfiniteTransition(label = "ring_pulse")
    val ringGlowAlpha by ringPulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (mode == IslandActivityMode.CALL_RINGING) 520 else 1500,
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glow_alpha",
    )

    val activeBorderColor = when {
        mode == IslandActivityMode.CALL_RINGING -> CallAcceptGreen.copy(alpha = ringGlowAlpha)
        mode == IslandActivityMode.CALL_ACTIVE -> CallAcceptGreen.copy(alpha = 0.65f)
        state.timer.completedBannerVisible -> CallDeclineRed.copy(alpha = ringGlowAlpha)
        prefs.glowHaloEnabled && (expanded || mode != IslandActivityMode.IDLE) ->
            accent.copy(alpha = if (expanded) 0.55f else 0.42f * (0.65f + ringGlowAlpha * 0.5f))
        else -> Color.White.copy(alpha = 0.14f)
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val availableWidth = maxWidth
        val maxExpandedWidth = (availableWidth - 24.dp).coerceAtMost(380.dp)

        val baseCompactWidth = when (mode) {
            IslandActivityMode.IDLE -> when (prefs.idleStyle) {
                IdleStyle.MINIMAL_DOT -> 44.dp
                IdleStyle.COMPACT_PILL -> 118.dp
                IdleStyle.CLOCK_PILL -> 148.dp
            }
            IslandActivityMode.CLOCK -> 162.dp
            IslandActivityMode.MUSIC -> 186.dp
            IslandActivityMode.TIMER -> 172.dp
            IslandActivityMode.STOPWATCH -> 188.dp
            IslandActivityMode.CALL_RINGING -> 204.dp
            IslandActivityMode.CALL_ACTIVE -> 184.dp
        }

        val targetWidth = if (expanded) {
            maxExpandedWidth
        } else {
            (baseCompactWidth * prefs.widthScale).coerceIn(44.dp, maxExpandedWidth)
        }

        val targetHeight = if (expanded) {
            when (mode) {
                IslandActivityMode.MUSIC -> 198.dp
                IslandActivityMode.CALL_RINGING -> 162.dp
                IslandActivityMode.CALL_ACTIVE -> 168.dp
                IslandActivityMode.TIMER -> 158.dp
                IslandActivityMode.STOPWATCH -> 156.dp
                else -> 136.dp
            }
        } else {
            prefs.pillHeightDp.dp.coerceIn(30.dp, 50.dp)
        }

        val targetCorner = if (expanded) 34.dp else targetHeight / 2f

        val animWidth by animateDpAsState(
            targetValue = targetWidth,
            animationSpec = spring(dampingRatio = damping, stiffness = stiffness),
            label = "island_width",
        )
        val animHeight by animateDpAsState(
            targetValue = targetHeight,
            animationSpec = spring(dampingRatio = damping, stiffness = stiffness),
            label = "island_height",
        )
        val animCorner by animateDpAsState(
            targetValue = targetCorner,
            animationSpec = spring(dampingRatio = damping, stiffness = stiffness),
            label = "island_corner",
        )

        val baseHorizontalAlignment = if (expanded) {
            Alignment.TopCenter
        } else {
            when (prefs.anchor) {
                CutoutAnchor.LEFT -> Alignment.TopStart
                CutoutAnchor.RIGHT -> Alignment.TopEnd
                CutoutAnchor.CENTER -> Alignment.TopCenter
                CutoutAnchor.AUTO -> Alignment.TopCenter
            }
        }

        val edgePad = if (!expanded && (prefs.anchor == CutoutAnchor.LEFT || prefs.anchor == CutoutAnchor.RIGHT)) {
            16.dp
        } else {
            0.dp
        }

        val autoOffset = if (!expanded && prefs.anchor == CutoutAnchor.AUTO) {
            state.cutoutMetrics.centerOffsetFromCenterDp.dp
        } else {
            0.dp
        }

        val offsetX = if (expanded) 0.dp else autoOffset + prefs.offsetXDp.dp
        val offsetY = topAnchorDp + prefs.offsetYDp.dp

        val islandDescription = stringResource(R.string.cd_island_pill)

        Box(
            modifier = Modifier
                .align(baseHorizontalAlignment)
                .padding(horizontal = edgePad)
                .offset(x = offsetX, y = offsetY),
        ) {
            // Outer radial glow halo when enabled
            if (prefs.glowHaloEnabled && (expanded || mode != IslandActivityMode.IDLE)) {
                Box(
                    modifier = Modifier
                        .size(width = animWidth, height = animHeight)
                        .shadow(
                            elevation = if (expanded) 26.dp else 14.dp,
                            shape = RoundedCornerShape(animCorner),
                            ambientColor = if (mode == IslandActivityMode.CALL_RINGING) CallAcceptGreen else glow,
                            spotColor = if (mode == IslandActivityMode.CALL_RINGING) CallAcceptGreen else accent,
                        )
                        .background(Color.Transparent, RoundedCornerShape(animCorner))
                )
            }

            Surface(
                modifier = Modifier
                    .size(width = animWidth, height = animHeight)
                    .testTag("dynamic_island_pill")
                    .semantics { contentDescription = islandDescription }
                    .pointerInput(expanded) {
                        detectVerticalDragGestures { _, dragAmount ->
                            if (expanded && dragAmount < -18f) {
                                onCollapse()
                            } else if (!expanded && dragAmount > 18f) {
                                onToggleExpand()
                            }
                        }
                    }
                    .combinedClickable(
                        onClick = {
                            if (prefs.hapticsEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onToggleExpand()
                        },
                        onLongClick = {
                            if (prefs.hapticsEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            onEnterDeskClock()
                        },
                    ),
                shape = RoundedCornerShape(animCorner),
                color = VoidBlack,
                border = BorderStroke(
                    width = if (expanded) 1.25.dp else 1.dp,
                    color = activeBorderColor,
                ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (expanded) {
                                Brush.radialGradient(
                                    colors = listOf(
                                        accent.copy(alpha = 0.14f),
                                        Color.Transparent,
                                    ),
                                )
                            } else {
                                Brush.horizontalGradient(
                                    colors = listOf(VoidBlack, VoidBlack)
                                )
                            }
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = Pair(expanded, mode),
                        transitionSpec = {
                            (fadeIn(tween(180)) + scaleIn(initialScale = 0.92f, animationSpec = tween(200))) togetherWith
                                (fadeOut(tween(120)) + scaleOut(targetScale = 0.94f, animationSpec = tween(140)))
                        },
                        label = "island_content",
                    ) { (isExp, activeMode) ->
                        if (!isExp) {
                            CollapsedPillContent(
                                state = state,
                                mode = activeMode,
                                accent = accent,
                                glow = glow,
                            )
                        } else {
                            ExpandedPillContent(
                                state = state,
                                mode = activeMode,
                                accent = accent,
                                glow = glow,
                                onCollapse = onCollapse,
                                onEnterDeskClock = onEnterDeskClock,
                                onToggleMusic = onToggleMusic,
                                onNextTrack = onNextTrack,
                                onPrevTrack = onPrevTrack,
                                onSeekMusic = onSeekMusic,
                                onToggleTimer = onToggleTimer,
                                onAddMinuteTimer = onAddMinuteTimer,
                                onResetTimer = onResetTimer,
                                onToggleStopwatch = onToggleStopwatch,
                                onLapStopwatch = onLapStopwatch,
                                onResetStopwatch = onResetStopwatch,
                                onAnswerCall = onAnswerCall,
                                onDeclineOrEndCall = onDeclineOrEndCall,
                                onToggleCallMute = onToggleCallMute,
                                onToggleCallSpeaker = onToggleCallSpeaker,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollapsedPillContent(
    state: IslandUiState,
    mode: IslandActivityMode,
    accent: Color,
    glow: Color,
) {
    val idleStyle = state.preferences.idleStyle
    if (mode == IslandActivityMode.IDLE && idleStyle == IdleStyle.MINIMAL_DOT) {
        CameraLensGlyph(size = 18.dp, ringColor = accent.copy(alpha = 0.5f))
        return
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        when (mode) {
            IslandActivityMode.IDLE -> {
                CameraLensGlyph(size = 14.dp, ringColor = accent.copy(alpha = 0.35f))
                if (idleStyle == IdleStyle.CLOCK_PILL) {
                    Text(
                        text = state.formattedTime,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = TextPrimary,
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(accent.copy(alpha = 0.85f), CircleShape)
                    )
                }
            }

            IslandActivityMode.CLOCK -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CameraLensGlyph(size = 14.dp)
                    Text(
                        text = if (state.preferences.showSeconds) state.formattedTimeWithSeconds else state.formattedTime,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                        ),
                        color = TextPrimary,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(accent, CircleShape)
                )
            }

            IslandActivityMode.MUSIC -> {
                TrackArtwork(
                    track = state.music.currentTrack,
                    accentColor = accent,
                    cornerRadius = 8.dp,
                    modifier = Modifier.size(20.dp),
                )
                CameraLensGlyph(size = 12.dp, ringColor = Color(0xFF1F2A3E))
                EqualizerBars(
                    levels = state.music.audioLevels,
                    color = accent,
                    secondaryColor = glow,
                    isPlaying = state.music.isPlaying,
                    modifier = Modifier.size(width = 24.dp, height = 14.dp),
                )
            }

            IslandActivityMode.TIMER -> {
                val progress = if (state.timer.totalSeconds > 0) {
                    state.timer.remainingSeconds.toFloat() / state.timer.totalSeconds.toFloat()
                } else 0f
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressRing(
                        progress = progress,
                        color = if (state.timer.completedBannerVisible) CallDeclineRed else accent,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp),
                    )
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = if (state.timer.completedBannerVisible) CallDeclineRed else accent,
                        modifier = Modifier.size(11.dp),
                    )
                }
                Text(
                    text = if (state.timer.completedBannerVisible) "Done" else IslandFormatters.formatSeconds(state.timer.remainingSeconds),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = if (state.timer.completedBannerVisible) CallDeclineRed else accent,
                )
            }

            IslandActivityMode.STOPWATCH -> {
                Icon(
                    imageVector = Icons.Rounded.Alarm,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = IslandFormatters.formatStopwatch(state.stopwatch.elapsedMillis),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = TextPrimary,
                )
            }

            IslandActivityMode.CALL_RINGING -> {
                ContactAvatar(
                    contact = state.call.contact,
                    accentColor = CallAcceptGreen,
                    size = 22.dp,
                )
                Text(
                    text = state.call.contact.name.substringBefore(" "),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = Icons.Rounded.Call,
                    contentDescription = null,
                    tint = CallAcceptGreen,
                    modifier = Modifier.size(16.dp),
                )
            }

            IslandActivityMode.CALL_ACTIVE -> {
                Icon(
                    imageVector = Icons.Rounded.Call,
                    contentDescription = null,
                    tint = CallAcceptGreen,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = IslandFormatters.formatSeconds(state.call.durationSeconds),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = CallAcceptGreen,
                )
                EqualizerBars(
                    levels = listOf(0.35f, 0.72f, 0.54f, 0.88f),
                    color = CallAcceptGreen,
                    isPlaying = true,
                    modifier = Modifier.size(width = 18.dp, height = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun ExpandedPillContent(
    state: IslandUiState,
    mode: IslandActivityMode,
    accent: Color,
    glow: Color,
    onCollapse: () -> Unit,
    onEnterDeskClock: () -> Unit,
    onToggleMusic: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
    onSeekMusic: (Long) -> Unit,
    onToggleTimer: () -> Unit,
    onAddMinuteTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onToggleStopwatch: () -> Unit,
    onLapStopwatch: () -> Unit,
    onResetStopwatch: () -> Unit,
    onAnswerCall: () -> Unit,
    onDeclineOrEndCall: () -> Unit,
    onToggleCallMute: () -> Unit,
    onToggleCallSpeaker: () -> Unit,
) {
    when (mode) {
        IslandActivityMode.MUSIC -> {
            val track = state.music.currentTrack
            val duration = state.music.durationMs.coerceAtLeast(1L)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TrackArtwork(
                        track = track,
                        accentColor = accent,
                        cornerRadius = 14.dp,
                        modifier = Modifier.size(52.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    EqualizerBars(
                        levels = state.music.audioLevels,
                        color = accent,
                        secondaryColor = glow,
                        isPlaying = state.music.isPlaying,
                        modifier = Modifier.size(width = 28.dp, height = 20.dp),
                    )
                    IconButton(
                        onClick = onCollapse,
                        modifier = Modifier.testTag("island_collapse_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Collapse island",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    Slider(
                        value = (state.music.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f),
                        onValueChange = { frac -> onSeekMusic((frac * duration).toLong()) },
                        colors = SliderDefaults.colors(
                            thumbColor = accent,
                            activeTrackColor = accent,
                            inactiveTrackColor = Color.White.copy(alpha = 0.16f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = IslandFormatters.formatMillis(state.music.positionMs),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = TextSecondary,
                        )
                        Text(
                            text = IslandFormatters.formatMillis(duration),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = TextSecondary,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onPrevTrack) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = stringResource(R.string.cd_prev_track),
                            tint = TextPrimary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Surface(
                        onClick = onToggleMusic,
                        shape = CircleShape,
                        color = accent,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (state.music.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.cd_play_pause),
                                tint = VoidBlack,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    IconButton(onClick = onNextTrack) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.cd_next_track),
                            tint = TextPrimary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }
        }

        IslandActivityMode.TIMER -> {
            val progress = if (state.timer.totalSeconds > 0) {
                state.timer.remainingSeconds.toFloat() / state.timer.totalSeconds.toFloat()
            } else 0f
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressRing(
                                progress = progress,
                                color = if (state.timer.completedBannerVisible) CallDeclineRed else accent,
                                strokeWidth = 3.5.dp,
                                modifier = Modifier.size(44.dp),
                            )
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = if (state.timer.completedBannerVisible) CallDeclineRed else accent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column {
                            Text(
                                text = if (state.timer.completedBannerVisible) "Timer Complete" else "Countdown",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary,
                            )
                            Text(
                                text = IslandFormatters.formatSeconds(state.timer.remainingSeconds),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = if (state.timer.completedBannerVisible) CallDeclineRed else TextPrimary,
                            )
                        }
                    }
                    IconButton(onClick = onCollapse) {
                        Icon(Icons.Rounded.Close, contentDescription = "Collapse island", tint = TextSecondary)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = onAddMinuteTimer,
                        shape = RoundedCornerShape(16.dp),
                        color = SurfaceGlassHigh,
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("+1 min", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                    }
                    IconButton(
                        onClick = onResetTimer,
                        modifier = Modifier.background(SurfaceGlassHigh, CircleShape),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer", tint = TextPrimary)
                    }
                    Surface(
                        onClick = onToggleTimer,
                        shape = RoundedCornerShape(16.dp),
                        color = accent,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (state.timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = VoidBlack,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (state.timer.isRunning) "Pause" else "Start",
                                style = MaterialTheme.typography.labelLarge,
                                color = VoidBlack,
                            )
                        }
                    }
                }
            }
        }

        IslandActivityMode.STOPWATCH -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Stopwatch · ${state.stopwatch.laps.size} laps",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary,
                        )
                        Text(
                            text = IslandFormatters.formatStopwatch(state.stopwatch.elapsedMillis),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = accent,
                        )
                    }
                    IconButton(onClick = onCollapse) {
                        Icon(Icons.Rounded.Close, contentDescription = "Collapse island", tint = TextSecondary)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                ) {
                    IconButton(
                        onClick = onResetStopwatch,
                        modifier = Modifier.background(SurfaceGlassHigh, CircleShape),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset stopwatch", tint = TextPrimary)
                    }
                    IconButton(
                        onClick = onLapStopwatch,
                        modifier = Modifier.background(SurfaceGlassHigh, CircleShape),
                    ) {
                        Icon(Icons.Rounded.Flag, contentDescription = "Record lap", tint = accent)
                    }
                    Surface(
                        onClick = onToggleStopwatch,
                        shape = RoundedCornerShape(16.dp),
                        color = accent,
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                            Text(
                                text = if (state.stopwatch.isRunning) "Pause" else "Start",
                                style = MaterialTheme.typography.labelLarge,
                                color = VoidBlack,
                            )
                        }
                    }
                }
            }
        }

        IslandActivityMode.CALL_RINGING -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ContactAvatar(
                        contact = state.call.contact,
                        accentColor = CallAcceptGreen,
                        size = 54.dp,
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.call.isExternalCall) {
                                "LIVE CALL · ${state.call.externalAppLabel?.uppercase() ?: "APP"}"
                            } else {
                                "INCOMING PREVIEW"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = CallAcceptGreen,
                        )
                        Text(
                            text = state.call.contact.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = state.call.contact.roleLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        onClick = onDeclineOrEndCall,
                        shape = RoundedCornerShape(24.dp),
                        color = CallDeclineRed,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.CallEnd, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Decline", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                    }
                    Surface(
                        onClick = onAnswerCall,
                        shape = RoundedCornerShape(24.dp),
                        color = CallAcceptGreen,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, tint = VoidBlack, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Answer", style = MaterialTheme.typography.labelLarge, color = VoidBlack)
                        }
                    }
                }
            }
        }

        IslandActivityMode.CALL_ACTIVE -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ContactAvatar(
                        contact = state.call.contact,
                        accentColor = CallAcceptGreen,
                        size = 48.dp,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.call.contact.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Preview call · ${IslandFormatters.formatSeconds(state.call.durationSeconds)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            color = CallAcceptGreen,
                        )
                    }
                    EqualizerBars(
                        levels = listOf(0.45f, 0.85f, 0.6f, 0.9f, 0.4f),
                        color = CallAcceptGreen,
                        isPlaying = !state.call.isMuted,
                        modifier = Modifier.size(width = 28.dp, height = 18.dp),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onToggleCallMute,
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                if (state.call.isMuted) TextPrimary else SurfaceGlassHigh,
                                CircleShape,
                            ),
                    ) {
                        Icon(
                            imageVector = if (state.call.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            contentDescription = "Toggle mute",
                            tint = if (state.call.isMuted) VoidBlack else TextPrimary,
                        )
                    }
                    IconButton(
                        onClick = onToggleCallSpeaker,
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                if (state.call.isSpeaker) accent else SurfaceGlassHigh,
                                CircleShape,
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = "Toggle speaker",
                            tint = if (state.call.isSpeaker) VoidBlack else TextPrimary,
                        )
                    }
                    Surface(
                        onClick = onDeclineOrEndCall,
                        shape = CircleShape,
                        color = CallDeclineRed,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CallEnd,
                                contentDescription = stringResource(R.string.cd_end_call),
                                tint = Color.White,
                            )
                        }
                    }
                }
            }
        }

        else -> {
            // Clock / Idle Expanded
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = state.formattedDate.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                    )
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (state.preferences.showSeconds) state.formattedTimeWithSeconds else state.formattedTime,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = TextPrimary,
                        )
                        if (state.amPmLabel.isNotEmpty()) {
                            Text(
                                text = state.amPmLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary,
                                modifier = Modifier.padding(bottom = 6.dp),
                            )
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onEnterDeskClock,
                        modifier = Modifier
                            .size(48.dp)
                            .background(SurfaceGlassHigh, CircleShape),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NightlightRound,
                            contentDescription = stringResource(R.string.cd_standby_mode),
                            tint = accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}
