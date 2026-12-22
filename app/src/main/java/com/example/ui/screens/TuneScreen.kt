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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CutoutAnchor
import com.example.model.IdleStyle
import com.example.model.IslandAccent
import com.example.model.IslandPreferences
import com.example.model.IslandUiState
import com.example.model.MotionStyle
import com.example.ui.components.GlassCard
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OutlineHairline
import com.example.ui.theme.SurfaceGlassHigh
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

@Composable
fun TuneScreen(
    state: IslandUiState,
    topPadding: Dp,
    bottomPadding: Dp,
    onOffsetX: (Float) -> Unit,
    onOffsetY: (Float) -> Unit,
    onPillHeight: (Float) -> Unit,
    onWidthScale: (Float) -> Unit,
    onSelectAccent: (IslandAccent) -> Unit,
    onSelectIdleStyle: (IdleStyle) -> Unit,
    onSelectAnchor: (CutoutAnchor) -> Unit,
    onSelectMotion: (MotionStyle) -> Unit,
    onUpdatePrefs: ((IslandPreferences) -> IslandPreferences) -> Unit,
    onOpenListenerSettings: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val prefs = state.preferences
    val accent = prefs.accent.primaryColor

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Tune Capsule",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Watch the camera pill update live as you slide",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                    Surface(
                        onClick = onReset,
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceGlassHigh,
                        border = BorderStroke(1.dp, OutlineHairline),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("tune_reset_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                            Text("Reset", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                    }
                }

                // Cutout Alignment & Sliders
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Camera Cutout Position", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CutoutAnchor.entries.forEach { anchor ->
                            val selected = prefs.anchor == anchor
                            Surface(
                                onClick = { onSelectAnchor(anchor) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) accent else SurfaceGlassHigh,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = anchor.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) VoidBlack else TextSecondary,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    CalibrationSlider(
                        label = "Horizontal Offset (X)",
                        valueText = "${prefs.offsetXDp.toInt()} dp",
                        value = prefs.offsetXDp,
                        valueRange = -60f..60f,
                        accent = accent,
                        onValueChange = onOffsetX,
                    )
                    CalibrationSlider(
                        label = "Vertical Offset (Y)",
                        valueText = "${prefs.offsetYDp.toInt()} dp",
                        value = prefs.offsetYDp,
                        valueRange = -8f..40f,
                        accent = accent,
                        onValueChange = onOffsetY,
                    )
                    CalibrationSlider(
                        label = "Capsule Height",
                        valueText = "${prefs.pillHeightDp.toInt()} dp",
                        value = prefs.pillHeightDp,
                        valueRange = 30f..48f,
                        accent = accent,
                        onValueChange = onPillHeight,
                    )
                    CalibrationSlider(
                        label = "Capsule Width Scale",
                        valueText = "${(prefs.widthScale * 100).toInt()}%",
                        value = prefs.widthScale,
                        valueRange = 0.8f..1.28f,
                        accent = accent,
                        onValueChange = onWidthScale,
                    )
                }

                // Accent Glow Theme
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Accent Glow", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        IslandAccent.entries.forEach { option ->
                            val selected = prefs.accent == option
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    onClick = { onSelectAccent(option) },
                                    shape = CircleShape,
                                    color = option.primaryColor,
                                    border = BorderStroke(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) TextPrimary else Color.Transparent,
                                    ),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .semantics { contentDescription = "Select ${option.displayName} accent" }
                                        .testTag("accent_swatch_${option.name.lowercase()}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = VoidBlack, modifier = Modifier.size(22.dp))
                                        }
                                    }
                                }
                                Text(
                                    text = option.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) option.primaryColor else TextSecondary,
                                )
                            }
                        }
                    }
                }

                // Idle Style & Motion Physics
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Idle Style", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IdleStyle.entries.forEach { style ->
                            val selected = prefs.idleStyle == style
                            Surface(
                                onClick = { onSelectIdleStyle(style) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) accent else SurfaceGlassHigh,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = style.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) VoidBlack else TextSecondary,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("Spring Physics", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MotionStyle.entries.forEach { motion ->
                            val selected = prefs.motionStyle == motion
                            Surface(
                                onClick = { onSelectMotion(motion) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) accent else SurfaceGlassHigh,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = motion.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) VoidBlack else TextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Behavior Toggles
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Behavior", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(10.dp))
                    ToggleSettingRow(
                        title = "Ambient Glow Halo",
                        subtitle = "Soft rim light around active capsule",
                        checked = prefs.glowHaloEnabled,
                        accent = accent,
                        onCheckedChange = { checked -> onUpdatePrefs { it.copy(glowHaloEnabled = checked) } },
                    )
                    Spacer(Modifier.height(12.dp))
                    ToggleSettingRow(
                        title = "Tactile Haptics",
                        subtitle = "Gentle feedback when morphing capsule",
                        checked = prefs.hapticsEnabled,
                        accent = accent,
                        onCheckedChange = { checked -> onUpdatePrefs { it.copy(hapticsEnabled = checked) } },
                    )
                    Spacer(Modifier.height(12.dp))
                    ToggleSettingRow(
                        title = "Sync External Apps",
                        subtitle = "Auto-show live Spotify, music, and calls in capsule",
                        checked = prefs.syncExternalApps,
                        accent = accent,
                        onCheckedChange = { checked -> onUpdatePrefs { it.copy(syncExternalApps = checked) } },
                    )
                    Spacer(Modifier.height(12.dp))
                    ToggleSettingRow(
                        title = "Sync Status Bar Alerts",
                        subtitle = "Mirror active timer & music in notifications",
                        checked = prefs.syncNotifications,
                        accent = accent,
                        onCheckedChange = { checked -> onUpdatePrefs { it.copy(syncNotifications = checked) } },
                    )
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        onClick = onOpenListenerSettings,
                        shape = RoundedCornerShape(16.dp),
                        color = SurfaceGlassHigh,
                        border = BorderStroke(1.dp, OutlineHairline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("tune_listener_settings_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (state.listenerEnabled) "Notification Listener: Enabled" else "Open Notification Listener Settings",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (state.listenerEnabled) accent else TextPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalibrationSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                color = accent,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.14f),
            ),
        )
    }
}
