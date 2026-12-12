package com.example.audio

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.RemoteViews
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import com.example.R
import com.example.data.model.NotificationStyle
import com.google.common.collect.ImmutableList
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@OptIn(UnstableApi::class)
class XxiMediaNotificationProvider(
    private val context: Context
) : MediaNotification.Provider {

    companion object {
        const val CHANNEL_ID = "xxi_playback_channel"
        private const val DEFAULT_ACCENT_COLOR = 0xFFC78A68.toInt()
        private const val DEFAULT_ACCENT_DARK = 0xFF9E6648.toInt()
    }

    private val systemNativeProvider = object : DefaultMediaNotificationProvider(context) {
        override fun getMediaButtons(
            mediaSession: MediaSession,
            playerCommands: Player.Commands,
            customLayout: ImmutableList<CommandButton>,
            showPauseButton: Boolean
        ): ImmutableList<CommandButton> {
            val base = super.getMediaButtons(mediaSession, playerCommands, customLayout, showPauseButton)
            val builder = ImmutableList.builder<CommandButton>()
            for (btn in base) {
                val customRes = when (btn.playerCommand) {
                    Player.COMMAND_SEEK_TO_PREVIOUS,
                    Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> R.drawable.ic_notif_round_prev
                    Player.COMMAND_PLAY_PAUSE -> if (showPauseButton) {
                        R.drawable.ic_notif_round_pause
                    } else {
                        R.drawable.ic_notif_round_play
                    }
                    Player.COMMAND_SEEK_TO_NEXT,
                    Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM -> R.drawable.ic_notif_round_next
                    else -> 0
                }
                if (customRes != 0) {
                    val slotArray = IntArray(btn.slots.length()) { idx -> btn.slots[idx] }
                    builder.add(
                        CommandButton.Builder(btn.icon)
                            .setPlayerCommand(btn.playerCommand)
                            .setCustomIconResId(customRes)
                            .setDisplayName(btn.displayName)
                            .setEnabled(btn.isEnabled)
                            .setExtras(btn.extras)
                            .setSlots(*slotArray)
                            .build()
                    )
                } else {
                    builder.add(btn)
                }
            }
            return builder.build()
        }
    }.apply {
        setSmallIcon(R.drawable.ic_notif_music)
    }

    private data class CachedArtwork(
        val key: String,
        val largeBitmap: Bitmap,
        val smallBitmap: Bitmap,
        val accentColor: Int,
        val accentDark: Int
    )

    private var cachedArtwork: CachedArtwork? = null

    override fun createNotification(
        mediaSession: MediaSession,
        customLayout: ImmutableList<CommandButton>,
        actionFactory: MediaNotification.ActionFactory,
        onNotificationChangedCallback: MediaNotification.Provider.Callback
    ): MediaNotification {
        return when (PlaybackService.notificationStyle) {
            NotificationStyle.SYSTEM_NATIVE -> systemNativeProvider.createNotification(
                mediaSession,
                customLayout,
                actionFactory,
                onNotificationChangedCallback
            )
            NotificationStyle.CUSTOM_CAPSULE -> createCustomCapsuleNotification(
                mediaSession,
                actionFactory
            )
        }
    }

    private fun createCustomCapsuleNotification(
        mediaSession: MediaSession,
        actionFactory: MediaNotification.ActionFactory
    ): MediaNotification {

        ensureChannel()

        val player = mediaSession.player
        val metadata = player.mediaMetadata
        val snapshot = PlaybackService.latestSnapshot

        val title = snapshot?.title?.takeIf { it.isNotBlank() }
            ?: metadata.title?.toString()?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.brand_wordmark)
        val artist = snapshot?.artist?.takeIf { it.isNotBlank() }
            ?: metadata.artist?.toString()?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.now_playing)
        val isPlaying = player.isPlaying
        val isFavorite = snapshot?.isFavorite ?: false

        val coverPath = snapshot?.coverFilePath ?: metadata.artworkUri?.toString()
        val art = getOrCreateArtwork(coverPath)

        val rawDuration = player.duration
        val snapshotDurationMs = PlaybackService.latestTrackDurationMs
        val durationMs = when {
            rawDuration != C.TIME_UNSET && rawDuration > 0L -> rawDuration
            snapshotDurationMs > 0L -> snapshotDurationMs
            else -> 0L
        }
        val positionMs = player.currentPosition.coerceAtLeast(0L).let { pos ->
            if (durationMs > 0L) pos.coerceIn(0L, durationMs) else pos
        }
        val fraction = if (durationMs > 0L) {
            (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

        val expandedBarBitmap = drawExpandedCapsuleSeekBar(
            positionMs = positionMs,
            durationMs = durationMs,
            fraction = fraction,
            accentColor = art.accentColor,
            accentDark = art.accentDark
        )
        val miniBarBitmap = drawMiniCapsuleProgress(
            fraction = fraction,
            accentColor = art.accentColor,
            accentDark = art.accentDark
        )

        val sessionActivity = mediaSession.sessionActivity
        val prevIntent = actionFactory.createMediaActionPendingIntent(
            mediaSession,
            Player.COMMAND_SEEK_TO_PREVIOUS.toLong()
        )
        val playPauseIntent = actionFactory.createMediaActionPendingIntent(
            mediaSession,
            Player.COMMAND_PLAY_PAUSE.toLong()
        )
        val nextIntent = actionFactory.createMediaActionPendingIntent(
            mediaSession,
            Player.COMMAND_SEEK_TO_NEXT.toLong()
        )
        val favoriteIntent = actionFactory.createCustomAction(
            mediaSession,
            IconCompat.createWithResource(
                context,
                if (isFavorite) R.drawable.ic_notif_heart_filled else R.drawable.ic_notif_heart_outline
            ),
            context.getString(R.string.notif_favorite_action),
            PlaybackService.ACTION_TOGGLE_FAVORITE,
            Bundle.EMPTY
        ).actionIntent
        val closeIntent = actionFactory.createCustomAction(
            mediaSession,
            IconCompat.createWithResource(context, R.drawable.ic_notif_close),
            context.getString(R.string.close_action),
            PlaybackService.ACTION_CLOSE_PLAYER,
            Bundle.EMPTY
        ).actionIntent

        // Expanded RemoteViews (Top card matching user design)
        val expanded = RemoteViews(context.packageName, R.layout.notification_player_expanded).apply {
            setImageViewBitmap(R.id.notif_artwork, art.largeBitmap)
            setTextViewText(R.id.notif_title, title)
            setTextViewText(R.id.notif_artist, artist)
            setImageViewBitmap(R.id.notif_progress_bar, expandedBarBitmap)

            setImageViewResource(
                R.id.notif_btn_favorite,
                if (isFavorite) R.drawable.ic_notif_heart_filled else R.drawable.ic_notif_heart_outline
            )
            setInt(
                R.id.notif_btn_favorite,
                "setColorFilter",
                if (isFavorite) 0xFFFB7185.toInt() else art.accentColor
            )
            setInt(R.id.notif_btn_close, "setColorFilter", 0xFFD4D5DC.toInt())

            setImageViewResource(
                R.id.notif_btn_play,
                if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
            )
            setInt(R.id.notif_btn_prev, "setColorFilter", 0xFFF5F5F7.toInt())
            setInt(R.id.notif_btn_next, "setColorFilter", 0xFFF5F5F7.toInt())

            if (sessionActivity != null) {
                setOnClickPendingIntent(R.id.notif_root, sessionActivity)
                setOnClickPendingIntent(R.id.notif_artwork, sessionActivity)
                setOnClickPendingIntent(R.id.notif_info_area, sessionActivity)
            }
            setOnClickPendingIntent(R.id.notif_btn_favorite, favoriteIntent)
            setOnClickPendingIntent(R.id.notif_btn_close, closeIntent)
            setOnClickPendingIntent(R.id.notif_btn_prev, prevIntent)
            setOnClickPendingIntent(R.id.notif_btn_play, playPauseIntent)
            setOnClickPendingIntent(R.id.notif_btn_next, nextIntent)
        }

        // Collapsed RemoteViews (Bottom compact strip matching user design)
        val collapsed = RemoteViews(context.packageName, R.layout.notification_player_collapsed).apply {
            setImageViewBitmap(R.id.notif_artwork_small, art.smallBitmap)
            setTextViewText(R.id.notif_title_small, title)
            setImageViewBitmap(R.id.notif_progress_mini, miniBarBitmap)

            setImageViewResource(
                R.id.notif_btn_play_small,
                if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
            )
            setInt(R.id.notif_btn_prev_small, "setColorFilter", 0xFFF5F5F7.toInt())
            setInt(R.id.notif_btn_next_small, "setColorFilter", 0xFFF5F5F7.toInt())
            setInt(R.id.notif_btn_close_small, "setColorFilter", 0xFFA4A6B2.toInt())

            if (sessionActivity != null) {
                setOnClickPendingIntent(R.id.notif_collapsed_root, sessionActivity)
                setOnClickPendingIntent(R.id.notif_artwork_small, sessionActivity)
                setOnClickPendingIntent(R.id.notif_info_small, sessionActivity)
            }
            setOnClickPendingIntent(R.id.notif_btn_prev_small, prevIntent)
            setOnClickPendingIntent(R.id.notif_btn_play_small, playPauseIntent)
            setOnClickPendingIntent(R.id.notif_btn_next_small, nextIntent)
            setOnClickPendingIntent(R.id.notif_btn_close_small, closeIntent)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_music)
            .setContentTitle(title)
            .setContentText(artist)
            .setCustomContentView(collapsed)
            .setCustomBigContentView(expanded)
            .setOngoing(isPlaying)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .apply {
                if (sessionActivity != null) {
                    setContentIntent(sessionActivity)
                }
                setDeleteIntent(actionFactory.createNotificationDismissalIntent(mediaSession))
            }
            .build()

        return MediaNotification(
            DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID,
            notification
        )
    }

    override fun handleCustomCommand(
        session: MediaSession,
        action: String,
        extras: Bundle
    ): Boolean {
        return false
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.playback_notification_channel),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    setShowBadge(false)
                    setSound(null, null)
                    enableVibration(false)
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    private fun getOrCreateArtwork(coverPath: String?): CachedArtwork {
        val key = coverPath.orEmpty()
        cachedArtwork?.takeIf { it.key == key }?.let { return it }

        val decoded = decodeSmallBitmap(coverPath, 160)
        val accentColor = decoded?.let { extractAccentColor(it) } ?: DEFAULT_ACCENT_COLOR
        val accentDark = darkenColor(accentColor, 0.78f)

        val largeSize = 136
        val smallSize = 96
        val largeBitmap = if (decoded != null) {
            createRoundedBitmap(decoded, largeSize, 36f)
        } else {
            createFallbackMusicTile(largeSize, 36f, accentColor)
        }
        val smallBitmap = if (decoded != null) {
            createRoundedBitmap(decoded, smallSize, 26f)
        } else {
            createFallbackMusicTile(smallSize, 26f, accentColor)
        }

        val fresh = CachedArtwork(
            key = key,
            largeBitmap = largeBitmap,
            smallBitmap = smallBitmap,
            accentColor = accentColor,
            accentDark = accentDark
        )
        cachedArtwork = fresh
        return fresh
    }

    private fun createRoundedBitmap(source: Bitmap, targetPx: Int, radiusPx: Float): Bitmap {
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

    private fun createFallbackMusicTile(targetPx: Int, radiusPx: Float, bgColor: Int): Bitmap {
        val out = Bitmap.createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
        }
        canvas.drawRoundRect(0f, 0f, targetPx.toFloat(), targetPx.toFloat(), radiusPx, radiusPx, paint)

        val drawable = ContextCompat.getDrawable(context, R.drawable.ic_notif_music)?.mutate()
        if (drawable != null) {
            val iconPad = (targetPx * 0.27f).roundToInt()
            drawable.colorFilter = PorterDuffColorFilter(0xFF1A1412.toInt(), PorterDuff.Mode.SRC_IN)
            drawable.setBounds(iconPad, iconPad, targetPx - iconPad, targetPx - iconPad)
            drawable.draw(canvas)
        }
        return out
    }

    private fun drawExpandedCapsuleSeekBar(
        positionMs: Long,
        durationMs: Long,
        fraction: Float,
        accentColor: Int,
        accentDark: Int
    ): Bitmap {
        val w = 560
        val h = 66
        val wf = w.toFloat()
        val hf = h.toFloat()
        val r = hf / 2f

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        // Outer pill channel
        val channelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF19191E.toInt()
        }
        val channelRect = RectF(0f, 0f, wf, hf)
        canvas.drawRoundRect(channelRect, r, r, channelPaint)

        // Filled rounded pill
        val fillRightX = if (fraction <= 0.002f) {
            0f
        } else {
            (hf + (wf - hf) * fraction).coerceIn(hf, wf)
        }

        if (fillRightX > 1f) {
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, fillRightX, 0f,
                    accentDark, accentColor,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(RectF(0f, 0f, fillRightX, hf), r, r, fillPaint)

            // Playhead vertical white bar inside right nose of the fill
            val barAlpha = ((fraction - 0.01f) / 0.04f).coerceIn(0f, 1f)
            if (barAlpha > 0.02f) {
                val headX = (fillRightX - hf * 0.36f).coerceIn(hf * 0.56f, wf - hf * 0.36f)
                val barW = 5.5f
                val barH = hf * 0.44f
                val barTop = (hf - barH) / 2f
                val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb((240 * barAlpha).roundToInt(), 255, 255, 255)
                }
                canvas.drawRoundRect(
                    RectF(headX - barW / 2f, barTop, headX + barW / 2f, barTop + barH),
                    barW / 2f,
                    barW / 2f,
                    barPaint
                )
            }
        }

        // Subtle outer hairline border
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.8f
            color = 0x2CFFFFFF
        }
        canvas.drawRoundRect(RectF(0.9f, 0.9f, wf - 0.9f, hf - 0.9f), r, r, rimPaint)

        // Timestamps
        val isLive = durationMs <= 0L
        val elapsedStr = if (isLive) "LIVE" else formatMs(positionMs)
        val remainingStr = if (!isLive) {
            "-${formatMs((durationMs - positionMs).coerceAtLeast(0L))}"
        } else {
            "∞"
        }

        val isBrightAccent = isBrightColor(accentColor)
        val textOnFill = if (isBrightAccent) 0xFF18120F.toInt() else 0xFFF5F5F7.toInt()
        val textOnChannel = 0xFF9A9CA6.toInt()

        val textPad = hf * 0.48f
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 22f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            isSubpixelText = true
        }
        val fm = textPaint.fontMetrics
        val baseline = hf / 2f - (fm.ascent + fm.descent) / 2f

        val elapsedCovered = fillRightX >= textPad + textPaint.measureText(elapsedStr) * 0.55f
        textPaint.color = if (elapsedCovered) textOnFill else textOnChannel
        textPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(elapsedStr, textPad, baseline, textPaint)

        val remW = textPaint.measureText(remainingStr)
        val remCovered = fillRightX >= wf - textPad - remW * 0.45f
        textPaint.color = if (remCovered) textOnFill else textOnChannel
        textPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(remainingStr, wf - textPad, baseline, textPaint)

        return out
    }

    private fun drawMiniCapsuleProgress(
        fraction: Float,
        accentColor: Int,
        accentDark: Int
    ): Bitmap {
        val w = 320
        val h = 14
        val wf = w.toFloat()
        val hf = h.toFloat()
        val r = hf / 2f

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF25252B.toInt()
        }
        canvas.drawRoundRect(RectF(0f, 0f, wf, hf), r, r, bgPaint)

        val fillRightX = if (fraction <= 0.002f) {
            0f
        } else {
            (hf + (wf - hf) * fraction).coerceIn(hf, wf)
        }
        if (fillRightX > 1f) {
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, fillRightX, 0f,
                    accentDark, accentColor,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(RectF(0f, 0f, fillRightX, hf), r, r, fillPaint)
        }
        return out
    }

    private fun formatMs(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val mins = totalSec / 60L
        val secs = totalSec % 60L
        return "$mins:${secs.toString().padStart(2, '0')}"
    }

    private fun isBrightColor(color: Int): Boolean {
        val r = Color.red(color) / 255f
        val g = Color.green(color) / 255f
        val b = Color.blue(color) / 255f
        val lum = 0.2126f * r + 0.7152f * g + 0.0722f * b
        return lum > 0.36f
    }

    private fun darkenColor(color: Int, factor: Float): Int {
        val r = (Color.red(color) * factor).roundToInt().coerceIn(0, 255)
        val g = (Color.green(color) * factor).roundToInt().coerceIn(0, 255)
        val b = (Color.blue(color) * factor).roundToInt().coerceIn(0, 255)
        return Color.argb(Color.alpha(color), r, g, b)
    }

    private fun extractAccentColor(bitmap: Bitmap): Int {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return DEFAULT_ACCENT_COLOR
        var bestScore = 0f
        var bestColor = DEFAULT_ACCENT_COLOR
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
        return if (bestScore > 0f) bestColor else DEFAULT_ACCENT_COLOR
    }

    private fun decodeSmallBitmap(coverPath: String?, targetPx: Int): Bitmap? {
        if (coverPath.isNullOrBlank()) return null
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            when {
                coverPath.startsWith("http://") || coverPath.startsWith("https://") -> {
                    val conn = (java.net.URL(coverPath).openConnection() as java.net.HttpURLConnection).apply {
                        connectTimeout = 5_000
                        readTimeout = 5_000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "XXI-Player-Android/2.0")
                    }
                    val bytes = try {
                        if (conn.responseCode !in 200..299) return null
                        conn.inputStream.use { it.readBytes() }
                    } finally {
                        conn.disconnect()
                    }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                    val sample = calculateInSampleSize(opts.outWidth, opts.outHeight, targetPx)
                    val decOpts = BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = Bitmap.Config.RGB_565
                    }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decOpts)
                }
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
