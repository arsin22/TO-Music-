package com.example.ui

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.example.audio.ConnectivityObserver
import com.example.audio.PlaybackService
import com.example.data.local.AppDatabase
import com.example.data.local.PlayerPreferences
import com.example.data.model.AlbumGroup
import com.example.data.model.AppContentMode
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemeMode
import com.example.data.model.ArtistGroup
import com.example.data.model.EqPreset
import com.example.data.model.LibraryTab
import com.example.data.model.NotificationStyle
import com.example.data.model.OnlineExploreTab
import com.example.data.model.OnlineTrack
import com.example.data.model.RadioStation
import com.example.data.model.RepeatMode
import com.example.data.model.SortMode
import com.example.data.model.TrackEntity
import com.example.data.model.VocalIsolationMode
import com.example.data.repository.MusicRepository
import com.example.data.repository.OnlineMusicRepository
import com.example.ui.theme.resolveIsPersian
import com.example.widget.ToMusicWidgetProvider
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class PlaybackProgress(
    val currentTimeSec: Double = 0.0,
    val durationSec: Double = 0.0
)

data class OnlineExploreUiState(
    val contentMode: AppContentMode = AppContentMode.OFFLINE,
    val onlineTab: OnlineExploreTab = OnlineExploreTab.MUSIC,
    val searchQuery: String = "",
    val radioCategory: String = "persian",
    val musicTracks: List<OnlineTrack> = emptyList(),
    val radioStations: List<RadioStation> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val downloadingAudiusIds: Set<String> = emptySet(),
    val downloadedAudiusIds: Set<String> = emptySet()
)

data class PlayerUiState(
    val allTracks: List<TrackEntity> = emptyList(),
    val filteredTracks: List<TrackEntity> = emptyList(),
    val albumGroups: List<AlbumGroup> = emptyList(),
    val artistGroups: List<ArtistGroup> = emptyList(),
    val upNextTracks: List<TrackEntity> = emptyList(),
    val prevTrack: TrackEntity? = null,
    val nextTrack: TrackEntity? = null,
    val activeTrack: TrackEntity? = null,
    val modalTrack: TrackEntity? = null,
    val favoriteCount: Int = 0,
    val recentCount: Int = 0,
    val isInitialLoading: Boolean = true,
    val isImporting: Boolean = false,
    val isScanningDevice: Boolean = false,
    val hasAudioPermission: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val touchFeedbackEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
    val neutralBackground: Boolean = false,
    val notificationStyle: NotificationStyle = NotificationStyle.SYSTEM_NATIVE,
    val isPlaying: Boolean = false,
    val volume: Float = 0.85f,
    val shuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.ALL,
    val manualQueueIds: List<String> = emptyList(),
    val sleepMinutesLeft: Int? = null,
    val libraryTab: LibraryTab = LibraryTab.ALL,
    val selectedAlbum: String? = null,
    val selectedArtist: String? = null,
    val searchQuery: String = "",
    val sortMode: SortMode = SortMode.DATE_DESC,
    val isSelectionMode: Boolean = false,
    val selectedIds: Set<String> = emptySet(),
    val jumpSignal: Int = 0,
    val isMobileSheetOpen: Boolean = false,
    val statusNotice: String? = null,
    val isOnline: Boolean = true,
    val eqPreset: EqPreset = EqPreset.FLAT,
    val eqGainsDb: List<Int> = listOf(0, 0, 0, 0, 0),
    val playbackRate: Float = 1f,
    val fastScrubSpeed: Float = 2.0f,
    val holdScrubDirection: Int = 0,
    val vocalIsolationMode: VocalIsolationMode = VocalIsolationMode.NORMAL,
    val onlineState: OnlineExploreUiState = OnlineExploreUiState(),
    val showLyricsModal: Boolean = false,
    val showRingtoneModal: Boolean = false,
    val showEqModal: Boolean = false,
    val showEditModal: Boolean = false,
    val showSettingsModal: Boolean = false
)

@OptIn(FlowPreview::class)
class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val preferences = PlayerPreferences(application)
    private val repository = MusicRepository(application, database.trackDao(), preferences)
    private val onlineRepository = OnlineMusicRepository(application, database.trackDao())
    private val connectivityObserver = ConnectivityObserver(application)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private val pendingControllerActions = mutableListOf<(MediaController) -> Unit>()
    private var isConnectingController: Boolean = false

    private val persistScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var noticeJob: Job? = null
    private var sleepJob: Job? = null
    private var positionPollingJob: Job? = null
    private var holdScrubJob: Job? = null
    private var mediaObserverJob: Job? = null
    private var deferredSyncJob: Job? = null
    @Volatile
    private var lastMediaSyncElapsedMs: Long = 0L
    @Volatile
    private var seekPollingHoldUntilMs: Long = 0L
    @Volatile
    private var lastCheckpointSaveElapsedMs: Long = 0L
    private var holdWasPlaying: Boolean = false
    private var holdOriginalRate: Float = 1f

    private val _isInitialLoading = MutableStateFlow(true)
    private val _isImporting = MutableStateFlow(false)
    private val _isScanningDevice = MutableStateFlow(false)
    private val _hasAudioPermission = MutableStateFlow(repository.hasAudioPermission())
    private val _themeMode = MutableStateFlow(AppThemeMode.DARK)
    private val _appLanguage = MutableStateFlow(AppLanguage.SYSTEM)
    private val _touchFeedbackEnabled = MutableStateFlow(true)
    private val _reduceMotion = MutableStateFlow(false)
    private val _neutralBackground = MutableStateFlow(false)
    private val _notificationStyle = MutableStateFlow(NotificationStyle.SYSTEM_NATIVE)

    private val _activeTrackId = MutableStateFlow<String?>(null)
    private val _isPlaying = MutableStateFlow(false)
    private val _playbackProgress = MutableStateFlow(PlaybackProgress())
    val playbackProgressFlow: StateFlow<PlaybackProgress> = _playbackProgress.asStateFlow()

    private val _shuffle = MutableStateFlow(false)
    private val _repeatMode = MutableStateFlow(RepeatMode.ALL)
    private val _manualQueueIds = MutableStateFlow<List<String>>(emptyList())
    private val _sleepMinutesLeft = MutableStateFlow<Int?>(null)

    private val _libraryTab = MutableStateFlow(LibraryTab.ALL)
    private val _selectedAlbum = MutableStateFlow<String?>(null)
    private val _selectedArtist = MutableStateFlow<String?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _sortMode = MutableStateFlow(SortMode.DATE_DESC)
    private val _isSelectionMode = MutableStateFlow(false)
    private val _selectedIds = MutableStateFlow<Set<String>>(emptySet())
    private val _jumpSignal = MutableStateFlow(0)
    private val _isMobileSheetOpen = MutableStateFlow(false)
    private val _statusNotice = MutableStateFlow<String?>(null)

    private val _modalTrackId = MutableStateFlow<String?>(null)
    private val _showLyricsModal = MutableStateFlow(false)
    private val _showRingtoneModal = MutableStateFlow(false)
    private val _showEqModal = MutableStateFlow(false)
    private val _showEditModal = MutableStateFlow(false)
    private val _showSettingsModal = MutableStateFlow(false)

    private data class PlaybackControlState(
        val activeTrackId: String?,
        val isPlaying: Boolean,
        val volume: Float,
        val shuffle: Boolean,
        val repeatMode: RepeatMode,
        val manualQueueIds: List<String>,
        val sleepMinutesLeft: Int?
    )

    private data class LibraryFilterState(
        val libraryTab: LibraryTab,
        val selectedAlbum: String?,
        val selectedArtist: String?,
        val searchQuery: String,
        val sortMode: SortMode,
        val isSelectionMode: Boolean,
        val selectedIds: Set<String>
    )

    private data class UiMetaState(
        val isInitialLoading: Boolean,
        val isImporting: Boolean,
        val isScanningDevice: Boolean,
        val hasAudioPermission: Boolean,
        val themeMode: AppThemeMode,
        val appLanguage: AppLanguage,
        val touchFeedbackEnabled: Boolean,
        val reduceMotion: Boolean,
        val neutralBackground: Boolean,
        val notificationStyle: NotificationStyle,
        val jumpSignal: Int,
        val isMobileSheetOpen: Boolean,
        val statusNotice: String?,
        val isOnline: Boolean,
        val eqPreset: EqPreset,
        val eqGains: List<Int>,
        val playbackRate: Float,
        val fastScrubSpeed: Float,
        val holdScrubDirection: Int,
        val modalTrackId: String?,
        val showLyrics: Boolean,
        val showRingtone: Boolean,
        val showEq: Boolean,
        val showEdit: Boolean,
        val showSettings: Boolean
    )

    private val _eqPreset = MutableStateFlow(EqPreset.FLAT)
    private val _eqGains = MutableStateFlow(listOf(0, 0, 0, 0, 0))
    private val _playbackRate = MutableStateFlow(1f)
    private val _fastScrubSpeed = MutableStateFlow(2.0f)
    private val _holdScrubDirection = MutableStateFlow(0)
    private val _volume = MutableStateFlow(0.85f)
    private val _vocalIsolationMode = MutableStateFlow(VocalIsolationMode.NORMAL)

    private val _onlineActiveTrack = MutableStateFlow<TrackEntity?>(null)
    private val _contentMode = MutableStateFlow(AppContentMode.OFFLINE)
    private val _onlineTab = MutableStateFlow(OnlineExploreTab.MUSIC)
    private val _onlineSearchQuery = MutableStateFlow("")
    private val _radioCategory = MutableStateFlow("persian")
    private val _onlineTracks = MutableStateFlow<List<OnlineTrack>>(emptyList())
    private val _radioStations = MutableStateFlow<List<RadioStation>>(emptyList())
    private val _isOnlineLoading = MutableStateFlow(false)
    private val _onlineError = MutableStateFlow<String?>(null)
    private val _downloadingAudiusIds = MutableStateFlow<Set<String>>(emptySet())
    private var onlineFetchJob: Job? = null
    private var onlineSearchDebounceJob: Job? = null

    private val playbackControlFlow = combine(
        _activeTrackId,
        _isPlaying,
        _volume,
        _shuffle,
        _repeatMode,
        _manualQueueIds,
        _sleepMinutesLeft
    ) { arr ->
        PlaybackControlState(
            activeTrackId = arr[0] as String?,
            isPlaying = arr[1] as Boolean,
            volume = arr[2] as Float,
            shuffle = arr[3] as Boolean,
            repeatMode = arr[4] as RepeatMode,
            manualQueueIds = @Suppress("UNCHECKED_CAST") (arr[5] as List<String>),
            sleepMinutesLeft = arr[6] as Int?
        )
    }

    private val libraryFilterFlow = combine(
        _libraryTab,
        _selectedAlbum,
        _selectedArtist,
        _searchQuery,
        _sortMode,
        _isSelectionMode,
        _selectedIds
    ) { arr ->
        LibraryFilterState(
            libraryTab = arr[0] as LibraryTab,
            selectedAlbum = arr[1] as String?,
            selectedArtist = arr[2] as String?,
            searchQuery = arr[3] as String,
            sortMode = arr[4] as SortMode,
            isSelectionMode = arr[5] as Boolean,
            selectedIds = @Suppress("UNCHECKED_CAST") (arr[6] as Set<String>)
        )
    }

    private val uiMetaFlow = combine(
        combine(_isInitialLoading, _isImporting, _isScanningDevice, _hasAudioPermission, _themeMode) { a, b, c, d, e ->
            listOf(a, b, c, d, e)
        },
        combine(_appLanguage, _jumpSignal, _isMobileSheetOpen, _statusNotice, connectivityObserver.isOnline) { a, b, c, d, e ->
            listOf(a, b, c, d, e)
        },
        combine(_eqPreset, _eqGains, _playbackRate, _fastScrubSpeed, _holdScrubDirection) { a, b, c, d, e ->
            listOf(a, b, c, d, e)
        },
        combine(_modalTrackId, _showLyricsModal, _showRingtoneModal, _showEqModal, _showEditModal, _showSettingsModal) { arr ->
            arr
        },
        combine(_touchFeedbackEnabled, _reduceMotion, _neutralBackground, _notificationStyle) { a, b, c, d ->
            listOf(a, b, c, d)
        }
    ) { p1, p2, p3, p4, p5 ->
        UiMetaState(
            isInitialLoading = p1[0] as Boolean,
            isImporting = p1[1] as Boolean,
            isScanningDevice = p1[2] as Boolean,
            hasAudioPermission = p1[3] as Boolean,
            themeMode = p1[4] as AppThemeMode,
            appLanguage = p2[0] as AppLanguage,
            touchFeedbackEnabled = p5[0] as Boolean,
            reduceMotion = p5[1] as Boolean,
            neutralBackground = p5[2] as Boolean,
            notificationStyle = p5[3] as NotificationStyle,
            jumpSignal = p2[1] as Int,
            isMobileSheetOpen = p2[2] as Boolean,
            statusNotice = p2[3] as String?,
            isOnline = p2[4] as Boolean,
            eqPreset = p3[0] as EqPreset,
            eqGains = @Suppress("UNCHECKED_CAST") (p3[1] as List<Int>),
            playbackRate = p3[2] as Float,
            fastScrubSpeed = p3[3] as Float,
            holdScrubDirection = p3[4] as Int,
            modalTrackId = p4[0] as String?,
            showLyrics = p4[1] as Boolean,
            showRingtone = p4[2] as Boolean,
            showEq = p4[3] as Boolean,
            showEdit = p4[4] as Boolean,
            showSettings = p4[5] as Boolean
        )
    }

    private val onlineCombineFlow1 = combine(
        _contentMode,
        _onlineTab,
        _onlineSearchQuery,
        _radioCategory,
        _onlineTracks
    ) { mode, tab, query, radioCat, tracks ->
        listOf(mode, tab, query, radioCat, tracks)
    }

    private val onlineCombineFlow2 = combine(
        _radioStations,
        _isOnlineLoading,
        _onlineError,
        _downloadingAudiusIds,
        _vocalIsolationMode
    ) { stations, loading, err, downloading, vocal ->
        listOf(stations, loading, err, downloading, vocal)
    }

    private val combinedOnlineAndVocalFlow = combine(
        onlineCombineFlow1,
        onlineCombineFlow2,
        _onlineActiveTrack
    ) { p1, p2, onlineActive ->
        Triple(p1, p2, onlineActive)
    }

    val uiState: StateFlow<PlayerUiState> = combine(
        repository.allTracksFlow,
        playbackControlFlow,
        libraryFilterFlow,
        uiMetaFlow,
        combinedOnlineAndVocalFlow
    ) { tracks, playback, filter, meta, onlineTriple ->
        val (o1, o2, onlineActive) = onlineTriple
        val isFa = resolveIsPersian(meta.appLanguage)
        val filtered = filterAndSortTracks(tracks, filter, isFa)
        val albums = if (filter.libraryTab == LibraryTab.ALBUMS) {
            buildAlbumGroups(tracks, filter.searchQuery, isFa)
        } else {
            emptyList()
        }
        val artists = if (filter.libraryTab == LibraryTab.ARTISTS) {
            buildArtistGroups(tracks, filter.searchQuery, isFa)
        } else {
            emptyList()
        }

        val vocalMode = o2[4] as VocalIsolationMode
        @Suppress("UNCHECKED_CAST")
        val onlineTracksList = o1[4] as List<OnlineTrack>
        @Suppress("UNCHECKED_CAST")
        val radioStationsList = o2[0] as List<RadioStation>
        val onlineActiveMatch = onlineActive?.takeIf { it.id == playback.activeTrackId }
        val activeTrack = tracks.firstOrNull { it.id == playback.activeTrackId } ?: onlineActiveMatch
        val modalTrack = tracks.firstOrNull { it.id == meta.modalTrackId }
            ?: onlineActive?.takeIf { it.id == meta.modalTrackId }
            ?: activeTrack

        val isPlayingOnline = activeTrack?.isOnlineSource == true
        val servicePool = filtered.ifEmpty { tracks }
        val onlinePool: List<TrackEntity> = when {
            activeTrack?.isLiveRadio == true && radioStationsList.isNotEmpty() -> radioStationsList.map { it.toTrackEntity() }
            isPlayingOnline && onlineTracksList.isNotEmpty() -> onlineTracksList.map { it.toTrackEntity() }
            else -> emptyList()
        }

        val upNext: List<TrackEntity>
        val prevTrack: TrackEntity?
        val nextTrack: TrackEntity?
        if (isPlayingOnline && onlinePool.isNotEmpty()) {
            val activeIdx = activeTrack?.let { act -> onlinePool.indexOfFirst { it.id == act.id } } ?: -1
            prevTrack = if (activeIdx >= 0 && onlinePool.size > 1) {
                onlinePool[(activeIdx - 1 + onlinePool.size) % onlinePool.size]
            } else null
            nextTrack = if (activeIdx >= 0 && onlinePool.size > 1) {
                onlinePool[(activeIdx + 1) % onlinePool.size]
            } else null
            upNext = if (activeIdx >= 0) {
                (onlinePool.drop(activeIdx + 1) + onlinePool.take(activeIdx)).take(9)
            } else onlinePool.take(9)
        } else {
            upNext = buildUpNext(activeTrack, tracks, filtered, playback.manualQueueIds)
            val activePoolIndex = activeTrack?.let { act -> servicePool.indexOfFirst { it.id == act.id } } ?: -1
            prevTrack = if (activePoolIndex >= 0 && servicePool.size > 1) {
                servicePool[(activePoolIndex - 1 + servicePool.size) % servicePool.size]
            } else null
            nextTrack = upNext.firstOrNull() ?: if (activePoolIndex >= 0 && servicePool.size > 1) {
                servicePool[(activePoolIndex + 1) % servicePool.size]
            } else null
        }

        PlaybackService.orderedPoolIds = servicePool.map { it.id }
        PlaybackService.manualQueueIds = playback.manualQueueIds
        PlaybackService.shuffleEnabled = playback.shuffle
        PlaybackService.repeatModeSetting = playback.repeatMode
        if (onlinePool.isNotEmpty()) {
            PlaybackService.onlinePoolTracks = onlinePool
        }

        val downloadedIds = tracks
            .filter { it.id.startsWith("dl_audius_") }
            .map { it.id.removePrefix("dl_audius_") }
            .toSet()

        @Suppress("UNCHECKED_CAST")
        val onlineUi = OnlineExploreUiState(
            contentMode = o1[0] as AppContentMode,
            onlineTab = o1[1] as OnlineExploreTab,
            searchQuery = o1[2] as String,
            radioCategory = o1[3] as String,
            musicTracks = onlineTracksList,
            radioStations = radioStationsList,
            isLoading = o2[1] as Boolean,
            errorMessage = o2[2] as String?,
            downloadingAudiusIds = o2[3] as Set<String>,
            downloadedAudiusIds = downloadedIds
        )

        PlayerUiState(
            allTracks = tracks,
            filteredTracks = filtered,
            albumGroups = albums,
            artistGroups = artists,
            upNextTracks = upNext,
            prevTrack = prevTrack,
            nextTrack = nextTrack,
            activeTrack = activeTrack,
            modalTrack = modalTrack,
            favoriteCount = tracks.count { it.isFavorite },
            recentCount = tracks.count { it.lastPlayedAt != null },
            isInitialLoading = meta.isInitialLoading,
            isImporting = meta.isImporting,
            isScanningDevice = meta.isScanningDevice,
            hasAudioPermission = meta.hasAudioPermission,
            themeMode = meta.themeMode,
            appLanguage = meta.appLanguage,
            touchFeedbackEnabled = meta.touchFeedbackEnabled,
            reduceMotion = meta.reduceMotion,
            neutralBackground = meta.neutralBackground,
            notificationStyle = meta.notificationStyle,
            isPlaying = playback.isPlaying,
            volume = playback.volume,
            shuffle = playback.shuffle,
            repeatMode = playback.repeatMode,
            manualQueueIds = playback.manualQueueIds,
            sleepMinutesLeft = playback.sleepMinutesLeft,
            libraryTab = filter.libraryTab,
            selectedAlbum = filter.selectedAlbum,
            selectedArtist = filter.selectedArtist,
            searchQuery = filter.searchQuery,
            sortMode = filter.sortMode,
            isSelectionMode = filter.isSelectionMode,
            selectedIds = filter.selectedIds,
            jumpSignal = meta.jumpSignal,
            isMobileSheetOpen = meta.isMobileSheetOpen,
            statusNotice = meta.statusNotice,
            isOnline = meta.isOnline,
            eqPreset = meta.eqPreset,
            eqGainsDb = meta.eqGains,
            playbackRate = meta.playbackRate,
            fastScrubSpeed = meta.fastScrubSpeed,
            holdScrubDirection = meta.holdScrubDirection,
            vocalIsolationMode = vocalMode,
            onlineState = onlineUi,
            showLyricsModal = meta.showLyrics,
            showRingtoneModal = meta.showRingtone,
            showEqModal = meta.showEq,
            showEditModal = meta.showEdit,
            showSettingsModal = meta.showSettings
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PlayerUiState()
        )

    init {
        PlaybackService.onManualQueueUpdated = { updated ->
            _manualQueueIds.value = updated
        }
        PlaybackService.onServiceClosedPlayback = {
            _isPlaying.value = false
            stopPositionPolling()
        }
        bootstrap()
        connectMediaController()
    }

    private fun isFaNow(): Boolean = resolveIsPersian(_appLanguage.value)

    private fun bootstrap() {
        viewModelScope.launch {
            try {
                val eqPrefs = preferences.eqSettingsFlow.first()
                _eqPreset.value = eqPrefs.preset
                _eqGains.value = eqPrefs.gainsDb
                _playbackRate.value = eqPrefs.playbackRate
                _volume.value = eqPrefs.volume
                _fastScrubSpeed.value = eqPrefs.fastScrubSpeed
                _vocalIsolationMode.value = eqPrefs.vocalIsolationMode
                PlaybackService.vocalIsolationMode = eqPrefs.vocalIsolationMode

                val appearance = preferences.appearanceSettingsFlow.first()
                _themeMode.value = appearance.themeMode
                _appLanguage.value = appearance.language
                _touchFeedbackEnabled.value = appearance.touchFeedbackEnabled
                _reduceMotion.value = appearance.reduceMotion
                _neutralBackground.value = appearance.neutralBackground
                _notificationStyle.value = appearance.notificationStyle
                PlaybackService.notificationStyle = appearance.notificationStyle

                val resume = preferences.playbackResumeFlow.first()
                _shuffle.value = resume.shuffle
                _repeatMode.value = resume.repeatMode
                _manualQueueIds.value = resume.manualQueueIds

                val hasPerm = repository.hasAudioPermission()
                _hasAudioPermission.value = hasPerm
                if (hasPerm) {
                    startMediaStoreObserver()
                }

                val loaded = repository.bootstrapIfNeeded(isFaNow())
                val liveController = mediaController
                val hasLiveMediaItem = liveController != null &&
                    liveController.isConnected &&
                    liveController.currentMediaItem != null

                if (loaded.isNotEmpty() && !hasLiveMediaItem) {
                    val savedTrack = resume.lastTrackId?.let { id -> loaded.firstOrNull { it.id == id } }
                    val candidate = savedTrack
                        ?: loaded.sortedByDescending { it.lastPlayedAt ?: 0L }.firstOrNull()
                        ?: loaded.first()
                    val rawPosSec = if (savedTrack != null) resume.lastPositionMs / 1000.0 else 0.0
                    val maxSec = if (candidate.durationSec > 1.0) {
                        (candidate.durationSec - 0.5).coerceAtLeast(0.0)
                    } else {
                        candidate.durationSec.coerceAtLeast(0.0)
                    }
                    val restoredSec = if (candidate.durationSec > 0.0) {
                        rawPosSec.coerceIn(0.0, maxSec)
                    } else {
                        rawPosSec.coerceAtLeast(0.0)
                    }

                    _activeTrackId.value = candidate.id
                    _playbackProgress.value = PlaybackProgress(restoredSec, candidate.durationSec)
                    if (savedTrack == null) {
                        persistCheckpoint(candidate.id, (restoredSec * 1000.0).toLong())
                    }
                    if (PlaybackService.latestSnapshot == null) {
                        PlaybackService.latestSnapshot = PlaybackService.WidgetSnapshot(
                            trackId = candidate.id,
                            title = candidate.title,
                            artist = candidate.artist,
                            coverFilePath = candidate.coverFilePath,
                            isPlaying = false,
                            isFavorite = candidate.isFavorite
                        )
                        ToMusicWidgetProvider.updateAllWidgets(
                            context = getApplication(),
                            title = candidate.title,
                            artist = candidate.artist,
                            coverFilePath = candidate.coverFilePath,
                            isPlaying = false,
                            isFavorite = candidate.isFavorite
                        )
                    }
                }
            } catch (_: Throwable) {
                showNotice(if (isFaNow()) "خطا در بارگذاری کتابخانه موسیقی." else "Error loading music library.")
            } finally {
                _isInitialLoading.value = false
            }
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        if (_themeMode.value == mode) return
        _themeMode.value = mode
        viewModelScope.launch {
            preferences.saveThemeMode(mode)
        }
    }

    fun toggleThemeMode() {
        val next = if (_themeMode.value == AppThemeMode.DARK) AppThemeMode.LIGHT else AppThemeMode.DARK
        setThemeMode(next)
    }

    fun setLanguage(language: AppLanguage) {
        if (_appLanguage.value == language) return
        _appLanguage.value = language
        viewModelScope.launch {
            preferences.saveLanguage(language)
        }
    }

    fun setTouchFeedbackEnabled(enabled: Boolean) {
        if (_touchFeedbackEnabled.value == enabled) return
        _touchFeedbackEnabled.value = enabled
        viewModelScope.launch {
            preferences.saveTouchFeedbackEnabled(enabled)
        }
    }

    fun setReduceMotion(enabled: Boolean) {
        if (_reduceMotion.value == enabled) return
        _reduceMotion.value = enabled
        viewModelScope.launch {
            preferences.saveReduceMotion(enabled)
        }
    }

    fun setNeutralBackground(enabled: Boolean) {
        if (_neutralBackground.value == enabled) return
        _neutralBackground.value = enabled
        viewModelScope.launch {
            preferences.saveNeutralBackground(enabled)
        }
    }

    fun setNotificationStyle(style: NotificationStyle) {
        if (_notificationStyle.value == style) return
        _notificationStyle.value = style
        PlaybackService.notificationStyle = style
        viewModelScope.launch {
            preferences.saveNotificationStyle(style)
        }
        val controller = mediaController
        if (controller != null && controller.isConnected) {
            controller.sendCustomCommand(
                SessionCommand(PlaybackService.ACTION_SET_NOTIF_STYLE, Bundle.EMPTY),
                Bundle.EMPTY
            )
        }
    }

    fun toggleLanguage() {
        val currentlyFa = isFaNow()
        setLanguage(if (currentlyFa) AppLanguage.EN else AppLanguage.FA)
    }

    fun requiredAudioPermission(): String = repository.requiredAudioPermission()

    fun onPermissionCheckOrResume() {
        val granted = repository.hasAudioPermission()
        val wasGranted = _hasAudioPermission.value
        _hasAudioPermission.value = granted
        if (granted) {
            startMediaStoreObserver()
            val elapsedSinceLastSync = SystemClock.elapsedRealtime() - lastMediaSyncElapsedMs
            if (!wasGranted || elapsedSinceLastSync > 20_000L) {
                refreshDeviceLibrary(quiet = wasGranted, deferIfLoaded = true)
            }
        }
    }

    fun onAudioPermissionResult(granted: Boolean) {
        _hasAudioPermission.value = granted
        if (granted) {
            startMediaStoreObserver()
            val elapsedSinceLastSync = SystemClock.elapsedRealtime() - lastMediaSyncElapsedMs
            if (elapsedSinceLastSync > 10_000L) {
                refreshDeviceLibrary(quiet = false, deferIfLoaded = true)
            }
        }
    }

    private fun startMediaStoreObserver() {
        if (mediaObserverJob?.isActive == true) return
        mediaObserverJob = viewModelScope.launch {
            repository.observeMediaStoreChanges()
                .debounce(900L)
                .collect {
                    if (repository.hasAudioPermission()) {
                        syncInternal(quiet = false, resetIgnored = false)
                    }
                }
        }
    }

    fun refreshDeviceLibrary(
        quiet: Boolean = false,
        resetIgnored: Boolean = false,
        deferIfLoaded: Boolean = false
    ) {
        if (!repository.hasAudioPermission()) {
            _hasAudioPermission.value = false
            return
        }
        _hasAudioPermission.value = true
        startMediaStoreObserver()
        deferredSyncJob?.cancel()
        deferredSyncJob = viewModelScope.launch {
            if (deferIfLoaded && uiState.value.allTracks.isNotEmpty() && !resetIgnored) {
                delay(1200L)
            }
            syncInternal(quiet = quiet, resetIgnored = resetIgnored)
        }
    }

    private suspend fun syncInternal(quiet: Boolean, resetIgnored: Boolean) {
        if (_isScanningDevice.value) return
        _isScanningDevice.value = true
        try {
            lastMediaSyncElapsedMs = SystemClock.elapsedRealtime()
            val isFa = isFaNow()
            val result = repository.syncDeviceMediaStore(
                isFa = isFa,
                includeIgnoredReset = resetIgnored
            )
            val tracksNow = uiState.value.allTracks
            if (_activeTrackId.value == null && tracksNow.isNotEmpty()) {
                val first = tracksNow.first()
                _activeTrackId.value = first.id
                _playbackProgress.value = PlaybackProgress(0.0, first.durationSec)
            }
            if (!quiet && result.addedCount > 0) {
                showNotice(
                    if (isFa) "${result.addedCount} آهنگ جدید از گوشی اضافه شد."
                    else "${result.addedCount} new songs found on device."
                )
            }
        } catch (_: Throwable) {
            if (!quiet) {
                showNotice(
                    if (isFaNow()) "خطا در همگام‌سازی آهنگ‌های گوشی."
                    else "Failed to sync device songs."
                )
            }
        } finally {
            _isScanningDevice.value = false
        }
    }

    private fun connectMediaController() {
        if (isConnectingController) return
        val existing = mediaController
        if (existing != null && existing.isConnected) return

        val context = getApplication<Application>()
        isConnectingController = true
        controllerFuture?.let { MediaController.releaseFuture(it) }
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token)
            .setListener(object : MediaController.Listener {
                override fun onDisconnected(controller: MediaController) {
                    if (mediaController === controller) {
                        mediaController = null
                    }
                    _isPlaying.value = false
                    stopPositionPolling()
                }
            })
            .buildAsync()
        controllerFuture = future

        future.addListener({
            isConnectingController = false
            runCatching {
                val controller = future.get()
                mediaController = controller
                controller.volume = _volume.value
                controller.setPlaybackSpeed(_playbackRate.value)
                syncControllerState(controller)
                sendEqCommand(_eqGains.value)

                controller.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        _isPlaying.value = isPlaying
                        if (isPlaying) {
                            startPositionPolling()
                        } else {
                            if (!controller.playWhenReady) stopPositionPolling()
                            val trackId = controller.currentMediaItem?.mediaId?.takeIf { it.isNotEmpty() }
                                ?: _activeTrackId.value
                            val posMs = controller.currentPosition.coerceAtLeast(0L)
                            if (trackId != null && controller.currentMediaItem != null) {
                                _playbackProgress.value = _playbackProgress.value.copy(
                                    currentTimeSec = posMs / 1000.0
                                )
                                persistCheckpoint(trackId, posMs)
                            }
                        }
                    }

                    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                        if (!playWhenReady) {
                            _isPlaying.value = false
                            stopPositionPolling()
                        } else if (controller.playbackState == Player.STATE_READY || controller.isPlaying) {
                            _isPlaying.value = true
                            startPositionPolling()
                        }
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_READY) {
                            val durMs = controller.duration
                            if (durMs > 0 && durMs != androidx.media3.common.C.TIME_UNSET) {
                                _playbackProgress.value = _playbackProgress.value.copy(
                                    durationSec = durMs / 1000.0
                                )
                            }
                            if (controller.playWhenReady) {
                                _isPlaying.value = true
                                startPositionPolling()
                            }
                        } else if (playbackState == Player.STATE_IDLE || playbackState == Player.STATE_ENDED) {
                            if (!controller.playWhenReady) {
                                _isPlaying.value = false
                                stopPositionPolling()
                            }
                        }
                    }

                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        mediaItem?.mediaId?.let { id ->
                            if (id.isNotEmpty()) {
                                _activeTrackId.value = id
                                if (id.startsWith("online_")) {
                                    val poolMatch = PlaybackService.onlinePoolTracks.firstOrNull { it.id == id }
                                        ?: PlaybackService.activeOnlineTrack?.takeIf { it.id == id }
                                    if (poolMatch != null) {
                                        _onlineActiveTrack.value = poolMatch
                                        PlaybackService.activeOnlineTrack = poolMatch
                                    }
                                }
                            }
                        }
                    }
                })

                val queued = pendingControllerActions.toList()
                pendingControllerActions.clear()
                queued.forEach { it(controller) }
            }.onFailure {
                pendingControllerActions.clear()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun withConnectedController(action: (MediaController) -> Unit) {
        val controller = mediaController
        if (controller != null && controller.isConnected) {
            action(controller)
        } else {
            mediaController = null
            pendingControllerActions.add(action)
            connectMediaController()
        }
    }

    private fun syncControllerState(controller: MediaController) {
        val hasItem = controller.currentMediaItem != null
        val activeNow = hasItem && (controller.isPlaying || (controller.playWhenReady && controller.playbackState == Player.STATE_READY))
        _isPlaying.value = activeNow
        if (!hasItem) {
            // Service restarted cleanly with no active item yet: keep restored track and timestamp intact
            return
        }
        controller.currentMediaItem?.mediaId?.takeIf { it.isNotEmpty() }?.let {
            _activeTrackId.value = it
        }
        val dur = controller.duration
        val resolvedDur = if (dur > 0 && dur != androidx.media3.common.C.TIME_UNSET) {
            dur / 1000.0
        } else {
            _playbackProgress.value.durationSec
        }
        _playbackProgress.value = PlaybackProgress(
            currentTimeSec = (controller.currentPosition / 1000.0).coerceAtLeast(0.0),
            durationSec = resolvedDur
        )
        if (activeNow || controller.playWhenReady) {
            startPositionPolling()
        }
    }

    private fun startPositionPolling() {
        positionPollingJob?.cancel()
        positionPollingJob = viewModelScope.launch {
            while (isActive) {
                val controller = mediaController
                val nowMs = SystemClock.elapsedRealtime()
                val activelyPlaying = controller != null && controller.isConnected &&
                    (controller.isPlaying || (controller.playWhenReady && controller.playbackState == Player.STATE_READY))
                if (activelyPlaying && nowMs >= seekPollingHoldUntilMs) {
                    val rawPosMs = controller!!.currentPosition.coerceAtLeast(0L)
                    val pos = rawPosMs / 1000.0
                    val dur = controller.duration
                    val durSec = if (dur > 0 && dur != androidx.media3.common.C.TIME_UNSET) {
                        dur / 1000.0
                    } else {
                        _playbackProgress.value.durationSec
                    }
                    _playbackProgress.value = PlaybackProgress(pos, durSec)
                    if (!_isPlaying.value) {
                        _isPlaying.value = true
                    }
                    if (nowMs - lastCheckpointSaveElapsedMs >= 3000L) {
                        lastCheckpointSaveElapsedMs = nowMs
                        val trackId = controller.currentMediaItem?.mediaId?.takeIf { it.isNotEmpty() }
                            ?: _activeTrackId.value
                        persistCheckpoint(trackId, rawPosMs)
                    }
                }
                val fastPoll = _showLyricsModal.value || _isMobileSheetOpen.value
                delay(if (fastPoll) 100L else 240L)
            }
        }
    }

    private fun stopPositionPolling() {
        positionPollingJob?.cancel()
        positionPollingJob = null
    }

    private fun persistCheckpoint(trackId: String?, positionMs: Long) {
        if (trackId.isNullOrBlank() || trackId.startsWith("online_")) return
        val safePos = positionMs.coerceAtLeast(0L)
        lastCheckpointSaveElapsedMs = SystemClock.elapsedRealtime()
        persistScope.launch {
            preferences.savePlaybackCheckpoint(trackId, safePos)
        }
    }

    private fun persistManualQueue(ids: List<String>) {
        persistScope.launch {
            preferences.saveManualQueue(ids)
        }
    }

    fun showNotice(message: String) {
        _statusNotice.value = message
        noticeJob?.cancel()
        noticeJob = viewModelScope.launch {
            delay(3000L)
            _statusNotice.value = null
        }
    }

    fun loadAndPlayTrack(
        track: TrackEntity,
        shouldPlay: Boolean,
        initialPositionMs: Long = 0L
    ) {
        val isOnlineStream = track.audioFilePath.startsWith("http://") ||
            track.audioFilePath.startsWith("https://")
        val isUriPath = track.audioFilePath.startsWith("content://") || track.audioFilePath.startsWith("file://")
        val mediaUri: Uri = when {
            isOnlineStream -> Uri.parse(track.audioFilePath)
            isUriPath -> {
                val parsed = Uri.parse(track.audioFilePath)
                val accessible = runCatching {
                    getApplication<Application>().contentResolver.openAssetFileDescriptor(parsed, "r")?.use { true } ?: false
                }.getOrDefault(false)
                if (!accessible) {
                    showNotice(
                        if (isFaNow()) "فایل صوتی این قطعه روی گوشی پیدا نشد."
                        else "Audio file could not be accessed on device."
                    )
                    return
                }
                parsed
            }
            else -> {
                val file = File(track.audioFilePath)
                if (!file.exists()) {
                    showNotice(
                        if (isFaNow()) "فایل صوتی این قطعه در حافظه پیدا نشد."
                        else "Audio file was not found in storage."
                    )
                    return
                }
                Uri.fromFile(file)
            }
        }

        val maxPosMs = ((track.durationSec * 1000.0).toLong() - 500L).coerceAtLeast(0L)
        val safeStartMs = if (maxPosMs > 1000L) {
            initialPositionMs.coerceIn(0L, maxPosMs)
        } else {
            initialPositionMs.coerceAtLeast(0L)
        }

        if (track.isOnlineSource) {
            _onlineActiveTrack.value = track
            PlaybackService.activeOnlineTrack = track
        } else {
            _onlineActiveTrack.value = null
            PlaybackService.activeOnlineTrack = null
        }
        _activeTrackId.value = track.id
        _playbackProgress.value = PlaybackProgress(safeStartMs / 1000.0, track.durationSec)
        persistCheckpoint(track.id, safeStartMs)

        val artworkUri: Uri? = track.coverFilePath?.let { path ->
            when {
                path.startsWith("http://") || path.startsWith("https://") ||
                    path.startsWith("content://") || path.startsWith("file://") -> Uri.parse(path)
                else -> File(path).takeIf { it.exists() }?.let { Uri.fromFile(it) }
            }
        }

        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.album.ifBlank { "XXI Player" })
            .apply { if (artworkUri != null) setArtworkUri(artworkUri) }
            .build()

        val item = MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(mediaUri)
            .setMediaMetadata(metadata)
            .build()

        withConnectedController { controller ->
            controller.setMediaItem(item, safeStartMs)
            controller.volume = _volume.value
            controller.setPlaybackSpeed(_playbackRate.value)
            controller.prepare()
            if (shouldPlay) {
                controller.play()
                _isPlaying.value = true
                startPositionPolling()

                if (!track.isOnlineSource) {
                    val playedAt = System.currentTimeMillis()
                    val nextCount = track.playCount + 1
                    viewModelScope.launch {
                        repository.recordPlayback(track.id, playedAt, nextCount)
                    }
                }
            } else {
                controller.pause()
                _isPlaying.value = false
                stopPositionPolling()
            }
        }
    }

    fun togglePlay() {
        val state = uiState.value
        val active = state.activeTrack
        if (active == null) {
            val first = state.filteredTracks.firstOrNull() ?: state.allTracks.firstOrNull()
            if (first != null) loadAndPlayTrack(first, true)
            return
        }

        val resumeMs = (_playbackProgress.value.currentTimeSec * 1000.0).toLong().coerceAtLeast(0L)
        val existing = mediaController
        if (existing == null || !existing.isConnected) {
            loadAndPlayTrack(active, true, initialPositionMs = resumeMs)
            return
        }

        if (existing.currentMediaItem == null ||
            existing.currentMediaItem?.mediaId != active.id ||
            existing.playbackState == Player.STATE_IDLE
        ) {
            loadAndPlayTrack(active, true, initialPositionMs = resumeMs)
            return
        }

        val shouldPause = existing.isPlaying || existing.playWhenReady || _isPlaying.value
        if (shouldPause) {
            val pausePosMs = existing.currentPosition.coerceAtLeast(0L)
            existing.pause()
            _isPlaying.value = false
            _playbackProgress.value = _playbackProgress.value.copy(currentTimeSec = pausePosMs / 1000.0)
            stopPositionPolling()
            persistCheckpoint(active.id, pausePosMs)
        } else {
            existing.play()
            _isPlaying.value = true
            startPositionPolling()
        }
    }

    fun pauseForPreview() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            val posMs = controller.currentPosition.coerceAtLeast(0L)
            controller.pause()
            _isPlaying.value = false
            persistCheckpoint(_activeTrackId.value, posMs)
        }
    }

    fun handlePlayNext(fromTrackEnded: Boolean = false) {
        val controller = mediaController
        val state = uiState.value

        if (fromTrackEnded && _repeatMode.value == RepeatMode.ONE && controller != null) {
            controller.seekTo(0L)
            controller.play()
            _isPlaying.value = true
            _playbackProgress.value = _playbackProgress.value.copy(currentTimeSec = 0.0)
            persistCheckpoint(_activeTrackId.value, 0L)
            return
        }

        val activeOnline = state.activeTrack?.takeIf { it.isOnlineSource }
        if (activeOnline != null && PlaybackService.onlinePoolTracks.isNotEmpty()) {
            val onlinePool = PlaybackService.onlinePoolTracks
            val currentIdx = onlinePool.indexOfFirst { it.id == activeOnline.id }
            val isLast = currentIdx == onlinePool.lastIndex
            if (fromTrackEnded && isLast && _repeatMode.value == RepeatMode.OFF) {
                _isPlaying.value = false
                _playbackProgress.value = _playbackProgress.value.copy(currentTimeSec = 0.0)
                controller?.pause()
                controller?.seekTo(0L)
                return
            }
            val nextTrack = if (_shuffle.value && onlinePool.size > 1) {
                onlinePool.filter { it.id != activeOnline.id }.randomOrNull() ?: onlinePool.first()
            } else {
                val nextIdx = if (currentIdx >= 0) (currentIdx + 1) % onlinePool.size else 0
                onlinePool[nextIdx]
            }
            loadAndPlayTrack(nextTrack, true)
            return
        }

        val queue = _manualQueueIds.value
        if (queue.isNotEmpty()) {
            val nextId = queue.first()
            val remaining = queue.drop(1)
            _manualQueueIds.value = remaining
            persistManualQueue(remaining)
            val queuedTrack = state.allTracks.firstOrNull { it.id == nextId }
            if (queuedTrack != null) {
                loadAndPlayTrack(queuedTrack, true)
                return
            }
        }

        val pool = state.filteredTracks.ifEmpty { state.allTracks }
        if (pool.isEmpty()) return

        if (_shuffle.value && pool.size > 1) {
            val candidates = pool.filter { it.id != _activeTrackId.value }
            val pick = candidates.randomOrNull() ?: pool.first()
            loadAndPlayTrack(pick, true)
            return
        }

        val currentIdx = pool.indexOfFirst { it.id == _activeTrackId.value }
        val isLast = currentIdx == pool.lastIndex

        if (fromTrackEnded && isLast && _repeatMode.value == RepeatMode.OFF) {
            _isPlaying.value = false
            _playbackProgress.value = _playbackProgress.value.copy(currentTimeSec = 0.0)
            controller?.pause()
            controller?.seekTo(0L)
            return
        }

        val nextIdx = if (currentIdx >= 0) (currentIdx + 1) % pool.size else 0
        loadAndPlayTrack(pool[nextIdx], true)
    }

    fun handlePlayPrev() {
        val controller = mediaController
        if (controller != null && controller.currentPosition > 3000L && stateIsSeekable()) {
            controller.seekTo(0L)
            _playbackProgress.value = _playbackProgress.value.copy(currentTimeSec = 0.0)
            return
        }

        val state = uiState.value
        val activeOnline = state.activeTrack?.takeIf { it.isOnlineSource }
        if (activeOnline != null && PlaybackService.onlinePoolTracks.isNotEmpty()) {
            val onlinePool = PlaybackService.onlinePoolTracks
            val currentIdx = onlinePool.indexOfFirst { it.id == activeOnline.id }
            val prevIdx = if (currentIdx > 0) currentIdx - 1 else onlinePool.lastIndex
            loadAndPlayTrack(onlinePool[prevIdx], true)
            return
        }

        val pool = state.filteredTracks.ifEmpty { state.allTracks }
        if (pool.isEmpty()) return

        val currentIdx = pool.indexOfFirst { it.id == _activeTrackId.value }
        val prevIdx = if (currentIdx > 0) currentIdx - 1 else pool.lastIndex
        loadAndPlayTrack(pool[prevIdx], true)
    }

    private fun stateIsSeekable(): Boolean {
        return uiState.value.activeTrack?.isLiveRadio != true
    }

    fun seekTo(seconds: Double) {
        val dur = _playbackProgress.value.durationSec
        val clampedSec = if (dur > 0.0) seconds.coerceIn(0.0, dur) else seconds.coerceAtLeast(0.0)
        val clampedMs = (clampedSec * 1000.0).toLong()
        seekPollingHoldUntilMs = SystemClock.elapsedRealtime() + 650L
        _playbackProgress.value = _playbackProgress.value.copy(currentTimeSec = clampedSec)
        mediaController?.seekTo(clampedMs)
        persistCheckpoint(_activeTrackId.value, clampedMs)
    }

    fun setFastScrubSpeed(speed: Float) {
        val normalized = if (kotlin.math.abs(speed - 1.5f) < 0.1f) 1.5f else 2.0f
        if (_fastScrubSpeed.value == normalized) return
        _fastScrubSpeed.value = normalized
        if (_holdScrubDirection.value == 1) {
            mediaController?.setPlaybackSpeed(normalized)
        }
        viewModelScope.launch {
            preferences.saveFastScrubSpeed(normalized)
        }
    }

    fun startHoldFastForward() {
        val active = uiState.value.activeTrack ?: return
        val controller = mediaController
        if (controller == null || !controller.isConnected) {
            val resumeMs = (_playbackProgress.value.currentTimeSec * 1000.0).toLong().coerceAtLeast(0L)
            loadAndPlayTrack(active, false, initialPositionMs = resumeMs)
            return
        }
        if (_holdScrubDirection.value == 0) {
            holdWasPlaying = _isPlaying.value || controller.isPlaying || controller.playWhenReady
            holdOriginalRate = _playbackRate.value
        }
        holdScrubJob?.cancel()
        _holdScrubDirection.value = 1
        controller.setPlaybackSpeed(_fastScrubSpeed.value)
        if (!controller.isPlaying) {
            controller.play()
        }
        _isPlaying.value = true
        startPositionPolling()

        holdScrubJob = viewModelScope.launch {
            while (isActive && _holdScrubDirection.value == 1) {
                val c = mediaController
                if (c != null && c.isConnected) {
                    val posSec = (c.currentPosition / 1000.0).coerceAtLeast(0.0)
                    val durMs = c.duration
                    val durSec = if (durMs > 0 && durMs != androidx.media3.common.C.TIME_UNSET) {
                        durMs / 1000.0
                    } else {
                        _playbackProgress.value.durationSec
                    }
                    _playbackProgress.value = PlaybackProgress(posSec, durSec)
                }
                delay(70L)
            }
        }
    }

    fun startHoldRewind() {
        val active = uiState.value.activeTrack ?: return
        val controller = mediaController
        if (controller == null || !controller.isConnected) {
            val resumeMs = (_playbackProgress.value.currentTimeSec * 1000.0).toLong().coerceAtLeast(0L)
            loadAndPlayTrack(active, false, initialPositionMs = resumeMs)
            return
        }
        if (_holdScrubDirection.value == 0) {
            holdWasPlaying = _isPlaying.value || controller.isPlaying || controller.playWhenReady
            holdOriginalRate = _playbackRate.value
        }
        holdScrubJob?.cancel()
        _holdScrubDirection.value = -1
        controller.setPlaybackSpeed(1.0f)
        if (!controller.isPlaying) {
            controller.play()
        }
        _isPlaying.value = true
        stopPositionPolling()

        holdScrubJob = viewModelScope.launch {
            var virtualPosMs = controller.currentPosition.coerceAtLeast(0L).toDouble()
            val durMs = controller.duration
            val durSec = if (durMs > 0 && durMs != androidx.media3.common.C.TIME_UNSET) {
                durMs / 1000.0
            } else {
                _playbackProgress.value.durationSec
            }
            val tickMs = 120L
            while (isActive && _holdScrubDirection.value == -1) {
                val scrubSpeed = _fastScrubSpeed.value.toDouble()
                val netStepMs = tickMs * scrubSpeed
                virtualPosMs = (virtualPosMs - netStepMs).coerceAtLeast(0.0)
                seekPollingHoldUntilMs = SystemClock.elapsedRealtime() + 450L
                _playbackProgress.value = PlaybackProgress(virtualPosMs / 1000.0, durSec)

                val targetSeekMs = (virtualPosMs - tickMs * 0.5).toLong().coerceAtLeast(0L)
                controller.seekTo(targetSeekMs)

                if (virtualPosMs <= 0.0) {
                    delay(tickMs)
                    break
                }
                delay(tickMs)
            }
        }
    }

    fun stopHoldScrub() {
        val prevDir = _holdScrubDirection.value
        if (prevDir == 0 && holdScrubJob == null) return
        holdScrubJob?.cancel()
        holdScrubJob = null
        _holdScrubDirection.value = 0

        val controller = mediaController
        if (controller != null && controller.isConnected) {
            if (prevDir == -1) {
                val targetMs = (_playbackProgress.value.currentTimeSec * 1000.0).toLong().coerceAtLeast(0L)
                seekPollingHoldUntilMs = SystemClock.elapsedRealtime() + 500L
                controller.seekTo(targetMs)
                persistCheckpoint(_activeTrackId.value, targetMs)
            } else {
                persistCheckpoint(_activeTrackId.value, controller.currentPosition.coerceAtLeast(0L))
            }
            controller.setPlaybackSpeed(holdOriginalRate)
            if (!holdWasPlaying) {
                controller.pause()
                _isPlaying.value = false
                stopPositionPolling()
            } else {
                _isPlaying.value = true
                startPositionPolling()
            }
        }
    }

    fun setVolume(vol: Float) {
        val clamped = vol.coerceIn(0f, 1f)
        _volume.value = clamped
        mediaController?.volume = clamped
        viewModelScope.launch {
            preferences.saveVolume(clamped)
        }
    }

    fun toggleShuffle() {
        val next = !_shuffle.value
        _shuffle.value = next
        persistScope.launch {
            preferences.saveShuffle(next)
        }
    }

    fun cycleRepeatMode() {
        val next = when (_repeatMode.value) {
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
            RepeatMode.OFF -> RepeatMode.ALL
        }
        _repeatMode.value = next
        persistScope.launch {
            preferences.saveRepeatMode(next)
        }
    }

    fun setSleepTimer(minutes: Int?) {
        val isFa = isFaNow()
        sleepJob?.cancel()
        if (minutes == null) {
            _sleepMinutesLeft.value = null
            showNotice(if (isFa) "تایمر خواب خاموش شد." else "Sleep timer turned off.")
            return
        }

        _sleepMinutesLeft.value = minutes
        showNotice(if (isFa) "تایمر خواب روی $minutes دقیقه تنظیم شد." else "Sleep timer set for $minutes min.")

        sleepJob = viewModelScope.launch {
            var remaining = minutes
            while (remaining > 0 && isActive) {
                delay(60_000L)
                remaining -= 1
                if (remaining <= 0) {
                    _sleepMinutesLeft.value = null
                    mediaController?.pause()
                    _isPlaying.value = false
                    showNotice(
                        if (isFaNow()) "تایمر خواب به پایان رسید و پخش متوقف شد."
                        else "Sleep timer ended. Playback paused."
                    )
                } else {
                    _sleepMinutesLeft.value = remaining
                }
            }
        }
    }

    fun importFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val isFa = isFaNow()
        viewModelScope.launch {
            _isImporting.value = true
            try {
                val imported = repository.importFromUris(uris, isFa)
                if (imported.isEmpty()) {
                    showNotice(
                        if (isFa) "فایل صوتی معتبری پیدا نشد."
                        else "No valid audio files found."
                    )
                } else {
                    showNotice(
                        if (isFa) "${imported.size} آهنگ جدید اضافه شد."
                        else "${imported.size} tracks added to library."
                    )
                    if (_activeTrackId.value == null) {
                        loadAndPlayTrack(imported.first(), false)
                    }
                }
            } catch (_: Throwable) {
                showNotice(if (isFa) "افزودن فایل‌ها با خطا مواجه شد." else "Failed to import some files.")
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun loadStarterTracks() {
        val isFa = isFaNow()
        viewModelScope.launch {
            _isImporting.value = true
            try {
                val added = repository.loadStarterTracks(isFa)
                if (_activeTrackId.value == null && added.isNotEmpty()) {
                    _activeTrackId.value = added.first().id
                    _playbackProgress.value = PlaybackProgress(0.0, added.first().durationSec)
                }
                showNotice(
                    if (isFa) "قطعات نمونه به کتابخانه اضافه شدند."
                    else "Sample tracks loaded."
                )
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun enterSelectionWithTrack(id: String) {
        _isSelectionMode.value = true
        _selectedIds.value = setOf(id)
    }

    fun exitSelectionMode() {
        _isSelectionMode.value = false
        _selectedIds.value = emptySet()
    }

    fun toggleTrackSelection(id: String) {
        val current = _selectedIds.value
        _selectedIds.value = if (id in current) current - id else current + id
    }

    fun selectAllFiltered() {
        _selectedIds.value = uiState.value.filteredTracks.map { it.id }.toSet()
    }

    fun clearSelection() {
        _selectedIds.value = emptySet()
    }

    fun bulkDelete(idsToDelete: List<String>) {
        if (idsToDelete.isEmpty()) return
        val isFa = isFaNow()
        val idSet = idsToDelete.toSet()
        viewModelScope.launch {
            try {
                val currentAll = uiState.value.allTracks
                val remaining = currentAll.filter { it.id !in idSet }
                repository.deleteTracks(idsToDelete)

                val remainingQueue = _manualQueueIds.value.filter { it !in idSet }
                _manualQueueIds.value = remainingQueue
                persistManualQueue(remainingQueue)
                _selectedIds.value = emptySet()
                _isSelectionMode.value = false

                if (_activeTrackId.value in idSet) {
                    mediaController?.stop()
                    mediaController?.clearMediaItems()
                    _isPlaying.value = false
                    _playbackProgress.value = PlaybackProgress(0.0, 0.0)

                    if (remaining.isNotEmpty()) {
                        loadAndPlayTrack(remaining.first(), false)
                    } else {
                        _activeTrackId.value = null
                        persistScope.launch { preferences.savePlaybackCheckpoint(null, 0L) }
                    }
                }
                showNotice(
                    if (isFa) "${idsToDelete.size} آهنگ از فهرست حذف شد."
                    else "${idsToDelete.size} tracks removed."
                )
            } catch (_: Throwable) {
                showNotice(if (isFa) "حذف آهنگ‌ها با خطا مواجه شد." else "Failed to remove tracks.")
            }
        }
    }

    fun bulkQueue(ids: List<String>) {
        if (ids.isEmpty()) return
        val isFa = isFaNow()
        val existing = _manualQueueIds.value.toSet()
        val added = ids.filter { it !in existing && it != _activeTrackId.value }
        val updated = _manualQueueIds.value + added
        _manualQueueIds.value = updated
        persistManualQueue(updated)
        _isSelectionMode.value = false
        _selectedIds.value = emptySet()
        showNotice(
            if (isFa) "${ids.size} آهنگ به صف پخش اضافه شد."
            else "${ids.size} tracks added to queue."
        )
    }

    fun playNextInQueue(id: String) {
        val isFa = isFaNow()
        if (id == _activeTrackId.value) {
            showNotice(if (isFa) "این آهنگ هم‌اکنون در حال پخش است." else "This song is already playing.")
            return
        }
        val updated = listOf(id) + _manualQueueIds.value.filter { it != id }
        _manualQueueIds.value = updated
        persistManualQueue(updated)
        showNotice(if (isFa) "به‌عنوان آهنگ بعدی در صف قرار گرفت." else "Queued to play next.")
    }

    fun addTrackToQueue(id: String) {
        val isFa = isFaNow()
        if (id == _activeTrackId.value) {
            showNotice(if (isFa) "این آهنگ هم‌اکنون در حال پخش است." else "This song is already playing.")
            return
        }
        if (id in _manualQueueIds.value) {
            showNotice(if (isFa) "این آهنگ از قبل در صف پخش وجود دارد." else "This song is already in the queue.")
            return
        }
        val updated = _manualQueueIds.value + id
        _manualQueueIds.value = updated
        persistManualQueue(updated)
        showNotice(if (isFa) "به انتهای صف پخش اضافه شد." else "Added to playback queue.")
    }

    fun clearManualQueue() {
        _manualQueueIds.value = emptyList()
        persistManualQueue(emptyList())
        showNotice(if (isFaNow()) "صف پخش انتخابی پاک شد." else "Custom queue cleared.")
    }

    fun playCollection(collectionTracks: List<TrackEntity>) {
        if (collectionTracks.isEmpty()) return
        val first = collectionTracks.first()
        val remainingIds = collectionTracks.drop(1).map { it.id }
        _manualQueueIds.value = remainingIds
        persistManualQueue(remainingIds)
        loadAndPlayTrack(first, true)
        showNotice(
            if (isFaNow()) "پخش ${collectionTracks.size} آهنگ آغاز شد."
            else "Playing ${collectionTracks.size} tracks."
        )
    }

    fun setLibraryTab(tab: LibraryTab) {
        _libraryTab.value = tab
        _selectedAlbum.value = null
        _selectedArtist.value = null
        _isSelectionMode.value = false
        _selectedIds.value = emptySet()
    }

    fun selectAlbum(album: String?) {
        _selectedAlbum.value = album
    }

    fun selectArtist(artist: String?) {
        _selectedArtist.value = artist
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortMode(mode: SortMode) {
        _sortMode.value = mode
    }

    fun setMobileSheetOpen(open: Boolean) {
        _isMobileSheetOpen.value = open
    }

    fun jumpToActive() {
        val activeId = _activeTrackId.value ?: return
        if (activeId.startsWith("online_")) {
            _contentMode.value = AppContentMode.ONLINE
            _onlineTab.value = if (activeId.startsWith("online_radio_")) {
                OnlineExploreTab.RADIO
            } else {
                OnlineExploreTab.MUSIC
            }
            _isMobileSheetOpen.value = false
            return
        }
        _contentMode.value = AppContentMode.OFFLINE
        _libraryTab.value = LibraryTab.ALL
        _selectedAlbum.value = null
        _selectedArtist.value = null
        if (_searchQuery.value.isNotBlank()) {
            _searchQuery.value = ""
        }
        _isMobileSheetOpen.value = false
        viewModelScope.launch {
            delay(80L)
            _jumpSignal.value += 1
        }
    }

    fun setContentMode(mode: AppContentMode) {
        if (_contentMode.value == mode) return
        _contentMode.value = mode
        if (mode == AppContentMode.ONLINE) {
            val needFetch = when (_onlineTab.value) {
                OnlineExploreTab.MUSIC -> _onlineTracks.value.isEmpty()
                OnlineExploreTab.RADIO -> _radioStations.value.isEmpty()
            }
            if (needFetch && !_isOnlineLoading.value) {
                refreshOnlineContent()
            }
        }
    }

    fun setOnlineTab(tab: OnlineExploreTab) {
        if (_onlineTab.value == tab) return
        _onlineTab.value = tab
        _onlineError.value = null
        val needFetch = when (tab) {
            OnlineExploreTab.MUSIC -> _onlineTracks.value.isEmpty() || _onlineSearchQuery.value.isNotBlank()
            OnlineExploreTab.RADIO -> _radioStations.value.isEmpty() || _onlineSearchQuery.value.isNotBlank()
        }
        if (needFetch) {
            refreshOnlineContent()
        }
    }

    fun setOnlineSearchQuery(query: String) {
        _onlineSearchQuery.value = query
        onlineSearchDebounceJob?.cancel()
        onlineSearchDebounceJob = viewModelScope.launch {
            delay(460L)
            refreshOnlineContent()
        }
    }

    fun submitOnlineSearch() {
        onlineSearchDebounceJob?.cancel()
        refreshOnlineContent()
    }

    fun setRadioCategory(category: String) {
        if (_radioCategory.value == category && _radioStations.value.isNotEmpty()) return
        _radioCategory.value = category
        _onlineTab.value = OnlineExploreTab.RADIO
        refreshOnlineContent()
    }

    fun refreshOnlineContent() {
        if (!connectivityObserver.isOnline.value) {
            _isOnlineLoading.value = false
            _onlineError.value = if (isFaNow()) {
                "اینترنت متصل نیست."
            } else {
                "No internet connection."
            }
            return
        }
        onlineFetchJob?.cancel()
        onlineFetchJob = viewModelScope.launch {
            _isOnlineLoading.value = true
            _onlineError.value = null
            val tab = _onlineTab.value
            val q = _onlineSearchQuery.value.trim()
            try {
                if (tab == OnlineExploreTab.MUSIC) {
                    val tracks = if (q.isEmpty()) {
                        onlineRepository.fetchTrendingTracks()
                    } else {
                        onlineRepository.searchTracks(q)
                    }
                    _onlineTracks.value = tracks
                    if (PlaybackService.activeOnlineTrack?.isLiveRadio != true) {
                        PlaybackService.onlinePoolTracks = tracks.map { it.toTrackEntity() }
                    }
                } else {
                    val stations = onlineRepository.fetchRadioStations(
                        query = q,
                        categoryFilter = _radioCategory.value
                    )
                    _radioStations.value = stations
                    if (PlaybackService.activeOnlineTrack?.isLiveRadio == true) {
                        PlaybackService.onlinePoolTracks = stations.map { it.toTrackEntity() }
                    }
                }
            } catch (_: Throwable) {
                _onlineError.value = if (isFaNow()) {
                    "ارتباط با سرویس آنلاین برقرار نشد. لطفاً دوباره امتحان کنید."
                } else {
                    "Could not reach online music service. Please try again."
                }
            } finally {
                _isOnlineLoading.value = false
            }
        }
    }

    fun playOnlineTrack(track: OnlineTrack) {
        if (!connectivityObserver.isOnline.value) {
            showNotice(
                if (isFaNow()) "برای پخش آنلاین اینترنت را وصل کنید."
                else "Connect to the internet to stream."
            )
            return
        }
        val pool = _onlineTracks.value.map { it.toTrackEntity() }
        PlaybackService.onlinePoolTracks = pool
        loadAndPlayTrack(track.toTrackEntity(), shouldPlay = true)
    }

    fun playRadioStation(station: RadioStation) {
        if (!connectivityObserver.isOnline.value) {
            showNotice(
                if (isFaNow()) "برای پخش رادیو زنده اینترنت را وصل کنید."
                else "Connect to the internet to listen to live radio."
            )
            return
        }
        val pool = _radioStations.value.map { it.toTrackEntity() }
        PlaybackService.onlinePoolTracks = pool
        loadAndPlayTrack(station.toTrackEntity(), shouldPlay = true)
    }

    fun downloadOnlineTrack(track: OnlineTrack) {
        val isFa = isFaNow()
        if (!connectivityObserver.isOnline.value) {
            showNotice(if (isFa) "برای دانلود آهنگ به اینترنت متصل شوید." else "Connect to internet to download.")
            return
        }
        if (track.audiusId in _downloadingAudiusIds.value) return
        if (uiState.value.onlineState.downloadedAudiusIds.contains(track.audiusId)) {
            showNotice(if (isFa) "این آهنگ قبلاً در کتابخانه آفلاین ذخیره شده است." else "Already saved in your offline library.")
            return
        }
        _downloadingAudiusIds.value = _downloadingAudiusIds.value + track.audiusId
        showNotice(if (isFa) "دانلود «${track.title}» آغاز شد…" else "Downloading \"${track.title}\"…")
        viewModelScope.launch {
            try {
                onlineRepository.downloadTrackToOfflineLibrary(track, isFa)
                showNotice(
                    if (isFa) "«${track.title}» به کتابخانه آفلاین اضافه شد."
                    else "\"${track.title}\" saved to Offline Library."
                )
            } catch (_: Throwable) {
                showNotice(
                    if (isFa) "دانلود «${track.title}» ناموفق بود."
                    else "Failed to download \"${track.title}\"."
                )
            } finally {
                _downloadingAudiusIds.value = _downloadingAudiusIds.value - track.audiusId
            }
        }
    }

    fun setVocalIsolationMode(mode: VocalIsolationMode) {
        if (_vocalIsolationMode.value == mode) return
        _vocalIsolationMode.value = mode
        PlaybackService.vocalIsolationMode = mode
        viewModelScope.launch {
            preferences.saveVocalIsolationMode(mode)
        }
        val controller = mediaController
        if (controller != null && controller.isConnected) {
            val args = Bundle().apply {
                putString(PlaybackService.EXTRA_VOCAL_MODE, mode.name)
            }
            controller.sendCustomCommand(
                SessionCommand(PlaybackService.ACTION_SET_VOCAL_MODE, Bundle.EMPTY),
                args
            )
        }
        val isFa = isFaNow()
        showNotice(
            when (mode) {
                VocalIsolationMode.NORMAL -> if (isFa) "حالت صدا: عادی" else "Vocal mode: Normal"
                VocalIsolationMode.KARAOKE_INSTRUMENTAL -> if (isFa) "صدای خواننده کاهش یافت (حالت ملودی)" else "Vocals reduced (Instrumental)"
                VocalIsolationMode.VOCAL_FOCUS -> if (isFa) "تمرکز روی صدای خواننده فعال شد" else "Vocal focus enabled"
            }
        )
    }

    fun toggleFavorite(id: String) {
        if (id.startsWith("online_")) {
            val matchedOnline = _onlineTracks.value.firstOrNull { it.id == id }
            if (matchedOnline != null) {
                downloadOnlineTrack(matchedOnline)
            } else {
                showNotice(
                    if (isFaNow()) "این مورد در پخش زنده است؛ می‌توانید موزیک‌ها را دانلود و ذخیره کنید."
                    else "Live streams aren't saved to offline favorites."
                )
            }
            return
        }
        val target = uiState.value.allTracks.firstOrNull { it.id == id } ?: return
        val nextFav = !target.isFavorite
        viewModelScope.launch {
            repository.toggleFavorite(id, nextFav)
            if (id == _activeTrackId.value) {
                PlaybackService.latestSnapshot = PlaybackService.WidgetSnapshot(
                    trackId = target.id,
                    title = target.title,
                    artist = target.artist,
                    coverFilePath = target.coverFilePath,
                    isPlaying = _isPlaying.value,
                    isFavorite = nextFav
                )
                ToMusicWidgetProvider.updateAllWidgets(
                    context = getApplication(),
                    title = target.title,
                    artist = target.artist,
                    coverFilePath = target.coverFilePath,
                    isPlaying = _isPlaying.value,
                    isFavorite = nextFav
                )
                mediaController?.sendCustomCommand(
                    SessionCommand(PlaybackService.ACTION_SYNC_STATE, Bundle.EMPTY),
                    Bundle.EMPTY
                )
            }
        }
    }

    fun saveLyrics(trackId: String, plainLyrics: String?, syncedLyrics: String?) {
        if (trackId.startsWith("online_")) {
            val currentOnline = _onlineActiveTrack.value
            if (currentOnline != null && currentOnline.id == trackId) {
                _onlineActiveTrack.value = currentOnline.copy(
                    plainLyrics = plainLyrics,
                    syncedLyrics = syncedLyrics
                )
            }
            return
        }
        viewModelScope.launch {
            repository.saveLyrics(trackId, plainLyrics, syncedLyrics)
        }
    }

    fun saveTrackDetails(id: String, title: String, artist: String, album: String) {
        if (id.startsWith("online_")) {
            showNotice(if (isFaNow()) "امکان ویرایش برچسب برای پخش آنلاین وجود ندارد." else "Tag editing is available for offline tracks.")
            return
        }
        val isFa = isFaNow()
        viewModelScope.launch {
            repository.updateMetadata(id, title, artist, album)
            showNotice(if (isFa) "مشخصات آهنگ به‌روزرسانی شد." else "Track details updated.")
        }
    }

    fun selectEqPreset(preset: EqPreset) {
        if (preset == EqPreset.CUSTOM) return
        _eqPreset.value = preset
        val gains = preset.gainsDb.toList()
        _eqGains.value = gains
        sendEqCommand(gains)
        persistEq()
    }

    fun changeEqBand(index: Int, db: Int) {
        _eqPreset.value = EqPreset.CUSTOM
        val updated = _eqGains.value.mapIndexed { idx, old -> if (idx == index) db else old }
        _eqGains.value = updated
        sendEqCommand(updated)
        persistEq()
    }

    fun changePlaybackRate(rate: Float) {
        val clamped = rate.coerceIn(0.75f, 1.5f)
        _playbackRate.value = clamped
        mediaController?.setPlaybackSpeed(clamped)
        persistEq()
    }

    private fun sendEqCommand(gains: List<Int>) {
        val controller = mediaController ?: return
        val args = Bundle().apply {
            putIntArray(PlaybackService.EXTRA_EQ_GAINS, gains.toIntArray())
        }
        controller.sendCustomCommand(
            SessionCommand(PlaybackService.ACTION_SET_EQ, Bundle.EMPTY),
            args
        )
    }

    private fun persistEq() {
        viewModelScope.launch {
            preferences.saveEqSettings(_eqPreset.value, _eqGains.value, _playbackRate.value)
        }
    }

    fun openLyricsModal(trackId: String?) {
        _modalTrackId.value = trackId
        _showLyricsModal.value = true
    }

    fun closeLyricsModal() {
        _showLyricsModal.value = false
    }

    fun openRingtoneModal(trackId: String?) {
        if (trackId?.startsWith("online_") == true) {
            showNotice(
                if (isFaNow()) "ابتدا آهنگ را دانلود کنید تا بتوانید زنگ گوشی بسازید."
                else "Download the track first to create a ringtone."
            )
            return
        }
        _modalTrackId.value = trackId
        _showRingtoneModal.value = true
    }

    fun closeRingtoneModal() {
        _showRingtoneModal.value = false
    }

    fun openEqModal() {
        _showEqModal.value = true
    }

    fun closeEqModal() {
        _showEqModal.value = false
    }

    fun openEditModal(trackId: String?) {
        _modalTrackId.value = trackId
        _showEditModal.value = true
    }

    fun closeEditModal() {
        _showEditModal.value = false
    }

    fun openSettingsModal() {
        _showSettingsModal.value = true
    }

    fun closeSettingsModal() {
        _showSettingsModal.value = false
    }

    private fun filterAndSortTracks(
        tracks: List<TrackEntity>,
        filter: LibraryFilterState,
        isFa: Boolean
    ): List<TrackEntity> {
        val unknownAlbum = if (isFa) "آلبوم ناشناس" else "Unknown Album"
        val unknownArtist = if (isFa) "هنرمند ناشناس" else "Unknown Artist"
        val query = filter.searchQuery.trim().lowercase()
        val filtered = tracks.filter { track ->
            when (filter.libraryTab) {
                LibraryTab.FAVORITES -> if (!track.isFavorite) return@filter false
                LibraryTab.RECENT -> if (track.lastPlayedAt == null) return@filter false
                LibraryTab.ALBUMS -> if (filter.selectedAlbum != null) {
                    val alb = track.album.trim().ifEmpty { unknownAlbum }
                    if (alb != filter.selectedAlbum) return@filter false
                }
                LibraryTab.ARTISTS -> if (filter.selectedArtist != null) {
                    val art = track.artist.trim().ifEmpty { unknownArtist }
                    if (art != filter.selectedArtist) return@filter false
                }
                LibraryTab.ALL -> Unit
            }
            if (query.isEmpty()) true
            else {
                track.title.lowercase().contains(query) ||
                    track.artist.lowercase().contains(query) ||
                    track.album.lowercase().contains(query)
            }
        }

        if (filter.libraryTab == LibraryTab.RECENT) {
            return filtered.sortedByDescending { it.lastPlayedAt ?: 0L }
        }

        return when (filter.sortMode) {
            SortMode.TITLE_ASC -> filtered.sortedBy { it.title.lowercase() }
            SortMode.ARTIST_ASC -> filtered.sortedBy { it.artist.lowercase() }
            SortMode.DURATION_DESC -> filtered.sortedByDescending { it.durationSec }
            SortMode.DATE_DESC -> filtered.sortedByDescending { it.addedAt }
        }
    }

    private fun buildAlbumGroups(tracks: List<TrackEntity>, searchQuery: String, isFa: Boolean): List<AlbumGroup> {
        val unknownAlbum = if (isFa) "آلبوم ناشناس" else "Unknown Album"
        val unknownArtist = if (isFa) "هنرمند ناشناس" else "Unknown Artist"
        val q = searchQuery.trim().lowercase()
        val grouped = tracks.groupBy { it.album.trim().ifEmpty { unknownAlbum } }
        return grouped.mapNotNull { (name, groupTracks) ->
            val artists = groupTracks.map { it.artist.trim() }.filter { it.isNotEmpty() }.distinct()
            val artistSummary = when {
                artists.isEmpty() -> unknownArtist
                artists.size <= 2 -> artists.joinToString(if (isFa) "، " else ", ")
                else -> if (isFa) "${artists.first()} و ${artists.size - 1} هنرمند دیگر" else "${artists.first()} & ${artists.size - 1} more"
            }
            if (q.isNotEmpty() && !name.lowercase().contains(q) && !artistSummary.lowercase().contains(q)) {
                return@mapNotNull null
            }
            AlbumGroup(
                name = name,
                artistSummary = artistSummary,
                tracks = groupTracks,
                totalDurationSec = groupTracks.sumOf { it.durationSec },
                coverFilePath = groupTracks.firstOrNull { !it.coverFilePath.isNullOrBlank() }?.coverFilePath,
                accentHue = groupTracks.firstOrNull()?.accentHue ?: 218
            )
        }.sortedWith(compareByDescending<AlbumGroup> { it.tracks.size }.thenBy { it.name })
    }

    private fun buildArtistGroups(tracks: List<TrackEntity>, searchQuery: String, isFa: Boolean): List<ArtistGroup> {
        val unknownArtist = if (isFa) "هنرمند ناشناس" else "Unknown Artist"
        val unknownAlbum = if (isFa) "آلبوم ناشناس" else "Unknown Album"
        val q = searchQuery.trim().lowercase()
        val grouped = tracks.groupBy { it.artist.trim().ifEmpty { unknownArtist } }
        return grouped.mapNotNull { (name, groupTracks) ->
            if (q.isNotEmpty() && !name.lowercase().contains(q)) {
                return@mapNotNull null
            }
            val albumCount = groupTracks.map { it.album.trim().ifEmpty { unknownAlbum } }.distinct().size
            ArtistGroup(
                name = name,
                tracks = groupTracks,
                albumCount = albumCount,
                totalDurationSec = groupTracks.sumOf { it.durationSec },
                coverFilePath = groupTracks.firstOrNull { !it.coverFilePath.isNullOrBlank() }?.coverFilePath,
                accentHue = groupTracks.firstOrNull()?.accentHue ?: 218
            )
        }.sortedWith(compareByDescending<ArtistGroup> { it.tracks.size }.thenBy { it.name })
    }

    private fun buildUpNext(
        activeTrack: TrackEntity?,
        allTracks: List<TrackEntity>,
        filteredTracks: List<TrackEntity>,
        manualQueueIds: List<String>
    ): List<TrackEntity> {
        if (activeTrack == null) return emptyList()
        val byId = allTracks.associateBy { it.id }
        val queued = manualQueueIds.mapNotNull { byId[it] }.filter { it.id != activeTrack.id }
        if (queued.isNotEmpty()) return queued

        val list = filteredTracks.ifEmpty { allTracks }
        val idx = list.indexOfFirst { it.id == activeTrack.id }
        if (idx == -1) return list.take(9)
        return (list.drop(idx + 1) + list.take(idx)).take(9)
    }

    override fun onCleared() {
        val activeId = _activeTrackId.value
        val controller = mediaController
        val posMs = if (controller != null && controller.isConnected && controller.currentMediaItem != null) {
            controller.currentPosition.coerceAtLeast(0L)
        } else {
            (_playbackProgress.value.currentTimeSec * 1000.0).toLong().coerceAtLeast(0L)
        }
        if (activeId != null) {
            persistScope.launch {
                preferences.savePlaybackCheckpoint(activeId, posMs)
            }
        }
        PlaybackService.onManualQueueUpdated = null
        PlaybackService.onServiceClosedPlayback = null
        stopPositionPolling()
        holdScrubJob?.cancel()
        mediaObserverJob?.cancel()
        noticeJob?.cancel()
        sleepJob?.cancel()
        connectivityObserver.unregister()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }
}
