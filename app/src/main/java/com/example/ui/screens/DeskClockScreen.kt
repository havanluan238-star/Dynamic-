package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.IslandUiState
import com.example.ui.components.EqualizerBars
import com.example.ui.components.IslandFormatters
import com.example.ui.components.TrackArtwork
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

@Composable
fun DeskClockScreen(
    state: IslandUiState,
    onExit: () -> Unit,
    onToggleMusic: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onExit)
    val accent = state.preferences.accent.primaryColor

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.14f), VoidBlack),
                    radius = 900f,
                )
            )
            .clickable(onClick = onExit)
            .navigationBarsPadding()
            .padding(28.dp),
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = state.formattedDate.uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = accent,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = state.formattedTime,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = DisplayFontFamily,
                    fontSize = 96.sp,
                    lineHeight = 100.sp,
                ),
                color = TextPrimary,
            )
            if (state.amPmLabel.isNotEmpty()) {
                Text(
                    text = state.amPmLabel,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextSecondary,
                )
            }

            if (state.timer.isRunning) {
                Spacer(Modifier.height(28.dp))
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        Text(
                            text = IslandFormatters.formatSeconds(state.timer.remainingSeconds),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                            color = accent,
                        )
                    }
                }
            }

            if (state.music.isPlaying) {
                Spacer(Modifier.height(24.dp))
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TrackArtwork(
                            track = state.music.currentTrack,
                            accentColor = accent,
                            cornerRadius = 10.dp,
                            modifier = Modifier.size(40.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = state.music.currentTrack.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                            )
                            EqualizerBars(
                                levels = state.music.audioLevels,
                                color = accent,
                                isPlaying = true,
                                modifier = Modifier.size(width = 32.dp, height = 10.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        IconButton(onClick = onToggleMusic) {
                            Icon(
                                imageVector = if (state.music.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.cd_play_pause),
                                tint = accent,
                            )
                        }
                    }
                }
            }
        }

        Surface(
            onClick = onExit,
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.08f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .height(48.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_exit_standby), tint = TextSecondary, modifier = Modifier.size(16.dp))
                Text("Tap anywhere to exit", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            }
        }
    }
}
