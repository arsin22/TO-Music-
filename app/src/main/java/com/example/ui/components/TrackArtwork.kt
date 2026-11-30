package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.LocalAppColors
import java.io.File
import java.util.concurrent.ConcurrentHashMap

enum class ArtworkSize(val dp: Dp, val corner: Dp, val iconDp: Dp) {
    SM(46.dp, 12.dp, 22.dp),
    MD(56.dp, 16.dp, 26.dp),
    LG(256.dp, 26.dp, 90.dp)
}

object FailedCoverRegistry {
    private val failedPaths: MutableSet<String> = ConcurrentHashMap.newKeySet()

    fun isFailed(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        return path in failedPaths
    }

    fun markFailed(path: String?) {
        if (!path.isNullOrBlank()) {
            failedPaths.add(path)
        }
    }
}

fun resolveCoverModel(coverFilePath: String?): Any? {
    if (coverFilePath.isNullOrBlank() || FailedCoverRegistry.isFailed(coverFilePath)) return null
    return if (coverFilePath.startsWith("content://") || coverFilePath.startsWith("file://")) {
        Uri.parse(coverFilePath)
    } else {
        File(coverFilePath)
    }
}

@Composable
fun TrackArtwork(
    title: String,
    coverFilePath: String?,
    accentHue: Int,
    size: ArtworkSize = ArtworkSize.MD,
    @Suppress("UNUSED_PARAMETER") isPlaying: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val context = LocalContext.current
    val pxSize = with(LocalDensity.current) { size.dp.roundToPx().coerceAtLeast(64) }
    val shape = remember(size.corner) { RoundedCornerShape(size.corner) }
    val coverModel = remember(coverFilePath) { resolveCoverModel(coverFilePath) }
    var imageError by remember(coverFilePath) {
        mutableStateOf(FailedCoverRegistry.isFailed(coverFilePath))
    }

    val imageRequest = remember(coverModel, pxSize, context) {
        coverModel?.let { model ->
            ImageRequest.Builder(context)
                .data(model)
                .size(pxSize, pxSize)
                .allowHardware(true)
                .crossfade(false)
                .build()
        }
    }

    val showFallback = imageRequest == null || imageError

    val deepBase = remember(accentHue, colors.isDark) {
        Color.hsl(
            accentHue.toFloat(),
            if (colors.isDark) 0.42f else 0.34f,
            if (colors.isDark) 0.17f else 0.86f
        ).copy(alpha = 0.96f)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size.dp)
            .clip(shape)
            .background(deepBase)
            .border(
                1.dp,
                Brush.verticalGradient(listOf(colors.glassRimTop, colors.glassRimBottom)),
                shape
            )
    ) {
        if (showFallback) {
            Icon(
                imageVector = Icons.Rounded.Album,
                contentDescription = title,
                tint = if (colors.isDark) Color.White.copy(alpha = 0.78f) else Color(0xFF1E293B).copy(alpha = 0.76f),
                modifier = Modifier.size(size.iconDp)
            )
        } else {
            AsyncImage(
                model = imageRequest,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                onError = {
                    FailedCoverRegistry.markFailed(coverFilePath)
                    imageError = true
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
