package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.OnlineExploreTab
import com.example.data.model.OnlineTrack
import com.example.data.model.RadioStation
import com.example.data.model.formatDuration
import com.example.ui.OnlineExploreUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.LocalStrings

@Composable
fun OnlineExplorePanel(
    onlineState: OnlineExploreUiState,
    isOnline: Boolean,
    activeTrackId: String?,
    isPlaying: Boolean,
    listBottomPadding: Dp = 16.dp,
    onTabChange: (OnlineExploreTab) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onRadioCategoryChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onPlayOnlineTrack: (OnlineTrack) -> Unit,
    onDownloadOnlineTrack: (OnlineTrack) -> Unit,
    onPlayRadioStation: (RadioStation) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val s = LocalStrings.current
    val haptics = LocalAppHaptics.current
    val reduceMotion = LocalReduceMotion.current
    val focusManager = LocalFocusManager.current

    val radioCategories = remember(s) {
        listOf(
            "persian" to s.radioIranPersian,
            "pop" to s.radioPop,
            "lofi" to s.radioChill,
            "jazz" to s.radioJazz,
            "rock" to s.radioRock,
            "classical" to s.radioClassical,
            "all" to s.radioAllWorld
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Top Sub-tabs Capsule (Online Music | Live Radio) + Refresh Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .liquidGlass(shape = CircleShape, elevated = true)
                    .padding(4.dp)
            ) {
                val segmentWidth = (maxWidth / 2f).coerceAtLeast(1.dp)
                val targetX = if (onlineState.onlineTab == OnlineExploreTab.MUSIC) 0.dp else segmentWidth
                val pillOffset by animateDpAsState(
                    targetValue = targetX,
                    animationSpec = if (reduceMotion) tween(140) else spring(
                        dampingRatio = 0.80f,
                        stiffness = 430f
                    ),
                    label = "online_subtab_pill"
                )

                Box(
                    modifier = Modifier
                        .offset(x = pillOffset)
                        .width(segmentWidth)
                        .fillMaxHeight()
                        .liquidGlass(shape = CircleShape, elevated = true, selected = true)
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    listOf(
                        OnlineExploreTab.MUSIC to Icons.Rounded.GraphicEq,
                        OnlineExploreTab.RADIO to Icons.Rounded.Radio
                    ).forEach { (tab, icon) ->
                        val selected = onlineState.onlineTab == tab
                        val interaction = remember { MutableInteractionSource() }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .springPressScale(interaction, 0.95f)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = interaction,
                                    indication = ripple(),
                                    onClick = {
                                        haptics.tick()
                                        onTabChange(tab)
                                    }
                                )
                                .testTag("online_subtab_${tab.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) colors.textStrong else colors.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = tab.label(s.isFa),
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) colors.textStrong else colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            val refreshInteraction = remember { MutableInteractionSource() }
            IconButton(
                onClick = {
                    haptics.tap()
                    onRefresh()
                },
                interactionSource = refreshInteraction,
                modifier = Modifier
                    .size(44.dp)
                    .springPressScale(refreshInteraction, 0.90f)
                    .liquidGlass(shape = CircleShape, elevated = true)
                    .testTag("online_refresh_button")
            ) {
                if (onlineState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = colors.textStrong
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = s.retryBtn,
                        tint = colors.textStrong,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Online Search Input
        OutlinedTextField(
            value = onlineState.searchQuery,
            onValueChange = onSearchQueryChange,
            singleLine = true,
            placeholder = {
                Text(
                    text = if (onlineState.onlineTab == OnlineExploreTab.MUSIC) {
                        s.onlineSearchTracksPlaceholder
                    } else {
                        s.onlineSearchRadioPlaceholder
                    },
                    fontSize = 13.sp,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(19.dp)
                )
            },
            trailingIcon = {
                if (onlineState.searchQuery.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                haptics.tap()
                                focusManager.clearFocus()
                                onSubmitSearch()
                            },
                            modifier = Modifier.testTag("online_search_submit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = s.searchActionDesc,
                                tint = colors.textStrong,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                haptics.tap()
                                onSearchQueryChange("")
                                onSubmitSearch()
                            },
                            modifier = Modifier.testTag("online_search_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = s.clearSearchDesc,
                                tint = colors.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    focusManager.clearFocus()
                    onSubmitSearch()
                }
            ),
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.glassSurfaceElevated,
                unfocusedContainerColor = colors.glassSurface,
                focusedBorderColor = colors.glassBorderStrong,
                unfocusedBorderColor = colors.glassBorder,
                focusedTextColor = colors.textStrong,
                unfocusedTextColor = colors.textPrimary,
                cursorColor = colors.textStrong
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("online_search_input")
        )

        // Radio Genre / Country Quick Filters
        AnimatedVisibility(visible = onlineState.onlineTab == OnlineExploreTab.RADIO) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                radioCategories.forEach { (key, label) ->
                    val selected = onlineState.radioCategory == key
                    val chipInteraction = remember(key) { MutableInteractionSource() }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .springPressScale(chipInteraction, 0.94f)
                            .liquidGlass(shape = CircleShape, elevated = true, selected = selected)
                            .clickable(
                                interactionSource = chipInteraction,
                                indication = ripple(),
                                onClick = {
                                    haptics.tick()
                                    onRadioCategoryChange(key)
                                }
                            )
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("radio_category_$key")
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) colors.textStrong else colors.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (onlineState.onlineTab == OnlineExploreTab.MUSIC) {
            Spacer(modifier = Modifier.height(6.dp))
        }

        val hasItems = if (onlineState.onlineTab == OnlineExploreTab.MUSIC) {
            onlineState.musicTracks.isNotEmpty()
        } else {
            onlineState.radioStations.isNotEmpty()
        }

        // Offline notice strip if items are still cached in view
        AnimatedVisibility(visible = !isOnline && hasItems) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .liquidGlass(shape = RoundedCornerShape(14.dp), elevated = true)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudOff,
                    contentDescription = null,
                    tint = colors.accentAmber,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = s.onlineOfflineErrorTitle,
                    fontSize = 11.sp,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            AnimatedContent(
                targetState = onlineState.onlineTab,
                transitionSpec = {
                    fadeIn(tween(180, easing = FastOutSlowInEasing)) togetherWith fadeOut(tween(120))
                },
                label = "online_tab_content"
            ) { currentTab ->
                val currentEmpty = if (currentTab == OnlineExploreTab.MUSIC) {
                    onlineState.musicTracks.isEmpty()
                } else {
                    onlineState.radioStations.isEmpty()
                }

                when {
                    !isOnline && currentEmpty -> {
                        OnlineStatusCard(
                            icon = Icons.Rounded.WifiOff,
                            title = s.onlineOfflineErrorTitle,
                            description = s.onlineOfflineErrorDesc,
                            actionLabel = s.retryBtn,
                            actionTestTag = "online_offline_retry_button",
                            onAction = onRefresh
                        )
                    }

                    onlineState.isLoading && currentEmpty -> {
                        OnlineSkeletonList(bottomPadding = listBottomPadding)
                    }

                    onlineState.errorMessage != null && currentEmpty -> {
                        OnlineStatusCard(
                            icon = Icons.Rounded.CloudOff,
                            title = s.onlineFetchErrorTitle,
                            description = onlineState.errorMessage,
                            actionLabel = s.retryBtn,
                            actionTestTag = "online_error_retry_button",
                            onAction = onRefresh
                        )
                    }

                    currentEmpty -> {
                        OnlineStatusCard(
                            icon = if (currentTab == OnlineExploreTab.MUSIC) Icons.Rounded.MusicNote else Icons.Rounded.Radio,
                            title = s.noOnlineResults,
                            description = "",
                            actionLabel = s.retryBtn,
                            actionTestTag = "online_empty_retry_button",
                            onAction = onRefresh
                        )
                    }

                    currentTab == OnlineExploreTab.MUSIC -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = listBottomPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item(key = "music_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (onlineState.searchQuery.isBlank()) s.trendingMusicTitle else s.searchResultsTitle,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textMuted
                                    )
                                    Text(
                                        text = s.tracksCount(onlineState.musicTracks.size),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        color = colors.textSubtle
                                    )
                                }
                            }

                            items(onlineState.musicTracks, key = { it.id }) { track ->
                                val isActive = activeTrackId == track.id
                                val isDownloading = track.audiusId in onlineState.downloadingAudiusIds
                                val isDownloaded = track.audiusId in onlineState.downloadedAudiusIds
                                OnlineTrackRow(
                                    track = track,
                                    isActive = isActive,
                                    isPlaying = isActive && isPlaying,
                                    isDownloading = isDownloading,
                                    isDownloaded = isDownloaded,
                                    onPlay = {
                                        haptics.tap()
                                        onPlayOnlineTrack(track)
                                    },
                                    onDownload = {
                                        haptics.tap()
                                        onDownloadOnlineTrack(track)
                                    }
                                )
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 2.dp,
                                bottom = listBottomPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item(key = "radio_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = s.liveRadioStationsTitle,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textMuted
                                    )
                                    Text(
                                        text = onlineState.radioStations.size.toString(),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        color = colors.textSubtle
                                    )
                                }
                            }

                            items(onlineState.radioStations, key = { it.id }) { station ->
                                val isActive = activeTrackId == station.id
                                RadioStationRow(
                                    station = station,
                                    isActive = isActive,
                                    isPlaying = isActive && isPlaying,
                                    onPlay = {
                                        haptics.tap()
                                        onPlayRadioStation(station)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineTrackRow(
    track: OnlineTrack,
    isActive: Boolean,
    isPlaying: Boolean,
    isDownloading: Boolean,
    isDownloaded: Boolean,
    onPlay: () -> Unit,
    onDownload: () -> Unit
) {
    val colors = LocalAppColors.current
    val s = LocalStrings.current
    val rowInteraction = remember(track.id) { MutableInteractionSource() }
    val shape = RoundedCornerShape(18.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .springPressScale(rowInteraction, 0.985f)
            .liquidGlass(shape = shape, elevated = isActive, selected = isActive)
            .clickable(
                interactionSource = rowInteraction,
                indication = ripple(),
                onClick = onPlay
            )
            .padding(horizontal = 12.dp, vertical = 9.dp)
            .testTag("online_track_card_${track.audiusId}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TrackArtwork(
            title = track.title,
            coverFilePath = track.artworkUrl,
            accentHue = track.accentHue,
            size = ArtworkSize.SM,
            isPlaying = isPlaying
        )

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = track.title,
                    fontSize = 13.sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                    color = colors.textStrong,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isActive) {
                    MiniEqualizer(isPlaying = isPlaying, accentHue = track.accentHue)
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = buildString {
                        append(track.artist)
                        if (track.genre.isNotBlank()) {
                            append(" · ")
                            append(track.genre)
                        }
                    },
                    fontSize = 11.sp,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (track.durationSec > 0.0) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = formatDuration(track.durationSec),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = colors.textSubtle
                        )
                    }
                }
            }
        }

        val dlInteraction = remember(track.audiusId) { MutableInteractionSource() }
        IconButton(
            onClick = onDownload,
            enabled = !isDownloading,
            interactionSource = dlInteraction,
            modifier = Modifier
                .size(40.dp)
                .springPressScale(dlInteraction, 0.90f)
                .liquidGlass(shape = CircleShape, elevated = true, selected = isDownloaded)
                .testTag("download_online_track_${track.audiusId}")
        ) {
            when {
                isDownloading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = colors.textStrong
                    )
                }
                isDownloaded -> {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = s.downloadedBadge,
                        tint = colors.accentEmerald,
                        modifier = Modifier.size(19.dp)
                    )
                }
                else -> {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = s.downloadToOfflineDesc,
                        tint = colors.textStrong,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RadioStationRow(
    station: RadioStation,
    isActive: Boolean,
    isPlaying: Boolean,
    onPlay: () -> Unit
) {
    val colors = LocalAppColors.current
    val s = LocalStrings.current
    val rowInteraction = remember(station.id) { MutableInteractionSource() }
    val shape = RoundedCornerShape(18.dp)

    val livePulseTransition = rememberInfiniteTransition(label = "live_dot_pulse")
    val liveDotAlpha by livePulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_dot_alpha"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .springPressScale(rowInteraction, 0.985f)
            .liquidGlass(shape = shape, elevated = isActive, selected = isActive)
            .clickable(
                interactionSource = rowInteraction,
                indication = ripple(),
                onClick = onPlay
            )
            .padding(horizontal = 12.dp, vertical = 9.dp)
            .testTag("radio_station_card_${station.stationUuid}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!station.faviconUrl.isNullOrBlank()) {
            TrackArtwork(
                title = station.name,
                coverFilePath = station.faviconUrl,
                accentHue = station.accentHue,
                size = ArtworkSize.SM,
                isPlaying = isPlaying
            )
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(ArtworkSize.SM.dp)
                    .liquidGlass(shape = RoundedCornerShape(14.dp), elevated = true, selected = isActive)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Radio,
                    contentDescription = null,
                    tint = colors.textStrong,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = station.name,
                    fontSize = 13.sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                    color = colors.textStrong,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isActive) {
                    MiniEqualizer(isPlaying = isPlaying, accentHue = station.accentHue)
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = buildString {
                    if (station.country.isNotBlank()) append(station.country)
                    if (station.codec.isNotBlank()) {
                        if (isNotEmpty()) append(" · ")
                        append(station.codec.uppercase())
                    }
                    if (station.bitrate > 0) {
                        if (isNotEmpty()) append(" ")
                        append("${station.bitrate}kbps")
                    }
                }.ifBlank { s.liveRadioTab },
                fontSize = 11.sp,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .liquidGlass(shape = CircleShape, elevated = isActive, selected = isActive)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            if (isActive && isPlaying) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .alpha(liveDotAlpha)
                        .clip(CircleShape)
                        .background(colors.accentRose)
                )
                Text(
                    text = s.liveBadge,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textStrong
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = s.playDesc,
                    tint = colors.textStrong,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun OnlineStatusCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    actionLabel: String,
    actionTestTag: String,
    onAction: () -> Unit
) {
    val colors = LocalAppColors.current
    val haptics = LocalAppHaptics.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(60.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(colors.glassSurfaceElevated)
                .border(1.dp, colors.glassBorder, RoundedCornerShape(18.dp))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textStrong,
            textAlign = TextAlign.Center
        )
        if (description.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = description,
                fontSize = 12.sp,
                lineHeight = 20.sp,
                color = colors.textMuted,
                textAlign = TextAlign.Center
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = {
                haptics.tap()
                onAction()
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primaryBtnBg,
                contentColor = colors.primaryBtnFg
            ),
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp),
            modifier = Modifier
                .heightIn(min = 44.dp)
                .testTag(actionTestTag)
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = actionLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun OnlineSkeletonList(bottomPadding: Dp) {
    val colors = LocalAppColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(6) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.glassSurfaceElevated)
            )
        }
    }
}
