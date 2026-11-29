package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.audio.PlaybackService
import com.example.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

class ToMusicWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_WIDGET_PLAY_PAUSE = "com.example.widget.PLAY_PAUSE"
        const val ACTION_WIDGET_NEXT = "com.example.widget.NEXT"
        const val ACTION_WIDGET_PREV = "com.example.widget.PREV"
        const val ACTION_WIDGET_FAVORITE = "com.example.widget.FAVORITE"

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

            val decodedArt = decodeSmallBitmap(context, coverFilePath, 160)
            for (appWidgetId in ids) {
                val views = buildRemoteViews(
                    context = context,
                    title = title,
                    artist = artist,
                    artBitmap = decodedArt,
                    isPlaying = isPlaying,
                    isFavorite = isFavorite
                )
                manager.updateAppWidget(appWidgetId, views)
            }
        }

        private fun buildRemoteViews(
            context: Context,
            title: String?,
            artist: String?,
            artBitmap: Bitmap?,
            isPlaying: Boolean,
            isFavorite: Boolean
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_to_music)

            views.setTextViewText(
                R.id.widget_title,
                title?.takeIf { it.isNotBlank() } ?: context.getString(R.string.brand_wordmark)
            )
            views.setTextViewText(
                R.id.widget_artist,
                artist?.takeIf { it.isNotBlank() } ?: context.getString(R.string.now_playing)
            )

            if (artBitmap != null) {
                views.setImageViewBitmap(R.id.widget_artwork, artBitmap)
                views.setViewPadding(R.id.widget_artwork, 0, 0, 0, 0)
            } else {
                val padPx = (16 * context.resources.displayMetrics.density).toInt()
                views.setImageViewResource(R.id.widget_artwork, R.drawable.ic_notif_music)
                views.setViewPadding(R.id.widget_artwork, padPx, padPx, padPx, padPx)
            }

            views.setImageViewResource(
                R.id.widget_btn_play,
                if (isPlaying) R.drawable.ic_notif_pause else R.drawable.ic_notif_play
            )
            views.setImageViewResource(
                R.id.widget_btn_favorite,
                if (isFavorite) R.drawable.ic_notif_heart_filled else R.drawable.ic_notif_heart_outline
            )
            views.setInt(
                R.id.widget_btn_favorite,
                "setColorFilter",
                if (isFavorite) 0xFFFB7185.toInt() else 0xB8FFFFFF.toInt()
            )
            views.setViewVisibility(
                R.id.widget_btn_favorite,
                if (title.isNullOrBlank()) View.INVISIBLE else View.VISIBLE
            )

            // Open app when tapping root or track info/artwork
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

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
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
