package com.example.ui.components

import android.graphics.Color as AndroidColor
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.ui.theme.LocalAppColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

@Immutable
data class CoverGradientPalette(
    val startColor: Color,
    val endColor: Color,
    val trackTint: Color,
    val isChromatic: Boolean
)

private object CoverPaletteCache {
    private val cache = ConcurrentHashMap<String, CoverGradientPalette>()

    fun get(key: String): CoverGradientPalette? = cache[key]

    fun put(key: String, value: CoverGradientPalette) {
        if (cache.size > 240) cache.clear()
        cache[key] = value
    }
}

private fun defaultMonochromePalette(isDark: Boolean): CoverGradientPalette {
    return if (isDark) {
        CoverGradientPalette(
            startColor = Color(0xFF9898A4),
            endColor = Color(0xFF565662),
            trackTint = Color(0xFF1A1A22),
            isChromatic = false
        )
    } else {
        CoverGradientPalette(
            startColor = Color(0xFF42424C),
            endColor = Color(0xFF1C1C23),
            trackTint = Color(0xFFDCDDE6),
            isChromatic = false
        )
    }
}

@Composable
fun rememberCoverSeekBarPalette(
    coverFilePath: String?,
    isDark: Boolean
): CoverGradientPalette {
    val context = LocalContext.current
    val fallback = remember(isDark) { defaultMonochromePalette(isDark) }
    val cacheKey = remember(coverFilePath, isDark) { "${coverFilePath.orEmpty()}|$isDark" }

    var targetPalette by remember(cacheKey) {
        mutableStateOf(CoverPaletteCache.get(cacheKey) ?: fallback)
    }

    LaunchedEffect(cacheKey) {
        val cached = CoverPaletteCache.get(cacheKey)
        if (cached != null) {
            targetPalette = cached
            return@LaunchedEffect
        }
        val model = resolveCoverModel(coverFilePath)
        if (model == null) {
            targetPalette = fallback
            return@LaunchedEffect
        }
        val extracted = withContext(Dispatchers.IO) {
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(model)
                    .size(36, 36)
                    .allowHardware(false)
                    .build()
                val result = context.imageLoader.execute(request)
                val bitmap = ((result as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
                    ?: return@runCatching fallback
                extractGradientFromBitmap(bitmap, isDark)
            }.getOrDefault(fallback)
        }
        CoverPaletteCache.put(cacheKey, extracted)
        targetPalette = extracted
    }

    val colors = LocalAppColors.current
    val animSpec = remember { tween<Color>(durationMillis = 420, easing = FastOutSlowInEasing) }
    val start by animateColorAsState(targetPalette.startColor, animSpec, label = "cover_seek_start")
    val end by animateColorAsState(targetPalette.endColor, animSpec, label = "cover_seek_end")
    val tint by animateColorAsState(
        targetValue = if (colors.isDark) targetPalette.trackTint else targetPalette.trackTint,
        animationSpec = animSpec,
        label = "cover_seek_tint"
    )
    return CoverGradientPalette(
        startColor = start,
        endColor = end,
        trackTint = tint,
        isChromatic = targetPalette.isChromatic
    )
}

private fun extractGradientFromBitmap(
    bitmap: android.graphics.Bitmap,
    isDark: Boolean
): CoverGradientPalette {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= 0 || h <= 0) return defaultMonochromePalette(isDark)

    val pixels = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

    val bucketCount = 24
    val bucketWeight = FloatArray(bucketCount)
    val bucketHueSum = FloatArray(bucketCount)
    val bucketSatSum = FloatArray(bucketCount)
    val bucketValSum = FloatArray(bucketCount)
    val hsv = FloatArray(3)

    var totalChromaticWeight = 0f
    var validPixelCount = 0

    for (px in pixels) {
        val alpha = (px ushr 24) and 0xFF
        if (alpha < 128) continue
        validPixelCount++
        AndroidColor.colorToHSV(px, hsv)
        val hue = hsv[0]
        val sat = hsv[1]
        val bri = hsv[2]
        if (sat > 0.16f && bri > 0.14f && bri < 0.97f) {
            val weight = sat * (0.35f + bri * 0.65f) * (if (sat > 0.42f) 1.5f else 1f)
            val idx = ((hue / 15f).toInt()).coerceIn(0, bucketCount - 1)
            bucketWeight[idx] += weight
            bucketHueSum[idx] += hue * weight
            bucketSatSum[idx] += sat * weight
            bucketValSum[idx] += bri * weight
            totalChromaticWeight += weight
        }
    }

    if (validPixelCount == 0 || totalChromaticWeight < validPixelCount * 0.045f) {
        return defaultMonochromePalette(isDark)
    }

    var primaryIdx = 0
    for (i in 1 until bucketCount) {
        if (bucketWeight[i] > bucketWeight[primaryIdx]) primaryIdx = i
    }

    val pWeight = bucketWeight[primaryIdx].coerceAtLeast(1e-4f)
    val pHue = (bucketHueSum[primaryIdx] / pWeight) % 360f
    val pSat = (bucketSatSum[primaryIdx] / pWeight)
    val pVal = (bucketValSum[primaryIdx] / pWeight)

    // Find harmonious distinct secondary tone if present in cover art
    var secondaryIdx = -1
    var bestSecondaryScore = 0f
    for (i in 0 until bucketCount) {
        val diff = abs(i - primaryIdx)
        val circularDiff = minOf(diff, bucketCount - diff)
        if (circularDiff >= 2 && bucketWeight[i] > bestSecondaryScore) {
            bestSecondaryScore = bucketWeight[i]
            secondaryIdx = i
        }
    }

    val hasStrongSecondary = secondaryIdx >= 0 && bestSecondaryScore > pWeight * 0.22f
    val sHue: Float
    val sSat: Float
    val sVal: Float
    if (hasStrongSecondary) {
        val sw = bucketWeight[secondaryIdx].coerceAtLeast(1e-4f)
        sHue = (bucketHueSum[secondaryIdx] / sw) % 360f
        sSat = (bucketSatSum[secondaryIdx] / sw)
        sVal = (bucketValSum[secondaryIdx] / sw)
    } else {
        sHue = (pHue + 20f) % 360f
        sSat = pSat
        sVal = pVal * 0.85f
    }

    // Tune vibrancy & brightness so white timestamps inside the capsule are always razor-sharp
    val startColor = Color(
        AndroidColor.HSVToColor(
            floatArrayOf(
                pHue,
                pSat.coerceIn(0.46f, 0.84f),
                pVal.coerceIn(0.68f, 0.88f)
            )
        )
    )
    val endColor = Color(
        AndroidColor.HSVToColor(
            floatArrayOf(
                sHue,
                sSat.coerceIn(0.44f, 0.88f),
                sVal.coerceIn(0.46f, 0.72f)
            )
        )
    )
    val trackTint = Color(
        AndroidColor.HSVToColor(
            floatArrayOf(
                if (hasStrongSecondary) sHue else pHue,
                (pSat * 0.65f).coerceIn(0.24f, 0.56f),
                if (isDark) 0.22f else 0.86f
            )
        )
    )

    return CoverGradientPalette(
        startColor = startColor,
        endColor = endColor,
        trackTint = trackTint,
        isChromatic = true
    )
}
