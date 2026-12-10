package com.example.audio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import com.example.R
import com.example.data.model.NotificationStyle
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.ListeningExecutorService
import com.google.common.util.concurrent.MoreExecutors
import java.io.File
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(UnstableApi::class)
class XxiMediaBitmapLoader(
    private val context: Context
) : BitmapLoader {

    companion object {
        private const val CARD_W = 1000
        private const val CARD_H = 520
        private const val DEFAULT_ACCENT = 0xFFC78A68.toInt()
        private const val DARK_BASE = 0xFF111114.toInt()
    }

    private val executor: ListeningExecutorService = MoreExecutors.listeningDecorator(
        Executors.newSingleThreadExecutor()
    )

    @Volatile
    private var cachedKey: String? = null

    @Volatile
    private var cachedBitmap: Bitmap? = null

    override fun supportsMimeType(mimeType: String): Boolean {
        return mimeType.startsWith("image/", ignoreCase = true)
    }

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> {
        return executor.submit(Callable {
            decodeBytesSampled(data, 512)
                ?: throw IllegalArgumentException("Failed to decode artwork bytes")
        })
    }

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> {
        return executor.submit(Callable {
            loadUriSampled(uri, 512)
                ?: throw IllegalArgumentException("Failed to load artwork uri: $uri")
        })
    }

    override fun loadBitmapFromMetadata(metadata: MediaMetadata): ListenableFuture<Bitmap>? {
        val style = PlaybackService.notificationStyle
        if (style == NotificationStyle.SYSTEM_NATIVE) {
            val data = metadata.artworkData
            if (data != null) return decodeBitmap(data)
            val uri = metadata.artworkUri
            if (uri != null) return loadBitmap(uri)
            return null
        }

        if (style == NotificationStyle.CUSTOM_CAPSULE) {
            // In CUSTOM_CAPSULE mode, RemoteViews handles notification visuals;
            // still keep dark composite card for Bluetooth/Android Auto metadata consumers.
            return buildDarkCompositeFuture(metadata)
        }

        return buildDarkCompositeFuture(metadata)
    }

    private fun buildDarkCompositeFuture(metadata: MediaMetadata): ListenableFuture<Bitmap> {
        val snapshotCover = PlaybackService.latestSnapshot?.coverFilePath
        val uriStr = metadata.artworkUri?.toString()
        val dataBytes = metadata.artworkData
        val dataSig = dataBytes?.let { "${it.size}_${it.firstOrNull()}_${it.lastOrNull()}" } ?: ""
        val key = "${NotificationStyle.SYSTEM_DARK_CARD.name}|${snapshotCover.orEmpty()}|${uriStr.orEmpty()}|$dataSig"

        val existingKey = cachedKey
        val existingBmp = cachedBitmap
        if (existingKey == key && existingBmp != null && !existingBmp.isRecycled) {
            return Futures.immediateFuture(existingBmp)
        }

        return executor.submit(Callable {
            val coverBmp = when {
                dataBytes != null -> decodeBytesSampled(dataBytes, 320)
                metadata.artworkUri != null -> loadUriSampled(metadata.artworkUri!!, 320)
                !snapshotCover.isNullOrBlank() -> loadPathOrUriSampled(snapshotCover, 320)
                else -> null
            }
            val composed = renderDarkMediaBackdrop(coverBmp)
            cachedKey = key
            cachedBitmap = composed
            composed
        })
    }

    private fun renderDarkMediaBackdrop(coverBitmap: Bitmap?): Bitmap {
        val out = Bitmap.createBitmap(CARD_W, CARD_H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        // Solid deep dark matte card backdrop so MIUI/HyperOS left-side fade stays dark & readable
        canvas.drawColor(DARK_BASE)

        val accentColor = coverBitmap?.let { extractWarmAccent(it) } ?: DEFAULT_ACCENT

        // Subtle localized ambient glow strictly behind the right-side cover tile
        val r = Color.red(accentColor)
        val g = Color.green(accentColor)
        val b = Color.blue(accentColor)
        val glowCenterX = 815f
        val glowCenterY = 195f
        val glowRadius = 330f
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                glowCenterX,
                glowCenterY,
                glowRadius,
                intArrayOf(
                    Color.argb(42, r, g, b),
                    Color.argb(14, r, g, b),
                    Color.argb(0, r, g, b)
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(CARD_W * 0.44f, 0f, CARD_W.toFloat(), CARD_H.toFloat(), glowPaint)

        // Rounded squircle cover in upper-right, leaving lower-right clear for OS audio-output button
        val tileSize = 256f
        val tileRight = CARD_W - 44f
        val tileLeft = tileRight - tileSize
        val tileTop = 54f
        val tileBottom = tileTop + tileSize
        val corner = 62f
        val tileRect = RectF(tileLeft, tileTop, tileRight, tileBottom)

        if (coverBitmap != null) {
            val roundedTile = createRoundedCoverTile(coverBitmap, tileSize.toInt(), corner)
            canvas.drawBitmap(roundedTile, null, tileRect, Paint(Paint.ANTI_ALIAS_FLAG))
        } else {
            val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
            }
            canvas.drawRoundRect(tileRect, corner, corner, tilePaint)
            val noteDrawable = ContextCompat.getDrawable(context, R.drawable.ic_notif_music)?.mutate()
            if (noteDrawable != null) {
                val pad = (tileSize * 0.27f).roundToInt()
                noteDrawable.colorFilter = PorterDuffColorFilter(0xFF1A1412.toInt(), PorterDuff.Mode.SRC_IN)
                noteDrawable.setBounds(
                    tileLeft.roundToInt() + pad,
                    tileTop.roundToInt() + pad,
                    tileRight.roundToInt() - pad,
                    tileBottom.roundToInt() - pad
                )
                noteDrawable.draw(canvas)
            }
        }

        // Crisp subtle hairline edge rim around the rounded cover
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
            color = 0x2EFFFFFF
        }
        canvas.drawRoundRect(tileRect, corner, corner, rimPaint)

        return out
    }

    private fun createRoundedCoverTile(source: Bitmap, targetPx: Int, radiusPx: Float): Bitmap {
        val out = Bitmap.createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(0f, 0f, targetPx.toFloat(), targetPx.toFloat())
        canvas.drawRoundRect(rect, radiusPx, radiusPx, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)

        val scale = max(targetPx.toFloat() / source.width, targetPx.toFloat() / source.height)
        val drawW = source.width * scale
        val drawH = source.height * scale
        val left = (targetPx - drawW) / 2f
        val top = (targetPx - drawH) / 2f
        canvas.drawBitmap(source, null, RectF(left, top, left + drawW, top + drawH), paint)
        return out
    }

    private fun extractWarmAccent(bitmap: Bitmap): Int {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return DEFAULT_ACCENT
        var bestScore = 0f
        var bestColor = DEFAULT_ACCENT
        val hsv = FloatArray(3)
        val stepX = max(1, w / 10)
        val stepY = max(1, h / 10)
        for (y in 0 until h step stepY) {
            for (x in 0 until w step stepX) {
                val px = bitmap.getPixel(x, y)
                Color.colorToHSV(px, hsv)
                val sat = hsv[1]
                val value = hsv[2]
                if (sat >= 0.20f && value in 0.24f..0.95f) {
                    val score = sat * (0.6f + value * 0.4f)
                    if (score > bestScore) {
                        bestScore = score
                        hsv[1] = sat.coerceIn(0.36f, 0.78f)
                        hsv[2] = value.coerceIn(0.62f, 0.86f)
                        bestColor = Color.HSVToColor(hsv)
                    }
                }
            }
        }
        return if (bestScore > 0f) bestColor else DEFAULT_ACCENT
    }

    private fun decodeBytesSampled(bytes: ByteArray, reqPx: Int): Bitmap? {
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            val decOpts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(opts.outWidth, opts.outHeight, reqPx)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decOpts)
        }.getOrNull()
    }

    private fun loadUriSampled(uri: Uri, reqPx: Int): Bitmap? {
        val str = uri.toString()
        return loadPathOrUriSampled(str, reqPx)
    }

    private fun loadPathOrUriSampled(pathOrUri: String, reqPx: Int): Bitmap? {
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            when {
                pathOrUri.startsWith("content://") || pathOrUri.startsWith("file://") -> {
                    val uri = Uri.parse(pathOrUri)
                    context.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, opts)
                    }
                    val decOpts = BitmapFactory.Options().apply {
                        inSampleSize = calculateInSampleSize(opts.outWidth, opts.outHeight, reqPx)
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    context.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, decOpts)
                    }
                }
                else -> {
                    val file = File(pathOrUri)
                    if (!file.exists()) return null
                    BitmapFactory.decodeFile(file.absolutePath, opts)
                    val decOpts = BitmapFactory.Options().apply {
                        inSampleSize = calculateInSampleSize(opts.outWidth, opts.outHeight, reqPx)
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    BitmapFactory.decodeFile(file.absolutePath, decOpts)
                }
            }
        }.getOrNull()
    }

    private fun calculateInSampleSize(w: Int, h: Int, req: Int): Int {
        var inSample = 1
        if (w > req || h > req) {
            val halfW = w / 2
            val halfH = h / 2
            while (halfW / inSample >= req && halfH / inSample >= req) {
                inSample *= 2
            }
        }
        return inSample
    }
}
