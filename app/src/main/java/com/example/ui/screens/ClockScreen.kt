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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ClockSubTab
import com.example.model.IslandActivityMode
import com.example.model.IslandUiState
import com.example.ui.components.CircularProgressRing
import com.example.ui.components.GlassCard
import com.example.ui.components.IslandFormatters
import com.example.ui.theme.CallDeclineRed
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OutlineHairline
import com.example.ui.theme.SurfaceGlass
import com.example.ui.theme.SurfaceGlassHigh
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

@Composable
fun ClockScreen(
    state: IslandUiState,
    topPadding: Dp,
    bottomPadding: Dp,
    onSelectSubTab: (ClockSubTab) -> Unit,
    onToggle24Hour: (Boolean) -> Unit,
    onToggleSeconds: (Boolean) -> Unit,
    onEnterDeskClock: () -> Unit,
    onPinClockToIsland: () -> Unit,
    onPingNotification: () -> Unit,
    onSetTimerPreset: (Int) -> Unit,
    onAdjustTimer: (Int) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onToggleStopwatch: () -> Unit,
    onLapStopwatch: () -> Unit,
    onResetStopwatch: () -> Unit,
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
                Text(
                    text = "Clock & Timers",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                )

                // Segmented pill switcher
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceGlass,
                    border = BorderStroke(1.dp, OutlineHairline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        ClockSubTab.entries.forEach { tab ->
                            val selected = state.clockSubTab == tab
                            Surface(
                                onClick = { onSelectSubTab(tab) },
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) accent else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("clock_subtab_${tab.name.lowercase()}"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = tab.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) VoidBlack else TextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                when (state.clockSubTab) {
                    ClockSubTab.CLOCK -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(30.dp),
                            color = SurfaceGlass,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.radialGradient(
                                            listOf(glow.copy(alpha = 0.2f), Color.Transparent),
                                            radius = 520f,
                                        )
                                    )
                                    .padding(vertical = 36.dp, horizontal = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = state.formattedDate.uppercase(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accent,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (state.preferences.showSeconds) state.formattedTimeWithSeconds else state.formattedTime,
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontFamily = DisplayFontFamily,
                                        fontSize = if (state.preferences.showSeconds) 50.sp else 64.sp,
                                    ),
                                    color = TextPrimary,
                                )
                                if (state.amPmLabel.isNotEmpty()) {
                                    Text(
                                        text = state.amPmLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextSecondary,
                                    )
                                }
                                Spacer(Modifier.height(22.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Surface(
                                        onClick = onPinClockToIsland,
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (state.activityMode == IslandActivityMode.CLOCK) accent else SurfaceGlassHigh,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = if (state.activityMode == IslandActivityMode.CLOCK) "Pinned on Island" else "Pin to Island",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (state.activityMode == IslandActivityMode.CLOCK) VoidBlack else TextPrimary,
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = onEnterDeskClock,
                                        shape = RoundedCornerShape(16.dp),
                                        color = SurfaceGlassHigh,
                                        border = BorderStroke(1.dp, OutlineHairline),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(Icons.Rounded.NightlightRound, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Desk Clock", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                        }
                                    }
                                }
                            }
                        }

                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            ToggleSettingRow(
                                title = "24-hour format",
                                subtitle = "Display time from 00:00 to 23:59",
                                checked = state.preferences.use24HourClock,
                                accent = accent,
                                onCheckedChange = onToggle24Hour,
                            )
                            Spacer(Modifier.height(10.dp))
                            ToggleSettingRow(
                                title = "Show seconds",
                                subtitle = "Live ticking seconds in the camera pill",
                                checked = state.preferences.showSeconds,
                                accent = accent,
                                onCheckedChange = onToggleSeconds,
                            )
                            Spacer(Modifier.height(14.dp))
                            Surface(
                                onClick = onPingNotification,
                                shape = RoundedCornerShape(16.dp),
                                color = SurfaceGlassHigh,
                                border = BorderStroke(1.dp, OutlineHairline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Send Live Clock to Status Bar", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                }
                            }
                        }
                    }

                    ClockSubTab.TIMER -> {
                        val timer = state.timer
                        val progress = if (timer.totalSeconds > 0) {
                            timer.remainingSeconds.toFloat() / timer.totalSeconds.toFloat()
                        } else 0f

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(30.dp),
                            color = SurfaceGlass,
                            border = BorderStroke(1.dp, if (timer.completedBannerVisible) CallDeclineRed else accent.copy(alpha = 0.25f)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(20.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(210.dp),
                                ) {
                                    CircularProgressRing(
                                        progress = progress,
                                        color = if (timer.completedBannerVisible) CallDeclineRed else accent,
                                        strokeWidth = 10.dp,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = IslandFormatters.formatSeconds(timer.remainingSeconds),
                                            style = MaterialTheme.typography.displayMedium.copy(
                                                fontFamily = MonoFontFamily,
                                                fontSize = 44.sp,
                                            ),
                                            color = if (timer.completedBannerVisible) CallDeclineRed else TextPrimary,
                                        )
                                        Text(
                                            text = if (timer.completedBannerVisible) "Completed" else if (timer.isRunning) "Running on Island" else "Ready",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (timer.completedBannerVisible) CallDeclineRed else TextSecondary,
                                        )
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    IconButton(
                                        onClick = { onAdjustTimer(-30) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .background(SurfaceGlassHigh, CircleShape),
                                    ) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "Subtract 30 seconds", tint = TextPrimary)
                                    }
                                    Surface(
                                        onClick = onToggleTimer,
                                        shape = CircleShape,
                                        color = accent,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .testTag("timer_play_pause_button"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                contentDescription = if (timer.isRunning) "Pause timer" else "Start timer",
                                                tint = VoidBlack,
                                                modifier = Modifier.size(32.dp),
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onAdjustTimer(30) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .background(SurfaceGlassHigh, CircleShape),
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Add 30 seconds", tint = TextPrimary)
                                    }
                                    IconButton(
                                        onClick = onResetTimer,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .background(SurfaceGlassHigh, CircleShape),
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer", tint = TextSecondary)
                                    }
                                }
                            }
                        }

                        // Quick presets
                        val presets = listOf(60 to "1m", 300 to "5m", 900 to "15m", 1500 to "25m", 2700 to "45m")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            presets.forEach { (secs, label) ->
                                val selected = state.timer.totalSeconds == secs && !state.timer.isRunning
                                Surface(
                                    onClick = { onSetTimerPreset(secs) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) accent.copy(alpha = 0.2f) else SurfaceGlass,
                                    border = BorderStroke(1.dp, if (selected) accent else OutlineHairline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                            color = if (selected) accent else TextPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    ClockSubTab.STOPWATCH -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(30.dp),
                            color = SurfaceGlass,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp, horizontal = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(24.dp),
                            ) {
                                Text(
                                    text = IslandFormatters.formatStopwatch(state.stopwatch.elapsedMillis),
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontFamily = MonoFontFamily,
                                        fontSize = 44.sp,
                                    ),
                                    color = TextPrimary,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    IconButton(
                                        onClick = onResetStopwatch,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .background(SurfaceGlassHigh, CircleShape),
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset stopwatch", tint = TextPrimary)
                                    }
                                    Surface(
                                        onClick = onToggleStopwatch,
                                        shape = CircleShape,
                                        color = accent,
                                        modifier = Modifier
                                            .size(66.dp)
                                            .testTag("stopwatch_play_pause_button"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (state.stopwatch.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                contentDescription = if (state.stopwatch.isRunning) "Pause stopwatch" else "Start stopwatch",
                                                tint = VoidBlack,
                                                modifier = Modifier.size(34.dp),
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = onLapStopwatch,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .background(SurfaceGlassHigh, CircleShape),
                                    ) {
                                        Icon(Icons.Rounded.Flag, contentDescription = "Record lap", tint = accent)
                                    }
                                }
                            }
                        }

                        if (state.stopwatch.laps.isEmpty()) {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = stringResource(R.string.empty_laps),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (state.clockSubTab == ClockSubTab.STOPWATCH && state.stopwatch.laps.isNotEmpty()) {
            itemsIndexed(state.stopwatch.laps) { idx, lapMs ->
                val lapNumber = state.stopwatch.laps.size - idx
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceGlass,
                    border = BorderStroke(1.dp, OutlineHairline),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Lap %02d".format(lapNumber),
                            style = MaterialTheme.typography.titleSmall,
                            color = TextSecondary,
                        )
                        Text(
                            text = IslandFormatters.formatStopwatch(lapMs),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = accent,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = VoidBlack,
                checkedTrackColor = accent,
                uncheckedTrackColor = SurfaceGlassHigh,
                uncheckedBorderColor = OutlineHairline,
            ),
        )
    }
}
