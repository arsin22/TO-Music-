package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.AudioSpectrumHolder
import com.example.data.model.LyricSearchResult
import com.example.data.model.SyncedLyricLine
import com.example.data.model.TrackEntity
import com.example.data.model.formatDuration
import com.example.data.repository.LyricsRepository
import com.example.ui.PlaybackProgress
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.LocalStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round
import kotlin.math.roundToInt

private val rtlRegex = Regex("""[\u0600-\u06FF]""")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsModal(
    track: TrackEntity,
    progressFlow: StateFlow<PlaybackProgress>,
    isPlaying: Boolean,
    playbackRate: Float,
    isOnline: Boolean = true,
    onTogglePlay: () -> Unit,
    onSeek: (Double) -> Unit,
    onSaveLyrics: (trackId: String, plainLyrics: String?, syncedLyrics: String?) -> Unit,
    onClose: () -> Unit
) {
    val progress by progressFlow.collectAsStateWithLifecycle()
    val currentTimeSec = progress.currentTimeSec
    val durationSec = progress.durationSec
    val colors = LocalAppColors.current
    val s = LocalStrings.current
    val haptics = LocalAppHaptics.current
    val reduceMotion = LocalReduceMotion.current
    val scope = rememberCoroutineScope()
    val cleanedQuery = remember(track.id, track.title, track.artist) {
        LyricsRepository.cleanQueryForDisplay(track.title, track.artist)
    }

    var queryTitle by remember(track.id) { mutableStateOf(cleanedQuery.title) }
    var queryArtist by remember(track.id) { mutableStateOf(cleanedQuery.artist) }
    var results by remember(track.id) { mutableStateOf<List<LyricSearchResult>>(emptyList()) }
    var isSearching by remember(track.id) { mutableStateOf(false) }
    var searchError by remember(track.id) { mutableStateOf<String?>(null) }
    var isEditingManual by remember(track.id) { mutableStateOf(false) }
    var showSearchBar by remember(track.id) {
        mutableStateOf(track.syncedLyrics.isNullOrBlank() && track.plainLyrics.isNullOrBlank())
    }
    var manualText by remember(track.id, track.syncedLyrics, track.plainLyrics) {
        mutableStateOf(track.syncedLyrics ?: track.plainLyrics ?: "")
    }
    var savedNotice by remember(track.id) { mutableStateOf(false) }
    var syncOffsetSec by remember(track.id) { mutableDoubleStateOf(0.0) }
    var offlineNoticeVisible by remember { mutableStateOf(false) }
    var offlineNoticeNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(offlineNoticeNonce) {
        if (offlineNoticeNonce > 0) {
            offlineNoticeVisible = true
            delay(2800L)
            offlineNoticeVisible = false
        }
    }

    LaunchedEffect(isOnline) {
        if (isOnline) {
            offlineNoticeVisible = false
        }
    }

    // 60fps time interpolation anchored to ExoPlayer position + live vocal-band energy (300Hz-3.4kHz)
    var anchorAudioSec by remember(track.id) { mutableDoubleStateOf(currentTimeSec) }
    var anchorSystemNanos by remember(track.id) { mutableLongStateOf(System.nanoTime()) }
    var smoothTimeSec by remember(track.id) { mutableDoubleStateOf(currentTimeSec) }
    var vocalEnergy by remember(track.id) { mutableFloatStateOf(0f) }

    val syncedLines = remember(track.syncedLyrics) {
        track.syncedLyrics?.let { LyricsRepository.parseLrcLines(it) }.orEmpty()
    }

    LaunchedEffect(track.id, currentTimeSec) {
        anchorAudioSec = currentTimeSec
        anchorSystemNanos = System.nanoTime()
        if (!isPlaying) {
            smoothTimeSec = currentTimeSec
        }
    }

    LaunchedEffect(track.id, isPlaying, playbackRate) {
        if (!isPlaying) {
            smoothTimeSec = anchorAudioSec
            vocalEnergy = 0f
            return@LaunchedEffect
        }
        var lastVocalSampleNanos = 0L
        while (true) {
            withFrameNanos { nowNanos ->
                val elapsedAnchorSec = ((nowNanos - anchorSystemNanos) / 1_000_000_000.0)
                    .coerceIn(0.0, 0.45)
                smoothTimeSec = anchorAudioSec + elapsedAnchorSec * playbackRate

                if (nowNanos - lastVocalSampleNanos >= 32_000_000L) {
                    lastVocalSampleNanos = nowNanos
                    val rawVocal = AudioSpectrumHolder.readVocalEnergy()
                    vocalEnergy = if (rawVocal >= vocalEnergy) {
                        vocalEnergy * 0.35f + rawVocal * 0.65f
                    } else {
                        vocalEnergy * 0.78f + rawVocal * 0.22f
                    }
                }
            }
        }
    }

    val effectiveTime = max(0.0, smoothTimeSec + syncOffsetSec)
    val activeLineIndex = remember(syncedLines, effectiveTime) {
        if (syncedLines.isEmpty()) -1
        else {
            var idx = -1
            for (i in syncedLines.indices) {
                if (syncedLines[i].timeSec <= effectiveTime + 0.04) {
                    idx = i
                } else {
                    break
                }
            }
            idx
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(activeLineIndex) {
        if (activeLineIndex >= 0 && syncedLines.isNotEmpty() && !isEditingManual) {
            val layoutInfo = listState.layoutInfo
            val viewportHeight = layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset
            val targetOffset = if (viewportHeight > 0) -(viewportHeight / 3) else -220
            listState.animateScrollToItem(
                index = activeLineIndex,
                scrollOffset = targetOffset
            )
        }
    }

    fun triggerSearch() {
        if (queryTitle.isBlank()) return
        if (!isOnline) {
            searchError = null
            offlineNoticeNonce += 1
            return
        }
        scope.launch {
            isSearching = true
            searchError = null
            results = emptyList()
            try {
                val found = LyricsRepository.searchOnlineLyrics(
                    queryTitle = queryTitle,
                    queryArtist = queryArtist,
                    trackDurationSec = track.durationSec
                )
                if (found.isEmpty()) {
                    searchError = s.lyricsNotFoundOnline
                } else {
                    results = found.take(8)
                }
            } catch (t: Throwable) {
                searchError = t.message ?: s.lyricsOnlineError
            } finally {
                isSearching = false
            }
        }
    }

    LaunchedEffect(track.id) {
        if (track.plainLyrics.isNullOrBlank() && track.syncedLyrics.isNullOrBlank() && !track.isDemo) {
            triggerSearch()
        }
    }

    fun flashSaved() {
        scope.launch {
            savedNotice = true
            delay(1800L)
            savedNotice = false
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accentColor = colors.textStrong
    val accentBright = colors.textStrong

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheetState,
        containerColor = colors.sheetBackground,
        dragHandle = null
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.94f)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            colors.glassFillTop.copy(alpha = if (colors.isDark) 0.08f else 0.55f),
                            colors.sheetBackground
                        ),
                        radius = 960f
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.glassSurface)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TrackArtwork(
                            title = track.title,
                            coverFilePath = track.coverFilePath,
                            accentHue = track.accentHue,
                            size = ArtworkSize.SM,
                            isPlaying = isPlaying
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textStrong,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append(track.artist)
                                    if (syncedLines.isNotEmpty()) append(" · ${s.liveSyncBadge}")
                                },
                                fontSize = 12.sp,
                                color = colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (savedNotice) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = s.savedDesc,
                                tint = colors.accentEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        val searchInteraction = remember { MutableInteractionSource() }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .springPressScale(searchInteraction, 0.92f)
                                .liquidGlass(
                                    shape = CircleShape,
                                    elevated = true,
                                    selected = showSearchBar
                                )
                                .clickable(
                                    interactionSource = searchInteraction,
                                    indication = androidx.compose.material3.ripple(),
                                    role = Role.Button,
                                    onClick = {
                                        haptics.tap()
                                        showSearchBar = !showSearchBar
                                    }
                                )
                                .testTag("lyrics_search_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = s.searchOnlineLyricsDesc,
                                tint = if (showSearchBar) colors.textStrong else colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        val editInteraction = remember { MutableInteractionSource() }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .springPressScale(editInteraction, 0.92f)
                                .liquidGlass(
                                    shape = CircleShape,
                                    elevated = true,
                                    selected = isEditingManual
                                )
                                .clickable(
                                    interactionSource = editInteraction,
                                    indication = androidx.compose.material3.ripple(),
                                    role = Role.Button,
                                    onClick = {
                                        haptics.tap()
                                        isEditingManual = !isEditingManual
                                    }
                                )
                                .testTag("lyrics_edit_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = if (isEditingManual) s.viewModeDesc else s.editModeDesc,
                                tint = if (isEditingManual) colors.textStrong else colors.textSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        val closeInteraction = remember { MutableInteractionSource() }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .springPressScale(closeInteraction, 0.92f)
                                .liquidGlass(shape = CircleShape, elevated = true)
                                .clickable(
                                    interactionSource = closeInteraction,
                                    indication = androidx.compose.material3.ripple(),
                                    role = Role.Button,
                                    onClick = {
                                        haptics.tap()
                                        onClose()
                                    }
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = s.close,
                                tint = colors.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = colors.hairlineDivider)

                // Collapsible Search Bar
                AnimatedVisibility(visible = showSearchBar) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.glassInput)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val fieldColors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.glassRimSelectedTop,
                            unfocusedBorderColor = colors.glassBorder,
                            focusedContainerColor = colors.glassSurface,
                            unfocusedContainerColor = colors.glassSurface,
                            focusedTextColor = colors.textStrong,
                            unfocusedTextColor = colors.textStrong
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = queryTitle,
                                onValueChange = { queryTitle = it },
                                placeholder = { Text(s.songNameHint, fontSize = 12.sp, color = colors.textSubtle) },
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("lyrics_query_title")
                            )
                            OutlinedTextField(
                                value = queryArtist,
                                onValueChange = { queryArtist = it },
                                placeholder = { Text(s.artistOptionalHint, fontSize = 12.sp, color = colors.textSubtle) },
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("lyrics_query_artist")
                            )
                        }
                        val fetchInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = {
                                haptics.tap()
                                triggerSearch()
                            },
                            enabled = !isSearching && queryTitle.isNotBlank(),
                            interactionSource = fetchInteraction,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primaryBtnBg,
                                contentColor = colors.primaryBtnFg
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp)
                                .springPressScale(fetchInteraction, 0.97f)
                                .testTag("lyrics_fetch_online_button")
                        ) {
                            if (isSearching) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.primaryBtnFg
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Language,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isSearching) s.searching else s.fetchOnline,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Body
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (isEditingManual) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            OutlinedTextField(
                                value = manualText,
                                onValueChange = { manualText = it },
                                placeholder = {
                                    Text(
                                        s.manualLyricsHint,
                                        fontSize = 13.sp,
                                        color = colors.textSubtle
                                    )
                                },
                                minLines = 10,
                                maxLines = 16,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colors.accentSky.copy(alpha = 0.6f),
                                    unfocusedBorderColor = colors.glassBorder,
                                    focusedContainerColor = colors.glassSurface,
                                    unfocusedContainerColor = colors.glassSurface,
                                    focusedTextColor = colors.textPrimary,
                                    unfocusedTextColor = colors.textPrimary
                                ),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lyrics_manual_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val clearInteraction = remember { MutableInteractionSource() }
                                OutlinedButton(
                                    onClick = {
                                        haptics.tap()
                                        onSaveLyrics(track.id, null, null)
                                        manualText = ""
                                    },
                                    interactionSource = clearInteraction,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .springPressScale(clearInteraction, 0.96f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = colors.accentRedText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(s.clearLyrics, fontSize = 12.sp, color = colors.accentRedText)
                                }

                                val saveInteraction = remember { MutableInteractionSource() }
                                Button(
                                    onClick = {
                                        haptics.confirm()
                                        val trimmed = manualText.trim()
                                        val hasTimestamps = Regex("""\[\d{1,2}:\d{2}""").containsMatchIn(trimmed)
                                        onSaveLyrics(
                                            track.id,
                                            if (hasTimestamps) null else trimmed.ifEmpty { null },
                                            if (hasTimestamps) trimmed else null
                                        )
                                        isEditingManual = false
                                        showSearchBar = false
                                        flashSaved()
                                    },
                                    interactionSource = saveInteraction,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.primaryBtnBg,
                                        contentColor = colors.primaryBtnFg
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .springPressScale(saveInteraction, 0.96f)
                                        .testTag("lyrics_save_manual_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(s.saveOfflineLyrics, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (results.isNotEmpty()) {
                                item {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .liquidGlass(shape = RoundedCornerShape(22.dp), elevated = true)
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = s.onlineResultsHint,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.textStrong
                                            )
                                            Text(
                                                text = s.close,
                                                fontSize = 12.sp,
                                                color = colors.textMuted,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        haptics.tap()
                                                        results = emptyList()
                                                    }
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }

                                        results.forEach { item ->
                                            val itemInteraction = remember(item.id, item.trackName) { MutableInteractionSource() }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .springPressScale(itemInteraction, 0.97f)
                                                    .liquidGlass(shape = RoundedCornerShape(16.dp), elevated = false)
                                                    .clickable(
                                                        interactionSource = itemInteraction,
                                                        indication = androidx.compose.material3.ripple(),
                                                        onClick = {
                                                            haptics.confirm()
                                                            onSaveLyrics(track.id, item.plainLyrics, item.syncedLyrics)
                                                            manualText = item.syncedLyrics ?: item.plainLyrics ?: ""
                                                            results = emptyList()
                                                            showSearchBar = false
                                                            flashSaved()
                                                        }
                                                    )
                                                    .padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = item.trackName,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = colors.textStrong,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = buildString {
                                                            append(item.artistName)
                                                            if (!item.albumName.isNullOrBlank()) append(" · ${item.albumName}")
                                                            append(if (!item.syncedLyrics.isNullOrBlank()) " · ${s.syncedTag}" else " · ${s.plainTag}")
                                                        },
                                                        fontSize = 11.sp,
                                                        color = colors.textMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(colors.primaryBtnBg)
                                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        text = s.select,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = colors.primaryBtnFg
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            searchError?.let { err ->
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(colors.accentAmber.copy(alpha = 0.12f))
                                            .border(1.dp, colors.accentAmber.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                                            .padding(14.dp)
                                    ) {
                                        Text(
                                            text = err,
                                            fontSize = 12.sp,
                                            lineHeight = 20.sp,
                                            color = colors.accentAmberText
                                        )
                                    }
                                }
                            }

                            if (syncedLines.isNotEmpty()) {
                                itemsIndexed(syncedLines, key = { idx, line -> "${line.timeSec}_$idx" }) { idx, line ->
                                    val isCurrent = idx == activeLineIndex
                                    SyncedLyricLineItem(
                                        line = line,
                                        vocalEnergy = if (isCurrent) vocalEnergy else 0f,
                                        isCurrent = isCurrent,
                                        isPast = activeLineIndex >= 0 && idx < activeLineIndex,
                                        distance = if (activeLineIndex >= 0) abs(idx - activeLineIndex) else 0,
                                        hasActiveLine = activeLineIndex >= 0,
                                        accentColor = accentColor,
                                        accentBright = accentBright,
                                        onSeekToLine = { onSeek(max(0.0, line.timeSec - syncOffsetSec)) }
                                    )
                                }
                            } else if (!track.plainLyrics.isNullOrBlank()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .liquidGlass(shape = RoundedCornerShape(22.dp), elevated = true)
                                            .padding(20.dp)
                                    ) {
                                        Text(
                                            text = track.plainLyrics,
                                            fontSize = 15.sp,
                                            lineHeight = 30.sp,
                                            color = colors.textPrimary
                                        )
                                    }
                                }
                            } else {
                                item {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 48.dp, horizontal = 16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = colors.textSubtle,
                                            modifier = Modifier.size(34.dp)
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = s.noLyricsYetTitle,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.textSecondary,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = s.noLyricsYetDesc,
                                            fontSize = 12.sp,
                                            lineHeight = 20.sp,
                                            color = colors.textSubtle,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        OutlinedButton(
                                            onClick = {
                                                showSearchBar = true
                                                triggerSearch()
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.heightIn(min = 44.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Search,
                                                contentDescription = null,
                                                tint = colors.textStrong,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(s.searchOnlineLyricsBtn, fontSize = 12.sp, color = colors.textStrong)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Sync Offset & Playback Scrubber
                HorizontalDivider(color = colors.hairlineDivider)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.glassSurface)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (syncedLines.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = s.syncOffsetHint,
                                fontSize = 11.sp,
                                color = colors.textMuted
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val minusInteraction = remember { MutableInteractionSource() }
                                    Box(
                                        modifier = Modifier
                                            .springPressScale(minusInteraction, 0.92f)
                                            .liquidGlass(shape = RoundedCornerShape(10.dp), elevated = true)
                                            .clickable(
                                                interactionSource = minusInteraction,
                                                indication = androidx.compose.material3.ripple(),
                                                onClick = {
                                                    haptics.tick()
                                                    syncOffsetSec = round((syncOffsetSec - 0.5) * 10.0) / 10.0
                                                }
                                            )
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text("-0.5s", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = colors.textSecondary)
                                    }
                                    Text(
                                        text = if (syncOffsetSec > 0) "+${"%.1f".format(syncOffsetSec)}s" else "${"%.1f".format(syncOffsetSec)}s",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textStrong,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                haptics.tick()
                                                syncOffsetSec = 0.0
                                            }
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                    val plusInteraction = remember { MutableInteractionSource() }
                                    Box(
                                        modifier = Modifier
                                            .springPressScale(plusInteraction, 0.92f)
                                            .liquidGlass(shape = RoundedCornerShape(10.dp), elevated = true)
                                            .clickable(
                                                interactionSource = plusInteraction,
                                                indication = androidx.compose.material3.ripple(),
                                                onClick = {
                                                    haptics.tick()
                                                    syncOffsetSec = round((syncOffsetSec + 0.5) * 10.0) / 10.0
                                                }
                                            )
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text("+0.5s", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = colors.textSecondary)
                                    }
                                }
                            }
                        }
                    }

                    val effectiveDuration = if (durationSec > 0.0) durationSec else track.durationSec
                    val playInteraction = remember { MutableInteractionSource() }
                    val playCorner by animateDpAsState(
                        targetValue = if (isPlaying) 14.dp else 22.dp,
                        animationSpec = if (reduceMotion) tween(140) else spring(
                            dampingRatio = 0.72f,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "lyrics_play_corner"
                    )
                    var lastScrubTickSec by remember { mutableIntStateOf(-1) }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .springPressScale(playInteraction, 0.90f)
                                    .clip(RoundedCornerShape(playCorner))
                                    .background(colors.primaryBtnBg)
                                    .clickable(
                                        interactionSource = playInteraction,
                                        indication = androidx.compose.material3.ripple(),
                                        role = Role.Button,
                                        onClick = {
                                            haptics.tap()
                                            onTogglePlay()
                                        }
                                    )
                            ) {
                                ChunkyPlayPauseIcon(
                                    isPlaying = isPlaying,
                                    tint = colors.primaryBtnFg,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Text(
                                text = formatDuration(smoothTimeSec),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = colors.textMuted
                            )

                            SleekSlider(
                                value = smoothTimeSec.toFloat().coerceIn(0f, max(1f, effectiveDuration.toFloat())),
                                onValueChange = {
                                    val secBucket = (it / 3f).roundToInt()
                                    if (secBucket != lastScrubTickSec) {
                                        lastScrubTickSec = secBucket
                                        haptics.tick()
                                    }
                                    onSeek(it.toDouble())
                                },
                                valueRange = 0f..max(1f, effectiveDuration.toFloat()),
                                thumbColor = colors.primaryBtnBg,
                                activeTrackColor = colors.primaryBtnBg,
                                inactiveTrackColor = colors.sliderInactive,
                                coverFilePath = track.coverFilePath,
                                isPlaying = isPlaying,
                                modifier = Modifier.weight(1f)
                            )

                            Text(
                                text = formatDuration(effectiveDuration),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = colors.textMuted
                            )
                        }
                    }
                }
            }

            // Transient Liquid Glass Offline Notification Pill (only shown briefly when offline search is triggered)
            androidx.compose.animation.AnimatedVisibility(
                visible = offlineNoticeVisible,
                enter = fadeIn(tween(180)) + slideInVertically { -it },
                exit = fadeOut(tween(220)) + slideOutVertically { -it },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 68.dp, start = 16.dp, end = 16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .liquidGlass(shape = CircleShape, elevated = true)
                        .background(colors.modalBackground)
                        .padding(horizontal = 16.dp, vertical = 11.dp)
                        .testTag("lyrics_offline_notice_pill")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = colors.accentAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = s.offlineLyricsNotice,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textStrong
                    )
                }
            }
        }
    }
}

@Composable
private fun SyncedLyricLineItem(
    line: SyncedLyricLine,
    vocalEnergy: Float,
    isCurrent: Boolean,
    isPast: Boolean,
    distance: Int,
    hasActiveLine: Boolean,
    accentColor: Color,
    accentBright: Color,
    onSeekToLine: () -> Unit
) {
    val colors = LocalAppColors.current
    val haptics = LocalAppHaptics.current
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val lineRtl = remember(line.text) { rtlRegex.containsMatchIn(line.text) }
    val lineDir = if (lineRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    val targetAlpha = when {
        !hasActiveLine -> 0.72f
        isCurrent -> 1f
        distance == 1 -> 0.56f
        isPast -> 0.28f
        else -> 0.34f
    }

    val animatedScale by animateFloatAsState(
        targetValue = when {
            reduceMotion -> 1f
            isCurrent -> 1.02f
            else -> 0.985f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "lyric_scale"
    )
    val animatedAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(260),
        label = "lyric_alpha"
    )

    val vocalNorm = vocalEnergy.coerceIn(0f, 1f)
    val cardShape = RoundedCornerShape(20.dp)

    CompositionLocalProvider(LocalLayoutDirection provides lineDir) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .scale(animatedScale)
                .alpha(animatedAlpha)
                .springPressScale(interactionSource, 0.97f)
                .then(
                    if (isCurrent) {
                        Modifier.liquidGlass(shape = cardShape, elevated = true, selected = true)
                    } else {
                        Modifier.clip(cardShape)
                    }
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(),
                    onClick = {
                        haptics.tick()
                        onSeekToLine()
                    }
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .width(3.5.dp)
                        .height((20f + vocalNorm * 14f).dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    accentBright.copy(alpha = 0.72f + vocalNorm * 0.28f),
                                    accentColor.copy(alpha = 0.68f + vocalNorm * 0.32f)
                                )
                            )
                        )
                )
            }

            Text(
                text = line.text,
                fontSize = if (isCurrent) 20.sp else 16.sp,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                lineHeight = if (isCurrent) 31.sp else 26.sp,
                color = if (isCurrent) colors.lyricPeak else colors.textSecondary,
                modifier = Modifier.weight(1f)
            )

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = formatDuration(line.timeSec),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = if (isCurrent) colors.textStrong.copy(alpha = 0.85f) else colors.textSubtle.copy(alpha = 0.65f)
                )
            }
        }
    }
}
