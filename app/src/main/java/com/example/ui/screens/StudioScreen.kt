package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.IslandActivityMode
import com.example.model.IslandTab
import com.example.model.IslandUiState
import com.example.ui.components.CutoutPreviewDiagram
import com.example.ui.components.GlassCard
import com.example.ui.theme.CallAcceptGreen
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OutlineHairline
import com.example.ui.theme.SurfaceGlass
import com.example.ui.theme.SurfaceGlassHigh
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

@Composable
fun StudioScreen(
    state: IslandUiState,
    topPadding: Dp,
    bottomPadding: Dp,
    onSelectMode: (IslandActivityMode, Boolean) -> Unit,
    onToggleExpand: () -> Unit,
    onEnterDeskClock: () -> Unit,
    onNavigateTab: (IslandTab) -> Unit,
    onRequestOrPingNotification: () -> Unit,
    onOpenListenerSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = state.preferences.accent.primaryColor
    val glow = state.preferences.accent.glowColor

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = topPadding,
            bottom = bottomPadding + 24.dp,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Header with Zero Overlay Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Tap the capsule above to morph & control",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = CallAcceptGreen.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, CallAcceptGreen.copy(alpha = 0.4f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = CallAcceptGreen,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(R.string.zero_overlay_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = CallAcceptGreen,
                            )
                        }
                    }
                }

                // Hero Cutout Anchor Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = SurfaceGlass,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(glow.copy(alpha = 0.16f), Color.Transparent),
                                    radius = 580f,
                                )
                            )
                            .padding(20.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (state.cutoutMetrics.hasHardwareCutout) {
                                            stringResource(R.string.cutout_detected)
                                        } else {
                                            stringResource(R.string.cutout_simulated)
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                    )
                                    Text(
                                        text = state.cutoutMetrics.description,
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                        color = accent,
                                    )
                                }
                                Surface(
                                    onClick = onToggleExpand,
                                    shape = CircleShape,
                                    color = accent,
                                    modifier = Modifier.testTag("studio_toggle_expand_button"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.OpenInFull,
                                            contentDescription = null,
                                            tint = VoidBlack,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = if (state.isIslandExpanded) {
                                                stringResource(R.string.action_collapse)
                                            } else {
                                                stringResource(R.string.action_expand)
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = VoidBlack,
                                        )
                                    }
                                }
                            }

                            CutoutPreviewDiagram(
                                metrics = state.cutoutMetrics,
                                anchor = state.preferences.anchor,
                                offsetXDp = state.preferences.offsetXDp,
                                offsetYDp = state.preferences.offsetYDp,
                                widthScale = state.preferences.widthScale,
                                accentColor = accent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(104.dp),
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                QuickActionPill(
                                    icon = Icons.Rounded.NotificationsActive,
                                    label = if (state.notificationsGranted) {
                                        stringResource(R.string.action_post_notification)
                                    } else {
                                        stringResource(R.string.action_enable_alerts)
                                    },
                                    accent = accent,
                                    onClick = onRequestOrPingNotification,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("studio_notification_button"),
                                )
                                QuickActionPill(
                                    icon = Icons.Rounded.NightlightRound,
                                    label = stringResource(R.string.action_desk_clock),
                                    accent = accent,
                                    onClick = onEnterDeskClock,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("studio_desk_clock_button"),
                                )
                            }
                        }
                    }
                }

                // Live Capsule Mode Switcher
                Text(
                    text = "Live Capsule Modes",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ModeTile(
                            title = "Music",
                            subtitle = if (state.music.isPlaying) "Playing now" else "Ambient synth",
                            icon = Icons.Rounded.GraphicEq,
                            active = state.activityMode == IslandActivityMode.MUSIC,
                            accent = accent,
                            onClick = { onSelectMode(IslandActivityMode.MUSIC, true) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mode_tile_music"),
                        )
                        ModeTile(
                            title = "Clock",
                            subtitle = state.formattedTime,
                            icon = Icons.Rounded.Schedule,
                            active = state.activityMode == IslandActivityMode.CLOCK,
                            accent = accent,
                            onClick = { onSelectMode(IslandActivityMode.CLOCK, true) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mode_tile_clock"),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ModeTile(
                            title = "Timer",
                            subtitle = if (state.timer.isRunning) "Counting down" else "Quick presets",
                            icon = Icons.Rounded.Timer,
                            active = state.activityMode == IslandActivityMode.TIMER,
                            accent = accent,
                            onClick = { onSelectMode(IslandActivityMode.TIMER, true) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mode_tile_timer"),
                        )
                        ModeTile(
                            title = "Stopwatch",
                            subtitle = if (state.stopwatch.isRunning) "Running" else "Lap tracker",
                            icon = Icons.Rounded.Alarm,
                            active = state.activityMode == IslandActivityMode.STOPWATCH,
                            accent = accent,
                            onClick = { onSelectMode(IslandActivityMode.STOPWATCH, true) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mode_tile_stopwatch"),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ModeTile(
                            title = "Call Preview",
                            subtitle = "Ringing island",
                            icon = Icons.Rounded.Call,
                            active = state.activityMode == IslandActivityMode.CALL_RINGING || state.activityMode == IslandActivityMode.CALL_ACTIVE,
                            accent = CallAcceptGreen,
                            onClick = { onSelectMode(IslandActivityMode.CALL_RINGING, true) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mode_tile_call"),
                        )
                        ModeTile(
                            title = "Calibrate",
                            subtitle = "X/Y & style",
                            icon = Icons.Rounded.Tune,
                            active = false,
                            accent = accent,
                            onClick = { onNavigateTab(IslandTab.SETTINGS) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mode_tile_tune"),
                        )
                    }
                }

                // Notification Listener Access Card (No Draw Over Other Apps!)
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = SurfaceGlass,
                    borderColor = if (state.listenerEnabled) CallAcceptGreen.copy(alpha = 0.45f) else accent.copy(alpha = 0.35f),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(
                                        (if (state.listenerEnabled) CallAcceptGreen else accent).copy(alpha = 0.14f),
                                        CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (state.listenerEnabled) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = if (state.listenerEnabled) CallAcceptGreen else accent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (state.listenerEnabled) {
                                        stringResource(R.string.listener_connected)
                                    } else {
                                        stringResource(R.string.listener_needed)
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (state.listenerEnabled) CallAcceptGreen else TextPrimary,
                                )
                                Text(
                                    text = stringResource(R.string.listener_explanation),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                )
                            }
                        }

                        Surface(
                            onClick = onOpenListenerSettings,
                            shape = RoundedCornerShape(16.dp),
                            color = if (state.listenerEnabled) SurfaceGlassHigh else accent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("studio_listener_settings_button"),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Security,
                                    contentDescription = null,
                                    tint = if (state.listenerEnabled) TextPrimary else VoidBlack,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (state.listenerEnabled) "Manage Listener Access" else stringResource(R.string.action_enable_listener),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (state.listenerEnabled) TextPrimary else VoidBlack,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceGlassHigh,
        border = BorderStroke(1.dp, OutlineHairline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ModeTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(92.dp),
        shape = RoundedCornerShape(22.dp),
        color = if (active) accent.copy(alpha = 0.14f) else SurfaceGlass,
        border = BorderStroke(
            width = 1.dp,
            color = if (active) accent.copy(alpha = 0.65f) else OutlineHairline,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(
                        if (active) accent.copy(alpha = 0.24f) else SurfaceGlassHigh,
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (active) accent else TextPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                    maxLines = 1,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) accent else TextSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}
