package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import coil.imageLoader
import coil.request.ImageRequest
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.AudioSpectrumHolder
import com.example.data.model.AppThemeMode
import com.example.data.model.LibraryTab
import com.example.ui.PlayerViewModel
import com.example.ui.components.ArtworkSize
import com.example.ui.components.EditTrackModal
import com.example.ui.components.EqualizerModal
import com.example.ui.components.LibraryControlsDrawer
import com.example.ui.components.LyricsModal
import com.example.ui.components.MobileMiniPlayer
import com.example.ui.components.PlayerStage
import com.example.ui.components.RingtoneMakerModal
import com.example.ui.components.SettingsModal
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackListPanel
import com.example.ui.components.resolveCoverModel
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
import com.example.ui.components.LocalAppHaptics
import com.example.ui.components.LocalReduceMotion
import com.example.ui.components.liquidGlass
import com.example.ui.components.rememberAppHaptics
import com.example.ui.components.springPressScale
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.ToMusicTheme
import com.example.ui.theme.resolveIsDarkTheme

class MainActivity : ComponentActivity() {
    private var externalAudioRequest by mutableStateOf<Pair<Long, Uri>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            dispatchIncomingAudioIntent(intent)
        }
        setContent {
            val viewModel: PlayerViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val isDark = resolveIsDarkTheme(state.themeMode)

            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                )
                onDispose {}
            }

            ToMusicTheme(
                themeMode = state.themeMode,
                language = state.appLanguage
            ) {
                val appHaptics = rememberAppHaptics(enabled = state.touchFeedbackEnabled)
                CompositionLocalProvider(
                    LocalAppHaptics provides appHaptics,
                    LocalReduceMotion provides state.reduceMotion
                ) {
                    ToMusicApp(
                        viewModel = viewModel,
                        externalAudioRequest = externalAudioRequest,
                        onConsumeExternalAudio = { externalAudioRequest = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        dispatchIncomingAudioIntent(intent)
    }

    private fun dispatchIncomingAudioIntent(incoming: Intent?) {
        val uri = extractExternalAudioUri(incoming) ?: return
        externalAudioRequest = System.nanoTime() to uri
    }

    private fun extractExternalAudioUri(incoming: Intent?): Uri? {
        if (incoming == null) return null
        return when (incoming.action) {
            Intent.ACTION_VIEW -> incoming.data ?: incoming.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            Intent.ACTION_SEND -> {
                IntentCompat.getParcelableExtra(incoming, Intent.EXTRA_STREAM, Uri::class.java)
                    ?: incoming.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            }
            else -> null
        }
    }
}

@Composable
fun ToMusicApp(
    viewModel: PlayerViewModel,
    externalAudioRequest: Pair<Long, Uri>? = null,
    onConsumeExternalAudio: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalAppColors.current
    val s = LocalStrings.current
    val haptics = LocalAppHaptics.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val audioPermission = remember { viewModel.requiredAudioPermission() }
    var askedPermissionOnce by remember { mutableStateOf(false) }
    var isControlsExpanded by remember { mutableStateOf(false) }
    var isAppInForeground by remember { mutableStateOf(true) }
    var isTwoPaneLayout by remember { mutableStateOf(false) }

    LaunchedEffect(externalAudioRequest) {
        val request = externalAudioRequest ?: return@LaunchedEffect
        viewModel.openExternalAudioUri(
            uri = request.second,
            expandPlayerSheet = !isTwoPaneLayout
        )
        onConsumeExternalAudio()
    }

    // Runtime permission launcher for audio discovery + optional notification permission (API 33+)
    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val audioGranted = results[audioPermission]
            ?: (ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED)
        viewModel.onAudioPermissionResult(audioGranted)
    }

    val requestAudioAccess: () -> Unit = {
        val activity = context as? ComponentActivity
        val alreadyDeniedPermanently = askedPermissionOnce &&
            activity != null &&
            ContextCompat.checkSelfPermission(context, audioPermission) != PackageManager.PERMISSION_GRANTED &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, audioPermission)

        if (alreadyDeniedPermanently) {
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null)
                    )
                )
            }
        } else {
            askedPermissionOnce = true
            val perms = buildList {
                add(audioPermission)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            permissionsLauncher.launch(perms.toTypedArray())
        }
    }

    // Request permissions on launch if missing, or immediately scan device music
    LaunchedEffect(Unit) {
        val audioGranted = ContextCompat.checkSelfPermission(
            context,
            audioPermission
        ) == PackageManager.PERMISSION_GRANTED
        if (audioGranted) {
            viewModel.onAudioPermissionResult(true)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                permissionsLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
            }
        } else {
            askedPermissionOnce = true
            val perms = buildList {
                add(audioPermission)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            permissionsLauncher.launch(perms.toTypedArray())
        }
    }

    // Auto-sync on resume + gate audio spectrum FFT on foreground visibility
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> isAppInForeground = true
                Lifecycle.Event.ON_STOP -> isAppInForeground = false
                Lifecycle.Event.ON_RESUME -> viewModel.onPermissionCheckOrResume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            AudioSpectrumHolder.isAnalysisEnabled = false
            AudioSpectrumHolder.clear()
        }
    }

    // Fallback SAF multi-file audio + ZIP picker (only triggered from Settings or empty-state fallback)
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importFiles(uris)
        }
    }

    val openAudioPicker: () -> Unit = {
        filePickerLauncher.launch(
            arrayOf("audio/*", "application/zip", "application/x-zip-compressed")
        )
    }

    // Handle back press cleanly across overlays, drill-down views, and library tabs
    BackHandler(
        enabled = state.showSettingsModal ||
            state.isMobileSheetOpen ||
            state.selectedAlbum != null ||
            state.selectedArtist != null ||
            state.isSelectionMode ||
            isControlsExpanded ||
            state.searchQuery.isNotEmpty() ||
            state.libraryTab != LibraryTab.ALL
    ) {
        when {
            state.showSettingsModal -> viewModel.closeSettingsModal()
            state.isMobileSheetOpen -> viewModel.setMobileSheetOpen(false)
            state.isSelectionMode -> viewModel.exitSelectionMode()
            state.selectedAlbum != null -> viewModel.selectAlbum(null)
            state.selectedArtist != null -> viewModel.selectArtist(null)
            state.searchQuery.isNotEmpty() -> {
                viewModel.setSearchQuery("")
                isControlsExpanded = false
            }
            isControlsExpanded -> isControlsExpanded = false
            state.libraryTab != LibraryTab.ALL -> viewModel.setLibraryTab(LibraryTab.ALL)
        }
    }

    val scope = rememberCoroutineScope()
    val reduceMotion = LocalReduceMotion.current
    val libraryTabs = remember { LibraryTab.entries }
    val contentPagerState = rememberPagerState(
        initialPage = state.libraryTab.ordinal,
        pageCount = { libraryTabs.size }
    )
    LaunchedEffect(state.libraryTab, reduceMotion) {
        val targetPage = state.libraryTab.ordinal
        if (contentPagerState.currentPage != targetPage) {
            if (reduceMotion) {
                contentPagerState.scrollToPage(targetPage)
            } else {
                contentPagerState.animateScrollToPage(
                    page = targetPage,
                    animationSpec = spring(
                        dampingRatio = 0.84f,
                        stiffness = 380f
                    )
                )
            }
        }
    }
    LaunchedEffect(contentPagerState.settledPage) {
        val settledTab = libraryTabs.getOrElse(contentPagerState.settledPage) { LibraryTab.ALL }
        if (settledTab != state.libraryTab) {
            viewModel.setLibraryTab(settledTab)
        }
    }
    val expandProgress = remember { Animatable(if (state.isMobileSheetOpen) 1f else 0f) }

    var rootTopLeft by remember { mutableStateOf(Offset.Zero) }
    var miniArtRect by remember { mutableStateOf<Rect?>(null) }
    var miniBarRect by remember { mutableStateOf<Rect?>(null) }
    var heroArtRect by remember { mutableStateOf<Rect?>(null) }
    var skipNextEffectAnimation by remember { mutableStateOf(false) }
    var isUserDraggingSheet by remember { mutableStateOf(false) }
    var isSettlingSheet by remember { mutableStateOf(false) }
    var dragTargetProgress by remember { mutableFloatStateOf(if (state.isMobileSheetOpen) 1f else 0f) }
    var sheetSettleJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(state.isMobileSheetOpen, state.activeTrack == null, reduceMotion) {
        val target = if (state.isMobileSheetOpen && state.activeTrack != null) 1f else 0f
        if (skipNextEffectAnimation) {
            skipNextEffectAnimation = false
            return@LaunchedEffect
        }
        isUserDraggingSheet = false
        sheetSettleJob?.cancel()
        sheetSettleJob = null
        isSettlingSheet = false
        dragTargetProgress = target
        if (kotlin.math.abs(expandProgress.value - target) > 0.002f) {
            isSettlingSheet = true
            try {
                expandProgress.animateTo(
                    targetValue = target,
                    animationSpec = when {
                        reduceMotion -> tween(150)
                        target == 0f -> spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = 400f
                        )
                        else -> spring(
                            dampingRatio = 0.90f,
                            stiffness = 350f
                        )
                    }
                )
            } finally {
                isSettlingSheet = false
            }
        }
        if (target == 0f && expandProgress.value != 0f) {
            expandProgress.snapTo(0f)
        } else if (target == 1f && expandProgress.value != 1f) {
            expandProgress.snapTo(1f)
        }
    }

    // Watchdog: guarantees sheet never stays frozen mid-air if gesture coroutine is cancelled
    LaunchedEffect(
        isUserDraggingSheet,
        isSettlingSheet,
        expandProgress.isRunning,
        state.isMobileSheetOpen,
        state.activeTrack == null,
        reduceMotion
    ) {
        if (isUserDraggingSheet || isSettlingSheet || expandProgress.isRunning) return@LaunchedEffect
        val target = if (state.isMobileSheetOpen && state.activeTrack != null) 1f else 0f
        if (kotlin.math.abs(expandProgress.value - target) > 0.002f) {
            delay(28L)
            if (!isUserDraggingSheet && !isSettlingSheet && !expandProgress.isRunning &&
                kotlin.math.abs(expandProgress.value - target) > 0.002f
            ) {
                isSettlingSheet = true
                try {
                    expandProgress.animateTo(
                        targetValue = target,
                        animationSpec = if (reduceMotion) tween(140) else spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = 420f
                        )
                    )
                    expandProgress.snapTo(target)
                } finally {
                    isSettlingSheet = false
                }
            }
        }
    }

    val isSheetExpandedEnough by remember { derivedStateOf { expandProgress.value > 0.01f } }
    val isVisualizerVisible = isAppInForeground &&
        state.isPlaying &&
        (state.isMobileSheetOpen || isSheetExpandedEnough || state.showLyricsModal || isTwoPaneLayout)
    LaunchedEffect(isVisualizerVisible) {
        AudioSpectrumHolder.isAnalysisEnabled = isVisualizerVisible
        if (!isVisualizerVisible) {
            AudioSpectrumHolder.clear()
        }
    }

    val preloadDensity = LocalDensity.current
    LaunchedEffect(state.activeTrack?.coverFilePath, preloadDensity) {
        val model = resolveCoverModel(state.activeTrack?.coverFilePath) ?: return@LaunchedEffect
        val lgPx = with(preloadDensity) { ArtworkSize.LG.dp.roundToPx().coerceAtLeast(64) }
        context.imageLoader.enqueue(
            ImageRequest.Builder(context)
                .data(model)
                .size(lgPx, lgPx)
                .allowHardware(true)
                .build()
        )
    }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { _ ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .onGloballyPositioned { coords ->
                    rootTopLeft = coords.boundsInRoot().topLeft
                }
        ) {
            val density = LocalDensity.current
            val screenHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
            val dragSpanPx = with(density) { (maxHeight - 72.dp).toPx().coerceAtLeast(160f) }

            val snapSheetByDelta: (Float) -> Unit = { dy ->
                sheetSettleJob?.cancel()
                sheetSettleJob = null
                isSettlingSheet = false
                val base = if (isUserDraggingSheet) dragTargetProgress else expandProgress.value
                val next = (base - dy / dragSpanPx).coerceIn(0f, 1f)
                isUserDraggingSheet = true
                dragTargetProgress = next
                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    if (isUserDraggingSheet) {
                        expandProgress.snapTo(dragTargetProgress)
                    }
                }
            }

            val settlePlayerSheet: (Boolean, Float) -> Unit = { expand, velocityPx ->
                isUserDraggingSheet = false
                val target = if (expand) 1f else 0f
                dragTargetProgress = target
                if (state.isMobileSheetOpen != expand) {
                    skipNextEffectAnimation = true
                    viewModel.setMobileSheetOpen(expand)
                }
                sheetSettleJob?.cancel()
                isSettlingSheet = true
                sheetSettleJob = scope.launch {
                    try {
                        expandProgress.animateTo(
                            targetValue = target,
                            animationSpec = when {
                                reduceMotion -> tween(150)
                                !expand -> spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = 460f
                                )
                                else -> spring(dampingRatio = 0.90f, stiffness = 430f)
                            },
                            initialVelocity = (-velocityPx / dragSpanPx).coerceIn(-8f, 8f)
                        )
                        expandProgress.snapTo(target)
                    } finally {
                        isSettlingSheet = false
                    }
                }
            }

            val collapseNestedScroll = remember(dragSpanPx, reduceMotion) {
                object : NestedScrollConnection {
                    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                        if (source == NestedScrollSource.UserInput &&
                            (expandProgress.value < 0.999f || isUserDraggingSheet)
                        ) {
                            snapSheetByDelta(available.y)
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
                            snapSheetByDelta(available.y)
                            return Offset(0f, available.y)
                        }
                        return Offset.Zero
                    }

                    override suspend fun onPreFling(available: Velocity): Velocity {
                        if (expandProgress.value < 0.999f || isUserDraggingSheet) {
                            val currentP = if (isUserDraggingSheet) dragTargetProgress else expandProgress.value
                            val shouldExpand = when {
                                available.y > 420f -> false
                                available.y < -420f -> true
                                else -> currentP > 0.72f
                            }
                            haptics.tick()
                            settlePlayerSheet(shouldExpand, available.y)
                            return available
                        }
                        return Velocity.Zero
                    }

                    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                        if (isUserDraggingSheet ||
                            (!isSettlingSheet && expandProgress.value > 0.002f && expandProgress.value < 0.998f)
                        ) {
                            val currentP = if (isUserDraggingSheet) dragTargetProgress else expandProgress.value
                            val shouldExpand = when {
                                available.y > 420f -> false
                                available.y < -420f -> true
                                else -> currentP > 0.72f
                            }
                            settlePlayerSheet(shouldExpand, available.y)
                        }
                        return Velocity.Zero
                    }
                }
            }

            // Pure monochrome Liquid Glass specular sheen (no colored/purple glow)
            if (!state.neutralBackground) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = colors.ambientOrbAlpha),
                                    Color.Transparent
                                ),
                                center = Offset(240f, 160f),
                                radius = 980f
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(360.dp)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = colors.secondaryOrbAlpha),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = expandProgress.value.coerceIn(0f, 1f)
                        if (p > 0.001f) {
                            val scale = 1f - 0.045f * p
                            scaleX = scale
                            scaleY = scale
                            alpha = (1f - 0.42f * p).coerceIn(0.35f, 1f)
                            compositingStrategy = CompositingStrategy.Offscreen
                        } else {
                            scaleX = 1f
                            scaleY = 1f
                            alpha = 1f
                        }
                    }
                    .statusBarsPadding()
            ) {
                // Ultra-clean Compact Native Top Bar (Brand + Sliding 2-Slot Library Capsule + Controls Toggle)
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .padding(horizontal = 14.dp)
                ) {
                    val capsuleWidth = (maxWidth * 0.50f).coerceIn(168.dp, 224.dp)
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = s.brandName,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textStrong,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            AnimatedVisibility(visible = state.isScanningDevice) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(colors.glassSurfaceElevated)
                                        .padding(horizontal = 7.dp, vertical = 4.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(11.dp),
                                        strokeWidth = 1.8.dp,
                                        color = colors.accentSkyText
                                    )
                                    Text(
                                        text = s.scanningLibrary,
                                        fontSize = 10.sp,
                                        color = colors.textMuted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        SlidingLibraryCapsule(
                            tabs = libraryTabs,
                            currentPage = contentPagerState.currentPage,
                            currentPageOffsetFraction = contentPagerState.currentPageOffsetFraction,
                            onSelectTab = { tab ->
                                haptics.tick()
                                viewModel.setLibraryTab(tab)
                            },
                            modifier = Modifier.width(capsuleWidth)
                        )

                        val controlsInteraction = remember { MutableInteractionSource() }
                        val hasSearchFilter = state.searchQuery.isNotEmpty()
                        IconButton(
                            onClick = {
                                haptics.tap()
                                isControlsExpanded = !isControlsExpanded
                            },
                            interactionSource = controlsInteraction,
                            modifier = Modifier
                                .size(40.dp)
                                .springPressScale(controlsInteraction, 0.90f)
                                .liquidGlass(
                                    shape = CircleShape,
                                    elevated = true,
                                    selected = isControlsExpanded || hasSearchFilter
                                )
                                .testTag("library_controls_toggle")
                        ) {
                            AnimatedContent(
                                targetState = isControlsExpanded,
                                transitionSpec = {
                                    (fadeIn(tween(150)) + scaleIn(initialScale = 0.8f)) togetherWith
                                        (fadeOut(tween(110)) + scaleOut(targetScale = 0.8f))
                                },
                                label = "controls_toggle_icon"
                            ) { expanded ->
                                Icon(
                                    imageVector = if (expanded) Icons.Rounded.Close else Icons.Rounded.Tune,
                                    contentDescription = s.libraryControlsDesc,
                                    tint = if (expanded || hasSearchFilter) colors.textStrong else colors.textSecondary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }

                // Adaptive Full-Screen Content (Compact Edge-to-Edge Phone vs Two-Pane Tablet)
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val isTwoPane = maxWidth >= 840.dp
                    isTwoPaneLayout = isTwoPane

                    if (state.isInitialLoading) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(if (isTwoPane) 16.dp else 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1.15f)
                                    .fillMaxHeight()
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                repeat(5) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(58.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(colors.glassSurfaceElevated)
                                    )
                                }
                            }
                            if (isTwoPane) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(26.dp))
                                        .background(colors.glassSurface)
                                )
                            }
                        }
                    } else if (isTwoPane) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .navigationBarsPadding(),
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1.15f)
                                    .fillMaxHeight()
                                    .liquidGlass(shape = RoundedCornerShape(28.dp), elevated = true)
                            ) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    LibraryControlsDrawer(
                                        visible = isControlsExpanded,
                                        searchQuery = state.searchQuery,
                                        sortMode = state.sortMode,
                                        libraryTab = state.libraryTab,
                                        selectedAlbum = state.selectedAlbum,
                                        selectedArtist = state.selectedArtist,
                                        totalTrackCount = state.allTracks.size,
                                        onSearchChange = viewModel::setSearchQuery,
                                        onSortChange = viewModel::setSortMode,
                                        onOpenSettings = viewModel::openSettingsModal
                                    )
                                    HorizontalPager(
                                        state = contentPagerState,
                                        beyondViewportPageCount = 1,
                                        userScrollEnabled = !state.isSelectionMode,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                    ) { page ->
                                        val tab = libraryTabs[page]
                                        val pageOffset = ((contentPagerState.currentPage - page) + contentPagerState.currentPageOffsetFraction)
                                            .coerceIn(-1f, 1f)
                                        val pageModifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                val absOff = kotlin.math.abs(pageOffset)
                                                val scale = lerp(1f, 0.96f, absOff)
                                                scaleX = scale
                                                scaleY = scale
                                                alpha = lerp(1f, 0.55f, absOff)
                                            }
                                        TrackListPanel(
                                            allTracks = state.allTracks,
                                            tracks = state.tracksByTab[tab].orEmpty(),
                                            albumGroups = state.albumGroups,
                                            artistGroups = state.artistGroups,
                                            activeTrackId = state.activeTrack?.id,
                                            isPlaying = state.isPlaying,
                                            libraryTab = tab,
                                            selectedAlbum = state.selectedAlbum,
                                            selectedArtist = state.selectedArtist,
                                            searchQuery = state.searchQuery,
                                            sortMode = state.sortMode,
                                            isSelectionMode = state.isSelectionMode,
                                            selectedIds = state.selectedIds,
                                            jumpSignal = if (tab == LibraryTab.ALL) state.jumpSignal else 0,
                                            isImporting = state.isImporting,
                                            hasAudioPermission = state.hasAudioPermission,
                                            listBottomPadding = if (state.activeTrack != null && !state.isSelectionMode) 76.dp else 16.dp,
                                            onLibraryTabChange = viewModel::setLibraryTab,
                                            onSelectAlbum = viewModel::selectAlbum,
                                            onSelectArtist = viewModel::selectArtist,
                                            onPlayCollection = viewModel::playCollection,
                                            onSearchChange = viewModel::setSearchQuery,
                                            onToggleFavorite = viewModel::toggleFavorite,
                                            onSelectTrack = { viewModel.loadAndPlayTrack(it, true) },
                                            onEnterSelectionWithTrack = viewModel::enterSelectionWithTrack,
                                            onExitSelectionMode = viewModel::exitSelectionMode,
                                            onToggleTrackSelection = viewModel::toggleTrackSelection,
                                            onSelectAllFiltered = viewModel::selectAllFiltered,
                                            onClearSelection = viewModel::clearSelection,
                                            onBulkDelete = viewModel::bulkDelete,
                                            onBulkQueue = viewModel::bulkQueue,
                                            onPlayNextInQueue = viewModel::playNextInQueue,
                                            onAddTrackToQueue = viewModel::addTrackToQueue,
                                            onShowNotice = viewModel::showNotice,
                                            onOpenTrackLyrics = { viewModel.openLyricsModal(it) },
                                            onOpenTrackRingtone = { viewModel.openRingtoneModal(it) },
                                            onOpenTrackEdit = { viewModel.openEditModal(it) },
                                            onRequestAudioPermission = requestAudioAccess,
                                            onTriggerAddFiles = openAudioPicker,
                                            onLoadStarterTracks = viewModel::loadStarterTracks,
                                            modifier = pageModifier
                                        )
                                    }
                                }

                                if (state.activeTrack != null && !state.isSelectionMode) {
                                    val desktopJumpInteraction = remember { MutableInteractionSource() }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(16.dp)
                                            .heightIn(min = 42.dp)
                                            .springPressScale(desktopJumpInteraction, 0.94f)
                                            .liquidGlass(shape = CircleShape, elevated = true)
                                            .clickable(
                                                interactionSource = desktopJumpInteraction,
                                                indication = ripple(),
                                                onClick = {
                                                    haptics.tap()
                                                    viewModel.jumpToActive()
                                                }
                                            )
                                            .padding(horizontal = 14.dp, vertical = 9.dp)
                                            .testTag("desktop_jump_to_active_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MyLocation,
                                            contentDescription = s.jumpToActiveDesc,
                                            tint = colors.textStrong,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = s.activeTrackPill,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textStrong
                                        )
                                    }
                                }
                            }

                            PlayerStage(
                                activeTrack = state.activeTrack,
                                prevTrack = state.prevTrack,
                                nextTrack = state.nextTrack,
                                isPlaying = state.isPlaying,
                                progressFlow = viewModel.playbackProgressFlow,
                                volume = state.volume,
                                shuffle = state.shuffle,
                                repeatMode = state.repeatMode,
                                sleepMinutesLeft = state.sleepMinutesLeft,
                                eqPreset = state.eqPreset,
                                playbackRate = state.playbackRate,
                                fastScrubSpeed = state.fastScrubSpeed,
                                holdScrubDirection = state.holdScrubDirection,
                                upNextTracks = state.upNextTracks,
                                manualQueueCount = state.manualQueueIds.size,
                                neutralBackground = state.neutralBackground,
                                onTogglePlay = viewModel::togglePlay,
                                onNext = { viewModel.handlePlayNext(false) },
                                onPrev = viewModel::handlePlayPrev,
                                onStartFastForward = viewModel::startHoldFastForward,
                                onStartRewind = viewModel::startHoldRewind,
                                onStopHoldScrub = viewModel::stopHoldScrub,
                                onSeek = viewModel::seekTo,
                                onVolumeChange = viewModel::setVolume,
                                onToggleShuffle = viewModel::toggleShuffle,
                                onCycleRepeat = viewModel::cycleRepeatMode,
                                onSetSleepTimer = viewModel::setSleepTimer,
                                onSelectTrack = { viewModel.loadAndPlayTrack(it, true) },
                                onClearManualQueue = viewModel::clearManualQueue,
                                onJumpToActiveInList = viewModel::jumpToActive,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onOpenLyrics = { viewModel.openLyricsModal(state.activeTrack?.id) },
                                onOpenRingtoneMaker = { viewModel.openRingtoneModal(state.activeTrack?.id) },
                                onOpenEqualizer = viewModel::openEqModal,
                                onOpenEditTrack = { viewModel.openEditModal(state.activeTrack?.id) },
                                isFullScreen = false,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    } else {
                        // Full-Screen Edge-to-Edge Phone Layout
                        val showMiniPlayer = state.activeTrack != null && !state.isSelectionMode
                        Box(modifier = Modifier.fillMaxSize()) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                LibraryControlsDrawer(
                                    visible = isControlsExpanded,
                                    searchQuery = state.searchQuery,
                                    sortMode = state.sortMode,
                                    libraryTab = state.libraryTab,
                                    selectedAlbum = state.selectedAlbum,
                                    selectedArtist = state.selectedArtist,
                                    totalTrackCount = state.allTracks.size,
                                    onSearchChange = viewModel::setSearchQuery,
                                    onSortChange = viewModel::setSortMode,
                                    onOpenSettings = viewModel::openSettingsModal
                                )
                                HorizontalPager(
                                    state = contentPagerState,
                                    beyondViewportPageCount = 1,
                                    userScrollEnabled = !state.isSelectionMode,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                ) { page ->
                                    val tab = libraryTabs[page]
                                    val pageOffset = ((contentPagerState.currentPage - page) + contentPagerState.currentPageOffsetFraction)
                                        .coerceIn(-1f, 1f)
                                    val pageModifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            val absOff = kotlin.math.abs(pageOffset)
                                            val scale = lerp(1f, 0.96f, absOff)
                                            scaleX = scale
                                            scaleY = scale
                                            alpha = lerp(1f, 0.55f, absOff)
                                        }
                                    TrackListPanel(
                                        allTracks = state.allTracks,
                                        tracks = state.tracksByTab[tab].orEmpty(),
                                        albumGroups = state.albumGroups,
                                        artistGroups = state.artistGroups,
                                        activeTrackId = state.activeTrack?.id,
                                        isPlaying = state.isPlaying,
                                        libraryTab = tab,
                                        selectedAlbum = state.selectedAlbum,
                                        selectedArtist = state.selectedArtist,
                                        searchQuery = state.searchQuery,
                                        sortMode = state.sortMode,
                                        isSelectionMode = state.isSelectionMode,
                                        selectedIds = state.selectedIds,
                                        jumpSignal = if (tab == LibraryTab.ALL) state.jumpSignal else 0,
                                        isImporting = state.isImporting,
                                        hasAudioPermission = state.hasAudioPermission,
                                        listBottomPadding = if (showMiniPlayer) 144.dp else 32.dp,
                                        onLibraryTabChange = viewModel::setLibraryTab,
                                        onSelectAlbum = viewModel::selectAlbum,
                                        onSelectArtist = viewModel::selectArtist,
                                        onPlayCollection = viewModel::playCollection,
                                        onSearchChange = viewModel::setSearchQuery,
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onSelectTrack = { viewModel.loadAndPlayTrack(it, true) },
                                        onEnterSelectionWithTrack = viewModel::enterSelectionWithTrack,
                                        onExitSelectionMode = viewModel::exitSelectionMode,
                                        onToggleTrackSelection = viewModel::toggleTrackSelection,
                                        onSelectAllFiltered = viewModel::selectAllFiltered,
                                        onClearSelection = viewModel::clearSelection,
                                        onBulkDelete = viewModel::bulkDelete,
                                        onBulkQueue = viewModel::bulkQueue,
                                        onPlayNextInQueue = viewModel::playNextInQueue,
                                        onAddTrackToQueue = viewModel::addTrackToQueue,
                                        onShowNotice = viewModel::showNotice,
                                        onOpenTrackLyrics = { viewModel.openLyricsModal(it) },
                                        onOpenTrackRingtone = { viewModel.openRingtoneModal(it) },
                                        onOpenTrackEdit = { viewModel.openEditModal(it) },
                                        onRequestAudioPermission = requestAudioAccess,
                                        onTriggerAddFiles = openAudioPicker,
                                        onLoadStarterTracks = viewModel::loadStarterTracks,
                                        modifier = pageModifier
                                            .then(if (state.isSelectionMode) Modifier.navigationBarsPadding() else Modifier)
                                    )
                                }
                            }

                            // Floating Now Playing Jump Pill at Bottom-Right (English/LTR) or Bottom-Left (Persian/RTL)
                            val active = state.activeTrack
                            if (active != null && !state.isSelectionMode) {
                                val jumpInteraction = remember { MutableInteractionSource() }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .navigationBarsPadding()
                                        .padding(
                                            bottom = if (showMiniPlayer) 88.dp else 18.dp,
                                            start = 16.dp,
                                            end = 16.dp
                                        )
                                        .graphicsLayer {
                                            val p = expandProgress.value.coerceIn(0f, 1f)
                                            alpha = (1f - p * 4.2f).coerceIn(0f, 1f)
                                            translationY = p * 12.dp.toPx()
                                        }
                                        .heightIn(min = 40.dp)
                                        .springPressScale(jumpInteraction, 0.94f)
                                        .liquidGlass(shape = CircleShape, elevated = true)
                                        .clickable(
                                            interactionSource = jumpInteraction,
                                            indication = ripple(),
                                            onClick = {
                                                haptics.tap()
                                                viewModel.jumpToActive()
                                            }
                                        )
                                        .padding(horizontal = 13.dp, vertical = 8.dp)
                                        .testTag("mobile_jump_to_active_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MyLocation,
                                        contentDescription = s.jumpToActiveDesc,
                                        tint = colors.textStrong,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = s.activeTrackPill,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textStrong
                                    )
                                }

                                MobileMiniPlayer(
                                    activeTrack = active,
                                    isPlaying = state.isPlaying,
                                    progressFlow = viewModel.playbackProgressFlow,
                                    neutralBackground = state.neutralBackground,
                                    onTogglePlay = viewModel::togglePlay,
                                    onNext = { viewModel.handlePlayNext(false) },
                                    onExpand = { viewModel.setMobileSheetOpen(true) },
                                    onDragDelta = { dy ->
                                        snapSheetByDelta(dy)
                                    },
                                    onDragEnd = { vy ->
                                        val currentP = if (isUserDraggingSheet) dragTargetProgress else expandProgress.value
                                        val shouldExpand = when {
                                            vy < -420f -> true
                                            vy > 420f -> false
                                            else -> currentP > 0.22f
                                        }
                                        settlePlayerSheet(shouldExpand, vy)
                                    },
                                    artAlphaProvider = {
                                        val p = expandProgress.value.coerceIn(0f, 1f)
                                        val flying = p > 0.002f && p < 0.992f && miniArtRect != null && heroArtRect != null
                                        if (flying) 0f else 1f
                                    },
                                    onArtPositioned = { rect ->
                                        if (expandProgress.value < 0.015f) {
                                            miniArtRect = rect.translate(-rootTopLeft)
                                        }
                                    },
                                    onBarPositioned = { rect ->
                                        if (expandProgress.value < 0.015f) {
                                            miniBarRect = rect.translate(-rootTopLeft)
                                        }
                                    },
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .graphicsLayer {
                                            val p = expandProgress.value.coerceIn(0f, 1f)
                                            alpha = (1f - p * 4.2f).coerceIn(0f, 1f)
                                        }
                                )
                            }
                        }
                    }
                }
            }

            // True 100% Full-Screen 1:1 Interactive Draggable Shared-Morph Now Playing Sheet
            val showFullSheet by remember { derivedStateOf { expandProgress.value > 0.002f } }
            val isSharedArtFlightActive by remember {
                derivedStateOf {
                    val p = expandProgress.value
                    p > 0.002f && p < 0.992f && miniArtRect != null && heroArtRect != null
                }
            }
            if (showFullSheet && state.activeTrack != null) {
                val sheetTopTint = remember(colors.isDark) {
                    if (colors.isDark) Color.White.copy(alpha = 0.065f)
                    else Color.White.copy(alpha = 0.55f)
                }
                val rimTop = colors.glassRimTop
                val rimBottom = colors.glassRimBottom

                // Expanding Liquid Glass Sheet container using hardware RenderNode outline clipping (120Hz GPU)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            val p = expandProgress.value.coerceIn(0f, 1f)
                            val startBar = miniBarRect ?: Rect(
                                left = 14.dp.toPx(),
                                top = size.height - 96.dp.toPx(),
                                right = size.width - 14.dp.toPx(),
                                bottom = size.height - 20.dp.toPx()
                            )
                            val left = lerp(startBar.left, 0f, p)
                            val top = lerp(startBar.top, 0f, p)
                            val right = lerp(startBar.right, size.width, p)
                            val bottom = lerp(startBar.bottom, size.height, p)
                            val rPx = (28.dp.toPx() * (1f - p)).coerceAtLeast(0f)
                            val sheetW = (right - left).coerceAtLeast(1f)
                            val sheetH = (bottom - top).coerceAtLeast(1f)
                            val corner = CornerRadius(rPx, rPx)

                            drawRoundRect(
                                color = colors.sheetBackground.copy(alpha = (0.94f + 0.06f * p).coerceIn(0f, 1f)),
                                topLeft = Offset(left, top),
                                size = Size(sheetW, sheetH),
                                cornerRadius = corner
                            )
                            if (!state.neutralBackground) {
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(sheetTopTint, Color.Transparent),
                                        startY = top,
                                        endY = top + sheetH * 0.52f
                                    ),
                                    topLeft = Offset(left, top),
                                    size = Size(sheetW, sheetH),
                                    cornerRadius = corner
                                )
                            }

                            this@drawWithContent.drawContent()

                            if (p < 0.995f) {
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            rimTop.copy(alpha = rimTop.alpha * (1f - p * 0.6f)),
                                            rimBottom.copy(alpha = rimBottom.alpha * (1f - p * 0.6f))
                                        ),
                                        startY = top,
                                        endY = bottom
                                    ),
                                    topLeft = Offset(left, top),
                                    size = Size(sheetW, sheetH),
                                    cornerRadius = corner,
                                    style = Stroke(width = 1.dp.toPx())
                                )
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val p = expandProgress.value.coerceIn(0f, 1f)
                                if (p < 0.995f) {
                                    clip = true
                                    shape = SheetMorphShape(p, miniBarRect)
                                } else {
                                    clip = false
                                }
                            }
                    ) {
                        PlayerStage(
                            activeTrack = state.activeTrack,
                            prevTrack = state.prevTrack,
                            nextTrack = state.nextTrack,
                            isPlaying = state.isPlaying,
                            progressFlow = viewModel.playbackProgressFlow,
                            volume = state.volume,
                            shuffle = state.shuffle,
                            repeatMode = state.repeatMode,
                            sleepMinutesLeft = state.sleepMinutesLeft,
                            eqPreset = state.eqPreset,
                            playbackRate = state.playbackRate,
                            fastScrubSpeed = state.fastScrubSpeed,
                            holdScrubDirection = state.holdScrubDirection,
                            upNextTracks = state.upNextTracks,
                            manualQueueCount = state.manualQueueIds.size,
                            neutralBackground = state.neutralBackground,
                            onTogglePlay = viewModel::togglePlay,
                            onNext = { viewModel.handlePlayNext(false) },
                            onPrev = viewModel::handlePlayPrev,
                            onStartFastForward = viewModel::startHoldFastForward,
                            onStartRewind = viewModel::startHoldRewind,
                            onStopHoldScrub = viewModel::stopHoldScrub,
                            onSeek = viewModel::seekTo,
                            onVolumeChange = viewModel::setVolume,
                            onToggleShuffle = viewModel::toggleShuffle,
                            onCycleRepeat = viewModel::cycleRepeatMode,
                            onSetSleepTimer = viewModel::setSleepTimer,
                            onSelectTrack = { viewModel.loadAndPlayTrack(it, true) },
                            onClearManualQueue = viewModel::clearManualQueue,
                            onJumpToActiveInList = viewModel::jumpToActive,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onOpenLyrics = { viewModel.openLyricsModal(state.activeTrack?.id) },
                            onOpenRingtoneMaker = { viewModel.openRingtoneModal(state.activeTrack?.id) },
                            onOpenEqualizer = viewModel::openEqModal,
                            onOpenEditTrack = { viewModel.openEditModal(state.activeTrack?.id) },
                            isFullScreen = true,
                            heroArtAlphaProvider = {
                                val p = expandProgress.value.coerceIn(0f, 1f)
                                if (miniArtRect != null && heroArtRect != null) {
                                    if (p >= 0.992f) 1f else 0f
                                } else {
                                    ((p - 0.25f) / 0.55f).coerceIn(0f, 1f)
                                }
                            },
                            contentRevealProvider = { expandProgress.value.coerceIn(0f, 1f) },
                            onHeroArtPositioned = { rect ->
                                heroArtRect = rect.translate(-rootTopLeft)
                            },
                            onCloseMobileSheet = { viewModel.setMobileSheetOpen(false) },
                            collapseNestedScroll = collapseNestedScroll,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // Shared floating TrackArtwork flying 1:1 between MiniPlayer and Hero Artwork stage
                val activeTrack = state.activeTrack
                val startArt = miniArtRect
                val endArt = heroArtRect
                if (isSharedArtFlightActive && activeTrack != null && startArt != null && endArt != null && endArt.width > 1f) {
                    val endVisualScale = if (state.isPlaying) 1f else 0.93f
                    val targetArtW = endArt.width * endVisualScale
                    val targetArtH = endArt.height * endVisualScale

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            TrackArtwork(
                                title = activeTrack.title,
                                coverFilePath = activeTrack.coverFilePath,
                                accentHue = activeTrack.accentHue,
                                size = ArtworkSize.LG,
                                isPlaying = state.isPlaying,
                                modifier = Modifier.graphicsLayer {
                                    val p = expandProgress.value.coerceIn(0f, 1f)
                                    val cx = lerp(startArt.center.x, endArt.center.x, p)
                                    val cy = lerp(startArt.center.y, endArt.center.y, p)
                                    val currW = lerp(startArt.width, targetArtW, p)
                                    val currH = lerp(startArt.height, targetArtH, p)
                                    scaleX = (currW / endArt.width).coerceAtLeast(0.05f)
                                    scaleY = (currH / endArt.height).coerceAtLeast(0.05f)
                                    translationX = cx - endArt.width / 2f
                                    translationY = cy - endArt.height / 2f
                                }
                            )
                        }
                    }
                }
            }

            // Status Notice Toast Banner
            AnimatedVisibility(
                visible = state.statusNotice != null,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 64.dp, start = 16.dp, end = 16.dp)
            ) {
                state.statusNotice?.let { notice ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .widthIn(max = 420.dp)
                            .liquidGlass(shape = CircleShape, elevated = true)
                            .background(colors.modalBackground)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = colors.accentEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = notice,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textStrong
                        )
                    }
                }
            }
        }
    }

    // Settings Modal (Appearance, Language, Tactile Experience, Library Rescan, EQ)
    if (state.showSettingsModal) {
        SettingsModal(
            themeMode = state.themeMode,
            appLanguage = state.appLanguage,
            touchFeedbackEnabled = state.touchFeedbackEnabled,
            reduceMotion = state.reduceMotion,
            neutralBackground = state.neutralBackground,
            notificationStyle = state.notificationStyle,
            fastScrubSpeed = state.fastScrubSpeed,
            trackCount = state.allTracks.size,
            hasAudioPermission = state.hasAudioPermission,
            isScanningDevice = state.isScanningDevice,
            isImporting = state.isImporting,
            onSelectThemeMode = viewModel::setThemeMode,
            onSelectLanguage = viewModel::setLanguage,
            onToggleTouchFeedback = viewModel::setTouchFeedbackEnabled,
            onToggleReduceMotion = viewModel::setReduceMotion,
            onToggleNeutralBackground = viewModel::setNeutralBackground,
            onSelectNotificationStyle = viewModel::setNotificationStyle,
            onSelectFastScrubSpeed = viewModel::setFastScrubSpeed,
            onRescanDevice = { viewModel.refreshDeviceLibrary(quiet = false, resetIgnored = true) },
            onRequestAudioPermission = requestAudioAccess,
            onImportManually = openAudioPicker,
            onLoadStarterTracks = viewModel::loadStarterTracks,
            onOpenEqualizer = viewModel::openEqModal,
            onClose = viewModel::closeSettingsModal
        )
    }

    // Lyrics Modal
    val modalTrack = state.modalTrack
    if (state.showLyricsModal && modalTrack != null) {
        LyricsModal(
            track = modalTrack,
            progressFlow = viewModel.playbackProgressFlow,
            isPlaying = state.isPlaying,
            playbackRate = state.playbackRate,
            isOnline = state.isOnline,
            onTogglePlay = viewModel::togglePlay,
            onSeek = viewModel::seekTo,
            onSaveLyrics = viewModel::saveLyrics,
            onClose = viewModel::closeLyricsModal
        )
    }

    // Ringtone Maker Modal
    if (state.showRingtoneModal && modalTrack != null) {
        RingtoneMakerModal(
            track = modalTrack,
            onPauseMainPlayer = viewModel::pauseForPreview,
            onClose = viewModel::closeRingtoneModal
        )
    }

    // Equalizer Modal
    if (state.showEqModal) {
        EqualizerModal(
            gainsDb = state.eqGainsDb,
            preset = state.eqPreset,
            playbackRate = state.playbackRate,
            fastScrubSpeed = state.fastScrubSpeed,
            onSelectPreset = viewModel::selectEqPreset,
            onChangeBand = viewModel::changeEqBand,
            onChangePlaybackRate = viewModel::changePlaybackRate,
            onChangeFastScrubSpeed = viewModel::setFastScrubSpeed,
            onClose = viewModel::closeEqModal
        )
    }

    // Edit Track Modal
    if (state.showEditModal && modalTrack != null) {
        EditTrackModal(
            track = modalTrack,
            onSave = viewModel::saveTrackDetails,
            onClose = viewModel::closeEditModal
        )
    }
}

@Immutable
private data class SheetMorphShape(
    val progress: Float,
    val startRect: Rect?
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val p = progress.coerceIn(0f, 1f)
        val fallback = with(density) {
            Rect(
                left = 14.dp.toPx(),
                top = size.height - 96.dp.toPx(),
                right = size.width - 14.dp.toPx(),
                bottom = size.height - 20.dp.toPx()
            )
        }
        val start = startRect ?: fallback
        val left = lerp(start.left, 0f, p)
        val top = lerp(start.top, 0f, p)
        val right = lerp(start.right, size.width, p).coerceAtLeast(left + 1f)
        val bottom = lerp(start.bottom, size.height, p).coerceAtLeast(top + 1f)
        val rPx = with(density) { (28.dp.toPx() * (1f - p)).coerceAtLeast(0f) }
        return Outline.Rounded(
            RoundRect(
                left = left,
                top = top,
                right = right,
                bottom = bottom,
                cornerRadius = CornerRadius(rPx, rPx)
            )
        )
    }
}

@Composable
private fun SlidingLibraryCapsule(
    tabs: List<LibraryTab>,
    currentPage: Int,
    currentPageOffsetFraction: Float,
    onSelectTab: (LibraryTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val s = LocalStrings.current
    val maxPageIndex = (tabs.size - 1).coerceAtLeast(1)
    val continuousPage = (currentPage + currentPageOffsetFraction).coerceIn(0f, maxPageIndex.toFloat())
    val windowStart = (continuousPage - 1f).coerceIn(0f, (tabs.size - 2).coerceAtLeast(0).toFloat())

    BoxWithConstraints(
        modifier = modifier
            .height(40.dp)
            .liquidGlass(shape = CircleShape, elevated = true)
            .padding(3.dp)
    ) {
        val slotW = (maxWidth / 2f).coerceAtLeast(1.dp)
        val pillRelPos = (continuousPage - windowStart).coerceIn(0f, 1f)

        // Sliding Liquid Glass active pill tracking pager progress 1:1 continuously
        Box(
            modifier = Modifier
                .offset(x = slotW * pillRelPos)
                .width(slotW)
                .fillMaxHeight()
                .liquidGlass(shape = CircleShape, elevated = true, selected = true)
        )

        // Clipped 2-slot window where outgoing tab fades/slides out and incoming tab glides in smoothly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
        ) {
            tabs.forEachIndexed { index, tab ->
                val relX = index - windowStart
                if (relX > -0.98f && relX < 1.98f) {
                    val edgeVis = when {
                        relX < 0f -> (1f + relX * 1.15f).coerceIn(0f, 1f)
                        relX > 1f -> (1f - (relX - 1f) * 1.15f).coerceIn(0f, 1f)
                        else -> 1f
                    }
                    if (edgeVis > 0.01f) {
                        val activeWeight = (1f - kotlin.math.abs(index - continuousPage)).coerceIn(0f, 1f)
                        val tintColor = androidx.compose.ui.graphics.lerp(
                            colors.textMuted,
                            colors.textStrong,
                            activeWeight
                        )
                        val icon = when (tab) {
                            LibraryTab.ALL -> Icons.Rounded.MusicNote
                            LibraryTab.FAVORITES -> Icons.Rounded.Favorite
                            LibraryTab.ALBUMS -> Icons.Rounded.Album
                            LibraryTab.ARTISTS -> Icons.Rounded.Mic
                            LibraryTab.RECENT -> Icons.Rounded.History
                        }
                        val tabInteraction = remember(tab) { MutableInteractionSource() }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                            modifier = Modifier
                                .offset(x = slotW * relX)
                                .width(slotW)
                                .fillMaxHeight()
                                .graphicsLayer {
                                    val sScale = lerp(0.86f, 1f, edgeVis)
                                    scaleX = sScale
                                    scaleY = sScale
                                    alpha = edgeVis
                                }
                                .springPressScale(tabInteraction, 0.94f)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = tabInteraction,
                                    indication = ripple(),
                                    enabled = edgeVis > 0.35f,
                                    onClick = { onSelectTab(tab) }
                                )
                                .padding(horizontal = 4.dp)
                                .testTag("capsule_tab_${tab.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = tintColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = tab.label(s.isFa),
                                fontSize = 11.sp,
                                fontWeight = if (activeWeight >= 0.5f) FontWeight.SemiBold else FontWeight.Medium,
                                color = tintColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

