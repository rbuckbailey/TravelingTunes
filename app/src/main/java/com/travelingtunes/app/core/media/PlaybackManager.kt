package com.travelingtunes.app.core.media

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioManager
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.travelingtunes.app.core.database.MusicDatabase
import com.travelingtunes.app.core.datastore.SettingsDataStore
import com.travelingtunes.app.core.model.CrossfeedMode
import com.travelingtunes.app.core.model.GestureAction
import com.travelingtunes.app.core.model.NormalizationMode
import com.travelingtunes.app.core.model.RepeatMode
import com.travelingtunes.app.core.model.ShuffleMode
import com.travelingtunes.app.core.model.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(UnstableApi::class)
class PlaybackManager(
    context: Context,
    val settingsDataStore: SettingsDataStore? = null,
    val musicDatabase: MusicDatabase? = null
) {
    private val context: Context = context.applicationContext

    companion object {
        @Volatile
        @SuppressLint("StaticFieldLeak")
        private var instance: PlaybackManager? = null

        fun getInstance(
            context: Context,
            settingsDataStore: SettingsDataStore? = null,
            musicDatabase: MusicDatabase? = null
        ): PlaybackManager {
            return instance ?: synchronized(this) {
                instance ?: PlaybackManager(
                    context.applicationContext,
                    settingsDataStore ?: SettingsDataStore(context.applicationContext),
                    musicDatabase ?: MusicDatabase(context.applicationContext)
                ).also { instance = it }
            }
        }
    }

    private var _player: ExoPlayer = MusicPlaybackService.getOrCreatePlayer(context)
    val player: ExoPlayer
        get() = getValidPlayer()

    @Volatile
    private var isPlayerInErrorState = false

    private fun getValidPlayer(): ExoPlayer {
        val current = _player
        if (!MusicPlaybackService.isPlayerValid(current) || isPlayerInErrorState) {
            android.util.Log.i("PlaybackManager", "getValidPlayer: current player is invalid or in error state. Rebinding...")
            rebindPlayer()
        } else {
            val shared = MusicPlaybackService.getOrCreatePlayer(context)
            if (current !== shared) {
                android.util.Log.i("PlaybackManager", "getValidPlayer: _player diverged from sharedPlayer. Syncing...")
                try { current.removeListener(playerListener) } catch (_: Exception) {}
                _player = shared
                _player.addListener(playerListener)
            }
        }
        return _player
    }

    @Synchronized
    private fun rebindPlayer() {
        try {
            _player.removeListener(playerListener)
        } catch (_: Exception) {}

        _player = MusicPlaybackService.recreatePlayer(context)
        _player.addListener(playerListener)
        isPlayerInErrorState = false

        val playlist = _currentPlaylist.value
        if (playlist.isNotEmpty()) {
            val song = _currentSong.value
            val songId = song?.id ?: -1L
            val songIndex = playlist.indexOfFirst { it.id == songId }.coerceAtLeast(0)
            val posMs = _currentPositionMs.value.coerceAtLeast(0L)

            val mediaItems = playlist.mapIndexed { idx, item ->
                songToMediaItem(item, context, includeArtworkData = (idx == songIndex))
            }
            isInternalRepeatChange = true
            isInternalShuffleChange = true
            try {
                // Enforce shuffleModeEnabled = false so ExoPlayer plays activeQueue sequentially
                _player.shuffleModeEnabled = false
                _player.repeatMode = when (_repeatMode.value) {
                    RepeatMode.SONG -> Player.REPEAT_MODE_ONE
                    RepeatMode.ALBUM, RepeatMode.ARTIST, RepeatMode.GENRE, RepeatMode.FOLDER -> Player.REPEAT_MODE_ALL
                    else -> Player.REPEAT_MODE_OFF
                }
            } finally {
                isInternalRepeatChange = false
                isInternalShuffleChange = false
            }
            _player.setMediaItems(mediaItems, songIndex, posMs)
            _player.prepare()
            android.util.Log.i("PlaybackManager", "Restored ${playlist.size} items to new ExoPlayer at index $songIndex, pos $posMs ms")
        }
    }

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentPlaylist = MutableStateFlow<List<Song>>(emptyList())
    val currentPlaylist: StateFlow<List<Song>> = _currentPlaylist.asStateFlow()

    private val _actionHudText = MutableStateFlow<String?>(null)
    val actionHudText: StateFlow<String?> = _actionHudText.asStateFlow()

    val audioFormatInfo: String
        get() {
            val format = try { player.audioFormat } catch (_: Exception) { null }
            if (format == null) return "Engine Idle / No Active Stream"
            val mime = format.sampleMimeType?.removePrefix("audio/")?.uppercase() ?: "PCM"
            val sr = if (format.sampleRate > 0) "${format.sampleRate} Hz" else "44,100 Hz"
            val ch = if (format.channelCount > 0) "${format.channelCount} ch" else "2 ch"
            val bitrate = if (format.bitrate > 0) " (${format.bitrate / 1000} kbps)" else ""
            return "$mime $sr, $ch$bitrate".trim()
        }

    val playbackStateInfo: String
        get() {
            val stateName = when (try { player.playbackState } catch (_: Exception) { -1 }) {
                androidx.media3.common.Player.STATE_BUFFERING -> "Buffering"
                androidx.media3.common.Player.STATE_READY -> if (isPlaying.value) "Playing" else "Paused"
                androidx.media3.common.Player.STATE_ENDED -> "Ended"
                androidx.media3.common.Player.STATE_IDLE -> "Idle"
                else -> "Stopped"
            }
            return stateName
        }

    fun showActionHud(text: String) {
        if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                showActionHud(text)
            }
            return
        }
        _actionHudText.value = text
    }

    private val _currentRating = MutableStateFlow(0) // 0 to 5 stars
    val currentRating: StateFlow<Int> = _currentRating.asStateFlow()

    private val _currentPositionMs = MutableStateFlow(0L)
    val currentPositionMs: StateFlow<Long> = _currentPositionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _currentVolumeRatio = MutableStateFlow(0.5f)
    val currentVolumeRatio: StateFlow<Float> = _currentVolumeRatio.asStateFlow()
    @Volatile
    private var lastManualVolumeAdjustMs = 0L

    private val _repeatMode = MutableStateFlow(RepeatMode.OFF)
    val repeatMode: StateFlow<RepeatMode> = _repeatMode.asStateFlow()

    private val _shuffleMode = MutableStateFlow(ShuffleMode.OFF)
    val shuffleMode: StateFlow<ShuffleMode> = _shuffleMode.asStateFlow()

    private val _normalizationMode = MutableStateFlow(NormalizationMode.ALBUM)
    val normalizationMode: StateFlow<NormalizationMode> = _normalizationMode.asStateFlow()

    private val _crossfeedMode = MutableStateFlow(CrossfeedMode.AUTO_DETECT)
    val crossfeedMode: StateFlow<CrossfeedMode> = _crossfeedMode.asStateFlow()

    private val _lastMediaItemTransitionReason = MutableStateFlow<Int>(Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED)
    val lastMediaItemTransitionReason: StateFlow<Int> = _lastMediaItemTransitionReason.asStateFlow()

    private var unshuffledPlaylist: List<Song> = emptyList()
    private var masterPlaylist: List<Song> = emptyList()

    @Volatile
    private var isInternalShuffleChange = false
    @Volatile
    private var isInternalRepeatChange = false

    private val scope = CoroutineScope(Dispatchers.Main + Job())

    private var consecutiveErrorCount = 0
    private var lastErrorTimestampMs = 0L

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPlaying.value = isPlaying
            if (isPlaying) {
                consecutiveErrorCount = 0
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val stateString = when (playbackState) {
                Player.STATE_IDLE -> "STATE_IDLE"
                Player.STATE_BUFFERING -> "STATE_BUFFERING"
                Player.STATE_READY -> "STATE_READY"
                Player.STATE_ENDED -> "STATE_ENDED"
                else -> "UNKNOWN($playbackState)"
            }
            android.util.Log.d("PlaybackManager", "onPlaybackStateChanged: $stateString, isPlaying=${try { player.isPlaying } catch(_: Exception) { false }}")
            if (playbackState == Player.STATE_READY) {
                consecutiveErrorCount = 0
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            _lastMediaItemTransitionReason.value = reason
            val playlist = _currentPlaylist.value
            val p = player
            val currentIndex = try { p.currentMediaItemIndex } catch (_: Exception) { -1 }
            val mediaId = mediaItem?.mediaId?.toLongOrNull()

            val song = if (currentIndex in playlist.indices && (mediaId == null || playlist[currentIndex].id == mediaId)) {
                playlist[currentIndex]
            } else if (mediaId != null) {
                playlist.find { it.id == mediaId }
            } else null

            if (song != null) {
                _currentSong.value = song
            } else if (currentIndex in playlist.indices) {
                _currentSong.value = playlist[currentIndex]
            }

            _durationMs.value = try { p.duration.coerceAtLeast(0L) } catch (_: Exception) { 0L }
            applyNormalizationModifier(_currentSong.value)
            applyCrossfeedModifier(_currentSong.value)
            try {
                MusicPlaybackService.finishRealtimeAnalysis()
                _currentSong.value?.let { MusicPlaybackService.startRealtimeAnalysis(it.id) }
            } catch (_: Exception) {}
            persistCurrentPlaybackState(debounceMs = 0L)
            android.util.Log.d("PlaybackManager", "onMediaItemTransition: title='${_currentSong.value?.title}', reason=$reason, index=$currentIndex")
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            val p = player
            val currentItem = try { p.currentMediaItem } catch (_: Exception) { null }
            val currentSong = _currentSong.value
            val posMs = try { p.currentPosition.coerceAtLeast(0L) } catch (_: Exception) { 0L }
            val durMs = try { p.duration.coerceAtLeast(0L) } catch (_: Exception) { 0L }

            val songInfo = currentSong?.let {
                "'${it.title}' by '${it.artist}' [Album: '${it.album}', URI: ${it.contentUri}]"
            } ?: (currentItem?.mediaId ?: "Unknown Song")

            val extraInfo = buildString {
                appendLine("Playback Error [Code ${error.errorCode}: ${error.errorCodeName}]")
                appendLine("Song: $songInfo")
                if (currentItem?.localConfiguration?.uri != null) {
                    appendLine("URI: ${currentItem.localConfiguration?.uri}")
                }
                appendLine("Position: ${posMs}ms / ${durMs}ms")
            }

            android.util.Log.e(
                "PlaybackManager",
                "Player error encountered: errorCode=${error.errorCode} (${error.errorCodeName}), message=${error.message}, currentMediaId=${currentItem?.mediaId}, uri=${currentItem?.localConfiguration?.uri}",
                error
            )

            com.travelingtunes.app.core.crash.CrashLogManager.logException(
                context = context,
                throwable = error,
                threadName = "PlaybackManager/ExoPlayer",
                extraInfo = extraInfo
            )

            val trackTitle = currentSong?.title ?: currentItem?.mediaMetadata?.title?.toString() ?: "Track"
            val isContainerError = error.errorCode == androidx.media3.common.PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ||
                                   error.cause is androidx.media3.exoplayer.source.UnrecognizedInputFormatException
            val hudMessage = if (isContainerError) {
                "File corrupted or unsupported format: $trackTitle"
            } else {
                "Playback error: $trackTitle"
            }
            _actionHudText.value = hudMessage

            val isWmaSong = currentSong?.fileName?.lowercase()?.endsWith(".wma") == true ||
                            currentSong?.contentUri?.toString()?.lowercase()?.contains(".wma") == true ||
                            currentItem?.localConfiguration?.uri?.toString()?.lowercase()?.contains(".wma") == true

            if (isWmaSong && currentSong != null) {
                android.util.Log.i("PlaybackManager", "ExoPlayer error on WMA track '${currentSong.title}'. Initiating native WMA MediaPlayer fallback...")
                if (playWmaFallback(currentSong)) {
                    return
                }
            }

            val now = System.currentTimeMillis()
            if (now - lastErrorTimestampMs < 3000L) {
                consecutiveErrorCount++
            } else {
                consecutiveErrorCount = 1
            }
            lastErrorTimestampMs = now

            if (consecutiveErrorCount >= 3) {
                android.util.Log.w("PlaybackManager", "Circuit breaker triggered (3 errors in <3s): Resetting player state to allow clean recovery.")
                _isPlaying.value = false
                _actionHudText.value = "Audio engine busy"
                isPlayerInErrorState = true
                try { p.stop() } catch (_: Exception) {}
                consecutiveErrorCount = 0
                return
            }

            if (try { p.hasNextMediaItem() } catch (_: Exception) { false }) {
                android.util.Log.i("PlaybackManager", "Player error occurred, skipping to next media item")
                try {
                    p.seekToNextMediaItem()
                    p.prepare()
                    p.play()
                } catch (e: Exception) {
                    com.travelingtunes.app.core.crash.CrashLogManager.logException(
                        context = context,
                        throwable = e,
                        threadName = "PlaybackManager/ExoPlayer",
                        extraInfo = "Failed during playback recovery / seek to next item: ${e.message}"
                    )
                    isPlayerInErrorState = true
                }
            } else {
                android.util.Log.w("PlaybackManager", "Player error occurred, no next media item available")
                _isPlaying.value = false
                isPlayerInErrorState = true
            }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            if (isInternalShuffleChange) return
            android.util.Log.d("PlaybackManager", "onShuffleModeEnabledChanged: enabled=$shuffleModeEnabled, currentMode=${_shuffleMode.value}")
            if (shuffleModeEnabled && _shuffleMode.value == ShuffleMode.OFF) {
                setShuffleMode(ShuffleMode.SONGS)
            }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            if (isInternalRepeatChange) return
            android.util.Log.d("PlaybackManager", "onRepeatModeChanged: repeatMode=$repeatMode, currentMode=${_repeatMode.value}")
            when (repeatMode) {
                Player.REPEAT_MODE_ONE -> {
                    if (_repeatMode.value != RepeatMode.SONG) {
                        setRepeatMode(RepeatMode.SONG)
                    }
                }
                Player.REPEAT_MODE_ALL -> {
                    val isAlreadyGroupMode = _repeatMode.value in listOf(RepeatMode.ALBUM, RepeatMode.ARTIST, RepeatMode.GENRE, RepeatMode.FOLDER)
                    if (!isAlreadyGroupMode) {
                        setRepeatMode(RepeatMode.ALBUM)
                    }
                }
                Player.REPEAT_MODE_OFF -> {
                    if (_repeatMode.value != RepeatMode.OFF) {
                        setRepeatMode(RepeatMode.OFF)
                    }
                }
            }
        }
    }

    init {
        instance = this
        updateVolumeRatio()
        if (settingsDataStore != null) {
            scope.launch {
                settingsDataStore.normalizationModeFlow.collect { mode ->
                    _normalizationMode.value = mode
                    applyNormalizationModifier()
                }
            }
            scope.launch {
                settingsDataStore.normalizationSettingsFlow.collect { normSettings ->
                    _crossfeedMode.value = normSettings.crossfeedMode
                    applyCrossfeedModifier()
                }
            }
        }
        _player.addListener(playerListener)
        launchTicker()
    }

    fun applyNormalizationModifier(song: Song? = _currentSong.value, mode: NormalizationMode = _normalizationMode.value) {
        if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                applyNormalizationModifier(song, mode)
            }
            return
        }
        val p = player
        if (song == null) {
            try { p.volume = 1.0f } catch (_: Exception) {}
            return
        }
        val rawModifier = when (mode) {
            NormalizationMode.ALBUM -> if (song.albumGain > 0.001f) song.albumGain else 1.0f
            NormalizationMode.TRACK -> if (song.trackGain > 0.001f) song.trackGain else 1.0f
            NormalizationMode.OFF -> 1.0f
        }
        val safeModifier = if (rawModifier < 0.15f) 1.0f else rawModifier
        try {
            p.volume = safeModifier.coerceIn(0.25f, 2.0f)
        } catch (_: Exception) {}
    }

    fun applyCrossfeedModifier(song: Song? = _currentSong.value, mode: CrossfeedMode = _crossfeedMode.value) {
        if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                applyCrossfeedModifier(song, mode)
            }
            return
        }
        if (song == null) {
            MusicPlaybackService.setCrossfeedAmount(0.0f)
            return
        }
        val amount = when (mode) {
            CrossfeedMode.OFF -> if (song.customCrossfeed >= 0.0f) song.customCrossfeed else 0.0f
            CrossfeedMode.AUTO_DETECT -> song.effectiveCrossfeed
            CrossfeedMode.ALWAYS_LOW -> 0.10f
            CrossfeedMode.ALWAYS_MEDIUM -> 0.20f
            CrossfeedMode.ALWAYS_HIGH -> 0.30f
            CrossfeedMode.ALWAYS_STRONG -> 0.50f
            CrossfeedMode.FULL_MONO -> 1.0f
        }
        MusicPlaybackService.setCrossfeedAmount(amount)
        android.util.Log.d("PlaybackManager", "applyCrossfeedModifier: mode=$mode, amount=$amount, song='${song.title}', recCrossfeed=${song.recommendedCrossfeed}, correlation=${song.channelCorrelation}")
    }

    fun updateCurrentSongInRealtime(updatedSong: Song) {
        if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                updateCurrentSongInRealtime(updatedSong)
            }
            return
        }
        _currentSong.value = updatedSong
        applyNormalizationModifier(updatedSong)
        applyCrossfeedModifier(updatedSong)
    }

    private fun launchTicker() {
        scope.launch {
            var tickCount = 0
            while (isActive) {
                val p = try { player } catch (_: Exception) { null }
                if (p != null && MusicPlaybackService.isPlayerValid(p)) {
                    val playing = try { p.isPlaying } catch (_: Exception) { false }
                    val pos = try { p.currentPosition.coerceAtLeast(0L) } catch (_: Exception) { 0L }
                    val dur = try { p.duration.coerceAtLeast(0L) } catch (_: Exception) { 0L }

                    if (playing || kotlin.math.abs(pos - _currentPositionMs.value) > 1000L) {
                        _currentPositionMs.value = pos
                    }
                    _durationMs.value = dur
                    updateVolumeRatio()

                    if (playing) {
                        tickCount++
                        if (tickCount >= 150) { // Every 15 seconds while playing
                            persistCurrentPlaybackState()
                            tickCount = 0
                        }
                        delay(100L)
                    } else {
                        tickCount = 0
                        delay(1000L)
                    }
                } else {
                    delay(1000L)
                }
            }
        }
    }

    private var persistStateJob: Job? = null

    fun persistCurrentPlaybackState(debounceMs: Long = 150L) {
        val store = settingsDataStore ?: return
        val playlist = _currentPlaylist.value
        if (playlist.isEmpty()) return

        val song = _currentSong.value
        val songId = song?.id ?: -1L
        val playerIndex = try { player.currentMediaItemIndex } catch (_: Exception) { -1 }
        val songIndex = if (songId != -1L) {
            val matchedIndex = playlist.indexOfFirst { it.id == songId }
            if (matchedIndex != -1) {
                matchedIndex
            } else if (playerIndex in playlist.indices) {
                playerIndex
            } else {
                0
            }
        } else if (playerIndex in playlist.indices) {
            playerIndex
        } else {
            0
        }
        val posMs = try { player.currentPosition.coerceAtLeast(0L) } catch (_: Exception) { 0L }
        val currRepeat = _repeatMode.value
        val currShuffle = _shuffleMode.value

        val saveAction: suspend () -> Unit = {
            store.savePlaybackState(
                queueIds = playlist.map { it.id },
                activeSongId = songId,
                activeSongIndex = songIndex,
                positionMs = posMs,
                isShuffle = currShuffle != ShuffleMode.OFF,
                isRepeat = currRepeat != RepeatMode.OFF,
                repeatMode = currRepeat,
                shuffleMode = currShuffle
            )
        }

        if (debounceMs == 0L) {
            persistStateJob?.cancel()
            persistStateJob = scope.launch(Dispatchers.IO) {
                withContext(kotlinx.coroutines.NonCancellable) {
                    saveAction()
                }
            }
        } else {
            persistStateJob?.cancel()
            persistStateJob = scope.launch(Dispatchers.IO) {
                delay(debounceMs)
                saveAction()
            }
        }
    }

    fun restorePlaybackState(
        songs: List<Song>,
        startIndex: Int,
        positionMs: Long,
        shuffle: Boolean,
        repeat: Boolean,
        repeatMode: RepeatMode = if (repeat) RepeatMode.SONG else RepeatMode.OFF,
        shuffleMode: ShuffleMode = if (shuffle) ShuffleMode.SONGS else ShuffleMode.OFF
    ) {
        if (songs.isEmpty()) return
        unshuffledPlaylist = songs
        if (masterPlaylist.isEmpty()) {
            scope.launch(Dispatchers.IO) {
                ensureMasterPlaylistLoaded()
            }
        }
        _currentPlaylist.value = songs

        val safeIndex = startIndex.coerceIn(0, songs.size - 1)
        val safePos = positionMs.coerceAtLeast(0L)

        val mediaItems = songs.mapIndexed { idx, item ->
            songToMediaItem(item, context, includeArtworkData = (idx == safeIndex))
        }

        _repeatMode.value = repeatMode
        _shuffleMode.value = shuffleMode

        val applyToPlayer = {
            isInternalRepeatChange = true
            isInternalShuffleChange = true
            try {
                // Enforce shuffleModeEnabled = false so ExoPlayer plays activeQueue sequentially
                player.shuffleModeEnabled = false
                player.repeatMode = when (repeatMode) {
                    RepeatMode.SONG -> Player.REPEAT_MODE_ONE
                    RepeatMode.ALBUM, RepeatMode.ARTIST, RepeatMode.GENRE, RepeatMode.FOLDER -> Player.REPEAT_MODE_ALL
                    else -> Player.REPEAT_MODE_OFF
                }
            } finally {
                isInternalRepeatChange = false
                isInternalShuffleChange = false
            }

            player.setMediaItems(mediaItems, safeIndex, safePos)
            player.prepare()
        }

        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            applyToPlayer()
        } else {
            scope.launch(Dispatchers.Main) {
                applyToPlayer()
            }
        }

        _currentSong.value = songs.getOrNull(safeIndex)
        _currentPositionMs.value = safePos
        _durationMs.value = player.duration.coerceAtLeast(0L)
        AlbumArtCache.instance.preCacheSurroundingSongs(context, songs, safeIndex)
    }

    private fun updateVolumeRatio() {
        if (System.currentTimeMillis() - lastManualVolumeAdjustMs < 1500L) {
            return
        }
        val curr = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        if (max > 0) {
            _currentVolumeRatio.value = (curr.toFloat() / max.toFloat()).coerceIn(0f, 1f)
        }
    }

    fun getAlbumKey(song: Song): String {
        return song.albumKey
    }

    fun setPlaylistAndPlay(
        songs: List<Song>,
        startIndex: Int = 0,
        shuffle: Boolean = false,
        repeatMode: RepeatMode? = null
    ) {
        if (songs.isEmpty()) return
        MusicPlaybackService.startService(context)

        scope.launch(Dispatchers.IO) {
            ensureMasterPlaylistLoaded()

            _repeatMode.value = repeatMode ?: RepeatMode.OFF

            if (shuffle) {
                if (_shuffleMode.value == ShuffleMode.OFF) {
                    _shuffleMode.value = ShuffleMode.SONGS
                }
            } else {
                _shuffleMode.value = ShuffleMode.OFF
            }

            val isShuffle = _shuffleMode.value != ShuffleMode.OFF

            val sortedSongs = sortLibrarySongs(songs)
            val effectiveStartIndex = if (isShuffle && startIndex == 0 && sortedSongs.size > 1) {
                (0 until sortedSongs.size).random()
            } else {
                startIndex.coerceIn(0, sortedSongs.size - 1)
            }
            val chosenSong = sortedSongs[effectiveStartIndex]

            unshuffledPlaylist = sortedSongs

            val rawBase = unshuffledPlaylist.ifEmpty { masterPlaylist }

            val (activeQueue, playIndex) = buildActiveQueue(
                targetSong = chosenSong,
                repeatMode = _repeatMode.value,
                shuffleMode = _shuffleMode.value,
                baseList = rawBase
            )

            val fullMediaItems = activeQueue.mapIndexed { idx, item ->
                songToMediaItem(item, context, includeArtworkData = (idx == playIndex))
            }

            withContext(Dispatchers.Main) {
                player.repeatMode = when (_repeatMode.value) {
                    RepeatMode.SONG -> Player.REPEAT_MODE_ONE
                    RepeatMode.ALBUM, RepeatMode.ARTIST, RepeatMode.GENRE, RepeatMode.FOLDER -> Player.REPEAT_MODE_ALL
                    RepeatMode.OFF -> Player.REPEAT_MODE_OFF
                }

                _currentPlaylist.value = activeQueue
                _currentSong.value = chosenSong

                isInternalShuffleChange = true
                try {
                    player.shuffleModeEnabled = false
                } finally {
                    isInternalShuffleChange = false
                }

                player.setMediaItems(fullMediaItems, playIndex, 0L)
                player.prepare()
                player.play()

                AlbumArtCache.instance.preCacheSurroundingSongs(context, activeQueue, playIndex)
                persistCurrentPlaybackState()
            }
        }
    }

    fun setPlaylistFromAuto(songs: List<Song>, startIndex: Int) {
        updateStateFromAuto(songs, startIndex)
    }

    fun updateStateFromAuto(songs: List<Song>, startIndex: Int) {
        if (songs.isEmpty()) return
        unshuffledPlaylist = songs
        if (masterPlaylist.isEmpty()) {
            scope.launch(Dispatchers.IO) {
                ensureMasterPlaylistLoaded()
            }
        }
        val safeIndex = startIndex.coerceIn(0, songs.size - 1)
        val selectedSong = songs.getOrNull(safeIndex)

        val samePlaylist = _currentPlaylist.value.size == songs.size &&
                _currentPlaylist.value.zip(songs).all { (a, b) -> a.id == b.id }

        _currentPlaylist.value = songs
        _currentSong.value = selectedSong
        persistCurrentPlaybackState()

        if (samePlaylist && player.mediaItemCount == songs.size) {
            player.seekTo(safeIndex, 0L)
            player.playWhenReady = true
        } else {
            val mediaItems = songs.mapIndexed { idx, item ->
                songToMediaItem(item, context, includeArtworkData = (idx == safeIndex))
            }
            player.shuffleModeEnabled = false
            player.setMediaItems(mediaItems, safeIndex, 0L)
            player.prepare()
            player.playWhenReady = true
        }
    }

    fun shuffleAllSongs() {
        MusicPlaybackService.startService(context)

        scope.launch(Dispatchers.IO) {
            ensureMasterPlaylistLoaded()
            val dbSongs = musicDatabase?.getAllSongs() ?: MusicDatabase(context).getAllSongs()
            val repoSongs = if (dbSongs.isEmpty()) MediaStoreRepository(context).getAllSongs() else emptyList()
            val allSongs = if (dbSongs.isNotEmpty()) dbSongs else repoSongs

            val sourceSongs = if (allSongs.isNotEmpty()) {
                val sorted = sortLibrarySongs(allSongs)
                masterPlaylist = sorted
                sorted
            } else {
                masterPlaylist.ifEmpty { unshuffledPlaylist.ifEmpty { _currentPlaylist.value } }
            }

            if (sourceSongs.isEmpty()) {
                android.util.Log.e("PlaybackManager", "shuffleAllSongs: Cannot shuffle all songs because sourceSongs is empty")
                return@launch
            }

            unshuffledPlaylist = masterPlaylist.ifEmpty { sourceSongs }

            val currentSong = _currentSong.value
            val candidates = if (sourceSongs.size > 1 && currentSong != null) {
                sourceSongs.filter { it.id != currentSong.id }
            } else {
                sourceSongs
            }
            val firstSong = (if (candidates.isNotEmpty()) candidates else sourceSongs).random()
            val remainingSongs = sourceSongs.filter { it.id != firstSong.id }.shuffled()
            val fullPlaylist = listOf(firstSong) + remainingSongs

            val fullMediaItems = fullPlaylist.mapIndexed { idx, item ->
                songToMediaItem(item, context, includeArtworkData = (idx == 0))
            }

            withContext(Dispatchers.Main) {
                isInternalRepeatChange = true
                isInternalShuffleChange = true
                try {
                    _repeatMode.value = RepeatMode.OFF
                    _shuffleMode.value = ShuffleMode.SONGS

                    val p = getValidPlayer()
                    p.repeatMode = Player.REPEAT_MODE_OFF
                    p.shuffleModeEnabled = false

                    _currentPlaylist.value = fullPlaylist
                    _currentSong.value = firstSong

                    p.setMediaItems(fullMediaItems, 0, 0L)
                    p.prepare()
                    p.play()

                    android.util.Log.i("PlaybackManager", "shuffleAllSongs: Started new shuffle queue of ${fullPlaylist.size} songs. New track: '${firstSong.title}' by '${firstSong.artist}'")

                    AlbumArtCache.instance.preCacheSurroundingSongs(context, fullPlaylist, 0)
                    persistCurrentPlaybackState()
                } finally {
                    isInternalRepeatChange = false
                    isInternalShuffleChange = false
                }
            }
        }
    }

    fun ensurePlayerReadyForPlayback(targetIndex: Int? = null, positionMs: Long? = null) {
        val playlist = _currentPlaylist.value
        if (playlist.isEmpty()) {
            android.util.Log.w("PlaybackManager", "ensurePlayerReadyForPlayback: currentPlaylist is empty")
            return
        }

        val action = {
            val playerIndex = try { player.currentMediaItemIndex } catch (_: Exception) { -1 }
            val songId = _currentSong.value?.id ?: -1L
            val songIndexInPlaylist = if (songId != -1L) playlist.indexOfFirst { it.id == songId } else -1

            val currentIndex = targetIndex ?: run {
                if (songIndexInPlaylist != -1) {
                    songIndexInPlaylist
                } else if (playerIndex in playlist.indices) {
                    playerIndex
                } else {
                    0
                }
            }

            if (songIndexInPlaylist != -1 && playlist.getOrNull(songIndexInPlaylist) != _currentSong.value) {
                _currentSong.value = playlist[songIndexInPlaylist]
            } else if (targetIndex == null && playerIndex in playlist.indices && _currentSong.value == null) {
                _currentSong.value = playlist[playerIndex]
            }

            val pos = positionMs ?: try { player.currentPosition.coerceAtLeast(0L) } catch (_: Exception) { 0L }

            val mediaCount = try { player.mediaItemCount } catch (_: Exception) { 0 }
            val isPlayingOrBuffering = try { player.isPlaying || player.playbackState == Player.STATE_BUFFERING } catch (_: Exception) { false }

            if (mediaCount == 0 || (!isPlayingOrBuffering && mediaCount != playlist.size)) {
                android.util.Log.i("PlaybackManager", "ensurePlayerReadyForPlayback: Reloading queue (playlist size ${playlist.size}, player media count $mediaCount, index $currentIndex, pos ${pos}ms)")
                player.setMediaItems(
                    playlist.mapIndexed { idx, item -> songToMediaItem(item, context, includeArtworkData = (idx == currentIndex)) },
                    currentIndex,
                    pos
                )
                player.prepare()
            } else if (player.playbackState == Player.STATE_IDLE) {
                android.util.Log.i("PlaybackManager", "ensurePlayerReadyForPlayback: Player in STATE_IDLE, calling prepare()")
                player.prepare()
            }
        }

        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            action()
        } else {
            scope.launch(Dispatchers.Main) {
                action()
            }
        }
    }

    private var wmaPlayer: WmaAudioPlayer? = null

    private fun stopWmaPlayer() {
        try {
            wmaPlayer?.stop()
        } catch (_: Exception) {}
        wmaPlayer = null
    }

    private fun playWmaFallback(song: Song): Boolean {
        stopWmaPlayer()
        val fallbackPlayer = WmaAudioPlayer(
            context = context,
            onCompletionListener = {
                android.util.Log.i("PlaybackManager", "WMA fallback song completed")
                _isPlaying.value = false
                if (_repeatMode.value == RepeatMode.SONG) {
                    _currentSong.value?.let { playWmaFallback(it) }
                } else {
                    next()
                }
            },
            onErrorListener = { err ->
                android.util.Log.e("PlaybackManager", "WMA fallback error: ${err.message}", err)
                _isPlaying.value = false
            }
        )
        wmaPlayer = fallbackPlayer
        val ok = fallbackPlayer.play(song.contentUri)
        if (ok) {
            _currentSong.value = song
            _isPlaying.value = true
            _durationMs.value = fallbackPlayer.durationMs
            _actionHudText.value = "Playing ${song.title}"
        }
        return ok
    }

    fun playSongAtIndex(index: Int, keepPlayState: Boolean = false) {
        stopWmaPlayer()
        val playlist = _currentPlaylist.value
        android.util.Log.d("PlaybackManager", "playSongAtIndex: index=$index, playlistSize=${playlist.size}, keepPlayState=$keepPlayState")
        if (index in playlist.indices) {
            val wasPlaying = _isPlaying.value || (try { player.playWhenReady && player.playbackState != Player.STATE_IDLE && player.playbackState != Player.STATE_ENDED } catch (_: Exception) { false })
            MusicPlaybackService.startService(context)
            ensurePlayerReadyForPlayback(index, 0L)
            player.seekTo(index, 0L)
            if (player.playbackState == Player.STATE_IDLE) {
                player.prepare()
            }
            if (keepPlayState) {
                if (wasPlaying) {
                    player.play()
                } else {
                    player.pause()
                }
            } else {
                player.play()
            }
            _currentSong.value = playlist[index]
            AlbumArtCache.instance.preCacheSurroundingSongs(context, playlist, index)
            persistCurrentPlaybackState()
        }
    }

    fun togglePlayPause() {
        android.util.Log.d("PlaybackManager", "togglePlayPause called, currently isPlaying=${player.isPlaying}, state=${player.playbackState}")
        if (wmaPlayer != null) {
            val wp = wmaPlayer
            if (wp != null && wp.isPlaying) {
                wp.pause()
                _isPlaying.value = false
            } else if (wp != null) {
                wp.resume()
                _isPlaying.value = true
            }
        } else if (player.isPlaying) {
            player.pause()
        } else {
            MusicPlaybackService.startService(context)
            ensurePlayerReadyForPlayback()
            if (player.playbackState == Player.STATE_ENDED) {
                player.seekTo(0, 0)
            }
            if (player.playbackState == Player.STATE_IDLE) {
                player.prepare()
            }
            player.play()
        }
        persistCurrentPlaybackState()
    }

    fun play() {
        android.util.Log.d("PlaybackManager", "play called, current state=${player.playbackState}")
        if (wmaPlayer != null) {
            val wp = wmaPlayer
            if (wp != null && !wp.isPlaying) {
                wp.resume()
                _isPlaying.value = true
            }
        } else {
            MusicPlaybackService.startService(context)
            ensurePlayerReadyForPlayback()
            if (player.playbackState == Player.STATE_IDLE) {
                player.prepare()
            }
            player.play()
        }
        persistCurrentPlaybackState()
    }

    fun pause() {
        android.util.Log.d("PlaybackManager", "pause called")
        if (wmaPlayer != null) {
            wmaPlayer?.pause()
            _isPlaying.value = false
        }
        player.pause()
        persistCurrentPlaybackState()
    }

    fun next() {
        val playlist = _currentPlaylist.value
        android.util.Log.d("PlaybackManager", "next called, playlistSize=${playlist.size}")
        if (playlist.isEmpty()) return

        MusicPlaybackService.startService(context)
        ensurePlayerReadyForPlayback()

        val currentSongId = _currentSong.value?.id ?: -1L
        val currentIndex = playlist.indexOfFirst { it.id == currentSongId }.let { if (it != -1) it else 0 }
        val nextIndex = if (currentIndex + 1 < playlist.size) currentIndex + 1 else 0

        playSongAtIndex(nextIndex, keepPlayState = true)
    }

    fun previous() {
        val playlist = _currentPlaylist.value
        android.util.Log.d("PlaybackManager", "previous called, playlistSize=${playlist.size}")
        if (playlist.isEmpty()) return

        MusicPlaybackService.startService(context)
        ensurePlayerReadyForPlayback()

        val currentSongId = _currentSong.value?.id ?: -1L
        val currentIndex = playlist.indexOfFirst { it.id == currentSongId }.let { if (it != -1) it else 0 }
        val prevIndex = if (currentIndex - 1 >= 0) currentIndex - 1 else playlist.size - 1

        playSongAtIndex(prevIndex, keepPlayState = true)
    }

    fun restart() {
        ensurePlayerReadyForPlayback()
        player.seekTo(0L)
        if (player.playbackState == Player.STATE_IDLE) {
            player.prepare()
        }
        player.play()
    }

    fun executeActionSequence(actions: List<GestureAction>) {
        if (actions.isEmpty()) return
        scope.launch(Dispatchers.Main) {
            for (action in actions) {
                when (action) {
                    GestureAction.PLAY_PAUSE -> togglePlayPause()
                    GestureAction.PLAY -> play()
                    GestureAction.PAUSE -> pause()
                    GestureAction.NEXT -> next()
                    GestureAction.PREVIOUS, GestureAction.RESTART_PREVIOUS -> previous()
                    GestureAction.TOGGLE_REPEAT -> toggleRepeat()
                    GestureAction.TOGGLE_SHUFFLE -> toggleShuffle()
                    GestureAction.SHUFFLE_ALL_SONGS -> shuffleAllSongs()
                    GestureAction.PLAY_CURRENT_ALBUM -> playCurrentAlbum()
                    GestureAction.PLAY_CURRENT_ARTIST -> playCurrentArtist()
                    GestureAction.NEXT_ALBUM -> nextAlbum()
                    GestureAction.PREVIOUS_ALBUM -> previousAlbum()
                    GestureAction.FAST_FORWARD -> fastForward()
                    GestureAction.REWIND -> rewind()
                    GestureAction.VOLUME_UP -> increaseVolume()
                    GestureAction.VOLUME_DOWN -> decreaseVolume()
                    else -> {}
                }
            }
        }
    }

    fun restartOrPrevious() {
        if (player.currentPosition > 3000L) {
            player.seekTo(0L)
        } else {
            previous()
        }
    }

    private var isContinuousSeeking = false

    fun seekByDeltaContinuous(deltaMs: Long) {
        isContinuousSeeking = true
        val duration = _durationMs.value.coerceAtLeast(0L)
        val currentPos = _currentPositionMs.value
        val targetPos = (currentPos + deltaMs).coerceIn(0L, duration)

        _currentPositionMs.value = targetPos

        if (duration > 0L) {
            val currentSec = targetPos / 1000L
            val durSec = duration / 1000L
            val formatted = String.format(java.util.Locale.US, "%02d:%02d / %02d:%02d", currentSec / 60, currentSec % 60, durSec / 60, durSec % 60)
            showHudAction(formatted)
        }
    }

    fun commitContinuousSeek() {
        if (isContinuousSeeking) {
            isContinuousSeeking = false
            val finalPos = _currentPositionMs.value
            try {
                if (wmaPlayer != null) {
                    wmaPlayer?.seekTo(finalPos)
                } else {
                    player.seekTo(finalPos)
                }
            } catch (ignored: Exception) {}
        }
    }

    fun seekByDelta(deltaMs: Long) {
        val duration = _durationMs.value.coerceAtLeast(0L)
        val currentPos = _currentPositionMs.value
        val targetPos = (currentPos + deltaMs).coerceIn(0L, duration)

        _currentPositionMs.value = targetPos
        player.seekTo(targetPos)

        if (duration > 0L) {
            val currentSec = targetPos / 1000L
            val durSec = duration / 1000L
            val formatted = String.format(java.util.Locale.US, "%02d:%02d / %02d:%02d", currentSec / 60, currentSec % 60, durSec / 60, durSec % 60)
            showHudAction(formatted)
        }
    }

    fun seekToPosition(positionMs: Long) {
        val duration = _durationMs.value.coerceAtLeast(0L)
        val targetPos = positionMs.coerceIn(0L, duration)

        _currentPositionMs.value = targetPos
        player.seekTo(targetPos)
    }

    fun fastForward(deltaMs: Long = 10000L) {
        seekByDelta(deltaMs)
    }

    fun rewind(deltaMs: Long = 10000L) {
        seekByDelta(-deltaMs)
    }

    fun increaseVolume() {
        lastManualVolumeAdjustMs = 0L
        audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, 0)
        updateVolumeRatio()
    }

    fun decreaseVolume() {
        lastManualVolumeAdjustMs = 0L
        audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, 0)
        updateVolumeRatio()
    }

    private var cachedMaxVolume = -1
    private var lastSetVolume = -1
    private var setVolumeJob: Job? = null

    fun adjustVolumeByDelta(deltaY: Float, heightPx: Float = 1000f) {
        lastManualVolumeAdjustMs = System.currentTimeMillis()
        if (cachedMaxVolume <= 0) {
            cachedMaxVolume = try { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC) } catch (_: Exception) { 15 }
        }
        val maxVol = cachedMaxVolume
        if (maxVol <= 0) return

        val sensitivity = 1.8f
        val ratioDelta = (-deltaY / heightPx.coerceAtLeast(200f)) * sensitivity

        val currentRatio = _currentVolumeRatio.value
        val newRatio = (currentRatio + ratioDelta).coerceIn(0f, 1f)
        _currentVolumeRatio.value = newRatio

        val targetVol = (newRatio * maxVol).toInt().coerceIn(0, maxVol)
        if (targetVol != lastSetVolume) {
            lastSetVolume = targetVol
            setVolumeJob?.cancel()
            // OPTIMIZATION: Dispatch audioManager.setStreamVolume asynchronously to Dispatchers.IO to prevent synchronous binder IPC blocking on the UI thread
            setVolumeJob = scope.launch(Dispatchers.IO) {
                try {
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                } catch (_: Exception) {}
            }
        }
    }

    fun toggleRepeat() {
        val nextMode = when (_repeatMode.value) {
            RepeatMode.OFF -> RepeatMode.SONG
            RepeatMode.SONG -> RepeatMode.ALBUM
            RepeatMode.ALBUM -> RepeatMode.ARTIST
            RepeatMode.ARTIST -> RepeatMode.GENRE
            RepeatMode.GENRE -> RepeatMode.FOLDER
            RepeatMode.FOLDER -> RepeatMode.OFF
        }
        setRepeatMode(nextMode)
    }

    fun setRepeatMode(mode: RepeatMode) {
        _repeatMode.value = mode
        updateQueuePreservingCurrentSong(clearPriorSongs = true)
        persistCurrentPlaybackState()
    }

    fun toggleShuffle() {
        val nextMode = when (_shuffleMode.value) {
            ShuffleMode.OFF -> ShuffleMode.SONGS
            ShuffleMode.SONGS -> ShuffleMode.ALBUMS
            ShuffleMode.ALBUMS -> ShuffleMode.OFF
        }
        setShuffleMode(nextMode)
    }

    fun setShuffleMode(mode: ShuffleMode) {
        _shuffleMode.value = mode
        updateQueuePreservingCurrentSong(clearPriorSongs = true)
        persistCurrentPlaybackState()
    }

    fun sortAlbumSongs(songs: List<Song>): List<Song> {
        if (songs.size <= 1) return songs
        return songs.sortedWith(
            compareBy<Song> { if (it.discNumber > 0) it.discNumber else 1 }
                .thenBy { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
        )
    }

    fun sortLibrarySongs(songs: List<Song>): List<Song> {
        if (songs.size <= 1) return songs
        return songs.sortedWith(
            compareBy(
                String.CASE_INSENSITIVE_ORDER
            ) { song: Song -> song.artist }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { song -> song.album }
                .thenBy { song -> if (song.discNumber > 0) song.discNumber else 1 }
                .thenBy { song -> if (song.trackNumber > 0) song.trackNumber else Int.MAX_VALUE }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { song -> song.title }
        )
    }

    private suspend fun ensureMasterPlaylistLoaded() {
        if (masterPlaylist.isEmpty()) {
            val dbSongs = musicDatabase?.getAllSongs() ?: MusicDatabase(context).getAllSongs()
            val allSongs = if (dbSongs.isNotEmpty()) dbSongs else MediaStoreRepository(context).getAllSongs()
            if (allSongs.isNotEmpty()) {
                masterPlaylist = sortLibrarySongs(allSongs)
                if (unshuffledPlaylist.isEmpty()) {
                    unshuffledPlaylist = masterPlaylist
                }
            }
        }
    }

    fun buildActiveQueue(
        targetSong: Song,
        repeatMode: RepeatMode = _repeatMode.value,
        shuffleMode: ShuffleMode = _shuffleMode.value,
        baseList: List<Song> = unshuffledPlaylist.ifEmpty { masterPlaylist.ifEmpty { _currentPlaylist.value } },
        priorSongs: List<Song> = emptyList()
    ): Pair<List<Song>, Int> {
        if (baseList.isEmpty()) {
            return Pair(listOf(targetSong), 0)
        }
        val sortedBase = sortLibrarySongs(baseList)
        var targetSongs = sortedBase
        when (repeatMode) {
            RepeatMode.ALBUM -> {
                val currentKey = getAlbumKey(targetSong)
                val matching = sortedBase.filter { getAlbumKey(it) == currentKey }
                if (matching.isNotEmpty()) targetSongs = matching
            }
            RepeatMode.ARTIST -> {
                val artistName = targetSong.artist
                if (artistName.isNotBlank()) {
                    val matching = sortedBase.filter { it.artist.equals(artistName, ignoreCase = true) }
                    if (matching.isNotEmpty()) targetSongs = matching
                }
            }
            RepeatMode.GENRE -> {
                val genreName = targetSong.genre
                if (genreName.isNotBlank()) {
                    val matching = sortedBase.filter { it.genre.equals(genreName, ignoreCase = true) }
                    if (matching.isNotEmpty()) targetSongs = matching
                }
            }
            RepeatMode.FOLDER -> {
                val folderPath = targetSong.folderPath
                if (folderPath.isNotBlank()) {
                    val matching = sortedBase.filter {
                        it.folderPath.equals(folderPath, ignoreCase = true) ||
                        it.folderPath.startsWith(folderPath, ignoreCase = true)
                    }
                    if (matching.isNotEmpty()) targetSongs = matching
                }
            }
            RepeatMode.SONG, RepeatMode.OFF -> {}
        }

        val priorIds = priorSongs.map { it.id }.toSet()
        val candidateSongs = targetSongs.filter { !priorIds.contains(it.id) }

        val activeQueue: List<Song>
        val newCurrentIndex: Int

        when (shuffleMode) {
            ShuffleMode.OFF -> {
                val currentIdxInCandidates = candidateSongs.indexOfFirst { it.id == targetSong.id }
                val upcoming = if (currentIdxInCandidates != -1) {
                    val after = candidateSongs.drop(currentIdxInCandidates + 1)
                    val before = candidateSongs.take(currentIdxInCandidates)
                    after + before
                } else {
                    candidateSongs.filter { it.id != targetSong.id }
                }
                activeQueue = priorSongs + listOf(targetSong) + upcoming
                newCurrentIndex = priorSongs.size
            }
            ShuffleMode.SONGS -> {
                val upcoming = candidateSongs.filter { it.id != targetSong.id }.shuffled()
                activeQueue = priorSongs + listOf(targetSong) + upcoming
                newCurrentIndex = priorSongs.size
            }
            ShuffleMode.ALBUMS -> {
                val albumsMap = targetSongs.groupBy { getAlbumKey(it) }
                val currentAlbumKey = getAlbumKey(targetSong)
                val currentAlbumSongs = sortAlbumSongs(albumsMap[currentAlbumKey] ?: targetSongs.filter { getAlbumKey(it) == currentAlbumKey })
                val currentIdx = currentAlbumSongs.indexOfFirst { it.id == targetSong.id }

                val currentAlbumAfter = if (currentIdx != -1) currentAlbumSongs.drop(currentIdx + 1) else emptyList()
                val currentAlbumBefore = if (currentIdx != -1) currentAlbumSongs.take(currentIdx) else emptyList()

                val otherAlbumKeys = (albumsMap.keys - currentAlbumKey).shuffled()

                val upcoming = mutableListOf<Song>()
                upcoming.addAll(currentAlbumAfter)

                for (albumKey in otherAlbumKeys) {
                    val albumSongs = albumsMap[albumKey] ?: emptyList()
                    upcoming.addAll(sortAlbumSongs(albumSongs))
                }
                upcoming.addAll(currentAlbumBefore)

                activeQueue = priorSongs + listOf(targetSong) + upcoming
                newCurrentIndex = priorSongs.size
            }
        }

        return Pair(activeQueue, newCurrentIndex)
    }

    private fun updateQueuePreservingCurrentSong(
        clearPriorSongs: Boolean = false,
        resetPosition: Boolean = false,
        autoPlay: Boolean = false,
        overrideCurrentSong: Song? = null
    ) {
        val current = overrideCurrentSong ?: _currentSong.value ?: return

        scope.launch(Dispatchers.IO) {
            ensureMasterPlaylistLoaded()

            val playlist = _currentPlaylist.value
            val rawBase = if (_repeatMode.value == RepeatMode.OFF) {
                masterPlaylist.ifEmpty { unshuffledPlaylist.ifEmpty { playlist } }
            } else {
                unshuffledPlaylist.ifEmpty { masterPlaylist.ifEmpty { playlist } }
            }
            if (rawBase.isEmpty()) return@launch

            val baseList = sortLibrarySongs(rawBase)
            val currentIndex = if (clearPriorSongs) -1 else try {
                withContext(Dispatchers.Main) { player.currentMediaItemIndex }
            } catch (_: Exception) { -1 }

            val priorSongs = if (!clearPriorSongs && playlist.isNotEmpty() && currentIndex in playlist.indices) {
                playlist.take(currentIndex)
            } else emptyList()

            val (activeQueue, newCurrentIndex) = buildActiveQueue(
                targetSong = current,
                repeatMode = _repeatMode.value,
                shuffleMode = _shuffleMode.value,
                baseList = baseList,
                priorSongs = priorSongs
            )

            val mediaItems = activeQueue.mapIndexed { idx, item ->
                songToMediaItem(item, context, includeArtworkData = (idx == newCurrentIndex))
            }

            withContext(Dispatchers.Main) {
                val playerRepeatMode = when (_repeatMode.value) {
                    RepeatMode.SONG -> Player.REPEAT_MODE_ONE
                    RepeatMode.ALBUM, RepeatMode.ARTIST, RepeatMode.GENRE, RepeatMode.FOLDER -> Player.REPEAT_MODE_ALL
                    RepeatMode.OFF -> Player.REPEAT_MODE_OFF
                }

                _currentSong.value = activeQueue.getOrNull(newCurrentIndex) ?: current
                _currentPlaylist.value = activeQueue

                isInternalRepeatChange = true
                isInternalShuffleChange = true
                try {
                    player.repeatMode = playerRepeatMode
                    // CRITICAL: player.shuffleModeEnabled MUST ALWAYS BE FALSE.
                    // TravelingTunes explicitly builds and pre-shuffles the active queue (`activeQueue` / `_currentPlaylist.value`)
                    // according to the app's `_shuffleMode` (e.g. Shuffle Songs or Shuffle Albums).
                    // If ExoPlayer's `shuffleModeEnabled` is set to `true`, ExoPlayer applies a secondary random ShuffleOrder
                    // on top of `activeQueue`. This breaks sequential track playback in Shuffle Albums (`ShuffleMode.ALBUMS`)
                    // and causes Android Auto / MediaController "Next" commands to jump to random indices.
                    player.shuffleModeEnabled = false

                    val currentPos = if (resetPosition) 0L else try { player.currentPosition.coerceAtLeast(0L) } catch (_: Exception) { 0L }
                    val wasPlaying = _isPlaying.value || (try { player.playWhenReady && player.playbackState != Player.STATE_IDLE && player.playbackState != Player.STATE_ENDED } catch (_: Exception) { false })
                    player.setMediaItems(mediaItems, newCurrentIndex, currentPos)
                    player.prepare()
                    if (clearPriorSongs || autoPlay || wasPlaying) {
                        player.play()
                    } else {
                        player.pause()
                    }
                } finally {
                    isInternalRepeatChange = false
                    isInternalShuffleChange = false
                }
            }
        }
    }

    fun playCurrentAlbum() {
        MusicPlaybackService.startService(context)
        scope.launch(Dispatchers.IO) {
            ensureMasterPlaylistLoaded()
            val current = _currentSong.value ?: masterPlaylist.firstOrNull() ?: return@launch
            val currentKey = getAlbumKey(current)

            val albumSongs = sortAlbumSongs(masterPlaylist.filter { getAlbumKey(it) == currentKey })
            val targetTrack = albumSongs.firstOrNull() ?: current

            withContext(Dispatchers.Main) {
                unshuffledPlaylist = masterPlaylist
                _shuffleMode.value = ShuffleMode.OFF
                _repeatMode.value = RepeatMode.ALBUM

                updateQueuePreservingCurrentSong(clearPriorSongs = true, overrideCurrentSong = targetTrack)
                persistCurrentPlaybackState()
            }
        }
    }

    fun playCurrentArtist() {
        MusicPlaybackService.startService(context)
        scope.launch(Dispatchers.IO) {
            ensureMasterPlaylistLoaded()
            val current = _currentSong.value ?: masterPlaylist.firstOrNull() ?: return@launch
            val artistName = current.artist
            if (artistName.isBlank()) return@launch

            val artistSongs = sortLibrarySongs(masterPlaylist.filter { it.artist.equals(artistName, ignoreCase = true) })
            val targetTrack = artistSongs.firstOrNull() ?: current

            withContext(Dispatchers.Main) {
                unshuffledPlaylist = masterPlaylist
                _shuffleMode.value = ShuffleMode.OFF
                _repeatMode.value = RepeatMode.ARTIST

                updateQueuePreservingCurrentSong(clearPriorSongs = true, overrideCurrentSong = targetTrack)
                persistCurrentPlaybackState()
            }
        }
    }

    fun playCurrentFolder() {
        MusicPlaybackService.startService(context)
        scope.launch(Dispatchers.IO) {
            ensureMasterPlaylistLoaded()
            val current = _currentSong.value ?: masterPlaylist.firstOrNull() ?: return@launch
            val folderPath = current.folderPath
            if (folderPath.isBlank()) return@launch

            val folderSongs = sortLibrarySongs(masterPlaylist.filter {
                it.folderPath.equals(folderPath, ignoreCase = true) ||
                it.folderPath.startsWith(folderPath, ignoreCase = true)
            })
            val targetTrack = folderSongs.firstOrNull() ?: current

            withContext(Dispatchers.Main) {
                unshuffledPlaylist = masterPlaylist
                _shuffleMode.value = ShuffleMode.OFF
                _repeatMode.value = RepeatMode.FOLDER

                updateQueuePreservingCurrentSong(clearPriorSongs = true, overrideCurrentSong = targetTrack)
                persistCurrentPlaybackState()
            }
        }
    }

    private fun findNextAlbumIndexInQueue(
        playlist: List<Song>,
        currentIndex: Int
    ): Int? {
        if (playlist.isEmpty() || currentIndex !in playlist.indices) return null
        val currentAlbumKey = getAlbumKey(playlist[currentIndex])

        for (i in (currentIndex + 1) until playlist.size) {
            if (getAlbumKey(playlist[i]) != currentAlbumKey) {
                return i
            }
        }
        for (i in 0 until currentIndex) {
            if (getAlbumKey(playlist[i]) != currentAlbumKey) {
                return i
            }
        }
        return null
    }

    private fun findPreviousAlbumIndexInQueue(
        playlist: List<Song>,
        currentIndex: Int,
        currentPositionMs: Long
    ): Int? {
        if (playlist.isEmpty() || currentIndex !in playlist.indices) return null
        val currentAlbumKey = getAlbumKey(playlist[currentIndex])

        var currentAlbumStartIdx = currentIndex
        while (currentAlbumStartIdx > 0 && getAlbumKey(playlist[currentAlbumStartIdx - 1]) == currentAlbumKey) {
            currentAlbumStartIdx--
        }

        if (currentPositionMs > 3000L && currentIndex != currentAlbumStartIdx) {
            return currentAlbumStartIdx
        }

        var targetAlbumIdx: Int? = null
        for (i in (currentAlbumStartIdx - 1) downTo 0) {
            if (getAlbumKey(playlist[i]) != currentAlbumKey) {
                targetAlbumIdx = i
                break
            }
        }

        if (targetAlbumIdx == null) {
            for (i in (playlist.size - 1) downTo (currentIndex + 1)) {
                if (getAlbumKey(playlist[i]) != currentAlbumKey) {
                    targetAlbumIdx = i
                    break
                }
            }
        }

        if (targetAlbumIdx == null) {
            return currentAlbumStartIdx
        }

        val targetAlbumKey = getAlbumKey(playlist[targetAlbumIdx])
        var targetStartIdx = targetAlbumIdx
        while (targetStartIdx > 0 && getAlbumKey(playlist[targetStartIdx - 1]) == targetAlbumKey) {
            targetStartIdx--
        }

        return targetStartIdx
    }

    fun nextAlbum() {
        val current = _currentSong.value ?: return
        val playlist = _currentPlaylist.value
        val currentIndex = playlist.indexOfFirst { it.id == current.id }

        if (playlist.isNotEmpty() && currentIndex != -1) {
            val nextIdx = findNextAlbumIndexInQueue(playlist, currentIndex)
            if (nextIdx != null) {
                playSongAtIndex(nextIdx, keepPlayState = true)
                return
            }
        }

        val rawBase = masterPlaylist.ifEmpty { unshuffledPlaylist.ifEmpty { _currentPlaylist.value } }
        val baseList = sortLibrarySongs(rawBase)
        if (baseList.isEmpty()) return

        val scopeSongs = when (_repeatMode.value) {
            RepeatMode.ARTIST -> {
                val artistName = current.artist
                if (artistName.isNotBlank()) {
                    baseList.filter { it.artist.equals(artistName, ignoreCase = true) }
                } else baseList
            }
            RepeatMode.GENRE -> {
                val genreName = current.genre
                if (genreName.isNotBlank()) {
                    baseList.filter { it.genre.equals(genreName, ignoreCase = true) }
                } else baseList
            }
            else -> baseList
        }

        val albumsMap = scopeSongs.groupBy { getAlbumKey(it) }
        val sortedAlbumKeys = albumsMap.keys.sortedWith(
            compareBy<String, String>(String.CASE_INSENSITIVE_ORDER) { key -> albumsMap[key]?.firstOrNull()?.artist ?: "" }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { key -> albumsMap[key]?.firstOrNull()?.album ?: "" }
        )

        if (sortedAlbumKeys.isEmpty()) return

        val currentKey = getAlbumKey(current)
        val currentIdx = sortedAlbumKeys.indexOf(currentKey)

        val nextIdx = if (currentIdx != -1) {
            (currentIdx + 1) % sortedAlbumKeys.size
        } else 0

        val nextAlbumKey = sortedAlbumKeys[nextIdx]
        val nextAlbumSongs = sortAlbumSongs(albumsMap[nextAlbumKey] ?: emptyList())
        val firstTrack = nextAlbumSongs.firstOrNull() ?: return

        updateQueuePreservingCurrentSong(resetPosition = true, autoPlay = false, overrideCurrentSong = firstTrack)
    }

    fun previousAlbum() {
        val current = _currentSong.value ?: return
        val playlist = _currentPlaylist.value
        val currentIndex = playlist.indexOfFirst { it.id == current.id }

        if (playlist.isNotEmpty() && currentIndex != -1) {
            val currentPos = try { player.currentPosition.coerceAtLeast(0L) } catch (_: Exception) { 0L }
            val prevIdx = findPreviousAlbumIndexInQueue(playlist, currentIndex, currentPos)
            if (prevIdx != null) {
                playSongAtIndex(prevIdx, keepPlayState = true)
                return
            }
        }

        val rawBase = masterPlaylist.ifEmpty { unshuffledPlaylist.ifEmpty { _currentPlaylist.value } }
        val baseList = sortLibrarySongs(rawBase)
        if (baseList.isEmpty()) return

        val scopeSongs = when (_repeatMode.value) {
            RepeatMode.ARTIST -> {
                val artistName = current.artist
                if (artistName.isNotBlank()) {
                    baseList.filter { it.artist.equals(artistName, ignoreCase = true) }
                } else baseList
            }
            RepeatMode.GENRE -> {
                val genreName = current.genre
                if (genreName.isNotBlank()) {
                    baseList.filter { it.genre.equals(genreName, ignoreCase = true) }
                } else baseList
            }
            else -> baseList
        }

        val albumsMap = scopeSongs.groupBy { getAlbumKey(it) }
        val sortedAlbumKeys = albumsMap.keys.sortedWith(
            compareBy<String, String>(String.CASE_INSENSITIVE_ORDER) { key -> albumsMap[key]?.firstOrNull()?.artist ?: "" }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { key -> albumsMap[key]?.firstOrNull()?.album ?: "" }
        )

        if (sortedAlbumKeys.isEmpty()) return

        val currentKey = getAlbumKey(current)
        val currentIdx = sortedAlbumKeys.indexOf(currentKey)

        val currentAlbumSongs = sortAlbumSongs(albumsMap[currentKey] ?: emptyList())
        val currentAlbumTrack1 = currentAlbumSongs.firstOrNull()

        val currentPos = try { player.currentPosition } catch (_: Exception) { 0L }
        val isPastThreshold = currentPos > 3000L && currentAlbumTrack1 != null && current.id != currentAlbumTrack1.id

        val prevIdx = if (isPastThreshold) {
            currentIdx.coerceAtLeast(0)
        } else if (currentIdx != -1) {
            if (currentIdx - 1 < 0) sortedAlbumKeys.size - 1 else currentIdx - 1
        } else 0

        val prevAlbumKey = sortedAlbumKeys[prevIdx]
        val prevAlbumSongs = sortAlbumSongs(albumsMap[prevAlbumKey] ?: emptyList())
        val targetTrack = prevAlbumSongs.firstOrNull() ?: return

        updateQueuePreservingCurrentSong(resetPosition = true, autoPlay = false, overrideCurrentSong = targetTrack)
    }

    fun getNextSong(): Song? {
        val playlist = _currentPlaylist.value
        val current = _currentSong.value ?: return null
        val idx = playlist.indexOfFirst { it.id == current.id }
        return if (idx != -1 && idx + 1 in playlist.indices) playlist[idx + 1] else playlist.firstOrNull()
    }

    fun getPreviousSong(): Song? {
        val playlist = _currentPlaylist.value
        val current = _currentSong.value ?: return null
        val idx = playlist.indexOfFirst { it.id == current.id }
        return if (idx != -1 && idx - 1 in playlist.indices) playlist[idx - 1] else playlist.lastOrNull()
    }

    fun getNextAlbumFirstTrack(): Song? {
        val current = _currentSong.value ?: return null
        val playlist = _currentPlaylist.value
        val currentIndex = playlist.indexOfFirst { it.id == current.id }

        if (playlist.isNotEmpty() && currentIndex != -1) {
            val nextIdx = findNextAlbumIndexInQueue(playlist, currentIndex)
            if (nextIdx != null) {
                return playlist[nextIdx]
            }
        }

        val rawBase = masterPlaylist.ifEmpty { unshuffledPlaylist.ifEmpty { _currentPlaylist.value } }
        val baseList = sortLibrarySongs(rawBase)
        if (baseList.isEmpty()) return null

        val scopeSongs = when (_repeatMode.value) {
            RepeatMode.ARTIST -> {
                val artistName = current.artist
                if (artistName.isNotBlank()) baseList.filter { it.artist.equals(artistName, ignoreCase = true) } else baseList
            }
            RepeatMode.GENRE -> {
                val genreName = current.genre
                if (genreName.isNotBlank()) baseList.filter { it.genre.equals(genreName, ignoreCase = true) } else baseList
            }
            else -> baseList
        }

        val albumsMap = scopeSongs.groupBy { getAlbumKey(it) }
        val sortedAlbumKeys = albumsMap.keys.sortedWith(
            compareBy<String, String>(String.CASE_INSENSITIVE_ORDER) { key -> albumsMap[key]?.firstOrNull()?.artist ?: "" }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { key -> albumsMap[key]?.firstOrNull()?.album ?: "" }
        )
        if (sortedAlbumKeys.isEmpty()) return null

        val currentKey = getAlbumKey(current)
        val currentIdx = sortedAlbumKeys.indexOf(currentKey)
        val nextIdx = if (currentIdx != -1) (currentIdx + 1) % sortedAlbumKeys.size else 0

        val nextAlbumKey = sortedAlbumKeys[nextIdx]
        val nextAlbumSongs = sortAlbumSongs(albumsMap[nextAlbumKey] ?: emptyList())
        return nextAlbumSongs.firstOrNull()
    }

    fun getPreviousAlbumFirstTrack(): Song? {
        val current = _currentSong.value ?: return null
        val playlist = _currentPlaylist.value
        val currentIndex = playlist.indexOfFirst { it.id == current.id }

        if (playlist.isNotEmpty() && currentIndex != -1) {
            val currentPos = try { player.currentPosition.coerceAtLeast(0L) } catch (_: Exception) { 0L }
            val prevIdx = findPreviousAlbumIndexInQueue(playlist, currentIndex, currentPos)
            if (prevIdx != null) {
                return playlist[prevIdx]
            }
        }

        val rawBase = masterPlaylist.ifEmpty { unshuffledPlaylist.ifEmpty { _currentPlaylist.value } }
        val baseList = sortLibrarySongs(rawBase)
        if (baseList.isEmpty()) return null

        val scopeSongs = when (_repeatMode.value) {
            RepeatMode.ARTIST -> {
                val artistName = current.artist
                if (artistName.isNotBlank()) baseList.filter { it.artist.equals(artistName, ignoreCase = true) } else baseList
            }
            RepeatMode.GENRE -> {
                val genreName = current.genre
                if (genreName.isNotBlank()) baseList.filter { it.genre.equals(genreName, ignoreCase = true) } else baseList
            }
            else -> baseList
        }

        val albumsMap = scopeSongs.groupBy { getAlbumKey(it) }
        val sortedAlbumKeys = albumsMap.keys.sortedWith(
            compareBy<String, String>(String.CASE_INSENSITIVE_ORDER) { key -> albumsMap[key]?.firstOrNull()?.artist ?: "" }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { key -> albumsMap[key]?.firstOrNull()?.album ?: "" }
        )
        if (sortedAlbumKeys.isEmpty()) return null

        val currentKey = getAlbumKey(current)
        val currentIdx = sortedAlbumKeys.indexOf(currentKey)
        val currentAlbumSongs = sortAlbumSongs(albumsMap[currentKey] ?: emptyList())
        val currentAlbumTrack1 = currentAlbumSongs.firstOrNull()

        val currentPos = try { player.currentPosition } catch (_: Exception) { 0L }
        val isPastThreshold = currentPos > 3000L && currentAlbumTrack1 != null && current.id != currentAlbumTrack1.id

        val prevIdx = if (isPastThreshold) {
            currentIdx.coerceAtLeast(0)
        } else if (currentIdx != -1) {
            if (currentIdx - 1 < 0) sortedAlbumKeys.size - 1 else currentIdx - 1
        } else 0

        val prevAlbumKey = sortedAlbumKeys[prevIdx]
        val prevAlbumSongs = sortAlbumSongs(albumsMap[prevAlbumKey] ?: emptyList())
        return prevAlbumSongs.firstOrNull()
    }

    fun getArtistFirstTrack(): Song? {
        val current = _currentSong.value ?: return null
        val artistName = current.artist
        if (artistName.isBlank()) return null
        val rawBase = masterPlaylist.ifEmpty { unshuffledPlaylist.ifEmpty { _currentPlaylist.value } }
        val baseList = sortLibrarySongs(rawBase)
        return baseList.filter { it.artist.equals(artistName, ignoreCase = true) }.firstOrNull()
    }

    fun getAlbumFirstTrack(): Song? {
        val current = _currentSong.value ?: return null
        val currentKey = getAlbumKey(current)
        val rawBase = masterPlaylist.ifEmpty { unshuffledPlaylist.ifEmpty { _currentPlaylist.value } }
        val baseList = sortLibrarySongs(rawBase)
        return sortAlbumSongs(baseList.filter { getAlbumKey(it) == currentKey }).firstOrNull()
    }

    fun increaseRating() {
        if (_currentRating.value < 5) {
            _currentRating.value += 1
        }
    }

    fun decreaseRating() {
        if (_currentRating.value > 0) {
            _currentRating.value -= 1
        }
    }

    fun addSongToQueue(song: Song) {
        addSongsToQueue(listOf(song))
    }

    fun addSongsToQueue(songs: List<Song>) {
        if (songs.isEmpty()) return
        val wasEmpty = _currentPlaylist.value.isEmpty()
        val updated = _currentPlaylist.value + songs
        _currentPlaylist.value = updated
        player.addMediaItems(songs.map { songToMediaItem(it, context, includeArtworkData = false) })
        if (wasEmpty) {
            player.prepare()
            _currentSong.value = songs.firstOrNull()
        }
        persistCurrentPlaybackState()
    }

    fun playNext(song: Song) {
        playNext(listOf(song))
    }

    fun playNext(songs: List<Song>) {
        if (songs.isEmpty()) return
        if (_currentPlaylist.value.isEmpty()) {
            addSongsToQueue(songs)
            return
        }
        val currentIndex = try { player.currentMediaItemIndex } catch (_: Exception) { 0 }
        val currentPlaylistSize = _currentPlaylist.value.size
        val insertIndex = (if (currentIndex in 0 until currentPlaylistSize) currentIndex + 1 else currentPlaylistSize).coerceIn(0, currentPlaylistSize)
        val updated = _currentPlaylist.value.toMutableList()
        updated.addAll(insertIndex, songs)
        _currentPlaylist.value = updated
        player.addMediaItems(insertIndex, songs.map { songToMediaItem(it, context, includeArtworkData = false) })
        persistCurrentPlaybackState()
    }

    fun playAfterAlbum(song: Song) {
        playAfterAlbum(listOf(song))
    }

    fun playAfterAlbum(songs: List<Song>) {
        if (songs.isEmpty()) return
        val playlist = _currentPlaylist.value
        if (playlist.isEmpty()) {
            addSongsToQueue(songs)
            return
        }
        val currentIndex = try { player.currentMediaItemIndex } catch (_: Exception) { 0 }
        val validIndex = if (currentIndex in playlist.indices) currentIndex else 0
        val currentAlbumKey = getAlbumKey(playlist[validIndex])

        var insertIndex = playlist.size
        for (i in (validIndex + 1) until playlist.size) {
            if (getAlbumKey(playlist[i]) != currentAlbumKey) {
                insertIndex = i
                break
            }
        }

        val updated = playlist.toMutableList()
        updated.addAll(insertIndex, songs)
        _currentPlaylist.value = updated
        player.addMediaItems(insertIndex, songs.map { songToMediaItem(it, context, includeArtworkData = false) })
        persistCurrentPlaybackState()
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val list = _currentPlaylist.value.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)
        _currentPlaylist.value = list
        player.moveMediaItem(fromIndex, toIndex)
        persistCurrentPlaybackState()
    }

    fun removeQueueItem(index: Int) {
        val list = _currentPlaylist.value.toMutableList()
        if (index !in list.indices) return
        list.removeAt(index)
        _currentPlaylist.value = list
        player.removeMediaItem(index)
        if (_currentPlaylist.value.isEmpty()) {
            _currentSong.value = null
        } else {
            val newIndex = player.currentMediaItemIndex.coerceIn(0, _currentPlaylist.value.size - 1)
            _currentSong.value = _currentPlaylist.value.getOrNull(newIndex)
        }
        persistCurrentPlaybackState()
    }

    fun updateSongMetadataInQueue(updatedSongs: List<Song>) {
        if (updatedSongs.isEmpty()) return
        val map = updatedSongs.associateBy { it.id }

        var playlistChanged = false
        val newPlaylist = _currentPlaylist.value.map { song ->
            val updated = map[song.id]
            if (updated != null) {
                playlistChanged = true
                updated
            } else {
                song
            }
        }

        if (playlistChanged) {
            _currentPlaylist.value = newPlaylist
        }

        val current = _currentSong.value
        if (current != null && map.containsKey(current.id)) {
            _currentSong.value = map[current.id]
        }

        masterPlaylist = masterPlaylist.map { song -> map[song.id] ?: song }
        unshuffledPlaylist = unshuffledPlaylist.map { song -> map[song.id] ?: song }

        persistCurrentPlaybackState(debounceMs = 0L)
    }

    fun refreshCurrentSongArtwork() {
        scope.launch(Dispatchers.IO) {
            val updatedSongs = musicDatabase?.getAllSongs() ?: emptyList()
            if (updatedSongs.isNotEmpty()) {
                withContext(Dispatchers.Main) {
                    updateSongMetadataInQueue(updatedSongs)
                }
            }
        }
    }

    fun showHudAction(actionText: String) {
        // Disabled pop-up announcements per user requirement
        _actionHudText.value = null
    }

    fun clearHudAction() {
        _actionHudText.value = null
    }

    fun playFromSearchQuery(
        query: String? = null,
        focus: String? = null,
        title: String? = null,
        artist: String? = null,
        album: String? = null,
        genre: String? = null
    ) {
        MusicPlaybackService.startService(context)

        scope.launch(Dispatchers.IO) {
            val db = musicDatabase
            val dbSongs = db?.getAllSongs().orEmpty()
            val allSongs = if (dbSongs.isNotEmpty()) dbSongs else MediaStoreRepository(context).getAllSongs()
            if (allSongs.isEmpty()) {
                withContext(Dispatchers.Main) {
                    shuffleAllSongs()
                }
                return@launch
            }

            val cleanQuery = query?.trim()?.lowercase().orEmpty()
            val cleanTitle = title?.trim()?.lowercase().orEmpty()
            val cleanArtist = artist?.trim()?.lowercase().orEmpty()
            val cleanAlbum = album?.trim()?.lowercase().orEmpty()
            val cleanGenre = genre?.trim()?.lowercase().orEmpty()

            var matchedPlaylist = mutableListOf<Song>()
            var startIndex = 0

            if (cleanTitle.isNotEmpty()) {
                val matches = allSongs.filter { song ->
                    val titleMatch = song.title.lowercase().contains(cleanTitle)
                    val artistMatch = cleanArtist.isEmpty() || song.artist.lowercase().contains(cleanArtist)
                    val albumMatch = cleanAlbum.isEmpty() || song.album.lowercase().contains(cleanAlbum)
                    titleMatch && artistMatch && albumMatch
                }

                if (matches.isNotEmpty()) {
                    val targetSong = matches.first()
                    val albumSongs = allSongs.filter { it.album.equals(targetSong.album, ignoreCase = true) }
                    if (albumSongs.size > 1) {
                        matchedPlaylist = albumSongs.toMutableList()
                        startIndex = matchedPlaylist.indexOfFirst { it.id == targetSong.id }.coerceAtLeast(0)
                    } else {
                        matchedPlaylist = mutableListOf(targetSong)
                        startIndex = 0
                    }
                }
            }

            if (matchedPlaylist.isEmpty() && cleanAlbum.isNotEmpty()) {
                val albumSongs = allSongs.filter { song ->
                    song.album.lowercase().contains(cleanAlbum) &&
                            (cleanArtist.isEmpty() || song.artist.lowercase().contains(cleanArtist))
                }
                if (albumSongs.isNotEmpty()) {
                    matchedPlaylist = albumSongs.toMutableList()
                    startIndex = 0
                }
            }

            if (matchedPlaylist.isEmpty() && cleanArtist.isNotEmpty()) {
                val artistSongs = allSongs.filter { song ->
                    song.artist.lowercase().contains(cleanArtist)
                }
                if (artistSongs.isNotEmpty()) {
                    matchedPlaylist = artistSongs.toMutableList()
                    startIndex = 0
                }
            }

            if (matchedPlaylist.isEmpty() && cleanGenre.isNotEmpty()) {
                val genreSongs = allSongs.filter { song ->
                    song.genre.lowercase().contains(cleanGenre)
                }
                if (genreSongs.isNotEmpty()) {
                    matchedPlaylist = genreSongs.toMutableList()
                    startIndex = 0
                }
            }

            if (matchedPlaylist.isEmpty() && cleanQuery.isNotEmpty()) {
                val searchResults = if (db != null) {
                    db.searchSongs(cleanQuery)
                } else {
                    allSongs.filter {
                        it.title.lowercase().contains(cleanQuery) ||
                                it.artist.lowercase().contains(cleanQuery) ||
                                it.album.lowercase().contains(cleanQuery)
                    }
                }
                if (searchResults.isNotEmpty()) {
                    matchedPlaylist = searchResults.toMutableList()
                    startIndex = 0
                }
            }

            if (matchedPlaylist.isEmpty()) {
                matchedPlaylist = allSongs.toMutableList()
                startIndex = 0
            }

            withContext(Dispatchers.Main) {
                setPlaylistAndPlay(matchedPlaylist, startIndex = startIndex, shuffle = false)
            }
        }
    }

    fun release() {
        try {
            android.util.Log.i("PlaybackManager", "Releasing PlaybackManager player")
            player.release()
        } catch (e: Exception) {
            android.util.Log.w("PlaybackManager", "Error releasing player", e)
        } finally {
            MusicPlaybackService.resetSharedPlayer()
        }
    }
}
