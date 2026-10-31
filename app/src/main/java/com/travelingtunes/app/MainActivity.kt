package com.travelingtunes.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.travelingtunes.app.core.database.LibraryStats
import com.travelingtunes.app.core.database.MusicDatabase
import com.travelingtunes.app.core.datastore.SettingsDataStore
import com.travelingtunes.app.core.location.AmbientNoiseManager
import com.travelingtunes.app.core.location.SpeedVolumeManager
import com.travelingtunes.app.core.media.MediaStoreRepository
import com.travelingtunes.app.core.media.MusicScanner
import com.travelingtunes.app.core.media.PlaybackManager
import com.travelingtunes.app.core.model.NormalizationMode
import com.travelingtunes.app.core.model.NormalizationSettings
import com.travelingtunes.app.core.model.NormalizationSummary
import com.travelingtunes.app.core.theme.TravelingTunesTheme
import com.travelingtunes.app.feature.player.PlayerScreen
import com.travelingtunes.app.feature.quickstart.QuickStartScreen
import com.travelingtunes.app.feature.settings.DownloadedArtBrowserScreen
import com.travelingtunes.app.feature.settings.DuplicateTrackIdentifierScreen
import com.travelingtunes.app.feature.settings.GestureAssignmentScreen
import com.travelingtunes.app.feature.settings.SettingsScreen
import com.travelingtunes.app.core.crash.CrashLogManager
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var settingsDataStore: SettingsDataStore
    private lateinit var playbackManager: PlaybackManager
    private lateinit var mediaStoreRepository: MediaStoreRepository
    private lateinit var speedVolumeManager: SpeedVolumeManager
    private lateinit var ambientNoiseManager: AmbientNoiseManager
    private lateinit var musicDatabase: MusicDatabase
    private lateinit var musicScanner: MusicScanner

    private var currentGpsSensitivity: Float = 0.5f

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val audioGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions[Manifest.permission.READ_MEDIA_AUDIO] == true
        } else {
            permissions[Manifest.permission.READ_EXTERNAL_STORAGE] == true
        }
        if (audioGranted) {
            loadInitialMusic()
        }
    }

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            speedVolumeManager.startTracking(currentGpsSensitivity)
        } else {
            android.widget.Toast.makeText(
                applicationContext,
                "Location permission is required for Speed-Based Volume Adjustment.",
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }

    private val recordAudioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            ambientNoiseManager.startListening()
        } else {
            android.widget.Toast.makeText(
                applicationContext,
                "Microphone permission is required for Ambient Noise Compensation.",
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }

    private val folderPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }

            val docFile = DocumentFile.fromTreeUri(applicationContext, uri)
            val folderName = docFile?.name ?: uri.lastPathSegment ?: "Music Folder"

            lifecycleScope.launch {
                settingsDataStore.setMusicFolder(uri.toString(), folderName)
                settingsDataStore.setFirstRunPrompted(true)
                musicScanner.scanFolder(uri)
                settingsDataStore.setLastScanTime(System.currentTimeMillis())
                val scannedSongs = musicDatabase.getAllSongs()
                if (scannedSongs.isNotEmpty()) {
                    playbackManager.setPlaylistAndPlay(scannedSongs, 0, shuffle = true)
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        settingsDataStore = SettingsDataStore(applicationContext)
        mediaStoreRepository = MediaStoreRepository(applicationContext)
        speedVolumeManager = SpeedVolumeManager(applicationContext)
        ambientNoiseManager = AmbientNoiseManager(applicationContext)
        musicDatabase = MusicDatabase(applicationContext)
        musicScanner = MusicScanner(applicationContext, musicDatabase)
        playbackManager = PlaybackManager.getInstance(applicationContext, settingsDataStore, musicDatabase)

        CrashLogManager.installHandler(applicationContext, settingsDataStore)
        CrashLogManager.cleanupOldLogs(applicationContext)

        if (CrashLogManager.hasPriorCrash(applicationContext) || CrashLogManager.shouldResetSettingsSubmenu(applicationContext)) {
            lifecycleScope.launch(Dispatchers.IO) {
                settingsDataStore.setLastSettingsSubmenu(null)
            }
            CrashLogManager.clearResetSettingsSubmenuFlag(applicationContext)
        }

        requestRequiredPermissions()
        handleVoiceSearchIntent(intent)

        setContent {
            val activityScope = rememberCoroutineScope()
            val localContext = LocalContext.current
            var showPriorCrashDialog by remember { mutableStateOf(CrashLogManager.hasPriorCrash(localContext)) }

            LaunchedEffect(showPriorCrashDialog) {
                if (showPriorCrashDialog) {
                    settingsDataStore.setLastSettingsSubmenu(null)
                }
            }

            if (showPriorCrashDialog) {
                val crashText = remember { CrashLogManager.getLatestCrashLogText(localContext) ?: "" }
                val isPlaybackError = crashText.contains("Playback Error")
                val dialogTitle = if (isPlaybackError) "Prior Playback Error Detected" else "Prior App Crash Detected"
                val dialogMessage = if (isPlaybackError) {
                    "TravelingTunes detected a playback error during a previous session. Would you like to share the error log to help diagnose and fix the issue?"
                } else {
                    "TravelingTunes detected an error during a previous session. Would you like to share the crash log to help diagnose the issue?"
                }
                val buttonLabel = if (isPlaybackError) "Share Playback Error Log" else "Share Crash Log"

                AlertDialog(
                    onDismissRequest = {
                        CrashLogManager.clearCrashLogs(localContext)
                        showPriorCrashDialog = false
                    },
                    title = { Text(dialogTitle, fontWeight = FontWeight.Bold) },
                    text = {
                        Text(dialogMessage)
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                if (crashText.isNotBlank()) {
                                    CrashLogManager.shareCrashLog(localContext, crashText)
                                }
                                CrashLogManager.clearCrashLogs(localContext)
                                showPriorCrashDialog = false
                            }
                        ) {
                            Text(buttonLabel)
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                CrashLogManager.clearCrashLogs(localContext)
                                showPriorCrashDialog = false
                            }
                        ) {
                            Text("Dismiss & Clear")
                        }
                    }
                )
            }
            val displaySettings by settingsDataStore.displaySettingsFlow.collectAsState(initial = com.travelingtunes.app.core.model.DisplaySettings())
            val themeSettings by settingsDataStore.themeSettingsFlow.collectAsState(initial = com.travelingtunes.app.core.model.ThemeSettings())

            LaunchedEffect(Unit) {
                com.travelingtunes.app.core.theme.AlbumArtColorCache.instance.clear()
                com.travelingtunes.app.core.media.AutoArtworkCache.clearCache(applicationContext)
            }

            val gestureBindings by settingsDataStore.gestureBindingsFlow.collectAsState(initial = emptyMap())
            val gpsVolumeEnabled by settingsDataStore.gpsVolumeEnabledFlow.collectAsState(initial = false)
            val gpsSensitivity by settingsDataStore.gpsSensitivityFlow.collectAsState(initial = 0.5f)

            val musicFolderUri by settingsDataStore.musicFolderUriFlow.collectAsState(initial = null)
            val musicFolderName by settingsDataStore.musicFolderNameFlow.collectAsState(initial = null)
            val lastScanTime by settingsDataStore.lastScanTimeFlow.collectAsState(initial = 0L)
            val firstRunPrompted by settingsDataStore.firstRunPromptedFlow.collectAsState(initial = false)
            val autoRescanEnabled by settingsDataStore.autoRescanFlow.collectAsState(initial = false)

            val isScanning by musicScanner.isScanning.collectAsState()
            val scanStatusMessage by musicScanner.statusMessage.collectAsState()
            val isAutoRescanWaiting by musicScanner.isAutoRescanWaiting.collectAsState()
            val autoRescanStatusMessage by musicScanner.autoRescanStatusMessage.collectAsState()

            val isDownloadingArt by musicScanner.isDownloadingArt.collectAsState()
            val artDownloadStatusMessage by musicScanner.artDownloadStatusMessage.collectAsState()
            val artDownloadDownloadedCount by musicScanner.artDownloadDownloadedCount.collectAsState()
            val artDownloadFailedCount by musicScanner.artDownloadFailedCount.collectAsState()
            val artDownloadTotalCount by musicScanner.artDownloadTotalCount.collectAsState()
            val lastAuditReport by musicScanner.lastAuditReport.collectAsState()

            val cddbOverridesCount by produceState(initialValue = 0, key1 = lastScanTime) {
                value = musicScanner.getCddbOverridesCount()
            }
            val isEmbeddingCddb by musicScanner.isEmbeddingCddb.collectAsState()
            val cddbEmbeddingStatus by musicScanner.cddbStatusMessage.collectAsState()

            var libraryStats by remember { mutableStateOf(LibraryStats()) }

            LaunchedEffect(lastScanTime, isScanning) {
                libraryStats = musicDatabase.getLibraryStats()
            }

            LaunchedEffect(autoRescanEnabled, musicFolderUri) {
                val folderUriStr = musicFolderUri
                if (autoRescanEnabled && !folderUriStr.isNullOrEmpty()) {
                    musicScanner.startAutoRescanWatcher(
                        treeUri = folderUriStr.toUri(),
                        coroutineScope = lifecycleScope
                    ) {
                        settingsDataStore.setLastScanTime(System.currentTimeMillis())
                        val scannedSongs = musicDatabase.getAllSongs()
                        if (scannedSongs.isNotEmpty() && playbackManager.currentSong.value == null) {
                            playbackManager.setPlaylistAndPlay(scannedSongs, 0, shuffle = true)
                        }
                    }
                } else {
                    musicScanner.stopAutoRescanWatcher()
                }
            }

            LaunchedEffect(
                gpsVolumeEnabled,
                gpsSensitivity,
                displaySettings.autoSpeedVolumeEnabled,
                displaySettings.autoDefaultVolume,
                displaySettings.autoMinSpeedThreshold,
                displaySettings.autoSpeedVolumeRatio,
                displaySettings.autoSpeedUnit,
                displaySettings.drivingModeEnabled,
                displaySettings.autoEnableDrivingMode
            ) {
                currentGpsSensitivity = gpsSensitivity
                val isSpeedVolumeActive = displaySettings.autoSpeedVolumeEnabled
                val shouldTrack = gpsVolumeEnabled || isSpeedVolumeActive || displaySettings.autoEnableDrivingMode || displaySettings.drivingModeEnabled
                if (shouldTrack) {
                    speedVolumeManager.updateConfig(
                        speedVolumeEnabled = isSpeedVolumeActive || gpsVolumeEnabled,
                        defaultVolumePercent = displaySettings.autoDefaultVolume,
                        minSpeedThreshold = displaySettings.autoMinSpeedThreshold,
                        speedVolumeRatio = displaySettings.autoSpeedVolumeRatio,
                        speedUnit = displaySettings.autoSpeedUnit,
                        drivingModeEnabled = displaySettings.drivingModeEnabled,
                        autoEnableDrivingMode = displaySettings.autoEnableDrivingMode,
                        onMotionDetected = {
                            lifecycleScope.launch {
                                settingsDataStore.setDrivingModeEnabled(true)
                            }
                        },
                        onDefaultVolumeChanged = { newDefaultPercent ->
                            lifecycleScope.launch {
                                settingsDataStore.setAutoDefaultVolume(newDefaultPercent)
                            }
                        }
                    )

                    val hasLocationPermission = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.ACCESS_FINE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED

                    if (hasLocationPermission) {
                        speedVolumeManager.startTracking(gpsSensitivity)
                    } else {
                        android.widget.Toast.makeText(
                            applicationContext,
                            "Location permission is required for Speed Volume tracking. Requesting permission...",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    }
                } else {
                    speedVolumeManager.stopTracking()
                }
            }

            LaunchedEffect(
                displaySettings.autoAmbientNoiseEnabled,
                displaySettings.drivingModeEnabled,
                displaySettings.autoEnableDrivingMode,
                displaySettings.autoDefaultVolume
            ) {
                val isActive = displaySettings.autoAmbientNoiseEnabled && (displaySettings.drivingModeEnabled || displaySettings.autoEnableDrivingMode)
                ambientNoiseManager.updateConfig(
                    ambientNoiseEnabled = displaySettings.autoAmbientNoiseEnabled,
                    drivingModeEnabled = displaySettings.drivingModeEnabled,
                    autoEnableDrivingMode = displaySettings.autoEnableDrivingMode,
                    defaultVolumePercent = displaySettings.autoDefaultVolume
                )
                if (isActive) {
                    val hasMicPermission = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED

                    if (hasMicPermission) {
                        ambientNoiseManager.startListening()
                    } else {
                        android.widget.Toast.makeText(
                            applicationContext,
                            "Microphone permission is required for Ambient Noise sensor. Requesting permission...",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                        recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                } else {
                    ambientNoiseManager.stopListening()
                }
            }

            LaunchedEffect(displaySettings.keepScreenOn) {
                if (displaySettings.keepScreenOn) {
                    window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            LaunchedEffect(displaySettings.immersiveMode) {
                val insetsController = androidx.core.view.WindowInsetsControllerCompat(window, window.decorView)
                if (displaySettings.immersiveMode) {
                    insetsController.hide(androidx.core.view.WindowInsetsCompat.Type.statusBars())
                    insetsController.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                } else {
                    insetsController.show(androidx.core.view.WindowInsetsCompat.Type.statusBars())
                }
            }

            val currentSong by playbackManager.currentSong.collectAsState()
            var dynamicAlbumArtTheme by remember { mutableStateOf<com.travelingtunes.app.core.model.ColorTheme?>(null) }
            var lastExtractedTheme by remember { mutableStateOf<com.travelingtunes.app.core.model.ColorTheme?>(null) }

            val configuration = LocalConfiguration.current
            val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
            val innerEdge = if (displaySettings.artDisplayLayout == com.travelingtunes.app.core.model.ArtLayoutOption.DOCKED && displaySettings.showAlbumArt) {
                if (isLandscape) {
                    when (displaySettings.artAlignmentLandscape) {
                        com.travelingtunes.app.core.model.ArtAlignmentLandscape.RIGHT -> com.travelingtunes.app.core.theme.InnerEdge.LEFT
                        com.travelingtunes.app.core.model.ArtAlignmentLandscape.TOP -> com.travelingtunes.app.core.theme.InnerEdge.BOTTOM
                        com.travelingtunes.app.core.model.ArtAlignmentLandscape.BOTTOM -> com.travelingtunes.app.core.theme.InnerEdge.TOP
                        else -> com.travelingtunes.app.core.theme.InnerEdge.RIGHT
                    }
                } else {
                    when (displaySettings.artAlignmentPortrait) {
                        com.travelingtunes.app.core.model.ArtAlignmentPortrait.BOTTOM -> com.travelingtunes.app.core.theme.InnerEdge.TOP
                        com.travelingtunes.app.core.model.ArtAlignmentPortrait.LEFT -> com.travelingtunes.app.core.theme.InnerEdge.RIGHT
                        com.travelingtunes.app.core.model.ArtAlignmentPortrait.RIGHT -> com.travelingtunes.app.core.theme.InnerEdge.LEFT
                        else -> com.travelingtunes.app.core.theme.InnerEdge.BOTTOM
                    }
                }
            } else null

            LaunchedEffect(currentSong?.id, currentSong?.artworkUri, innerEdge, displaySettings.matchArtColorPriority) {
                val song = currentSong
                if (song != null) {
                    val cacheKey = com.travelingtunes.app.core.theme.AlbumArtColorCache.makeKey(song.id, innerEdge, displaySettings.matchArtColorPriority)
                    val cached = com.travelingtunes.app.core.theme.AlbumArtColorCache.instance.get(cacheKey)
                        ?: com.travelingtunes.app.core.theme.AlbumArtColorCache.instance.getAnyForSong(song.id)
                    if (cached != null) {
                        dynamicAlbumArtTheme = cached
                    }
                    val extracted = com.travelingtunes.app.core.theme.AlbumArtColorCache.instance.getOrExtract(
                        context = applicationContext,
                        song = song,
                        innerEdge = innerEdge,
                        priority = displaySettings.matchArtColorPriority
                    )
                    lastExtractedTheme = extracted
                    dynamicAlbumArtTheme = extracted
                } else {
                    dynamicAlbumArtTheme = lastExtractedTheme
                }
            }

            val isMatchAlbumArt = displaySettings.albumArtColors && (
                themeSettings.currentThemeName.equals("Match Album Art", ignoreCase = true) ||
                themeSettings.currentThemeName.equals("Auto By Art", ignoreCase = true)
            )

            TravelingTunesTheme(
                themeSettings = themeSettings,
                dynamicAlbumArtTheme = dynamicAlbumArtTheme,
                useAlbumArtColors = isMatchAlbumArt,
                displaySettings = displaySettings
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    TravelingTunesNavHost(
                        playbackManager = playbackManager,
                        musicDatabase = musicDatabase,
                        musicScanner = musicScanner,
                        settingsDataStore = settingsDataStore,
                        displaySettings = displaySettings,
                        themeSettings = themeSettings,
                        gestureBindings = gestureBindings,
                        musicFolderUri = musicFolderUri,
                        musicFolderName = musicFolderName,
                        lastScanTime = lastScanTime,
                        firstRunPrompted = firstRunPrompted,
                        libraryStats = libraryStats,
                        isScanning = isScanning,
                        scanStatusMessage = scanStatusMessage,
                        isDownloadingArt = isDownloadingArt,
                        artDownloadStatusMessage = artDownloadStatusMessage,
                        artDownloadDownloadedCount = artDownloadDownloadedCount,
                        artDownloadFailedCount = artDownloadFailedCount,
                        artDownloadTotalCount = artDownloadTotalCount,
                        lastAuditReport = lastAuditReport,
                        autoRescanEnabled = autoRescanEnabled,
                        autoRescanStatusMessage = autoRescanStatusMessage,
                        isAutoRescanWaiting = isAutoRescanWaiting,
                        cddbOverridesCount = cddbOverridesCount,
                        isEmbeddingCddb = isEmbeddingCddb,
                        cddbEmbeddingStatus = cddbEmbeddingStatus,
                        onToggleAutoRescan = { enabled ->
                            lifecycleScope.launch {
                                settingsDataStore.setAutoRescan(enabled)
                            }
                        },
                        onPickMusicFolder = { folderPickerLauncher.launch(null) },
                        onRescanMusicFolder = {
                            musicFolderUri?.let { uriStr ->
                                lifecycleScope.launch {
                                    musicScanner.scanFolder(uriStr.toUri())
                                    settingsDataStore.setLastScanTime(System.currentTimeMillis())
                                    val scannedSongs = musicDatabase.getAllSongs()
                                    if (scannedSongs.isNotEmpty()) {
                                        playbackManager.setPlaylistAndPlay(scannedSongs, 0, shuffle = true)
                                    }
                                }
                            }
                        },
                        onDownloadMissingArt = {
                            lifecycleScope.launch {
                                musicScanner.downloadMissingArtwork()
                            }
                        },
                        onEmbedCddbOverrides = {
                            activityScope.launch {
                                musicScanner.embedCddbOverrides()
                            }
                        },
                        onDismissFirstRunPrompt = {
                            lifecycleScope.launch {
                                settingsDataStore.setFirstRunPrompted(true)
                            }
                        }
                    )
                }
            }
        }
    }

    private fun requestRequiredPermissions() {
        val permissionsToRequest = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.READ_MEDIA_AUDIO)
            }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }

        if (permissionsToRequest.isNotEmpty()) {
            permissionLauncher.launch(permissionsToRequest.toTypedArray())
        } else {
            loadInitialMusic()
        }
    }

    override fun onResume() {
        super.onResume()
        checkAndRequestFeaturePermissionsIfMissing()
    }

    private fun checkAndRequestFeaturePermissionsIfMissing() {
        lifecycleScope.launch {
            val display = settingsDataStore.displaySettingsFlow.first()
            val gpsVolume = settingsDataStore.gpsVolumeEnabledFlow.first()

            val isSpeedVolumeActive = display.autoSpeedVolumeEnabled
            val shouldTrackSpeed = gpsVolume || isSpeedVolumeActive || display.autoEnableDrivingMode || display.drivingModeEnabled
            if (shouldTrackSpeed) {
                if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                    android.widget.Toast.makeText(
                        applicationContext,
                        "Location permission was lost for Speed Volume tracking. Requesting permission...",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                }
            }

            val isAmbientNoiseActive = display.autoAmbientNoiseEnabled && (display.drivingModeEnabled || display.autoEnableDrivingMode)
            if (isAmbientNoiseActive) {
                if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    android.widget.Toast.makeText(
                        applicationContext,
                        "Microphone permission was lost for Ambient Noise sensor. Requesting permission...",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                    recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        }
    }

    private fun loadInitialMusic() {
        lifecycleScope.launch {
            if (playbackManager.currentPlaylist.value.isNotEmpty() && playbackManager.player.mediaItemCount > 0) {
                android.util.Log.i("MainActivity", "loadInitialMusic: Player already initialized with playlist. Skipping state restore.")
                return@launch
            }

            val savedState = settingsDataStore.savedPlaybackStateFlow.first()
            val dbSongs = musicDatabase.getAllSongs()
            val allSongs = dbSongs.ifEmpty { mediaStoreRepository.getAllSongs() }

            if (allSongs.isNotEmpty()) {
                if (dbSongs.isEmpty()) {
                    musicDatabase.insertOrReplaceSongs(allSongs)
                }

                if (savedState.queueIds.isNotEmpty()) {
                    val songMap = allSongs.associateBy { it.id }
                    val restoredQueue = savedState.queueIds.mapNotNull { songMap[it] }
                    val finalQueue = restoredQueue.ifEmpty { allSongs }

                    playbackManager.restorePlaybackState(
                        songs = finalQueue,
                        startIndex = savedState.activeSongIndex,
                        positionMs = savedState.positionMs,
                        shuffle = savedState.isShuffle,
                        repeat = savedState.isRepeat,
                        repeatMode = savedState.repeatMode,
                        shuffleMode = savedState.shuffleMode
                    )
                } else {
                    playbackManager.setPlaylistAndPlay(allSongs, 0, shuffle = true)
                }
            }
        }
    }

    override fun onDestroy() {
        musicScanner.stopAutoRescanWatcher()
        speedVolumeManager.stopTracking()
        ambientNoiseManager.stopListening()
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleVoiceSearchIntent(intent)
    }

    private fun handleVoiceSearchIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        if (action == "android.media.action.MEDIA_PLAY_FROM_SEARCH") {
            val query = intent.getStringExtra(android.app.SearchManager.QUERY) ?: intent.getStringExtra("query")
            val focus = intent.getStringExtra(android.provider.MediaStore.EXTRA_MEDIA_FOCUS)
            val title = intent.getStringExtra(android.provider.MediaStore.EXTRA_MEDIA_TITLE)
            val artist = intent.getStringExtra(android.provider.MediaStore.EXTRA_MEDIA_ARTIST)
            val album = intent.getStringExtra(android.provider.MediaStore.EXTRA_MEDIA_ALBUM)
            val genre = intent.getStringExtra(android.provider.MediaStore.EXTRA_MEDIA_GENRE)

            playbackManager.playFromSearchQuery(
                query = query,
                focus = focus,
                title = title,
                artist = artist,
                album = album,
                genre = genre
            )
        }
    }
}

@Composable
fun TravelingTunesNavHost(
    playbackManager: PlaybackManager,
    musicDatabase: MusicDatabase,
    musicScanner: MusicScanner,
    settingsDataStore: SettingsDataStore,
    displaySettings: com.travelingtunes.app.core.model.DisplaySettings,
    themeSettings: com.travelingtunes.app.core.model.ThemeSettings,
    gestureBindings: Map<com.travelingtunes.app.core.model.GestureTrigger, com.travelingtunes.app.core.model.GestureBinding>,
    musicFolderUri: String?,
    musicFolderName: String?,
    lastScanTime: Long,
    firstRunPrompted: Boolean,
    libraryStats: LibraryStats,
    isScanning: Boolean,
    scanStatusMessage: String?,
    isDownloadingArt: Boolean = false,
    artDownloadStatusMessage: String? = null,
    artDownloadDownloadedCount: Int = 0,
    artDownloadFailedCount: Int = 0,
    artDownloadTotalCount: Int = 0,
    lastAuditReport: com.travelingtunes.app.core.media.AlbumArtAuditReport? = null,
    autoRescanEnabled: Boolean = false,
    autoRescanStatusMessage: String? = null,
    isAutoRescanWaiting: Boolean = false,
    cddbOverridesCount: Int = 0,
    isEmbeddingCddb: Boolean = false,
    cddbEmbeddingStatus: String? = null,
    onToggleAutoRescan: (Boolean) -> Unit = {},
    onPickMusicFolder: () -> Unit,
    onRescanMusicFolder: () -> Unit,
    onDownloadMissingArt: () -> Unit = {},
    onEmbedCddbOverrides: () -> Unit = {},
    onDismissFirstRunPrompt: () -> Unit
) {
    val navController = rememberNavController()
    val coroutineScope = rememberCoroutineScope()
    val showFirstRunPrompt = musicFolderUri.isNullOrEmpty() && !firstRunPrompted

    val normalizationMode by settingsDataStore.normalizationModeFlow.collectAsState(initial = NormalizationMode.ALBUM)
    val normalizationSettings by settingsDataStore.normalizationSettingsFlow.collectAsState(initial = NormalizationSettings())
    var normalizationSummary by remember { mutableStateOf(NormalizationSummary()) }
    val isAnalyzingVolume by musicScanner.isAnalyzingVolume.collectAsState()
    val volumeAnalysisStatusMessage by musicScanner.volumeAnalysisStatusMessage.collectAsState()
    val volumeAnalysisProgressCurrent by musicScanner.volumeAnalysisProgressCurrent.collectAsState()
    val volumeAnalysisProgressTotal by musicScanner.volumeAnalysisProgressTotal.collectAsState()

    LaunchedEffect(libraryStats, normalizationSettings, volumeAnalysisProgressCurrent, isAnalyzingVolume) {
        normalizationSummary = musicDatabase.getNormalizationSummary(normalizationSettings)
    }

    NavHost(navController = navController, startDestination = "player") {
        composable("player") {
            PlayerScreen(
                playbackManager = playbackManager,
                musicDatabase = musicDatabase,
                displaySettings = displaySettings,
                gestureBindings = gestureBindings,
                musicScanner = musicScanner,
                settingsDataStore = settingsDataStore,
                themeSettings = themeSettings,
                showFirstRunPrompt = showFirstRunPrompt,
                musicFolderName = musicFolderName,
                lastScanTime = lastScanTime,
                libraryStats = libraryStats,
                scannerStatus = com.travelingtunes.app.feature.player.PlayerScannerStatus(
                    isScanning = isScanning,
                    scanStatusMessage = scanStatusMessage,
                    isDownloadingArt = isDownloadingArt,
                    artDownloadStatusMessage = artDownloadStatusMessage,
                    artDownloadDownloadedCount = artDownloadDownloadedCount,
                    artDownloadFailedCount = artDownloadFailedCount,
                    artDownloadTotalCount = artDownloadTotalCount,
                    lastAuditReport = lastAuditReport,
                    autoRescanEnabled = autoRescanEnabled,
                    autoRescanStatusMessage = autoRescanStatusMessage,
                    isAutoRescanWaiting = isAutoRescanWaiting
                ),
                navigationCallbacks = com.travelingtunes.app.feature.player.PlayerNavigationCallbacks(
                    onOpenSettings = { navController.navigate("settings") },
                    onOpenQuickStart = { navController.navigate("quickstart") },
                    onOpenGestureAssignments = { navController.navigate("gesture_assignments") },
                    onOpenDownloadedArtBrowser = { navController.navigate("downloaded_art_browser") },
                    onOpenDuplicateTrackIdentifier = { navController.navigate("duplicate_track_identifier") }
                ),
                onDismissFirstRunPrompt = onDismissFirstRunPrompt,
                onPickMusicFolder = onPickMusicFolder,
                onRescanMusicFolder = onRescanMusicFolder,
                onDownloadMissingArt = onDownloadMissingArt
            )
        }
        composable("settings") {
            SettingsScreen(
                settingsDataStore = settingsDataStore,
                displaySettings = displaySettings,
                themeSettings = themeSettings,
                musicDatabase = musicDatabase,
                musicScanner = musicScanner,
                musicFolderName = musicFolderName,
                lastScanTime = lastScanTime,
                libraryStats = libraryStats,
                isScanning = isScanning,
                scanStatusMessage = scanStatusMessage,
                isDownloadingArt = isDownloadingArt,
                artDownloadStatusMessage = artDownloadStatusMessage,
                artDownloadDownloadedCount = artDownloadDownloadedCount,
                artDownloadFailedCount = artDownloadFailedCount,
                artDownloadTotalCount = artDownloadTotalCount,
                lastAuditReport = lastAuditReport,
                autoRescanEnabled = autoRescanEnabled,
                autoRescanStatusMessage = autoRescanStatusMessage,
                isAutoRescanWaiting = isAutoRescanWaiting,
                cddbOverridesCount = cddbOverridesCount,
                isEmbeddingCddb = isEmbeddingCddb,
                cddbEmbeddingStatus = cddbEmbeddingStatus,
                normalizationMode = normalizationMode,
                normalizationSettings = normalizationSettings,
                normalizationSummary = normalizationSummary,
                isAnalyzingVolume = isAnalyzingVolume,
                volumeAnalysisStatusMessage = volumeAnalysisStatusMessage,
                volumeAnalysisProgressCurrent = volumeAnalysisProgressCurrent,
                volumeAnalysisProgressTotal = volumeAnalysisProgressTotal,
                onSelectNormalizationMode = { mode: NormalizationMode -> coroutineScope.launch { settingsDataStore.setNormalizationMode(mode) } },
                onUpdateNormalizationSettings = { settings: NormalizationSettings -> coroutineScope.launch { settingsDataStore.setNormalizationSettings(settings) } },
                onAnalyzeVolumeLevels = { forceRescan: Boolean -> coroutineScope.launch { musicScanner.analyzeLibraryVolumeLevels(forceRescan = forceRescan) } },
                onCancelAnalyzeVolumeLevels = { musicScanner.cancelVolumeAnalysis() },
                onToggleAutoRescan = onToggleAutoRescan,
                onPickMusicFolder = onPickMusicFolder,
                onRescanMusicFolder = onRescanMusicFolder,
                onDownloadMissingArt = onDownloadMissingArt,
                onCancelDownloadArt = { musicScanner.cancelDownloadArt() },
                onEmbedCddbOverrides = onEmbedCddbOverrides,
                onNavigateBack = { navController.popBackStack() },
                onOpenGestureAssignments = { navController.navigate("gesture_assignments") },
                onOpenQuickStart = { navController.navigate("quickstart") },
                onOpenDownloadedArtBrowser = { navController.navigate("downloaded_art_browser") },
                onOpenDuplicateTrackIdentifier = { navController.navigate("duplicate_track_identifier") }
            )
        }
        composable("gesture_assignments") {
            GestureAssignmentScreen(
                settingsDataStore = settingsDataStore,
                gestureBindings = gestureBindings,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable("quickstart") {
            QuickStartScreen(
                onDone = { navController.popBackStack() }
            )
        }
        composable("downloaded_art_browser") {
            DownloadedArtBrowserScreen(
                musicDatabase = musicDatabase,
                albumArtDownloader = musicScanner.albumArtDownloader,
                playbackManager = playbackManager,
                musicScanner = musicScanner,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable("duplicate_track_identifier") {
            DuplicateTrackIdentifierScreen(
                musicDatabase = musicDatabase,
                musicFolderName = musicFolderName,
                musicScanner = musicScanner,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
