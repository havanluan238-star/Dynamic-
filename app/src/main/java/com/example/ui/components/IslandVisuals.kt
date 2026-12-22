package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.CutoutAnchor
import com.example.model.CutoutMetrics
import com.example.model.FavoriteContact
import com.example.model.TrackItem
import com.example.ui.theme.OutlineHairline
import com.example.ui.theme.SurfaceGlass
import com.example.ui.theme.SurfaceGlassHigh
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VoidBlack

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    containerColor: Color = SurfaceGlass,
    borderColor: Color = OutlineHairline,
    cornerRadius: Dp = 24.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            content = content,
        )
    }
}

@Composable
fun CameraLensGlyph(
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
    ringColor: Color = Color(0xFF283447),
) {
    Canvas(modifier = modifier.size(size)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val radius = this.size.minDimension / 2f
        drawCircle(
            color = Color(0xFF0A0F1A),
            radius = radius,
            center = center,
        )
        drawCircle(
            color = ringColor,
            radius = radius * 0.88f,
            center = center,
            style = Stroke(width = radius * 0.16f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.55f), Color(0xFF0A1020)),
                center = Offset(center.x - radius * 0.22f, center.y - radius * 0.22f),
                radius = radius * 0.55f,
            ),
            radius = radius * 0.48f,
            center = center,
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.45f),
            radius = radius * 0.14f,
            center = Offset(center.x - radius * 0.24f, center.y - radius * 0.24f),
        )
    }
}

@Composable
fun EqualizerBars(
    levels: List<Float>,
    color: Color,
    secondaryColor: Color = color,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "eq_idle")
    val idlePulse by transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "eq_pulse",
    )

    Canvas(modifier = modifier) {
        val count = levels.size.coerceAtLeast(1)
        val totalSpacing = size.width * 0.38f
        val barWidth = (size.width - totalSpacing) / count
        val gap = if (count > 1) totalSpacing / (count - 1) else 0f

        for (i in 0 until count) {
            val raw = levels[i].coerceIn(0.18f, 1.0f)
            val fraction = if (isPlaying) raw else (0.20f + (idlePulse - 0.28f) * 0.5f + (i % 2) * 0.12f)
            val barHeight = (size.height * fraction).coerceAtLeast(size.height * 0.18f)
            val x = i * (barWidth + gap)
            val y = (size.height - barHeight) / 2f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(color, secondaryColor),
                ),
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

@Composable
fun CircularProgressRing(
    progress: Float,
    color: Color,
    trackColor: Color = color.copy(alpha = 0.20f),
    strokeWidth: Dp = 3.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = stroke,
        )
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 360f * progress.coerceIn(0f, 1f),
            useCenter = false,
            style = stroke,
        )
    }
}

@Composable
fun TrackArtwork(
    track: TrackItem,
    accentColor: Color,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    listOf(accentColor.copy(alpha = 0.35f), SurfaceGlassHigh)
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        when {
            track.artworkBitmap != null -> {
                Image(
                    bitmap = track.artworkBitmap.asImageBitmap(),
                    contentDescription = "Album artwork for ${track.title}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
            track.artworkRes != null -> {
                Image(
                    painter = painterResource(id = track.artworkRes),
                    contentDescription = "Album artwork for ${track.title}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = "Audio artwork",
                    tint = accentColor,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}

@Composable
fun ContactAvatar(
    contact: FavoriteContact,
    accentColor: Color,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(accentColor.copy(alpha = 0.28f), SurfaceGlassHigh)
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        when {
            contact.avatarUri != null -> {
                AsyncImage(
                    model = contact.avatarUri,
                    contentDescription = "Portrait of ${contact.name}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
            contact.avatarRes != null -> {
                Image(
                    painter = painterResource(id = contact.avatarRes),
                    contentDescription = "Portrait of ${contact.name}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
            else -> {
                val initials = contact.name
                    .split(" ")
                    .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                    .take(2)
                    .joinToString("")
                if (initials.isNotEmpty()) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = "Contact avatar",
                        tint = accentColor,
                    )
                }
            }
        }
    }
}

@Composable
fun CutoutPreviewDiagram(
    metrics: CutoutMetrics,
    anchor: CutoutAnchor,
    offsetXDp: Float,
    offsetYDp: Float,
    widthScale: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val bezelPadding = 6.dp.toPx()

        // Phone upper frame outline
        drawRoundRect(
            color = Color(0xFF151C2B),
            topLeft = Offset(0f, 0f),
            size = Size(w, h),
            cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
        )
        drawRoundRect(
            color = Color(0xFF2F3E58),
            topLeft = Offset(0f, 0f),
            size = Size(w, h),
            cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
            style = Stroke(width = 1.5.dp.toPx()),
        )

        // Inner screen glow
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(accentColor.copy(alpha = 0.14f), Color(0xFF0A0E17))
            ),
            topLeft = Offset(bezelPadding, bezelPadding),
            size = Size(w - bezelPadding * 2, h - bezelPadding * 2),
            cornerRadius = CornerRadius(19.dp.toPx(), 19.dp.toPx()),
        )

        // Subtle alignment grid center line
        drawLine(
            color = Color.White.copy(alpha = 0.08f),
            start = Offset(w / 2f, bezelPadding),
            end = Offset(w / 2f, h - bezelPadding),
            strokeWidth = 1.dp.toPx(),
        )

        // Dynamic Island preview pill
        val pillWidth = (w * 0.38f * widthScale).coerceIn(w * 0.24f, w * 0.68f)
        val pillHeight = 20.dp.toPx()
        val baseCenterX = when (anchor) {
            CutoutAnchor.LEFT -> bezelPadding + pillWidth / 2f + 10.dp.toPx()
            CutoutAnchor.RIGHT -> w - bezelPadding - pillWidth / 2f - 10.dp.toPx()
            CutoutAnchor.CENTER -> w / 2f
            CutoutAnchor.AUTO -> (w / 2f) + (metrics.centerOffsetFromCenterDp * 0.6f).dp.toPx()
        }
        val pillX = (baseCenterX + (offsetXDp * 0.65f).dp.toPx() - pillWidth / 2f)
            .coerceIn(bezelPadding + 4.dp.toPx(), w - bezelPadding - pillWidth - 4.dp.toPx())
        val pillY = (bezelPadding + 8.dp.toPx() + (offsetYDp * 0.45f).dp.toPx())
            .coerceIn(bezelPadding + 2.dp.toPx(), h - pillHeight - 10.dp.toPx())

        // Soft aura behind pill
        drawRoundRect(
            color = accentColor.copy(alpha = 0.28f),
            topLeft = Offset(pillX - 4.dp.toPx(), pillY - 3.dp.toPx()),
            size = Size(pillWidth + 8.dp.toPx(), pillHeight + 6.dp.toPx()),
            cornerRadius = CornerRadius(pillHeight, pillHeight),
        )
        // Obsidian pill
        drawRoundRect(
            color = VoidBlack,
            topLeft = Offset(pillX, pillY),
            size = Size(pillWidth, pillHeight),
            cornerRadius = CornerRadius(pillHeight / 2f, pillHeight / 2f),
        )
        drawRoundRect(
            color = accentColor.copy(alpha = 0.65f),
            topLeft = Offset(pillX, pillY),
            size = Size(pillWidth, pillHeight),
            cornerRadius = CornerRadius(pillHeight / 2f, pillHeight / 2f),
            style = Stroke(width = 1.dp.toPx()),
        )

        // Tiny lens dot inside pill
        drawCircle(
            color = Color(0xFF1F2B40),
            radius = pillHeight * 0.26f,
            center = Offset(pillX + pillHeight * 0.55f, pillY + pillHeight / 2f),
        )
        // Accent active dot on right
        drawCircle(
            color = accentColor,
            radius = pillHeight * 0.16f,
            center = Offset(pillX + pillWidth - pillHeight * 0.55f, pillY + pillHeight / 2f),
        )
    }
}

object IslandFormatters {
    fun formatMillis(ms: Long): String {
        val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return "%d:%02d".format(minutes, seconds)
    }

    fun formatSeconds(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val minutes = safe / 60
        val seconds = safe % 60
        return "%02d:%02d".format(minutes, seconds)
    }

    fun formatStopwatch(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val minutes = (safe / 60_000L)
        val seconds = (safe / 1_000L) % 60L
        val hundredths = (safe / 10L) % 100L
        return "%02d:%02d.%02d".format(minutes, seconds, hundredths)
    }
}
