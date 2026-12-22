package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.TrackItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

data class AudioPlaybackSnapshot(
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 180_000L,
    val levels: List<Float> = listOf(0.24f, 0.42f, 0.6f, 0.36f, 0.5f),
    val completedCount: Int = 0,
)

class AmbientAudioEngine(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var synthJob: Job? = null
    private var progressJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var audioTrack: AudioTrack? = null

    private var activeTrack: TrackItem? = null
    private var currentPositionMs: Long = 0L
    private var currentDurationMs: Long = 180_000L
    private var completedCount: Int = 0

    private val _snapshot = MutableStateFlow(AudioPlaybackSnapshot())
    val snapshot: StateFlow<AudioPlaybackSnapshot> = _snapshot.asStateFlow()

    fun loadAndPlay(track: TrackItem) {
        stopAll()
        activeTrack = track
        currentPositionMs = 0L
        currentDurationMs = track.durationMs
        if (track.localUri != null) {
            playLocalUri(Uri.parse(track.localUri), track.durationMs)
        } else {
            playSynthTrack(track)
        }
    }

    fun togglePlayPause(currentTrack: TrackItem) {
        val playing = _snapshot.value.isPlaying
        if (playing) {
            pause()
        } else {
            if (activeTrack?.id != currentTrack.id) {
                loadAndPlay(currentTrack)
            } else if (currentTrack.localUri != null && mediaPlayer != null) {
                runCatching {
                    mediaPlayer?.start()
                    startProgressPolling(isLocal = true)
                    updateSnapshot(isPlaying = true)
                }.onFailure {
                    playLocalUri(Uri.parse(currentTrack.localUri), currentDurationMs)
                }
            } else {
                playSynthTrack(currentTrack)
            }
        }
    }

    fun pause() {
        synthJob?.cancel()
        synthJob = null
        progressJob?.cancel()
        progressJob = null
        runCatching { audioTrack?.pause(); audioTrack?.flush(); audioTrack?.release() }
        audioTrack = null
        runCatching {
            if (mediaPlayer?.isPlaying == true) {
                currentPositionMs = mediaPlayer?.currentPosition?.toLong() ?: currentPositionMs
                mediaPlayer?.pause()
            }
        }
        updateSnapshot(
            isPlaying = false,
            levels = listOf(0.22f, 0.30f, 0.38f, 0.28f, 0.22f),
        )
    }

    fun seekTo(targetMs: Long) {
        val clamped = targetMs.coerceIn(0L, currentDurationMs.coerceAtLeast(1L))
        currentPositionMs = clamped
        runCatching { mediaPlayer?.seekTo(clamped.toInt()) }
        updateSnapshot(isPlaying = _snapshot.value.isPlaying)
    }

    fun resolveLocalAudioMeta(uri: Uri): Pair<String, Long> {
        var displayName = "Imported Track"
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            displayName = cursor.getString(idx)
                                ?.substringBeforeLast('.')
                                ?.replace('_', ' ')
                                ?.ifBlank { displayName } ?: displayName
                        }
                    }
                }
        }
        var duration = 180_000L
        runCatching {
            val mp = MediaPlayer()
            mp.setDataSource(context, uri)
            mp.prepare()
            duration = mp.duration.toLong().coerceAtLeast(1_000L)
            mp.release()
        }
        return displayName to duration
    }

    private fun playLocalUri(uri: Uri, fallbackDurationMs: Long) {
        runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, uri)
                setOnCompletionListener {
                    currentPositionMs = 0L
                    completedCount += 1
                    pause()
                }
                prepare()
                currentDurationMs = duration.toLong().coerceAtLeast(fallbackDurationMs)
                start()
            }
            mediaPlayer = player
            startProgressPolling(isLocal = true)
            updateSnapshot(isPlaying = true)
        }.onFailure {
            // Fallback gently to ambient synthesis if URI cannot be decoded
            activeTrack?.let { playSynthTrack(it) }
        }
    }

    private fun playSynthTrack(track: TrackItem) {
        synthJob?.cancel()
        progressJob?.cancel()
        startProgressPolling(isLocal = false)
        updateSnapshot(isPlaying = true)

        synthJob = scope.launch(Dispatchers.Default) {
            val sampleRate = 22050
            val bufferSamples = 2048
            val pcmBuffer = ShortArray(bufferSamples)

            val trackOut = runCatching {
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                ).coerceAtLeast(bufferSamples * 2)
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull()

            audioTrack = trackOut
            runCatching { trackOut?.play() }

            var phase = (currentPositionMs / 1000.0) * 2.0 * PI * track.rootFreqHz
            var lfoTime = currentPositionMs / 1000.0
            val chord = track.chordRatios

            while (isActive) {
                for (i in 0 until bufferSamples) {
                    val t = lfoTime + i.toDouble() / sampleRate
                    val breathing = 0.52 + 0.35 * sin(2.0 * PI * 0.14 * t)
                    var sampleSum = 0.0
                    chord.forEachIndexed { idx, ratio ->
                        val detune = 1.0 + (idx - 1.5) * 0.0025 * sin(2.0 * PI * (0.09 + idx * 0.03) * t)
                        val wave = sin(phase * ratio * detune)
                        sampleSum += wave * (0.45 / chord.size)
                    }
                    // Soft sub harmonic warmth
                    sampleSum += 0.18 * sin(phase * 0.5)
                    val value = (sampleSum * breathing * 0.38 * Short.MAX_VALUE)
                        .toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    pcmBuffer[i] = value.toShort()
                    phase += (2.0 * PI * track.rootFreqHz) / sampleRate
                }
                lfoTime += bufferSamples.toDouble() / sampleRate
                if (trackOut != null) {
                    runCatching { trackOut.write(pcmBuffer, 0, bufferSamples) }
                } else {
                    delay(85L)
                }
            }
        }
    }

    private fun startProgressPolling(isLocal: Boolean) {
        progressJob?.cancel()
        progressJob = scope.launch {
            var tick = 0
            while (isActive) {
                delay(120L)
                tick += 1
                if (isLocal) {
                    currentPositionMs = runCatching {
                        mediaPlayer?.currentPosition?.toLong() ?: currentPositionMs
                    }.getOrDefault(currentPositionMs)
                } else {
                    currentPositionMs += 120L
                    if (currentPositionMs >= currentDurationMs) {
                        currentPositionMs = 0L
                        completedCount += 1
                        pause()
                        return@launch
                    }
                }
                val t = (currentPositionMs / 1000.0) + tick * 0.04
                val dynamicLevels = listOf(
                    0.26f + 0.64f * abs(sin(t * 2.7)).toFloat(),
                    0.32f + 0.60f * abs(sin(t * 3.4 + 0.8)).toFloat(),
                    0.40f + 0.56f * abs(sin(t * 4.1 + 1.6)).toFloat(),
                    0.28f + 0.62f * abs(sin(t * 3.0 + 2.4)).toFloat(),
                    0.22f + 0.58f * abs(sin(t * 2.3 + 3.1)).toFloat(),
                )
                updateSnapshot(isPlaying = true, levels = dynamicLevels)
            }
        }
    }

    private fun stopAll() {
        synthJob?.cancel()
        synthJob = null
        progressJob?.cancel()
        progressJob = null
        runCatching { audioTrack?.stop(); audioTrack?.release() }
        audioTrack = null
        runCatching { mediaPlayer?.stop(); mediaPlayer?.release() }
        mediaPlayer = null
    }

    private fun updateSnapshot(
        isPlaying: Boolean,
        levels: List<Float> = _snapshot.value.levels,
    ) {
        _snapshot.value = AudioPlaybackSnapshot(
            isPlaying = isPlaying,
            positionMs = currentPositionMs,
            durationMs = currentDurationMs,
            levels = levels,
            completedCount = completedCount,
        )
    }

    fun release() {
        stopAll()
        scope.cancel()
    }
}
