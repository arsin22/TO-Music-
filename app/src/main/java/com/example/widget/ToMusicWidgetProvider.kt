package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import androidx.core.os.BundleCompat
import com.example.MainActivity
import com.example.R
import com.example.audio.PlaybackService
import com.example.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.max
import kotlin.math.min

class ToMusicWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_WIDGET_PLAY_PAUSE = "com.example.widget.PLAY_PAUSE"
        const val ACTION_WIDGET_NEXT = "com.example.widget.NEXT"
        const val ACTION_WIDGET_PREV = "com.example.widget.PREV"
        const val ACTION_WIDGET_FAVORITE = "com.example.widget.FAVORITE"

        private enum class WidgetLayoutMode {
            COMPACT,
            STACKED,
            FULL
        }

        fun updateAllWidgets(
            context: Context,
            title: String?,
            artist: String?,
            coverFilePath: String?,
            isPlaying: Boolean,
            isFavorite: Boolean
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, ToMusicWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return

            val density = context.resources.displayMetrics.density
            val targetArtPx = (72f * density).toInt().coerceIn(144, 288)
            val decodedArt = decodeSmallBitmap(context, coverFilePath, targetArtPx)
            val roundedArtLarge = decodedArt?.let {
                createRoundedSquircleBitmap(it, targetArtPx, 18f * density)
            }
            val compactArtPx = (44f * density).toInt().coerceIn(96, 192)
            val roundedArtCompact = decodedArt?.let {
                createRoundedSquircleBitmap(it, compactArtPx, 12f * density)
            }
            val glowBitmap = decodedArt?.let { extractCoverGlowColor(it) }?.let { accent ->
                createAmbientGlowBitmap(accent)
            }

            for (appWidgetId in ids) {
                val options = manager.getAppWidgetOptions(appWidgetId)
                val views = buildRemoteViews(
                    context = context,
                    options = options,
                    title = title,
                    artist = artist,
                    artLargeBitmap = roundedArtLarge,
                    artCompactBitmap = roundedArtCompact,
                    glowBitmap = glowBitmap,
                    isPlaying = isPlaying,
                    isFavorite = isFavorite
                )
                manager.updateAppWidget(appWidgetId, views)
            }
        }

        private fun resolveWidgetDpSize(context: Context, options: Bundle): Triple<Int, Int, Boolean> {
            val isLandscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val sizes = BundleCompat.getParcelableArrayList(
                    options,
                    AppWidgetManager.OPTION_APPWIDGET_SIZES,
                    SizeF::class.java
                )
                if (!sizes.isNullOrEmpty()) {
                    val picked = if (isLandscape) {
                        sizes.maxByOrNull { it.width }
                    } else {
                        sizes.minByOrNull { it.width }
                    }
                    if (picked != null && picked.width > 0f && picked.height > 0f) {
                        return Triple(picked.width.toInt(), picked.height.toInt(), isLandscape)
                    }
                }
            }

            val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
            val maxW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
            val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
            val maxH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)

            val widthDp = if (isLandscape) (if (maxW > 0) maxW else minW) else minW
            val heightDp = if (isLandscape) minH else (if (maxH > 0) maxH else minH)

            return Triple(
                if (widthDp > 0) widthDp else 190,
                if (heightDp > 0) heightDp else 62,
                isLandscape
            )
        }

        private fun buildRemoteViews(
            context: Context,
            options: Bundle,
            title: String?,
            artist: String?,
            artLargeBitmap: Bitmap?,
            artCompactBitmap: Bitmap?,
            glowBitmap: Bitmap?,
            isPlaying: Boolean,
            isFavorite: Boolean
        ): RemoteViews {
            val (widthDp, heightDp, isLandscape) = resolveWidgetDpSize(context, options)
            val rawMinH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
            val mode = when {
                heightDp < 124 -> WidgetLayoutMode.COMPACT
                !isLandscape && rawMinH in 1 until 104 && heightDp < 134 -> WidgetLayoutMode.COMPACT
                widthDp < 285 -> WidgetLayoutMode.STACKED
                else -> WidgetLayoutMode.FULL
            }
            val layoutId = when (mode) {
                WidgetLayoutMode.COMPACT -> R.layout.widget_to_music_compact
                WidgetLayoutMode.STACKED -> R.layout.widget_to_music_stacked
                WidgetLayoutMode.FULL -> R.layout.widget_to_music
            }
            val views = RemoteViews(context.packageName, layoutId)

            views.setTextViewText(
                R.id.widget_title,
                title?.takeIf { it.isNotBlank() } ?: context.getString(R.string.brand_wordmark)
            )
            views.setTextViewText(
                R.id.widget_artist,
                artist?.takeIf { it.isNotBlank() } ?: context.getString(R.string.now_playing)
            )

            if (glowBitmap != null) {
                views.setImageViewBitmap(R.id.widget_accent_glow, glowBitmap)
                views.setViewVisibility(R.id.widget_accent_glow, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.widget_accent_glow, View.GONE)
            }

            val artBitmap = if (mode == WidgetLayoutMode.FULL) artLargeBitmap else artCompactBitmap
            val emptyArtPadDp = when (mode) {
                WidgetLayoutMode.COMPACT -> 10
                WidgetLayoutMode.STACKED -> 11
                WidgetLayoutMode.FULL -> 18
            }
            if (artBitmap != null) {
                views.setImageViewBitmap(R.id.widget_artwork, artBitmap)
                views.setViewPadding(R.id.widget_artwork, 0, 0, 0, 0)
            } else {
                val padPx = (emptyArtPadDp * context.resources.displayMetrics.density).toInt()
                views.setImageViewResource(R.id.widget_artwork, R.drawable.ic_notif_music)
                views.setViewPadding(R.id.widget_artwork, padPx, padPx, padPx, padPx)
            }

            views.setImageViewResource(
                R.id.widget_btn_play,
                if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
            )
            views.setImageViewResource(
                R.id.widget_btn_favorite,
                if (isFavorite) R.drawable.ic_notif_heart_filled else R.drawable.ic_notif_heart_outline
            )
            views.setInt(
                R.id.widget_btn_favorite,
                "setColorFilter",
                if (isFavorite) 0xFFFB7185.toInt() else 0xD8FFFFFF.toInt()
            )

            // Responsive button visibility so controls never clip at any width or height
            val hasTrack = !title.isNullOrBlank()
            when (mode) {
                WidgetLayoutMode.COMPACT -> {
                    views.setViewVisibility(
                        R.id.widget_btn_favorite,
                        if (hasTrack && widthDp >= 290) View.VISIBLE else View.GONE
                    )
                    views.setViewVisibility(
                        R.id.widget_btn_prev,
                        if (widthDp >= 240) View.VISIBLE else View.GONE
                    )
                    views.setViewVisibility(
                        R.id.widget_btn_next,
                        if (widthDp >= 152) View.VISIBLE else View.GONE
                    )
                }
                WidgetLayoutMode.STACKED -> {
                    views.setViewVisibility(
                        R.id.widget_brand,
                        if (widthDp >= 235) View.VISIBLE else View.GONE
                    )
                    views.setViewVisibility(
                        R.id.widget_btn_favorite,
                        if (hasTrack && widthDp >= 152) View.VISIBLE else View.GONE
                    )
                    views.setViewVisibility(
                        R.id.widget_btn_prev,
                        if (widthDp >= 150) View.VISIBLE else View.GONE
                    )
                    views.setViewVisibility(
                        R.id.widget_btn_next,
                        if (widthDp >= 115) View.VISIBLE else View.GONE
                    )
                }
                WidgetLayoutMode.FULL -> {
                    views.setViewVisibility(
                        R.id.widget_brand,
                        if (widthDp >= 310) View.VISIBLE else View.GONE
                    )
                    views.setViewVisibility(
                        R.id.widget_btn_favorite,
                        if (hasTrack) View.VISIBLE else View.INVISIBLE
                    )
                    views.setViewVisibility(R.id.widget_btn_prev, View.VISIBLE)
                    views.setViewVisibility(R.id.widget_btn_next, View.VISIBLE)
                }
            }

            // Open app when tapping track info or artwork
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                100,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_artwork, openPending)
            views.setOnClickPendingIntent(R.id.widget_info_area, openPending)

            views.setOnClickPendingIntent(
                R.id.widget_btn_play,
                broadcastPendingIntent(context, ACTION_WIDGET_PLAY_PAUSE, 101)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_next,
                broadcastPendingIntent(context, ACTION_WIDGET_NEXT, 102)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_prev,
                broadcastPendingIntent(context, ACTION_WIDGET_PREV, 103)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_favorite,
                broadcastPendingIntent(context, ACTION_WIDGET_FAVORITE, 104)
            )

            return views
        }

        private fun createRoundedSquircleBitmap(source: Bitmap, targetPx: Int, radiusPx: Float): Bitmap {
            val out = Bitmap.createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val rect = RectF(0f, 0f, targetPx.toFloat(), targetPx.toFloat())
            val corner = min(radiusPx, targetPx * 0.28f)
            canvas.drawRoundRect(rect, corner, corner, paint)
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)

            val scale = max(targetPx.toFloat() / source.width, targetPx.toFloat() / source.height)
            val drawW = source.width * scale
            val drawH = source.height * scale
            val left = (targetPx - drawW) / 2f
            val top = (targetPx - drawH) / 2f
            canvas.drawBitmap(source, null, RectF(left, top, left + drawW, top + drawH), paint)
            return out
        }

        private fun extractCoverGlowColor(bitmap: Bitmap): Int? {
            val w = bitmap.width
            val h = bitmap.height
            if (w <= 0 || h <= 0) return null
            var bestScore = 0f
            var bestColor = 0
            val hsv = FloatArray(3)
            val stepX = max(1, w / 10)
            val stepY = max(1, h / 10)
            for (y in 0 until h step stepY) {
                for (x in 0 until w step stepX) {
                    val px = bitmap.getPixel(x, y)
                    Color.colorToHSV(px, hsv)
                    val sat = hsv[1]
                    val value = hsv[2]
                    if (sat >= 0.22f && value in 0.22f..0.95f) {
                        val score = sat * (0.6f + value * 0.4f)
                        if (score > bestScore) {
                            bestScore = score
                            hsv[1] = min(0.85f, max(0.45f, sat * 1.15f))
                            hsv[2] = max(0.58f, value)
                            bestColor = Color.HSVToColor(hsv)
                        }
                    }
                }
            }
            return if (bestScore > 0f) bestColor else null
        }

        private fun createAmbientGlowBitmap(accentColor: Int): Bitmap {
            val w = 240
            val h = 110
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val r = Color.red(accentColor)
            val g = Color.green(accentColor)
            val b = Color.blue(accentColor)
            val center = Color.argb(92, r, g, b)
            val mid = Color.argb(38, r, g, b)
            val edge = Color.argb(0, r, g, b)

            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.shader = RadialGradient(
                w * 0.24f,
                h * 0.50f,
                w * 0.68f,
                intArrayOf(center, mid, edge),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            return out
        }

        private fun broadcastPendingIntent(context: Context, action: String, reqCode: Int): PendingIntent {
            val intent = Intent(context, ToMusicWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun decodeSmallBitmap(context: Context, coverPath: String?, targetPx: Int): Bitmap? {
            if (coverPath.isNullOrBlank()) return null
            if (coverPath.startsWith("http://") || coverPath.startsWith("https://")) {
                return null
            }
            return runCatching {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                when {
                    coverPath.startsWith("content://") || coverPath.startsWith("file://") -> {
                        val uri = Uri.parse(coverPath)
                        context.contentResolver.openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(it, null, opts)
                        }
                        val sample = calculateInSampleSize(opts.outWidth, opts.outHeight, targetPx)
                        val decOpts = BitmapFactory.Options().apply {
                            inSampleSize = sample
                            inPreferredConfig = Bitmap.Config.RGB_565
                        }
                        context.contentResolver.openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(it, null, decOpts)
                        }
                    }
                    else -> {
                        val f = File(coverPath)
                        if (!f.exists()) return null
                        BitmapFactory.decodeFile(f.absolutePath, opts)
                        val sample = calculateInSampleSize(opts.outWidth, opts.outHeight, targetPx)
                        val decOpts = BitmapFactory.Options().apply {
                            inSampleSize = sample
                            inPreferredConfig = Bitmap.Config.RGB_565
                        }
                        BitmapFactory.decodeFile(f.absolutePath, decOpts)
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

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        refreshWidgetsAsync(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        refreshWidgetsAsync(context)
    }

    private fun refreshWidgetsAsync(context: Context) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val snapshot = PlaybackService.latestSnapshot
                if (snapshot != null) {
                    updateAllWidgets(
                        context = appContext,
                        title = snapshot.title,
                        artist = snapshot.artist,
                        coverFilePath = snapshot.coverFilePath,
                        isPlaying = snapshot.isPlaying,
                        isFavorite = snapshot.isFavorite
                    )
                } else {
                    val tracks = AppDatabase.getInstance(appContext).trackDao().getAllTracksOnce()
                    val pick = tracks.maxByOrNull { it.lastPlayedAt ?: 0L } ?: tracks.firstOrNull()
                    updateAllWidgets(
                        context = appContext,
                        title = pick?.title,
                        artist = pick?.artist,
                        coverFilePath = pick?.coverFilePath,
                        isPlaying = false,
                        isFavorite = pick?.isFavorite ?: false
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_WIDGET_FAVORITE -> {
                if (PlaybackService.latestSnapshot?.isPlaying == true) {
                    runCatching {
                        context.startService(
                            Intent(context, PlaybackService::class.java).apply {
                                action = PlaybackService.ACTION_WIDGET_TOGGLE_FAVORITE
                            }
                        )
                    }
                    return
                }
                val pendingResult = goAsync()
                val appContext = context.applicationContext
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val dao = AppDatabase.getInstance(appContext).trackDao()
                        val snapId = PlaybackService.latestSnapshot?.trackId
                        val track = if (snapId != null) {
                            dao.getTrackById(snapId)
                        } else {
                            val all = dao.getAllTracksOnce()
                            all.maxByOrNull { it.lastPlayedAt ?: 0L } ?: all.firstOrNull()
                        }
                        if (track != null) {
                            val nextFav = !track.isFavorite
                            dao.updateFavorite(track.id, nextFav)
                            val updated = PlaybackService.WidgetSnapshot(
                                trackId = track.id,
                                title = track.title,
                                artist = track.artist,
                                coverFilePath = track.coverFilePath,
                                isPlaying = false,
                                isFavorite = nextFav
                            )
                            PlaybackService.latestSnapshot = updated
                            updateAllWidgets(
                                context = appContext,
                                title = updated.title,
                                artist = updated.artist,
                                coverFilePath = updated.coverFilePath,
                                isPlaying = false,
                                isFavorite = nextFav
                            )
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_WIDGET_PLAY_PAUSE, ACTION_WIDGET_NEXT, ACTION_WIDGET_PREV -> {
                val serviceAction = when (intent.action) {
                    ACTION_WIDGET_PLAY_PAUSE -> PlaybackService.ACTION_WIDGET_TOGGLE_PLAY
                    ACTION_WIDGET_NEXT -> PlaybackService.ACTION_WIDGET_NEXT
                    else -> PlaybackService.ACTION_WIDGET_PREV
                }
                val svcIntent = Intent(context, PlaybackService::class.java).apply {
                    action = serviceAction
                }
                runCatching {
                    ContextCompat.startForegroundService(context, svcIntent)
                }
            }
        }
    }
}
