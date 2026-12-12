package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.EqPreset
import com.example.data.model.RepeatMode
import com.example.data.model.SyncedLyricLine
import com.example.data.model.TrackEntity
import com.example.data.model.VocalIsolationMode
import com.example.data.model.formatDuration
import com.example.data.repository.LyricsRepository
import com.example.ui.PlaybackProgress
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.LocalStrings
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun PlayerStage(
    activeTrack: TrackEntity?,
    prevTrack: TrackEntity? = null,
    nextTrack: TrackEntity? = null,
    isPlaying: Boolean,
    progressFlow: StateFlow<PlaybackProgress>,
    volume: Float,
    shuffle: Boolean,
    repeatMode: RepeatMode,
    sleepMinutesLeft: Int?,
    eqPreset: EqPreset,
    playbackRate: Float,
    fastScrubSpeed: Float = 2.0f,
    holdScrubDirection: Int = 0,
    vocalIsolationMode: VocalIsolationMode = VocalIsolationMode.NORMAL,
    upNextTracks: List<TrackEntity>,
    manualQueueCount: Int,
    neutralBackground: Boolean = false,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onStartFastForward: () -> Unit = {},
    onStartRewind: () -> Unit = {},
    onStopHoldScrub: () -> Unit = {},
    onSeek: (Double) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    onSelectVocalMode: (VocalIsolationMode) -> Unit = {},
    onSelectTrack: (TrackEntity) -> Unit,
    onClearManualQueue: () -> Unit,
    onJumpToActiveInList: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenRingtoneMaker: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenEditTrack: () -> Unit,
    isFullScreen: Boolean = false,
    heroArtAlphaProvider: () -> Float = { 1f },
    contentRevealProvider: () -> Float = { 1f },
    onHeroArtPositioned: ((Rect) -> Unit)? = null,
    onCloseMobileSheet: (() -> Unit)? = null,
    collapseNestedScroll: NestedScrollConnection? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val s = LocalStrings.current
    val haptics = LocalAppHaptics.current
    val reduceMotion = LocalReduceMotion.current

    if (activeTrack == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .then(
                    if (isFullScreen) {
                        Modifier
                            .background(colors.sheetBackground)
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    } else {
                        Modifier.liquidGlass(shape = RoundedCornerShape(28.dp), elevated = true)
                    }
                )
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .liquidGlass(shape = RoundedCornerShape(28.dp), elevated = true)
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = s.readyToPlayTitle,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textStrong
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = s.readyToPlayDesc,
                fontSize = 12.sp,
                lineHeight = 20.sp,
                color = colors.textMuted,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val parsedLyrics = remember(activeTrack.syncedLyrics) {
        activeTrack.syncedLyrics?.let { LyricsRepository.parseLrcLines(it) } ?: emptyList()
    }

    val scope = rememberCoroutineScope()
    var showSleepMenu by remember { mutableStateOf(false) }
    var showCustomSleepDialog by remember { mutableStateOf(false) }
    val queueProgress = remember { Animatable(0f) }
    var queueAnimJob by remember { mutableStateOf<Job?>(null) }
    var isQueueDragActive by remember { mutableStateOf(false) }
    var queueDragTarget by remember { mutableFloatStateOf(0f) }

    DisposableEffect(Unit) {
        onDispose {
            onStopHoldScrub()
        }
    }

    LaunchedEffect(upNextTracks.isEmpty()) {
        if (upNextTracks.isEmpty() && queueProgress.value > 0f) {
            queueAnimJob?.cancel()
            queueAnimJob = null
            isQueueDragActive = false
            queueDragTarget = 0f
            queueProgress.snapTo(0f)
        }
    }

    val isQueueMostlyOpen by remember { derivedStateOf { queueProgress.value > 0.35f } }
    val isQueueSettledOpen by remember {
        derivedStateOf { !isQueueDragActive && queueProgress.value >= 0.995f }
    }
    BackHandler(enabled = isFullScreen && isQueueMostlyOpen) {
        queueAnimJob?.cancel()
        queueDragTarget = 0f
        queueAnimJob = scope.launch {
            queueProgress.animateTo(
                targetValue = 0f,
                animationSpec = if (reduceMotion) tween(160) else spring(
                    dampingRatio = 0.86f,
                    stiffness = 380f
                )
            )
            queueProgress.snapTo(0f)
        }
    }

    val rootSurfaceModifier = if (isFullScreen) {
        modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    } else {
        modifier
            .fillMaxSize()
            .liquidGlass(shape = RoundedCornerShape(28.dp), elevated = true)
    }

    val coverPalette = rememberCoverSeekBarPalette(
        coverFilePath = activeTrack.coverFilePath,
        isDark = colors.isDark
    )
    val hardwareAccent = if (!neutralBackground && coverPalette.isChromatic) coverPalette.startColor else null
    val hardwareAccentAlt = if (!neutralBackground && coverPalette.isChromatic) coverPalette.endColor else null

    val scrollState = rememberScrollState()
    var rootBoundsInRoot by remember { mutableStateOf<Rect?>(null) }
    var heroArtBoundsInRoot by remember { mutableStateOf<Rect?>(null) }
    var dockedThumbBoundsInRoot by remember { mutableStateOf<Rect?>(null) }

    BoxWithConstraints(
        modifier = rootSurfaceModifier.onGloballyPositioned { coords ->
            rootBoundsInRoot = coords.boundsInRoot()
        }
    ) {
        val density = LocalDensity.current
        val containerHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(320f) }
        val compactStripHeightPx = with(density) { 82.dp.toPx() }
        val queueTravelPx = (containerHeightPx - compactStripHeightPx).coerceAtLeast(180f)

        // Subtle atmospheric ambient cover orbs (disabled when neutralBackground is enabled)
        if (isFullScreen && !neutralBackground && hardwareAccent != null) {
            val topOrbColor = hardwareAccent
            val bottomOrbColor = hardwareAccentAlt ?: hardwareAccent
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val rp = contentRevealProvider().coerceIn(0f, 1f)
                        alpha = rp * (1f - queueProgress.value.coerceIn(0f, 1f) * 0.85f)
                    }
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-40).dp)
                        .size(360.dp)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    topOrbColor.copy(alpha = if (colors.isDark) 0.22f else 0.16f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 40.dp, y = 40.dp)
                        .size(280.dp)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    bottomOrbColor.copy(alpha = if (colors.isDark) 0.14f else 0.10f),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }
        }

        val snapQueueByDelta: (Float) -> Unit = { deltaY ->
            queueAnimJob?.cancel()
            queueAnimJob = null
            val base = if (isQueueDragActive) queueDragTarget else queueProgress.value
            val next = (base - deltaY / queueTravelPx).coerceIn(0f, 1f)
            isQueueDragActive = true
            queueDragTarget = next
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                if (isQueueDragActive) {
                    queueProgress.snapTo(queueDragTarget)
                }
            }
        }
        val animateQueueTo: (Boolean, Float) -> Unit = { open, velocityY ->
            isQueueDragActive = false
            val target = if (open) 1f else 0f
            queueDragTarget = target
            queueAnimJob?.cancel()
            queueAnimJob = scope.launch {
                queueProgress.animateTo(
                    targetValue = target,
                    animationSpec = if (reduceMotion) tween(170) else spring(
                        dampingRatio = 0.88f,
                        stiffness = 400f
                    ),
                    initialVelocity = (-velocityY / queueTravelPx).coerceIn(-8f, 8f)
                )
                queueProgress.snapTo(target)
            }
        }

        val expandQueue: () -> Unit = {
            haptics.tap()
            animateQueueTo(true, 0f)
        }
        val collapseQueue: () -> Unit = {
            haptics.tap()
            animateQueueTo(false, 0f)
        }

        val queueCollapseNestedScroll = remember(queueTravelPx, reduceMotion) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (source == NestedScrollSource.UserInput &&
                        (queueProgress.value < 0.999f || isQueueDragActive)
                    ) {
                        snapQueueByDelta(available.y)
                        return Offset(0f, available.y)
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource
                ): Offset {
                    if (source == NestedScrollSource.UserInput && available.y > 0f) {
                        snapQueueByDelta(available.y)
                        return Offset(0f, available.y)
                    }
                    return Offset.Zero
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (queueProgress.value < 0.999f || isQueueDragActive) {
                        val currentQ = if (isQueueDragActive) queueDragTarget else queueProgress.value
                        val stayOpen = when {
                            available.y > 420f -> false
                            available.y < -420f -> true
                            else -> currentQ > 0.68f
                        }
                        haptics.tick()
                        animateQueueTo(stayOpen, available.y)
                        return available
                    }
                    return Velocity.Zero
                }
            }
        }

        val playerRootNestedScroll = remember(
            isFullScreen,
            queueTravelPx,
            reduceMotion,
            collapseNestedScroll,
            upNextTracks.isNotEmpty()
        ) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (!isFullScreen || source != NestedScrollSource.UserInput) return Offset.Zero
                    if ((queueProgress.value > 0.001f || isQueueDragActive) && upNextTracks.isNotEmpty()) {
                        snapQueueByDelta(available.y)
                        return Offset(0f, available.y)
                    }
                    if (queueProgress.value <= 0.001f) {
                        val parentPre = collapseNestedScroll?.onPreScroll(available, source) ?: Offset.Zero
                        if (parentPre != Offset.Zero) return parentPre
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource
                ): Offset {
                    if (!isFullScreen || source != NestedScrollSource.UserInput) return Offset.Zero
                    if (available.y < 0f && upNextTracks.isNotEmpty()) {
                        snapQueueByDelta(available.y)
                        return Offset(0f, available.y)
                    }
                    if (available.y > 0f && queueProgress.value <= 0.001f && !isQueueDragActive) {
                        return collapseNestedScroll?.onPostScroll(consumed, available, source) ?: Offset.Zero
                    }
                    return Offset.Zero
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (!isFullScreen) return Velocity.Zero
                    if (isQueueDragActive || (queueProgress.value > 0.001f && queueProgress.value < 0.999f)) {
                        val currentQ = if (isQueueDragActive) queueDragTarget else queueProgress.value
                        val open = when {
                            available.y < -320f -> true
                            available.y > 320f -> false
                            else -> currentQ > 0.22f
                        }
                        haptics.tick()
                        animateQueueTo(open, available.y)
                        return available
                    }
                    if (queueProgress.value <= 0.001f) {
                        return collapseNestedScroll?.onPreFling(available) ?: Velocity.Zero
                    }
                    return Velocity.Zero
                }

                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    if (isQueueDragActive) {
                        val open = queueDragTarget > 0.22f
                        animateQueueTo(open, available.y)
                    }
                    if (isFullScreen && queueProgress.value <= 0.001f && !isQueueDragActive) {
                        return collapseNestedScroll?.onPostFling(consumed, available) ?: Velocity.Zero
                    }
                    return Velocity.Zero
                }
            }
        }

        // Direct vertical drag fallback when content fits without scrolling (scrollState.maxValue == 0)
        var directDragMode by remember { mutableIntStateOf(0) } // 1 = queueUp, -1 = collapseSheet
        val directDraggableState = rememberDraggableState { delta ->
            if (!isFullScreen) return@rememberDraggableState
            if (directDragMode == 0) {
                directDragMode = when {
                    queueProgress.value > 0.001f || isQueueDragActive -> 1
                    delta < -1.2f && upNextTracks.isNotEmpty() -> 1
                    delta > 1.2f && collapseNestedScroll != null -> -1
                    else -> 0
                }
            }
            when (directDragMode) {
                1 -> snapQueueByDelta(delta)
                -1 -> {
                    val available = Offset(0f, delta)
                    val pre = collapseNestedScroll?.onPreScroll(
                        available = available,
                        source = NestedScrollSource.UserInput
                    ) ?: Offset.Zero
                    val remainingY = delta - pre.y
                    if (remainingY > 0.01f) {
                        collapseNestedScroll?.onPostScroll(
                            consumed = pre,
                            available = Offset(0f, remainingY),
                            source = NestedScrollSource.UserInput
                        )
                    }
                }
            }
        }

        LaunchedEffect(scrollState.isScrollInProgress) {
            if (!scrollState.isScrollInProgress && isQueueDragActive && directDragMode == 0) {
                val open = queueDragTarget > 0.22f
                animateQueueTo(open, 0f)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isFullScreen) {
                        Modifier
                            .nestedScroll(playerRootNestedScroll)
                            .draggable(
                                state = directDraggableState,
                                orientation = Orientation.Vertical,
                                enabled = !isQueueSettledOpen && scrollState.maxValue == 0,
                                onDragStarted = {
                                    queueAnimJob?.cancel()
                                    queueAnimJob = null
                                    directDragMode = if (queueProgress.value > 0.001f) 1 else 0
                                    if (directDragMode == 1) {
                                        isQueueDragActive = true
                                        queueDragTarget = queueProgress.value
                                    }
                                },
                                onDragStopped = { velocity ->
                                    val mode = directDragMode
                                    directDragMode = 0
                                    when (mode) {
                                        1 -> {
                                            val currentQ = if (isQueueDragActive) queueDragTarget else queueProgress.value
                                            val open = when {
                                                velocity < -320f -> true
                                                velocity > 320f -> false
                                                else -> currentQ > 0.22f
                                            }
                                            haptics.tick()
                                            animateQueueTo(open, velocity)
                                        }
                                        -1 -> {
                                            scope.launch {
                                                collapseNestedScroll?.onPreFling(Velocity(0f, velocity))
                                            }
                                        }
                                        else -> {
                                            if (isQueueDragActive) {
                                                val open = queueDragTarget > 0.22f
                                                animateQueueTo(open, velocity)
                                            } else {
                                                scope.launch {
                                                    collapseNestedScroll?.onPostFling(Velocity.Zero, Velocity(0f, velocity))
                                                }
                                            }
                                        }
                                    }
                                }
                            )
                    } else {
                        Modifier
                    }
                )
                .verticalScroll(scrollState, enabled = !isQueueSettledOpen)
                .padding(horizontal = 20.dp, vertical = if (isFullScreen) 4.dp else 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        // Top Navigation Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    if (isFullScreen) {
                        val rp = contentRevealProvider().coerceIn(0f, 1f)
                        val q = queueProgress.value.coerceIn(0f, 1f)
                        val qFade = (1f - q * 2.5f).coerceIn(0f, 1f)
                        alpha = ((rp - 0.24f) / 0.66f).coerceIn(0f, 1f) * qFade
                        translationY = (1f - rp) * 16.dp.toPx() - q * 18.dp.toPx()
                    }
                },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onCloseMobileSheet != null) {
                val closeInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = {
                        haptics.tap()
                        onCloseMobileSheet()
                    },
                    interactionSource = closeInteraction,
                    modifier = Modifier
                        .size(44.dp)
                        .springPressScale(closeInteraction, 0.90f)
                        .liquidGlass(shape = CircleShape, elevated = true)
                        .testTag("close_player_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = s.closePlayerSheetDesc,
                        tint = colors.textStrong,
                        modifier = Modifier.size(24.dp)
                    )
                }
            } else {
                Text(
                    text = s.nowPlaying,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textMuted
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val listInteraction = remember { MutableInteractionSource() }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .springPressScale(listInteraction, 0.94f)
                        .liquidGlass(shape = CircleShape, elevated = true)
                        .clickable(
                            interactionSource = listInteraction,
                            indication = ripple(),
                            onClick = {
                                haptics.tap()
                                onJumpToActiveInList()
                                onCloseMobileSheet?.invoke()
                            }
                        )
                        .padding(horizontal = 13.dp)
                        .testTag("show_in_list_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = null,
                        tint = colors.textStrong,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = s.showInList,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textSecondary
                    )
                }

                Box {
                    val sleepInteraction = remember { MutableInteractionSource() }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .springPressScale(sleepInteraction, 0.94f)
                            .liquidGlass(
                                shape = CircleShape,
                                elevated = true,
                                selected = sleepMinutesLeft != null
                            )
                            .clickable(
                                interactionSource = sleepInteraction,
                                indication = ripple(),
                                onClick = {
                                    haptics.tap()
                                    showSleepMenu = true
                                }
                            )
                            .padding(horizontal = 13.dp)
                            .testTag("sleep_timer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = if (sleepMinutesLeft != null) colors.textStrong else colors.textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (sleepMinutesLeft != null) s.minutesLeft(sleepMinutesLeft) else s.sleepTimer,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (sleepMinutesLeft != null) colors.textStrong else colors.textSecondary
                        )
                    }

                    DropdownMenu(
                        expanded = showSleepMenu,
                        onDismissRequest = { showSleepMenu = false },
                        modifier = Modifier.background(colors.modalBackground)
                    ) {
                        val options = listOf(
                            s.sleepOff to null,
                            s.sleepMinutesOption(15) to 15,
                            s.sleepMinutesOption(30) to 30,
                            s.sleepMinutesOption(45) to 45,
                            s.sleepMinutesOption(60) to 60
                        )
                        options.forEach { (label, mins) ->
                            DropdownMenuItem(
                                text = { Text(label, fontSize = 12.sp, color = colors.textPrimary) },
                                onClick = {
                                    haptics.tick()
                                    onSetSleepTimer(mins)
                                    showSleepMenu = false
                                }
                            )
                        }
                        HorizontalDivider(color = colors.hairlineDivider)
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = colors.textStrong,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            text = {
                                Text(
                                    text = s.sleepCustomOption,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textStrong
                                )
                            },
                            onClick = {
                                haptics.tap()
                                showSleepMenu = false
                                showCustomSleepDialog = true
                            }
                        )
                    }
                }
            }
        }

        if (showCustomSleepDialog) {
            CustomSleepTimerDialog(
                initialMinutes = sleepMinutesLeft ?: 25,
                onConfirm = { customMin ->
                    showCustomSleepDialog = false
                    onSetSleepTimer(customMin)
                },
                onDismiss = { showCustomSleepDialog = false }
            )
        }

        Spacer(modifier = Modifier.height(if (isFullScreen) 6.dp else 10.dp))

        // Interactive 1:1 Horizontal Artwork Carousel (zero-jump swipe)
        val isQueueCoverFlightActive by remember {
            derivedStateOf {
                isFullScreen && queueProgress.value > 0.002f &&
                    heroArtBoundsInRoot != null && dockedThumbBoundsInRoot != null
            }
        }
        ArtworkCarouselStage(
            activeTrack = activeTrack,
            prevTrack = prevTrack,
            nextTrack = nextTrack,
            isPlaying = isPlaying,
            reduceMotion = reduceMotion,
            neutralBackground = neutralBackground,
            hardwareAccent = hardwareAccent,
            heroArtAlphaProvider = {
                if (isQueueCoverFlightActive) 0f else heroArtAlphaProvider()
            },
            queueHaloFadeProvider = {
                if (isFullScreen) (1f - queueProgress.value.coerceIn(0f, 1f) * 3.2f).coerceIn(0f, 1f) else 1f
            },
            onHeroArtPositioned = { bounds ->
                if (queueProgress.value <= 0.002f) {
                    heroArtBoundsInRoot = bounds
                }
                onHeroArtPositioned?.invoke(bounds)
            },
            onNext = onNext,
            onPrev = onPrev
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    if (isFullScreen) {
                        val rp = contentRevealProvider().coerceIn(0f, 1f)
                        val q = queueProgress.value.coerceIn(0f, 1f)
                        val qFade = (1f - q * 2.4f).coerceIn(0f, 1f)
                        alpha = ((rp - 0.26f) / 0.66f).coerceIn(0f, 1f) * qFade
                        translationY = (1f - rp) * 38.dp.toPx() + q * 22.dp.toPx()
                    }
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        Spacer(modifier = Modifier.height(8.dp))

        LiveVisualizer(
            isPlaying = isPlaying,
            accentHue = activeTrack.accentHue,
            playbackRate = playbackRate,
            accentColor = hardwareAccent
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Title & Artist with smooth vertical cross-slide
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedContent(
                targetState = activeTrack,
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 5 }) togetherWith
                        (fadeOut(tween(140)) + slideOutVertically(tween(140)) { -it / 5 })
                },
                modifier = Modifier.weight(1f),
                label = "track_title_switch"
            ) { track ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = track.title,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textStrong,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = buildString {
                            append(track.artist)
                            if (track.album.isNotBlank()) append(" · ${track.album}")
                        },
                        fontSize = 13.sp,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Live Lyric Preview Pill
        if (parsedLyrics.isNotEmpty()) {
            LiveLyricPreviewBanner(
                parsedLyrics = parsedLyrics,
                progressFlow = progressFlow,
                onClick = {
                    haptics.tap()
                    onOpenLyrics()
                }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Cover-Adaptive Liquid Glass Capsule SeekBar (or LIVE stream bar for Live Radio)
        SeekBarSection(
            fallbackDurationSec = activeTrack.durationSec,
            coverFilePath = activeTrack.coverFilePath,
            progressFlow = progressFlow,
            isPlaying = isPlaying,
            isLiveRadio = activeTrack.isLiveRadio,
            onSeek = onSeek
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Tactile Morphing Transport Cluster + Liquid Glass Control Capsule (LTR)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Car-Stereo Hold-Scrub Live Floating Speed Pill
                androidx.compose.animation.AnimatedVisibility(
                    visible = holdScrubDirection != 0,
                    enter = fadeIn(tween(130)) + scaleIn(initialScale = 0.85f),
                    exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.85f)
                ) {
                    val speedText = if (kotlin.math.abs(fastScrubSpeed - 1.5f) < 0.1f) "1.5x" else "2.0x"
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .liquidGlass(shape = CircleShape, elevated = true, selected = true)
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("hold_scrub_speed_pill")
                    ) {
                        Icon(
                            imageVector = if (holdScrubDirection < 0) Icons.Rounded.FastRewind else Icons.Rounded.FastForward,
                            contentDescription = null,
                            tint = colors.textStrong,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (holdScrubDirection < 0) "-$speedText" else "+$speedText",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textStrong
                        )
                    }
                }

                // Primary Transport Row: chunky, plump, softly-rounded animated buttons with Hold-to-Scrub
                var prevKickCount by remember { mutableIntStateOf(0) }
                var nextKickCount by remember { mutableIntStateOf(0) }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val prevInteraction = remember { MutableInteractionSource() }
                    val prevRipple = ripple()
                    val isRewinding = holdScrubDirection < 0
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .springPressScale(prevInteraction, 0.91f)
                            .liquidGlass(shape = CircleShape, elevated = true, selected = isRewinding)
                            .indication(prevInteraction, prevRipple)
                            .semantics {
                                role = Role.Button
                                onClick(label = s.prevTrackDesc) {
                                    prevKickCount++
                                    onPrev()
                                    true
                                }
                            }
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val press = PressInteraction.Press(down.position)
                                    scope.launch { prevInteraction.emit(press) }
                                    var holdStarted = false
                                    var cancelled = false
                                    val holdJob = scope.launch {
                                        delay(260L)
                                        holdStarted = true
                                        haptics.tick()
                                        onStartRewind()
                                    }
                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                            if (change == null || !change.pressed) {
                                                change?.consume()
                                                break
                                            }
                                            val dx = abs(change.position.x - down.position.x)
                                            val dy = abs(change.position.y - down.position.y)
                                            if (dx > size.width * 0.7f || dy > size.height * 0.95f) {
                                                cancelled = true
                                                break
                                            }
                                        }
                                    } finally {
                                        holdJob.cancel()
                                        if (holdStarted) {
                                            onStopHoldScrub()
                                        } else if (!cancelled) {
                                            prevKickCount++
                                            haptics.tap()
                                            onPrev()
                                        }
                                        scope.launch {
                                            prevInteraction.emit(
                                                if (cancelled) PressInteraction.Cancel(press)
                                                else PressInteraction.Release(press)
                                            )
                                        }
                                    }
                                }
                            }
                            .testTag("prev_track_button")
                    ) {
                        ChunkySkipPreviousIcon(
                            tint = colors.textStrong,
                            nudgeTrigger = prevKickCount,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    val playInteraction = remember { MutableInteractionSource() }
                    val playPressed by playInteraction.collectIsPressedAsState()
                    val playScale by animateFloatAsState(
                        targetValue = if (playPressed && !reduceMotion) 0.90f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "play_btn_press"
                    )
                    val playWidth by animateDpAsState(
                        targetValue = if (isPlaying) 114.dp else 90.dp,
                        animationSpec = if (reduceMotion) tween(160) else spring(
                            dampingRatio = 0.65f,
                            stiffness = 400f
                        ),
                        label = "play_btn_width"
                    )
                    val playCorner by animateDpAsState(
                        targetValue = if (isPlaying) 24.dp else 36.dp,
                        animationSpec = if (reduceMotion) tween(160) else spring(
                            dampingRatio = 0.68f,
                            stiffness = 380f
                        ),
                        label = "play_btn_corner"
                    )
                    val playShape = RoundedCornerShape(playCorner)
                    val playGlowColor = hardwareAccent?.copy(alpha = if (colors.isDark) 0.44f else 0.28f)
                        ?: colors.textStrong.copy(alpha = 0.18f)

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .width(playWidth)
                            .height(72.dp)
                            .graphicsLayer {
                                scaleX = playScale
                                scaleY = playScale
                            }
                            .shadow(
                                elevation = if (colors.isDark) 16.dp else 9.dp,
                                shape = playShape,
                                ambientColor = playGlowColor,
                                spotColor = playGlowColor
                            )
                            .clip(playShape)
                            .background(colors.primaryBtnBg)
                            .clickable(
                                interactionSource = playInteraction,
                                indication = ripple(),
                                onClick = {
                                    haptics.tap()
                                    onTogglePlay()
                                }
                            )
                            .testTag("play_pause_button")
                    ) {
                        ChunkyPlayPauseIcon(
                            isPlaying = isPlaying,
                            tint = colors.primaryBtnFg,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    val nextInteraction = remember { MutableInteractionSource() }
                    val nextRipple = ripple()
                    val isFastForwarding = holdScrubDirection > 0
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .springPressScale(nextInteraction, 0.91f)
                            .liquidGlass(shape = CircleShape, elevated = true, selected = isFastForwarding)
                            .indication(nextInteraction, nextRipple)
                            .semantics {
                                role = Role.Button
                                onClick(label = s.nextTrackDesc) {
                                    nextKickCount++
                                    onNext()
                                    true
                                }
                            }
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val press = PressInteraction.Press(down.position)
                                    scope.launch { nextInteraction.emit(press) }
                                    var holdStarted = false
                                    var cancelled = false
                                    val holdJob = scope.launch {
                                        delay(260L)
                                        holdStarted = true
                                        haptics.tick()
                                        onStartFastForward()
                                    }
                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                            if (change == null || !change.pressed) {
                                                change?.consume()
                                                break
                                            }
                                            val dx = abs(change.position.x - down.position.x)
                                            val dy = abs(change.position.y - down.position.y)
                                            if (dx > size.width * 0.7f || dy > size.height * 0.95f) {
                                                cancelled = true
                                                break
                                            }
                                        }
                                    } finally {
                                        holdJob.cancel()
                                        if (holdStarted) {
                                            onStopHoldScrub()
                                        } else if (!cancelled) {
                                            nextKickCount++
                                            haptics.tap()
                                            onNext()
                                        }
                                        scope.launch {
                                            nextInteraction.emit(
                                                if (cancelled) PressInteraction.Cancel(press)
                                                else PressInteraction.Release(press)
                                            )
                                        }
                                    }
                                }
                            }
                            .testTag("next_track_button")
                    ) {
                        ChunkySkipNextIcon(
                            tint = colors.textStrong,
                            nudgeTrigger = nextKickCount,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                // Unified Full-Width Secondary Liquid Glass Pill Bar: Shuffle / Repeat / Favorite
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .liquidGlass(shape = CircleShape, elevated = true)
                        .padding(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val shuffleInteraction = remember { MutableInteractionSource() }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .springPressScale(shuffleInteraction, 0.92f)
                            .then(
                                if (shuffle) {
                                    Modifier.liquidGlass(
                                        shape = CircleShape,
                                        selected = true,
                                        highlightTint = hardwareAccent
                                    )
                                } else {
                                    Modifier.clip(CircleShape)
                                }
                            )
                            .clickable(
                                interactionSource = shuffleInteraction,
                                indication = ripple(),
                                onClick = {
                                    haptics.tick()
                                    onToggleShuffle()
                                }
                            )
                            .testTag("shuffle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = s.shuffleDesc,
                            tint = if (shuffle) {
                                if (hardwareAccent != null) Color.White else colors.textStrong
                            } else {
                                colors.textMuted
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    val repeatInteraction = remember { MutableInteractionSource() }
                    val repeatActive = repeatMode != RepeatMode.OFF
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .springPressScale(repeatInteraction, 0.92f)
                            .then(
                                if (repeatActive) {
                                    Modifier.liquidGlass(
                                        shape = CircleShape,
                                        selected = true,
                                        highlightTint = hardwareAccent
                                    )
                                } else {
                                    Modifier.clip(CircleShape)
                                }
                            )
                            .clickable(
                                interactionSource = repeatInteraction,
                                indication = ripple(),
                                onClick = {
                                    haptics.tick()
                                    onCycleRepeat()
                                }
                            )
                            .testTag("repeat_button")
                    ) {
                        Icon(
                            imageVector = if (repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = s.repeatDesc,
                            tint = if (repeatActive) {
                                if (hardwareAccent != null) Color.White else colors.textStrong
                            } else {
                                colors.textMuted
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    val favInteraction = remember { MutableInteractionSource() }
                    val favScale by animateFloatAsState(
                        targetValue = if (activeTrack.isFavorite) 1.12f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "fav_pop"
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .springPressScale(favInteraction, 0.92f)
                            .then(
                                if (activeTrack.isFavorite) {
                                    Modifier.liquidGlass(
                                        shape = CircleShape,
                                        selected = true,
                                        highlightTint = hardwareAccent
                                    )
                                } else {
                                    Modifier.clip(CircleShape)
                                }
                            )
                            .clickable(
                                interactionSource = favInteraction,
                                indication = ripple(),
                                onClick = {
                                    haptics.tick()
                                    onToggleFavorite(activeTrack.id)
                                }
                            )
                            .testTag("player_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (activeTrack.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (activeTrack.isFavorite) s.removeFromFavorites else s.addToFavorites,
                            tint = if (activeTrack.isFavorite) {
                                if (hardwareAccent != null) Color.White else colors.textStrong
                            } else {
                                colors.textMuted
                            },
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer {
                                    scaleX = favScale
                                    scaleY = favScale
                                }
                        )
                    }
                }

                // Real-Time Vocal & Melody Separator Quick Pill Bar (Normal | No Vocals | Vocals Only)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .liquidGlass(shape = CircleShape, elevated = true)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val vocalModes = listOf(
                        Triple(VocalIsolationMode.NORMAL, s.vocalNormalChip, Icons.Rounded.MusicNote),
                        Triple(VocalIsolationMode.KARAOKE_INSTRUMENTAL, s.vocalInstrumentalChip, Icons.Rounded.MusicOff),
                        Triple(VocalIsolationMode.VOCAL_FOCUS, s.vocalFocusChip, Icons.Rounded.Mic)
                    )
                    vocalModes.forEach { (mode, label, icon) ->
                        val selected = vocalIsolationMode == mode
                        val modeInteraction = remember(mode) { MutableInteractionSource() }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .springPressScale(modeInteraction, 0.93f)
                                .then(
                                    if (selected) {
                                        Modifier.liquidGlass(
                                            shape = CircleShape,
                                            selected = true,
                                            highlightTint = hardwareAccent
                                        )
                                    } else {
                                        Modifier.clip(CircleShape)
                                    }
                                )
                                .clickable(
                                    interactionSource = modeInteraction,
                                    indication = ripple(),
                                    onClick = {
                                        haptics.tick()
                                        onSelectVocalMode(mode)
                                    }
                                )
                                .padding(horizontal = 6.dp)
                                .testTag("player_vocal_mode_${mode.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) {
                                    if (hardwareAccent != null) Color.White else colors.textStrong
                                } else {
                                    colors.textMuted
                                },
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) {
                                    if (hardwareAccent != null) Color.White else colors.textStrong
                                } else {
                                    colors.textMuted
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Unified 4-Action Matte-Glass Bottom Dock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .liquidGlass(shape = RoundedCornerShape(26.dp), elevated = true)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val hasLyrics = !activeTrack.syncedLyrics.isNullOrBlank() || !activeTrack.plainLyrics.isNullOrBlank()
            val eqActive = eqPreset != EqPreset.FLAT || abs(playbackRate - 1f) > 0.01f

            QuickDockButton(
                label = s.lyrics,
                icon = Icons.Rounded.Description,
                selected = hasLyrics,
                accentDotColor = hardwareAccent,
                textColor = if (hasLyrics) colors.textStrong else colors.textSecondary,
                onClick = onOpenLyrics,
                modifier = Modifier
                    .weight(1f)
                    .testTag("open_lyrics_button")
            )
            QuickDockButton(
                label = s.equalizer,
                icon = Icons.Rounded.Tune,
                selected = eqActive,
                accentDotColor = hardwareAccent,
                textColor = if (eqActive) colors.textStrong else colors.textSecondary,
                onClick = onOpenEqualizer,
                modifier = Modifier
                    .weight(1f)
                    .testTag("open_eq_button")
            )
            QuickDockButton(
                label = s.ringtoneShort,
                icon = Icons.Rounded.NotificationsActive,
                selected = false,
                accentDotColor = hardwareAccent,
                textColor = colors.textSecondary,
                onClick = onOpenRingtoneMaker,
                modifier = Modifier
                    .weight(1f)
                    .testTag("open_ringtone_button")
            )
            QuickDockButton(
                label = s.edit,
                icon = Icons.Rounded.Edit,
                selected = false,
                accentDotColor = hardwareAccent,
                textColor = colors.textSecondary,
                onClick = onOpenEditTrack,
                modifier = Modifier
                    .weight(1f)
                    .testTag("open_edit_track_button")
            )
        }

        // Up Next Queue (slim trigger bar only on mobile; inline list on tablet)
        if (upNextTracks.isNotEmpty()) {
            Spacer(modifier = Modifier.height(if (isFullScreen) 8.dp else 10.dp))
            if (!isFullScreen) {
                HorizontalDivider(color = colors.hairlineDivider)
                Spacer(modifier = Modifier.height(10.dp))
            }

            val queueHeaderInteraction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .then(
                        if (isFullScreen) {
                            Modifier
                                .springPressScale(queueHeaderInteraction, 0.98f)
                                .liquidGlass(shape = RoundedCornerShape(18.dp), elevated = true)
                                .clickable(
                                    interactionSource = queueHeaderInteraction,
                                    indication = ripple(),
                                    onClick = expandQueue
                                )
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                                .testTag("up_next_trigger_bar")
                        } else {
                            Modifier.padding(vertical = 2.dp)
                        }
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isFullScreen) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = null,
                            tint = colors.textStrong,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = if (manualQueueCount > 0) s.customQueueTitle else s.upNextTitle,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textStrong,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (manualQueueCount > 0) {
                        Text(
                            text = s.clearQueue,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textStrong,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    haptics.tap()
                                    onClearManualQueue()
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = s.tracksCount(upNextTracks.size),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        maxLines = 1,
                        softWrap = false,
                        color = colors.textMuted
                    )
                }
            }

            if (!isFullScreen) {
                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    upNextTracks.take(9).forEach { item ->
                        val rowInteraction = remember { MutableInteractionSource() }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .springPressScale(rowInteraction, 0.98f)
                                .liquidGlass(shape = RoundedCornerShape(18.dp))
                                .clickable(
                                    interactionSource = rowInteraction,
                                    indication = ripple(),
                                    onClick = {
                                        haptics.tap()
                                        onSelectTrack(item)
                                    }
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textStrong,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.artist,
                                    fontSize = 11.sp,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = formatDuration(item.durationSec),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = colors.textSubtle
                                )
                            }
                        }
                    }
                }
            }
        }
        } // end contentReveal Column
    } // end main verticalScroll Column

        // Continuous Draggable Up Next Drawer Overlay + Morphing Cover Header Strip
        val showQueueOverlay by remember { derivedStateOf { isFullScreen && queueProgress.value > 0.002f && upNextTracks.isNotEmpty() } }
        if (showQueueOverlay) {
            // Compact Top Now Playing Header Strip (anchored target slot for the morphing cover)
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp)
                    .graphicsLayer {
                        val q = queueProgress.value.coerceIn(0f, 1f)
                        alpha = ((q - 0.22f) / 0.58f).coerceIn(0f, 1f)
                        translationY = (1f - q) * 24.dp.toPx()
                    }
                    .liquidGlass(shape = RoundedCornerShape(24.dp), elevated = true)
                    .clickable(onClick = collapseQueue)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(ArtworkSize.SM.dp)
                        .onGloballyPositioned { coords ->
                            dockedThumbBoundsInRoot = coords.boundsInRoot()
                        }
                ) {
                    if (heroArtBoundsInRoot == null) {
                        TrackArtwork(
                            title = activeTrack.title,
                            coverFilePath = activeTrack.coverFilePath,
                            accentHue = activeTrack.accentHue,
                            size = ArtworkSize.SM,
                            isPlaying = isPlaying
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeTrack.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textStrong,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = activeTrack.artist,
                        fontSize = 11.sp,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val stripPlayInteraction = remember { MutableInteractionSource() }
                val stripPlayCorner by animateDpAsState(
                    targetValue = if (isPlaying) 13.dp else 21.dp,
                    animationSpec = if (reduceMotion) tween(140) else spring(
                        dampingRatio = 0.70f,
                        stiffness = 420f
                    ),
                    label = "strip_play_corner"
                )
                IconButton(
                    onClick = {
                        haptics.tap()
                        onTogglePlay()
                    },
                    interactionSource = stripPlayInteraction,
                    modifier = Modifier
                        .size(44.dp)
                        .springPressScale(stripPlayInteraction, 0.90f)
                        .clip(RoundedCornerShape(stripPlayCorner))
                        .background(colors.primaryBtnBg)
                ) {
                    ChunkyPlayPauseIcon(
                        isPlaying = isPlaying,
                        tint = colors.primaryBtnFg,
                        modifier = Modifier.size(22.dp)
                    )
                }

                val collapseQueueInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = collapseQueue,
                    interactionSource = collapseQueueInteraction,
                    modifier = Modifier
                        .size(42.dp)
                        .springPressScale(collapseQueueInteraction, 0.90f)
                        .liquidGlass(shape = CircleShape, elevated = true)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = s.close,
                        tint = colors.textStrong,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Floating Liquid Glass Up Next Drawer rising from bottom edge
            val drawerShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
            val drawerBgInteraction = remember { MutableInteractionSource() }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 82.dp)
                    .graphicsLayer {
                        val q = queueProgress.value.coerceIn(0f, 1f)
                        translationY = (1f - q) * queueTravelPx
                        alpha = (q * 2.4f).coerceIn(0.15f, 1f)
                    }
                    .shadow(
                        elevation = 18.dp,
                        shape = drawerShape,
                        ambientColor = Color.Black.copy(alpha = 0.45f),
                        spotColor = Color.Black.copy(alpha = 0.45f)
                    )
                    .liquidGlass(shape = drawerShape, elevated = true)
                    .background(colors.sheetBackground.copy(alpha = if (colors.isDark) 0.90f else 0.92f))
                    .clickable(
                        interactionSource = drawerBgInteraction,
                        indication = null,
                        onClick = {}
                    )
                    .nestedScroll(queueCollapseNestedScroll)
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(queueTravelPx) {
                            val tracker = VelocityTracker()
                            var cumulativeDy = 0f
                            detectVerticalDragGestures(
                                onDragStart = {
                                    tracker.resetTracking()
                                    cumulativeDy = 0f
                                    queueAnimJob?.cancel()
                                    queueAnimJob = null
                                    isQueueDragActive = true
                                    queueDragTarget = queueProgress.value
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    cumulativeDy += dragAmount
                                    tracker.addPosition(change.uptimeMillis, Offset(0f, cumulativeDy))
                                    change.consume()
                                    snapQueueByDelta(dragAmount)
                                },
                                onDragEnd = {
                                    val vy = tracker.calculateVelocity().y
                                    val currentQ = if (isQueueDragActive) queueDragTarget else queueProgress.value
                                    val stayOpen = when {
                                        vy > 380f -> false
                                        vy < -380f -> true
                                        else -> currentQ > 0.65f
                                    }
                                    haptics.tick()
                                    animateQueueTo(stayOpen, vy)
                                },
                                onDragCancel = {
                                    val currentQ = if (isQueueDragActive) queueDragTarget else queueProgress.value
                                    animateQueueTo(currentQ > 0.65f, 0f)
                                }
                            )
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 42.dp, height = 4.dp)
                                .clip(CircleShape)
                                .background(colors.handleBar)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (manualQueueCount > 0) s.customQueueTitle else s.upNextTitle,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textStrong
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (manualQueueCount > 0) {
                                Text(
                                    text = s.clearQueue,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textStrong,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            haptics.tap()
                                            onClearManualQueue()
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = s.tracksCount(upNextTracks.size),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = colors.textMuted
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(upNextTracks, key = { it.id }) { item ->
                        val rowInteraction = remember(item.id) { MutableInteractionSource() }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .springPressScale(rowInteraction, 0.98f)
                                .liquidGlass(shape = RoundedCornerShape(18.dp))
                                .clickable(
                                    interactionSource = rowInteraction,
                                    indication = ripple(),
                                    onClick = {
                                        haptics.tap()
                                        onSelectTrack(item)
                                    }
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrackArtwork(
                                title = item.title,
                                coverFilePath = item.coverFilePath,
                                accentHue = item.accentHue,
                                size = ArtworkSize.SM,
                                isPlaying = false
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textStrong,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.artist,
                                    fontSize = 11.sp,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = formatDuration(item.durationSec),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = colors.textSubtle
                                )
                            }
                        }
                    }
                }
            }

            // Single continuous floating cover artwork morphing 1:1 from Hero center -> Header corner thumbnail (above drawer)
            val startBounds = heroArtBoundsInRoot
            val endBounds = dockedThumbBoundsInRoot
            val rootTopLeft = rootBoundsInRoot?.topLeft ?: Offset.Zero
            if (startBounds != null && endBounds != null && startBounds.width > 1f) {
                val startLocal = startBounds.translate(-rootTopLeft)
                val endLocal = endBounds.translate(-rootTopLeft)
                val endScale = (endLocal.width / startLocal.width).coerceAtLeast(0.1f)
                val restScale = if (isPlaying) 1f else 0.93f

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        TrackArtwork(
                            title = activeTrack.title,
                            coverFilePath = activeTrack.coverFilePath,
                            accentHue = activeTrack.accentHue,
                            size = ArtworkSize.LG,
                            isPlaying = isPlaying,
                            modifier = Modifier.graphicsLayer {
                                val q = queueProgress.value.coerceIn(0f, 1f)
                                val easedPos = FastOutSlowInEasing.transform(q)
                                val cx = lerp(startLocal.center.x, endLocal.center.x, easedPos)
                                val cy = lerp(startLocal.center.y, endLocal.center.y, easedPos)
                                // Subtle swell lift at start of pull-up before smoothly shrinking into header corner
                                val swell = sin(PI * (q / 0.28f).coerceIn(0f, 1f)).toFloat() * 0.045f * (1f - q)
                                val s = lerp(restScale, endScale, easedPos) + swell
                                scaleX = s
                                scaleY = s
                                translationX = cx - startLocal.width / 2f
                                translationY = cy - startLocal.height / 2f
                                clip = true
                                shape = RoundedCornerShape(lerp(28f, 68f, q).dp)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtworkCarouselStage(
    activeTrack: TrackEntity,
    prevTrack: TrackEntity?,
    nextTrack: TrackEntity?,
    isPlaying: Boolean,
    reduceMotion: Boolean,
    neutralBackground: Boolean,
    hardwareAccent: Color? = null,
    heroArtAlphaProvider: () -> Float = { 1f },
    queueHaloFadeProvider: () -> Float = { 1f },
    onHeroArtPositioned: ((Rect) -> Unit)? = null,
    onNext: () -> Unit,
    onPrev: () -> Unit
) {
    val colors = LocalAppColors.current
    val haptics = LocalAppHaptics.current
    val scope = rememberCoroutineScope()

    val artScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.93f,
        animationSpec = if (reduceMotion) tween(200) else spring(
            dampingRatio = 0.78f,
            stiffness = 320f
        ),
        label = "artwork_scale"
    )

    val dragOffsetPx = remember { Animatable(0f) }
    var swipedToTrackId by remember { mutableStateOf<String?>(null) }

    // Synchronous land-detection: prevents ANY 1-frame jump or double-fade after swipe completes
    val swipedLanded = swipedToTrackId != null && swipedToTrackId == activeTrack.id
    val isAwaitingSwipeSwitch = swipedToTrackId != null && swipedToTrackId != activeTrack.id

    LaunchedEffect(activeTrack.id, swipedLanded) {
        if (dragOffsetPx.value != 0f && !isAwaitingSwipeSwitch) {
            dragOffsetPx.snapTo(0f)
        }
        if (swipedLanded) {
            swipedToTrackId = null
        }
    }

    LaunchedEffect(swipedToTrackId) {
        if (swipedToTrackId != null) {
            delay(480L)
            if (swipedToTrackId != null) {
                swipedToTrackId = null
                dragOffsetPx.snapTo(0f)
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(276.dp)
                .pointerInput(activeTrack.id, prevTrack?.id, nextTrack?.id) {
                    val widthPx = size.width.toFloat().coerceAtLeast(300f)
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { _, dragAmount ->
                            if (swipedToTrackId != null) return@detectHorizontalDragGestures
                            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                val nextVal = (dragOffsetPx.value + dragAmount).coerceIn(-widthPx, widthPx)
                                dragOffsetPx.snapTo(nextVal)
                            }
                        },
                        onDragEnd = {
                            if (swipedToTrackId != null) return@detectHorizontalDragGestures
                            val current = dragOffsetPx.value
                            val threshold = widthPx * 0.20f
                            scope.launch {
                                when {
                                    current < -threshold && nextTrack != null -> {
                                        haptics.tick()
                                        dragOffsetPx.animateTo(
                                            targetValue = -widthPx,
                                            animationSpec = tween(170, easing = FastOutSlowInEasing)
                                        )
                                        swipedToTrackId = nextTrack.id
                                        onNext()
                                    }
                                    current > threshold && prevTrack != null -> {
                                        haptics.tick()
                                        dragOffsetPx.animateTo(
                                            targetValue = widthPx,
                                            animationSpec = tween(170, easing = FastOutSlowInEasing)
                                        )
                                        swipedToTrackId = prevTrack.id
                                        onPrev()
                                    }
                                    else -> {
                                        dragOffsetPx.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        )
                                    }
                                }
                            }
                        },
                        onDragCancel = {
                            if (swipedToTrackId != null) return@detectHorizontalDragGestures
                            scope.launch {
                                dragOffsetPx.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        }
                    )
                }
        ) {
            val containerWidthPx = with(LocalDensity.current) { maxWidth.toPx().coerceAtLeast(320f) }
            val offset = if (swipedLanded) 0f else dragOffsetPx.value
            val swipeProgress = (offset / containerWidthPx).coerceIn(-1f, 1f)

            // Cover-adaptive frosted hardware halo behind artwork (monochrome when neutralBackground)
            if (!neutralBackground) {
                val haloColor = hardwareAccent ?: if (colors.isDark) Color.White else Color.White
                val haloAlpha = if (hardwareAccent != null) {
                    if (isPlaying) 0.30f else 0.16f
                } else {
                    if (colors.isDark) 0.08f else 0.65f
                }
                Box(
                    modifier = Modifier
                        .size(296.dp)
                        .graphicsLayer {
                            alpha = (if (isPlaying) 1f else 0.72f) *
                                (1f - abs(swipeProgress) * 0.45f) *
                                queueHaloFadeProvider().coerceIn(0f, 1f)
                        }
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    haloColor.copy(alpha = haloAlpha),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }

            // Incoming Prev Track (when swiping right) — exact 1.0x width spacing so it lands dead-center at 0px
            if (offset > 1f && prevTrack != null) {
                val p = abs(swipeProgress)
                TrackArtwork(
                    title = prevTrack.title,
                    coverFilePath = prevTrack.coverFilePath,
                    accentHue = prevTrack.accentHue,
                    size = ArtworkSize.LG,
                    isPlaying = false,
                    modifier = Modifier.graphicsLayer {
                        translationX = offset - containerWidthPx
                        val s = 0.86f + (artScale - 0.86f) * p
                        scaleX = s
                        scaleY = s
                        alpha = (0.45f + 0.55f * p).coerceIn(0f, 1f)
                    }
                )
            }

            // Incoming Next Track (when swiping left) — exact 1.0x width spacing so it lands dead-center at 0px
            if (offset < -1f && nextTrack != null) {
                val p = abs(swipeProgress)
                TrackArtwork(
                    title = nextTrack.title,
                    coverFilePath = nextTrack.coverFilePath,
                    accentHue = nextTrack.accentHue,
                    size = ArtworkSize.LG,
                    isPlaying = false,
                    modifier = Modifier.graphicsLayer {
                        translationX = offset + containerWidthPx
                        val s = 0.86f + (artScale - 0.86f) * p
                        scaleX = s
                        scaleY = s
                        alpha = (0.45f + 0.55f * p).coerceIn(0f, 1f)
                    }
                )
            }

            // Stationary anchor measuring exact hero artwork destination bounds for 1:1 morph
            Box(
                modifier = Modifier
                    .size(ArtworkSize.LG.dp)
                    .onGloballyPositioned { coords ->
                        onHeroArtPositioned?.invoke(coords.boundsInRoot())
                    }
            )

            // Current Active Artwork (skip crossfade/scale when landing directly from a swipe)
            if (!isAwaitingSwipeSwitch) {
                AnimatedContent(
                    targetState = activeTrack,
                    transitionSpec = {
                        if (swipedLanded || targetState.id == swipedToTrackId) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            (fadeIn(tween(200)) + scaleIn(
                                initialScale = 0.94f,
                                animationSpec = tween(220, easing = FastOutSlowInEasing)
                            )) togetherWith (fadeOut(tween(140)) + scaleOut(
                                targetScale = 0.94f,
                                animationSpec = tween(140)
                            ))
                        }
                    },
                    label = "artwork_switch"
                ) { track ->
                    TrackArtwork(
                        title = track.title,
                        coverFilePath = track.coverFilePath,
                        accentHue = track.accentHue,
                        size = ArtworkSize.LG,
                        isPlaying = isPlaying,
                        modifier = Modifier.graphicsLayer {
                            translationX = offset
                            val dragScale = 1f - abs(swipeProgress) * 0.12f
                            scaleX = artScale * dragScale
                            scaleY = artScale * dragScale
                            alpha = (heroArtAlphaProvider().coerceIn(0f, 1f)) * (1f - abs(swipeProgress) * 0.35f).coerceIn(0f, 1f)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveLyricPreviewBanner(
    parsedLyrics: List<SyncedLyricLine>,
    progressFlow: StateFlow<PlaybackProgress>,
    onClick: () -> Unit
) {
    val colors = LocalAppColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val progress by progressFlow.collectAsStateWithLifecycle()
    val currentTimeSec = progress.currentTimeSec
    val liveLyricLine = remember(parsedLyrics, currentTimeSec) {
        if (parsedLyrics.isEmpty()) return@remember null
        var current = parsedLyrics.first().text
        for (line in parsedLyrics) {
            if (line.timeSec <= currentTimeSec + 0.05) current = line.text
            else break
        }
        current
    }
    if (!liveLyricLine.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(12.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .springPressScale(interactionSource, 0.97f)
                .liquidGlass(shape = RoundedCornerShape(16.dp), elevated = true)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(),
                    onClick = onClick
                )
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("live_lyric_preview_pill")
        ) {
            Text(
                text = liveLyricLine,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textStrong,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SeekBarSection(
    fallbackDurationSec: Double,
    coverFilePath: String?,
    progressFlow: StateFlow<PlaybackProgress>,
    isPlaying: Boolean,
    isLiveRadio: Boolean = false,
    onSeek: (Double) -> Unit
) {
    val colors = LocalAppColors.current
    val s = LocalStrings.current
    val haptics = LocalAppHaptics.current
    val reduceMotion = LocalReduceMotion.current
    val progress by progressFlow.collectAsStateWithLifecycle()
    val effectiveDuration = if (progress.durationSec > 0.0) progress.durationSec else fallbackDurationSec
    val maxSec = max(1f, effectiveDuration.toFloat())
    val currentTimeSec = progress.currentTimeSec

    var isDragging by remember { mutableStateOf(false) }
    var dragValueSec by remember { mutableFloatStateOf(0f) }
    var lastTickBucket by remember { mutableIntStateOf(-1) }
    var showRemaining by remember { mutableStateOf(true) }

    val sliderValue = if (isDragging) {
        dragValueSec.coerceIn(0f, maxSec)
    } else {
        currentTimeSec.toFloat().coerceIn(0f, maxSec)
    }
    val displayedTimeSec = if (isDragging) dragValueSec.toDouble() else currentTimeSec
    val remainingSec = (effectiveDuration - displayedTimeSec).coerceAtLeast(0.0)
    val fraction = if (isLiveRadio) {
        if (isPlaying) 1f else 0.16f
    } else {
        (sliderValue / maxSec).coerceIn(0f, 1f)
    }

    val coverPalette = rememberCoverSeekBarPalette(
        coverFilePath = coverFilePath,
        isDark = colors.isDark
    )

    val capsuleHeight by animateDpAsState(
        targetValue = if (isDragging) 44.dp else 38.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "capsule_seek_height"
    )

    val liveAnim = rememberInfiniteTransition(label = "capsule_shimmer")
    val shimmerSweep = if (isPlaying && !reduceMotion) {
        liveAnim.animateFloat(
            initialValue = -0.25f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing)
            ),
            label = "capsule_shimmer_sweep"
        )
    } else null

    val textMeasurer = rememberTextMeasurer()
    val elapsedLabel = if (isLiveRadio) s.liveBadge else formatDuration(displayedTimeSec)
    val rightLabel = when {
        isLiveRadio -> "∞  LIVE"
        showRemaining -> "-${formatDuration(remainingSec)}"
        else -> formatDuration(effectiveDuration)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .height(48.dp)
        ) {
            val density = LocalDensity.current
            val trackWidthPx = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
            val capsuleHeightPx = with(density) { capsuleHeight.toPx().coerceAtLeast(1f) }
            val capsuleShape = CircleShape

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(capsuleHeight)
                    .shadow(
                        elevation = if (colors.isDark) 10.dp else 6.dp,
                        shape = capsuleShape,
                        ambientColor = coverPalette.startColor.copy(alpha = 0.25f),
                        spotColor = Color.Black.copy(alpha = 0.36f)
                    )
                    .clip(capsuleShape)
                    .then(
                        if (isLiveRadio) {
                            Modifier
                        } else {
                            Modifier
                                .semantics {
                                    progressBarRangeInfo = ProgressBarRangeInfo(sliderValue, 0f..maxSec)
                                    setProgress { targetValue ->
                                        onSeek(targetValue.coerceIn(0f, maxSec).toDouble())
                                        true
                                    }
                                }
                                .pointerInput(maxSec, showRemaining) {
                        val rightToggleZonePx = 50.dp.toPx()
                        fun xToFraction(x: Float, w: Float, h: Float): Float {
                            val span = (w - h).coerceAtLeast(1f)
                            return ((x - h * 0.5f) / span).coerceIn(0f, 1f)
                        }
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val downX = down.position.x
                            val downY = down.position.y
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val currentFracNow = (if (isDragging) dragValueSec else currentTimeSec.toFloat()) / maxSec
                            val inRightTimeToggle = downX >= w - rightToggleZonePx && currentFracNow < 0.80f
                            var didStartDrag = false
                            var dragTarget = xToFraction(downX, w, h) * maxSec

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    if (didStartDrag) {
                                        haptics.tick()
                                        val target = dragValueSec.toDouble()
                                        isDragging = false
                                        onSeek(target)
                                    } else if (inRightTimeToggle) {
                                        haptics.tick()
                                        showRemaining = !showRemaining
                                    } else {
                                        haptics.tick()
                                        onSeek(dragTarget.toDouble())
                                    }
                                    break
                                }
                                val dx = abs(change.position.x - downX)
                                val dy = abs(change.position.y - downY)
                                if (!didStartDrag && dy > viewConfiguration.touchSlop && dy > dx * 1.25f) {
                                    break
                                }
                                if (dx > viewConfiguration.touchSlop * 0.65f) {
                                    if (!didStartDrag) {
                                        didStartDrag = true
                                        isDragging = true
                                        dragTarget = xToFraction(change.position.x, w, h) * maxSec
                                        dragValueSec = dragTarget
                                        haptics.tick()
                                    }
                                    change.consume()
                                    dragTarget = xToFraction(change.position.x, w, h) * maxSec
                                    dragValueSec = dragTarget
                                    val bucket = (dragTarget / 4f).roundToInt()
                                    if (bucket != lastTickBucket) {
                                        lastTickBucket = bucket
                                        haptics.tick()
                                    }
                                }
                            }
                        }
                            }
                        }
                    )
                    .testTag("player_seek_slider")
            ) {
                val outerPath = remember { Path() }
                val fillPath = remember { Path() }
                val baseChannelColor = if (colors.isDark) Color(0xFF0D0D12) else Color(0xFFECEEF4)
                val endTintColor = coverPalette.trackTint
                val rimTop = colors.glassRimTop
                val rimBottom = colors.glassRimBottom
                val uncoveredLeftTextColor = colors.textStrong
                val uncoveredRightTextColor = colors.textMuted

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val centerY = h / 2f
                    val r = h / 2f
                    val corner = CornerRadius(r, r)

                    outerPath.reset()
                    outerPath.addRoundRect(RoundRect(0f, 0f, w, h, corner))

                    // Sculpted translucent channel tinted softly at the right edge by the album art
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                baseChannelColor,
                                baseChannelColor,
                                endTintColor.copy(alpha = if (colors.isDark) 0.90f else 0.72f)
                            )
                        ),
                        size = size,
                        cornerRadius = corner
                    )

                    // 0% starts as a crisp h x h circle; 100% fills smoothly edge-to-edge to w
                    val fillRightX = lerp(h, w, fraction).coerceIn(h, w)
                    val headX = (fillRightX - h * 0.36f).coerceIn(h * 0.56f, w - h * 0.36f)
                    val barAlpha = when {
                        isLiveRadio -> 0f
                        isDragging -> ((fraction - 0.005f) / 0.04f).coerceIn(0.35f, 1f)
                        else -> ((fraction - 0.015f) / 0.055f).coerceIn(0f, 1f)
                    }

                    clipPath(outerPath) {
                        // Soft colored ambient spill extending past the curved fill nose
                        val glowRadius = h * 1.45f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    coverPalette.endColor.copy(alpha = if (colors.isDark) 0.34f else 0.22f),
                                    Color.Transparent
                                ),
                                center = Offset(fillRightX - h * 0.12f, centerY),
                                radius = glowRadius
                            ),
                            radius = glowRadius,
                            center = Offset(fillRightX - h * 0.12f, centerY)
                        )

                        // Curved luminous cover-art gradient fill pill
                        fillPath.reset()
                        fillPath.addRoundRect(
                            RoundRect(
                                left = 0f,
                                top = 0f,
                                right = fillRightX,
                                bottom = h,
                                cornerRadius = corner
                            )
                        )
                        drawPath(
                            path = fillPath,
                            brush = Brush.horizontalGradient(
                                colors = listOf(coverPalette.startColor, coverPalette.endColor),
                                startX = 0f,
                                endX = fillRightX
                            )
                        )

                        // Subtle living glass shimmer + top catchlight inside filled fluid
                        clipPath(fillPath) {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.24f),
                                        Color.Transparent
                                    ),
                                    startY = 0f,
                                    endY = h * 0.48f
                                )
                            )
                            val sweepVal = shimmerSweep?.value
                            if (sweepVal != null && fillRightX > h) {
                                val bandCenter = fillRightX * sweepVal
                                val bandHalf = max(h * 0.9f, fillRightX * 0.22f)
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.20f),
                                            Color.Transparent
                                        ),
                                        startX = bandCenter - bandHalf,
                                        endX = bandCenter + bandHalf
                                    )
                                )
                            }
                        }

                        // Glowing vertical playhead pill (`|`) smoothly emerging as track progresses beyond 0%
                        val barW = if (isDragging) 3.8.dp.toPx() else 3.dp.toPx()
                        val barH = if (isDragging) h * 0.56f else h * 0.44f
                        if (barAlpha > 0.01f) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.52f * barAlpha),
                                        Color.Transparent
                                    ),
                                    center = Offset(headX, centerY),
                                    radius = barH * 0.85f
                                ),
                                radius = barH * 0.85f,
                                center = Offset(headX, centerY)
                            )
                            drawRoundRect(
                                color = Color.White.copy(alpha = barAlpha),
                                topLeft = Offset(headX - barW / 2f, centerY - barH / 2f),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                            )
                        }

                        // Embedded crisp monospace timestamps with automatic dual-clip contrast & collision-free right fade
                        val leftPad = 10.dp.toPx()
                        val rightPad = 13.dp.toPx()
                        val leftStyle = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.28f),
                                offset = Offset(0f, 1f),
                                blurRadius = 3f
                            )
                        )
                        val rightStyle = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        val leftLayout = textMeasurer.measure(elapsedLabel, leftStyle)
                        val rightLayout = textMeasurer.measure(rightLabel, rightStyle)

                        val leftTextX = if (fraction < 0.02f && leftLayout.size.width < h - 8.dp.toPx()) {
                            (h - leftLayout.size.width) / 2f
                        } else {
                            leftPad
                        }
                        val leftPos = Offset(leftTextX, centerY - leftLayout.size.height / 2f)
                        val rightPos = Offset(w - rightPad - rightLayout.size.width, centerY - rightLayout.size.height / 2f)

                        val rightLabelAlpha = if (barAlpha < 0.15f) {
                            1f
                        } else {
                            ((rightPos.x - 10.dp.toPx() - (headX + barW)) / 18.dp.toPx()).coerceIn(0f, 1f)
                        }

                        // Pass 1: uncovered glass channel text
                        drawText(leftLayout, color = uncoveredLeftTextColor, topLeft = leftPos)
                        if (rightLabelAlpha > 0.01f) {
                            drawText(
                                rightLayout,
                                color = uncoveredRightTextColor.copy(alpha = uncoveredRightTextColor.alpha * rightLabelAlpha),
                                topLeft = rightPos
                            )
                        }

                        // Pass 2: crisp luminous white text wherever covered by the gradient pill
                        clipRect(left = 0f, top = 0f, right = fillRightX, bottom = h) {
                            drawText(leftLayout, color = Color.White, topLeft = leftPos)
                            if (rightLabelAlpha > 0.01f) {
                                drawText(
                                    rightLayout,
                                    color = Color.White.copy(alpha = 0.92f * rightLabelAlpha),
                                    topLeft = rightPos
                                )
                            }
                        }
                    }

                    // Outer Liquid Glass 1dp specular bevel rim
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(rimTop, rimBottom)),
                        size = size,
                        cornerRadius = corner,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }

            // Floating Liquid Glass Scrubbing Lens Pill above capsule while dragging
            androidx.compose.animation.AnimatedVisibility(
                visible = isDragging,
                enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.78f),
                exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.78f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        val pillHalfPx = 28.dp.roundToPx()
                        val fillRightX = lerp(capsuleHeightPx, trackWidthPx, fraction).coerceIn(capsuleHeightPx, trackWidthPx)
                        val headX = (fillRightX - capsuleHeightPx * 0.36f)
                            .coerceIn(capsuleHeightPx * 0.56f, trackWidthPx - capsuleHeightPx * 0.36f)
                        val x = (headX - pillHalfPx)
                            .roundToInt()
                            .coerceIn(0, (trackWidthPx - pillHalfPx * 2).roundToInt().coerceAtLeast(0))
                        IntOffset(x, (-30).dp.roundToPx())
                    }
            ) {
                Box(
                    modifier = Modifier
                        .shadow(
                            elevation = 8.dp,
                            shape = CircleShape,
                            ambientColor = Color.Black.copy(alpha = 0.35f)
                        )
                        .liquidGlass(shape = CircleShape, elevated = true, selected = true)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = elapsedLabel,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textStrong
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomSleepTimerDialog(
    initialMinutes: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalAppColors.current
    val s = LocalStrings.current
    val haptics = LocalAppHaptics.current
    var minutes by remember { mutableIntStateOf(initialMinutes.coerceIn(1, 240)) }
    var textInput by remember { mutableStateOf(minutes.toString()) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .liquidGlass(shape = RoundedCornerShape(28.dp), elevated = true)
                .background(colors.modalBackground.copy(alpha = 0.94f), RoundedCornerShape(28.dp))
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .liquidGlass(shape = CircleShape, elevated = true, selected = true)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = colors.textStrong,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = s.customSleepTitle,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textStrong
                    )
                    Text(
                        text = s.customSleepHint,
                        fontSize = 11.sp,
                        color = colors.textMuted,
                        lineHeight = 16.sp
                    )
                }
            }

            // Stepper & numeric readout
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(-5 to "-5", -1 to "-1").forEach { (delta, label) ->
                        val interaction = remember { MutableInteractionSource() }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .springPressScale(interaction, 0.92f)
                                .liquidGlass(shape = RoundedCornerShape(14.dp), elevated = true)
                                .clickable(
                                    interactionSource = interaction,
                                    indication = ripple(),
                                    onClick = {
                                        haptics.tick()
                                        minutes = (minutes + delta).coerceIn(1, 240)
                                        textInput = minutes.toString()
                                    }
                                )
                        ) {
                            Text(
                                text = label,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textStrong
                            )
                        }
                    }

                    OutlinedTextField(
                        value = textInput,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(3)
                            textInput = digits
                            digits.toIntOrNull()?.let { parsed ->
                                minutes = parsed.coerceIn(1, 240)
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = colors.textStrong
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.textStrong,
                            unfocusedBorderColor = colors.glassBorder,
                            cursorColor = colors.textStrong
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.width(82.dp)
                    )

                    listOf(1 to "+1", 5 to "+5").forEach { (delta, label) ->
                        val interaction = remember { MutableInteractionSource() }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .springPressScale(interaction, 0.92f)
                                .liquidGlass(shape = RoundedCornerShape(14.dp), elevated = true)
                                .clickable(
                                    interactionSource = interaction,
                                    indication = ripple(),
                                    onClick = {
                                        haptics.tick()
                                        minutes = (minutes + delta).coerceIn(1, 240)
                                        textInput = minutes.toString()
                                    }
                                )
                        ) {
                            Text(
                                text = label,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textStrong
                            )
                        }
                    }
                }
            }

            // Quick custom preset chips
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(10, 20, 90, 120).forEach { presetMin ->
                        val selected = minutes == presetMin
                        val chipInteraction = remember { MutableInteractionSource() }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .springPressScale(chipInteraction, 0.94f)
                                .liquidGlass(shape = CircleShape, elevated = true, selected = selected)
                                .clickable(
                                    interactionSource = chipInteraction,
                                    indication = ripple(),
                                    onClick = {
                                        haptics.tap()
                                        minutes = presetMin
                                        textInput = presetMin.toString()
                                    }
                                )
                        ) {
                            Text(
                                text = "${presetMin}m",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) colors.textStrong else colors.textSecondary
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val cancelInteraction = remember { MutableInteractionSource() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .springPressScale(cancelInteraction, 0.95f)
                        .liquidGlass(shape = CircleShape, elevated = true)
                        .clickable(
                            interactionSource = cancelInteraction,
                            indication = ripple(),
                            onClick = {
                                haptics.tap()
                                onDismiss()
                            }
                        )
                ) {
                    Text(
                        text = s.cancel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textSecondary
                    )
                }

                val confirmInteraction = remember { MutableInteractionSource() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1.25f)
                        .height(46.dp)
                        .springPressScale(confirmInteraction, 0.95f)
                        .clip(CircleShape)
                        .background(colors.primaryBtnBg)
                        .clickable(
                            interactionSource = confirmInteraction,
                            indication = ripple(),
                            onClick = {
                                haptics.tap()
                                val finalMinutes = (textInput.toIntOrNull() ?: minutes).coerceIn(1, 240)
                                onConfirm(finalMinutes)
                            }
                        )
                        .testTag("custom_sleep_confirm_button")
                ) {
                    Text(
                        text = "${s.confirmSetTimer} ($minutes ${s.minutesUnit})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.primaryBtnFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleekSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    thumbColor: Color,
    activeTrackColor: Color,
    inactiveTrackColor: Color,
    modifier: Modifier = Modifier,
    coverFilePath: String? = null,
    isPlaying: Boolean = false,
    onValueChangeFinished: (() -> Unit)? = null
) {
    val colors = LocalAppColors.current
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val isDragged by interactionSource.collectIsDraggedAsState()
    val coverPalette = rememberCoverSeekBarPalette(
        coverFilePath = coverFilePath,
        isDark = colors.isDark
    )
    val trackHeight by animateDpAsState(
        targetValue = if (isDragged) 20.dp else 15.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "sleek_capsule_height"
    )
    val liveAnim = rememberInfiniteTransition(label = "sleek_capsule_shimmer")
    val shimmerSweep = if (isPlaying && !reduceMotion) {
        liveAnim.animateFloat(
            initialValue = -0.25f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing)
            ),
            label = "sleek_shimmer_sweep"
        )
    } else null

    Slider(
        value = value,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        valueRange = valueRange,
        interactionSource = interactionSource,
        thumb = {
            Box(modifier = Modifier.size(0.dp))
        },
        track = { sliderState ->
            val span = (sliderState.valueRange.endInclusive - sliderState.valueRange.start).coerceAtLeast(1e-4f)
            val fraction = ((sliderState.value - sliderState.valueRange.start) / span).coerceIn(0f, 1f)
            val rimTop = colors.glassRimTop
            val rimBottom = colors.glassRimBottom
            val outerPath = remember { Path() }
            val startCol = if (coverFilePath != null) coverPalette.startColor else activeTrackColor
            val endCol = if (coverFilePath != null) coverPalette.endColor else activeTrackColor.copy(alpha = 0.78f)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
            ) {
                val hPx = trackHeight.toPx()
                val topY = (size.height - hPx) / 2f
                val corner = CornerRadius(hPx / 2f, hPx / 2f)
                val fillW = if (fraction <= 0.001f) {
                    0f
                } else {
                    lerp(hPx, size.width, fraction).coerceIn(hPx, size.width)
                }

                outerPath.reset()
                outerPath.addRoundRect(RoundRect(0f, topY, size.width, topY + hPx, corner))

                drawRoundRect(
                    color = inactiveTrackColor,
                    topLeft = Offset(0f, topY),
                    size = Size(size.width, hPx),
                    cornerRadius = corner
                )
                clipPath(outerPath) {
                    if (fillW > 1f) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(listOf(startCol, endCol), endX = fillW),
                            topLeft = Offset(0f, topY),
                            size = Size(fillW, hPx),
                            cornerRadius = corner
                        )
                        val sweepVal = shimmerSweep?.value
                        if (sweepVal != null && fillW > hPx) {
                            val cx = fillW * sweepVal
                            val half = max(hPx, fillW * 0.22f)
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    listOf(Color.Transparent, Color.White.copy(alpha = 0.22f), Color.Transparent),
                                    startX = cx - half,
                                    endX = cx + half
                                ),
                                topLeft = Offset(0f, topY),
                                size = Size(fillW, hPx),
                                cornerRadius = corner
                            )
                        }
                    }
                }
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(rimTop, rimBottom)),
                    topLeft = Offset(0f, topY),
                    size = Size(size.width, hPx),
                    cornerRadius = corner,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        },
        modifier = modifier
    )
}

@Composable
private fun QuickDockButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accentDotColor: Color?,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val haptics = LocalAppHaptics.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(20.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 54.dp)
            .springPressScale(interactionSource, 0.93f)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = {
                    haptics.tap()
                    onClick()
                }
            )
            .padding(horizontal = 4.dp, vertical = 7.dp)
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(19.dp)
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .offset(x = 5.dp, y = (-2).dp)
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(accentDotColor ?: colors.textStrong)
                )
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MobileMiniPlayer(
    activeTrack: TrackEntity,
    isPlaying: Boolean,
    progressFlow: StateFlow<PlaybackProgress>,
    neutralBackground: Boolean = false,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onExpand: () -> Unit,
    onDragDelta: (Float) -> Unit = {},
    onDragEnd: (Float) -> Unit = {},
    artAlphaProvider: () -> Float = { 1f },
    onArtPositioned: ((Rect) -> Unit)? = null,
    onBarPositioned: ((Rect) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val haptics = LocalAppHaptics.current
    val reduceMotion = LocalReduceMotion.current
    val capsuleInteraction = remember { MutableInteractionSource() }
    val capsuleShape = RoundedCornerShape(26.dp)
    var miniNextKick by remember { mutableIntStateOf(0) }

    val coverPalette = rememberCoverSeekBarPalette(
        coverFilePath = activeTrack.coverFilePath,
        isDark = colors.isDark
    )
    val progressAccent = if (!neutralBackground && coverPalette.isChromatic) {
        coverPalette.startColor
    } else {
        colors.textStrong
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .onGloballyPositioned { coords ->
                    onBarPositioned?.invoke(coords.boundsInRoot())
                }
                .springPressScale(capsuleInteraction, 0.98f)
                .shadow(
                    elevation = if (colors.isDark) 16.dp else 12.dp,
                    shape = capsuleShape,
                    ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.50f else 0.16f),
                    spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.50f else 0.16f)
                )
                .liquidGlass(shape = capsuleShape, elevated = true)
                .background(
                    if (colors.isDark) Color(0xFF141418).copy(alpha = 0.78f)
                    else Color(0xFFF6F6FA).copy(alpha = 0.84f)
                )
                .pointerInput(Unit) {
                    val velocityTracker = VelocityTracker()
                    var cumulativeDy = 0f
                    detectVerticalDragGestures(
                        onDragStart = {
                            velocityTracker.resetTracking()
                            cumulativeDy = 0f
                        },
                        onVerticalDrag = { change, dragAmount ->
                            cumulativeDy += dragAmount
                            velocityTracker.addPosition(change.uptimeMillis, Offset(0f, cumulativeDy))
                            change.consume()
                            onDragDelta(dragAmount)
                        },
                        onDragEnd = {
                            val vy = velocityTracker.calculateVelocity().y
                            haptics.tick()
                            onDragEnd(vy)
                        },
                        onDragCancel = {
                            onDragEnd(0f)
                        }
                    )
                }
                .testTag("mobile_mini_player")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 62.dp)
                    .clickable(
                        interactionSource = capsuleInteraction,
                        indication = ripple(),
                        onClick = {
                            haptics.tap()
                            onExpand()
                        }
                    )
                    .padding(start = 12.dp, end = 10.dp, top = 7.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TrackArtwork(
                        title = activeTrack.title,
                        coverFilePath = activeTrack.coverFilePath,
                        accentHue = activeTrack.accentHue,
                        size = ArtworkSize.SM,
                        isPlaying = isPlaying,
                        modifier = Modifier
                            .onGloballyPositioned { coords ->
                                onArtPositioned?.invoke(coords.boundsInRoot())
                            }
                            .graphicsLayer { alpha = artAlphaProvider().coerceIn(0f, 1f) }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = activeTrack.title,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textStrong,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            MiniEqualizer(isPlaying = isPlaying, accentHue = activeTrack.accentHue)
                        }
                        Text(
                            text = activeTrack.artist,
                            fontSize = 11.sp,
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val playCorner by animateDpAsState(
                            targetValue = if (isPlaying) 14.dp else 22.dp,
                            animationSpec = if (reduceMotion) tween(140) else spring(
                                dampingRatio = 0.70f,
                                stiffness = 420f
                            ),
                            label = "mini_play_corner"
                        )
                        val miniPlayInteraction = remember { MutableInteractionSource() }
                        IconButton(
                            onClick = {
                                haptics.tap()
                                onTogglePlay()
                            },
                            interactionSource = miniPlayInteraction,
                            modifier = Modifier
                                .size(44.dp)
                                .springPressScale(miniPlayInteraction, 0.90f)
                                .clip(RoundedCornerShape(playCorner))
                                .background(colors.primaryBtnBg)
                                .testTag("mini_play_pause_button")
                        ) {
                            ChunkyPlayPauseIcon(
                                isPlaying = isPlaying,
                                tint = colors.primaryBtnFg,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        val miniNextInteraction = remember { MutableInteractionSource() }
                        IconButton(
                            onClick = {
                                miniNextKick++
                                haptics.tap()
                                onNext()
                            },
                            interactionSource = miniNextInteraction,
                            modifier = Modifier
                                .size(44.dp)
                                .springPressScale(miniNextInteraction, 0.90f)
                                .liquidGlass(shape = CircleShape, elevated = true)
                                .testTag("mini_next_button")
                        ) {
                            ChunkySkipNextIcon(
                                tint = colors.textStrong,
                                nudgeTrigger = miniNextKick,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                    }
                }
            }

            // Sleek crystal hairline progress bar with luminous tip inside capsule bottom edge
            MiniProgressLine(
                fallbackDurationSec = activeTrack.durationSec,
                progressFlow = progressFlow,
                isLiveRadio = activeTrack.isLiveRadio,
                isPlaying = isPlaying,
                accent = progressAccent,
                inactiveColor = colors.sliderInactive
            )
        }
    }
}

@Composable
private fun MiniProgressLine(
    fallbackDurationSec: Double,
    progressFlow: StateFlow<PlaybackProgress>,
    isLiveRadio: Boolean = false,
    isPlaying: Boolean = false,
    accent: Color,
    inactiveColor: Color
) {
    val progressState by progressFlow.collectAsStateWithLifecycle()
    val effectiveDuration = if (progressState.durationSec > 0.0) progressState.durationSec else fallbackDurationSec
    val ratio = when {
        isLiveRadio -> if (isPlaying) 1f else 0.16f
        effectiveDuration > 0.0 -> (progressState.currentTimeSec / effectiveDuration).toFloat().coerceIn(0f, 1f)
        else -> 0f
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 5.dp)
                .height(3.5.dp)
        ) {
            val h = size.height
            val corner = CornerRadius(h / 2f, h / 2f)
            drawRoundRect(
                color = inactiveColor,
                size = size,
                cornerRadius = corner
            )
            val fillW = (size.width * ratio).coerceIn(0f, size.width)
            if (fillW > 1f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(accent.copy(alpha = 0.78f), accent)
                    ),
                    size = Size(fillW, h),
                    cornerRadius = corner
                )
                drawCircle(
                    color = accent,
                    radius = h * 0.72f,
                    center = Offset(fillW.coerceIn(h, size.width), h / 2f)
                )
            }
        }
    }
}
