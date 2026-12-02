package com.example.data.repository

import com.example.data.model.LyricSearchResult
import com.example.data.model.LyricWordTiming
import com.example.data.model.SyncedLyricLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.abs
import kotlin.math.pow

@Serializable
private data class LyricsOvhResponse(
    val lyrics: String? = null
)

data class CleanedLyricQuery(
    val title: String,
    val artist: String
)

object LyricsRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val timeRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val wordTimeRegex = Regex("""<(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?>""")
    private val persianCharRegex = Regex("""[\u0600-\u06FF]""")
    private val diacriticsRegex = Regex("""[\u064B-\u065F\u0670\u06D6-\u06ED]""")
    private val bracketJunkRegex = Regex("""[\[(](?:128|192|256|320|kbps|mp3|flac|official|audio|video|lyrics|lyric|remix|rmx|demo|live|acoustic|instrumental|ver\.?|version|tel|telegram|musicdel|hitseda|nex1|radiojavan|download|\d{1,3})[^)\]]*[\])]""", RegexOption.IGNORE_CASE)
    private val telegramHandleRegex = Regex("""@[A-Za-z0-9_]{2,}""")
    private val urlDomainRegex = Regex("""(?:https?://)?(?:www\.)?[A-Za-z0-9_-]+\.(?:ir|com|net|org|me|tv|fm|music)\b""", RegexOption.IGNORE_CASE)
    private val promoWordsRegex = Regex(
        """(?i)(?:سایت\s*مختلف\s*موزیک|دانلود\s*آهنگ(?:\s*جدید)?|موزیک\s*دل|هیت\s*صدا|نکس\s*وان(?:\s*موزیک)?|رادیو\s*جوان|آپ\s*موزیک|به\s*ملودی|تلگرام|کتابخانه\s*شخصی|حافظه\s*گوشی|هنرمند\s*ناشناس|my\s*library|unknown\s*artist|device\s*music|telegram|download|lyrics?|official\s*audio|official\s*video|musicdel|hitseda|nex1music|radiojavan|upmusic|320kbps|128kbps)"""
    )
    private val musicSymbolsRegex = Regex("""[♫♪♬♩★☆•●◆◇▪▫|]+""")
    private val leadingTrackNoRegex = Regex("""^\s*(?:\d{1,3}\s*[.\-_)]\s*)+""")
    private val featSplitRegex = Regex("""(?i)\s+(?:ft\.?|feat\.?|featuring|with)\s+""")

    private val faToEnArtists: List<Pair<String, String>> = listOf(
        "همایون شجریان" to "Homayoun Shajarian",
        "محمدرضا شجریان" to "Mohammadreza Shajarian",
        "شجریان" to "Shajarian",
        "محسن چاوشی" to "Mohsen Chavoshi",
        "محسن چاووشی" to "Mohsen Chavoshi",
        "چاوشی" to "Chavoshi",
        "چاووشی" to "Chavoshi",
        "امیر تتلو" to "Amir Tataloo",
        "تتلو" to "Tataloo",
        "حمید هیراد" to "Hamid Hiraad",
        "هیراد" to "Hiraad",
        "پازل بند" to "Puzzle Band",
        "شادمهر عقیلی" to "Shadmehr Aghili",
        "شادمهر" to "Shadmehr",
        "محسن یگانه" to "Mohsen Yeganeh",
        "محسن ابراهیم زاده" to "Mohsen Ebrahimzadeh",
        "فرزاد فرزین" to "Farzad Farzin",
        "بهنام بانی" to "Behnam Bani",
        "علیرضا طلیسچی" to "Alireza Talischi",
        "احسان خواجه امیری" to "Ehsan Khajeh Amiri",
        "مرتضی پاشایی" to "Morteza Pashaei",
        "ماکان بند" to "Macan Band",
        "هوروش بند" to "Hoorosh Band",
        "ایوان بند" to "Evan Band",
        "معین" to "Moein",
        "هایده" to "Hayedeh",
        "مهستی" to "Mahasti",
        "داریوش" to "Dariush",
        "ابی" to "Ebi",
        "گوگوش" to "Googoosh",
        "سیاوش قمیشی" to "Siavash Ghomeishi",
        "قمیشی" to "Ghomeishi",
        "ستار" to "Sattar",
        "حمیرا" to "Homeyra",
        "یاس" to "Yas",
        "رضا پیشرو" to "Reza Pishro",
        "پیشرو" to "Pishro",
        "هیچکس" to "Hichkas",
        "حصین" to "Ho3ein",
        "شایع" to "Shayea",
        "مهراد هیدن" to "Mehrad Hidden",
        "زدبازی" to "Zedbazi",
        "بهرام" to "Bahram",
        "علی سورنا" to "Ali Sorena",
        "سورنا" to "Sorena",
        "سیروان خسروی" to "Sirvan Khosravi",
        "زانیار خسروی" to "Xaniar Khosravi",
        "سوگند" to "Sogand",
        "آرش" to "Arash",
        "تی ام بکس" to "TM Bax",
        "گرشا رضایی" to "Garsha Rezaei",
        "شهاب مظفری" to "Shahab Mozaffari",
        "راغب" to "Ragheb",
        "آصف آریا" to "Asef Aria",
        "ناصر زینعلی" to "Naser Zeynali",
        "حامیم" to "Haamim",
        "مسعود صادقلو" to "Masoud Sadeghloo",
        "مهدی جهانی" to "Mehdi Jahani",
        "مهدی احمدوند" to "Mehdi Ahmadvand",
        "حجت اشرف زاده" to "Hojat Ashrafzadeh",
        "رضا بهرام" to "Reza Bahram",
        "میثم ابراهیمی" to "Meysam Ebrahimi",
        "علی یاسینی" to "Ali Yasini",
        "سامان جلیلی" to "Saman Jalili",
        "بابک جهانبخش" to "Babak Jahanbakhsh",
        "امیرعباس گلاب" to "Amirabbas Golab",
        "سهراب پاکزاد" to "Sohrab Pakzad",
        "کاوه آفاق" to "Kaveh Afagh",
        "هوشنگ ابتهاج" to "Ebtehaj",
        "ابتهاج" to "Ebtehaj",
        "معین زد" to "Moein Z",
        "سهراب ام جی" to "Sohrab MJ",
        "امیر مقاره" to "Amir Maghare",
        "رهام هادیان" to "Roham Hadian",
        "علیرضا قربانی" to "Alireza Ghorbani",
        "همای" to "Homay"
    )

    fun parseLrcLines(lrcText: String): List<SyncedLyricLine> {
        if (lrcText.isBlank()) return emptyList()
        val parsed = mutableListOf<SyncedLyricLine>()
        for (rawLine in lrcText.lineSequence()) {
            val matches = timeRegex.findAll(rawLine).toList()
            if (matches.isEmpty()) continue
            val rawWithoutLineTags = rawLine.replace(timeRegex, "").trim()
            if (rawWithoutLineTags.isEmpty()) continue

            val wordTimings = parseEnhancedWordTimings(rawWithoutLineTags)
            val cleanText = rawWithoutLineTags.replace(wordTimeRegex, "").replace(Regex("""\s{2,}"""), " ").trim()
            if (cleanText.isEmpty()) continue

            for (m in matches) {
                val timeSec = parseTimestamp(m.groupValues[1], m.groupValues[2], m.groupValues[3]) ?: continue
                parsed.add(
                    SyncedLyricLine(
                        timeSec = timeSec,
                        text = cleanText,
                        wordTimings = wordTimings
                    )
                )
            }
        }
        parsed.sortBy { it.timeSec }
        return parsed
    }

    private fun parseEnhancedWordTimings(lineBody: String): List<LyricWordTiming> {
        val wordMatches = wordTimeRegex.findAll(lineBody).toList()
        if (wordMatches.isEmpty()) return emptyList()

        val result = mutableListOf<LyricWordTiming>()
        for (i in wordMatches.indices) {
            val match = wordMatches[i]
            val t = parseTimestamp(match.groupValues[1], match.groupValues[2], match.groupValues[3]) ?: continue
            val textStart = match.range.last + 1
            val textEnd = if (i + 1 < wordMatches.size) wordMatches[i + 1].range.first else lineBody.length
            val segment = lineBody.substring(textStart, textEnd).trim()
            if (segment.isNotEmpty()) {
                result.add(LyricWordTiming(timeSec = t, text = segment))
            }
        }
        return result
    }

    private fun parseTimestamp(minsStr: String, secsStr: String, fracStr: String): Double? {
        val mins = minsStr.toIntOrNull() ?: return null
        val secs = secsStr.toIntOrNull() ?: return null
        val frac = if (fracStr.isNotEmpty()) {
            (fracStr.toDoubleOrNull() ?: 0.0) / 10.0.pow(fracStr.length)
        } else {
            0.0
        }
        val timeSec = mins * 60.0 + secs + frac
        return if (timeSec.isFinite()) timeSec else null
    }

    fun normalizePersian(text: String): String {
        return text
            .replace('ي', 'ی')
            .replace('ى', 'ی')
            .replace('ئ', 'ی')
            .replace('ك', 'ک')
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ة', 'ه')
            .replace('\u200C', ' ')
            .replace(diacriticsRegex, "")
    }

    private fun stripJunk(raw: String): String {
        var s = normalizePersian(raw)
        s = s.replace(telegramHandleRegex, " ")
            .replace(urlDomainRegex, " ")
            .replace(bracketJunkRegex, " ")
            .replace(musicSymbolsRegex, " ")
            .replace(promoWordsRegex, " ")
            .replace(leadingTrackNoRegex, "")
            .replace('_', ' ')
            .replace(Regex("""\(\s*\)"""), " ")
            .replace(Regex("""\[\s*]"""), " ")
            .replace(Regex("""\s{2,}"""), " ")
            .trim(' ', '-', '–', '—', '·', ':', ';', ',', '|', '/')
        return s
    }

    /**
     * Cleans Telegram / Persian music site tags out of MP3 titles & artists
     * before querying online lyrics providers or pre-filling search inputs.
     */
    fun cleanQueryForDisplay(rawTitle: String, rawArtist: String?): CleanedLyricQuery {
        var title = stripJunk(rawTitle)
        var artist = stripJunk(rawArtist.orEmpty())

        // Handle bilingual pipe separators like "ابتهاج ، شجریان و چاووشی | Ebtehaj x Shajarian"
        if (title.contains('|')) {
            val parts = title.split('|').map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.isNotEmpty()) title = parts.first()
        }

        // If artist is empty after stripping junk, try splitting "Artist - Title" from rawTitle
        if (artist.isBlank() && title.contains(" - ")) {
            val parts = title.split(" - ", limit = 2).map { it.trim() }
            if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                artist = parts[0]
                title = parts[1]
            }
        }

        // Clean featured artist suffixes for tighter primary search
        val featParts = artist.split(featSplitRegex, limit = 2)
        if (featParts.size == 2 && featParts[0].isNotBlank()) {
            artist = featParts[0].trim()
        }
        val titleFeatParts = title.split(featSplitRegex, limit = 2)
        if (titleFeatParts.size == 2 && titleFeatParts[0].isNotBlank()) {
            title = titleFeatParts[0].trim()
        }

        return CleanedLyricQuery(
            title = title.ifBlank { rawTitle.trim() },
            artist = artist
        )
    }

    suspend fun searchOnlineLyrics(
        queryTitle: String,
        queryArtist: String?,
        trackDurationSec: Double? = null
    ): List<LyricSearchResult> = withContext(Dispatchers.IO) {
        val cleaned = cleanQueryForDisplay(queryTitle, queryArtist)
        val cleanTitle = cleaned.title.trim()
        val cleanArtist = cleaned.artist.trim()
        if (cleanTitle.isEmpty()) return@withContext emptyList()

        // Generate Persian <-> English/Finglish candidate variations for Persian tracks
        val titleVariants = buildTitleVariants(cleanTitle)
        val artistVariants = buildArtistVariants(cleanArtist)

        val candidateCalls = linkedSetOf<String>()

        // 1) Exact match endpoint when both title & artist + duration are available
        if (cleanArtist.isNotEmpty() && trackDurationSec != null && trackDurationSec > 10.0) {
            val dur = trackDurationSec.toInt()
            candidateCalls.add(
                "get|https://lrclib.net/api/get?track_name=${encode(cleanTitle)}&artist_name=${encode(cleanArtist)}&duration=$dur"
            )
        }

        // 2) Structured LRCLIB searches across top cleaned + bilingual variants
        for (t in titleVariants.take(2)) {
            for (a in artistVariants.take(2)) {
                if (a.isNotEmpty()) {
                    candidateCalls.add(
                        "search|https://lrclib.net/api/search?track_name=${encode(t)}&artist_name=${encode(a)}"
                    )
                    candidateCalls.add(
                        "search|https://lrclib.net/api/search?q=${encode("$t $a")}"
                    )
                }
            }
            candidateCalls.add("search|https://lrclib.net/api/search?q=${encode(t)}")
        }

        // 3) Run Stage 1 LRCLIB calls in parallel
        var anyNetworkSuccess = false
        val collected = mutableListOf<LyricSearchResult>()

        coroutineScope {
            val jobs = candidateCalls.take(8).map { spec ->
                async {
                    val splitIdx = spec.indexOf('|')
                    val kind = spec.substring(0, splitIdx)
                    val url = spec.substring(splitIdx + 1)
                    runCatching {
                        if (kind == "get") {
                            fetchLrclibSingle(url)?.let { listOf(it) } ?: emptyList()
                        } else {
                            fetchLrclibList(url)
                        }
                    }
                }
            }
            for (res in jobs.awaitAll()) {
                if (res.isSuccess) {
                    anyNetworkSuccess = true
                    collected.addAll(res.getOrDefault(emptyList()))
                }
            }
        }

        // 4) If LRCLIB found nothing or lacks strong matches, also query Lyrics.ovh fallback
        if (collected.isEmpty() && artistVariants.any { it.isNotEmpty() }) {
            coroutineScope {
                val ovhJobs = mutableListOf<kotlinx.coroutines.Deferred<Result<LyricSearchResult?>>>()
                for (a in artistVariants.filter { it.isNotEmpty() }.take(2)) {
                    for (t in titleVariants.take(2)) {
                        ovhJobs.add(async { runCatching { fetchLyricsOvh(a, t) } })
                    }
                }
                for (res in ovhJobs.awaitAll()) {
                    if (res.isSuccess) {
                        anyNetworkSuccess = true
                        res.getOrNull()?.let { collected.add(it) }
                    }
                }
            }
        }

        if (collected.isEmpty() && !anyNetworkSuccess) {
            throw IllegalStateException("خطا در اتصال به سرویس آنلاین متن آهنگ.")
        }

        rankAndDedupeResults(
            items = collected,
            targetTitle = cleanTitle,
            targetArtist = cleanArtist,
            targetDurationSec = trackDurationSec
        )
    }

    private fun buildTitleVariants(title: String): List<String> {
        val out = linkedSetOf<String>()
        out.add(title)
        val noParens = title.replace(Regex("""\([^)]*\)|\[[^\]]*]"""), " ").replace(Regex("""\s{2,}"""), " ").trim()
        if (noParens.isNotEmpty()) out.add(noParens)

        // If title contains mixed scripts like "دلبر | Delbar" or "یه‌شویی؛", also include cleaned variants
        val strippedPunct = noParens.replace(Regex("""[؛،؟!.,'"]"""), " ").replace(Regex("""\s{2,}"""), " ").trim()
        if (strippedPunct.isNotEmpty()) out.add(strippedPunct)

        // If Persian script, add Finglish phonetic transliteration for LRCLIB international entries
        if (persianCharRegex.containsMatchIn(strippedPunct)) {
            val finglish = persianToFinglish(strippedPunct)
            if (finglish.length >= 2) out.add(finglish)
        }
        return out.toList()
    }

    private fun buildArtistVariants(artist: String): List<String> {
        if (artist.isBlank()) return listOf("")
        val out = linkedSetOf<String>()
        out.add(artist)

        val normArtist = normalizePersian(artist).lowercase()
        for ((fa, en) in faToEnArtists) {
            val normFa = normalizePersian(fa).lowercase()
            if (normArtist.contains(normFa)) {
                out.add(en)
            } else if (normArtist.contains(en.lowercase())) {
                out.add(fa)
            }
        }

        if (persianCharRegex.containsMatchIn(artist)) {
            val finglish = persianToFinglish(artist)
            if (finglish.length >= 2) out.add(finglish)
        }
        return out.toList()
    }

    private fun persianToFinglish(input: String): String {
        val norm = normalizePersian(input)
        val sb = StringBuilder()
        var prevSpace = true
        for (i in norm.indices) {
            val ch = norm[i]
            val token = when (ch) {
                'ا' -> if (prevSpace) "a" else "a"
                'ب' -> "b"
                'پ' -> "p"
                'ت', 'ط' -> "t"
                'ث', 'س', 'ص' -> "s"
                'ج' -> "j"
                'چ' -> "ch"
                'ح', 'ه' -> "h"
                'خ' -> "kh"
                'د' -> "d"
                'ذ', 'ز', 'ض', 'ظ' -> "z"
                'ر' -> "r"
                'ژ' -> "zh"
                'ش' -> "sh"
                'ع' -> if (prevSpace) "a" else ""
                'غ', 'ق' -> "gh"
                'ف' -> "f"
                'ک' -> "k"
                'گ' -> "g"
                'ل' -> "l"
                'م' -> "m"
                'ن' -> "n"
                'و' -> "o"
                'ی' -> if (i == norm.lastIndex || norm.getOrNull(i + 1) == ' ') "i" else "y"
                else -> if (ch.isLetterOrDigit() || ch == ' ') ch.toString() else " "
            }
            sb.append(token)
            prevSpace = (ch == ' ')
        }
        return sb.toString().replace(Regex("""\s{2,}"""), " ").trim()
    }

    private fun rankAndDedupeResults(
        items: List<LyricSearchResult>,
        targetTitle: String,
        targetArtist: String,
        targetDurationSec: Double?
    ): List<LyricSearchResult> {
        val valid = items.filter { !it.syncedLyrics.isNullOrBlank() || !it.plainLyrics.isNullOrBlank() }
        if (valid.isEmpty()) return emptyList()

        val titleTokens = tokenize(targetTitle)
        val artistTokens = tokenize(targetArtist)

        val scored = valid.map { item ->
            var score = 0.0
            if (!item.syncedLyrics.isNullOrBlank()) score += 40.0
            else score += 15.0

            val itemTitleTokens = tokenize(item.trackName)
            val itemArtistTokens = tokenize(item.artistName)

            val titleOverlap = titleTokens.count { t ->
                itemTitleTokens.any { it.contains(t) || t.contains(it) }
            }
            if (titleTokens.isNotEmpty()) {
                score += (titleOverlap.toDouble() / titleTokens.size) * 35.0
            }

            if (artistTokens.isNotEmpty()) {
                val artistOverlap = artistTokens.count { a ->
                    itemArtistTokens.any { it.contains(a) || a.contains(it) }
                }
                score += (artistOverlap.toDouble() / artistTokens.size) * 25.0
            }

            if (targetDurationSec != null && targetDurationSec > 10.0 && item.duration != null && item.duration > 10.0) {
                val diff = abs(targetDurationSec - item.duration)
                score += when {
                    diff <= 3.0 -> 30.0
                    diff <= 8.0 -> 18.0
                    diff <= 15.0 -> 6.0
                    diff > 45.0 -> -15.0
                    else -> 0.0
                }
            }
            item to score
        }.sortedByDescending { it.second }

        val deduped = mutableListOf<LyricSearchResult>()
        val seenKeys = HashSet<String>()
        for ((item, _) in scored) {
            val hasSynced = !item.syncedLyrics.isNullOrBlank()
            val key = "${normalizePersian(item.trackName).lowercase().trim()}|${normalizePersian(item.artistName).lowercase().trim()}|$hasSynced"
            if (seenKeys.add(key)) {
                deduped.add(item)
            }
        }
        return deduped
    }

    private fun tokenize(text: String): List<String> {
        return normalizePersian(text)
            .lowercase()
            .split(Regex("""[\s\-_.,|()\[\]/]+"""))
            .map { it.trim() }
            .filter { it.length >= 2 }
    }

    private fun fetchLrclibList(urlStr: String): List<LyricSearchResult> {
        val body = httpGet(urlStr) ?: return emptyList()
        return json.decodeFromString<List<LyricSearchResult>>(body)
            .filter { !it.syncedLyrics.isNullOrBlank() || !it.plainLyrics.isNullOrBlank() }
    }

    private fun fetchLrclibSingle(urlStr: String): LyricSearchResult? {
        val body = httpGet(urlStr, allow404Null = true) ?: return null
        val item = json.decodeFromString<LyricSearchResult>(body)
        return item.takeIf { !it.syncedLyrics.isNullOrBlank() || !it.plainLyrics.isNullOrBlank() }
    }

    private fun fetchLyricsOvh(artist: String, title: String): LyricSearchResult? {
        val encodedArtist = URLEncoder.encode(artist, "UTF-8").replace("+", "%20")
        val encodedTitle = URLEncoder.encode(title, "UTF-8").replace("+", "%20")
        val url = "https://api.lyrics.ovh/v1/$encodedArtist/$encodedTitle"
        val body = httpGet(url, allow404Null = true, timeoutMs = 7_500) ?: return null
        val parsed = json.decodeFromString<LyricsOvhResponse>(body)
        val cleanLyrics = parsed.lyrics?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return LyricSearchResult(
            id = -(artist.hashCode().toLong() shl 32 xor title.hashCode().toLong()).let { abs(it) + 1 },
            trackName = title,
            artistName = artist,
            albumName = "Lyrics.ovh",
            duration = null,
            plainLyrics = cleanLyrics,
            syncedLyrics = null
        )
    }

    private fun httpGet(
        urlStr: String,
        allow404Null: Boolean = false,
        timeoutMs: Int = 9_000
    ): String? {
        val url = URL(urlStr)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "XXI-Player-Android/1.0")
        }

        return try {
            val code = conn.responseCode
            if (allow404Null && code == 404) {
                return null
            }
            if (code !in 200..299) {
                throw IllegalStateException("پاسخی از سرویس آنلاین متن آهنگ دریافت نشد.")
            }
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")
}
