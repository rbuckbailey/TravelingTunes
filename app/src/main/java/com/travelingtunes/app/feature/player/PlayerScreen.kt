package com.travelingtunes.app.feature.player

import android.content.ContentUris
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Size
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import com.travelingtunes.app.core.media.ArtCropFillHelper
import com.travelingtunes.app.core.media.Edge
import com.travelingtunes.app.core.model.ColorTheme
import com.travelingtunes.app.core.model.NormalizationMode
import com.travelingtunes.app.core.theme.TravelingTunesTheme
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs
import kotlin.math.hypot
import kotlinx.coroutines.withTimeout
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.media3.common.Player
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toAndroidRectF
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.geometry.isSpecified
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.travelingtunes.app.core.database.MusicDatabase
import androidx.core.net.toUri
import com.travelingtunes.app.core.database.LibraryStats
import com.travelingtunes.app.core.media.AlbumArtAuditReport
import com.travelingtunes.app.core.gestures.GestureEventListener
import com.travelingtunes.app.core.gestures.travelingTunesGestures
import com.travelingtunes.app.core.media.AlbumArtCache
import com.travelingtunes.app.core.media.MusicScanner
import com.travelingtunes.app.core.media.PlaybackManager
import com.travelingtunes.app.core.datastore.SettingsDataStore
import com.travelingtunes.app.core.model.ArtLayoutOption
import com.travelingtunes.app.core.model.ArtScaleOption
import com.travelingtunes.app.core.model.ConfigOption
import com.travelingtunes.app.core.model.DisplaySettings
import com.travelingtunes.app.core.model.GestureAction
import com.travelingtunes.app.core.model.GestureBinding
import com.travelingtunes.app.core.model.GestureCategory
import com.travelingtunes.app.core.model.GestureTrigger
import com.travelingtunes.app.core.model.HudTypeOption
import com.travelingtunes.app.core.model.Profile
import com.travelingtunes.app.core.model.ProfileHierarchyHelper
import com.travelingtunes.app.core.model.ProfileSelectionMode
import com.travelingtunes.app.core.model.RepeatMode
import com.travelingtunes.app.core.model.ScrubHudTypeOption
import com.travelingtunes.app.core.model.ShuffleMode
import com.travelingtunes.app.core.model.Song
import com.travelingtunes.app.core.model.TextAlignmentOption
import com.travelingtunes.app.core.model.ThemeSettings
import com.travelingtunes.app.core.model.TitleRowType
import com.travelingtunes.app.core.model.TitleVerticalAlignment
import com.travelingtunes.app.core.theme.BalancedTitleText
import com.travelingtunes.app.core.theme.MondrianBackground
import com.travelingtunes.app.core.theme.MondrianMaskedLayout
import com.travelingtunes.app.core.model.SlideDirection
import com.travelingtunes.app.core.model.getSlideDirection
import com.travelingtunes.app.core.model.getReverseTrigger
import com.travelingtunes.app.core.ui.SlidingOverlay
import com.travelingtunes.app.core.media.TrackSharingHelper
import com.travelingtunes.app.feature.queue.QueueBottomSheet
import com.travelingtunes.app.feature.settings.DownloadedArtBrowserScreen
import com.travelingtunes.app.feature.settings.DuplicateTrackIdentifierScreen
import com.travelingtunes.app.feature.settings.GestureAssignmentScreen
import com.travelingtunes.app.feature.settings.SettingsScreen
import com.travelingtunes.app.feature.songpicker.PickerCategory
import com.travelingtunes.app.feature.songpicker.SongPickerBottomSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private fun resolveGestureBinding(
    trigger: GestureTrigger,
    gestureBindings: Map<GestureTrigger, GestureBinding>
): GestureBinding {
    return gestureBindings[trigger] ?: GestureBinding(
        trigger = trigger,
        action = GestureAction.fromKey(trigger.defaultActionKey),
        isContinuous = trigger.isContinuousDefault
    )
}

fun keyCodeToKeyboardTrigger(keyCode: Int, isShiftPressed: Boolean = false, unicodeChar: Int = 0): GestureTrigger? {
    if (unicodeChar == '?'.code) return GestureTrigger.KEY_QUESTION
    return when (keyCode) {
        android.view.KeyEvent.KEYCODE_SPACE -> GestureTrigger.KEY_SPACE
        android.view.KeyEvent.KEYCODE_F -> GestureTrigger.KEY_F
        android.view.KeyEvent.KEYCODE_DPAD_LEFT -> GestureTrigger.KEY_LEFT
        android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> GestureTrigger.KEY_RIGHT
        android.view.KeyEvent.KEYCODE_DPAD_UP -> GestureTrigger.KEY_UP
        android.view.KeyEvent.KEYCODE_DPAD_DOWN -> GestureTrigger.KEY_DOWN
        android.view.KeyEvent.KEYCODE_ESCAPE -> GestureTrigger.KEY_ESC
        android.view.KeyEvent.KEYCODE_TAB -> GestureTrigger.KEY_TAB
        android.view.KeyEvent.KEYCODE_Q -> GestureTrigger.KEY_Q
        android.view.KeyEvent.KEYCODE_SLASH -> GestureTrigger.KEY_QUESTION
        android.view.KeyEvent.KEYCODE_F1 -> GestureTrigger.KEY_F1
        android.view.KeyEvent.KEYCODE_F2 -> GestureTrigger.KEY_F2
        android.view.KeyEvent.KEYCODE_F3 -> GestureTrigger.KEY_F3
        android.view.KeyEvent.KEYCODE_F4 -> GestureTrigger.KEY_F4
        android.view.KeyEvent.KEYCODE_F5 -> GestureTrigger.KEY_F5
        android.view.KeyEvent.KEYCODE_F6 -> GestureTrigger.KEY_F6
        android.view.KeyEvent.KEYCODE_F7 -> GestureTrigger.KEY_F7
        android.view.KeyEvent.KEYCODE_F8 -> GestureTrigger.KEY_F8
        android.view.KeyEvent.KEYCODE_F9 -> GestureTrigger.KEY_F9
        android.view.KeyEvent.KEYCODE_F10 -> GestureTrigger.KEY_F10
        android.view.KeyEvent.KEYCODE_F11 -> GestureTrigger.KEY_F11
        android.view.KeyEvent.KEYCODE_F12 -> GestureTrigger.KEY_F12
        android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
        android.view.KeyEvent.KEYCODE_MEDIA_PLAY,
        android.view.KeyEvent.KEYCODE_MEDIA_PAUSE -> GestureTrigger.KEY_MEDIA_PLAY_PAUSE
        android.view.KeyEvent.KEYCODE_MEDIA_NEXT -> GestureTrigger.KEY_MEDIA_NEXT
        android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS -> GestureTrigger.KEY_MEDIA_PREVIOUS
        android.view.KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> GestureTrigger.KEY_MEDIA_FAST_FORWARD
        android.view.KeyEvent.KEYCODE_MEDIA_REWIND -> GestureTrigger.KEY_MEDIA_REWIND
        android.view.KeyEvent.KEYCODE_MEDIA_STOP -> GestureTrigger.KEY_MEDIA_STOP
        else -> null
    }
}

data class PlayerScannerStatus(
    val isScanning: Boolean = false,
    val scanStatusMessage: String? = null,
    val isDownloadingArt: Boolean = false,
    val artDownloadStatusMessage: String? = null,
    val artDownloadDownloadedCount: Int = 0,
    val artDownloadFailedCount: Int = 0,
    val artDownloadTotalCount: Int = 0,
    val lastAuditReport: AlbumArtAuditReport? = null,
    val autoRescanEnabled: Boolean = false,
    val autoRescanStatusMessage: String? = null,
    val isAutoRescanWaiting: Boolean = false
)

data class PlayerNavigationCallbacks(
    val onOpenSettings: () -> Unit = {},
    val onOpenQuickStart: () -> Unit = {},
    val onOpenGestureAssignments: () -> Unit = {},
    val onOpenDownloadedArtBrowser: () -> Unit = {},
    val onOpenDuplicateTrackIdentifier: () -> Unit = {}
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlayerScreen(
    playbackManager: PlaybackManager,
    musicDatabase: MusicDatabase,
    displaySettings: DisplaySettings = DisplaySettings(),
    gestureBindings: Map<GestureTrigger, GestureBinding> = emptyMap(),
    musicScanner: MusicScanner? = null,
    settingsDataStore: SettingsDataStore? = null,
    themeSettings: ThemeSettings = ThemeSettings(),
    showFirstRunPrompt: Boolean = false,
    musicFolderName: String? = null,
    lastScanTime: Long = 0L,
    libraryStats: LibraryStats = LibraryStats(),
    scannerStatus: PlayerScannerStatus = PlayerScannerStatus(),
    navigationCallbacks: PlayerNavigationCallbacks = PlayerNavigationCallbacks(),
    onToggleAutoRescan: (Boolean) -> Unit = {},
    onDismissFirstRunPrompt: () -> Unit = {},
    onPickMusicFolder: () -> Unit = {},
    onRescanMusicFolder: () -> Unit = {},
    onDownloadMissingArt: () -> Unit = {}
) {
    val isScanning = scannerStatus.isScanning
    val scanStatusMessage = scannerStatus.scanStatusMessage
    val isDownloadingArt = scannerStatus.isDownloadingArt
    val artDownloadStatusMessage = scannerStatus.artDownloadStatusMessage
    val artDownloadDownloadedCount = scannerStatus.artDownloadDownloadedCount
    val artDownloadFailedCount = scannerStatus.artDownloadFailedCount
    val artDownloadTotalCount = scannerStatus.artDownloadTotalCount
    val lastAuditReport = scannerStatus.lastAuditReport
    val autoRescanEnabled = scannerStatus.autoRescanEnabled
    val autoRescanStatusMessage = scannerStatus.autoRescanStatusMessage
    val isAutoRescanWaiting = scannerStatus.isAutoRescanWaiting

    val onOpenSettings = navigationCallbacks.onOpenSettings
    val onOpenQuickStart = navigationCallbacks.onOpenQuickStart
    val onOpenGestureAssignments = navigationCallbacks.onOpenGestureAssignments
    val onOpenDownloadedArtBrowser = navigationCallbacks.onOpenDownloadedArtBrowser
    val onOpenDuplicateTrackIdentifier = navigationCallbacks.onOpenDuplicateTrackIdentifier

    val context = LocalContext.current
    val effectiveSettingsDataStore = settingsDataStore ?: remember(context) { SettingsDataStore(context) }

    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }

    val window = (context as? android.app.Activity)?.window
    if (window != null) {
        androidx.compose.runtime.DisposableEffect(displaySettings.immersiveMode) {
            val insetsController = androidx.core.view.WindowInsetsControllerCompat(window, window.decorView)
            if (displaySettings.immersiveMode) {
                insetsController.hide(androidx.core.view.WindowInsetsCompat.Type.statusBars())
                insetsController.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                insetsController.show(androidx.core.view.WindowInsetsCompat.Type.statusBars())
            }
            onDispose { }
        }
    }

    val currentSong by playbackManager.currentSong.collectAsState()
    val currentPlaylist by playbackManager.currentPlaylist.collectAsState()
    val actionHudText by playbackManager.actionHudText.collectAsState()

    val currentPositionState = playbackManager.currentPositionMs.collectAsState()
    val durationState = playbackManager.durationMs.collectAsState()
    val currentVolumeRatioState = playbackManager.currentVolumeRatio.collectAsState()

    val currentPositionMsProvider = remember { { currentPositionState.value } }
    val durationMsProvider = remember { { durationState.value } }
    val currentVolumeRatioProvider = remember { { currentVolumeRatioState.value } }

    val isPlaying by playbackManager.isPlaying.collectAsState()
    val repeatMode by playbackManager.repeatMode.collectAsState()
    val shuffleMode by playbackManager.shuffleMode.collectAsState()
    val lastTransitionReason by playbackManager.lastMediaItemTransitionReason.collectAsState()

    var showSongPicker by remember { mutableStateOf(false) }
    var songPickerSlideDirection by remember { mutableStateOf(SlideDirection.BOTTOM) }
    var pickerOpeningTrigger by remember { mutableStateOf<GestureTrigger?>(null) }
    var pickerInitialCategory by remember { mutableStateOf<PickerCategory?>(null) }
    var pickerInitialArtist by remember { mutableStateOf<String?>(null) }
    var pickerInitialAlbum by remember { mutableStateOf<String?>(null) }

    var showQueue by remember { mutableStateOf(false) }
    var queueSlideDirection by remember { mutableStateOf(SlideDirection.BOTTOM) }
    var queueOpeningTrigger by remember { mutableStateOf<GestureTrigger?>(null) }

    var showMenu by remember { mutableStateOf(false) }
    var menuSlideDirection by remember { mutableStateOf(SlideDirection.BOTTOM) }
    var menuOpeningTrigger by remember { mutableStateOf<GestureTrigger?>(null) }

    var showDownloadedArtBrowser by remember { mutableStateOf(false) }
    var showGestureAssignments by remember { mutableStateOf(false) }
    var showDuplicateTrackIdentifier by remember { mutableStateOf(false) }
    var showProfilePicker by remember { mutableStateOf(false) }

    var showRadialMenu by remember { mutableStateOf(false) }
    var activeRadialTrigger by remember { mutableStateOf<GestureTrigger?>(null) }
    var activeRadialTouchOffset by remember { mutableStateOf(Offset.Unspecified) }
    var activeRadialDragOffset by remember { mutableStateOf<Offset?>(null) }
    var activeRadialSelectedAction by remember { mutableStateOf<GestureAction?>(null) }
    var activeRadialSelectedIndex by remember { mutableStateOf<Int?>(null) }

    val isAnyOverlayOpen = showSongPicker || showQueue || showMenu || showDownloadedArtBrowser || showGestureAssignments || showDuplicateTrackIdentifier || showProfilePicker || showRadialMenu

    val allRadialConfigsFlow = remember(effectiveSettingsDataStore) {
        effectiveSettingsDataStore.getAllRadialMenuConfigsFlow()
    }
    val allRadialConfigsMap by allRadialConfigsFlow.collectAsState(initial = emptyMap())

    var activeRadialConfigActions by remember { mutableStateOf<List<GestureAction>>(SettingsDataStore.DEFAULT_RADIAL_ACTIONS) }
    var activeRadialConfigOptionKeys by remember { mutableStateOf<List<String?>>(emptyList()) }
    var activeRadialConfigStyle by remember { mutableStateOf<com.travelingtunes.app.core.model.RadialMenuStyle>(com.travelingtunes.app.core.model.RadialMenuStyle.FAN) }

    var activeRadialCustomActions by remember { mutableStateOf<List<GestureAction>?>(null) }
    var activeRadialCustomOptionKeys by remember { mutableStateOf<List<String?>>(emptyList()) }

    val openRepeatRadial: (GestureTrigger?, Offset) -> Unit = { trigger, offset ->
        activeRadialTrigger = trigger ?: GestureTrigger.TAP_1_1
        activeRadialTouchOffset = offset
        activeRadialDragOffset = offset
        activeRadialSelectedAction = null
        activeRadialCustomActions = listOf(
            GestureAction.OTHER_OPTION,
            GestureAction.OTHER_OPTION,
            GestureAction.OTHER_OPTION,
            GestureAction.OTHER_OPTION,
            GestureAction.OTHER_OPTION,
            GestureAction.OTHER_OPTION
        )
        activeRadialCustomOptionKeys = listOf(
            "ACTION_REPEAT_OFF",
            "ACTION_REPEAT_SONG",
            "ACTION_REPEAT_ALBUM",
            "ACTION_REPEAT_ARTIST",
            "ACTION_REPEAT_GENRE",
            "ACTION_REPEAT_FOLDER"
        )
        showRadialMenu = true
    }

    val openShuffleRadial: (GestureTrigger?, Offset) -> Unit = { trigger, offset ->
        activeRadialTrigger = trigger ?: GestureTrigger.TAP_1_1
        activeRadialTouchOffset = offset
        activeRadialDragOffset = offset
        activeRadialSelectedAction = null
        activeRadialCustomActions = listOf(
            GestureAction.OTHER_OPTION,
            GestureAction.OTHER_OPTION,
            GestureAction.OTHER_OPTION
        )
        activeRadialCustomOptionKeys = listOf(
            "ACTION_SHUFFLE_OFF",
            "ACTION_SHUFFLE_SONGS",
            "ACTION_SHUFFLE_ALBUMS"
        )
        showRadialMenu = true
    }

    var showRepeatOptionsDialog by remember { mutableStateOf(false) }
    var showShuffleOptionsDialog by remember { mutableStateOf(false) }
    var showShareTunesDialog by remember { mutableStateOf(false) }
    var showEditTagsChoiceDialog by remember { mutableStateOf(false) }
    var showAlbumCrossfeedDialog by remember { mutableStateOf(false) }
    var activeTagEditorTracks by remember { mutableStateOf<List<Song>?>(null) }

    val activeIsScanning by musicScanner?.isScanning?.collectAsState()
        ?: remember(isScanning) { mutableStateOf(isScanning) }
    val activeScanStatusMessage by musicScanner?.statusMessage?.collectAsState()
        ?: remember(scanStatusMessage) { mutableStateOf(scanStatusMessage) }

    val activeIsDownloadingArt by musicScanner?.isDownloadingArt?.collectAsState()
        ?: remember(isDownloadingArt) { mutableStateOf(isDownloadingArt) }
    val activeArtDownloadStatusMessage by musicScanner?.artDownloadStatusMessage?.collectAsState()
        ?: remember(artDownloadStatusMessage) { mutableStateOf(artDownloadStatusMessage) }
    val activeArtDownloadDownloadedCount by musicScanner?.artDownloadDownloadedCount?.collectAsState()
        ?: remember(artDownloadDownloadedCount) { mutableStateOf(artDownloadDownloadedCount) }
    val activeArtDownloadFailedCount by musicScanner?.artDownloadFailedCount?.collectAsState()
        ?: remember(artDownloadFailedCount) { mutableStateOf(artDownloadFailedCount) }
    val activeArtDownloadTotalCount by musicScanner?.artDownloadTotalCount?.collectAsState()
        ?: remember(artDownloadTotalCount) { mutableStateOf(artDownloadTotalCount) }
    val activeLastAuditReport by musicScanner?.lastAuditReport?.collectAsState()
        ?: remember(lastAuditReport) { mutableStateOf(lastAuditReport) }

    val activeMusicFolderName by effectiveSettingsDataStore.musicFolderNameFlow.collectAsState(initial = musicFolderName)
    val activeLastScanTime by effectiveSettingsDataStore.lastScanTimeFlow.collectAsState(initial = lastScanTime)
    val activeMusicFolderUri by effectiveSettingsDataStore.musicFolderUriFlow.collectAsState(initial = null)

    val activeAutoRescanEnabled by effectiveSettingsDataStore.autoRescanFlow.collectAsState(initial = autoRescanEnabled)
    val activeIsAutoRescanWaiting by (musicScanner?.isAutoRescanWaiting ?: kotlinx.coroutines.flow.MutableStateFlow(isAutoRescanWaiting)).collectAsState()
    val activeAutoRescanStatusMessage by (musicScanner?.autoRescanStatusMessage ?: kotlinx.coroutines.flow.MutableStateFlow(autoRescanStatusMessage)).collectAsState()

    var activeLibraryStats by remember { mutableStateOf(libraryStats) }
    LaunchedEffect(activeLastScanTime, activeIsScanning, currentPlaylist) {
        activeLibraryStats = musicDatabase.getLibraryStats()
    }

    fun openSongPicker(
        direction: SlideDirection = SlideDirection.BOTTOM,
        trigger: GestureTrigger? = null,
        initialCategory: PickerCategory? = null,
        initialArtist: String? = null,
        initialAlbum: String? = null
    ) {
        songPickerSlideDirection = direction
        pickerOpeningTrigger = trigger
        pickerInitialCategory = initialCategory
        pickerInitialArtist = initialArtist
        pickerInitialAlbum = initialAlbum
        showSongPicker = true
    }

    fun openQueue(direction: SlideDirection = SlideDirection.BOTTOM, trigger: GestureTrigger? = null) {
        queueSlideDirection = direction
        queueOpeningTrigger = trigger
        showQueue = true
    }

    fun openMenu(direction: SlideDirection = SlideDirection.BOTTOM, trigger: GestureTrigger? = null) {
        menuSlideDirection = direction
        menuOpeningTrigger = trigger
        showMenu = true
    }

    val pageCount = currentPlaylist.size.coerceAtLeast(1)
    val songIndex = currentPlaylist.indexOfFirst { it.id == currentSong?.id }.coerceAtLeast(0)

    val pagerState = rememberPagerState(initialPage = songIndex) { pageCount }

    // Reset queue position immediately when a new playlist is set so the first track renders instantly
    val lastPlaylistRef = remember { mutableStateOf(currentPlaylist) }
    if (lastPlaylistRef.value !== currentPlaylist) {
        lastPlaylistRef.value = currentPlaylist
        pagerState.requestScrollToPage(songIndex)
    }
    val coroutineScope = rememberCoroutineScope()

    val effectiveOnRescanMusicFolder: () -> Unit = remember(onRescanMusicFolder, activeMusicFolderUri, musicScanner, settingsDataStore, playbackManager, musicDatabase) {
        {
            if (!activeMusicFolderUri.isNullOrEmpty() && musicScanner != null && settingsDataStore != null) {
                coroutineScope.launch {
                    musicScanner.scanFolder(activeMusicFolderUri!!.toUri())
                    settingsDataStore.setLastScanTime(System.currentTimeMillis())
                    val scannedSongs = musicDatabase.getAllSongs()
                    if (scannedSongs.isNotEmpty()) {
                        playbackManager.setPlaylistAndPlay(scannedSongs, 0, shuffle = true)
                    }
                }
            } else {
                onRescanMusicFolder()
            }
            Unit
        }
    }

    val effectiveOnDownloadMissingArt: () -> Unit = remember(onDownloadMissingArt, musicScanner) {
        {
            if (musicScanner != null) {
                coroutineScope.launch {
                    musicScanner.downloadMissingArtwork()
                }
            } else {
                onDownloadMissingArt()
            }
            Unit
        }
    }

    var isProgrammaticScroll by remember { mutableStateOf(false) }
    var isUserSwiping by remember { mutableStateOf(false) }

    // Track user drag / swipe state on pager to distinguish user swipes from playlist updates
    LaunchedEffect(pagerState.isScrollInProgress, isProgrammaticScroll) {
        if (pagerState.isScrollInProgress && !isProgrammaticScroll) {
            isUserSwiping = true
        }
    }

    // Sync pagerState -> PlaybackManager only when user swipes pager to a settled page
    LaunchedEffect(pagerState, isAnyOverlayOpen, songIndex, pageCount) {
        androidx.compose.runtime.snapshotFlow {
            Triple(pagerState.settledPage, pagerState.isScrollInProgress, isAnyOverlayOpen)
        }.collect { (settledPage, isScrolling, overlayOpen) ->
            if (!isScrolling && isUserSwiping && !isProgrammaticScroll && !overlayOpen && currentPlaylist.isNotEmpty() && settledPage in currentPlaylist.indices) {
                isUserSwiping = false
                val selectedSong = currentPlaylist[settledPage]
                if (selectedSong.id != currentSong?.id) {
                    playbackManager.playSongAtIndex(settledPage, keepPlayState = true)
                }
            }
            if (!isScrolling && !isUserSwiping && !isProgrammaticScroll && pagerState.currentPageOffsetFraction != 0.0f) {
                val targetPage = if (songIndex in 0 until pageCount) songIndex else pagerState.currentPage
                pagerState.requestScrollToPage(targetPage)
            }
        }
    }

    // Sync PlaybackManager -> pagerState when song or playlist changes programmatically
    LaunchedEffect(currentSong?.id, currentPlaylist, songIndex, lastTransitionReason, isAnyOverlayOpen) {
        if (songIndex in 0 until pageCount) {
            val isCurrentPageMatchingSong = pagerState.currentPage in currentPlaylist.indices &&
                    currentPlaylist[pagerState.currentPage].id == currentSong?.id
            val isSettledPageMatchingSong = pagerState.settledPage in currentPlaylist.indices &&
                    currentPlaylist[pagerState.settledPage].id == currentSong?.id

            if (!isCurrentPageMatchingSong && !isSettledPageMatchingSong) {
                isProgrammaticScroll = true
                try {
                    val isNextTrackAuto = (lastTransitionReason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                            lastTransitionReason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT ||
                            songIndex == pagerState.currentPage + 1) && !isAnyOverlayOpen
                    if (isNextTrackAuto) {
                        pagerState.animateScrollToPage(
                            page = songIndex,
                            animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing)
                        )
                    } else {
                        pagerState.scrollToPage(songIndex)
                    }
                } finally {
                    delay(50L)
                    isProgrammaticScroll = false
                }
            }
        }
    }

    // Pre-cache surrounding album art and color themes for next/previous tracks in background after UI startup
    LaunchedEffect(songIndex, pagerState.currentPage, currentPlaylist) {
        delay(2500L) // Defer background tracks pre-caching until after UI becomes interactive
        val activeIndex = if (pagerState.currentPage in currentPlaylist.indices) pagerState.currentPage else songIndex
        AlbumArtCache.instance.preCacheSurroundingSongs(context, currentPlaylist, activeIndex, radius = 2)
    }

    // Auto-clear action HUD text after 2 seconds
    LaunchedEffect(actionHudText) {
        if (actionHudText != null) {
            delay(2000L)
            playbackManager.clearHudAction()
        }
    }

    val isMondrian = themeSettings.currentThemeName.equals("Mondrian", ignoreCase = true)
    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val isCrampedSplitScreen = rememberIsCrampedSplitScreen()
    val isDockedScreen = displaySettings.artDisplayLayout == ArtLayoutOption.DOCKED &&
            displaySettings.showAlbumArt &&
            !isMondrian &&
            !(displaySettings.adaptiveDockedArt && isCrampedSplitScreen)
    val isSeparateTouchZones = isDockedScreen && displaySettings.separateTouchZones

    val artFractionX = if (isLandscape) {
        if (screenWidthPx > 0f) (screenHeightPx / screenWidthPx).coerceIn(0.2f, 0.45f) else 0.45f
    } else {
        0.45f
    }
    val artFractionY = if (!isLandscape) {
        if (screenHeightPx > 0f) (screenWidthPx / screenHeightPx).coerceIn(0.2f, 0.45f) else 0.45f
    } else {
        0.45f
    }

    val artRegionBoundsNormalized = if (isDockedScreen) {
        if (isLandscape) {
            when (displaySettings.artAlignmentLandscape) {
                com.travelingtunes.app.core.model.ArtAlignmentLandscape.RIGHT -> Rect(1f - artFractionX, 0f, 1f, 1f)
                com.travelingtunes.app.core.model.ArtAlignmentLandscape.TOP -> Rect(0f, 0f, 1f, artFractionY)
                com.travelingtunes.app.core.model.ArtAlignmentLandscape.BOTTOM -> Rect(0f, 1f - artFractionY, 1f, 1f)
                else -> Rect(0f, 0f, artFractionX, 1f)
            }
        } else {
            when (displaySettings.artAlignmentPortrait) {
                com.travelingtunes.app.core.model.ArtAlignmentPortrait.BOTTOM -> Rect(0f, 1f - artFractionY, 1f, 1f)
                com.travelingtunes.app.core.model.ArtAlignmentPortrait.LEFT -> Rect(0f, 0f, artFractionX, 1f)
                com.travelingtunes.app.core.model.ArtAlignmentPortrait.RIGHT -> Rect(1f - artFractionX, 0f, 1f, 1f)
                else -> Rect(0f, 0f, 1f, artFractionY)
            }
        }
    } else {
        Rect(0f, 0f, 1f, 1f)
    }

    var activeContinuousAction by remember { mutableStateOf<GestureAction?>(null) }
    var pageDragOffsetX by remember { mutableStateOf(0f) }
    var pageDragOffsetY by remember { mutableStateOf(0f) }
    var activePageAction by remember { mutableStateOf<GestureAction?>(null) }
    var activePageTrigger by remember { mutableStateOf<GestureTrigger?>(null) }
    var activePageOtherKey by remember { mutableStateOf<String?>(null) }
    var dragStartTimeMs by remember { mutableStateOf(0L) }

    // Resets incomplete swipe/drag gestures and re-centers pager card on ON_RESUME when returning from background
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, songIndex, pageCount) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isUserSwiping = false
                isProgrammaticScroll = false
                pageDragOffsetX = 0f
                pageDragOffsetY = 0f
                activePageAction = null
                activePageTrigger = null
                activePageOtherKey = null
                activeContinuousAction = null
                if (songIndex in 0 until pageCount) {
                    pagerState.requestScrollToPage(songIndex)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val isForegroundBusy = pagerState.isScrollInProgress ||
            activePageAction != null ||
            showRadialMenu ||
            activeContinuousAction != null ||
            pageDragOffsetX != 0f ||
            pageDragOffsetY != 0f ||
            showSongPicker ||
            showQueue ||
            showMenu

    LaunchedEffect(isForegroundBusy) {
        com.travelingtunes.app.core.media.BackgroundTaskGate.notifyForegroundBusy(isForegroundBusy)
    }

    val gestureListener = object : GestureEventListener {
        override fun onGestureTriggered(trigger: GestureTrigger, isLongPress: Boolean, touchOffset: Offset): Boolean {
            var binding = resolveGestureBinding(trigger, gestureBindings)

            val touchRegion = if (isSeparateTouchZones && touchOffset != Offset.Unspecified && screenWidthPx > 0f && screenHeightPx > 0f) {
                val normX = touchOffset.x / screenWidthPx
                val normY = touchOffset.y / screenHeightPx
                if (artRegionBoundsNormalized.contains(Offset(normX, normY))) {
                    com.travelingtunes.app.core.model.TouchRegionTarget.ART
                } else {
                    com.travelingtunes.app.core.model.TouchRegionTarget.TITLE
                }
            } else {
                com.travelingtunes.app.core.model.TouchRegionTarget.BOTH
            }

            val (resolvedAction, resolvedOtherKey) = when (touchRegion) {
                com.travelingtunes.app.core.model.TouchRegionTarget.ART -> {
                    if (binding.artAction != GestureAction.UNASSIGNED) {
                        binding.artAction to binding.artOtherOptionKey
                    } else if (binding.action != GestureAction.UNASSIGNED) {
                        binding.action to binding.otherOptionKey
                    } else {
                        GestureAction.UNASSIGNED to null
                    }
                }
                com.travelingtunes.app.core.model.TouchRegionTarget.TITLE -> {
                    if (binding.titleAction != GestureAction.UNASSIGNED) {
                        binding.titleAction to binding.titleOtherOptionKey
                    } else if (binding.action != GestureAction.UNASSIGNED) {
                        binding.action to binding.otherOptionKey
                    } else {
                        GestureAction.UNASSIGNED to null
                    }
                }
                com.travelingtunes.app.core.model.TouchRegionTarget.BOTH -> {
                    binding.action to binding.otherOptionKey
                }
            }

            var action = resolvedAction
            activeContinuousAction = action

            if (isAnyOverlayOpen) {
                val activeSlideDirection = when {
                    showSongPicker -> songPickerSlideDirection
                    showQueue -> queueSlideDirection
                    else -> menuSlideDirection
                }
                val activeOpeningTrigger = when {
                    showSongPicker -> pickerOpeningTrigger
                    showQueue -> queueOpeningTrigger
                    else -> menuOpeningTrigger
                }
                val activeAction = when {
                    showSongPicker -> GestureAction.SONG_PICKER
                    showQueue -> GestureAction.SHOW_QUEUE
                    else -> GestureAction.MENU
                }

                val isReverseAction = isReverseActionForOpenOverlay(
                    trigger = trigger,
                    action = action,
                    activeOpeningTrigger = activeOpeningTrigger,
                    activeSlideDirection = activeSlideDirection,
                    activeAction = activeAction
                )

                if (isReverseAction) {
                    if (showSongPicker) showSongPicker = false
                    if (showQueue) showQueue = false
                    if (showMenu) showMenu = false
                    if (showDownloadedArtBrowser) showDownloadedArtBrowser = false
                    if (showGestureAssignments) showGestureAssignments = false
                    if (showDuplicateTrackIdentifier) showDuplicateTrackIdentifier = false
                    if (showRadialMenu) showRadialMenu = false
                    return true
                } else {
                    return false
                }
            }

            // When a touch region is unassigned, pass the tap through to the standard tap action
            if (action == GestureAction.UNASSIGNED && trigger.category == GestureCategory.SCREEN_REGION) {
                val fallbackTrigger = GestureTrigger.TAP_1_1
                binding = resolveGestureBinding(fallbackTrigger, gestureBindings)
                action = binding.action
            }

            if (action == GestureAction.UNASSIGNED) return true

            if (action == GestureAction.RADIAL_MENU) {
                val config = allRadialConfigsMap[trigger.key]
                activeRadialTrigger = trigger
                activeRadialTouchOffset = touchOffset
                activeRadialDragOffset = touchOffset
                activeRadialSelectedAction = null
                activeRadialCustomActions = null
                activeRadialCustomOptionKeys = emptyList()
                activeRadialConfigActions = config?.actions ?: SettingsDataStore.DEFAULT_RADIAL_ACTIONS
                activeRadialConfigOptionKeys = config?.optionKeys ?: emptyList()
                activeRadialConfigStyle = config?.style ?: com.travelingtunes.app.core.model.RadialMenuStyle.FAN
                showRadialMenu = true
                return true
            }

            val isCurrentSongDownloadedArt = musicScanner?.albumArtDownloader?.isDownloadedArtwork(currentSong) == true
            if (action == GestureAction.DELETE_DOWNLOADED_ART && !isCurrentSongDownloadedArt) {
                return true
            }

            val slideDir = trigger.getSlideDirection()

            if (isLongPress || trigger.category == GestureCategory.LONG_PRESS) {
                val useRadialForOptions = displaySettings.longPressRadialMenus
                if (action == GestureAction.TOGGLE_REPEAT) {
                    if (useRadialForOptions) {
                        openRepeatRadial(trigger, touchOffset)
                    } else {
                        showRepeatOptionsDialog = true
                    }
                } else if (action == GestureAction.TOGGLE_SHUFFLE) {
                    if (useRadialForOptions) {
                        openShuffleRadial(trigger, touchOffset)
                    } else {
                        showShuffleOptionsDialog = true
                    }
                } else if (action == GestureAction.MENU) {
                    openMenu(slideDir, trigger)
                } else if (action == GestureAction.SHOW_QUICK_START) {
                    onOpenQuickStart()
                } else if (action == GestureAction.SONG_PICKER) {
                    openSongPicker(slideDir, trigger)
                } else if (action == GestureAction.SELECT_ALBUM_VIEW) {
                    openSongPicker(slideDir, trigger, PickerCategory.ALBUMS, currentSong?.artist, currentSong?.album)
                } else if (action == GestureAction.SELECT_ARTIST_VIEW) {
                    openSongPicker(slideDir, trigger, PickerCategory.ARTISTS, currentSong?.artist, null)
                } else if (action == GestureAction.SHOW_QUEUE) {
                    openQueue(slideDir, trigger)
                }
                return true
            }

            val isPageSlideAction = action in listOf(
                GestureAction.NEXT,
                GestureAction.PREVIOUS,
                GestureAction.RESTART_PREVIOUS,
                GestureAction.NEXT_ALBUM,
                GestureAction.PREVIOUS_ALBUM,
                GestureAction.PLAY_CURRENT_ARTIST,
                GestureAction.PLAY_CURRENT_ALBUM
            )

            if (isPageSlideAction && trigger.category != GestureCategory.LONG_PRESS && trigger.category != GestureCategory.SCREEN_REGION) {
                activePageAction = action
                activePageTrigger = trigger
                activePageOtherKey = resolvedOtherKey
                dragStartTimeMs = System.currentTimeMillis()
                pageDragOffsetX = 0f
                pageDragOffsetY = 0f
                return true
            }

            when (action) {
                GestureAction.NEXT -> {
                    playbackManager.next()
                }
                GestureAction.PREVIOUS, GestureAction.RESTART_PREVIOUS -> {
                    playbackManager.previous()
                }
                else -> {
                    handleGestureAction(
                        action = action,
                        trigger = trigger,
                        playbackManager = playbackManager,
                        musicScanner = musicScanner,
                        musicDatabase = musicDatabase,
                        coroutineScope = coroutineScope,
                        context = context,
                        onEditTags = { tracks -> activeTagEditorTracks = tracks },
                        onOpenSongPicker = { dir -> openSongPicker(dir, trigger) },
                        onOpenSongPickerWithFilter = { dir, cat, art, alb -> openSongPicker(dir, trigger, cat, art, alb) },
                        onOpenQueue = { dir -> openQueue(dir, trigger) },
                        onOpenSettings = { dir -> openMenu(dir, trigger) },
                        onOpenQuickStart = onOpenQuickStart,
                        onOpenProfilePicker = { showProfilePicker = true },
                        onOpenShareTunes = { showShareTunesDialog = true },
                        onOpenEditTagsChoice = { showEditTagsChoiceDialog = true },
                        onOpenAlbumCrossfeed = { showAlbumCrossfeedDialog = true },
                        onOpenDownloadedArtBrowser = { showDownloadedArtBrowser = true; onOpenDownloadedArtBrowser() },
                        settingsDataStore = effectiveSettingsDataStore,
                        gestureBindings = gestureBindings,
                        overrideOtherOptionKey = resolvedOtherKey,
                        pagerState = pagerState,
                        pageCount = pageCount
                    )
                }
            }
            return true
        }

        override fun onGesturePointerMove(touchOffset: Offset) {
            if (showRadialMenu) {
                activeRadialDragOffset = touchOffset
            }
        }

        override fun onGesturePointerUp(touchOffset: Offset) {
            if (showRadialMenu) {
                val effectiveActions = activeRadialCustomActions ?: activeRadialConfigActions
                val effectiveOptionKeys = if (activeRadialCustomActions != null) activeRadialCustomOptionKeys else activeRadialConfigOptionKeys
                val effectiveStyle = if (activeRadialCustomActions != null) com.travelingtunes.app.core.model.RadialMenuStyle.FAN else activeRadialConfigStyle

                val selectedItem = calculateRadialSelection(
                    centerOffset = activeRadialTouchOffset,
                    touchOffset = touchOffset,
                    actions = effectiveActions,
                    otherOptionKeys = effectiveOptionKeys,
                    menuStyle = effectiveStyle,
                    screenWidthPx = screenWidthPx,
                    screenHeightPx = screenHeightPx,
                    densityDp = density.density
                )

                showRadialMenu = false

                if (selectedItem != null) {
                    val trig = activeRadialTrigger ?: GestureTrigger.TAP_1_1
                    handleGestureAction(
                        action = selectedItem.action,
                        trigger = trig,
                        playbackManager = playbackManager,
                        musicScanner = musicScanner,
                        musicDatabase = musicDatabase,
                        coroutineScope = coroutineScope,
                        context = context,
                        onEditTags = { tracks -> activeTagEditorTracks = tracks },
                        onOpenSongPicker = { dir -> openSongPicker(dir, trig) },
                        onOpenQueue = { dir -> openQueue(dir, trig) },
                        onOpenSettings = { dir -> openMenu(dir, trig) },
                        onOpenQuickStart = onOpenQuickStart,
                        onOpenProfilePicker = { showProfilePicker = true },
                        onOpenShareTunes = { showShareTunesDialog = true },
                        onOpenEditTagsChoice = { showEditTagsChoiceDialog = true },
                        onOpenAlbumCrossfeed = { showAlbumCrossfeedDialog = true },
                        onOpenDownloadedArtBrowser = { showDownloadedArtBrowser = true; onOpenDownloadedArtBrowser() },
                        settingsDataStore = effectiveSettingsDataStore,
                        gestureBindings = gestureBindings,
                        radialSlotIndex = selectedItem.originalIndex,
                        overrideOtherOptionKey = selectedItem.optionKey
                    )
                }
                activeRadialCustomActions = null
                activeRadialCustomOptionKeys = emptyList()
            }
        }

        override fun onContinuousGesture(
            trigger: GestureTrigger,
            delta: Float,
            deltaX: Float,
            deltaY: Float,
            totalDx: Float,
            totalDy: Float
        ) {
            if (isAnyOverlayOpen) return

            if (activePageAction != null) {
                val isHorizontalGesture = when (activePageTrigger) {
                    GestureTrigger.SWIPE_1_LEFT, GestureTrigger.SWIPE_1_RIGHT,
                    GestureTrigger.SWIPE_2_LEFT, GestureTrigger.SWIPE_2_RIGHT,
                    GestureTrigger.SWIPE_3_LEFT, GestureTrigger.SWIPE_3_RIGHT -> true
                    GestureTrigger.SWIPE_1_UP, GestureTrigger.SWIPE_1_DOWN,
                    GestureTrigger.SWIPE_2_UP, GestureTrigger.SWIPE_2_DOWN,
                    GestureTrigger.SWIPE_3_UP, GestureTrigger.SWIPE_3_DOWN -> false
                    else -> kotlin.math.abs(totalDx) >= kotlin.math.abs(totalDy)
                }

                if (isHorizontalGesture) {
                    pageDragOffsetX = totalDx
                    pageDragOffsetY = 0f
                } else {
                    pageDragOffsetX = 0f
                    pageDragOffsetY = totalDy
                }
                return
            }

            val binding = resolveGestureBinding(trigger, gestureBindings)
            val action = activeContinuousAction
                ?: binding.artAction.takeIf { it != GestureAction.UNASSIGNED }
                ?: binding.titleAction.takeIf { it != GestureAction.UNASSIGNED }
                ?: binding.action

            val msPerPixel = ((playbackManager.durationMs.value.coerceAtLeast(30000L)).toFloat() / screenWidthPx.coerceAtLeast(1f) * 0.5f).coerceIn(20f, 250f)

            when (action) {
                GestureAction.VOLUME_UP, GestureAction.VOLUME_DOWN -> {
                    playbackManager.adjustVolumeByDelta(deltaY, screenHeightPx)
                }
                GestureAction.FAST_FORWARD, GestureAction.REWIND -> {
                    val deltaMs = (deltaX * msPerPixel).toLong()
                    playbackManager.seekByDeltaContinuous(deltaMs)
                }
                else -> {
                    // Actions not explicitly bound to Volume or Seek should not trigger continuous Volume or Seeking
                }
            }
        }

        override fun onGestureEnd(totalDx: Float, totalDy: Float, fingers: Int) {
            playbackManager.commitContinuousSeek()
            activeContinuousAction = null

            val currentSlideAction = activePageAction
            val currentSlideTrigger = activePageTrigger
            val currentOtherKey = activePageOtherKey

            if (currentSlideAction != null && currentSlideTrigger != null) {
                val durationMs = (System.currentTimeMillis() - dragStartTimeMs).coerceAtLeast(1L)
                val isHorizontal = kotlin.math.abs(totalDx) >= kotlin.math.abs(totalDy)
                val netDisplacement = if (isHorizontal) totalDx else totalDy
                val screenSizePx = if (isHorizontal) screenWidthPx else screenHeightPx
                val commitThresholdPx = screenSizePx * 0.12f

                val isCommitted = when (currentSlideTrigger) {
                    GestureTrigger.SWIPE_1_LEFT, GestureTrigger.SWIPE_2_LEFT, GestureTrigger.SWIPE_3_LEFT -> totalDx < -commitThresholdPx
                    GestureTrigger.SWIPE_1_RIGHT, GestureTrigger.SWIPE_2_RIGHT, GestureTrigger.SWIPE_3_RIGHT -> totalDx > commitThresholdPx
                    GestureTrigger.SWIPE_1_UP, GestureTrigger.SWIPE_2_UP, GestureTrigger.SWIPE_3_UP -> totalDy < -commitThresholdPx
                    GestureTrigger.SWIPE_1_DOWN, GestureTrigger.SWIPE_2_DOWN, GestureTrigger.SWIPE_3_DOWN -> totalDy > commitThresholdPx
                    else -> kotlin.math.abs(netDisplacement) > commitThresholdPx
                }

                if (isCommitted) {
                    val speedPxPerMs = (kotlin.math.abs(netDisplacement) / durationMs.toFloat()).coerceIn(0.6f, 3.5f)
                    val remainingPx = screenSizePx - kotlin.math.abs(netDisplacement)
                    val slideOutDurationMs = (remainingPx / speedPxPerMs).toLong().coerceIn(120L, 400L)

                    val exitTargetX = if (isHorizontal) (if (totalDx < 0) -screenSizePx else screenSizePx) else 0f
                    val exitTargetY = if (!isHorizontal) (if (totalDy < 0) -screenSizePx else screenSizePx) else 0f

                    coroutineScope.launch {
                        val animX = androidx.compose.animation.core.Animatable(pageDragOffsetX)
                        val animY = androidx.compose.animation.core.Animatable(pageDragOffsetY)
                        launch { animX.animateTo(exitTargetX, androidx.compose.animation.core.tween(slideOutDurationMs.toInt(), easing = androidx.compose.animation.core.LinearOutSlowInEasing)) { pageDragOffsetX = value } }
                        launch { animY.animateTo(exitTargetY, androidx.compose.animation.core.tween(slideOutDurationMs.toInt(), easing = androidx.compose.animation.core.LinearOutSlowInEasing)) { pageDragOffsetY = value } }.join()

                        handleGestureAction(
                            action = currentSlideAction,
                            trigger = currentSlideTrigger,
                            playbackManager = playbackManager,
                            musicScanner = musicScanner,
                            musicDatabase = musicDatabase,
                            coroutineScope = coroutineScope,
                            context = context,
                            onEditTags = { tracks -> activeTagEditorTracks = tracks },
                            onOpenSongPicker = { dir -> openSongPicker(dir, currentSlideTrigger) },
                            onOpenSongPickerWithFilter = { dir, cat, art, alb -> openSongPicker(dir, currentSlideTrigger, cat, art, alb) },
                            onOpenQueue = { dir -> openQueue(dir, currentSlideTrigger) },
                            onOpenSettings = { dir -> openMenu(dir, currentSlideTrigger) },
                            onOpenQuickStart = onOpenQuickStart,
                            onOpenProfilePicker = { showProfilePicker = true },
                            onOpenShareTunes = { showShareTunesDialog = true },
                            onOpenEditTagsChoice = { showEditTagsChoiceDialog = true },
                            onOpenAlbumCrossfeed = { showAlbumCrossfeedDialog = true },
                            onOpenDownloadedArtBrowser = { showDownloadedArtBrowser = true; onOpenDownloadedArtBrowser() },
                            settingsDataStore = effectiveSettingsDataStore,
                            gestureBindings = gestureBindings,
                            overrideOtherOptionKey = currentOtherKey,
                            pagerState = pagerState,
                            pageCount = pageCount
                        )

                        val newSong = playbackManager.currentSong.value
                        val newPlaylist = playbackManager.currentPlaylist.value
                        if (newSong != null && newPlaylist.isNotEmpty()) {
                            val newIdx = newPlaylist.indexOfFirst { it.id == newSong.id }
                            if (newIdx in 0 until pageCount) {
                                isProgrammaticScroll = true
                                try {
                                    pagerState.scrollToPage(newIdx)
                                } catch (_: Exception) {}
                                finally {
                                    isProgrammaticScroll = false
                                }
                            }
                        }

                        pageDragOffsetX = 0f
                        pageDragOffsetY = 0f
                        activePageAction = null
                        activePageTrigger = null
                        activePageOtherKey = null
                    }
                } else {
                    coroutineScope.launch {
                        val animX = androidx.compose.animation.core.Animatable(pageDragOffsetX)
                        val animY = androidx.compose.animation.core.Animatable(pageDragOffsetY)
                        launch { animX.animateTo(0f, androidx.compose.animation.core.tween(220, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { pageDragOffsetX = value } }
                        launch { animY.animateTo(0f, androidx.compose.animation.core.tween(220, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { pageDragOffsetY = value } }.join()

                        pageDragOffsetX = 0f
                        pageDragOffsetY = 0f
                        activePageAction = null
                        activePageTrigger = null
                        activePageOtherKey = null
                    }
                }
            }

            if (!isAnyOverlayOpen) {
                playbackManager.persistCurrentPlaybackState()
            }
        }
    }

    var frozenAdjacentSong by remember { mutableStateOf<Song?>(null) }
    val contextForArt = LocalContext.current

    val innerEdgeForCache = remember(displaySettings.artDisplayLayout, displaySettings.artAlignmentLandscape, displaySettings.artAlignmentPortrait, contextForArt) {
        if (displaySettings.artDisplayLayout == ArtLayoutOption.DOCKED) {
            val configuration = contextForArt.resources.configuration
            val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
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
    }

    LaunchedEffect(currentSong?.id, currentPlaylist, pagerState.currentPage, displaySettings.matchArtColorPriority, displaySettings.albumArtColors, innerEdgeForCache) {
        if (displaySettings.albumArtColors && currentSong != null) {
            delay(3000L) // Defer adjacent theme pre-caching until after UI startup
            val candidateSongs = listOfNotNull(
                playbackManager.getNextSong(),
                playbackManager.getPreviousSong()
            )
            com.travelingtunes.app.core.theme.AlbumArtColorCache.instance.preCacheSongs(
                context = contextForArt,
                songs = candidateSongs,
                innerEdge = innerEdgeForCache,
                priority = displaySettings.matchArtColorPriority
            )
        }
    }

    LaunchedEffect(activePageAction, currentSong) {
        if (activePageAction != null) {
            val resolved = when (activePageAction) {
                GestureAction.NEXT -> playbackManager.getNextSong() ?: currentPlaylist.getOrNull(songIndex + 1)
                GestureAction.PREVIOUS, GestureAction.RESTART_PREVIOUS -> playbackManager.getPreviousSong() ?: currentPlaylist.getOrNull(songIndex - 1)
                GestureAction.NEXT_ALBUM -> playbackManager.getNextAlbumFirstTrack()
                GestureAction.PREVIOUS_ALBUM -> playbackManager.getPreviousAlbumFirstTrack()
                GestureAction.PLAY_CURRENT_ARTIST -> playbackManager.getArtistFirstTrack()
                GestureAction.PLAY_CURRENT_ALBUM -> playbackManager.getAlbumFirstTrack()
                else -> null
            }
            if (resolved != null) {
                frozenAdjacentSong = resolved
                val cached = AlbumArtCache.instance.get(resolved.id)
                if (cached == null) {
                    withContext(Dispatchers.IO) {
                        loadSongArtwork(contextForArt, resolved)?.let {
                            AlbumArtCache.instance.put(resolved.id, it.asImageBitmap())
                        }
                    }
                }
                com.travelingtunes.app.core.theme.AlbumArtColorCache.instance.getOrExtract(
                    context = contextForArt,
                    song = resolved,
                    innerEdge = innerEdgeForCache,
                    priority = displaySettings.matchArtColorPriority
                )
            }
        } else if (pageDragOffsetX == 0f && pageDragOffsetY == 0f) {
            frozenAdjacentSong = null
        }
    }

    val keyboardFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        keyboardFocusRequester.requestFocus()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(keyboardFocusRequester)
            .focusable()
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    val nativeEvent = keyEvent.nativeKeyEvent
                    val isMediaKey = nativeEvent.keyCode in listOf(
                        android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                        android.view.KeyEvent.KEYCODE_MEDIA_PLAY,
                        android.view.KeyEvent.KEYCODE_MEDIA_PAUSE,
                        android.view.KeyEvent.KEYCODE_MEDIA_NEXT,
                        android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS,
                        android.view.KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
                        android.view.KeyEvent.KEYCODE_MEDIA_REWIND,
                        android.view.KeyEvent.KEYCODE_MEDIA_STOP
                    )
                    val trigger = keyCodeToKeyboardTrigger(
                        keyCode = nativeEvent.keyCode,
                        isShiftPressed = keyEvent.isShiftPressed,
                        unicodeChar = nativeEvent.getUnicodeChar(nativeEvent.metaState)
                    )
                    if (trigger != null) {
                        val binding = resolveGestureBinding(trigger, gestureBindings)
                        val action = binding.action
                        if (action != GestureAction.UNASSIGNED) {
                            handleGestureAction(
                                action = action,
                                trigger = trigger,
                                playbackManager = playbackManager,
                                musicScanner = musicScanner,
                                musicDatabase = musicDatabase,
                                coroutineScope = coroutineScope,
                                context = context,
                                onEditTags = { tracks -> activeTagEditorTracks = tracks },
                                onOpenSongPicker = { dir -> openSongPicker(dir, trigger) },
                                onOpenSongPickerWithFilter = { dir, cat, art, alb -> openSongPicker(dir, trigger, cat, art, alb) },
                                onOpenQueue = { dir -> openQueue(dir, trigger) },
                                onOpenSettings = { dir -> openMenu(dir, trigger) },
                                onOpenQuickStart = onOpenQuickStart,
                                onOpenProfilePicker = { showProfilePicker = true },
                                onOpenShareTunes = { showShareTunesDialog = true },
                                onOpenEditTagsChoice = { showEditTagsChoiceDialog = true },
                                onOpenAlbumCrossfeed = { showAlbumCrossfeedDialog = true },
                                onOpenDownloadedArtBrowser = { showDownloadedArtBrowser = true; onOpenDownloadedArtBrowser() },
                                settingsDataStore = effectiveSettingsDataStore,
                                gestureBindings = gestureBindings,
                                pagerState = pagerState,
                                pageCount = pageCount
                            )
                            return@onKeyEvent !isMediaKey
                        }
                    }
                }
                false
            }
    ) {
        if (isMondrian) {
            MondrianBackground(
                song = currentSong,
                showAlbumArt = displaySettings.showAlbumArt,
                currentPositionMsProvider = currentPositionMsProvider,
                durationMsProvider = durationMsProvider,
                volumeRatioProvider = currentVolumeRatioProvider,
                modifier = Modifier.fillMaxSize()
            )
        }

        // 1. Sliding Page Transition (Album Art + Song Titles & Labels)
        HorizontalPager(
            state = pagerState,
            key = { page -> "${currentPlaylist.getOrNull(page)?.id ?: "null"}_$page" },
            beyondViewportPageCount = 2,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = pageDragOffsetX
                    translationY = pageDragOffsetY
                }
        ) { page ->
            val pageSong = currentPlaylist.getOrNull(page) ?: currentSong

            val activeTopTriggers = GestureTrigger.getActiveTopTriggers(displaySettings.numEdgeRegions)
            val activeBottomTriggers = GestureTrigger.getActiveBottomTriggers(displaySettings.numEdgeRegions)

            val isPageSongDownloadedArt = musicScanner?.albumArtDownloader?.isDownloadedArtwork(pageSong) == true
            val hasTopButtons = activeTopTriggers.any { trigger ->
                val binding = resolveGestureBinding(trigger, gestureBindings)
                val act = binding.action
                val titleAct = binding.titleAction
                val artAct = binding.artAction
                (act != GestureAction.UNASSIGNED && !(act == GestureAction.DELETE_DOWNLOADED_ART && !isPageSongDownloadedArt)) ||
                (titleAct != GestureAction.UNASSIGNED && !(titleAct == GestureAction.DELETE_DOWNLOADED_ART && !isPageSongDownloadedArt)) ||
                (artAct != GestureAction.UNASSIGNED && !(artAct == GestureAction.DELETE_DOWNLOADED_ART && !isPageSongDownloadedArt))
            }
            val hasBottomButtons = activeBottomTriggers.any { trigger ->
                val binding = resolveGestureBinding(trigger, gestureBindings)
                val act = binding.action
                val titleAct = binding.titleAction
                val artAct = binding.artAction
                (act != GestureAction.UNASSIGNED && !(act == GestureAction.DELETE_DOWNLOADED_ART && !isPageSongDownloadedArt)) ||
                (titleAct != GestureAction.UNASSIGNED && !(titleAct == GestureAction.DELETE_DOWNLOADED_ART && !isPageSongDownloadedArt)) ||
                (artAct != GestureAction.UNASSIGNED && !(artAct == GestureAction.DELETE_DOWNLOADED_ART && !isPageSongDownloadedArt))
            }

            PlayerPageContent(
                pageSong = pageSong,
                displaySettings = displaySettings,
                themeSettings = themeSettings,
                currentPositionMsProvider = currentPositionMsProvider,
                durationMsProvider = durationMsProvider,
                volumeRatioProvider = currentVolumeRatioProvider,
                hasTopButtons = hasTopButtons,
                hasBottomButtons = hasBottomButtons,
                gestureBindings = gestureBindings,
                playbackManager = playbackManager,
                musicScanner = musicScanner,
                musicDatabase = musicDatabase,
                repeatMode = repeatMode,
                shuffleMode = shuffleMode,
                isPlaying = isPlaying,
                onOpenSongPicker = { dir -> openSongPicker(dir) },
                onOpenQueue = { dir -> openQueue(dir) },
                onOpenSettings = { dir -> openMenu(dir) },
                onOpenQuickStart = onOpenQuickStart,
                onShowRepeatOptions = { showRepeatOptionsDialog = true },
                onShowShuffleOptions = { showShuffleOptionsDialog = true },
                onShowRepeatRadial = { offset -> openRepeatRadial(null, offset) },
                onShowShuffleRadial = { offset -> openShuffleRadial(null, offset) },
                onOpenProfilePicker = { showProfilePicker = true },
                onOpenShareTunes = { showShareTunesDialog = true },
                onOpenEditTagsChoice = { showEditTagsChoiceDialog = true },
                onOpenAlbumCrossfeed = { showAlbumCrossfeedDialog = true },
                onOpenDownloadedArtBrowser = { showDownloadedArtBrowser = true; onOpenDownloadedArtBrowser() },
                onOpenRadialMenu = { trig: GestureTrigger, offset: Offset ->
                    val config = allRadialConfigsMap[trig.key]
                    activeRadialTrigger = trig
                    activeRadialTouchOffset = offset
                    activeRadialDragOffset = offset
                    activeRadialSelectedAction = null
                    activeRadialCustomActions = null
                    activeRadialCustomOptionKeys = emptyList()
                    activeRadialConfigActions = config?.actions ?: SettingsDataStore.DEFAULT_RADIAL_ACTIONS
                    activeRadialConfigOptionKeys = config?.optionKeys ?: emptyList()
                    activeRadialConfigStyle = config?.style ?: com.travelingtunes.app.core.model.RadialMenuStyle.FAN
                    showRadialMenu = true
                },
                settingsDataStore = effectiveSettingsDataStore
            )
        }

        // 1b. Pre-rendered Adjacent Page locked to current page edge during drag
        val adjacentSong = frozenAdjacentSong
        val isDraggingByGesture = activePageAction != null || pageDragOffsetX != 0f || pageDragOffsetY != 0f

        if (adjacentSong != null && isDraggingByGesture) {
            val activeTopTriggersAdj = GestureTrigger.getActiveTopTriggers(displaySettings.numEdgeRegions)
            val activeBottomTriggersAdj = GestureTrigger.getActiveBottomTriggers(displaySettings.numEdgeRegions)
            val isAdjDownloadedArt = musicScanner?.albumArtDownloader?.isDownloadedArtwork(adjacentSong) == true
            val hasTopBtns = activeTopTriggersAdj.any { trigger ->
                val binding = resolveGestureBinding(trigger, gestureBindings)
                val act = binding.action
                val titleAct = binding.titleAction
                val artAct = binding.artAction
                (act != GestureAction.UNASSIGNED && !(act == GestureAction.DELETE_DOWNLOADED_ART && !isAdjDownloadedArt)) ||
                (titleAct != GestureAction.UNASSIGNED && !(titleAct == GestureAction.DELETE_DOWNLOADED_ART && !isAdjDownloadedArt)) ||
                (artAct != GestureAction.UNASSIGNED && !(artAct == GestureAction.DELETE_DOWNLOADED_ART && !isAdjDownloadedArt))
            }
            val hasBottomBtns = activeBottomTriggersAdj.any { trigger ->
                val binding = resolveGestureBinding(trigger, gestureBindings)
                val act = binding.action
                val titleAct = binding.titleAction
                val artAct = binding.artAction
                (act != GestureAction.UNASSIGNED && !(act == GestureAction.DELETE_DOWNLOADED_ART && !isAdjDownloadedArt)) ||
                (titleAct != GestureAction.UNASSIGNED && !(titleAct == GestureAction.DELETE_DOWNLOADED_ART && !isAdjDownloadedArt)) ||
                (artAct != GestureAction.UNASSIGNED && !(artAct == GestureAction.DELETE_DOWNLOADED_ART && !isAdjDownloadedArt))
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val dx = pageDragOffsetX
                        val dy = pageDragOffsetY
                        val isHoriz = kotlin.math.abs(dx) > kotlin.math.abs(dy)
                        translationX = if (isHoriz) (dx + if (dx < 0) screenWidthPx else -screenWidthPx) else 0f
                        translationY = if (!isHoriz) (dy + if (dy < 0) screenHeightPx else -screenHeightPx) else 0f
                    }
            ) {
                PlayerPageContent(
                    pageSong = adjacentSong,
                    displaySettings = displaySettings,
                    themeSettings = themeSettings,
                    currentPositionMsProvider = currentPositionMsProvider,
                    durationMsProvider = durationMsProvider,
                    volumeRatioProvider = currentVolumeRatioProvider,
                    hasTopButtons = hasTopBtns,
                    hasBottomButtons = hasBottomBtns,
                    gestureBindings = gestureBindings,
                    playbackManager = playbackManager,
                    musicScanner = musicScanner,
                    musicDatabase = musicDatabase,
                    repeatMode = repeatMode,
                    shuffleMode = shuffleMode,
                    isPlaying = isPlaying,
                    onOpenSongPicker = {},
                    onOpenQueue = {},
                    onOpenSettings = {},
                    onOpenQuickStart = {},
                    onShowRepeatOptions = {},
                    onShowShuffleOptions = {}
                )
            }
        }

        // 2. Gesture Detector Configuration
        val configuration = LocalConfiguration.current
        val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val isCrampedSplitScreenGesture = rememberIsCrampedSplitScreen()
        val isDockedScreen = displaySettings.artDisplayLayout == ArtLayoutOption.DOCKED &&
                displaySettings.showAlbumArt &&
                !isMondrian &&
                !(displaySettings.adaptiveDockedArt && isCrampedSplitScreenGesture)

        val screenWidth = configuration.screenWidthDp.toFloat()
        val screenHeight = configuration.screenHeightDp.toFloat()
        val artFractionX = if (isLandscape) {
            if (screenWidth > 0f) (screenHeight / screenWidth).coerceIn(0.2f, 0.45f) else 0.45f
        } else {
            0.45f
        }
        val artFractionY = if (!isLandscape) {
            if (screenHeight > 0f) (screenWidth / screenHeight).coerceIn(0.2f, 0.45f) else 0.45f
        } else {
            0.45f
        }

        val regionBounds = if (isDockedScreen) {
            if (isLandscape) {
                when (displaySettings.artAlignmentLandscape) {
                    com.travelingtunes.app.core.model.ArtAlignmentLandscape.RIGHT -> Rect(0f, 0f, 1f - artFractionX, 1f)
                    com.travelingtunes.app.core.model.ArtAlignmentLandscape.TOP -> Rect(0f, artFractionY, 1f, 1f)
                    com.travelingtunes.app.core.model.ArtAlignmentLandscape.BOTTOM -> Rect(0f, 0f, 1f, 1f - artFractionY)
                    else -> Rect(artFractionX, 0f, 1f, 1f)
                }
            } else {
                when (displaySettings.artAlignmentPortrait) {
                    com.travelingtunes.app.core.model.ArtAlignmentPortrait.BOTTOM -> Rect(0f, 0f, 1f, 1f - artFractionY)
                    com.travelingtunes.app.core.model.ArtAlignmentPortrait.LEFT -> Rect(artFractionX, 0f, 1f, 1f)
                    com.travelingtunes.app.core.model.ArtAlignmentPortrait.RIGHT -> Rect(0f, 0f, 1f - artFractionX, 1f)
                    else -> Rect(0f, artFractionY, 1f, 1f)
                }
            }
        } else {
            Rect(0f, 0f, 1f, 1f)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .travelingTunesGestures(
                    listener = gestureListener,
                    gestureBindings = gestureBindings,
                    numEdgeRegions = displaySettings.numEdgeRegions,
                    regionBounds = regionBounds,
                    numArtEdgeRegions = displaySettings.numArtEdgeRegions,
                    artRegionBounds = artRegionBoundsNormalized,
                    isSeparateTouchZones = isSeparateTouchZones,
                    isOverlayOpen = false,
                    multiTouchWindowMs = displaySettings.multiTouchWindowMs.toLong(),
                    touchSlopDp = displaySettings.touchSlopDp,
                    longPressThresholdMs = displaySettings.longPressThresholdMs,
                    doubleTapTimeoutMs = displaySettings.doubleTapTimeoutMs
                )
        )

        val hudBoundsModifier = if (isDockedScreen) {
            val offsetX = (screenWidth * regionBounds.left).dp
            val offsetY = (screenHeight * regionBounds.top).dp
            val widthDp = (screenWidth * regionBounds.width).dp
            val heightDp = (screenHeight * regionBounds.height).dp
            Modifier
                .offset(x = offsetX, y = offsetY)
                .size(width = widthDp, height = heightDp)
        } else {
            Modifier.fillMaxSize()
        }

        Box(modifier = hudBoundsModifier) {
            // 3. Geometric Volume HUD Overlay (Bar / Line / Edge)
            VolumeHudOverlay(
                volumeRatioProvider = currentVolumeRatioProvider,
                displaySettings = displaySettings,
                themeSettings = themeSettings,
                modifier = Modifier.align(Alignment.BottomStart)
            )

            // 4. Geometric Progress / Playback Bar Overlay (Edge Bar / Line)
            ProgressHudOverlay(
                currentPositionMsProvider = currentPositionMsProvider,
                durationMsProvider = durationMsProvider,
                displaySettings = displaySettings,
                themeSettings = themeSettings,
                modifier = Modifier.align(Alignment.BottomStart)
            )
        }

        // 5. Screen Region Icons Overlay (only if not docked)
        if (!isDockedScreen) {
            MondrianMaskedLayout(
                song = currentSong,
                themeSettings = themeSettings,
                currentPositionMsProvider = currentPositionMsProvider,
                durationMsProvider = durationMsProvider,
                volumeRatioProvider = currentVolumeRatioProvider,
                modifier = Modifier.fillMaxSize()
            ) {
                ScreenRegionIconsOverlay(
                    gestureBindings = gestureBindings,
                    playbackManager = playbackManager,
                    musicScanner = musicScanner,
                    musicDatabase = musicDatabase,
                    repeatMode = repeatMode,
                    shuffleMode = shuffleMode,
                    isPlaying = isPlaying,
                    onOpenSongPicker = { dir -> openSongPicker(dir) },
                    onOpenQueue = { dir -> openQueue(dir) },
                    onOpenSettings = { dir -> openMenu(dir) },
                    onOpenQuickStart = onOpenQuickStart,
                    onShowRepeatOptions = { showRepeatOptionsDialog = true },
                    onShowShuffleOptions = { showShuffleOptionsDialog = true },
                    onShowRepeatRadial = { offset -> openRepeatRadial(null, offset) },
                    onShowShuffleRadial = { offset -> openShuffleRadial(null, offset) },
                    onOpenProfilePicker = { showProfilePicker = true },
                    onOpenShareTunes = { showShareTunesDialog = true },
                    onOpenEditTagsChoice = { showEditTagsChoiceDialog = true },
                    onOpenAlbumCrossfeed = { showAlbumCrossfeedDialog = true },
                    onOpenDownloadedArtBrowser = { showDownloadedArtBrowser = true; onOpenDownloadedArtBrowser() },
                    numEdgeRegions = displaySettings.numEdgeRegions,
                    displaySettings = displaySettings,
                    settingsDataStore = effectiveSettingsDataStore
                )
            }
        }

        // 7. Song Picker Sheet
        SongPickerBottomSheet(
            visible = showSongPicker,
            slideDirection = songPickerSlideDirection,
            openingTrigger = pickerOpeningTrigger,
            initialCategory = pickerInitialCategory,
            initialArtist = pickerInitialArtist,
            initialAlbum = pickerInitialAlbum,
            musicDatabase = musicDatabase,
            playbackManager = playbackManager,
            musicScanner = musicScanner,
            settingsDataStore = effectiveSettingsDataStore,
            onDismiss = { showSongPicker = false }
        )

        // 8. Queue Sheet
        QueueBottomSheet(
            visible = showQueue,
            slideDirection = queueSlideDirection,
            openingTrigger = queueOpeningTrigger,
            playbackManager = playbackManager,
            onOpenSongPicker = { dir -> openSongPicker(dir) },
            onDismiss = { showQueue = false }
        )

        val cddbOverridesCount by androidx.compose.runtime.produceState(initialValue = 0, key1 = activeLastScanTime) {
            value = musicScanner?.getCddbOverridesCount() ?: 0
        }
        val isEmbeddingCddb by (musicScanner?.isEmbeddingCddb ?: kotlinx.coroutines.flow.MutableStateFlow(false)).collectAsState()
        val cddbEmbeddingStatus by (musicScanner?.cddbStatusMessage ?: kotlinx.coroutines.flow.MutableStateFlow(null)).collectAsState()

        val normalizationMode by effectiveSettingsDataStore.normalizationModeFlow.collectAsState(initial = com.travelingtunes.app.core.model.NormalizationMode.ALBUM)
        val isAnalyzingVolume by (musicScanner?.isAnalyzingVolume ?: kotlinx.coroutines.flow.MutableStateFlow(false)).collectAsState()
        val volumeAnalysisStatusMessage by (musicScanner?.volumeAnalysisStatusMessage ?: kotlinx.coroutines.flow.MutableStateFlow(null)).collectAsState()

        // 9. Menu / Settings Overlay
        SlidingOverlay(
            visible = showMenu,
            slideDirection = menuSlideDirection,
            openingTrigger = menuOpeningTrigger,
            onDismiss = { showMenu = false }
        ) {
            SettingsScreen(
                settingsDataStore = effectiveSettingsDataStore,
                displaySettings = displaySettings,
                themeSettings = themeSettings,
                musicDatabase = musicDatabase,
                musicFolderName = activeMusicFolderName,
                lastScanTime = activeLastScanTime,
                libraryStats = activeLibraryStats,
                isScanning = activeIsScanning,
                scanStatusMessage = activeScanStatusMessage,
                isDownloadingArt = activeIsDownloadingArt,
                artDownloadStatusMessage = activeArtDownloadStatusMessage,
                artDownloadDownloadedCount = activeArtDownloadDownloadedCount,
                artDownloadFailedCount = activeArtDownloadFailedCount,
                artDownloadTotalCount = activeArtDownloadTotalCount,
                lastAuditReport = activeLastAuditReport,
                autoRescanEnabled = activeAutoRescanEnabled,
                autoRescanStatusMessage = activeAutoRescanStatusMessage,
                isAutoRescanWaiting = activeIsAutoRescanWaiting,
                cddbOverridesCount = cddbOverridesCount,
                isEmbeddingCddb = isEmbeddingCddb,
                cddbEmbeddingStatus = cddbEmbeddingStatus,
                normalizationMode = normalizationMode,
                isAnalyzingVolume = isAnalyzingVolume,
                volumeAnalysisStatusMessage = volumeAnalysisStatusMessage,
                onSelectNormalizationMode = { mode: NormalizationMode ->
                    coroutineScope.launch {
                        effectiveSettingsDataStore.setNormalizationMode(mode)
                    }
                },
                onAnalyzeVolumeLevels = { force: Boolean ->
                    coroutineScope.launch {
                        musicScanner?.analyzeLibraryVolumeLevels(forceRescan = force)
                    }
                },
                onCancelAnalyzeVolumeLevels = {
                    musicScanner?.cancelVolumeAnalysis()
                },
                onToggleAutoRescan = { enabled: Boolean ->
                    coroutineScope.launch {
                        effectiveSettingsDataStore.setAutoRescan(enabled)
                    }
                    onToggleAutoRescan(enabled)
                },
                onPickMusicFolder = onPickMusicFolder,
                onRescanMusicFolder = effectiveOnRescanMusicFolder,
                onDownloadMissingArt = effectiveOnDownloadMissingArt,
                onCancelDownloadArt = { musicScanner?.cancelDownloadArt() },
                onEmbedCddbOverrides = { coroutineScope.launch { musicScanner?.embedCddbOverrides() } },
                onNavigateBack = { showMenu = false },
                onOpenGestureAssignments = {
                    showGestureAssignments = true
                    onOpenGestureAssignments()
                },
                onOpenQuickStart = onOpenQuickStart,
                onOpenDownloadedArtBrowser = {
                    showDownloadedArtBrowser = true
                    onOpenDownloadedArtBrowser()
                },
                onOpenDuplicateTrackIdentifier = {
                    showDuplicateTrackIdentifier = true
                    onOpenDuplicateTrackIdentifier()
                }
            )
        }

        // 10. Downloaded Art Browser Overlay
        SlidingOverlay(
            visible = showDownloadedArtBrowser,
            slideDirection = menuSlideDirection,
            openingTrigger = menuOpeningTrigger,
            onDismiss = { showDownloadedArtBrowser = false }
        ) {
            DownloadedArtBrowserScreen(
                musicDatabase = musicDatabase,
                albumArtDownloader = musicScanner?.albumArtDownloader ?: com.travelingtunes.app.core.media.AlbumArtDownloader(context, musicDatabase),
                playbackManager = playbackManager,
                onNavigateBack = { showDownloadedArtBrowser = false }
            )
        }

        // 11. Gesture Assignments Overlay
        SlidingOverlay(
            visible = showGestureAssignments,
            slideDirection = menuSlideDirection,
            openingTrigger = menuOpeningTrigger,
            onDismiss = { showGestureAssignments = false }
        ) {
            GestureAssignmentScreen(
                settingsDataStore = settingsDataStore ?: SettingsDataStore(context),
                gestureBindings = gestureBindings,
                onNavigateBack = { showGestureAssignments = false }
            )
        }

        // Select Profile Dialog
        if (showProfilePicker) {
            val profiles by effectiveSettingsDataStore.profilesFlow.collectAsState(initial = listOf(Profile.DEFAULT, Profile.TRAVELING, Profile.DRIVING, Profile.TRANSIT, Profile.DOCKED, Profile.UNDOCKED))
            val activeStack by effectiveSettingsDataStore.activeProfileStackFlow.collectAsState(initial = listOf(Profile.DEFAULT))
            val currentStackIds = activeStack.map { it.id }

            AlertDialog(
                onDismissRequest = { showProfilePicker = false },
                title = { Text("Select Active Profiles") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Select active profiles. Same-tier profiles are mutually exclusive, while profiles from different branches (e.g. Art + Travel) can be selected together.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        profiles.forEach { profile ->
                            val isChecked = currentStackIds.contains(profile.id)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val newStack = ProfileHierarchyHelper.computeUpdatedStack(
                                            profile.id,
                                            currentStackIds,
                                            profiles
                                        )
                                        coroutineScope.launch {
                                            effectiveSettingsDataStore.setActiveProfileStack(newStack)
                                        }
                                    }
                                    .padding(vertical = 6.dp, horizontal = 4.dp)
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = {
                                        val newStack = ProfileHierarchyHelper.computeUpdatedStack(
                                            profile.id,
                                            currentStackIds,
                                            profiles
                                        )
                                        coroutineScope.launch {
                                            effectiveSettingsDataStore.setActiveProfileStack(newStack)
                                        }
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${profile.emoji}  ${profile.name}",
                                    fontWeight = if (isChecked) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showProfilePicker = false }) {
                        Text("Done")
                    }
                }
            )
        }


        // 12. Duplicate Track Identifier Overlay
        SlidingOverlay(
            visible = showDuplicateTrackIdentifier,
            slideDirection = menuSlideDirection,
            openingTrigger = menuOpeningTrigger,
            onDismiss = { showDuplicateTrackIdentifier = false }
        ) {
            DuplicateTrackIdentifierScreen(
                musicDatabase = musicDatabase,
                musicFolderName = activeMusicFolderName,
                musicScanner = musicScanner,
                onNavigateBack = { showDuplicateTrackIdentifier = false }
            )
        }

        // 12. Radial Menu Overlay
        val effectiveRadialActions = activeRadialCustomActions ?: activeRadialConfigActions
        val effectiveRadialOptionKeys = if (activeRadialCustomActions != null) activeRadialCustomOptionKeys else activeRadialConfigOptionKeys
        val effectiveRadialStyle = if (activeRadialCustomActions != null) com.travelingtunes.app.core.model.RadialMenuStyle.FAN else activeRadialConfigStyle

        if (showRadialMenu && activeRadialTrigger != null) {
            RadialMenuOverlay(
                centerOffset = activeRadialTouchOffset,
                actions = effectiveRadialActions,
                otherOptionKeys = effectiveRadialOptionKeys,
                dragOffset = activeRadialDragOffset,
                menuStyle = effectiveRadialStyle,
                repeatMode = repeatMode,
                shuffleMode = shuffleMode,
                isPlaying = isPlaying,
                onSelectedActionChanged = { selected ->
                    activeRadialSelectedAction = selected
                },
                onSelectedIndexChanged = { idx ->
                    activeRadialSelectedIndex = idx
                },
                onSelectAction = { selectedRadialAction, selIndex, optKey ->
                    showRadialMenu = false
                    val trig = activeRadialTrigger ?: GestureTrigger.TAP_1_1
                    val selectedOptionKey = optKey ?: effectiveRadialOptionKeys.getOrNull(selIndex)
                    handleGestureAction(
                        action = selectedRadialAction,
                        trigger = trig,
                        playbackManager = playbackManager,
                        musicScanner = musicScanner,
                        musicDatabase = musicDatabase,
                        coroutineScope = coroutineScope,
                        context = context,
                        onEditTags = { tracks -> activeTagEditorTracks = tracks },
                        onOpenSongPicker = { dir -> openSongPicker(dir, trig) },
                        onOpenQueue = { dir -> openQueue(dir, trig) },
                        onOpenSettings = { dir -> openMenu(dir, trig) },
                        onOpenQuickStart = onOpenQuickStart,
                        onOpenProfilePicker = { showProfilePicker = true },
                        onOpenShareTunes = { showShareTunesDialog = true },
                        onOpenEditTagsChoice = { showEditTagsChoiceDialog = true },
                        onOpenAlbumCrossfeed = { showAlbumCrossfeedDialog = true },
                        onOpenDownloadedArtBrowser = { showDownloadedArtBrowser = true; onOpenDownloadedArtBrowser() },
                        settingsDataStore = effectiveSettingsDataStore,
                        gestureBindings = gestureBindings,
                        radialSlotIndex = selIndex,
                        overrideOtherOptionKey = selectedOptionKey
                    )
                    activeRadialCustomActions = null
                    activeRadialCustomOptionKeys = emptyList()
                },
                onDismiss = {
                    showRadialMenu = false
                    activeRadialCustomActions = null
                    activeRadialCustomOptionKeys = emptyList()
                }
            )
        }

        // 8. Repeat & Shuffle Options Dialogs
        if (showRepeatOptionsDialog) {
            RepeatOptionsDialog(
                currentRepeatMode = repeatMode,
                onSelectRepeatMode = { mode ->
                    playbackManager.setRepeatMode(mode)
                },
                onDismiss = { showRepeatOptionsDialog = false }
            )
        }

        if (showShuffleOptionsDialog) {
            ShuffleOptionsDialog(
                currentShuffleMode = shuffleMode,
                onSelectShuffleMode = { mode ->
                    playbackManager.setShuffleMode(mode)
                },
                onDismiss = { showShuffleOptionsDialog = false }
            )
        }

        if (showShareTunesDialog) {
            ShareTunesDialog(
                song = currentSong,
                musicDatabase = musicDatabase,
                onDismissRequest = { showShareTunesDialog = false },
                onShare = { scope, format ->
                    val song = currentSong
                    if (song != null && context != null) {
                        when {
                            scope == ShareTunesScope.TRACK && format == ShareTunesFormat.INFO -> {
                                TrackSharingHelper.shareTrackText(context, song)
                            }
                            scope == ShareTunesScope.TRACK && format == ShareTunesFormat.FILES -> {
                                TrackSharingHelper.shareTrackFile(context, song)
                            }
                            scope == ShareTunesScope.ALBUM && format == ShareTunesFormat.INFO -> {
                                if (musicDatabase != null && coroutineScope != null) {
                                    coroutineScope.launch(Dispatchers.IO) {
                                        val albumSongs = musicDatabase.getSongsByAlbumAndArtist(song.album, song.artist)
                                        withContext(Dispatchers.Main) {
                                            TrackSharingHelper.shareAlbumText(context, song.album, song.artist, albumSongs)
                                        }
                                    }
                                }
                            }
                            scope == ShareTunesScope.ALBUM && format == ShareTunesFormat.FILES -> {
                                if (musicDatabase != null && coroutineScope != null) {
                                    coroutineScope.launch(Dispatchers.IO) {
                                        val albumSongs = musicDatabase.getSongsByAlbumAndArtist(song.album, song.artist)
                                        withContext(Dispatchers.Main) {
                                            TrackSharingHelper.shareAlbumFilesZip(context, song.album, song.artist, albumSongs)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            )
        }

        if (showEditTagsChoiceDialog) {
            EditTagsChoiceDialog(
                song = currentSong,
                onDismissRequest = { showEditTagsChoiceDialog = false },
                onSelectScope = { scope ->
                    val song = currentSong
                    if (song != null) {
                        if (scope == EditTagsScope.TRACK) {
                            activeTagEditorTracks = listOf(song)
                        } else {
                            if (musicDatabase != null && coroutineScope != null) {
                                coroutineScope.launch(Dispatchers.IO) {
                                    val albumSongs = musicDatabase.getSongsByAlbumAndArtist(song.album, song.artist)
                                    withContext(Dispatchers.Main) {
                                        activeTagEditorTracks = albumSongs.ifEmpty { listOf(song) }
                                    }
                                }
                            } else {
                                activeTagEditorTracks = listOf(song)
                            }
                        }
                    }
                }
            )
        }

        if (showAlbumCrossfeedDialog) {
            com.travelingtunes.app.feature.player.AlbumCrossfeedDialog(
                song = currentSong,
                musicDatabase = musicDatabase,
                playbackManager = playbackManager,
                onDismissRequest = { showAlbumCrossfeedDialog = false },
                onApplied = { msg ->
                    playbackManager.showActionHud(msg)
                }
            )
        }

        if (!activeTagEditorTracks.isNullOrEmpty() && musicDatabase != null && musicScanner != null) {
            com.travelingtunes.app.feature.settings.EditTagsAndArtworkDialog(
                targetTracks = activeTagEditorTracks!!,
                musicDatabase = musicDatabase,
                albumArtDownloader = musicScanner.albumArtDownloader,
                playbackManager = playbackManager,
                onDismiss = { activeTagEditorTracks = null },
                onSaveComplete = { activeTagEditorTracks = null }
            )
        }

        // 8. First Run Prompt Dialog
        if (showFirstRunPrompt) {
            AlertDialog(
                onDismissRequest = { onDismissFirstRunPrompt() },
                title = { Text("Select Music Library Folder") },
                text = { Text("To play music, please select the folder on your device where your music files are stored. Traveling Tunes will scan and build a database of your music.") },
                confirmButton = {
                    TextButton(onClick = {
                        onDismissFirstRunPrompt()
                        onPickMusicFolder()
                    }) {
                        Text("Select Folder")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { onDismissFirstRunPrompt() }) {
                        Text("Later")
                    }
                }
            )
        }
    }
}

private fun isReverseActionForOpenOverlay(
    trigger: GestureTrigger,
    action: GestureAction,
    activeOpeningTrigger: GestureTrigger?,
    activeSlideDirection: SlideDirection,
    activeAction: GestureAction
): Boolean {
    if (activeOpeningTrigger != null) {
        val reverseTrigger = activeOpeningTrigger.getReverseTrigger()
        if (trigger == reverseTrigger || trigger == activeOpeningTrigger) {
            return true
        }
    }

    if (action == activeAction) {
        return true
    }

    val isMultiFingerSwipe = trigger.category == GestureCategory.TWO_FINGER_SWIPE || trigger.category == GestureCategory.THREE_FINGER_SWIPE
    if (isMultiFingerSwipe && trigger.getSlideDirection() != activeSlideDirection) {
        return true
    }

    return false
}

enum class DockAdjacentEdge {
    TOP, BOTTOM, LEFT, RIGHT
}

@Composable
private fun TitleAndButtonsContainer(
    pageSong: Song?,
    displaySettings: DisplaySettings,
    themeSettings: ThemeSettings = ThemeSettings(),
    currentPositionMs: Long = 0L,
    durationMs: Long = 0L,
    volumeRatio: Float = 0.5f,
    currentPositionMsProvider: (() -> Long)? = null,
    durationMsProvider: (() -> Long)? = null,
    volumeRatioProvider: (() -> Float)? = null,
    hasTopButtons: Boolean,
    hasBottomButtons: Boolean,
    gestureBindings: Map<GestureTrigger, GestureBinding>,
    playbackManager: PlaybackManager,
    musicScanner: MusicScanner? = null,
    musicDatabase: MusicDatabase? = null,
    repeatMode: RepeatMode,
    shuffleMode: ShuffleMode,
    isPlaying: Boolean,
    onOpenSongPicker: (SlideDirection) -> Unit,
    onOpenQueue: (SlideDirection) -> Unit = {},
    onOpenSettings: (SlideDirection) -> Unit,
    onOpenQuickStart: () -> Unit,
    onShowRepeatOptions: () -> Unit,
    onShowShuffleOptions: () -> Unit,
    onShowRepeatRadial: ((Offset) -> Unit)? = null,
    onShowShuffleRadial: ((Offset) -> Unit)? = null,
    onOpenProfilePicker: () -> Unit = {},
    onOpenShareTunes: (() -> Unit)? = null,
    onOpenEditTagsChoice: (() -> Unit)? = null,
    onOpenAlbumCrossfeed: (() -> Unit)? = null,
    onOpenDownloadedArtBrowser: (() -> Unit)? = null,
    onOpenRadialMenu: ((GestureTrigger, Offset) -> Unit)? = null,
    dockAdjacentEdge: DockAdjacentEdge? = null,
    settingsDataStore: SettingsDataStore? = null,
    modifier: Modifier = Modifier
) {
    val contextTitle = LocalContext.current
    val effectiveSettingsDataStore = settingsDataStore ?: remember(contextTitle) { SettingsDataStore(contextTitle) }
    MondrianMaskedLayout(
        song = pageSong,
        themeSettings = themeSettings,
        currentPositionMs = currentPositionMs,
        durationMs = durationMs,
        volumeRatio = volumeRatio,
        currentPositionMsProvider = currentPositionMsProvider,
        durationMsProvider = durationMsProvider,
        volumeRatioProvider = volumeRatioProvider,
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            SongLabelsLayout(
                currentSong = pageSong,
                displaySettings = displaySettings,
                hasTopButtons = hasTopButtons,
                hasBottomButtons = hasBottomButtons,
                dockAdjacentEdge = dockAdjacentEdge
            )
            if (dockAdjacentEdge == null) {
                ScreenRegionIconsOverlay(
                    gestureBindings = gestureBindings,
                    playbackManager = playbackManager,
                    musicScanner = musicScanner,
                    musicDatabase = musicDatabase,
                    repeatMode = repeatMode,
                    shuffleMode = shuffleMode,
                    isPlaying = isPlaying,
                    onOpenSongPicker = onOpenSongPicker,
                    onOpenQueue = onOpenQueue,
                    onOpenSettings = onOpenSettings,
                    onOpenQuickStart = onOpenQuickStart,
                    onShowRepeatOptions = onShowRepeatOptions,
                    onShowShuffleOptions = onShowShuffleOptions,
                    onShowRepeatRadial = onShowRepeatRadial,
                    onShowShuffleRadial = onShowShuffleRadial,
                    onOpenProfilePicker = onOpenProfilePicker,
                    onOpenShareTunes = onOpenShareTunes,
                    onOpenEditTagsChoice = onOpenEditTagsChoice,
                    onOpenAlbumCrossfeed = onOpenAlbumCrossfeed,
                    onOpenDownloadedArtBrowser = onOpenDownloadedArtBrowser,
                    onOpenRadialMenu = onOpenRadialMenu,
                    numEdgeRegions = displaySettings.numEdgeRegions,
                    dockAdjacentEdge = dockAdjacentEdge,
                    displaySettings = displaySettings,
                    settingsDataStore = effectiveSettingsDataStore
                )
            }
        }
    }
}

@Composable
fun rememberIsCrampedSplitScreen(): Boolean {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val width = configuration.screenWidthDp
    val height = configuration.screenHeightDp
    if (width <= 0 || height <= 0) return false

    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val isInMultiWindow = (context as? android.app.Activity)?.isInMultiWindowMode == true
    val isCrampedHeight = if (isLandscape) height < 420 else height < 500

    val minDim = kotlin.math.min(width, height).toFloat()
    val maxDim = kotlin.math.max(width, height).toFloat()
    val minMaxRatio = minDim / maxDim
    // Square or nearly square displays (e.g. unfolded Pixel Fold, foldable inner screens where min/max ratio > 0.80)
    val isSquareScreen = minMaxRatio > 0.80f

    return isInMultiWindow || isCrampedHeight || isSquareScreen
}

@Composable
fun rememberPageTheme(
    song: Song?,
    themeSettings: ThemeSettings,
    displaySettings: DisplaySettings
): ColorTheme {
    val context = LocalContext.current

    val innerEdge = remember(displaySettings.artDisplayLayout, displaySettings.artAlignmentLandscape, displaySettings.artAlignmentPortrait, context) {
        if (displaySettings.artDisplayLayout == ArtLayoutOption.DOCKED) {
            val configuration = context.resources.configuration
            val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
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
    }

    val isMatchArt = displaySettings.albumArtColors && (
        themeSettings.currentThemeName.equals("Match Album Art", ignoreCase = true) ||
        themeSettings.currentThemeName.equals("Auto By Art", ignoreCase = true)
    )

    val cacheKey = remember(song?.id, song?.artworkUri, innerEdge, displaySettings.matchArtColorPriority) {
        if (song != null) com.travelingtunes.app.core.theme.AlbumArtColorCache.makeKey(song.id, innerEdge, displaySettings.matchArtColorPriority) else ""
    }

    var extractedTheme: ColorTheme? by remember(song?.id, isMatchArt) {
        val initial = if (isMatchArt && song != null) {
            com.travelingtunes.app.core.theme.AlbumArtColorCache.instance.get(cacheKey)
                ?: com.travelingtunes.app.core.theme.AlbumArtColorCache.instance.getAnyForSong(song.id)
        } else null
        mutableStateOf(initial)
    }

    LaunchedEffect(cacheKey, isMatchArt, song?.id) {
        if (isMatchArt && song != null) {
            val cached = com.travelingtunes.app.core.theme.AlbumArtColorCache.instance.get(cacheKey)
                ?: com.travelingtunes.app.core.theme.AlbumArtColorCache.instance.getAnyForSong(song.id)
            if (cached != null) {
                extractedTheme = cached
            }
            val theme = com.travelingtunes.app.core.theme.AlbumArtColorCache.instance.getOrExtract(
                context = context,
                song = song,
                innerEdge = innerEdge,
                priority = displaySettings.matchArtColorPriority
            )
            extractedTheme = theme
        }
    }

    return remember(
        themeSettings,
        extractedTheme,
        displaySettings.albumArtColors,
        displaySettings.albumArtFade,
        displaySettings.albumArtSaturation,
        displaySettings.showAlbumArt,
        displaySettings.artDisplayLayout,
        displaySettings.adaptiveDockedArt
    ) {
        com.travelingtunes.app.core.theme.resolveActiveTheme(
            themeSettings = themeSettings,
            dynamicAlbumArtTheme = extractedTheme,
            useAlbumArtColors = displaySettings.albumArtColors,
            displaySettings = displaySettings
        )
    }
}

@Composable
fun PlayerPageContent(
    pageSong: Song?,
    displaySettings: DisplaySettings,
    themeSettings: ThemeSettings = ThemeSettings(),
    currentPositionMs: Long = 0L,
    durationMs: Long = 0L,
    volumeRatio: Float = 0.5f,
    currentPositionMsProvider: (() -> Long)? = null,
    durationMsProvider: (() -> Long)? = null,
    volumeRatioProvider: (() -> Float)? = null,
    hasTopButtons: Boolean,
    hasBottomButtons: Boolean,
    gestureBindings: Map<GestureTrigger, GestureBinding>,
    playbackManager: PlaybackManager,
    musicScanner: MusicScanner? = null,
    musicDatabase: MusicDatabase? = null,
    repeatMode: RepeatMode,
    shuffleMode: ShuffleMode,
    isPlaying: Boolean,
    onOpenSongPicker: (SlideDirection) -> Unit,
    onOpenQueue: (SlideDirection) -> Unit = {},
    onOpenSettings: (SlideDirection) -> Unit,
    onOpenQuickStart: () -> Unit,
    onShowRepeatOptions: () -> Unit,
    onShowShuffleOptions: () -> Unit,
    onShowRepeatRadial: ((Offset) -> Unit)? = null,
    onShowShuffleRadial: ((Offset) -> Unit)? = null,
    onOpenProfilePicker: () -> Unit = {},
    onOpenShareTunes: (() -> Unit)? = null,
    onOpenEditTagsChoice: (() -> Unit)? = null,
    onOpenAlbumCrossfeed: (() -> Unit)? = null,
    onOpenDownloadedArtBrowser: (() -> Unit)? = null,
    onOpenRadialMenu: ((GestureTrigger, Offset) -> Unit)? = null,
    settingsDataStore: SettingsDataStore? = null
) {
    val contextPage = LocalContext.current
    val effectiveSettingsDataStore = settingsDataStore ?: remember(contextPage) { SettingsDataStore(contextPage) }
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val isMondrian = themeSettings.currentThemeName.equals("Mondrian", ignoreCase = true)

    val pageTheme = rememberPageTheme(pageSong, themeSettings, displaySettings)

    val isCrampedSplitScreenLayout = rememberIsCrampedSplitScreen()
    val isDocked = displaySettings.artDisplayLayout == ArtLayoutOption.DOCKED &&
            displaySettings.showAlbumArt &&
            !isMondrian &&
            !(displaySettings.adaptiveDockedArt && isCrampedSplitScreenLayout)

    LaunchedEffect(isCrampedSplitScreenLayout, displaySettings.adaptiveDockedArt) {
        if (displaySettings.adaptiveDockedArt) {
            val targetProfileId = if (isCrampedSplitScreenLayout) Profile.UNDOCKED_ID else Profile.DOCKED_ID
            effectiveSettingsDataStore.switchProfileForAdaptiveArt(targetProfileId)
        }
    }

    TravelingTunesTheme(
        themeSettings = themeSettings,
        dynamicAlbumArtTheme = pageTheme,
        useAlbumArtColors = displaySettings.albumArtColors,
        displaySettings = displaySettings
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isMondrian) Modifier
                    else Modifier.background(pageTheme.backgroundColor)
                )
        ) {
            if (displaySettings.showAlbumArt && !isDocked) {
                PlayerAlbumArtBackground(
                    song = pageSong,
                    displaySettings = displaySettings,
                    themeSettings = themeSettings,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (isMondrian) {
                MondrianBackground(
                    song = pageSong,
                    showAlbumArt = displaySettings.showAlbumArt,
                    currentPositionMs = currentPositionMs,
                    durationMs = durationMs,
                    volumeRatio = volumeRatio,
                    currentPositionMsProvider = currentPositionMsProvider,
                    durationMsProvider = durationMsProvider,
                    volumeRatioProvider = volumeRatioProvider,
                    modifier = Modifier.fillMaxSize()
                )
            }

    if (isDocked) {
        val (dockEdge, isRow) = if (isLandscape) {
            when (displaySettings.artAlignmentLandscape) {
                com.travelingtunes.app.core.model.ArtAlignmentLandscape.RIGHT -> Pair(DockAdjacentEdge.RIGHT, true)
                com.travelingtunes.app.core.model.ArtAlignmentLandscape.TOP -> Pair(DockAdjacentEdge.TOP, false)
                com.travelingtunes.app.core.model.ArtAlignmentLandscape.BOTTOM -> Pair(DockAdjacentEdge.BOTTOM, false)
                else -> Pair(DockAdjacentEdge.LEFT, true)
            }
        } else {
            when (displaySettings.artAlignmentPortrait) {
                com.travelingtunes.app.core.model.ArtAlignmentPortrait.BOTTOM -> Pair(DockAdjacentEdge.BOTTOM, false)
                com.travelingtunes.app.core.model.ArtAlignmentPortrait.LEFT -> Pair(DockAdjacentEdge.LEFT, true)
                com.travelingtunes.app.core.model.ArtAlignmentPortrait.RIGHT -> Pair(DockAdjacentEdge.RIGHT, true)
                else -> Pair(DockAdjacentEdge.TOP, false)
            }
        }

        val titlesContainer: @Composable (Modifier) -> Unit = { mod ->
            TitleAndButtonsContainer(
                pageSong = pageSong,
                displaySettings = displaySettings,
                themeSettings = themeSettings,
                currentPositionMsProvider = currentPositionMsProvider,
                durationMsProvider = durationMsProvider,
                volumeRatioProvider = volumeRatioProvider,
                hasTopButtons = hasTopButtons,
                hasBottomButtons = hasBottomButtons,
                gestureBindings = gestureBindings,
                playbackManager = playbackManager,
                musicScanner = musicScanner,
                musicDatabase = musicDatabase,
                repeatMode = repeatMode,
                shuffleMode = shuffleMode,
                isPlaying = isPlaying,
                onOpenSongPicker = onOpenSongPicker,
                onOpenQueue = onOpenQueue,
                onOpenSettings = onOpenSettings,
                onOpenQuickStart = onOpenQuickStart,
                onShowRepeatOptions = onShowRepeatOptions,
                onShowShuffleOptions = onShowShuffleOptions,
                onShowRepeatRadial = onShowRepeatRadial,
                onShowShuffleRadial = onShowShuffleRadial,
                onOpenProfilePicker = onOpenProfilePicker,
                onOpenShareTunes = onOpenShareTunes,
                onOpenEditTagsChoice = onOpenEditTagsChoice,
                onOpenAlbumCrossfeed = onOpenAlbumCrossfeed,
                onOpenDownloadedArtBrowser = onOpenDownloadedArtBrowser,
                onOpenRadialMenu = onOpenRadialMenu,
                dockAdjacentEdge = dockEdge,
                modifier = mod
            )
        }

        val albumArtContainer: @Composable (Modifier) -> Unit = { mod ->
            Box(modifier = mod) {
                PlayerAlbumArtBackground(
                    song = pageSong,
                    displaySettings = displaySettings,
                    themeSettings = themeSettings,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        val screenWidthDp = configuration.screenWidthDp.toFloat()
        val screenHeightDp = configuration.screenHeightDp.toFloat()

        val artFractionX = if (isLandscape) {
            if (screenWidthDp > 0f) (screenHeightDp / screenWidthDp).coerceIn(0.2f, 0.45f) else 0.45f
        } else {
            0.45f
        }
        val artFractionY = if (!isLandscape) {
            if (screenHeightDp > 0f) (screenWidthDp / screenHeightDp).coerceIn(0.2f, 0.45f) else 0.45f
        } else {
            0.45f
        }

        val localContext = LocalContext.current
        var dockedArtBitmap by remember(pageSong?.id, pageSong?.artworkUri) {
            mutableStateOf(pageSong?.id?.let { AlbumArtCache.instance.get(it) })
        }

        LaunchedEffect(pageSong?.id, pageSong?.artworkUri, pageSong?.contentUri) {
            if (pageSong != null) {
                val cached = AlbumArtCache.instance.get(pageSong.id)
                if (cached != null) {
                    dockedArtBitmap = cached
                } else {
                    val loaded = withContext(Dispatchers.IO) {
                        loadSongArtwork(localContext, pageSong)
                    }
                    if (loaded != null) {
                        val imgBmp = loaded.asImageBitmap()
                        AlbumArtCache.instance.put(pageSong.id, imgBmp)
                        dockedArtBitmap = imgBmp
                    } else {
                        dockedArtBitmap = null
                    }
                }
            } else {
                dockedArtBitmap = null
            }
        }

        val artAspect = remember(dockedArtBitmap) {
            val bmp = dockedArtBitmap?.asAndroidBitmap()
            if (bmp != null && !bmp.isRecycled && bmp.height > 0) {
                (bmp.width.toFloat() / bmp.height.toFloat()).coerceIn(0.5f, 2.0f)
            } else {
                1.0f
            }
        }

        if (isRow) {
            Row(modifier = Modifier.fillMaxSize()) {
                val artMod = Modifier
                    .fillMaxHeight()
                    .widthIn(max = if (isLandscape) (screenHeightDp * 1.5f).dp else (screenWidthDp * artFractionX).dp)
                    .aspectRatio(artAspect, matchHeightConstraintsFirst = true)
                if (dockEdge == DockAdjacentEdge.LEFT) {
                    albumArtContainer(artMod)
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        if (displaySettings.stretchArt) {
                            StretchedEdgeBackground(
                                song = pageSong,
                                dockEdge = dockEdge,
                                albumArtFade = if (isDocked) 1.0f else if (displaySettings.blendPretreatment) displaySettings.albumArtFade else 1.0f,
                                albumArtSaturation = if (isDocked) 1.0f else if (displaySettings.blendPretreatment) displaySettings.albumArtSaturation else 1.0f,
                                stretchBlendPoint = displaySettings.stretchBlendPoint,
                                stretchBlendDistance = displaySettings.stretchBlendDistance,
                                stretchSampleWidth = displaySettings.stretchSampleWidth,
                                stretchFadeEdge = displaySettings.stretchFadeEdge,
                                isPretreated = (!isDocked && displaySettings.blendPretreatment),
                                albumArtScale = displaySettings.albumArtScale,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (displaySettings.echoArtEnabled) {
                            DockedEchoArtBackground(
                                song = pageSong,
                                dockEdge = dockEdge,
                                echoCount = displaySettings.echoArtCount.coerceIn(1, 5),
                                albumArtFade = displaySettings.albumArtFade,
                                echoFadeSpread = displaySettings.echoFadeSpread,
                                echoBaseAlpha = displaySettings.echoBaseAlpha,
                                albumArtSaturation = displaySettings.albumArtSaturation,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        titlesContainer(Modifier.fillMaxSize())
                    }
                } else {
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        if (displaySettings.stretchArt) {
                            StretchedEdgeBackground(
                                song = pageSong,
                                dockEdge = dockEdge,
                                albumArtFade = if (isDocked) 1.0f else if (displaySettings.blendPretreatment) displaySettings.albumArtFade else 1.0f,
                                albumArtSaturation = if (isDocked) 1.0f else if (displaySettings.blendPretreatment) displaySettings.albumArtSaturation else 1.0f,
                                stretchBlendPoint = displaySettings.stretchBlendPoint,
                                stretchBlendDistance = displaySettings.stretchBlendDistance,
                                stretchSampleWidth = displaySettings.stretchSampleWidth,
                                stretchFadeEdge = displaySettings.stretchFadeEdge,
                                isPretreated = (!isDocked && displaySettings.blendPretreatment),
                                albumArtScale = displaySettings.albumArtScale,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (displaySettings.echoArtEnabled) {
                            DockedEchoArtBackground(
                                song = pageSong,
                                dockEdge = dockEdge,
                                echoCount = displaySettings.echoArtCount.coerceIn(1, 5),
                                albumArtFade = displaySettings.albumArtFade,
                                echoFadeSpread = displaySettings.echoFadeSpread,
                                echoBaseAlpha = displaySettings.echoBaseAlpha,
                                albumArtSaturation = displaySettings.albumArtSaturation,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        titlesContainer(Modifier.fillMaxSize())
                    }
                    albumArtContainer(artMod)
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                val artMod = Modifier
                    .fillMaxWidth()
                    .heightIn(max = (screenHeightDp * artFractionY).dp)
                    .aspectRatio(artAspect)
                if (dockEdge == DockAdjacentEdge.TOP) {
                    albumArtContainer(artMod)
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (displaySettings.stretchArt) {
                            StretchedEdgeBackground(
                                song = pageSong,
                                dockEdge = dockEdge,
                                albumArtFade = if (isDocked) 1.0f else if (displaySettings.blendPretreatment) displaySettings.albumArtFade else 1.0f,
                                albumArtSaturation = if (isDocked) 1.0f else if (displaySettings.blendPretreatment) displaySettings.albumArtSaturation else 1.0f,
                                stretchBlendPoint = displaySettings.stretchBlendPoint,
                                stretchBlendDistance = displaySettings.stretchBlendDistance,
                                stretchSampleWidth = displaySettings.stretchSampleWidth,
                                stretchFadeEdge = displaySettings.stretchFadeEdge,
                                isPretreated = (!isDocked && displaySettings.blendPretreatment),
                                albumArtScale = displaySettings.albumArtScale,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (displaySettings.echoArtEnabled) {
                            DockedEchoArtBackground(
                                song = pageSong,
                                dockEdge = dockEdge,
                                echoCount = displaySettings.echoArtCount.coerceIn(1, 5),
                                albumArtFade = displaySettings.albumArtFade,
                                echoFadeSpread = displaySettings.echoFadeSpread,
                                echoBaseAlpha = displaySettings.echoBaseAlpha,
                                albumArtSaturation = displaySettings.albumArtSaturation,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        titlesContainer(Modifier.fillMaxSize())
                    }
                } else {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (displaySettings.stretchArt) {
                            StretchedEdgeBackground(
                                song = pageSong,
                                dockEdge = dockEdge,
                                albumArtFade = if (isDocked) 1.0f else if (displaySettings.blendPretreatment) displaySettings.albumArtFade else 1.0f,
                                albumArtSaturation = if (isDocked) 1.0f else if (displaySettings.blendPretreatment) displaySettings.albumArtSaturation else 1.0f,
                                stretchBlendPoint = displaySettings.stretchBlendPoint,
                                stretchBlendDistance = displaySettings.stretchBlendDistance,
                                stretchSampleWidth = displaySettings.stretchSampleWidth,
                                stretchFadeEdge = displaySettings.stretchFadeEdge,
                                isPretreated = (!isDocked && displaySettings.blendPretreatment),
                                albumArtScale = displaySettings.albumArtScale,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (displaySettings.echoArtEnabled) {
                            DockedEchoArtBackground(
                                song = pageSong,
                                dockEdge = dockEdge,
                                echoCount = displaySettings.echoArtCount.coerceIn(1, 5),
                                albumArtFade = displaySettings.albumArtFade,
                                echoFadeSpread = displaySettings.echoFadeSpread,
                                echoBaseAlpha = displaySettings.echoBaseAlpha,
                                albumArtSaturation = displaySettings.albumArtSaturation,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        titlesContainer(Modifier.fillMaxSize())
                    }
                    albumArtContainer(artMod)
                }
            }
        }
        Box(modifier = Modifier.fillMaxSize()) {
            ScreenRegionIconsOverlay(
                gestureBindings = gestureBindings,
                playbackManager = playbackManager,
                musicScanner = musicScanner,
                musicDatabase = musicDatabase,
                repeatMode = repeatMode,
                shuffleMode = shuffleMode,
                isPlaying = isPlaying,
                onOpenSongPicker = onOpenSongPicker,
                onOpenQueue = onOpenQueue,
                onOpenSettings = onOpenSettings,
                onOpenQuickStart = onOpenQuickStart,
                onShowRepeatOptions = onShowRepeatOptions,
                onShowShuffleOptions = onShowShuffleOptions,
                onShowRepeatRadial = onShowRepeatRadial,
                onShowShuffleRadial = onShowShuffleRadial,
                onOpenProfilePicker = onOpenProfilePicker,
                onOpenShareTunes = onOpenShareTunes,
                onOpenEditTagsChoice = onOpenEditTagsChoice,
                onOpenAlbumCrossfeed = onOpenAlbumCrossfeed,
                onOpenDownloadedArtBrowser = onOpenDownloadedArtBrowser,
                onOpenRadialMenu = onOpenRadialMenu,
                numEdgeRegions = displaySettings.numEdgeRegions,
                isDocked = true,
                separateTouchZones = displaySettings.separateTouchZones,
                dockAdjacentEdge = dockEdge,
                artAspect = artAspect,
                screenWidthDp = screenWidthDp,
                screenHeightPx = screenHeightDp,
                isLandscape = isLandscape,
                artFractionX = artFractionX,
                artFractionY = artFractionY,
                displaySettings = displaySettings,
                settingsDataStore = effectiveSettingsDataStore
            )
        }
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            PlayerAlbumArtBackground(
                song = pageSong,
                displaySettings = displaySettings,
                themeSettings = themeSettings
            )

            TitleAndButtonsContainer(
                pageSong = pageSong,
                displaySettings = displaySettings,
                themeSettings = themeSettings,
                currentPositionMsProvider = currentPositionMsProvider,
                durationMsProvider = durationMsProvider,
                volumeRatioProvider = volumeRatioProvider,
                hasTopButtons = hasTopButtons,
                hasBottomButtons = hasBottomButtons,
                gestureBindings = gestureBindings,
                playbackManager = playbackManager,
                musicScanner = musicScanner,
                musicDatabase = musicDatabase,
                repeatMode = repeatMode,
                shuffleMode = shuffleMode,
                isPlaying = isPlaying,
                onOpenSongPicker = onOpenSongPicker,
                onOpenQueue = onOpenQueue,
                onOpenSettings = onOpenSettings,
                onOpenQuickStart = onOpenQuickStart,
                onShowRepeatOptions = onShowRepeatOptions,
                onShowShuffleOptions = onShowShuffleOptions,
                onShowRepeatRadial = onShowRepeatRadial,
                onShowShuffleRadial = onShowShuffleRadial,
                onOpenProfilePicker = onOpenProfilePicker,
                onOpenShareTunes = onOpenShareTunes,
                onOpenEditTagsChoice = onOpenEditTagsChoice,
                onOpenAlbumCrossfeed = onOpenAlbumCrossfeed,
                onOpenDownloadedArtBrowser = onOpenDownloadedArtBrowser,
                onOpenRadialMenu = onOpenRadialMenu,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
}
}

@Composable
fun SongLabelsLayout(
    currentSong: Song?,
    displaySettings: DisplaySettings,
    hasTopButtons: Boolean = true,
    hasBottomButtons: Boolean = true,
    dockAdjacentEdge: DockAdjacentEdge? = null,
    modifier: Modifier = Modifier
) {
    val artistFont = com.travelingtunes.app.core.theme.FontHelper.getFontFamily(displaySettings.artistFontKey)
    val songFont = com.travelingtunes.app.core.theme.FontHelper.getFontFamily(displaySettings.songFontKey)
    val albumFont = com.travelingtunes.app.core.theme.FontHelper.getFontFamily(displaySettings.albumFontKey)

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE

    val configuredBottomSpace = displaySettings.bottomButtonSpaceDp.dp

    val activeSlots = com.travelingtunes.app.core.model.GestureTrigger.getActiveRegionSlots(displaySettings.numEdgeRegions)
    val numSlots = activeSlots.size
    val iconBoxSize = when {
        numSlots > 5 -> 48.dp
        numSlots > 3 -> 60.dp
        else -> 72.dp
    }

    val topButtonHeight = 16.dp + iconBoxSize + 8.dp
    val bottomButtonHeight = maxOf(16.dp, configuredBottomSpace) + iconBoxSize + 8.dp

    val baseTopPadding = if (hasTopButtons) {
        topButtonHeight
    } else {
        if (isLandscape) 12.dp else 20.dp
    }

    val baseBottomPadding = if (hasBottomButtons) {
        bottomButtonHeight
    } else {
        if (isLandscape) configuredBottomSpace.coerceAtMost(36.dp) else maxOf(configuredBottomSpace, 20.dp)
    }

    val topPadding = if (hasTopButtons) topButtonHeight else if (dockAdjacentEdge == DockAdjacentEdge.TOP) 12.dp else baseTopPadding
    val bottomPadding = if (hasBottomButtons) bottomButtonHeight else if (dockAdjacentEdge == DockAdjacentEdge.BOTTOM) 12.dp else baseBottomPadding
    val startPadding = if (dockAdjacentEdge == DockAdjacentEdge.LEFT) 12.dp else 20.dp
    val endPadding = if (dockAdjacentEdge == DockAdjacentEdge.RIGHT) 12.dp else 20.dp

    val minFontSize = displaySettings.minimumFontSize.coerceAtLeast(12f)
    var scaleFactor by remember(currentSong?.id, displaySettings) {
        mutableStateOf(1.0f)
    }

    val artistFontSize = (displaySettings.artistFontSize * scaleFactor).coerceAtLeast(minFontSize).sp
    val songFontSize = (displaySettings.songFontSize * scaleFactor).coerceAtLeast(minFontSize).sp
    val albumFontSize = (displaySettings.albumFontSize * scaleFactor).coerceAtLeast(minFontSize).sp

    val artistLineHeight = (artistFontSize.value * 1.35f).sp
    val songLineHeight = (songFontSize.value * 1.35f).sp
    val albumLineHeight = (albumFontSize.value * 1.35f).sp

    PriorityTitlesLayout(
        titleOrder = displaySettings.titleOrder,
        verticalAlignment = displaySettings.titleVerticalAlignment,
        artistContent = {
            BalancedTitleText(
                text = currentSong?.artist ?: "Traveling Tunes",
                fontSize = artistFontSize,
                lineHeight = artistLineHeight,
                fontFamily = artistFont,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = if (displaySettings.artistBold) FontWeight.Bold else FontWeight.Normal,
                fontStyle = if (displaySettings.artistItalic) FontStyle.Italic else FontStyle.Normal,
                textDecoration = if (displaySettings.artistUnderline) TextDecoration.Underline else TextDecoration.None,
                textAlign = displaySettings.artistAlignment.toComposeAlignment(),
                minFontSize = minFontSize.sp,
                enableMarquee = displaySettings.titleScrollLong,
                dropShadow = displaySettings.titleDropShadow,
                shadowBlur = displaySettings.titleShadowBlur,
                shadowAlpha = displaySettings.titleShadowAlpha,
                shadowColorInt = displaySettings.titleShadowColor,
                solidShadow = displaySettings.titleSolidShadow,
                solidShadowBlur = displaySettings.titleSolidShadowBlur,
                solidShadowAlpha = displaySettings.titleSolidShadowAlpha,
                solidShadowColorInt = displaySettings.titleSolidShadowColor,
                solidShadowSize = displaySettings.titleSolidShadowSize,
                strokeText = displaySettings.titleStrokeText,
                strokeThickness = displaySettings.titleStrokeThickness,
                strokeColorInt = displaySettings.titleStrokeColor,
                strokePlacement = displaySettings.titleStrokePlacement,
                strokeCorner = displaySettings.titleStrokeCorner,
                modifier = Modifier.fillMaxWidth()
            )
        },
        songTitleContent = {
            BalancedTitleText(
                text = currentSong?.title ?: "Swipe or Tap Screen to Play",
                fontSize = songFontSize,
                lineHeight = songLineHeight,
                fontFamily = songFont,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = if (displaySettings.songBold) FontWeight.Bold else FontWeight.Normal,
                fontStyle = if (displaySettings.songItalic) FontStyle.Italic else FontStyle.Normal,
                textDecoration = if (displaySettings.songUnderline) TextDecoration.Underline else TextDecoration.None,
                textAlign = displaySettings.songAlignment.toComposeAlignment(),
                minFontSize = minFontSize.sp,
                enableMarquee = displaySettings.titleScrollLong,
                dropShadow = displaySettings.titleDropShadow,
                shadowBlur = displaySettings.titleShadowBlur,
                shadowAlpha = displaySettings.titleShadowAlpha,
                shadowColorInt = displaySettings.titleShadowColor,
                solidShadow = displaySettings.titleSolidShadow,
                solidShadowBlur = displaySettings.titleSolidShadowBlur,
                solidShadowAlpha = displaySettings.titleSolidShadowAlpha,
                solidShadowColorInt = displaySettings.titleSolidShadowColor,
                solidShadowSize = displaySettings.titleSolidShadowSize,
                strokeText = displaySettings.titleStrokeText,
                strokeThickness = displaySettings.titleStrokeThickness,
                strokeColorInt = displaySettings.titleStrokeColor,
                strokePlacement = displaySettings.titleStrokePlacement,
                strokeCorner = displaySettings.titleStrokeCorner,
                modifier = Modifier.fillMaxWidth()
            )
        },
        albumContent = {
            BalancedTitleText(
                text = currentSong?.album ?: "No Song Selected",
                fontSize = albumFontSize,
                lineHeight = albumLineHeight,
                fontFamily = albumFont,
                color = MaterialTheme.colorScheme.tertiary,
                fontWeight = if (displaySettings.albumBold) FontWeight.Bold else FontWeight.Normal,
                fontStyle = if (displaySettings.albumItalic) FontStyle.Italic else FontStyle.Normal,
                textDecoration = if (displaySettings.albumUnderline) TextDecoration.Underline else TextDecoration.None,
                textAlign = displaySettings.albumAlignment.toComposeAlignment(),
                minFontSize = minFontSize.sp,
                enableMarquee = displaySettings.titleScrollLong,
                dropShadow = displaySettings.titleDropShadow,
                shadowBlur = displaySettings.titleShadowBlur,
                shadowAlpha = displaySettings.titleShadowAlpha,
                shadowColorInt = displaySettings.titleShadowColor,
                solidShadow = displaySettings.titleSolidShadow,
                solidShadowBlur = displaySettings.titleSolidShadowBlur,
                solidShadowAlpha = displaySettings.titleSolidShadowAlpha,
                solidShadowColorInt = displaySettings.titleSolidShadowColor,
                solidShadowSize = displaySettings.titleSolidShadowSize,
                strokeText = displaySettings.titleStrokeText,
                strokeThickness = displaySettings.titleStrokeThickness,
                strokeColorInt = displaySettings.titleStrokeColor,
                strokePlacement = displaySettings.titleStrokePlacement,
                strokeCorner = displaySettings.titleStrokeCorner,
                modifier = Modifier.fillMaxWidth()
            )
        },
        modifier = modifier
            .fillMaxSize()
            .padding(
                start = startPadding,
                end = endPadding,
                top = topPadding,
                bottom = bottomPadding
            )
    )
}

@Composable
private fun PriorityTitlesLayout(
    titleOrder: List<TitleRowType>,
    verticalAlignment: TitleVerticalAlignment = TitleVerticalAlignment.TITLE,
    artistContent: @Composable () -> Unit,
    songTitleContent: @Composable () -> Unit,
    albumContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val rowContents = mapOf(
        TitleRowType.ARTIST to artistContent,
        TitleRowType.SONG to songTitleContent,
        TitleRowType.ALBUM to albumContent
    )

    val orderedContents = titleOrder.mapNotNull { rowContents[it] }

    Layout(
        contents = orderedContents,
        modifier = modifier
    ) { (firstMeasurables, secondMeasurables, thirdMeasurables), constraints ->
        val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val measurablesList = listOf(firstMeasurables, secondMeasurables, thirdMeasurables)

        // 1. Measure top title (index 0 in titleOrder) first
        val topMeasurable = measurablesList.getOrNull(0)?.firstOrNull()
        val topPlaceable = topMeasurable?.measure(looseConstraints.copy(maxHeight = (constraints.maxHeight * 0.45f).toInt()))
        val topHeight = topPlaceable?.height ?: 0

        val remainingHeight = (constraints.maxHeight - topHeight).coerceAtLeast(0)

        // 2. Measure middle title (index 1)
        val middleMeasurable = measurablesList.getOrNull(1)?.firstOrNull()
        val middleMaxHeight = (remainingHeight * 0.55f).toInt()
        val middlePlaceable = middleMeasurable?.measure(looseConstraints.copy(maxHeight = middleMaxHeight))
        val middleHeight = middlePlaceable?.height ?: 0

        // 3. Measure bottom title (index 2)
        val bottomMaxHeight = (remainingHeight - middleHeight).coerceAtLeast(0)
        val bottomMeasurable = measurablesList.getOrNull(2)?.firstOrNull()
        val bottomPlaceable = bottomMeasurable?.measure(looseConstraints.copy(maxHeight = bottomMaxHeight))

        val placeables = listOfNotNull(topPlaceable, middlePlaceable, bottomPlaceable)

        val totalHeight = constraints.maxHeight

        if (verticalAlignment == TitleVerticalAlignment.EDGES) {
            layout(constraints.maxWidth, totalHeight) {
                if (placeables.size == 3) {
                    val topP = placeables[0]
                    val middleP = placeables[1]
                    val bottomP = placeables[2]

                    topP.placeRelative(0, 0)

                    val bottomY = (totalHeight - bottomP.height).coerceAtLeast(0)
                    bottomP.placeRelative(0, bottomY)

                    val spaceBetweenTopAndBottom = (bottomY - topP.height).coerceAtLeast(0)
                    val middleY = topP.height + (spaceBetweenTopAndBottom - middleP.height) / 2
                    middleP.placeRelative(0, middleY.coerceAtLeast(0))
                } else if (placeables.size == 2) {
                    val topP = placeables[0]
                    val bottomP = placeables[1]

                    topP.placeRelative(0, 0)
                    bottomP.placeRelative(0, (totalHeight - bottomP.height).coerceAtLeast(0))
                } else if (placeables.size == 1) {
                    placeables[0].placeRelative(0, 0)
                }
            }
        } else {
            val totalContentHeight = placeables.sumOf { it.height }
            val availableSlack = (totalHeight - totalContentHeight).coerceAtLeast(0)

            val gap = (availableSlack / 4).coerceIn(0, (12 * density).toInt())
            val totalBlockHeight = totalContentHeight + (placeables.size - 1).coerceAtLeast(0) * gap
            val startY = ((totalHeight - totalBlockHeight) / 2).coerceAtLeast(0)

            layout(constraints.maxWidth, totalHeight) {
                var currentY = startY
                for (p in placeables) {
                    p.placeRelative(0, currentY)
                    currentY += p.height + gap
                }
            }
        }
    }
}

@Composable
fun PlayerAlbumArtBackground(
    song: Song?,
    displaySettings: DisplaySettings,
    themeSettings: ThemeSettings = ThemeSettings(),
    modifier: Modifier = Modifier
) {
    if (!displaySettings.showAlbumArt) return

    val context = LocalContext.current
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE

    var bitmap by remember(song?.id, song?.artworkUri) {
        mutableStateOf(song?.id?.let { AlbumArtCache.instance.get(it) })
    }

    LaunchedEffect(song?.id, song?.artworkUri, song?.contentUri) {
        if (song != null) {
            val cached = AlbumArtCache.instance.get(song.id)
            if (cached != null) {
                bitmap = cached
            } else {
                val loadedBitmap = withContext(Dispatchers.IO) {
                    loadSongArtwork(context, song)
                }
                if (loadedBitmap != null) {
                    val imgBmp = loadedBitmap.asImageBitmap()
                    AlbumArtCache.instance.put(song.id, imgBmp)
                    bitmap = imgBmp
                } else {
                    bitmap = null
                }
            }
        } else {
            bitmap = null
        }
    }

    val imgBitmap = bitmap
    val isCrampedSplitScreenBg = rememberIsCrampedSplitScreen()
    val isDocked = displaySettings.artDisplayLayout == ArtLayoutOption.DOCKED &&
            !(displaySettings.adaptiveDockedArt && isCrampedSplitScreenBg)

    if (imgBitmap != null) {
        val contentScale = when (displaySettings.albumArtScale) {
            ArtScaleOption.FILL_SCREEN -> ContentScale.Crop
            ArtScaleOption.ASPECT_FIT -> ContentScale.Fit
        }

        val imageAlignment = if (isDocked) {
            Alignment.Center
        } else if (isLandscape) {
            when (displaySettings.albumArtScale) {
                com.travelingtunes.app.core.model.ArtScaleOption.FILL_SCREEN -> {
                    when (displaySettings.artAlignmentLandscape) {
                        com.travelingtunes.app.core.model.ArtAlignmentLandscape.TOP -> Alignment.TopCenter
                        com.travelingtunes.app.core.model.ArtAlignmentLandscape.MIDDLE -> Alignment.Center
                        com.travelingtunes.app.core.model.ArtAlignmentLandscape.BOTTOM -> Alignment.BottomCenter
                        com.travelingtunes.app.core.model.ArtAlignmentLandscape.LEFT -> Alignment.CenterStart
                        com.travelingtunes.app.core.model.ArtAlignmentLandscape.CENTER -> Alignment.Center
                        com.travelingtunes.app.core.model.ArtAlignmentLandscape.RIGHT -> Alignment.CenterEnd
                    }
                }
                com.travelingtunes.app.core.model.ArtScaleOption.ASPECT_FIT -> {
                    when (displaySettings.artAlignmentLandscape) {
                        com.travelingtunes.app.core.model.ArtAlignmentLandscape.LEFT -> Alignment.CenterStart
                        com.travelingtunes.app.core.model.ArtAlignmentLandscape.CENTER -> Alignment.Center
                        com.travelingtunes.app.core.model.ArtAlignmentLandscape.RIGHT -> Alignment.CenterEnd
                        com.travelingtunes.app.core.model.ArtAlignmentLandscape.TOP -> Alignment.TopCenter
                        com.travelingtunes.app.core.model.ArtAlignmentLandscape.MIDDLE -> Alignment.Center
                        com.travelingtunes.app.core.model.ArtAlignmentLandscape.BOTTOM -> Alignment.BottomCenter
                    }
                }
            }
        } else {
            when (displaySettings.albumArtScale) {
                com.travelingtunes.app.core.model.ArtScaleOption.FILL_SCREEN -> {
                    when (displaySettings.artAlignmentPortrait) {
                        com.travelingtunes.app.core.model.ArtAlignmentPortrait.LEFT -> Alignment.CenterStart
                        com.travelingtunes.app.core.model.ArtAlignmentPortrait.CENTER -> Alignment.Center
                        com.travelingtunes.app.core.model.ArtAlignmentPortrait.RIGHT -> Alignment.CenterEnd
                        com.travelingtunes.app.core.model.ArtAlignmentPortrait.TOP -> Alignment.TopCenter
                        com.travelingtunes.app.core.model.ArtAlignmentPortrait.MIDDLE -> Alignment.Center
                        com.travelingtunes.app.core.model.ArtAlignmentPortrait.BOTTOM -> Alignment.BottomCenter
                    }
                }
                com.travelingtunes.app.core.model.ArtScaleOption.ASPECT_FIT -> {
                    when (displaySettings.artAlignmentPortrait) {
                        com.travelingtunes.app.core.model.ArtAlignmentPortrait.TOP -> Alignment.TopCenter
                        com.travelingtunes.app.core.model.ArtAlignmentPortrait.MIDDLE -> Alignment.Center
                        com.travelingtunes.app.core.model.ArtAlignmentPortrait.BOTTOM -> Alignment.BottomCenter
                        com.travelingtunes.app.core.model.ArtAlignmentPortrait.LEFT -> Alignment.CenterStart
                        com.travelingtunes.app.core.model.ArtAlignmentPortrait.CENTER -> Alignment.Center
                        com.travelingtunes.app.core.model.ArtAlignmentPortrait.RIGHT -> Alignment.CenterEnd
                    }
                }
            }
        }

        val artAlpha = if (isDocked) 1.0f else displaySettings.albumArtFade.coerceIn(0.0f, 1.0f)
        val artSaturation = if (isDocked) 1.0f else displaySettings.albumArtSaturation.coerceIn(0.0f, 1.0f)
        val artColorFilter = remember(artSaturation) {
            if (artSaturation < 0.999f) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(artSaturation) }) else null
        }
        val blendPretreatment = displaySettings.blendPretreatment
        val blendAlpha = if (isDocked) 1.0f else if (blendPretreatment) displaySettings.albumArtFade.coerceIn(0.0f, 1.0f) else 1.0f
        val blendSaturation = if (isDocked) 1.0f else if (blendPretreatment) displaySettings.albumArtSaturation.coerceIn(0.0f, 1.0f) else 1.0f
        val blendColorFilter = remember(blendSaturation) {
            if (blendSaturation < 0.999f) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(blendSaturation) }) else null
        }

        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val density = LocalDensity.current
            val containerWidthPx = with(density) { this@BoxWithConstraints.maxWidth.toPx() }
            val containerHeightPx = with(density) { this@BoxWithConstraints.maxHeight.toPx() }

            if (displaySettings.albumArtScale == ArtScaleOption.ASPECT_FIT && displaySettings.blurArtEnabled && containerWidthPx > 0f && containerHeightPx > 0f) {
                BlurredFittedArtBackground(
                    imgBitmap = imgBitmap,
                    artAlpha = blendAlpha,
                    artColorFilter = blendColorFilter,
                    blurRadiusDp = displaySettings.blurArtRadius.dp,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (displaySettings.albumArtScale == ArtScaleOption.ASPECT_FIT && displaySettings.stretchArt && containerWidthPx > 0f && containerHeightPx > 0f) {
                StretchedFittedArtBackground(
                    imgBitmap = imgBitmap,
                    imageAlignment = imageAlignment,
                    containerWidthPx = containerWidthPx,
                    containerHeightPx = containerHeightPx,
                    artAlpha = displaySettings.albumArtFade.coerceIn(0.0f, 1.0f),
                    artSaturation = displaySettings.albumArtSaturation.coerceIn(0.0f, 1.0f),
                    stretchBlendPoint = displaySettings.stretchBlendPoint,
                    stretchBlendDistance = displaySettings.stretchBlendDistance,
                    stretchSampleWidth = displaySettings.stretchSampleWidth,
                    stretchFadeEdge = displaySettings.stretchFadeEdge,
                    isPretreated = displaySettings.blendPretreatment
                )
            } else if (displaySettings.albumArtScale == ArtScaleOption.ASPECT_FIT) {
                FittedLetterboxBackground(
                    imgBitmap = imgBitmap,
                    imageAlignment = imageAlignment,
                    containerWidthPx = containerWidthPx,
                    containerHeightPx = containerHeightPx,
                    artAlpha = blendAlpha,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (displaySettings.albumArtScale == ArtScaleOption.ASPECT_FIT && displaySettings.echoArtEnabled && containerWidthPx > 0f && containerHeightPx > 0f) {
                EchoFittedArtBackground(
                    imgBitmap = imgBitmap,
                    imageAlignment = imageAlignment,
                    containerWidthPx = containerWidthPx,
                    containerHeightPx = containerHeightPx,
                    echoCount = displaySettings.echoArtCount.coerceIn(1, 5),
                    artAlpha = blendAlpha,
                    echoFadeSpread = displaySettings.echoFadeSpread,
                    echoBaseAlpha = displaySettings.echoBaseAlpha,
                    artColorFilter = blendColorFilter
                )
            }

            if (displaySettings.albumArtScale == ArtScaleOption.ASPECT_FIT && containerWidthPx > 0f && containerHeightPx > 0f) {
                val androidBmp = imgBitmap.asAndroidBitmap()
                val bmpWidth = androidBmp.width.coerceAtLeast(1)
                val bmpHeight = androidBmp.height.coerceAtLeast(1)
                val bmpAspect = bmpWidth.toFloat() / bmpHeight.toFloat()
                val containerAspect = containerWidthPx / containerHeightPx

                val fittedWidthPx: Float
                val fittedHeightPx: Float
                if (containerAspect > bmpAspect) {
                    fittedHeightPx = containerHeightPx
                    fittedWidthPx = containerHeightPx * bmpAspect
                } else {
                    fittedWidthPx = containerWidthPx
                    fittedHeightPx = containerWidthPx / bmpAspect
                }

                val fittedWidthDp = with(density) { fittedWidthPx.toDp() }
                val fittedHeightDp = with(density) { fittedHeightPx.toDp() }

                Box(
                    modifier = Modifier
                        .size(width = fittedWidthDp, height = fittedHeightDp)
                        .align(imageAlignment)
                ) {
                    Image(
                        bitmap = imgBitmap,
                        contentDescription = "Album Art Background",
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.Center,
                        colorFilter = artColorFilter,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(artAlpha)
                    )
                }
            } else {
                Image(
                    bitmap = imgBitmap,
                    contentDescription = "Album Art Background",
                    contentScale = contentScale,
                    alignment = imageAlignment,
                    colorFilter = artColorFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(artAlpha)
                )
            }
        }
    } else if (isDocked) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = "No Album Art",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(64.dp)
            )
        }
    }
}

@Composable
private fun FittedLetterboxBackground(
    imgBitmap: ImageBitmap,
    imageAlignment: Alignment,
    containerWidthPx: Float,
    containerHeightPx: Float,
    artAlpha: Float,
    modifier: Modifier = Modifier
) {
    val androidBmp = remember(imgBitmap) { imgBitmap.asAndroidBitmap() }
    if (androidBmp.isRecycled || androidBmp.width <= 0 || androidBmp.height <= 0) return

    val bmpWidth = androidBmp.width
    val bmpHeight = androidBmp.height
    val bmpAspect = bmpWidth.toFloat() / bmpHeight.toFloat()
    val containerAspect = containerWidthPx / containerHeightPx

    val density = LocalDensity.current

    val leftColor = remember(androidBmp) { Color(ArtCropFillHelper.sampleEdgeColor(androidBmp, Edge.LEFT)) }
    val rightColor = remember(androidBmp) { Color(ArtCropFillHelper.sampleEdgeColor(androidBmp, Edge.RIGHT)) }
    val topColor = remember(androidBmp) { Color(ArtCropFillHelper.sampleEdgeColor(androidBmp, Edge.TOP)) }
    val bottomColor = remember(androidBmp) { Color(ArtCropFillHelper.sampleEdgeColor(androidBmp, Edge.BOTTOM)) }

    Box(modifier = modifier.fillMaxSize().alpha(artAlpha)) {
        if (containerAspect > bmpAspect) {
            val fittedWidthPx = containerHeightPx * bmpAspect
            val extraWidthPx = containerWidthPx - fittedWidthPx

            val leftMarginPx: Float
            val rightMarginPx: Float

            when (imageAlignment) {
                Alignment.CenterStart -> {
                    leftMarginPx = 0f
                    rightMarginPx = extraWidthPx
                }
                Alignment.CenterEnd -> {
                    leftMarginPx = extraWidthPx
                    rightMarginPx = 0f
                }
                else -> {
                    leftMarginPx = extraWidthPx / 2f
                    rightMarginPx = extraWidthPx / 2f
                }
            }

            if (leftMarginPx > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(with(density) { leftMarginPx.toDp() })
                        .align(Alignment.CenterStart)
                        .background(leftColor)
                )
            }

            if (rightMarginPx > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(with(density) { rightMarginPx.toDp() })
                        .align(Alignment.CenterEnd)
                        .background(rightColor)
                )
            }
        } else if (containerAspect < bmpAspect) {
            val fittedHeightPx = containerWidthPx / bmpAspect
            val extraHeightPx = containerHeightPx - fittedHeightPx

            val topMarginPx: Float
            val bottomMarginPx: Float

            when (imageAlignment) {
                Alignment.TopCenter -> {
                    topMarginPx = 0f
                    bottomMarginPx = extraHeightPx
                }
                Alignment.BottomCenter -> {
                    topMarginPx = extraHeightPx
                    bottomMarginPx = 0f
                }
                else -> {
                    topMarginPx = extraHeightPx / 2f
                    bottomMarginPx = extraHeightPx / 2f
                }
            }

            if (topMarginPx > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(with(density) { topMarginPx.toDp() })
                        .align(Alignment.TopCenter)
                        .background(topColor)
                )
            }

            if (bottomMarginPx > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(with(density) { bottomMarginPx.toDp() })
                        .align(Alignment.BottomCenter)
                        .background(bottomColor)
                )
            }
        }
    }
}

@Composable
private fun StretchSliceWithGradients(
    bitmap: ImageBitmap,
    isVerticalGradient: Boolean,
    isSeamAtStart: Boolean,
    targetFade: Float,
    targetSat: Float,
    stretchBlendPoint: Float,
    stretchBlendDistance: Float,
    isPretreated: Boolean = false,
    stretchFadeEdge: Boolean = false,
    modifier: Modifier = Modifier
) {
    val d = stretchBlendDistance.coerceIn(0.001f, 0.50f)
    val p = stretchBlendPoint.coerceIn(d, 1.0f)

    val sStart = d
    val sMid = (p - d).coerceAtLeast(sStart)
    val sEnd = p

    val targetSatColorFilter = remember(targetSat) {
        if (targetSat < 0.999f) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(targetSat) }) else null
    }

    val alphaStops = if (!stretchFadeEdge) {
        if (isPretreated) {
            arrayOf(
                0.0f to Color.Black.copy(alpha = targetFade),
                1.0f to Color.Black.copy(alpha = targetFade)
            )
        } else {
            if (isSeamAtStart) {
                arrayOf(
                    0.0f to Color.Black.copy(alpha = 1.0f),
                    sStart to Color.Black.copy(alpha = targetFade),
                    1.0f to Color.Black.copy(alpha = targetFade)
                )
            } else {
                arrayOf(
                    0.0f to Color.Black.copy(alpha = targetFade),
                    (1.0f - sStart).coerceIn(0.0f, 1.0f) to Color.Black.copy(alpha = targetFade),
                    1.0f to Color.Black.copy(alpha = 1.0f)
                )
            }
        }
    } else {
        if (isPretreated) {
            if (isSeamAtStart) {
                arrayOf(
                    0.0f to Color.Black.copy(alpha = targetFade),
                    sMid to Color.Black.copy(alpha = targetFade),
                    sEnd to Color.Black.copy(alpha = 0.0f),
                    1.0f to Color.Black.copy(alpha = 0.0f)
                )
            } else {
                arrayOf(
                    0.0f to Color.Black.copy(alpha = 0.0f),
                    (1.0f - sEnd).coerceIn(0.0f, 1.0f) to Color.Black.copy(alpha = 0.0f),
                    (1.0f - sMid).coerceIn(0.0f, 1.0f) to Color.Black.copy(alpha = targetFade),
                    1.0f to Color.Black.copy(alpha = targetFade)
                )
            }
        } else {
            if (isSeamAtStart) {
                arrayOf(
                    0.0f to Color.Black.copy(alpha = 1.0f),
                    sStart to Color.Black.copy(alpha = targetFade),
                    sMid to Color.Black.copy(alpha = targetFade),
                    sEnd to Color.Black.copy(alpha = 0.0f),
                    1.0f to Color.Black.copy(alpha = 0.0f)
                )
            } else {
                arrayOf(
                    0.0f to Color.Black.copy(alpha = 0.0f),
                    (1.0f - sEnd).coerceIn(0.0f, 1.0f) to Color.Black.copy(alpha = 0.0f),
                    (1.0f - sMid).coerceIn(0.0f, 1.0f) to Color.Black.copy(alpha = targetFade),
                    (1.0f - sStart).coerceIn(0.0f, 1.0f) to Color.Black.copy(alpha = targetFade),
                    1.0f to Color.Black.copy(alpha = 1.0f)
                )
            }
        }
    }

    val showSatOverlay = (stretchFadeEdge && !isPretreated && targetSat < 0.999f)

    val satOverlayStops = if (isSeamAtStart) {
        arrayOf(
            0.0f to Color.Black.copy(alpha = 1.0f),
            sStart to Color.Black.copy(alpha = 0.0f),
            1.0f to Color.Black.copy(alpha = 0.0f)
        )
    } else {
        arrayOf(
            0.0f to Color.Black.copy(alpha = 0.0f),
            (1.0f - sStart).coerceIn(0.0f, 1.0f) to Color.Black.copy(alpha = 0.0f),
            1.0f to Color.Black.copy(alpha = 1.0f)
        )
    }

    val alphaBrush = if (isVerticalGradient) Brush.verticalGradient(colorStops = alphaStops) else Brush.horizontalGradient(colorStops = alphaStops)
    val satOverlayBrush = if (isVerticalGradient) Brush.verticalGradient(colorStops = satOverlayStops) else Brush.horizontalGradient(colorStops = satOverlayStops)

    Box(
        modifier = modifier
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                drawRect(brush = alphaBrush, blendMode = BlendMode.DstIn)
            }
    ) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            colorFilter = targetSatColorFilter,
            modifier = Modifier.fillMaxSize()
        )

        if (showSatOverlay) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                colorFilter = null,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        drawRect(brush = satOverlayBrush, blendMode = BlendMode.DstIn)
                    }
            )
        }
    }
}

@Composable
private fun StretchedFittedArtBackground(
    imgBitmap: ImageBitmap,
    imageAlignment: Alignment,
    containerWidthPx: Float,
    containerHeightPx: Float,
    artAlpha: Float,
    artSaturation: Float = 1.0f,
    stretchBlendPoint: Float = 0.90f,
    stretchBlendDistance: Float = 0.10f,
    stretchSampleWidth: Int = 2,
    stretchFadeEdge: Boolean = false,
    isPretreated: Boolean = true
) {
    val androidBmp = remember(imgBitmap) { imgBitmap.asAndroidBitmap() }
    if (androidBmp.isRecycled) return
    val bmpWidth = androidBmp.width
    val bmpHeight = androidBmp.height

    if (bmpWidth <= 0 || bmpHeight <= 0) return

    val bmpAspect = bmpWidth.toFloat() / bmpHeight.toFloat()
    val containerAspect = containerWidthPx / containerHeightPx

    val leftEdgeBmp = remember(androidBmp, stretchSampleWidth) {
        try {
            ArtCropFillHelper.extractSmoothedEdgeSlice(androidBmp, Edge.LEFT, stripWidth = stretchSampleWidth).asImageBitmap()
        } catch (e: Exception) { null }
    }
    val rightEdgeBmp = remember(androidBmp, stretchSampleWidth) {
        try {
            ArtCropFillHelper.extractSmoothedEdgeSlice(androidBmp, Edge.RIGHT, stripWidth = stretchSampleWidth).asImageBitmap()
        } catch (e: Exception) { null }
    }
    val topEdgeBmp = remember(androidBmp, stretchSampleWidth) {
        try {
            ArtCropFillHelper.extractSmoothedEdgeSlice(androidBmp, Edge.TOP, stripWidth = stretchSampleWidth).asImageBitmap()
        } catch (e: Exception) { null }
    }
    val bottomEdgeBmp = remember(androidBmp, stretchSampleWidth) {
        try {
            ArtCropFillHelper.extractSmoothedEdgeSlice(androidBmp, Edge.BOTTOM, stripWidth = stretchSampleWidth).asImageBitmap()
        } catch (e: Exception) { null }
    }

    val density = LocalDensity.current

    Box(modifier = Modifier.fillMaxSize()) {
        if (containerAspect > bmpAspect) {
            val fittedWidthPx = containerHeightPx * bmpAspect
            val extraWidthPx = containerWidthPx - fittedWidthPx

            val isStart = imageAlignment == Alignment.TopStart || imageAlignment == Alignment.CenterStart || imageAlignment == Alignment.BottomStart
            val isEnd = imageAlignment == Alignment.TopEnd || imageAlignment == Alignment.CenterEnd || imageAlignment == Alignment.BottomEnd

            val (leftMarginPx, rightMarginPx) = when {
                isStart -> 0f to extraWidthPx
                isEnd -> extraWidthPx to 0f
                else -> (extraWidthPx / 2f) to (extraWidthPx / 2f)
            }

            if (leftMarginPx > 0f && leftEdgeBmp != null) {
                StretchSliceWithGradients(
                    bitmap = leftEdgeBmp,
                    isVerticalGradient = false,
                    isSeamAtStart = false,
                    targetFade = artAlpha,
                    targetSat = artSaturation,
                    stretchBlendPoint = stretchBlendPoint,
                    stretchBlendDistance = stretchBlendDistance,
                    isPretreated = isPretreated,
                    stretchFadeEdge = stretchFadeEdge,
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(with(density) { leftMarginPx.toDp() })
                        .align(Alignment.CenterStart)
                )
            }

            if (rightMarginPx > 0f && rightEdgeBmp != null) {
                StretchSliceWithGradients(
                    bitmap = rightEdgeBmp,
                    isVerticalGradient = false,
                    isSeamAtStart = true,
                    targetFade = artAlpha,
                    targetSat = artSaturation,
                    stretchBlendPoint = stretchBlendPoint,
                    stretchBlendDistance = stretchBlendDistance,
                    isPretreated = isPretreated,
                    stretchFadeEdge = stretchFadeEdge,
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(with(density) { rightMarginPx.toDp() })
                        .align(Alignment.CenterEnd)
                )
            }
        } else if (containerAspect < bmpAspect) {
            val fittedHeightPx = containerWidthPx / bmpAspect
            val extraHeightPx = containerHeightPx - fittedHeightPx

            val isTop = imageAlignment == Alignment.TopStart || imageAlignment == Alignment.TopCenter || imageAlignment == Alignment.TopEnd
            val isBottom = imageAlignment == Alignment.BottomStart || imageAlignment == Alignment.BottomCenter || imageAlignment == Alignment.BottomEnd

            val (topMarginPx, bottomMarginPx) = when {
                isTop -> 0f to extraHeightPx
                isBottom -> extraHeightPx to 0f
                else -> (extraHeightPx / 2f) to (extraHeightPx / 2f)
            }

            if (topMarginPx > 0f && topEdgeBmp != null) {
                StretchSliceWithGradients(
                    bitmap = topEdgeBmp,
                    isVerticalGradient = true,
                    isSeamAtStart = false,
                    targetFade = artAlpha,
                    targetSat = artSaturation,
                    stretchBlendPoint = stretchBlendPoint,
                    stretchBlendDistance = stretchBlendDistance,
                    isPretreated = isPretreated,
                    stretchFadeEdge = stretchFadeEdge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(with(density) { topMarginPx.toDp() })
                        .align(Alignment.TopCenter)
                )
            }

            if (bottomMarginPx > 0f && bottomEdgeBmp != null) {
                StretchSliceWithGradients(
                    bitmap = bottomEdgeBmp,
                    isVerticalGradient = true,
                    isSeamAtStart = true,
                    targetFade = artAlpha,
                    targetSat = artSaturation,
                    stretchBlendPoint = stretchBlendPoint,
                    stretchBlendDistance = stretchBlendDistance,
                    isPretreated = isPretreated,
                    stretchFadeEdge = stretchFadeEdge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(with(density) { bottomMarginPx.toDp() })
                        .align(Alignment.BottomCenter)
                )
            }
        }
    }
}

@Composable
private fun EchoFittedArtBackground(
    imgBitmap: ImageBitmap,
    imageAlignment: Alignment,
    containerWidthPx: Float,
    containerHeightPx: Float,
    echoCount: Int,
    artAlpha: Float,
    echoFadeSpread: Float = 0.45f,
    echoBaseAlpha: Float = 0.70f,
    artColorFilter: ColorFilter? = null
) {
    val androidBmp = remember(imgBitmap) { imgBitmap.asAndroidBitmap() }
    if (androidBmp.isRecycled) return
    val bmpWidth = androidBmp.width
    val bmpHeight = androidBmp.height
    if (bmpWidth <= 0 || bmpHeight <= 0) return

    val bmpAspect = bmpWidth.toFloat() / bmpHeight.toFloat()
    val containerAspect = containerWidthPx / containerHeightPx

    val fittedWidthPx: Float
    val fittedHeightPx: Float

    if (containerAspect > bmpAspect) {
        fittedHeightPx = containerHeightPx
        fittedWidthPx = containerHeightPx * bmpAspect
    } else {
        fittedWidthPx = containerWidthPx
        fittedHeightPx = containerWidthPx / bmpAspect
    }

    val density = LocalDensity.current
    val N = echoCount.coerceAtLeast(1)
    val spread = echoFadeSpread.coerceIn(0.10f, 1.0f)
    val baseOpacity = echoBaseAlpha.coerceIn(0.10f, 1.0f)

    Box(modifier = Modifier.fillMaxSize()) {
        for (k in N downTo 1) {
            val fraction = k.toFloat() / (N + 1.0f)
            val echoWidthPx = fittedWidthPx + fraction * (containerWidthPx - fittedWidthPx)
            val echoHeightPx = fittedHeightPx + fraction * (containerHeightPx - fittedHeightPx)

            val echoWidthDp = with(density) { echoWidthPx.toDp() }
            val echoHeightDp = with(density) { echoHeightPx.toDp() }

            val echoAlpha = (artAlpha * (1.0f - fraction * 0.40f) * baseOpacity).coerceIn(0.05f, 1.0f)

            Box(
                modifier = Modifier
                    .size(width = echoWidthDp, height = echoHeightDp)
                    .align(imageAlignment)
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        val hFade = size.width * spread * 0.5f
                        val vFade = size.height * spread * 0.5f
                        if (hFade > 0f) {
                            val s1 = (hFade / size.width).coerceIn(0.01f, 0.45f)
                            val s2 = s1 * 0.5f
                            val s3 = 1.0f - s1
                            val s4 = 1.0f - s2
                            val hBrush = Brush.horizontalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Black.copy(alpha = 0.0f),
                                    s2 to Color.Black.copy(alpha = 0.35f),
                                    s1 to Color.Black.copy(alpha = 1.0f),
                                    s3 to Color.Black.copy(alpha = 1.0f),
                                    s4 to Color.Black.copy(alpha = 0.35f),
                                    1.0f to Color.Black.copy(alpha = 0.0f)
                                )
                            )
                            drawRect(brush = hBrush, blendMode = BlendMode.DstIn)
                        }
                        if (vFade > 0f) {
                            val v1 = (vFade / size.height).coerceIn(0.01f, 0.45f)
                            val v2 = v1 * 0.5f
                            val v3 = 1.0f - v1
                            val v4 = 1.0f - v2
                            val vBrush = Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Black.copy(alpha = 0.0f),
                                    v2 to Color.Black.copy(alpha = 0.35f),
                                    v1 to Color.Black.copy(alpha = 1.0f),
                                    v3 to Color.Black.copy(alpha = 1.0f),
                                    v4 to Color.Black.copy(alpha = 0.35f),
                                    1.0f to Color.Black.copy(alpha = 0.0f)
                                )
                            )
                            drawRect(brush = vBrush, blendMode = BlendMode.DstIn)
                        }
                    }
            ) {
                Image(
                    bitmap = imgBitmap,
                    contentDescription = "Echo Art Background $k",
                    contentScale = ContentScale.Crop,
                    alignment = imageAlignment,
                    colorFilter = artColorFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(echoAlpha)
                )
            }
        }
    }
}

@Composable
private fun DockedEchoArtBackground(
    song: Song?,
    dockEdge: DockAdjacentEdge,
    echoCount: Int,
    albumArtFade: Float,
    echoFadeSpread: Float = 0.45f,
    echoBaseAlpha: Float = 0.70f,
    albumArtSaturation: Float = 1.0f,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var bitmap by remember(song?.id, song?.artworkUri) {
        mutableStateOf<android.graphics.Bitmap?>(
            song?.id?.let { AlbumArtCache.instance.get(it)?.asAndroidBitmap() }
        )
    }

    LaunchedEffect(song?.id, song?.artworkUri) {
        if (song != null) {
            val cached = AlbumArtCache.instance.get(song.id)
            if (cached != null) {
                bitmap = cached.asAndroidBitmap()
            } else {
                val loadedBitmap = kotlinx.coroutines.withContext(Dispatchers.IO) {
                    loadSongArtwork(context, song)
                }
                if (loadedBitmap != null) {
                    val imgBmp = loadedBitmap.asImageBitmap()
                    AlbumArtCache.instance.put(song.id, imgBmp)
                    bitmap = loadedBitmap
                } else {
                    bitmap = null
                }
            }
        } else {
            bitmap = null
        }
    }

    val imgBitmap = remember(bitmap) {
        bitmap?.takeIf { !it.isRecycled }?.asImageBitmap()
    } ?: return

    val N = echoCount.coerceAtLeast(1)
    val baseAlpha = (albumArtFade * echoBaseAlpha).coerceIn(0.05f, 1.0f)
    val spread = echoFadeSpread.coerceIn(0.10f, 1.0f)
    val targetSat = albumArtSaturation.coerceIn(0.0f, 1.0f)
    val echoColorFilter = remember(targetSat) {
        if (targetSat < 0.999f) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(targetSat) }) else null
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val widthPx = with(density) { this@BoxWithConstraints.maxWidth.toPx() }
        val heightPx = with(density) { this@BoxWithConstraints.maxHeight.toPx() }

        for (k in N downTo 1) {
            val fraction = k.toFloat() / (N + 1.0f)
            val echoAlpha = (baseAlpha * (1.0f - fraction * 0.45f) * 0.75f).coerceIn(0.05f, 1.0f)

            val echoMod = when (dockEdge) {
                DockAdjacentEdge.LEFT -> {
                    Modifier
                        .fillMaxHeight()
                        .width(with(density) { (widthPx * fraction).toDp() })
                        .align(Alignment.CenterStart)
                }
                DockAdjacentEdge.RIGHT -> {
                    Modifier
                        .fillMaxHeight()
                        .width(with(density) { (widthPx * fraction).toDp() })
                        .align(Alignment.CenterEnd)
                }
                DockAdjacentEdge.TOP -> {
                    Modifier
                        .fillMaxWidth()
                        .height(with(density) { (heightPx * fraction).toDp() })
                        .align(Alignment.TopCenter)
                }
                DockAdjacentEdge.BOTTOM -> {
                    Modifier
                        .fillMaxWidth()
                        .height(with(density) { (heightPx * fraction).toDp() })
                        .align(Alignment.BottomCenter)
                }
            }

            Box(
                modifier = echoMod
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        val lengthPx = if (dockEdge == DockAdjacentEdge.LEFT || dockEdge == DockAdjacentEdge.RIGHT) size.width else size.height
                        val fadeLength = (lengthPx * spread * 0.5f).coerceAtLeast(10f)

                        val brush = when (dockEdge) {
                            DockAdjacentEdge.LEFT -> {
                                val s1 = ((size.width - fadeLength) / size.width).coerceIn(0.1f, 0.95f)
                                val s2 = s1 + (1.0f - s1) * 0.5f
                                Brush.horizontalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color.Black.copy(alpha = 1.0f),
                                        s1 to Color.Black.copy(alpha = 1.0f),
                                        s2 to Color.Black.copy(alpha = 0.40f),
                                        1.0f to Color.Black.copy(alpha = 0.0f)
                                    )
                                )
                            }
                            DockAdjacentEdge.RIGHT -> {
                                val s1 = (fadeLength / size.width).coerceIn(0.05f, 0.9f)
                                val s2 = s1 * 0.5f
                                Brush.horizontalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color.Black.copy(alpha = 0.0f),
                                        s2 to Color.Black.copy(alpha = 0.40f),
                                        s1 to Color.Black.copy(alpha = 1.0f),
                                        1.0f to Color.Black.copy(alpha = 1.0f)
                                    )
                                )
                            }
                            DockAdjacentEdge.TOP -> {
                                val s1 = ((size.height - fadeLength) / size.height).coerceIn(0.1f, 0.95f)
                                val s2 = s1 + (1.0f - s1) * 0.5f
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color.Black.copy(alpha = 1.0f),
                                        s1 to Color.Black.copy(alpha = 1.0f),
                                        s2 to Color.Black.copy(alpha = 0.40f),
                                        1.0f to Color.Black.copy(alpha = 0.0f)
                                    )
                                )
                            }
                            DockAdjacentEdge.BOTTOM -> {
                                val s1 = (fadeLength / size.height).coerceIn(0.05f, 0.9f)
                                val s2 = s1 * 0.5f
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color.Black.copy(alpha = 0.0f),
                                        s2 to Color.Black.copy(alpha = 0.40f),
                                        s1 to Color.Black.copy(alpha = 1.0f),
                                        1.0f to Color.Black.copy(alpha = 1.0f)
                                    )
                                )
                            }
                        }
                        drawRect(brush = brush, blendMode = BlendMode.DstIn)
                    }
            ) {
                Image(
                    bitmap = imgBitmap,
                    contentDescription = "Docked Echo Art $k",
                    contentScale = ContentScale.Crop,
                    colorFilter = echoColorFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(echoAlpha)
                )
            }
        }
    }
}

@Composable
private fun BlurredFittedArtBackground(
    imgBitmap: ImageBitmap,
    artAlpha: Float,
    artColorFilter: ColorFilter? = null,
    blurRadiusDp: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    val androidBmp = imgBitmap.asAndroidBitmap()
    if (androidBmp.isRecycled) return
    val miniBmp = remember(androidBmp) {
        try {
            android.graphics.Bitmap.createScaledBitmap(androidBmp, 24, 24, true).asImageBitmap()
        } catch (_: Exception) { null }
    } ?: return

    Image(
        bitmap = miniBmp,
        contentDescription = "Blurred Fitted Background",
        contentScale = ContentScale.Crop,
        colorFilter = artColorFilter,
        alpha = (artAlpha * 0.75f).coerceIn(0f, 1f),
        modifier = modifier
            .fillMaxSize()
            .blur(blurRadiusDp.coerceAtLeast(1.dp))
    )
}

fun Modifier.hudDropShadow(
    enabled: Boolean,
    blurDp: Dp,
    alpha: Float,
    colorInt: Int,
    themePrimary: Color,
    shape: Shape = RectangleShape
): Modifier = if (!enabled || alpha <= 0f) this else this.drawBehind {
    val blurPx = blurDp.toPx()
    val shadowColor = when (colorInt) {
        0 -> Color.Black
        -1 -> themePrimary
        else -> Color(colorInt)
    }
    val alphaColor = shadowColor.copy(alpha = alpha.coerceIn(0f, 1f))

    if (blurPx > 0f) {
        val frameworkPaint = Paint().asFrameworkPaint().apply {
            isAntiAlias = true
            color = alphaColor.toArgb()
            maskFilter = android.graphics.BlurMaskFilter(blurPx, android.graphics.BlurMaskFilter.Blur.NORMAL)
        }
        drawIntoCanvas { canvas ->
            val outline = shape.createOutline(size, layoutDirection, this)
            when (outline) {
                is Outline.Rectangle -> {
                    canvas.nativeCanvas.drawRect(
                        outline.rect.toAndroidRectF(),
                        frameworkPaint
                    )
                }
                is Outline.Rounded -> {
                    canvas.nativeCanvas.drawRoundRect(
                        outline.bounds.toAndroidRectF(),
                        outline.roundRect.topRightCornerRadius.x,
                        outline.roundRect.topRightCornerRadius.y,
                        frameworkPaint
                    )
                }
                is Outline.Generic -> {
                    canvas.nativeCanvas.drawPath(
                        outline.path.asAndroidPath(),
                        frameworkPaint
                    )
                }
            }
        }
    } else {
        drawRect(alphaColor)
    }
}

@Composable
fun VolumeHudOverlay(
    volumeRatio: Float = 0.5f,
    displaySettings: DisplaySettings,
    themeSettings: ThemeSettings = ThemeSettings(),
    modifier: Modifier = Modifier,
    volumeRatioProvider: (() -> Float)? = null
) {
    if (displaySettings.hudType == HudTypeOption.NONE || themeSettings.currentThemeName.equals("Mondrian", ignoreCase = true)) return

    var isVisible by remember { mutableStateOf(displaySettings.volumeAlwaysOn) }
    val volVal = volumeRatioProvider?.invoke() ?: volumeRatio

    LaunchedEffect(volVal, displaySettings.volumeAlwaysOn) {
        if (displaySettings.volumeAlwaysOn) {
            isVisible = true
        } else {
            isVisible = true
            delay(2000L)
            isVisible = false
        }
    }

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(animationSpec = tween(150)),
        exit = fadeOut(animationSpec = tween(300))
    ) {
        val isMondrian = themeSettings.currentThemeName.equals("Mondrian", ignoreCase = true)
        val primaryColor = if (isMondrian) Color.Black else MaterialTheme.colorScheme.primary
        val lineThicknessDp = displaySettings.hudLineThickness.dp

        val shape = if (themeSettings.isRounded) RoundedCornerShape(lineThicknessDp / 2f) else RectangleShape
        val glassModifier = if (themeSettings.isGlass) {
            Modifier.border(1.dp, Color.White.copy(alpha = 0.45f), shape)
        } else Modifier

        Box(modifier = modifier.fillMaxSize()) {
            val lineThicknessPx = with(LocalDensity.current) { lineThicknessDp.toPx() }
            val currentRatio = (volumeRatioProvider?.invoke() ?: volumeRatio).coerceIn(0.01f, 1f)

            when (displaySettings.hudType) {
                HudTypeOption.EDGE_HUD -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Track background line
                        Box(
                            modifier = Modifier
                                .width(lineThicknessDp)
                                .fillMaxHeight()
                                .align(Alignment.BottomEnd)
                                .hudDropShadow(
                                    enabled = displaySettings.hudDropShadow,
                                    blurDp = displaySettings.hudShadowBlur.dp,
                                    alpha = displaySettings.hudShadowAlpha,
                                    colorInt = displaySettings.hudShadowColor,
                                    themePrimary = primaryColor,
                                    shape = shape
                                )
                                .clip(shape)
                                .background(primaryColor.copy(alpha = 0.12f))
                        )
                        // Active volume edge bar
                        Box(
                            modifier = Modifier
                                .width(lineThicknessDp)
                                .fillMaxHeight()
                                .align(Alignment.BottomEnd)
                                .graphicsLayer {
                                    scaleY = currentRatio
                                    transformOrigin = TransformOrigin(0.5f, 1.0f)
                                }
                                .clip(shape)
                                .background(
                                    if (isMondrian) Color.Black
                                    else if (themeSettings.isGlass) primaryColor.copy(alpha = 0.50f)
                                    else primaryColor.copy(alpha = 0.75f)
                                )
                                .then(glassModifier)
                        )
                    }
                }
                HudTypeOption.NUMBER -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (themeSettings.isRounded) Modifier.padding(horizontal = 12.dp) else Modifier)
                            .graphicsLayer {
                                translationY = (size.height - lineThicknessPx) * (1f - currentRatio)
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(lineThicknessDp)
                                .hudDropShadow(
                                    enabled = displaySettings.hudDropShadow,
                                    blurDp = displaySettings.hudShadowBlur.dp,
                                    alpha = displaySettings.hudShadowAlpha,
                                    colorInt = displaySettings.hudShadowColor,
                                    themePrimary = primaryColor,
                                    shape = shape
                                )
                                .clip(shape)
                                .background(
                                    if (isMondrian) Color.Black
                                    else if (themeSettings.isGlass) primaryColor.copy(alpha = 0.60f)
                                    else primaryColor.copy(alpha = 0.85f)
                                )
                                .then(glassModifier)
                        )
                    }
                }
                HudTypeOption.BAR_VOLUME -> {
                    val barShape = if (themeSettings.isRounded) RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp) else RectangleShape
                    val barGlassModifier = if (themeSettings.isGlass) {
                        Modifier.border(1.dp, Color.White.copy(alpha = 0.35f), barShape)
                    } else Modifier
                    val barPadding = if (themeSettings.isRounded) Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp) else Modifier

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .then(barPadding)
                            .hudDropShadow(
                                enabled = displaySettings.hudDropShadow,
                                blurDp = displaySettings.hudShadowBlur.dp,
                                alpha = displaySettings.hudShadowAlpha,
                                colorInt = displaySettings.hudShadowColor,
                                themePrimary = primaryColor,
                                shape = barShape
                            )
                    ) {
                        // Track background container
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(barShape)
                                .background(
                                    if (isMondrian) Color.Black.copy(alpha = 0.08f)
                                    else primaryColor.copy(alpha = 0.06f)
                                )
                        )
                        // Volume fill bar
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleY = currentRatio
                                    transformOrigin = TransformOrigin(0.5f, 1.0f)
                                }
                                .clip(barShape)
                                .background(
                                    if (isMondrian) Color.Black
                                    else if (themeSettings.isGlass) primaryColor.copy(alpha = 0.35f)
                                    else primaryColor.copy(alpha = 0.30f)
                                )
                                .then(barGlassModifier)
                        )
                        // Bright top indicator cap line across top edge of volume level
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    translationY = (1f - currentRatio) * size.height
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isMondrian) Color.Black
                                        else MaterialTheme.colorScheme.primary
                                    )
                            )
                        }
                    }
                }
                HudTypeOption.NONE -> {}
            }
        }
    }
}

@Composable
fun ProgressHudOverlay(
    currentPositionMs: Long = 0L,
    durationMs: Long = 0L,
    displaySettings: DisplaySettings,
    themeSettings: ThemeSettings = ThemeSettings(),
    modifier: Modifier = Modifier,
    currentPositionMsProvider: (() -> Long)? = null,
    durationMsProvider: (() -> Long)? = null
) {
    val durVal = durationMsProvider?.invoke() ?: durationMs
    if (displaySettings.scrubHudType == ScrubHudTypeOption.NONE || durVal <= 0L || themeSettings.currentThemeName.equals("Mondrian", ignoreCase = true)) return

    val isMondrian = themeSettings.currentThemeName.equals("Mondrian", ignoreCase = true)
    val primaryColor = if (isMondrian) Color.Black else MaterialTheme.colorScheme.primary
    val lineThicknessDp = displaySettings.hudLineThickness.dp

    val shape = if (themeSettings.isRounded) RoundedCornerShape(lineThicknessDp / 2f) else RectangleShape
    val glassModifier = if (themeSettings.isGlass) {
        Modifier.border(1.dp, Color.White.copy(alpha = 0.45f), shape)
    } else Modifier
    val roundedPadding = if (themeSettings.isRounded) Modifier.padding(horizontal = 12.dp, vertical = 8.dp) else Modifier

    when (displaySettings.scrubHudType) {
        ScrubHudTypeOption.EDGE_HUD -> {
            Box(
                modifier = modifier
                    .then(roundedPadding)
                    .fillMaxWidth()
                    .height(lineThicknessDp)
                    .hudDropShadow(
                        enabled = displaySettings.hudDropShadow,
                        blurDp = displaySettings.hudShadowBlur.dp,
                        alpha = displaySettings.hudShadowAlpha,
                        colorInt = displaySettings.hudShadowColor,
                        themePrimary = primaryColor,
                        shape = shape
                    )
                    .clip(shape)
                    .background(
                        if (isMondrian) Color.Black.copy(alpha = 0.20f)
                        else if (themeSettings.isGlass) primaryColor.copy(alpha = 0.15f)
                        else primaryColor.copy(alpha = 0.15f)
                    )
                    .then(glassModifier)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth()
                        .graphicsLayer {
                            val d = durationMsProvider?.invoke() ?: durationMs
                            val p = currentPositionMsProvider?.invoke() ?: currentPositionMs
                            val ratio = if (d > 0L) (p.toFloat() / d.toFloat()).coerceIn(0f, 1f) else 0f
                            scaleX = ratio
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                        .clip(shape)
                        .background(
                            if (isMondrian) Color.Black
                            else if (themeSettings.isGlass) primaryColor.copy(alpha = 0.50f)
                            else primaryColor.copy(alpha = 0.85f)
                        )
                )
            }
        }
        ScrubHudTypeOption.POPUP -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val d = durationMsProvider?.invoke() ?: durationMs
                        val p = currentPositionMsProvider?.invoke() ?: currentPositionMs
                        val ratio = if (d > 0L) (p.toFloat() / d.toFloat()).coerceIn(0f, 1f) else 0f
                        val lineThicknessPx = with(density) { lineThicknessDp.toPx() }
                        translationX = (size.width - lineThicknessPx) * ratio
                    }
            ) {
                Box(
                    modifier = Modifier
                        .then(if (themeSettings.isRounded) Modifier.padding(vertical = 12.dp) else Modifier)
                        .fillMaxHeight()
                        .width(lineThicknessDp)
                        .hudDropShadow(
                            enabled = displaySettings.hudDropShadow,
                            blurDp = displaySettings.hudShadowBlur.dp,
                            alpha = displaySettings.hudShadowAlpha,
                            colorInt = displaySettings.hudShadowColor,
                            themePrimary = primaryColor,
                            shape = shape
                        )
                        .clip(shape)
                        .background(
                            if (isMondrian) Color.Black
                            else if (themeSettings.isGlass) primaryColor.copy(alpha = 0.50f)
                            else primaryColor.copy(alpha = 0.85f)
                        )
                        .then(glassModifier)
                )
            }
        }
        ScrubHudTypeOption.BAR_PROGRESS -> {
            Box(
                modifier = modifier
                    .fillMaxHeight()
                    .fillMaxWidth()
                    .hudDropShadow(
                        enabled = displaySettings.hudDropShadow,
                        blurDp = displaySettings.hudShadowBlur.dp,
                        alpha = displaySettings.hudShadowAlpha,
                        colorInt = displaySettings.hudShadowColor,
                        themePrimary = primaryColor,
                        shape = RectangleShape
                    )
                    .graphicsLayer {
                        val d = durationMsProvider?.invoke() ?: durationMs
                        val p = currentPositionMsProvider?.invoke() ?: currentPositionMs
                        val ratio = if (d > 0L) (p.toFloat() / d.toFloat()).coerceIn(0f, 1f) else 0f
                        scaleX = ratio
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    }
                    .background(
                        if (isMondrian) Color.Black
                        else primaryColor.copy(alpha = 0.15f)
                    )
            )
        }
        ScrubHudTypeOption.NONE -> {}
    }
}

private fun handleGestureAction(
    action: GestureAction,
    trigger: GestureTrigger? = null,
    touchOffset: Offset = Offset.Unspecified,
    playbackManager: PlaybackManager,
    musicScanner: MusicScanner? = null,
    musicDatabase: MusicDatabase? = null,
    coroutineScope: kotlinx.coroutines.CoroutineScope? = null,
    context: android.content.Context? = null,
    onEditTags: ((List<Song>) -> Unit)? = null,
    onOpenSongPicker: (SlideDirection) -> Unit,
    onOpenSongPickerWithFilter: ((SlideDirection, PickerCategory, String?, String?) -> Unit)? = null,
    onOpenQueue: (SlideDirection) -> Unit = {},
    onOpenSettings: (SlideDirection) -> Unit,
    onOpenQuickStart: () -> Unit,
    onOpenProfilePicker: () -> Unit = {},
    onOpenShareTunes: (() -> Unit)? = null,
    onOpenEditTagsChoice: (() -> Unit)? = null,
    onOpenAlbumCrossfeed: (() -> Unit)? = null,
    onOpenDownloadedArtBrowser: (() -> Unit)? = null,
    onOpenRadialMenu: ((GestureTrigger, Offset) -> Unit)? = null,
    settingsDataStore: SettingsDataStore? = null,
    gestureBindings: Map<GestureTrigger, GestureBinding>? = null,
    radialSlotIndex: Int? = null,
    overrideOtherOptionKey: String? = null,
    pagerState: androidx.compose.foundation.pager.PagerState? = null,
    pageCount: Int = 0
) {
    val direction = trigger?.getSlideDirection() ?: SlideDirection.BOTTOM
    when (action) {
        GestureAction.PLAY_PAUSE -> playbackManager.togglePlayPause()
        GestureAction.PLAY -> playbackManager.play()
        GestureAction.PAUSE -> playbackManager.pause()
        GestureAction.NEXT -> {
            playbackManager.next()
        }
        GestureAction.PREVIOUS, GestureAction.RESTART_PREVIOUS -> {
            playbackManager.previous()
        }
        GestureAction.RESTART -> playbackManager.restart()
        GestureAction.FAST_FORWARD -> playbackManager.fastForward()
        GestureAction.REWIND -> playbackManager.rewind()
        GestureAction.VOLUME_UP -> playbackManager.increaseVolume()
        GestureAction.VOLUME_DOWN -> playbackManager.decreaseVolume()
        GestureAction.TOGGLE_REPEAT -> playbackManager.toggleRepeat()
        GestureAction.TOGGLE_SHUFFLE -> playbackManager.toggleShuffle()
        GestureAction.SHUFFLE_ALL_SONGS -> playbackManager.shuffleAllSongs()
        GestureAction.PLAY_CURRENT_ALBUM -> playbackManager.playCurrentAlbum()
        GestureAction.PLAY_CURRENT_ARTIST -> playbackManager.playCurrentArtist()
        GestureAction.NEXT_ALBUM -> playbackManager.nextAlbum()
        GestureAction.PREVIOUS_ALBUM -> playbackManager.previousAlbum()
        GestureAction.INCREASE_RATING -> playbackManager.increaseRating()
        GestureAction.DECREASE_RATING -> playbackManager.decreaseRating()
        GestureAction.SONG_PICKER -> onOpenSongPicker(direction)
        GestureAction.SELECT_ALBUM_VIEW -> {
            val song = playbackManager.currentSong.value
            if (onOpenSongPickerWithFilter != null) {
                onOpenSongPickerWithFilter(direction, PickerCategory.ALBUMS, song?.artist, song?.album)
            } else {
                onOpenSongPicker(direction)
            }
        }
        GestureAction.SELECT_ARTIST_VIEW -> {
            val song = playbackManager.currentSong.value
            if (onOpenSongPickerWithFilter != null) {
                onOpenSongPickerWithFilter(direction, PickerCategory.ARTISTS, song?.artist, null)
            } else {
                onOpenSongPicker(direction)
            }
        }
        GestureAction.SHOW_QUEUE -> onOpenQueue(direction)
        GestureAction.MENU -> onOpenSettings(direction)
        GestureAction.SHOW_QUICK_START -> onOpenQuickStart()
        GestureAction.TOGGLE_DRIVING_MODE -> {
            if (settingsDataStore != null && coroutineScope != null) {
                coroutineScope.launch {
                    settingsDataStore.toggleDrivingMode()
                }
            }
        }
        GestureAction.DELETE_DOWNLOADED_ART -> {
            val song = playbackManager.currentSong.value
            if (song != null && musicScanner != null && musicDatabase != null && coroutineScope != null) {
                coroutineScope.launch(Dispatchers.IO) {
                    val songsInAlbum = musicDatabase.getSongsByAlbumAndArtist(song.album, song.artist)
                    musicScanner.albumArtDownloader.deleteDownloadedArtworkForAlbum(song.album, song.artist, songsInAlbum)
                    playbackManager.refreshCurrentSongArtwork()
                }
            }
        }
        GestureAction.TOGGLE_DOCKED_ART -> {
            if (settingsDataStore != null && coroutineScope != null) {
                coroutineScope.launch {
                    val currentDisplay = settingsDataStore.displaySettingsFlow.first()
                    val newLayout = if (currentDisplay.artDisplayLayout == ArtLayoutOption.DOCKED) ArtLayoutOption.OVERLAY else ArtLayoutOption.DOCKED
                    settingsDataStore.updateDisplaySettings(currentDisplay.copy(artDisplayLayout = newLayout))
                }
            }
        }
        GestureAction.SELECT_PROFILE -> {
            if (settingsDataStore != null && coroutineScope != null) {
                coroutineScope.launch {
                    val mode = settingsDataStore.profileSelectionModeFlow.first()
                    if (mode == ProfileSelectionMode.MENU) {
                        onOpenProfilePicker()
                    } else {
                        val trigKey = trigger?.key ?: "global"
                        val binding = if (trigger != null) gestureBindings?.get(trigger) else null
                        val customTargets = binding?.profileSwitchTargets
                        settingsDataStore.cycleToNextProfileForTrigger(trigKey, customTargets)
                    }
                }
            }
        }

        GestureAction.EDIT_TAGS -> {
            onOpenEditTagsChoice?.invoke()
        }
        GestureAction.SHARE_TUNES -> {
            onOpenShareTunes?.invoke()
        }
        GestureAction.ALBUM_CROSSFEED -> {
            onOpenAlbumCrossfeed?.invoke()
        }

        GestureAction.OTHER_OPTION -> {
            if (settingsDataStore != null && coroutineScope != null) {
                val trig = trigger ?: GestureTrigger.TAP_1_1
                val binding = gestureBindings?.get(trig)

                coroutineScope.launch {
                    val effectiveKey = if (radialSlotIndex != null) {
                        overrideOtherOptionKey
                            ?: settingsDataStore.getRadialOtherOptionFlow(trig.key, radialSlotIndex).first()
                    } else {
                        overrideOtherOptionKey
                            ?: if (binding?.artAction == GestureAction.OTHER_OPTION) binding.artOtherOptionKey
                            else if (binding?.titleAction == GestureAction.OTHER_OPTION) binding.titleOtherOptionKey
                            else binding?.otherOptionKey
                    }

                    if (!effectiveKey.isNullOrBlank()) {
                        withContext(Dispatchers.Main) {
                            val mappedAction = GestureAction.fromKey(effectiveKey)
                            if (mappedAction != GestureAction.UNASSIGNED && mappedAction != GestureAction.OTHER_OPTION) {
                                handleGestureAction(
                                    action = mappedAction,
                                    trigger = trigger,
                                    playbackManager = playbackManager,
                                    musicScanner = musicScanner,
                                    musicDatabase = musicDatabase,
                                    coroutineScope = coroutineScope,
                                    context = context,
                                    onEditTags = onEditTags,
                                    onOpenSongPicker = onOpenSongPicker,
                                    onOpenSongPickerWithFilter = onOpenSongPickerWithFilter,
                                    onOpenQueue = onOpenQueue,
                                    onOpenSettings = onOpenSettings,
                                    onOpenQuickStart = onOpenQuickStart,
                                    onOpenProfilePicker = onOpenProfilePicker,
                                    onOpenShareTunes = onOpenShareTunes,
                                    onOpenEditTagsChoice = onOpenEditTagsChoice,
                                    onOpenAlbumCrossfeed = onOpenAlbumCrossfeed,
                                    settingsDataStore = settingsDataStore,
                                    gestureBindings = gestureBindings,
                                    radialSlotIndex = radialSlotIndex,
                                    overrideOtherOptionKey = effectiveKey,
                                    pagerState = pagerState,
                                    pageCount = pageCount
                                )
                            } else {
                                when (effectiveKey) {
                                    "ACTION_EDIT_ALBUM_TAGS" -> {
                                        val song = playbackManager.currentSong.value
                                        if (song != null && musicDatabase != null) {
                                            coroutineScope.launch(Dispatchers.IO) {
                                                val albumSongs = musicDatabase.getSongsByAlbumAndArtist(song.album, song.artist)
                                                withContext(Dispatchers.Main) {
                                                    onEditTags?.invoke(albumSongs.ifEmpty { listOf(song) })
                                                }
                                            }
                                        } else {
                                            onOpenEditTagsChoice?.invoke()
                                        }
                                    }
                                    "ACTION_EDIT_TRACK_TAGS" -> {
                                        val song = playbackManager.currentSong.value
                                        if (song != null) {
                                            onEditTags?.invoke(listOf(song))
                                        } else {
                                            onOpenEditTagsChoice?.invoke()
                                        }
                                    }
                                    "ACTION_OPEN_ART_TAGS_EDITOR", "ACTION_REPLACE_ART" -> {
                                        if (onOpenDownloadedArtBrowser != null) {
                                            onOpenDownloadedArtBrowser()
                                        } else {
                                            onOpenSettings(direction)
                                        }
                                    }
                                    "ACTION_EDIT_TAGS" -> {
                                        onOpenEditTagsChoice?.invoke()
                                    }
                                    "ACTION_SHARE_TUNES", "ACTION_SHARE_TRACK_TEXT", "ACTION_SHARE_TRACK_FILE", "ACTION_SHARE_ALBUM_TEXT", "ACTION_SHARE_ALBUM_FILES" -> {
                                        onOpenShareTunes?.invoke()
                                    }
                                    "ACTION_ALBUM_CROSSFEED", "com.travelingtunes.app.ACTION_ALBUM_CROSSFEED" -> {
                                        onOpenAlbumCrossfeed?.invoke()
                                    }
                                    "ACTION_REPEAT_OFF" -> playbackManager.setRepeatMode(RepeatMode.OFF)
                                    "ACTION_REPEAT_SONG" -> playbackManager.setRepeatMode(RepeatMode.SONG)
                                    "ACTION_REPEAT_ALBUM" -> playbackManager.setRepeatMode(RepeatMode.ALBUM)
                                    "ACTION_REPEAT_ARTIST" -> playbackManager.setRepeatMode(RepeatMode.ARTIST)
                                    "ACTION_REPEAT_GENRE" -> playbackManager.setRepeatMode(RepeatMode.GENRE)
                                    "ACTION_REPEAT_FOLDER" -> playbackManager.setRepeatMode(RepeatMode.FOLDER)
                                    "ACTION_SHUFFLE_OFF" -> playbackManager.setShuffleMode(ShuffleMode.OFF)
                                    "ACTION_SHUFFLE_SONGS" -> playbackManager.setShuffleMode(ShuffleMode.SONGS)
                                    "ACTION_SHUFFLE_ALBUMS" -> playbackManager.setShuffleMode(ShuffleMode.ALBUMS)
                                    "ACTION_SONG_PICKER" -> onOpenSongPicker(direction)
                                    "ACTION_SHOW_QUEUE" -> onOpenQueue(direction)
                                    "ACTION_SELECT_ALBUM_VIEW" -> {
                                        val song = playbackManager.currentSong.value
                                        if (onOpenSongPickerWithFilter != null) {
                                            onOpenSongPickerWithFilter(direction, PickerCategory.ALBUMS, song?.artist, song?.album)
                                        } else {
                                            onOpenSongPicker(direction)
                                        }
                                    }
                                    "ACTION_SELECT_ARTIST_VIEW" -> {
                                        val song = playbackManager.currentSong.value
                                        if (onOpenSongPickerWithFilter != null) {
                                            onOpenSongPickerWithFilter(direction, PickerCategory.ARTISTS, song?.artist, null)
                                        } else {
                                            onOpenSongPicker(direction)
                                        }
                                    }
                                    "ACTION_SHOW_QUICK_START" -> onOpenQuickStart()
                                    "ACTION_MENU" -> onOpenSettings(direction)
                                    "ACTION_SELECT_PROFILE" -> onOpenProfilePicker()
                                    "ACTION_DELETE_DOWNLOADED_ART" -> {
                                        val song = playbackManager.currentSong.value
                                        if (song != null && musicScanner != null && musicDatabase != null) {
                                            coroutineScope.launch(Dispatchers.IO) {
                                                val songsInAlbum = musicDatabase.getSongsByAlbumAndArtist(song.album, song.artist)
                                                musicScanner.albumArtDownloader.deleteDownloadedArtworkForAlbum(song.album, song.artist, songsInAlbum)
                                                playbackManager.refreshCurrentSongArtwork()
                                            }
                                        }
                                    }
                                    "ACTION_TOGGLE_REPEAT" -> playbackManager.toggleRepeat()
                                    "ACTION_TOGGLE_SHUFFLE" -> playbackManager.toggleShuffle()
                                    "ACTION_SHUFFLE_ALL_SONGS" -> playbackManager.shuffleAllSongs()
                                    "ACTION_PLAY_CURRENT_ARTIST" -> playbackManager.playCurrentArtist()
                                    "ACTION_PLAY_CURRENT_ALBUM" -> playbackManager.playCurrentAlbum()
                                    else -> {
                                        coroutineScope.launch {
                                            settingsDataStore.toggleOtherOption(trig.key, effectiveKey)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        GestureAction.RADIAL_MENU -> {
            if (trigger != null && onOpenRadialMenu != null) {
                val center = touchOffset.takeIf { it.isSpecified } ?: Offset(0f, 0f)
                onOpenRadialMenu(trigger, center)
            }
        }
        GestureAction.UNASSIGNED -> {}
    }
}

private fun TextAlignmentOption.toComposeAlignment(): TextAlign {
    return when (this) {
        TextAlignmentOption.LEFT -> TextAlign.Left
        TextAlignmentOption.CENTER -> TextAlign.Center
        TextAlignmentOption.RIGHT -> TextAlign.Right
    }
}

fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
    val height = options.outHeight
    val width = options.outWidth
    var inSampleSize = 1

    if (height > reqHeight || width > reqWidth) {
        val halfHeight = height / 2
        val halfWidth = width / 2
        while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
            inSampleSize *= 2
        }
    }
    return inSampleSize
}

fun decodeSampledBitmapFromFile(
    path: String,
    reqWidth: Int = 800,
    reqHeight: Int = 800
): android.graphics.Bitmap? {
    return try {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, options)
        if (options.outWidth <= 0 || options.outHeight <= 0) return null

        options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
        options.inJustDecodeBounds = false
        BitmapFactory.decodeFile(path, options)
    } catch (e: Exception) {
        null
    }
}

fun decodeSampledBitmapFromStream(
    inputStreamSupplier: () -> java.io.InputStream?,
    reqWidth: Int = 800,
    reqHeight: Int = 800
): android.graphics.Bitmap? {
    return try {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        inputStreamSupplier()?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        } ?: return null

        if (options.outWidth <= 0 || options.outHeight <= 0) return null

        options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
        options.inJustDecodeBounds = false
        inputStreamSupplier()?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }
    } catch (e: Exception) {
        null
    }
}

fun decodeSampledBitmapFromByteArray(
    bytes: ByteArray,
    reqWidth: Int = 800,
    reqHeight: Int = 800
): android.graphics.Bitmap? {
    return try {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        if (options.outWidth <= 0 || options.outHeight <= 0) return null

        options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
        options.inJustDecodeBounds = false
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    } catch (e: Exception) {
        null
    }
}



suspend fun loadSongArtwork(context: android.content.Context, song: Song, reqSize: Int = 1600): android.graphics.Bitmap? = withContext(Dispatchers.IO) {
    // 0. Prefer downloaded art if any to embedded
    val downloadedFile = com.travelingtunes.app.core.media.AlbumArtDownloader.getDownloadedArtworkFile(context, song.artist, song.album)
    if (downloadedFile != null) {
        val bmp = decodeSampledBitmapFromFile(downloadedFile.absolutePath, reqSize, reqSize)
        if (bmp != null) return@withContext bmp
    }

    // 1. Try explicit song.artworkUri if present (downloaded or scanned artwork)
    if (song.artworkUri != null) {
        if (song.artworkUri.scheme == "file" && song.artworkUri.path != null) {
            val bmp = decodeSampledBitmapFromFile(song.artworkUri.path!!, reqSize, reqSize)
            if (bmp != null) return@withContext bmp
        }
        val bmp = decodeSampledBitmapFromStream(
            inputStreamSupplier = { context.contentResolver.openInputStream(song.artworkUri) },
            reqWidth = reqSize,
            reqHeight = reqSize
        )
        if (bmp != null) return@withContext bmp
    }

    // 2. Try MediaStore album art URI from song.albumId
    if (song.albumId > 0) {
        val albumArtUri = ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), song.albumId)
        val bmp = decodeSampledBitmapFromStream(
            inputStreamSupplier = { context.contentResolver.openInputStream(albumArtUri) },
            reqWidth = reqSize,
            reqHeight = reqSize
        )
        if (bmp != null) return@withContext bmp
    }

    // 3. Try MediaMetadataRetriever on song.contentUri (embedded ID3 artwork)
    val mmr = MediaMetadataRetriever()
    try {
        mmr.setDataSource(context, song.contentUri)
        val bytes = mmr.embeddedPicture
        if (bytes != null) {
            val bmp = decodeSampledBitmapFromByteArray(bytes, reqSize, reqSize)
            if (bmp != null) return@withContext bmp
        }
    } catch (ignored: Exception) {
    } finally {
        try { mmr.release() } catch (ignored: Exception) {}
    }

    // 4. Try ContentResolver.loadThumbnail (Android 10+ / API 29+)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        try {
            val bmp = context.contentResolver.loadThumbnail(song.contentUri, Size(reqSize, reqSize), null)
            if (bmp != null) return@withContext bmp
        } catch (ignored: Exception) {}
    }

    null
}

private suspend fun PointerInputScope.detectRegionButtonGestures(
    onTap: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    isBottomRegion: Boolean = false,
    isTopRegion: Boolean = false
) {
    val slopPx = 12f * density
    val minUpwardExitPx = 3f * density
    val longPressTimeoutMs = 380L

    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val startPos = down.position
        val startTime = System.currentTimeMillis()
        val isNearBottomEdge = isBottomRegion || startPos.y > (size.height.toFloat() - 28f * density)
        val isNearTopEdge = isTopRegion || startPos.y < (28f * density)

        var isCancelled = false
        var isLongPressFired = false
        var totalDx = 0f
        var totalDy = 0f
        var lastPos = startPos

        while (true) {
            val duration = System.currentTimeMillis() - startTime
            val timeoutRemaining = (longPressTimeoutMs - duration).coerceAtLeast(1L)

            val event = if (!isLongPressFired && onLongPress != null && duration < longPressTimeoutMs) {
                try {
                    withTimeout(timeoutRemaining) {
                        awaitPointerEvent(PointerEventPass.Initial)
                    }
                } catch (_: PointerEventTimeoutCancellationException) {
                    null
                }
            } else {
                awaitPointerEvent(PointerEventPass.Initial)
            }

            if (event == null) {
                if (!isLongPressFired && onLongPress != null && !isCancelled) {
                    val dist = hypot(totalDx, totalDy)
                    if (dist < slopPx) {
                        isLongPressFired = true
                        onLongPress()
                    }
                }
                continue
            }

            if (event.changes.any { it.isConsumed }) {
                isCancelled = true
            }

            val currentPointer = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull { it.pressed }
            if (currentPointer != null && currentPointer.pressed) {
                val dx = currentPointer.position.x - lastPos.x
                val dy = currentPointer.position.y - lastPos.y
                totalDx += dx
                totalDy += dy
                lastPos = currentPointer.position

                if (abs(totalDx) > slopPx || abs(totalDy) > slopPx) {
                    isCancelled = true
                }
                if (isNearBottomEdge && totalDy < -minUpwardExitPx) {
                    isCancelled = true
                }
                if (isNearTopEdge && totalDy > minUpwardExitPx) {
                    isCancelled = true
                }
            }

            val active = event.changes.filter { it.pressed }
            if (active.isEmpty()) {
                if (!isCancelled && !isLongPressFired) {
                    val dist = hypot(totalDx, totalDy)
                    if (dist < slopPx) {
                        onTap()
                    }
                }
                break
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ScreenRegionIconsOverlay(
    gestureBindings: Map<GestureTrigger, GestureBinding>,
    playbackManager: PlaybackManager,
    musicScanner: MusicScanner? = null,
    musicDatabase: MusicDatabase? = null,
    repeatMode: RepeatMode,
    shuffleMode: ShuffleMode,
    isPlaying: Boolean,
    onOpenSongPicker: (SlideDirection) -> Unit,
    onOpenQueue: (SlideDirection) -> Unit = {},
    onOpenSettings: (SlideDirection) -> Unit,
    onOpenQuickStart: () -> Unit,
    onShowRepeatOptions: () -> Unit,
    onShowShuffleOptions: () -> Unit,
    onShowRepeatRadial: ((Offset) -> Unit)? = null,
    onShowShuffleRadial: ((Offset) -> Unit)? = null,
    onOpenProfilePicker: () -> Unit = {},
    onEditTags: ((List<Song>) -> Unit)? = null,
    onOpenShareTunes: (() -> Unit)? = null,
    onOpenEditTagsChoice: (() -> Unit)? = null,
    onOpenAlbumCrossfeed: (() -> Unit)? = null,
    onOpenDownloadedArtBrowser: (() -> Unit)? = null,
    onOpenRadialMenu: ((GestureTrigger, Offset) -> Unit)? = null,
    numEdgeRegions: Int = 3,
    useArtBindings: Boolean = false,
    isDocked: Boolean = false,
    separateTouchZones: Boolean = false,
    artAspect: Float = 1.0f,
    screenWidthDp: Float = 0f,
    screenHeightPx: Float = 0f,
    isLandscape: Boolean = false,
    artFractionX: Float = 0.45f,
    artFractionY: Float = 0.45f,
    dockAdjacentEdge: DockAdjacentEdge? = null,
    displaySettings: DisplaySettings? = null,
    settingsDataStore: SettingsDataStore? = null,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val effectiveSettingsDataStore = settingsDataStore ?: remember(context) { SettingsDataStore(context) }
    val currentSong by playbackManager.currentSong.collectAsState()
    val isDownloadedArt = remember(currentSong?.id, currentSong?.artworkUri) {
        musicScanner?.albumArtDownloader?.isDownloadedArtwork(currentSong) == true
    }
    val coroutineScope = rememberCoroutineScope()

    val isVolumeEdgeBar = displaySettings?.hudType == HudTypeOption.EDGE_HUD
    val volumeEdgeDisplacement = if (isVolumeEdgeBar && displaySettings != null) (displaySettings.hudLineThickness + 6f).dp else 0.dp
    val isDrivingModeEnabled = displaySettings?.drivingModeEnabled == true

    val activeProfileState = effectiveSettingsDataStore.activeProfileFlow.collectAsState(initial = Profile.DEFAULT)
    val activeProfileEmoji = activeProfileState.value.emoji
    val allProfilesState = effectiveSettingsDataStore.profilesFlow.collectAsState(initial = emptyList())
    val allProfilesList = allProfilesState.value

    val artWidthFraction = if (isLandscape && screenWidthDp > 0f) {
        (screenHeightPx * artAspect * 1.5f / screenWidthDp).coerceIn(0.2f, 0.45f)
    } else artFractionX

    val (titleXMin, titleXMax, artXMin, artXMax) = when (dockAdjacentEdge) {
        DockAdjacentEdge.LEFT -> listOf(artWidthFraction, 1.0f, 0.0f, artWidthFraction)
        DockAdjacentEdge.RIGHT -> listOf(0.0f, 1.0f - artWidthFraction, 1.0f - artWidthFraction, 1.0f)
        else -> listOf(0.0f, 1.0f, 0.0f, 1.0f)
    }

    val blendYBias = artFractionY * 2.0f - 1.0f
    val (titleTopBias, titleBottomBias, artTopBias, artBottomBias) = when (dockAdjacentEdge) {
        DockAdjacentEdge.TOP -> listOf(blendYBias, 1.0f, -1.0f, blendYBias)
        DockAdjacentEdge.BOTTOM -> listOf(-1.0f, blendYBias, blendYBias, 1.0f)
        else -> listOf(-1.0f, 1.0f, -1.0f, 1.0f)
    }

    val titleSlotIndices = GestureTrigger.getActiveRegionSlots(displaySettings?.numEdgeRegions ?: numEdgeRegions)
    val artSlotIndices = GestureTrigger.getActiveRegionSlots(displaySettings?.numArtEdgeRegions ?: 3)

    @Composable
    fun BoxScope.RenderEdgeRegionRow(
        isTop: Boolean,
        isArtZone: Boolean,
        slotIndices: List<Int>,
        containerXMin: Float,
        containerXMax: Float,
        verticalBias: Float
    ) {
        val n = slotIndices.size
        val iconBoxSize = when {
            n > 5 -> 48.dp
            n > 3 -> 60.dp
            else -> 72.dp
        }

        for ((index, slotIdx) in slotIndices.withIndex()) {
            val trigger = if (isTop) GestureTrigger.TOP_REGION_SLOTS[slotIdx] else GestureTrigger.BOTTOM_REGION_SLOTS[slotIdx]
            val binding = resolveGestureBinding(trigger, gestureBindings)

            val action = if (isArtZone) {
                if (binding.artAction != GestureAction.UNASSIGNED) binding.artAction else binding.action
            } else {
                if (binding.titleAction != GestureAction.UNASSIGNED) binding.titleAction else binding.action
            }

            val optionKey = if (isArtZone) {
                if (!binding.artOtherOptionKey.isNullOrBlank()) binding.artOtherOptionKey else if (binding.artAction == GestureAction.UNASSIGNED) binding.otherOptionKey else null
            } else {
                if (binding.titleAction != GestureAction.UNASSIGNED) binding.titleOtherOptionKey else binding.otherOptionKey
            }

            if (action == GestureAction.UNASSIGNED) continue
            if (action == GestureAction.DELETE_DOWNLOADED_ART && !isDownloadedArt) continue

            val buttonFractionX = if (n <= 1) 0.5f else (index.toFloat() / (n - 1))
            val posX = containerXMin + buttonFractionX * (containerXMax - containerXMin)
            val horizontalBias = posX * 2.0f - 1.0f

            val alignment = BiasAlignment(horizontalBias = horizontalBias, verticalBias = verticalBias)

            val baseStartPadding = if (horizontalBias == -1.0f) 8.dp else 0.dp
            val baseEndPadding = if (horizontalBias == 1.0f) 8.dp + volumeEdgeDisplacement else 0.dp
            val startPadding = if (horizontalBias == -1.0f && dockAdjacentEdge == DockAdjacentEdge.LEFT) 4.dp else baseStartPadding
            val endPadding = if (horizontalBias == 1.0f && dockAdjacentEdge == DockAdjacentEdge.RIGHT) 4.dp + volumeEdgeDisplacement else baseEndPadding
            val edgePadding = if (isTop) (if (dockAdjacentEdge == DockAdjacentEdge.TOP) 8.dp else 16.dp) else (if (dockAdjacentEdge == DockAdjacentEdge.BOTTOM) 8.dp else 16.dp)

            val isRepeatActive = action == GestureAction.TOGGLE_REPEAT && repeatMode != RepeatMode.OFF
            val isShuffleActive = action == GestureAction.TOGGLE_SHUFFLE && shuffleMode != ShuffleMode.OFF
            val isDrivingActive = action == GestureAction.TOGGLE_DRIVING_MODE && isDrivingModeEnabled
            val isActiveControl = isRepeatActive || isShuffleActive || isDrivingActive

            val buttonBgColor = if (isActiveControl) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.15f)
            }
            val buttonTint = if (isActiveControl) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.primary
            }

            var buttonCenterOnScreen by remember { mutableStateOf(Offset.Unspecified) }

            Box(
                modifier = Modifier
                    .align(alignment)
                    .padding(
                        top = if (isTop) edgePadding else 0.dp,
                        bottom = if (!isTop) edgePadding else 0.dp,
                        start = startPadding,
                        end = endPadding
                    )
                    .size(iconBoxSize)
                    .clip(CircleShape)
                    .background(buttonBgColor)
                    .onGloballyPositioned { coords ->
                        val pos = coords.positionInRoot()
                        buttonCenterOnScreen = Offset(pos.x + coords.size.width / 2f, pos.y + coords.size.height / 2f)
                    }
                    .pointerInput(trigger, binding, action) {
                        detectRegionButtonGestures(
                            onTap = {
                                if (action == GestureAction.TOGGLE_REPEAT) {
                                    playbackManager.toggleRepeat()
                                } else if (action == GestureAction.TOGGLE_SHUFFLE) {
                                    playbackManager.toggleShuffle()
                                } else if (action != GestureAction.UNASSIGNED) {
                                    handleGestureAction(
                                        action = action,
                                        trigger = trigger,
                                        playbackManager = playbackManager,
                                        musicScanner = musicScanner,
                                        musicDatabase = musicDatabase,
                                        coroutineScope = coroutineScope,
                                        context = context,
                                        onEditTags = onEditTags,
                                        onOpenSongPicker = onOpenSongPicker,
                                        onOpenQueue = onOpenQueue,
                                        onOpenSettings = onOpenSettings,
                                        onOpenQuickStart = onOpenQuickStart,
                                        onOpenProfilePicker = onOpenProfilePicker,
                                        onOpenShareTunes = onOpenShareTunes,
                                        onOpenEditTagsChoice = onOpenEditTagsChoice,
                                        onOpenAlbumCrossfeed = onOpenAlbumCrossfeed,
                                        onOpenDownloadedArtBrowser = onOpenDownloadedArtBrowser,
                                        settingsDataStore = effectiveSettingsDataStore,
                                        gestureBindings = gestureBindings,
                                        overrideOtherOptionKey = optionKey
                                    )
                                } else {
                                    onOpenSettings(if (isTop) SlideDirection.BOTTOM else SlideDirection.TOP)
                                }
                            },
                            onLongPress = {
                                val center = if (buttonCenterOnScreen.isSpecified) buttonCenterOnScreen else Offset.Unspecified
                                val useRadialForOptions = displaySettings?.longPressRadialMenus != false
                                if (action == GestureAction.TOGGLE_REPEAT) {
                                    if (useRadialForOptions && onShowRepeatRadial != null) onShowRepeatRadial(center) else onShowRepeatOptions()
                                } else if (action == GestureAction.TOGGLE_SHUFFLE) {
                                    if (useRadialForOptions && onShowShuffleRadial != null) onShowShuffleRadial(center) else onShowShuffleOptions()
                                } else if (displaySettings?.edgeButtonRadialMenu == true || action == GestureAction.RADIAL_MENU) {
                                    if (onOpenRadialMenu != null) {
                                        onOpenRadialMenu(trigger, center)
                                    } else if (action != GestureAction.UNASSIGNED) {
                                        handleGestureAction(
                                            action = action,
                                            trigger = trigger,
                                            touchOffset = center,
                                            playbackManager = playbackManager,
                                            musicScanner = musicScanner,
                                            musicDatabase = musicDatabase,
                                            coroutineScope = coroutineScope,
                                            context = context,
                                            onEditTags = onEditTags,
                                            onOpenSongPicker = onOpenSongPicker,
                                            onOpenQueue = onOpenQueue,
                                            onOpenSettings = onOpenSettings,
                                            onOpenQuickStart = onOpenQuickStart,
                                            onOpenProfilePicker = onOpenProfilePicker,
                                            onOpenShareTunes = onOpenShareTunes,
                                            onOpenEditTagsChoice = onOpenEditTagsChoice,
                                            onOpenAlbumCrossfeed = onOpenAlbumCrossfeed,
                                            onOpenDownloadedArtBrowser = onOpenDownloadedArtBrowser,
                                            onOpenRadialMenu = onOpenRadialMenu,
                                            settingsDataStore = effectiveSettingsDataStore,
                                            gestureBindings = gestureBindings,
                                            overrideOtherOptionKey = optionKey
                                        )
                                    }
                                } else {
                                    if (action != GestureAction.UNASSIGNED) {
                                        handleGestureAction(
                                            action = action,
                                            trigger = trigger,
                                            playbackManager = playbackManager,
                                            musicScanner = musicScanner,
                                            musicDatabase = musicDatabase,
                                            coroutineScope = coroutineScope,
                                            context = context,
                                            onEditTags = onEditTags,
                                            onOpenSongPicker = onOpenSongPicker,
                                            onOpenQueue = onOpenQueue,
                                            onOpenSettings = onOpenSettings,
                                            onOpenQuickStart = onOpenQuickStart,
                                            onOpenProfilePicker = onOpenProfilePicker,
                                            onOpenShareTunes = onOpenShareTunes,
                                            onOpenEditTagsChoice = onOpenEditTagsChoice,
                                            onOpenAlbumCrossfeed = onOpenAlbumCrossfeed,
                                            onOpenDownloadedArtBrowser = onOpenDownloadedArtBrowser,
                                            onOpenRadialMenu = onOpenRadialMenu,
                                            settingsDataStore = effectiveSettingsDataStore,
                                            gestureBindings = gestureBindings,
                                            overrideOtherOptionKey = optionKey
                                        )
                                    } else {
                                        onOpenSettings(if (isTop) SlideDirection.BOTTOM else SlideDirection.TOP)
                                    }
                                }
                            },
                            isTopRegion = isTop
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                ActionIcon(
                    action = action,
                    optionKey = optionKey,
                    repeatMode = repeatMode,
                    shuffleMode = shuffleMode,
                    isPlaying = isPlaying,
                    drivingModeEnabled = isDrivingModeEnabled,
                    activeProfileEmoji = activeProfileEmoji,
                    allProfiles = allProfilesList,
                    tint = buttonTint,
                    iconSize = if (iconBoxSize < 60.dp) 24.dp else 36.dp
                )
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (isDocked && separateTouchZones) {
            RenderEdgeRegionRow(
                isTop = true,
                isArtZone = false,
                slotIndices = titleSlotIndices,
                containerXMin = titleXMin,
                containerXMax = titleXMax,
                verticalBias = titleTopBias
            )
            RenderEdgeRegionRow(
                isTop = false,
                isArtZone = false,
                slotIndices = titleSlotIndices,
                containerXMin = titleXMin,
                containerXMax = titleXMax,
                verticalBias = titleBottomBias
            )
            RenderEdgeRegionRow(
                isTop = true,
                isArtZone = true,
                slotIndices = artSlotIndices,
                containerXMin = artXMin,
                containerXMax = artXMax,
                verticalBias = artTopBias
            )
            RenderEdgeRegionRow(
                isTop = false,
                isArtZone = true,
                slotIndices = artSlotIndices,
                containerXMin = artXMin,
                containerXMax = artXMax,
                verticalBias = artBottomBias
            )
        } else {
            RenderEdgeRegionRow(
                isTop = true,
                isArtZone = useArtBindings,
                slotIndices = titleSlotIndices,
                containerXMin = 0.0f,
                containerXMax = 1.0f,
                verticalBias = -1.0f
            )
            RenderEdgeRegionRow(
                isTop = false,
                isArtZone = useArtBindings,
                slotIndices = titleSlotIndices,
                containerXMin = 0.0f,
                containerXMax = 1.0f,
                verticalBias = 1.0f
            )
        }
    }
}

@Composable
fun RepeatOptionsDialog(
    currentRepeatMode: RepeatMode,
    onSelectRepeatMode: (RepeatMode) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Repeat Options", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                RepeatMode.entries.forEach { mode ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectRepeatMode(mode)
                                onDismiss()
                            }
                            .padding(vertical = 12.dp, horizontal = 8.dp)
                    ) {
                        ActionIcon(
                            action = GestureAction.TOGGLE_REPEAT,
                            repeatMode = mode,
                            iconSize = 28.dp,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = mode.displayName,
                            fontWeight = if (mode == currentRepeatMode) FontWeight.Bold else FontWeight.Normal,
                            color = if (mode == currentRepeatMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (mode == currentRepeatMode) {
                            Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
fun ShuffleOptionsDialog(
    currentShuffleMode: ShuffleMode,
    onSelectShuffleMode: (ShuffleMode) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Shuffle Options", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                ShuffleMode.entries.forEach { mode ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectShuffleMode(mode)
                                onDismiss()
                            }
                            .padding(vertical = 12.dp, horizontal = 8.dp)
                    ) {
                        ActionIcon(
                            action = GestureAction.TOGGLE_SHUFFLE,
                            shuffleMode = mode,
                            iconSize = 28.dp,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = mode.displayName,
                            fontWeight = if (mode == currentShuffleMode) FontWeight.Bold else FontWeight.Normal,
                            color = if (mode == currentShuffleMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (mode == currentShuffleMode) {
                            Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
fun RepeatOptionsRadialMenu(
    centerOffset: Offset,
    currentRepeatMode: RepeatMode,
    onSelectRepeatMode: (RepeatMode) -> Unit,
    onDismiss: () -> Unit
) {
    val modes = RepeatMode.entries
    val numItems = modes.size
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
    ) {
        val screenWidthPx = with(density) { this@BoxWithConstraints.maxWidth.toPx() }
        val screenHeightPx = with(density) { this@BoxWithConstraints.maxHeight.toPx() }
        val radiusPx = with(density) { 105.dp.toPx() }

        val menuCenterX = if (centerOffset.isSpecified && centerOffset != Offset.Unspecified && centerOffset != Offset.Zero) {
            centerOffset.x
        } else {
            screenWidthPx / 2f
        }

        val menuCenterY = if (centerOffset.isSpecified && centerOffset != Offset.Unspecified && centerOffset != Offset.Zero) {
            centerOffset.y
        } else {
            screenHeightPx / 2f
        }

        val isTopExtreme = menuCenterY < screenHeightPx * 0.12f
        val isBottomExtreme = menuCenterY > screenHeightPx * 0.88f
        val isLeftExtreme = menuCenterX < screenWidthPx * 0.12f
        val isRightExtreme = menuCenterX > screenWidthPx * 0.88f
        val isCorner = (isTopExtreme || isBottomExtreme) && (isLeftExtreme || isRightExtreme)

        val isTop = menuCenterY < screenHeightPx * 0.35f
        val isBottom = menuCenterY > screenHeightPx * 0.65f
        val isLeft = menuCenterX < screenWidthPx * 0.35f
        val isRight = menuCenterX > screenWidthPx * 0.65f

        val centerAngleRad: Float = when {
            isCorner && isTopExtreme && isLeftExtreme -> (PI / 4).toFloat()
            isCorner && isTopExtreme && isRightExtreme -> (3 * PI / 4).toFloat()
            isCorner && isBottomExtreme && isLeftExtreme -> (-PI / 4).toFloat()
            isCorner && isBottomExtreme && isRightExtreme -> (-3 * PI / 4).toFloat()
            isTop -> (PI / 2).toFloat()
            isBottom -> (-PI / 2).toFloat()
            isLeft -> 0f
            isRight -> PI.toFloat()
            else -> (PI / 2).toFloat()
        }

        val arcSpanDeg = if (isCorner) 120f else 220f
        val arcSpanRad = (arcSpanDeg * PI / 180).toFloat()
        val startAngle = if (numItems > 1) centerAngleRad - arcSpanRad / 2f else centerAngleRad
        val angleStep = if (numItems > 1) arcSpanRad / (numItems - 1) else 0f

        var selectedIndex by remember { mutableStateOf<Int?>(null) }

        fun updateSelection(touchPx: Offset) {
            val dx = touchPx.x - menuCenterX
            val dy = touchPx.y - menuCenterY
            val dist = hypot(dx, dy)
            val deadZonePx = with(density) { 18.dp.toPx() }

            if (dist > deadZonePx) {
                val touchAngle = atan2(dy, dx)
                var minDiff = Float.MAX_VALUE
                var bestIndex = 0

                for (i in 0 until numItems) {
                    val itemAngle = startAngle + i * angleStep
                    val diff = shortestAngleDiff(itemAngle, touchAngle)
                    if (diff < minDiff) {
                        minDiff = diff
                        bestIndex = i
                    }
                }
                selectedIndex = bestIndex
            } else {
                selectedIndex = null
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        val startPos = firstDown.position
                        var maxDragDist = 0f

                        updateSelection(startPos)

                        while (true) {
                            val event = awaitPointerEvent()
                            val activePointers = event.changes.filter { it.pressed }

                            if (activePointers.isNotEmpty()) {
                                val currentPointer = activePointers.first()
                                val currentPos = currentPointer.position
                                val distFromStart = hypot(currentPos.x - startPos.x, currentPos.y - startPos.y)
                                if (distFromStart > maxDragDist) maxDragDist = distFromStart

                                updateSelection(currentPos)
                                currentPointer.consume()
                            } else {
                                val dragThresholdPx = with(density) { 18.dp.toPx() }
                                val sel = selectedIndex
                                if (maxDragDist > dragThresholdPx && sel != null && sel in modes.indices) {
                                    onSelectRepeatMode(modes[sel])
                                    onDismiss()
                                }
                                break
                            }
                        }
                    }
                }
        ) {
            val centerDiskSize = 80.dp
            val selectedMode = selectedIndex?.let { modes.getOrNull(it) }

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (menuCenterX - with(density) { (centerDiskSize / 2).toPx() }).roundToInt(),
                            (menuCenterY - with(density) { (centerDiskSize / 2).toPx() }).roundToInt()
                        )
                    }
                    .size(centerDiskSize)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))
                    .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = selectedMode?.displayName ?: "Repeat Menu",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    fontSize = 10.sp
                )
            }

            val itemSize = 48.dp
            val itemRadiusPx = with(density) { (itemSize / 2).toPx() }
            val edgeMarginPx = with(density) { 8.dp.toPx() }

            modes.forEachIndexed { i, mode ->
                val itemAngle = startAngle + i * angleStep
                val rawX = menuCenterX + radiusPx * cos(itemAngle)
                val rawY = menuCenterY + radiusPx * sin(itemAngle)
                val itemX = rawX.coerceIn(edgeMarginPx + itemRadiusPx, screenWidthPx - edgeMarginPx - itemRadiusPx)
                val itemY = rawY.coerceIn(edgeMarginPx + itemRadiusPx, screenHeightPx - edgeMarginPx - itemRadiusPx)

                val isHighlighted = selectedIndex == i
                val isActiveMode = mode == currentRepeatMode

                val itemBg = when {
                    isHighlighted -> MaterialTheme.colorScheme.primaryContainer
                    isActiveMode -> MaterialTheme.colorScheme.secondaryContainer
                    else -> MaterialTheme.colorScheme.surface
                }
                val itemTint = when {
                    isHighlighted -> MaterialTheme.colorScheme.primary
                    isActiveMode -> MaterialTheme.colorScheme.onSecondaryContainer
                    else -> MaterialTheme.colorScheme.onSurface
                }

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (itemX - with(density) { (itemSize / 2).toPx() }).roundToInt(),
                                (itemY - with(density) { (itemSize / 2).toPx() }).roundToInt()
                            )
                        }
                        .scale(if (isHighlighted) 1.35f else 1.0f)
                        .size(itemSize)
                        .clip(CircleShape)
                        .background(itemBg)
                        .border(
                            width = if (isHighlighted || isActiveMode) 2.dp else 1.dp,
                            color = if (isHighlighted) MaterialTheme.colorScheme.primary else if (isActiveMode) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            shape = CircleShape
                        )
                        .clickable {
                            onSelectRepeatMode(mode)
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    ActionIcon(
                        action = GestureAction.TOGGLE_REPEAT,
                        repeatMode = mode,
                        tint = itemTint,
                        iconSize = 24.dp
                    )
                }
            }
        }
    }
}

@Composable
fun ShuffleOptionsRadialMenu(
    centerOffset: Offset,
    currentShuffleMode: ShuffleMode,
    onSelectShuffleMode: (ShuffleMode) -> Unit,
    onDismiss: () -> Unit
) {
    val modes = listOf(ShuffleMode.OFF, ShuffleMode.SONGS, ShuffleMode.ALBUMS)
    val numItems = modes.size
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
    ) {
        val screenWidthPx = with(density) { this@BoxWithConstraints.maxWidth.toPx() }
        val screenHeightPx = with(density) { this@BoxWithConstraints.maxHeight.toPx() }
        val radiusPx = with(density) { 95.dp.toPx() }

        val menuCenterX = if (centerOffset.isSpecified && centerOffset != Offset.Unspecified && centerOffset != Offset.Zero) {
            centerOffset.x
        } else {
            screenWidthPx / 2f
        }

        val menuCenterY = if (centerOffset.isSpecified && centerOffset != Offset.Unspecified && centerOffset != Offset.Zero) {
            centerOffset.y
        } else {
            screenHeightPx / 2f
        }

        val isTopExtreme = menuCenterY < screenHeightPx * 0.12f
        val isBottomExtreme = menuCenterY > screenHeightPx * 0.88f
        val isLeftExtreme = menuCenterX < screenWidthPx * 0.12f
        val isRightExtreme = menuCenterX > screenWidthPx * 0.88f
        val isCorner = (isTopExtreme || isBottomExtreme) && (isLeftExtreme || isRightExtreme)

        val isTop = menuCenterY < screenHeightPx * 0.35f
        val isBottom = menuCenterY > screenHeightPx * 0.65f
        val isLeft = menuCenterX < screenWidthPx * 0.35f
        val isRight = menuCenterX > screenWidthPx * 0.65f

        val centerAngleRad: Float = when {
            isCorner && isTopExtreme && isLeftExtreme -> (PI / 4).toFloat()
            isCorner && isTopExtreme && isRightExtreme -> (3 * PI / 4).toFloat()
            isCorner && isBottomExtreme && isLeftExtreme -> (-PI / 4).toFloat()
            isCorner && isBottomExtreme && isRightExtreme -> (-3 * PI / 4).toFloat()
            isTop -> (PI / 2).toFloat()
            isBottom -> (-PI / 2).toFloat()
            isLeft -> 0f
            isRight -> PI.toFloat()
            else -> (PI / 2).toFloat()
        }

        val arcSpanDeg = if (isCorner) 90f else 160f
        val arcSpanRad = (arcSpanDeg * PI / 180).toFloat()
        val startAngle = if (numItems > 1) centerAngleRad - arcSpanRad / 2f else centerAngleRad
        val angleStep = if (numItems > 1) arcSpanRad / (numItems - 1) else 0f

        var selectedIndex by remember { mutableStateOf<Int?>(null) }

        fun updateSelection(touchPx: Offset) {
            val dx = touchPx.x - menuCenterX
            val dy = touchPx.y - menuCenterY
            val dist = hypot(dx, dy)
            val deadZonePx = with(density) { 18.dp.toPx() }

            if (dist > deadZonePx) {
                val touchAngle = atan2(dy, dx)
                var minDiff = Float.MAX_VALUE
                var bestIndex = 0

                for (i in 0 until numItems) {
                    val itemAngle = startAngle + i * angleStep
                    val diff = shortestAngleDiff(itemAngle, touchAngle)
                    if (diff < minDiff) {
                        minDiff = diff
                        bestIndex = i
                    }
                }
                selectedIndex = bestIndex
            } else {
                selectedIndex = null
            }
        }

        var initialTouchPx by remember { mutableStateOf<Offset?>(null) }
        var hasDraggedToSelect by remember { mutableStateOf(false) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        val startPos = firstDown.position
                        var maxDragDist = 0f

                        updateSelection(startPos)

                        while (true) {
                            val event = awaitPointerEvent()
                            val activePointers = event.changes.filter { it.pressed }

                            if (activePointers.isNotEmpty()) {
                                val currentPointer = activePointers.first()
                                val currentPos = currentPointer.position
                                val distFromStart = hypot(currentPos.x - startPos.x, currentPos.y - startPos.y)
                                if (distFromStart > maxDragDist) maxDragDist = distFromStart

                                updateSelection(currentPos)
                                currentPointer.consume()
                            } else {
                                val dragThresholdPx = with(density) { 18.dp.toPx() }
                                val sel = selectedIndex
                                if (maxDragDist > dragThresholdPx && sel != null && sel in modes.indices) {
                                    onSelectShuffleMode(modes[sel])
                                    onDismiss()
                                }
                                break
                            }
                        }
                    }
                }
        ) {
            val centerDiskSize = 80.dp
            val selectedMode = selectedIndex?.let { modes.getOrNull(it) }

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (menuCenterX - with(density) { (centerDiskSize / 2).toPx() }).roundToInt(),
                            (menuCenterY - with(density) { (centerDiskSize / 2).toPx() }).roundToInt()
                        )
                    }
                    .size(centerDiskSize)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))
                    .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = selectedMode?.displayName ?: "Shuffle Menu",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    fontSize = 10.sp
                )
            }

            val itemSize = 48.dp
            val itemRadiusPx = with(density) { (itemSize / 2).toPx() }
            val edgeMarginPx = with(density) { 8.dp.toPx() }

            modes.forEachIndexed { i, mode ->
                val itemAngle = startAngle + i * angleStep
                val rawX = menuCenterX + radiusPx * cos(itemAngle)
                val rawY = menuCenterY + radiusPx * sin(itemAngle)
                val itemX = rawX.coerceIn(edgeMarginPx + itemRadiusPx, screenWidthPx - edgeMarginPx - itemRadiusPx)
                val itemY = rawY.coerceIn(edgeMarginPx + itemRadiusPx, screenHeightPx - edgeMarginPx - itemRadiusPx)

                val isHighlighted = selectedIndex == i
                val isActiveMode = mode == currentShuffleMode

                val itemBg = when {
                    isHighlighted -> MaterialTheme.colorScheme.primaryContainer
                    isActiveMode -> MaterialTheme.colorScheme.secondaryContainer
                    else -> MaterialTheme.colorScheme.surface
                }
                val itemTint = when {
                    isHighlighted -> MaterialTheme.colorScheme.primary
                    isActiveMode -> MaterialTheme.colorScheme.onSecondaryContainer
                    else -> MaterialTheme.colorScheme.onSurface
                }

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (itemX - with(density) { (itemSize / 2).toPx() }).roundToInt(),
                                (itemY - with(density) { (itemSize / 2).toPx() }).roundToInt()
                            )
                        }
                        .scale(if (isHighlighted) 1.35f else 1.0f)
                        .size(itemSize)
                        .clip(CircleShape)
                        .background(itemBg)
                        .border(
                            width = if (isHighlighted || isActiveMode) 2.dp else 1.dp,
                            color = if (isHighlighted) MaterialTheme.colorScheme.primary else if (isActiveMode) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            shape = CircleShape
                        )
                        .clickable {
                            onSelectShuffleMode(mode)
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    ActionIcon(
                        action = GestureAction.TOGGLE_SHUFFLE,
                        shuffleMode = mode,
                        tint = itemTint,
                        iconSize = 24.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun StretchedEdgeBackground(
    song: Song?,
    dockEdge: DockAdjacentEdge,
    albumArtFade: Float,
    albumArtSaturation: Float = 1.0f,
    stretchBlendPoint: Float = 0.90f,
    stretchBlendDistance: Float = 0.10f,
    stretchSampleWidth: Int = 2,
    stretchFadeEdge: Boolean = false,
    isPretreated: Boolean = false,
    albumArtScale: ArtScaleOption = ArtScaleOption.FILL_SCREEN,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var bitmap by remember(song?.id, song?.artworkUri) {
        mutableStateOf<android.graphics.Bitmap?>(
            song?.id?.let { AlbumArtCache.instance.get(it)?.asAndroidBitmap() }
        )
    }

    LaunchedEffect(song?.id, song?.artworkUri) {
        if (song != null) {
            val cached = AlbumArtCache.instance.get(song.id)
            if (cached != null) {
                bitmap = cached.asAndroidBitmap()
            } else {
                val loadedBitmap = kotlinx.coroutines.withContext(Dispatchers.IO) {
                    loadSongArtwork(context, song)
                }
                if (loadedBitmap != null) {
                    val imgBmp = loadedBitmap.asImageBitmap()
                    AlbumArtCache.instance.put(song.id, imgBmp)
                    bitmap = loadedBitmap
                } else {
                    bitmap = null
                }
            }
        } else {
            bitmap = null
        }
    }

    val imgBitmap = remember(bitmap) {
        bitmap?.takeIf { !it.isRecycled }
    } ?: return

    val edgeBitmap = remember(imgBitmap, dockEdge, stretchSampleWidth) {
        val w = imgBitmap.width
        val h = imgBitmap.height
        if (w <= 0 || h <= 0) null else {
            try {
                when (dockEdge) {
                    DockAdjacentEdge.LEFT -> {
                        ArtCropFillHelper.extractSmoothedEdgeSlice(imgBitmap, Edge.RIGHT, stripWidth = stretchSampleWidth)
                    }
                    DockAdjacentEdge.RIGHT -> {
                        ArtCropFillHelper.extractSmoothedEdgeSlice(imgBitmap, Edge.LEFT, stripWidth = stretchSampleWidth)
                    }
                    DockAdjacentEdge.TOP -> {
                        ArtCropFillHelper.extractSmoothedEdgeSlice(imgBitmap, Edge.BOTTOM, stripWidth = stretchSampleWidth)
                    }
                    DockAdjacentEdge.BOTTOM -> {
                        ArtCropFillHelper.extractSmoothedEdgeSlice(imgBitmap, Edge.TOP, stripWidth = stretchSampleWidth)
                    }
                }.asImageBitmap()
            } catch (e: Exception) {
                null
            }
        }
    } ?: return

    val targetFade = albumArtFade.coerceIn(0.0f, 1.0f)
    val targetSat = albumArtSaturation.coerceIn(0.0f, 1.0f)

    val isVerticalGradient = (dockEdge == DockAdjacentEdge.TOP || dockEdge == DockAdjacentEdge.BOTTOM)
    val isSeamAtStart = (dockEdge == DockAdjacentEdge.LEFT || dockEdge == DockAdjacentEdge.TOP)

    StretchSliceWithGradients(
        bitmap = edgeBitmap,
        isVerticalGradient = isVerticalGradient,
        isSeamAtStart = isSeamAtStart,
        targetFade = targetFade,
        targetSat = targetSat,
        stretchBlendPoint = stretchBlendPoint,
        stretchBlendDistance = stretchBlendDistance,
        isPretreated = isPretreated,
        stretchFadeEdge = stretchFadeEdge,
        modifier = modifier.fillMaxSize()
    )
}
