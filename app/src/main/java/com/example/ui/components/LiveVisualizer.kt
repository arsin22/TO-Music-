package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.audio.AudioSpectrumHolder
import kotlin.math.exp
import kotlin.math.sin

private const val BAR_COUNT = AudioSpectrumHolder.BAR_COUNT

@Composable
fun LiveVisualizer(
    isPlaying: Boolean,
    accentHue: Int,
    playbackRate: Float = 1f,
    modifier: Modifier = Modifier
) {
    // Frame tick forces Canvas redraw at display refresh rate (120Hz) without recomposing parents
    var frameTick by remember { mutableLongStateOf(0L) }
    val rawSpectrum = remember { FloatArray(BAR_COUNT) }
    val displayBars = remember { FloatArray(BAR_COUNT) { 0.10f } }
    var phase by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isPlaying, playbackRate) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val dtSec = if (lastNanos == 0L) 0.016f
                else ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = frameNanos

                val energy = if (isPlaying) AudioSpectrumHolder.readSpectrum(rawSpectrum) else 0f
                val hasSignal = isPlaying && energy > 0.002f
                val attackRate = 1f - exp(-22f * dtSec)
                val releaseRate = 1f - exp(-9.5f * dtSec)

                var anyMoving = false
                for (i in 0 until BAR_COUNT) {
                    val target = when {
                        hasSignal -> (0.10f + rawSpectrum[i] * 0.88f).coerceIn(0.10f, 0.98f)
                        isPlaying -> {
                            // Ultra-subtle idle pulse during silent intros before audio samples arrive
                            0.10f + 0.03f * (0.5f + 0.5f * sin(frameNanos / 2.2e8f + i * 0.45f))
                        }
                        else -> (0.09f + 0.025f * sin(i * 0.55f)).coerceIn(0.07f, 0.14f)
                    }
                    val current = displayBars[i]
                    val factor = if (target > current) attackRate else releaseRate
                    val next = current + (target - current) * factor
                    if (kotlin.math.abs(next - current) > 0.0015f) anyMoving = true
                    displayBars[i] = next
                }

                if (isPlaying || anyMoving) {
                    frameTick = frameNanos
                }
                phase = frameNanos
            }
            // If paused and bars have fully settled at rest, stop spinning the frame loop
            if (!isPlaying && displayBars.all { it <= 0.15f }) {
                break
            }
        }
    }

    val bottomColor = remember(accentHue, isPlaying) {
        Color.hsl(accentHue.toFloat(), 0.85f, 0.60f).copy(alpha = if (isPlaying) 0.80f else 0.30f)
    }
    val topColor = remember(accentHue, isPlaying) {
        Color.hsl(((accentHue + 32) % 360).toFloat(), 0.92f, 0.72f).copy(alpha = if (isPlaying) 0.96f else 0.36f)
    }
    val brush = remember(topColor, bottomColor) {
        Brush.verticalGradient(colors = listOf(topColor, bottomColor))
    }

    Canvas(
        modifier = modifier
            .width(268.dp)
            .height(50.dp)
    ) {
        // Read frameTick inside DrawScope so only the Canvas draws on each vsync
        @Suppress("UNUSED_VARIABLE")
        val tick = frameTick

        val barWidth = (size.width / BAR_COUNT) * 0.50f
        val step = size.width / BAR_COUNT
        val corner = CornerRadius(barWidth / 2f, barWidth / 2f)

        for (i in 0 until BAR_COUNT) {
            val level = displayBars[i].coerceIn(0.07f, 0.98f)
            val barHeight = size.height * level
            val x = i * step + (step - barWidth) / 2f
            val y = size.height - barHeight
            drawRoundRect(
                brush = brush,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = corner
            )
        }
    }
}

@Composable
fun MiniEqualizer(
    isPlaying: Boolean,
    accentHue: Int,
    modifier: Modifier = Modifier
) {
    var frameTick by remember { mutableLongStateOf(0L) }
    val rawSpectrum = remember { FloatArray(BAR_COUNT) }
    val displayMini = remember { FloatArray(4) { 0.22f } }

    LaunchedEffect(isPlaying) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val dtSec = if (lastNanos == 0L) 0.016f
                else ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = frameNanos

                val energy = if (isPlaying) AudioSpectrumHolder.readSpectrum(rawSpectrum) else 0f
                val hasSignal = isPlaying && energy > 0.002f
                val attackRate = 1f - exp(-20f * dtSec)
                val releaseRate = 1f - exp(-10f * dtSec)

                var anyMoving = false
                for (b in 0 until 4) {
                    val target = if (hasSignal) {
                        val start = b * 7
                        var sum = 0f
                        for (k in start until start + 7) sum += rawSpectrum[k]
                        (0.22f + (sum / 7f) * 0.95f).coerceIn(0.22f, 1f)
                    } else if (isPlaying) {
                        0.28f + 0.14f * (0.5f + 0.5f * sin(frameNanos / 1.8e8f + b * 1.1f))
                    } else {
                        0.24f
                    }
                    val cur = displayMini[b]
                    val factor = if (target > cur) attackRate else releaseRate
                    val next = cur + (target - cur) * factor
                    if (kotlin.math.abs(next - cur) > 0.002f) anyMoving = true
                    displayMini[b] = next
                }

                if (isPlaying || anyMoving) {
                    frameTick = frameNanos
                }
            }
            if (!isPlaying && displayMini.all { it <= 0.26f }) {
                break
            }
        }
    }

    val barColor = remember(accentHue) { Color.hsl(accentHue.toFloat(), 0.86f, 0.68f) }

    Canvas(
        modifier = modifier
            .width(16.dp)
            .height(16.dp)
    ) {
        @Suppress("UNUSED_VARIABLE")
        val tick = frameTick

        val barWidth = 2.5.dp.toPx()
        val gap = (size.width - barWidth * 4) / 3f
        val corner = CornerRadius(barWidth / 2f, barWidth / 2f)

        for (i in 0 until 4) {
            val hRatio = displayMini[i].coerceIn(0.20f, 1f)
            val h = size.height * hRatio
            val x = i * (barWidth + gap)
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, size.height - h),
                size = Size(barWidth, h),
                cornerRadius = corner
            )
        }
    }
}
