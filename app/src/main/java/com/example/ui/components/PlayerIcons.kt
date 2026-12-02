package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.hypot
import kotlin.math.min

/**
 * Plump, softly curved Play/Pause icon that continuously morphs like liquid between
 * a chunky rounded play triangle and twin capsule-rounded pause bars.
 */
@Composable
fun ChunkyPlayPauseIcon(
    isPlaying: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val morph by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = if (reduceMotion) {
            tween(140, easing = FastOutSlowInEasing)
        } else {
            spring(dampingRatio = 0.68f, stiffness = 420f)
        },
        label = "chunky_play_pause_morph"
    )

    val path = remember { Path() }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val t = morph.coerceIn(0f, 1f)
        val radius = min(w, h) * 0.088f

        if (t <= 0.03f) {
            // Unified solid rounded Play triangle with zero center seam/notch
            path.reset()
            path.addRoundedQuad(
                tl = Offset(0.22f * w, 0.16f * h),
                tr = Offset(0.84f * w, 0.485f * h),
                br = Offset(0.84f * w, 0.515f * h),
                bl = Offset(0.22f * w, 0.84f * h),
                cornerRadius = radius
            )
            drawPath(path = path, color = tint)
        } else {
            // Left half of Play -> Left Pause pill bar
            val lTl = lerpOffset(Offset(0.22f * w, 0.16f * h), Offset(0.19f * w, 0.16f * h), t)
            val lTr = lerpOffset(Offset(0.54f * w, 0.33f * h), Offset(0.43f * w, 0.16f * h), t)
            val lBr = lerpOffset(Offset(0.54f * w, 0.67f * h), Offset(0.43f * w, 0.84f * h), t)
            val lBl = lerpOffset(Offset(0.22f * w, 0.84f * h), Offset(0.19f * w, 0.84f * h), t)

            // Right half of Play -> Right Pause pill bar
            val rTl = lerpOffset(Offset(0.50f * w, 0.31f * h), Offset(0.57f * w, 0.16f * h), t)
            val rTr = lerpOffset(Offset(0.84f * w, 0.485f * h), Offset(0.81f * w, 0.16f * h), t)
            val rBr = lerpOffset(Offset(0.84f * w, 0.515f * h), Offset(0.81f * w, 0.84f * h), t)
            val rBl = lerpOffset(Offset(0.50f * w, 0.69f * h), Offset(0.57f * w, 0.84f * h), t)

            val innerRadius = radius * ((t - 0.03f) / 0.35f).coerceIn(0f, 1f)

            path.reset()
            path.addRoundedQuadWithRadii(
                pts = arrayOf(lTl, lTr, lBr, lBl),
                radii = floatArrayOf(radius, innerRadius, innerRadius, radius)
            )
            drawPath(path = path, color = tint)

            path.reset()
            path.addRoundedQuadWithRadii(
                pts = arrayOf(rTl, rTr, rBr, rBl),
                radii = floatArrayOf(innerRadius, radius, radius, innerRadius)
            )
            drawPath(path = path, color = tint)
        }
    }
}

/**
 * Plump, softly curved Previous Track glyph with spring directional kick on tap.
 */
@Composable
fun ChunkySkipPreviousIcon(
    tint: Color,
    nudgeTrigger: Int = 0,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val nudge = remember { Animatable(0f) }

    LaunchedEffect(nudgeTrigger) {
        if (nudgeTrigger > 0 && !reduceMotion) {
            nudge.snapTo(-1f)
            nudge.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = 380f
                )
            )
        }
    }

    val path = remember { Path() }

    Canvas(
        modifier = modifier.graphicsLayer {
            val k = nudge.value
            translationX = k * 5.5.dp.toPx()
            scaleX = 1f + k * 0.08f
            scaleY = 1f - k * 0.06f
        }
    ) {
        val w = size.width
        val h = size.height
        val barWidth = w * 0.16f
        val barTop = h * 0.20f
        val barHeight = h * 0.60f

        // Left plump pill stop-bar
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.13f, barTop),
            size = Size(barWidth, barHeight),
            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
        )

        // Plump softly rounded left-pointing triangle
        val radius = min(w, h) * 0.092f
        path.reset()
        path.addRoundedQuad(
            tl = Offset(w * 0.84f, h * 0.20f),
            tr = Offset(w * 0.84f, h * 0.80f),
            br = Offset(w * 0.36f, h * 0.515f),
            bl = Offset(w * 0.36f, h * 0.485f),
            cornerRadius = radius
        )
        drawPath(path = path, color = tint)
    }
}

/**
 * Plump, softly curved Next Track glyph with spring directional kick on tap.
 */
@Composable
fun ChunkySkipNextIcon(
    tint: Color,
    nudgeTrigger: Int = 0,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val nudge = remember { Animatable(0f) }

    LaunchedEffect(nudgeTrigger) {
        if (nudgeTrigger > 0 && !reduceMotion) {
            nudge.snapTo(1f)
            nudge.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = 380f
                )
            )
        }
    }

    val path = remember { Path() }

    Canvas(
        modifier = modifier.graphicsLayer {
            val k = nudge.value
            translationX = k * 5.5.dp.toPx()
            scaleX = 1f - k * 0.08f
            scaleY = 1f + k * 0.06f
        }
    ) {
        val w = size.width
        val h = size.height
        val barWidth = w * 0.16f
        val barTop = h * 0.20f
        val barHeight = h * 0.60f

        // Plump softly rounded right-pointing triangle
        val radius = min(w, h) * 0.092f
        path.reset()
        path.addRoundedQuad(
            tl = Offset(w * 0.16f, h * 0.20f),
            tr = Offset(w * 0.64f, h * 0.485f),
            br = Offset(w * 0.64f, h * 0.515f),
            bl = Offset(w * 0.16f, h * 0.80f),
            cornerRadius = radius
        )
        drawPath(path = path, color = tint)

        // Right plump pill stop-bar
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.71f, barTop),
            size = Size(barWidth, barHeight),
            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
        )
    }
}

private fun lerpOffset(a: Offset, b: Offset, t: Float): Offset {
    return Offset(
        x = a.x + (b.x - a.x) * t,
        y = a.y + (b.y - a.y) * t
    )
}

private fun Path.addRoundedQuad(
    tl: Offset,
    tr: Offset,
    br: Offset,
    bl: Offset,
    cornerRadius: Float
) {
    addRoundedQuadWithRadii(
        pts = arrayOf(tl, tr, br, bl),
        radii = floatArrayOf(cornerRadius, cornerRadius, cornerRadius, cornerRadius)
    )
}

private fun Path.addRoundedQuadWithRadii(
    pts: Array<Offset>,
    radii: FloatArray
) {
    for (i in pts.indices) {
        val prev = pts[(i + 3) % 4]
        val curr = pts[i]
        val next = pts[(i + 1) % 4]
        val cr = radii[i]

        val dPrev = hypot(prev.x - curr.x, prev.y - curr.y).coerceAtLeast(1e-3f)
        val dNext = hypot(next.x - curr.x, next.y - curr.y).coerceAtLeast(1e-3f)

        val rPrev = min(cr, dPrev * 0.45f)
        val rNext = min(cr, dNext * 0.45f)

        val pIn = Offset(
            curr.x + (prev.x - curr.x) / dPrev * rPrev,
            curr.y + (prev.y - curr.y) / dPrev * rPrev
        )
        val pOut = Offset(
            curr.x + (next.x - curr.x) / dNext * rNext,
            curr.y + (next.y - curr.y) / dNext * rNext
        )

        if (i == 0) {
            moveTo(pIn.x, pIn.y)
        } else {
            lineTo(pIn.x, pIn.y)
        }
        quadraticTo(curr.x, curr.y, pOut.x, pOut.y)
    }
    close()
}
