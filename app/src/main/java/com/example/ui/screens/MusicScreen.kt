package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.IslandUiState
import com.example.ui.components.EqualizerBars
import com.example.ui.components.IslandFormatters
import com.example.ui.components.TrackArtwork
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OutlineHairline
import com.example.ui.theme.SurfaceGlass
import com.example.ui.theme.SurfaceGlassHigh
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

@Composable
fun MusicScreen(
    state: IslandUiState,
    topPadding: Dp,
    bottomPadding: Dp,
    onTogglePlay: () -> Unit,
    onSelectTrack: (Int) -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
    onSeek: (Long) -> Unit,
    onImportAudio: (Uri) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = state.preferences.accent.primaryColor
    val glow = state.preferences.accent.glowColor
    val music = state.music
    val track = music.currentTrack
    val duration = music.durationMs.coerceAtLeast(1L)

    // Zero-permission Storage Access Framework audio picker
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onImportAudio(uri)
        }
    }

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
                            text = "Now Playing",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = if (music.isShowingExternal) {
                                "Synced live from ${track.sourceAppLabel ?: "External App"}"
                            } else {
                                "Plays live audio inside the camera capsule"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (music.isShowingExternal) accent else TextSecondary,
                        )
                    }
                    Surface(
                        onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                        shape = RoundedCornerShape(16.dp),
                        color = SurfaceGlassHigh,
                        border = BorderStroke(1.dp, OutlineHairline),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("music_import_audio_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AudioFile,
                                contentDescription = stringResource(R.string.cd_import_audio),
                                tint = accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Import",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                            )
                        }
                    }
                }

                // Hero Player Card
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
                                Brush.verticalGradient(
                                    colors = listOf(glow.copy(alpha = 0.22f), Color.Transparent),
                                )
                            )
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        TrackArtwork(
                            track = track,
                            accentColor = accent,
                            cornerRadius = 24.dp,
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .aspectRatio(1f),
                        )
                        Spacer(Modifier.height(20.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleLarge,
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
                                levels = music.audioLevels,
                                color = accent,
                                secondaryColor = glow,
                                isPlaying = music.isPlaying,
                                modifier = Modifier.size(width = 34.dp, height = 22.dp),
                            )
                        }

                        Spacer(Modifier.height(14.dp))
                        Slider(
                            value = (music.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f),
                            onValueChange = { frac -> onSeek((frac * duration).toLong()) },
                            colors = SliderDefaults.colors(
                                thumbColor = accent,
                                activeTrackColor = accent,
                                inactiveTrackColor = Color.White.copy(alpha = 0.14f),
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = IslandFormatters.formatMillis(music.positionMs),
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                color = TextSecondary,
                            )
                            Text(
                                text = IslandFormatters.formatMillis(duration),
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                color = TextSecondary,
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = onPrevTrack,
                                modifier = Modifier
                                    .size(52.dp)
                                    .background(SurfaceGlassHigh, CircleShape),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipPrevious,
                                    contentDescription = stringResource(R.string.cd_prev_track),
                                    tint = TextPrimary,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Surface(
                                onClick = onTogglePlay,
                                shape = CircleShape,
                                color = accent,
                                modifier = Modifier
                                    .size(66.dp)
                                    .testTag("music_play_pause_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (music.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = stringResource(R.string.cd_play_pause),
                                        tint = VoidBlack,
                                        modifier = Modifier.size(34.dp),
                                    )
                                }
                            }
                            IconButton(
                                onClick = onNextTrack,
                                modifier = Modifier
                                    .size(52.dp)
                                    .background(SurfaceGlassHigh, CircleShape),
                            ) {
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

                Text(
                    text = "Ambient Deck & Local Queue",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
            }
        }

        itemsIndexed(music.tracks, key = { _, item -> item.id }) { index, item ->
            val isCurrent = index == music.currentIndex
            Surface(
                onClick = { onSelectTrack(index) },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .testTag("track_row_$index"),
                shape = RoundedCornerShape(20.dp),
                color = if (isCurrent) accent.copy(alpha = 0.14f) else SurfaceGlass,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isCurrent) accent.copy(alpha = 0.55f) else OutlineHairline,
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TrackArtwork(
                        track = item,
                        accentColor = item.accentHint.primaryColor,
                        cornerRadius = 12.dp,
                        modifier = Modifier.size(48.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isCurrent) accent else TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = item.artist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (isCurrent) {
                        EqualizerBars(
                            levels = music.audioLevels,
                            color = accent,
                            isPlaying = music.isPlaying,
                            modifier = Modifier.size(width = 24.dp, height = 16.dp),
                        )
                    } else {
                        Text(
                            text = IslandFormatters.formatMillis(item.durationMs),
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            color = TextSecondary,
                        )
                    }
                }
            }
        }
    }
}
