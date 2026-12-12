package com.example.audio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.ListeningExecutorService
import com.google.common.util.concurrent.MoreExecutors
import java.io.File
import java.util.concurrent.Callable
import java.util.concurrent.Executors

@OptIn(UnstableApi::class)
class XxiMediaBitmapLoader(
    private val context: Context
) : BitmapLoader {

    private val executor: ListeningExecutorService = MoreExecutors.listeningDecorator(
        Executors.newSingleThreadExecutor()
    )

    override fun supportsMimeType(mimeType: String): Boolean {
        return mimeType.startsWith("image/", ignoreCase = true)
    }

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> {
        return executor.submit(Callable {
            decodeBytesSampled(data, 768)
                ?: throw IllegalArgumentException("Failed to decode artwork bytes")
        })
    }

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> {
        return executor.submit(Callable {
            loadUriSampled(uri, 768)
                ?: throw IllegalArgumentException("Failed to load artwork uri: $uri")
        })
    }

    override fun loadBitmapFromMetadata(metadata: MediaMetadata): ListenableFuture<Bitmap>? {
        val data = metadata.artworkData
        if (data != null) return decodeBitmap(data)
        val uri = metadata.artworkUri
        if (uri != null) return loadBitmap(uri)
        return null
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
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            when {
                str.startsWith("http://") || str.startsWith("https://") -> {
                    val conn = (java.net.URL(str).openConnection() as java.net.HttpURLConnection).apply {
                        connectTimeout = 6_000
                        readTimeout = 6_000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "XXI-Player-Android/2.0")
                    }
                    val bytes = try {
                        if (conn.responseCode !in 200..299) return null
                        conn.inputStream.use { it.readBytes() }
                    } finally {
                        conn.disconnect()
                    }
                    decodeBytesSampled(bytes, reqPx)
                }
                str.startsWith("content://") || str.startsWith("file://") -> {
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
                    val file = File(str)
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
