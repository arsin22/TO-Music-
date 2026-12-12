package com.example.audio

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.DeviceInfo
import androidx.media3.common.FlagSet
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Metadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.text.Cue
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.TeeAudioProcessor
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.PlayerPreferences
import com.example.data.model.NotificationStyle
import com.example.data.model.RepeatMode
import com.example.data.model.TrackEntity
import com.example.data.model.VocalIsolationMode
import com.example.widget.ToMusicWidgetProvider
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.IdentityHashMap
import kotlin.math.abs

class PlaybackService : MediaSessionService() {

    data class WidgetSnapshot(
        val trackId: String,
        val title: String,
        val artist: String,
        val coverFilePath: String?,
        val isPlaying: Boolean,
        val isFavorite: Boolean
    )

    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null
    private var forwardingPlayer: ForwardingPlayer? = null
    private var equalizer: Equalizer? = null
    private var latestGainsDb: IntArray = intArrayOf(0, 0, 0, 0, 0)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val persistScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var periodicCheckpointJob: Job? = null
    private var notifTickJob: Job? = null
    private var lastNotifSecond: Long = -1L

    private val favoriteCommand = SessionCommand(ACTION_TOGGLE_FAVORITE, Bundle.EMPTY)
    private val closeCommand = SessionCommand(ACTION_CLOSE_PLAYER, Bundle.EMPTY)
    private val eqCommand = SessionCommand(ACTION_SET_EQ, Bundle.EMPTY)
    private val syncMetaCommand = SessionCommand(ACTION_SYNC_STATE, Bundle.EMPTY)
    private val notifStyleCommand = SessionCommand(ACTION_SET_NOTIF_STYLE, Bundle.EMPTY)
    private val vocalModeCommand = SessionCommand(ACTION_SET_VOCAL_MODE, Bundle.EMPTY)

    companion object {
        const val ACTION_SET_EQ = "com.example.action.SET_EQ"
        const val ACTION_TOGGLE_FAVORITE = "com.example.action.TOGGLE_FAVORITE"
        const val ACTION_CLOSE_PLAYER = "com.example.action.CLOSE_PLAYER"
        const val ACTION_SYNC_STATE = "com.example.action.SYNC_STATE"
        const val ACTION_SET_NOTIF_STYLE = "com.example.action.SET_NOTIF_STYLE"
        const val ACTION_SET_VOCAL_MODE = "com.example.action.SET_VOCAL_MODE"

        const val ACTION_WIDGET_TOGGLE_PLAY = "com.example.action.WIDGET_TOGGLE_PLAY"
        const val ACTION_WIDGET_NEXT = "com.example.action.WIDGET_NEXT"
        const val ACTION_WIDGET_PREV = "com.example.action.WIDGET_PREV"
        const val ACTION_WIDGET_TOGGLE_FAVORITE = "com.example.action.WIDGET_TOGGLE_FAVORITE"

        const val EXTRA_EQ_GAINS = "extra_eq_gains"
        const val EXTRA_VOCAL_MODE = "extra_vocal_mode"
        private val TARGET_BAND_FREQS_HZ = intArrayOf(60, 230, 910, 3600, 14000)

        @Volatile
        var latestSnapshot: WidgetSnapshot? = null

        @Volatile
        var shuffleEnabled: Boolean = false

        @Volatile
        var repeatModeSetting: RepeatMode = RepeatMode.ALL

        @Volatile
        var orderedPoolIds: List<String> = emptyList()

        @Volatile
        var onlinePoolTracks: List<TrackEntity> = emptyList()

        @Volatile
        var activeOnlineTrack: TrackEntity? = null

        @Volatile
        var vocalIsolationMode: VocalIsolationMode = VocalIsolationMode.NORMAL

        @Volatile
        var manualQueueIds: List<String> = emptyList()

        @Volatile
        var onManualQueueUpdated: ((List<String>) -> Unit)? = null

        @Volatile
        var onServiceClosedPlayback: (() -> Unit)? = null

        @Volatile
        var notificationStyle: NotificationStyle = NotificationStyle.SYSTEM_NATIVE

        @Volatile
        var latestTrackDurationMs: Long = 0L
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()

        setMediaNotificationProvider(XxiMediaNotificationProvider(applicationContext))

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val vocalProcessor = VocalIsolationAudioProcessor()
        val spectrumProcessor = TeeAudioProcessor(SpectrumAudioSink())
        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(vocalProcessor, spectrumProcessor))
                    .build()
            }
        }

        val rawPlayer = ExoPlayer.Builder(this, renderersFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        exoPlayer = rawPlayer

        val listenerWrappers = IdentityHashMap<Player.Listener, Player.Listener>()

        val wrappedPlayer = object : ForwardingPlayer(rawPlayer) {
            private val forwardingSelf: ForwardingPlayer get() = this

            private fun augmentCommands(commands: Player.Commands): Player.Commands {
                return commands.buildUpon()
                    .add(Player.COMMAND_SEEK_TO_NEXT)
                    .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                    .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                    .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                    .build()
            }

            override fun addListener(listener: Player.Listener) {
                val proxy = listenerWrappers.getOrPut(listener) {
                    AugmentingPlayerListener(
                        delegate = listener,
                        playerOverride = forwardingSelf,
                        augment = ::augmentCommands
                    )
                }
                super.addListener(proxy)
            }

            override fun removeListener(listener: Player.Listener) {
                val proxy = listenerWrappers.remove(listener) ?: listener
                super.removeListener(proxy)
            }

            override fun getAvailableCommands(): Player.Commands {
                return augmentCommands(super.getAvailableCommands())
            }

            override fun isCommandAvailable(command: Int): Boolean {
                return when (command) {
                    Player.COMMAND_SEEK_TO_NEXT,
                    Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                    Player.COMMAND_SEEK_TO_PREVIOUS,
                    Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> true
                    else -> super.isCommandAvailable(command)
                }
            }

            override fun hasNextMediaItem(): Boolean = true
            override fun hasPreviousMediaItem(): Boolean = true

            override fun seekToNext() {
                handleSkipNext(fromTrackEnded = false)
            }

            override fun seekToNextMediaItem() {
                handleSkipNext(fromTrackEnded = false)
            }

            override fun seekToPrevious() {
                handleSkipPrev()
            }

            override fun getMediaMetadata(): MediaMetadata {
                val base = super.getMediaMetadata()
                val extras = Bundle(base.extras ?: Bundle.EMPTY).apply {
                    putInt("xxi_notif_style", notificationStyle.ordinal)
                }
                return base.buildUpon().setExtras(extras).build()
            }

            override fun seekToPreviousMediaItem() {
                handleSkipPrev()
            }
        }
        forwardingPlayer = wrappedPlayer

        rawPlayer.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                attachEqualizer(audioSessionId)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (!isPlaying) {
                    AudioSpectrumHolder.clear()
                    stopPeriodicCheckpoints()
                    stopNotifProgressTicker()
                    persistCurrentCheckpoint()
                } else {
                    startPeriodicCheckpoints()
                    startNotifProgressTicker()
                }
                refreshSnapshotAndUi(isPlayingOverride = isPlaying)
                requestCustomNotificationRefresh()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val id = mediaItem?.mediaId
                if (!id.isNullOrBlank()) {
                    persistCurrentCheckpoint(trackIdOverride = id, posMsOverride = rawPlayer.currentPosition.coerceAtLeast(0L))
                    serviceScope.launch {
                        val track = resolveTrackByIdOrMetadata(id, mediaItem)
                        if (track != null) {
                            latestTrackDurationMs = (track.durationSec * 1000.0).toLong().coerceAtLeast(0L)
                            updateSnapshot(track, rawPlayer.isPlaying)
                            updateSessionCustomLayout(track.isFavorite)
                            requestCustomNotificationRefresh()
                        }
                    }
                }
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK ||
                    reason == Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT
                ) {
                    persistCurrentCheckpoint()
                    requestCustomNotificationRefresh()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    handleSkipNext(fromTrackEnded = true)
                } else if (playbackState == Player.STATE_READY) {
                    requestCustomNotificationRefresh()
                }
            }
        })

        serviceScope.launch {
            val prefsRepo = PlayerPreferences(applicationContext)
            val appearance = prefsRepo.appearanceSettingsFlow.first()
            notificationStyle = appearance.notificationStyle
            val prefs = prefsRepo.eqSettingsFlow.first()
            latestGainsDb = prefs.gainsDb.toIntArray()
            vocalIsolationMode = prefs.vocalIsolationMode
            rawPlayer.volume = prefs.volume
            rawPlayer.setPlaybackSpeed(prefs.playbackRate)
            if (rawPlayer.audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
                attachEqualizer(rawPlayer.audioSessionId)
            }
            val resume = prefsRepo.playbackResumeFlow.first()
            if (orderedPoolIds.isEmpty()) {
                shuffleEnabled = resume.shuffle
                repeatModeSetting = resume.repeatMode
                if (manualQueueIds.isEmpty()) {
                    manualQueueIds = resume.manualQueueIds
                }
            }
            requestCustomNotificationRefresh()
            mediaSession?.let { sess ->
                if (rawPlayer.mediaItemCount > 0) {
                    onUpdateNotification(sess, rawPlayer.playWhenReady)
                }
            }
        }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, wrappedPlayer)
            .setSessionActivity(pendingIntent)
            .setBitmapLoader(XxiMediaBitmapLoader(applicationContext))
            .setCustomLayout(buildCustomButtons(isFavorite = false))
            .setCallback(object : MediaSession.Callback {
                override fun onConnect(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo
                ): MediaSession.ConnectionResult {
                    val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                        .buildUpon()
                        .add(eqCommand)
                        .add(favoriteCommand)
                        .add(closeCommand)
                        .add(syncMetaCommand)
                        .add(notifStyleCommand)
                        .add(vocalModeCommand)
                        .build()
                    val playerCommands = MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS
                        .buildUpon()
                        .add(Player.COMMAND_SEEK_TO_NEXT)
                        .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                        .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                        .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                        .build()
                    return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                        .setAvailableSessionCommands(sessionCommands)
                        .setAvailablePlayerCommands(playerCommands)
                        .build()
                }

                override fun onCustomCommand(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    customCommand: SessionCommand,
                    args: Bundle
                ): ListenableFuture<SessionResult> {
                    when (customCommand.customAction) {
                        ACTION_SET_EQ -> {
                            val gains = args.getIntArray(EXTRA_EQ_GAINS)
                            if (gains != null && gains.size == 5) {
                                latestGainsDb = gains.copyOf()
                                applyEqGains(latestGainsDb)
                            }
                            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                        }

                        ACTION_TOGGLE_FAVORITE -> {
                            toggleCurrentFavoriteFromService()
                            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                        }

                        ACTION_CLOSE_PLAYER -> {
                            closePlaybackAndNotification()
                            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                        }

                        ACTION_SYNC_STATE -> {
                            refreshSnapshotAndUi()
                            requestCustomNotificationRefresh()
                            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                        }

                        ACTION_SET_VOCAL_MODE -> {
                            val modeName = args.getString(EXTRA_VOCAL_MODE)
                            vocalIsolationMode = VocalIsolationMode.entries.firstOrNull { it.name == modeName }
                                ?: VocalIsolationMode.NORMAL
                            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                        }

                        ACTION_SET_NOTIF_STYLE -> {
                            lastNotifSecond = -1L
                            if (notificationStyle == NotificationStyle.CUSTOM_CAPSULE) {
                                startNotifProgressTicker()
                            } else {
                                stopNotifProgressTicker()
                            }
                            val meta = wrappedPlayer.mediaMetadata
                            val events = Player.Events(
                                FlagSet.Builder()
                                    .add(Player.EVENT_MEDIA_METADATA_CHANGED)
                                    .build()
                            )
                            listenerWrappers.values.forEach { proxy ->
                                proxy.onMediaMetadataChanged(meta)
                                proxy.onEvents(wrappedPlayer, events)
                            }
                            mediaSession?.let { onUpdateNotification(it) }
                            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                        }
                    }
                    return super.onCustomCommand(session, controller, customCommand, args)
                }

                @OptIn(UnstableApi::class)
                override fun onPlaybackResumption(
                    mediaSession: MediaSession,
                    controller: MediaSession.ControllerInfo
                ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
                    val future = SettableFuture.create<MediaSession.MediaItemsWithStartPosition>()
                    serviceScope.launch {
                        runCatching {
                            val all = withContext(Dispatchers.IO) {
                                AppDatabase.getInstance(applicationContext).trackDao().getAllTracksOnce()
                            }
                            val resume = withContext(Dispatchers.IO) {
                                PlayerPreferences(applicationContext).playbackResumeFlow.first()
                            }
                            val candidate = resume.lastTrackId?.let { id -> all.firstOrNull { it.id == id } }
                                ?: latestSnapshot?.trackId?.let { id -> all.firstOrNull { it.id == id } }
                                ?: all.maxByOrNull { it.lastPlayedAt ?: 0L }
                                ?: all.firstOrNull()
                            val mediaUri = candidate?.let { resolvePlayableUri(it.audioFilePath) }
                            if (candidate != null && mediaUri != null) {
                                val artworkUri = candidate.coverFilePath?.let { path ->
                                    when {
                                        path.startsWith("content://") || path.startsWith("file://") -> Uri.parse(path)
                                        else -> File(path).takeIf { it.exists() }?.let { Uri.fromFile(it) }
                                    }
                                }
                                val metadata = MediaMetadata.Builder()
                                    .setTitle(candidate.title)
                                    .setArtist(candidate.artist)
                                    .setAlbumTitle(candidate.album.ifBlank { "XXI Player" })
                                    .apply { if (artworkUri != null) setArtworkUri(artworkUri) }
                                    .build()
                                val item = MediaItem.Builder()
                                    .setMediaId(candidate.id)
                                    .setUri(mediaUri)
                                    .setMediaMetadata(metadata)
                                    .build()
                                val rawStart = if (candidate.id == resume.lastTrackId) resume.lastPositionMs else 0L
                                val maxPosMs = ((candidate.durationSec * 1000.0).toLong() - 500L).coerceAtLeast(0L)
                                val safeStart = if (maxPosMs > 1000L) rawStart.coerceIn(0L, maxPosMs) else rawStart.coerceAtLeast(0L)
                                MediaSession.MediaItemsWithStartPosition(listOf(item), 0, safeStart)
                            } else {
                                null
                            }
                        }.onSuccess { result ->
                            if (result != null) {
                                future.set(result)
                            } else {
                                future.setException(IllegalStateException("No playable track available"))
                            }
                        }.onFailure { err ->
                            future.setException(err)
                        }
                    }
                    return future
                }
            })
            .build()
        mediaSession?.let { addSession(it) }
    }

    @OptIn(UnstableApi::class)
    private fun buildCustomButtons(isFavorite: Boolean): List<CommandButton> {
        val favBtn = CommandButton.Builder(
            if (isFavorite) CommandButton.ICON_HEART_FILLED else CommandButton.ICON_HEART_UNFILLED
        )
            .setCustomIconResId(
                if (isFavorite) R.drawable.ic_notif_heart_filled else R.drawable.ic_notif_heart_outline
            )
            .setSessionCommand(favoriteCommand)
            .setDisplayName(getString(R.string.notif_favorite_action))
            .setEnabled(true)
            .build()

        val closeBtn = CommandButton.Builder(CommandButton.ICON_UNDEFINED)
            .setCustomIconResId(R.drawable.ic_notif_close)
            .setSessionCommand(closeCommand)
            .setDisplayName(getString(R.string.close_action))
            .setEnabled(true)
            .build()

        return listOf(favBtn, closeBtn)
    }

    @OptIn(UnstableApi::class)
    private fun updateSessionCustomLayout(isFavorite: Boolean) {
        mediaSession?.setCustomLayout(buildCustomButtons(isFavorite))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        mediaSession?.let { addSession(it) }
        when (intent?.action) {
            ACTION_WIDGET_TOGGLE_PLAY -> {
                promoteForegroundForWidgetColdStart()
                handleWidgetTogglePlay()
            }
            ACTION_WIDGET_NEXT -> {
                promoteForegroundForWidgetColdStart()
                handleSkipNext(fromTrackEnded = false)
            }
            ACTION_WIDGET_PREV -> {
                promoteForegroundForWidgetColdStart()
                handleSkipPrev()
            }
            ACTION_WIDGET_TOGGLE_FAVORITE -> toggleCurrentFavoriteFromService()
        }
        return super.onStartCommand(intent, flags, startId)
    }

    @OptIn(UnstableApi::class)
    private fun promoteForegroundForWidgetColdStart() {
        val player = exoPlayer ?: return
        if (player.mediaItemCount > 0 && player.playbackState != Player.STATE_IDLE) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            if (nm != null && nm.getNotificationChannel(XxiMediaNotificationProvider.CHANNEL_ID) == null) {
                val ch = NotificationChannel(
                    XxiMediaNotificationProvider.CHANNEL_ID,
                    getString(R.string.playback_notification_channel),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    setShowBadge(false)
                    setSound(null, null)
                    enableVibration(false)
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                }
                nm.createNotificationChannel(ch)
            }
        }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            this.flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentPending = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snap = latestSnapshot
        val tempNotif = NotificationCompat.Builder(this, XxiMediaNotificationProvider.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_music)
            .setContentTitle(snap?.title?.takeIf { it.isNotBlank() } ?: getString(R.string.brand_wordmark))
            .setContentText(snap?.artist?.takeIf { it.isNotBlank() } ?: getString(R.string.now_playing))
            .setContentIntent(contentPending)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .build()

        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        runCatching {
            ServiceCompat.startForeground(
                this,
                DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID,
                tempNotif,
                fgsType
            )
        }
    }

    private fun handleWidgetTogglePlay() {
        val player = exoPlayer ?: return
        if (player.mediaItemCount > 0 && player.playbackState != Player.STATE_IDLE) {
            if (player.isPlaying) {
                player.pause()
                persistCurrentCheckpoint()
            } else {
                player.play()
            }
            return
        }
        serviceScope.launch {
            val all = withContext(Dispatchers.IO) {
                AppDatabase.getInstance(applicationContext).trackDao().getAllTracksOnce()
            }
            val resume = withContext(Dispatchers.IO) {
                PlayerPreferences(applicationContext).playbackResumeFlow.first()
            }
            val candidate = resume.lastTrackId?.let { id -> all.firstOrNull { it.id == id } }
                ?: latestSnapshot?.trackId?.let { id -> all.firstOrNull { it.id == id } }
                ?: all.maxByOrNull { it.lastPlayedAt ?: 0L }
                ?: all.firstOrNull()
            if (candidate != null) {
                val startPosMs = if (candidate.id == resume.lastTrackId) resume.lastPositionMs else 0L
                playTrackInternal(candidate, recordStats = true, startPositionMs = startPosMs)
            } else {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private fun handleSkipNext(fromTrackEnded: Boolean) {
        val player = exoPlayer ?: return
        if (fromTrackEnded && repeatModeSetting == RepeatMode.ONE && player.mediaItemCount > 0) {
            player.seekTo(0L)
            player.play()
            return
        }

        serviceScope.launch {
            val currentId = player.currentMediaItem?.mediaId ?: latestSnapshot?.trackId
            if (currentId != null && currentId.startsWith("online_") && onlinePoolTracks.isNotEmpty()) {
                val onlinePool = onlinePoolTracks
                val currentIdx = onlinePool.indexOfFirst { it.id == currentId }
                val isLast = currentIdx == onlinePool.lastIndex
                if (fromTrackEnded && isLast && repeatModeSetting == RepeatMode.OFF) {
                    player.pause()
                    player.seekTo(0L)
                    refreshSnapshotAndUi(isPlayingOverride = false)
                    return@launch
                }
                val nextTrack = if (shuffleEnabled && onlinePool.size > 1) {
                    onlinePool.filter { it.id != currentId }.randomOrNull() ?: onlinePool.first()
                } else {
                    val nextIdx = if (currentIdx >= 0) (currentIdx + 1) % onlinePool.size else 0
                    onlinePool[nextIdx]
                }
                activeOnlineTrack = nextTrack
                playTrackInternal(nextTrack, recordStats = false)
                return@launch
            }

            val all = withContext(Dispatchers.IO) {
                AppDatabase.getInstance(applicationContext).trackDao().getAllTracksOnce()
            }
            if (all.isEmpty()) {
                if (player.mediaItemCount == 0) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
                return@launch
            }

            val queue = manualQueueIds
            if (queue.isNotEmpty()) {
                val nextId = queue.first()
                val remaining = queue.drop(1)
                manualQueueIds = remaining
                onManualQueueUpdated?.invoke(remaining)
                val queuedTrack = all.firstOrNull { it.id == nextId }
                if (queuedTrack != null) {
                    playTrackInternal(queuedTrack, recordStats = true)
                    return@launch
                }
            }

            val pool = resolveOrderedPool(all)
            if (pool.isEmpty()) {
                if (player.mediaItemCount == 0) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
                return@launch
            }

            if (shuffleEnabled && pool.size > 1) {
                val candidates = pool.filter { it.id != currentId }
                val pick = candidates.randomOrNull() ?: pool.first()
                playTrackInternal(pick, recordStats = true)
                return@launch
            }

            val currentIdx = pool.indexOfFirst { it.id == currentId }
            val isLast = currentIdx == pool.lastIndex
            if (fromTrackEnded && isLast && repeatModeSetting == RepeatMode.OFF) {
                player.pause()
                player.seekTo(0L)
                refreshSnapshotAndUi(isPlayingOverride = false)
                return@launch
            }

            val nextIdx = if (currentIdx >= 0) (currentIdx + 1) % pool.size else 0
            playTrackInternal(pool[nextIdx], recordStats = true)
        }
    }

    private fun handleSkipPrev() {
        val player = exoPlayer ?: return
        if (player.mediaItemCount > 0 && player.currentPosition > 3000L) {
            player.seekTo(0L)
            return
        }

        serviceScope.launch {
            val currentId = player.currentMediaItem?.mediaId ?: latestSnapshot?.trackId
            if (currentId != null && currentId.startsWith("online_") && onlinePoolTracks.isNotEmpty()) {
                val onlinePool = onlinePoolTracks
                val currentIdx = onlinePool.indexOfFirst { it.id == currentId }
                val prevIdx = if (currentIdx > 0) currentIdx - 1 else onlinePool.lastIndex
                val prevTrack = onlinePool[prevIdx]
                activeOnlineTrack = prevTrack
                playTrackInternal(prevTrack, recordStats = false)
                return@launch
            }

            val all = withContext(Dispatchers.IO) {
                AppDatabase.getInstance(applicationContext).trackDao().getAllTracksOnce()
            }
            val pool = resolveOrderedPool(all)
            if (pool.isEmpty()) {
                if (player.mediaItemCount == 0) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
                return@launch
            }
            val currentIdx = pool.indexOfFirst { it.id == currentId }
            val prevIdx = if (currentIdx > 0) currentIdx - 1 else pool.lastIndex
            playTrackInternal(pool[prevIdx], recordStats = true)
        }
    }

    private fun resolveOrderedPool(all: List<TrackEntity>): List<TrackEntity> {
        val ids = orderedPoolIds
        if (ids.isEmpty()) return all
        val byId = all.associateBy { it.id }
        val resolved = ids.mapNotNull { byId[it] }
        return resolved.ifEmpty { all }
    }

    private suspend fun playTrackInternal(
        track: TrackEntity,
        recordStats: Boolean,
        startPositionMs: Long = 0L
    ) {
        val player = exoPlayer ?: return
        val mediaUri = resolvePlayableUri(track.audioFilePath) ?: run {
            if (player.mediaItemCount == 0) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
            return
        }
        val artworkUri = track.coverFilePath?.let { path ->
            when {
                path.startsWith("content://") ||
                    path.startsWith("file://") ||
                    path.startsWith("http://") ||
                    path.startsWith("https://") -> Uri.parse(path)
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

        val maxPosMs = ((track.durationSec * 1000.0).toLong() - 500L).coerceAtLeast(0L)
        val safeStartMs = if (maxPosMs > 1000L) {
            startPositionMs.coerceIn(0L, maxPosMs)
        } else {
            startPositionMs.coerceAtLeast(0L)
        }

        player.setMediaItem(item, safeStartMs)
        player.prepare()
        player.play()
        updateSnapshot(track, isPlaying = true)
        updateSessionCustomLayout(track.isFavorite)
        mediaSession?.let { onUpdateNotification(it, true) }
        persistCurrentCheckpoint(trackIdOverride = track.id, posMsOverride = safeStartMs)

        if (recordStats && !track.id.startsWith("online_")) {
            withContext(Dispatchers.IO) {
                AppDatabase.getInstance(applicationContext).trackDao()
                    .updatePlayStats(track.id, System.currentTimeMillis(), track.playCount + 1)
            }
        }
    }

    private fun startPeriodicCheckpoints() {
        if (periodicCheckpointJob?.isActive == true) return
        periodicCheckpointJob = serviceScope.launch {
            while (isActive) {
                delay(3000L)
                val player = exoPlayer
                if (player != null && player.isPlaying) {
                    persistCurrentCheckpoint()
                }
            }
        }
    }

    private fun stopPeriodicCheckpoints() {
        periodicCheckpointJob?.cancel()
        periodicCheckpointJob = null
    }

    private fun startNotifProgressTicker() {
        if (notificationStyle != NotificationStyle.CUSTOM_CAPSULE) return
        if (notifTickJob?.isActive == true) return
        notifTickJob = serviceScope.launch {
            while (isActive) {
                val player = exoPlayer
                val session = mediaSession
                if (notificationStyle == NotificationStyle.CUSTOM_CAPSULE &&
                    player != null && session != null &&
                    player.isPlaying && player.mediaItemCount > 0
                ) {
                    val sec = player.currentPosition.coerceAtLeast(0L) / 1000L
                    if (sec != lastNotifSecond) {
                        lastNotifSecond = sec
                        onUpdateNotification(session)
                    }
                }
                delay(500L)
            }
        }
    }

    private fun stopNotifProgressTicker() {
        notifTickJob?.cancel()
        notifTickJob = null
    }

    private fun requestCustomNotificationRefresh() {
        if (notificationStyle != NotificationStyle.CUSTOM_CAPSULE) return
        val session = mediaSession ?: return
        val player = exoPlayer ?: return
        if (player.mediaItemCount > 0) {
            lastNotifSecond = player.currentPosition.coerceAtLeast(0L) / 1000L
            onUpdateNotification(session)
        }
    }

    private fun persistCurrentCheckpoint(
        trackIdOverride: String? = null,
        posMsOverride: Long? = null
    ) {
        val player = exoPlayer
        val trackId = trackIdOverride
            ?: player?.currentMediaItem?.mediaId?.takeIf { it.isNotBlank() }
            ?: latestSnapshot?.trackId
            ?: return
        if (trackId.startsWith("online_")) return
        val rawPosMs = posMsOverride ?: player?.currentPosition ?: 0L
        val safePosMs = rawPosMs.coerceAtLeast(0L)
        persistScope.launch {
            PlayerPreferences(applicationContext).savePlaybackCheckpoint(trackId, safePosMs)
        }
    }

    private fun resolvePlayableUri(audioFilePath: String): Uri? {
        return if (
            audioFilePath.startsWith("content://") ||
            audioFilePath.startsWith("file://") ||
            audioFilePath.startsWith("http://") ||
            audioFilePath.startsWith("https://")
        ) {
            Uri.parse(audioFilePath)
        } else {
            val f = File(audioFilePath)
            if (f.exists()) Uri.fromFile(f) else null
        }
    }

    private suspend fun resolveTrackByIdOrMetadata(id: String, mediaItem: MediaItem?): TrackEntity? {
        if (id.startsWith("online_")) {
            activeOnlineTrack?.takeIf { it.id == id }?.let { return it }
            onlinePoolTracks.firstOrNull { it.id == id }?.let { return it }
            val meta = mediaItem?.mediaMetadata ?: return null
            return TrackEntity(
                id = id,
                title = meta.title?.toString()?.takeIf { it.isNotBlank() } ?: getString(R.string.brand_wordmark),
                artist = meta.artist?.toString()?.takeIf { it.isNotBlank() } ?: getString(R.string.now_playing),
                album = meta.albumTitle?.toString().orEmpty(),
                durationSec = 0.0,
                fileName = "stream.mp3",
                mimeType = "audio/mpeg",
                sizeBytes = 0L,
                addedAt = System.currentTimeMillis(),
                audioFilePath = mediaItem.localConfiguration?.uri?.toString().orEmpty(),
                coverFilePath = meta.artworkUri?.toString(),
                accentHue = 218
            )
        }
        return withContext(Dispatchers.IO) {
            AppDatabase.getInstance(applicationContext).trackDao().getTrackById(id)
        }
    }

    private fun toggleCurrentFavoriteFromService() {
        val activeId = exoPlayer?.currentMediaItem?.mediaId ?: latestSnapshot?.trackId ?: return
        if (activeId.startsWith("online_")) return
        serviceScope.launch {
            val dao = AppDatabase.getInstance(applicationContext).trackDao()
            val track = withContext(Dispatchers.IO) { dao.getTrackById(activeId) } ?: return@launch
            val nextFav = !track.isFavorite
            withContext(Dispatchers.IO) {
                dao.updateFavorite(track.id, nextFav)
            }
            val updated = track.copy(isFavorite = nextFav)
            updateSnapshot(updated, exoPlayer?.isPlaying ?: false)
            updateSessionCustomLayout(nextFav)
        }
    }

    private fun refreshSnapshotAndUi(isPlayingOverride: Boolean? = null) {
        val activeItem = exoPlayer?.currentMediaItem
        val activeId = activeItem?.mediaId ?: latestSnapshot?.trackId ?: return
        val playing = isPlayingOverride ?: (exoPlayer?.isPlaying == true)
        serviceScope.launch {
            val track = resolveTrackByIdOrMetadata(activeId, activeItem) ?: return@launch
            updateSnapshot(track, playing)
            updateSessionCustomLayout(track.isFavorite)
        }
    }

    private fun updateSnapshot(track: TrackEntity, isPlaying: Boolean) {
        latestTrackDurationMs = (track.durationSec * 1000.0).toLong().coerceAtLeast(0L)
        val snap = WidgetSnapshot(
            trackId = track.id,
            title = track.title,
            artist = track.artist,
            coverFilePath = track.coverFilePath,
            isPlaying = isPlaying,
            isFavorite = track.isFavorite
        )
        latestSnapshot = snap
        ToMusicWidgetProvider.updateAllWidgets(
            context = applicationContext,
            title = snap.title,
            artist = snap.artist,
            coverFilePath = snap.coverFilePath,
            isPlaying = snap.isPlaying,
            isFavorite = snap.isFavorite
        )
        requestCustomNotificationRefresh()
    }

    private fun closePlaybackAndNotification() {
        AudioSpectrumHolder.clear()
        stopPeriodicCheckpoints()
        stopNotifProgressTicker()
        persistCurrentCheckpoint()
        exoPlayer?.let { player ->
            player.playWhenReady = false
            player.pause()
            player.stop()
            player.clearMediaItems()
        }
        latestSnapshot = latestSnapshot?.copy(isPlaying = false)
        latestSnapshot?.let { snap ->
            ToMusicWidgetProvider.updateAllWidgets(
                context = applicationContext,
                title = snap.title,
                artist = snap.artist,
                coverFilePath = snap.coverFilePath,
                isPlaying = false,
                isFavorite = snap.isFavorite
            )
        }
        onServiceClosedPlayback?.invoke()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun attachEqualizer(audioSessionId: Int) {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId == 0) return
        runCatching {
            equalizer?.release()
            val eq = Equalizer(0, audioSessionId).apply {
                enabled = true
            }
            equalizer = eq
            applyEqGains(latestGainsDb)
        }
    }

    private fun applyEqGains(gainsDb: IntArray) {
        val eq = equalizer ?: return
        runCatching {
            val numBands = eq.numberOfBands.toInt()
            val range = eq.bandLevelRange
            val minLevel = range[0].toInt()
            val maxLevel = range[1].toInt()

            for (bandIdx in 0 until numBands) {
                val band = bandIdx.toShort()
                val centerHz = eq.getCenterFreq(band) / 1000
                var bestTarget = 0
                var bestDist = Int.MAX_VALUE
                for (i in TARGET_BAND_FREQS_HZ.indices) {
                    val dist = abs(centerHz - TARGET_BAND_FREQS_HZ[i])
                    if (dist < bestDist) {
                        bestDist = dist
                        bestTarget = i
                    }
                }
                val millibels = (gainsDb.getOrElse(bestTarget) { 0 } * 100)
                    .coerceIn(minLevel, maxLevel)
                    .toShort()
                eq.setBandLevel(band, millibels)
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        persistCurrentCheckpoint()
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        AudioSpectrumHolder.clear()
        stopPeriodicCheckpoints()
        stopNotifProgressTicker()
        persistCurrentCheckpoint()
        serviceScope.cancel()
        runCatching { equalizer?.release() }
        equalizer = null
        mediaSession?.run {
            exoPlayer?.release()
            release()
            mediaSession = null
        }
        forwardingPlayer = null
        exoPlayer = null
        super.onDestroy()
    }

    @Suppress("OVERRIDE_DEPRECATION")
    private class AugmentingPlayerListener(
        private val delegate: Player.Listener,
        private val playerOverride: Player,
        private val augment: (Player.Commands) -> Player.Commands
    ) : Player.Listener {

        override fun onEvents(player: Player, events: Player.Events) {
            delegate.onEvents(playerOverride, events)
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            delegate.onTimelineChanged(timeline, reason)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            delegate.onMediaItemTransition(mediaItem, reason)
        }

        override fun onTracksChanged(tracks: Tracks) {
            delegate.onTracksChanged(tracks)
        }

        override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
            delegate.onMediaMetadataChanged(mediaMetadata)
        }

        override fun onPlaylistMetadataChanged(mediaMetadata: MediaMetadata) {
            delegate.onPlaylistMetadataChanged(mediaMetadata)
        }

        override fun onIsLoadingChanged(isLoading: Boolean) {
            delegate.onIsLoadingChanged(isLoading)
        }

        override fun onLoadingChanged(isLoading: Boolean) {
            delegate.onLoadingChanged(isLoading)
        }

        override fun onAvailableCommandsChanged(availableCommands: Player.Commands) {
            delegate.onAvailableCommandsChanged(augment(availableCommands))
        }

        override fun onTrackSelectionParametersChanged(parameters: TrackSelectionParameters) {
            delegate.onTrackSelectionParametersChanged(parameters)
        }

        override fun onPlayerStateChanged(playWhenReady: Boolean, playbackState: Int) {
            delegate.onPlayerStateChanged(playWhenReady, playbackState)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            delegate.onPlaybackStateChanged(playbackState)
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            delegate.onPlayWhenReadyChanged(playWhenReady, reason)
        }

        override fun onPlaybackSuppressionReasonChanged(playbackSuppressionReason: Int) {
            delegate.onPlaybackSuppressionReasonChanged(playbackSuppressionReason)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            delegate.onIsPlayingChanged(isPlaying)
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            delegate.onRepeatModeChanged(repeatMode)
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            delegate.onShuffleModeEnabledChanged(shuffleModeEnabled)
        }

        override fun onPlayerError(error: PlaybackException) {
            delegate.onPlayerError(error)
        }

        override fun onPlayerErrorChanged(error: PlaybackException?) {
            delegate.onPlayerErrorChanged(error)
        }

        override fun onPositionDiscontinuity(reason: Int) {
            delegate.onPositionDiscontinuity(reason)
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            delegate.onPositionDiscontinuity(oldPosition, newPosition, reason)
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            delegate.onPlaybackParametersChanged(playbackParameters)
        }

        override fun onSeekBackIncrementChanged(seekBackIncrementMs: Long) {
            delegate.onSeekBackIncrementChanged(seekBackIncrementMs)
        }

        override fun onSeekForwardIncrementChanged(seekForwardIncrementMs: Long) {
            delegate.onSeekForwardIncrementChanged(seekForwardIncrementMs)
        }

        override fun onMaxSeekToPreviousPositionChanged(maxSeekToPreviousPositionMs: Long) {
            delegate.onMaxSeekToPreviousPositionChanged(maxSeekToPreviousPositionMs)
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            delegate.onAudioSessionIdChanged(audioSessionId)
        }

        override fun onAudioAttributesChanged(audioAttributes: AudioAttributes) {
            delegate.onAudioAttributesChanged(audioAttributes)
        }

        override fun onVolumeChanged(volume: Float) {
            delegate.onVolumeChanged(volume)
        }

        override fun onSkipSilenceEnabledChanged(skipSilenceEnabled: Boolean) {
            delegate.onSkipSilenceEnabledChanged(skipSilenceEnabled)
        }

        override fun onDeviceInfoChanged(deviceInfo: DeviceInfo) {
            delegate.onDeviceInfoChanged(deviceInfo)
        }

        override fun onDeviceVolumeChanged(volume: Int, muted: Boolean) {
            delegate.onDeviceVolumeChanged(volume, muted)
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            delegate.onVideoSizeChanged(videoSize)
        }

        override fun onSurfaceSizeChanged(width: Int, height: Int) {
            delegate.onSurfaceSizeChanged(width, height)
        }

        override fun onRenderedFirstFrame() {
            delegate.onRenderedFirstFrame()
        }

        override fun onCues(cues: MutableList<Cue>) {
            delegate.onCues(cues)
        }

        override fun onCues(cueGroup: CueGroup) {
            delegate.onCues(cueGroup)
        }

        override fun onMetadata(metadata: Metadata) {
            delegate.onMetadata(metadata)
        }
    }
}
