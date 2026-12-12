package com.example.data.repository

import android.content.Context
import android.media.MediaMetadataRetriever
import com.example.data.local.TrackDao
import com.example.data.model.OnlineTrack
import com.example.data.model.RadioStation
import com.example.data.model.TrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.abs

@Serializable
private data class AudiusHostDirectory(
    val data: List<String> = emptyList()
)

@Serializable
private data class AudiusTrackListResponse(
    val data: List<AudiusTrackDto> = emptyList()
)

@Serializable
private data class AudiusTrackDto(
    val id: String = "",
    val title: String? = null,
    val genre: String? = null,
    val duration: Int? = null,
    @SerialName("play_count") val playCount: Long? = null,
    val artwork: AudiusArtworkDto? = null,
    val user: AudiusUserDto? = null
)

@Serializable
private data class AudiusArtworkDto(
    @SerialName("150x150") val x150: String? = null,
    @SerialName("480x480") val x480: String? = null,
    @SerialName("1000x1000") val x1000: String? = null
)

@Serializable
private data class AudiusUserDto(
    val name: String? = null,
    val handle: String? = null
)

@Serializable
private data class RadioBrowserStationDto(
    @SerialName("stationuuid") val stationUuid: String = "",
    val name: String = "",
    val country: String = "",
    val tags: String = "",
    val codec: String = "",
    val bitrate: Int = 0,
    val url: String = "",
    @SerialName("url_resolved") val urlResolved: String = "",
    val favicon: String = "",
    val votes: Int = 0,
    @SerialName("lastcheckok") val lastCheckOk: Int = 1
)

class OnlineMusicRepository(
    private val context: Context,
    private val trackDao: TrackDao
) {
    private val downloadsDir = File(context.filesDir, "tracks").apply { mkdirs() }
    private val coversDir = File(context.filesDir, "covers").apply { mkdirs() }
    private val paletteHues = listOf(198, 218, 238, 258, 280, 174)

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Volatile
    private var cachedDiscoveryHosts: List<String> = emptyList()

    private val radioMirrors = listOf(
        "https://de1.api.radio-browser.info",
        "https://de2.api.radio-browser.info",
        "https://at1.api.radio-browser.info",
        "https://fi1.api.radio-browser.info"
    )

    suspend fun fetchTrendingTracks(genre: String? = null): List<OnlineTrack> = withContext(Dispatchers.IO) {
        val hosts = resolveAudiusHosts()
        val genreParam = genre?.trim()?.takeIf { it.isNotEmpty() && !it.equals("All", ignoreCase = true) }
            ?.let { "&genre=${encode(it)}" } ?: ""
        var lastError: Throwable? = null
        for (host in hosts.take(4)) {
            val result = runCatching {
                val url = "$host/v1/tracks/trending?app_name=XXIPlayer&limit=30$genreParam"
                val raw = httpGet(url)
                val parsed = json.decodeFromString<AudiusTrackListResponse>(raw)
                mapAudiusTracks(host, parsed.data)
            }
            if (result.isSuccess) {
                val tracks = result.getOrDefault(emptyList())
                if (tracks.isNotEmpty()) return@withContext tracks
            } else {
                lastError = result.exceptionOrNull()
            }
        }
        throw lastError ?: IllegalStateException("Audius discovery unavailable")
    }

    suspend fun searchTracks(query: String): List<OnlineTrack> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isEmpty()) return@withContext fetchTrendingTracks()
        val hosts = resolveAudiusHosts()
        var lastError: Throwable? = null
        for (host in hosts.take(4)) {
            val result = runCatching {
                val url = "$host/v1/tracks/search?query=${encode(clean)}&app_name=XXIPlayer&limit=30"
                val raw = httpGet(url)
                val parsed = json.decodeFromString<AudiusTrackListResponse>(raw)
                mapAudiusTracks(host, parsed.data)
            }
            if (result.isSuccess) {
                return@withContext result.getOrDefault(emptyList())
            } else {
                lastError = result.exceptionOrNull()
            }
        }
        throw lastError ?: IllegalStateException("Audius search unavailable")
    }

    suspend fun fetchRadioStations(
        query: String = "",
        categoryFilter: String = "persian"
    ): List<RadioStation> = withContext(Dispatchers.IO) {
        val q = query.trim()
        val params = buildString {
            append("hidebroken=true&order=clickcount&reverse=true&limit=35")
            if (q.isNotEmpty()) {
                append("&name=${encode(q)}")
            } else {
                when (categoryFilter.lowercase()) {
                    "persian", "iran" -> append("&country=Iran")
                    "lofi", "chill" -> append("&tag=lofi")
                    "pop" -> append("&tag=pop")
                    "jazz" -> append("&tag=jazz")
                    "rock" -> append("&tag=rock")
                    "classical" -> append("&tag=classical")
                    else -> Unit
                }
            }
        }

        var lastError: Throwable? = null
        for (mirror in radioMirrors) {
            val res = runCatching {
                val raw = httpGet("$mirror/json/stations/search?$params", timeoutMs = 8_500)
                val dtos = json.decodeFromString<List<RadioBrowserStationDto>>(raw)
                val filtered = dtos.filter { dto ->
                    dto.lastCheckOk == 1 && (dto.urlResolved.isNotBlank() || dto.url.isNotBlank())
                }.ifEmpty {
                    dtos.filter { it.urlResolved.isNotBlank() || it.url.isNotBlank() }
                }
                val mapped = filtered.mapNotNull { dto ->
                    val stream = dto.urlResolved.ifBlank { dto.url }.trim()
                    if (!stream.startsWith("http://") && !stream.startsWith("https://")) return@mapNotNull null
                    val name = dto.name.trim().ifBlank { "Live Radio" }
                    val favicon = dto.favicon.trim().takeIf {
                        it.startsWith("http://") || it.startsWith("https://")
                    }
                    RadioStation(
                        stationUuid = dto.stationUuid.ifBlank { stream.hashCode().toString() },
                        name = name,
                        country = dto.country.trim(),
                        tags = dto.tags.trim(),
                        codec = dto.codec.trim(),
                        bitrate = dto.bitrate.coerceAtLeast(0),
                        streamUrl = stream,
                        faviconUrl = favicon,
                        votes = dto.votes,
                        accentHue = hashHue("$name-${dto.country}")
                    )
                }.distinctBy { it.streamUrl }

                // If "Iran" country returned sparse results on mirror, supplement with Persian tag search
                if (mapped.size < 6 && q.isEmpty() && categoryFilter.equals("persian", ignoreCase = true)) {
                    val tagRaw = httpGet(
                        "$mirror/json/stations/search?hidebroken=true&tag=persian&order=clickcount&reverse=true&limit=25",
                        timeoutMs = 7_000
                    )
                    val tagDtos = json.decodeFromString<List<RadioBrowserStationDto>>(tagRaw)
                    val extra = tagDtos.mapNotNull { dto ->
                        val stream = dto.urlResolved.ifBlank { dto.url }.trim()
                        if (!stream.startsWith("http://") && !stream.startsWith("https://")) return@mapNotNull null
                        val name = dto.name.trim().ifBlank { "Persian Radio" }
                        val favicon = dto.favicon.trim().takeIf {
                            it.startsWith("http://") || it.startsWith("https://")
                        }
                        RadioStation(
                            stationUuid = dto.stationUuid.ifBlank { stream.hashCode().toString() },
                            name = name,
                            country = dto.country.trim().ifBlank { "Iran" },
                            tags = dto.tags.trim(),
                            codec = dto.codec.trim(),
                            bitrate = dto.bitrate.coerceAtLeast(0),
                            streamUrl = stream,
                            faviconUrl = favicon,
                            votes = dto.votes,
                            accentHue = hashHue("$name-persian")
                        )
                    }
                    (mapped + extra).distinctBy { it.streamUrl }
                } else {
                    mapped
                }
            }
            if (res.isSuccess) {
                return@withContext res.getOrDefault(emptyList())
            } else {
                lastError = res.exceptionOrNull()
            }
        }
        throw lastError ?: IllegalStateException("Radio directory unavailable")
    }

    suspend fun downloadTrackToOfflineLibrary(
        track: OnlineTrack,
        isFa: Boolean
    ): TrackEntity = withContext(Dispatchers.IO) {
        val localId = "dl_audius_${track.audiusId}"
        val existing = trackDao.getTrackById(localId)
        if (existing != null && File(existing.audioFilePath).exists()) {
            return@withContext existing
        }

        val audioFile = File(downloadsDir, "$localId.mp3")
        downloadBinaryWithRedirects(track.streamUrl, audioFile)
        if (!audioFile.exists() || audioFile.length() < 4096L) {
            runCatching { audioFile.delete() }
            throw IllegalStateException("Downloaded audio file was empty")
        }

        var coverLocalPath: String? = null
        val remoteCover = track.artworkUrl
        if (!remoteCover.isNullOrBlank()) {
            val coverFile = File(coversDir, "$localId.jpg")
            runCatching {
                downloadBinaryWithRedirects(remoteCover, coverFile)
                if (coverFile.exists() && coverFile.length() > 128L) {
                    coverLocalPath = coverFile.absolutePath
                } else {
                    coverFile.delete()
                }
            }
        }

        var actualDurationSec = track.durationSec
        if (actualDurationSec <= 1.0) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(audioFile.absolutePath)
                val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                if (ms > 0L) actualDurationSec = ms / 1000.0
            } catch (_: Throwable) {
            } finally {
                runCatching { retriever.release() }
            }
        }

        val safeTitle = track.title.replace(Regex("[\\\\/:*?\"<>|]"), "_").take(48).ifBlank { localId }
        val entity = TrackEntity(
            id = localId,
            title = track.title,
            artist = track.artist,
            album = track.genre.ifBlank { if (isFa) "دانلود آنلاین" else "Online Downloads" },
            durationSec = actualDurationSec.coerceAtLeast(1.0),
            fileName = "$safeTitle.mp3",
            mimeType = "audio/mpeg",
            sizeBytes = audioFile.length(),
            addedAt = System.currentTimeMillis(),
            audioFilePath = audioFile.absolutePath,
            coverFilePath = coverLocalPath,
            accentHue = track.accentHue,
            isDemo = false
        )
        trackDao.insertTracks(listOf(entity))
        entity
    }

    private fun resolveAudiusHosts(): List<String> {
        val existing = cachedDiscoveryHosts
        if (existing.isNotEmpty()) return existing
        val fetched = runCatching {
            val body = httpGet("https://api.audius.co", timeoutMs = 8_000)
            val parsed = json.decodeFromString<AudiusHostDirectory>(body)
            parsed.data
                .map { it.trim().trimEnd('/') }
                .filter { it.startsWith("https://") }
                .shuffled()
        }.getOrDefault(emptyList())

        val finalHosts = if (fetched.isNotEmpty()) {
            fetched
        } else {
            listOf(
                "https://discoveryprovider.audius.co",
                "https://discoveryprovider2.audius.co",
                "https://discoveryprovider3.audius.co"
            )
        }
        cachedDiscoveryHosts = finalHosts
        return finalHosts
    }

    private fun mapAudiusTracks(host: String, items: List<AudiusTrackDto>): List<OnlineTrack> {
        val cleanHost = host.trimEnd('/')
        return items.mapNotNull { dto ->
            val id = dto.id.trim()
            val title = dto.title?.trim().orEmpty()
            if (id.isEmpty() || title.isEmpty()) return@mapNotNull null
            val artist = dto.user?.name?.trim()?.takeIf { it.isNotEmpty() }
                ?: dto.user?.handle?.trim()?.takeIf { it.isNotEmpty() }
                ?: "Audius Artist"
            val art = dto.artwork?.x480
                ?: dto.artwork?.x1000
                ?: dto.artwork?.x150
            val stream = "$cleanHost/v1/tracks/$id/stream?app_name=XXIPlayer"
            OnlineTrack(
                audiusId = id,
                title = title,
                artist = artist,
                genre = dto.genre?.trim().orEmpty(),
                durationSec = (dto.duration ?: 0).toDouble().coerceAtLeast(1.0),
                artworkUrl = art,
                streamUrl = stream,
                playCount = dto.playCount ?: 0L,
                accentHue = hashHue("$title-$artist")
            )
        }
    }

    private fun downloadBinaryWithRedirects(urlStr: String, targetFile: File) {
        var currentUrl = urlStr
        var redirects = 0
        while (redirects <= 5) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 25_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "XXI-Player-Android/2.0")
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")?.trim()
                    if (location.isNullOrBlank()) {
                        throw IllegalStateException("Redirect location missing")
                    }
                    currentUrl = URL(URL(currentUrl), location).toString()
                    redirects++
                    continue
                }
                if (code !in 200..299) {
                    throw IllegalStateException("HTTP $code while downloading")
                }
                val tempFile = File(targetFile.parentFile, "${targetFile.name}.part")
                conn.inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            output.write(buf, 0, n)
                        }
                        output.flush()
                    }
                }
                if (targetFile.exists()) targetFile.delete()
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }
                return
            } finally {
                conn.disconnect()
            }
        }
        throw IllegalStateException("Too many redirects")
    }

    private fun httpGet(urlStr: String, timeoutMs: Int = 9_500): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "XXI-Player-Android/2.0")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun hashHue(seed: String): Int {
        var hash = 0
        for (ch in seed) {
            hash = (hash * 31 + ch.code) % 360
        }
        return paletteHues[abs(hash) % paletteHues.size]
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")
}
