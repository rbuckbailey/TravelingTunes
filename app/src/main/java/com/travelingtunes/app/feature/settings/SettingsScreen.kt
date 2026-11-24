package com.travelingtunes.app.feature.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import com.travelingtunes.app.core.theme.menuFilterChipBorder
import com.travelingtunes.app.core.database.MusicDatabase
import com.travelingtunes.app.core.model.ConfigOption
import com.travelingtunes.app.core.model.EqualizerPreset
import com.travelingtunes.app.core.model.EqualizerSettings
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import com.travelingtunes.app.feature.player.MonochromeEmojiIcon
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import com.travelingtunes.app.core.media.AutoArtworkCache
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.SmartButton
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.travelingtunes.app.core.model.ConnectedDevice
import com.travelingtunes.app.core.model.ConnectedDeviceType
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import com.travelingtunes.app.core.model.NormalizationMode
import com.travelingtunes.app.core.model.NormalizationSettings
import com.travelingtunes.app.core.model.NormalizationSummary
import com.travelingtunes.app.core.model.Song
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import com.travelingtunes.app.core.crash.CrashLogManager
import java.io.File
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.travelingtunes.app.core.database.LibraryStats
import com.travelingtunes.app.core.datastore.SettingsDataStore
import com.travelingtunes.app.core.media.AlbumArtAuditReport
import com.travelingtunes.app.core.media.MusicScanner
import kotlinx.coroutines.flow.flowOf
import com.travelingtunes.app.core.model.ArtAlignmentLandscape
import com.travelingtunes.app.core.model.ArtAlignmentPortrait
import com.travelingtunes.app.core.model.ArtColorPriority
import com.travelingtunes.app.core.model.ArtLayoutOption
import com.travelingtunes.app.core.model.ArtScaleOption
import com.travelingtunes.app.core.model.AutoCategory
import com.travelingtunes.app.core.model.TextAlignmentOption
import com.travelingtunes.app.core.model.TitleRowType
import com.travelingtunes.app.core.model.ColorTheme
import com.travelingtunes.app.core.model.DisplaySettings
import com.travelingtunes.app.core.model.GestureAction
import com.travelingtunes.app.core.model.HudTypeOption
import com.travelingtunes.app.core.model.ScrubHudTypeOption
import com.travelingtunes.app.core.model.ThemeSettings
import com.travelingtunes.app.core.model.CrossfeedMode
import com.travelingtunes.app.core.theme.FontHelper
import com.travelingtunes.app.core.theme.FontOption
import androidx.compose.material3.Checkbox
import com.travelingtunes.app.core.model.Profile
import com.travelingtunes.app.core.model.ProfileHierarchyHelper
import com.travelingtunes.app.core.model.ProfileSelectionMode
import kotlinx.coroutines.launch
import com.travelingtunes.app.core.theme.luminance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Settings Submenus enum for clean navigation and adaptive master-detail layout.
 */
enum class SettingsSubmenu(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val categoryGroup: String?
) {
    PROFILES(
        title = "Profiles",
        description = "Manage setting profiles, inheritance & action switcher",
        icon = Icons.Default.AccountCircle,
        categoryGroup = null
    ),
    LIBRARY(
        title = "Music Library",
        description = "Folder selection, rescan & album art downloads",
        icon = Icons.Default.Folder,
        categoryGroup = null
    ),
    PLAYBACK(
        title = "Playback",
        description = "Automatic denoise filters, dampening intensity & volume normalization",
        icon = Icons.Default.Headphones,
        categoryGroup = null
    ),
    TITLES(
        title = "Titles",
        description = "Font family, sizes, style, alignment & title row order",
        icon = Icons.Default.Title,
        categoryGroup = "Appearance"
    ),
    ART(
        title = "Art",
        description = "Album art display layout, scale mode & alignment",
        icon = Icons.Default.Image,
        categoryGroup = "Appearance"
    ),
    HUD(
        title = "HUD",
        description = "Volume/progress overlays, line thickness, rounded corners & glass effect",
        icon = Icons.Default.Tune,
        categoryGroup = "Appearance"
    ),
    THEMES(
        title = "Colors",
        description = "Dynamic album art theme & color presets",
        icon = Icons.Default.Palette,
        categoryGroup = "Appearance"
    ),
    SWIPE(
        title = "Swipe Actions",
        description = "Configure 1, 2, and 3-finger swipe gestures",
        icon = Icons.Default.Swipe,
        categoryGroup = "Reconfigure"
    ),
    TAP(
        title = "Tap Actions",
        description = "Configure 1, 2, and 3-finger taps and long presses",
        icon = Icons.Default.TouchApp,
        categoryGroup = "Reconfigure"
    ),
    BUTTON_ACTIONS(
        title = "Button Actions",
        description = "Configure top and bottom edge region screen buttons",
        icon = Icons.Default.RadioButtonChecked,
        categoryGroup = "Reconfigure"
    ),
    KEYBOARD(
        title = "Keyboard Controls",
        description = "Configure physical keyboard and media button shortcuts",
        icon = Icons.Default.Keyboard,
        categoryGroup = "Reconfigure"
    ),
    RADIAL_MENU(
        title = "Radial Menu Actions",
        description = "Configure action items (up to 12) for assigned Radial Menus",
        icon = Icons.Default.DonutLarge,
        categoryGroup = "Reconfigure"
    ),
    CONNECTED_TO(
        title = "Connected to...",
        description = "Connected device history & auto-execute action workflows",
        icon = Icons.Default.Devices,
        categoryGroup = "Reconfigure"
    ),
    BUTTONS(
        title = "Mini-Player",
        description = "Notification & on-screen playback control buttons",
        icon = Icons.Default.SmartButton,
        categoryGroup = "Reconfigure"
    ),
    ANDROID_AUTO(
        title = "Android Auto",
        description = "Root category browse order & Android Auto preferences",
        icon = Icons.Default.DirectionsCar,
        categoryGroup = "Reconfigure"
    ),
    ADVANCED_TUNING(
        title = "Advanced Tuning",
        description = "Fine-tune verification delays, slop thresholds, button spacing & gesture responsiveness",
        icon = Icons.Default.Speed,
        categoryGroup = "Reconfigure"
    ),
    SYSTEM_LOGGING(
        title = "System & Logging",
        description = "App & Playback error logs and local storage size breakdown",
        icon = Icons.Default.Assessment,
        categoryGroup = "Reconfigure"
    ),
    ABOUT(
        title = "Tutorial & About",
        description = "Gesture tutorial & app information",
        icon = Icons.Default.Info,
        categoryGroup = "Reconfigure"
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settingsDataStore: SettingsDataStore,
    displaySettings: DisplaySettings,
    themeSettings: ThemeSettings,
    musicDatabase: MusicDatabase? = null,
    musicScanner: MusicScanner? = null,
    musicFolderName: String? = null,
    lastScanTime: Long = 0L,
    libraryStats: LibraryStats = LibraryStats(),
    isScanning: Boolean = false,
    scanStatusMessage: String? = null,
    isDownloadingArt: Boolean = false,
    artDownloadStatusMessage: String? = null,
    artDownloadDownloadedCount: Int = 0,
    artDownloadFailedCount: Int = 0,
    artDownloadTotalCount: Int = 0,
    lastAuditReport: AlbumArtAuditReport? = null,
    autoRescanEnabled: Boolean = false,
    autoRescanStatusMessage: String? = null,
    isAutoRescanWaiting: Boolean = false,
    cddbOverridesCount: Int = 0,
    isEmbeddingCddb: Boolean = false,
    cddbEmbeddingStatus: String? = null,
    normalizationMode: NormalizationMode = NormalizationMode.ALBUM,
    normalizationSettings: NormalizationSettings = NormalizationSettings(),
    normalizationSummary: NormalizationSummary = NormalizationSummary(),
    isAnalyzingVolume: Boolean = false,
    volumeAnalysisStatusMessage: String? = null,
    volumeAnalysisProgressCurrent: Int = 0,
    volumeAnalysisProgressTotal: Int = 0,
    onSelectNormalizationMode: (NormalizationMode) -> Unit = {},
    onUpdateNormalizationSettings: (NormalizationSettings) -> Unit = {},
    onAnalyzeVolumeLevels: (forceRescan: Boolean) -> Unit = {},
    onCancelAnalyzeVolumeLevels: () -> Unit = {},
    onPickMusicFolder: () -> Unit = {},
    onRescanMusicFolder: () -> Unit = {},
    onToggleAutoRescan: (Boolean) -> Unit = {},
    onDownloadMissingArt: () -> Unit = {},
    onCancelDownloadArt: () -> Unit = {},
    onEmbedCddbOverrides: () -> Unit = {},
    onNavigateBack: () -> Unit,
    onOpenGestureAssignments: () -> Unit,
    onOpenQuickStart: () -> Unit,
    onOpenDownloadedArtBrowser: () -> Unit = {},
    onOpenDuplicateTrackIdentifier: () -> Unit = {},
    onBackupMetadata: () -> Unit = {},
    onRestoreMetadata: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var availableFonts by remember { mutableStateOf(FontHelper.getAvailableFonts(context)) }
    var activeColorPicker by remember { mutableStateOf<String?>(null) }
    var showAuditDialog by remember { mutableStateOf(false) }
    var showNormalizationReportDialog by remember { mutableStateOf(false) }
    var reportSongs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var statusToastMessage by remember { mutableStateOf<String?>(null) }

    val effectiveNormalizationSettings by settingsDataStore.normalizationSettingsFlow.collectAsState(initial = normalizationSettings)
    val currentVolumeProgress by (musicScanner?.volumeAnalysisProgressCurrent ?: flowOf(volumeAnalysisProgressCurrent)).collectAsState(initial = volumeAnalysisProgressCurrent)
    val totalVolumeProgress by (musicScanner?.volumeAnalysisProgressTotal ?: flowOf(volumeAnalysisProgressTotal)).collectAsState(initial = volumeAnalysisProgressTotal)
    val currentVolumeStatusMessage by (musicScanner?.volumeAnalysisStatusMessage ?: flowOf(volumeAnalysisStatusMessage)).collectAsState(initial = volumeAnalysisStatusMessage)
    val currentIsAnalyzingVolume by (musicScanner?.isAnalyzingVolume ?: flowOf(isAnalyzingVolume)).collectAsState(initial = isAnalyzingVolume)

    var effectiveNormalizationSummary by remember { mutableStateOf(normalizationSummary) }

    LaunchedEffect(musicDatabase, effectiveNormalizationSettings, currentVolumeProgress, currentIsAnalyzingVolume) {
        musicDatabase?.let { db ->
            effectiveNormalizationSummary = db.getNormalizationSummary(effectiveNormalizationSettings)
        }
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    val jsonString = settingsDataStore.exportSettingsToJson()
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(jsonString.toByteArray(Charsets.UTF_8))
                    }
                    withContext(Dispatchers.Main) {
                        statusToastMessage = "Settings backed up successfully."
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    withContext(Dispatchers.Main) {
                        statusToastMessage = "Failed to backup settings."
                    }
                }
            }
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    val jsonString = context.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader().readText()
                    } ?: ""
                    val success = settingsDataStore.importSettingsFromJson(jsonString)
                    withContext(Dispatchers.Main) {
                        if (success) {
                            statusToastMessage = "Settings restored successfully."
                        } else {
                            statusToastMessage = "Failed to restore settings: Invalid file format."
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    withContext(Dispatchers.Main) {
                        statusToastMessage = "Failed to restore settings."
                    }
                }
            }
        }
    }

    val activeMusicDatabase = musicDatabase ?: remember { MusicDatabase(context) }
    var metadataRestoreJsonString by remember { mutableStateOf<String?>(null) }
    var showMetadataRestoreDialog by remember { mutableStateOf(false) }

    val createMetadataBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    val jsonString = com.travelingtunes.app.core.media.MusicMetadataBackupHelper.exportMetadataToJson(context, activeMusicDatabase)
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(jsonString.toByteArray(Charsets.UTF_8))
                    }
                    withContext(Dispatchers.Main) {
                        statusToastMessage = "Music metadata exported successfully."
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    withContext(Dispatchers.Main) {
                        statusToastMessage = "Failed to export metadata."
                    }
                }
            }
        }
    }

    val restoreMetadataLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    val jsonString = context.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader().readText()
                    } ?: ""
                    if (jsonString.isNotBlank()) {
                        withContext(Dispatchers.Main) {
                            metadataRestoreJsonString = jsonString
                            showMetadataRestoreDialog = true
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    withContext(Dispatchers.Main) {
                        statusToastMessage = "Failed to read metadata backup file."
                    }
                }
            }
        }
    }

    val savedSubmenuName by settingsDataStore.lastSettingsSubmenuFlow.collectAsState(initial = null)
    val selectedSubmenu = SettingsSubmenu.entries.find { it.name == savedSubmenuName }

    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp
    val isWideScreen = screenWidthDp >= 600

    val activeSubmenu = if (isWideScreen) (selectedSubmenu ?: SettingsSubmenu.TITLES) else selectedSubmenu

    val handleBack: () -> Unit = {
        if (activeColorPicker != null) {
            activeColorPicker = null
        } else if (showAuditDialog) {
            showAuditDialog = false
        } else if (selectedSubmenu != null) {
            coroutineScope.launch {
                settingsDataStore.setLastSettingsSubmenu(null)
            }
        } else {
            onNavigateBack()
        }
    }

    BackHandler(enabled = true, onBack = handleBack)

    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch(Dispatchers.IO) {
                val importedOption = FontHelper.importFontFile(context, uri)
                if (importedOption != null) {
                    val updatedFonts = FontHelper.getAvailableFonts(context)
                    launch(Dispatchers.Main) {
                        availableFonts = updatedFonts
                    }
                }
            }
        }
    }

    val standaloneSubmenus = remember { SettingsSubmenu.entries.filter { it.categoryGroup == null } }
    val groupedSubmenus = remember { SettingsSubmenu.entries.filter { it.categoryGroup != null }.groupBy { it.categoryGroup!! } }

    var settingsSearchQuery by remember { mutableStateOf("") }
    var isSearchExpanded by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                // Consume taps on the menu layout so they do not pass through or exit the menu
            },
        topBar = {
            TopAppBar(
                title = {
                    val activeProf = settingsDataStore.activeProfileFlow.collectAsState(initial = Profile.DEFAULT).value
                    val activeStack by settingsDataStore.activeProfileStackFlow.collectAsState(initial = listOf(Profile.DEFAULT))
                    val allProfs by settingsDataStore.profilesFlow.collectAsState(initial = emptyList())
                    val currentStackIds = activeStack.map { it.id }
                    var showProfileMenu by remember { mutableStateOf(false) }

                    val stackText = remember(activeStack) {
                        if (activeStack.size == 1 && activeStack.first().id == Profile.DEFAULT_ID) ""
                        else " (" + activeStack.joinToString(" + ") { it.name } + ")"
                    }

                    Box {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showProfileMenu = true }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (!isWideScreen && activeSubmenu != null) {
                                    "${activeSubmenu.title}$stackText"
                                } else {
                                    "Traveling Tunes Settings$stackText"
                                },
                                fontWeight = FontWeight.Bold
                            )
                            MonochromeEmojiIcon(
                                emoji = activeProf.emoji,
                                tint = MaterialTheme.colorScheme.primary,
                                iconSize = 18.dp
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Switch Profile",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        DropdownMenu(
                            expanded = showProfileMenu,
                            onDismissRequest = { showProfileMenu = false }
                        ) {
                            Text(
                                text = "Active Profile Stack",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                            HorizontalDivider()
                            allProfs.forEach { profile ->
                                val isChecked = currentStackIds.contains(profile.id)
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Checkbox(
                                                checked = isChecked,
                                                onCheckedChange = null
                                            )
                                            MonochromeEmojiIcon(
                                                emoji = profile.emoji,
                                                tint = if (isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                iconSize = 18.dp
                                            )
                                            Text(
                                                text = profile.name,
                                                fontWeight = if (isChecked) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    },
                                    onClick = {
                                        val newStack = ProfileHierarchyHelper.computeUpdatedStack(
                                            profile.id,
                                            currentStackIds,
                                            allProfs
                                        )
                                        coroutineScope.launch {
                                            settingsDataStore.setActiveProfileStack(newStack)
                                        }
                                    }
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = handleBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            isSearchExpanded = !isSearchExpanded
                            if (!isSearchExpanded && settingsSearchQuery.isNotEmpty()) {
                                settingsSearchQuery = ""
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = if (isSearchExpanded) "Hide Search Filter" else "Show Search Filter",
                            tint = if (isSearchExpanded || settingsSearchQuery.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.Close, contentDescription = "Exit to Play Screen")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Expandable Global Settings Search Bar below Top Row
            AnimatedVisibility(
                visible = isSearchExpanded || settingsSearchQuery.isNotEmpty(),
                enter = expandVertically(animationSpec = tween(250)) + fadeIn(animationSpec = tween(200)),
                exit = shrinkVertically(animationSpec = tween(250)) + fadeOut(animationSpec = tween(200))
            ) {
                val focusRequester = remember { FocusRequester() }
                LaunchedEffect(isSearchExpanded) {
                    if (isSearchExpanded) {
                        focusRequester.requestFocus()
                    }
                }

                OutlinedTextField(
                    value = settingsSearchQuery,
                    onValueChange = { settingsSearchQuery = it },
                    placeholder = { Text("Search all settings...", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search Settings") },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                settingsSearchQuery = ""
                                isSearchExpanded = false
                            }
                        ) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear and Close Search")
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .focusRequester(focusRequester)
                )
            }

            if (settingsSearchQuery.isNotBlank()) {
                GlobalSettingsSearchResults(
                    query = settingsSearchQuery,
                    displaySettings = displaySettings,
                    settingsDataStore = settingsDataStore
                )
            } else if (isWideScreen) {
                // Adaptive Two-Pane Layout for Wide Screens
                Row(modifier = Modifier.fillMaxSize()) {
                    // Master Submenu List (Left Pane)
                    Column(
                        modifier = Modifier
                            .width(300.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                    // Standalone Items on Top (No Category Header Label)
                    standaloneSubmenus.forEach { submenu ->
                        val isSelected = activeSubmenu == submenu
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ),
                            border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    coroutineScope.launch {
                                        settingsDataStore.setLastSettingsSubmenu(submenu.name)
                                    }
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = submenu.icon,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = submenu.title,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 14.sp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Grouped Submenus
                    groupedSubmenus.forEach { (_, submenus) ->
                        submenus.forEach { submenu ->
                            val isSelected = activeSubmenu == submenu
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                ),
                                border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        coroutineScope.launch {
                                            settingsDataStore.setLastSettingsSubmenu(submenu.name)
                                        }
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = submenu.icon,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = submenu.title,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 14.sp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                VerticalDivider()

                // Detail Content (Right Pane) with Slide Animation
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(20.dp)
                ) {
                    AnimatedContent(
                        targetState = activeSubmenu ?: SettingsSubmenu.LIBRARY,
                        transitionSpec = {
                            (slideInHorizontally(initialOffsetX = { fullWidth -> fullWidth }) + fadeIn()).togetherWith(
                                slideOutHorizontally(targetOffsetX = { fullWidth -> -fullWidth / 2 }) + fadeOut()
                            )
                        },
                        label = "SettingsDetailSubmenuTransition"
                    ) { targetSubmenu ->
                        Box(modifier = Modifier.fillMaxSize()) {
                            SubmenuContent(
                                submenu = targetSubmenu,
                                settingsDataStore = settingsDataStore,
                                displaySettings = displaySettings,
                                themeSettings = themeSettings,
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
                                musicScanner = musicScanner,
                                normalizationMode = normalizationMode,
                                normalizationSettings = effectiveNormalizationSettings,
                                normalizationSummary = effectiveNormalizationSummary,
                                isAnalyzingVolume = currentIsAnalyzingVolume,
                                volumeAnalysisStatusMessage = currentVolumeStatusMessage,
                                volumeAnalysisProgressCurrent = currentVolumeProgress,
                                volumeAnalysisProgressTotal = totalVolumeProgress,
                                onSelectNormalizationMode = onSelectNormalizationMode,
                                onUpdateNormalizationSettings = { newSettings ->
                                    coroutineScope.launch {
                                        settingsDataStore.setNormalizationSettings(newSettings)
                                    }
                                },
                                onOpenNormalizationReport = {
                                    coroutineScope.launch {
                                        reportSongs = musicDatabase?.getAllSongs() ?: emptyList()
                                        showNormalizationReportDialog = true
                                    }
                                },
                                onAnalyzeVolumeLevels = onAnalyzeVolumeLevels,
                                onCancelAnalyzeVolumeLevels = onCancelAnalyzeVolumeLevels,
                                onToggleAutoRescan = onToggleAutoRescan,
                                availableFonts = availableFonts,
                                onPickMusicFolder = onPickMusicFolder,
                                onRescanMusicFolder = onRescanMusicFolder,
                                onDownloadMissingArt = onDownloadMissingArt,
                                onCancelDownloadArt = onCancelDownloadArt,
                                onEmbedCddbOverrides = onEmbedCddbOverrides,
                                onViewAudit = { showAuditDialog = true },
                                onOpenDownloadedArtBrowser = onOpenDownloadedArtBrowser,
                                onOpenDuplicateTrackIdentifier = onOpenDuplicateTrackIdentifier,
                                onBackupMetadata = { createMetadataBackupLauncher.launch("traveling_tunes_metadata_backup.json") },
                                onRestoreMetadata = { restoreMetadataLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                                onAddFont = { fontPickerLauncher.launch(arrayOf("*/*")) },
                                onUpdateDisplaySettings = { newSettings ->
                                    coroutineScope.launch {
                                        settingsDataStore.updateDisplaySettings(newSettings)
                                    }
                                },
                                onOpenGestureAssignments = onOpenGestureAssignments,
                                onResetGestureAssignments = {
                                    coroutineScope.launch {
                                        settingsDataStore.resetAllGestureBindings()
                                    }
                                },
                                onSelectPreset = { presetName, isAuto ->
                                    coroutineScope.launch {
                                        settingsDataStore.updateThemeSettings(themeSettings.copy(currentThemeName = presetName))
                                        settingsDataStore.updateDisplaySettings(displaySettings.copy(albumArtColors = isAuto))
                                    }
                                },
                                onUpdateThemeSettings = { newTheme ->
                                    coroutineScope.launch {
                                        settingsDataStore.updateThemeSettings(newTheme)
                                    }
                                },
                                onOpenBgPicker = { activeColorPicker = "BG" },
                                onOpenSongPicker = { activeColorPicker = "SONG" },
                                onOpenArtistPicker = { activeColorPicker = "ARTIST" },
                                onOpenAlbumPicker = { activeColorPicker = "ALBUM" },
                                onOpenQuickStart = onOpenQuickStart,
                                onBackupSettings = { createBackupLauncher.launch("traveling_tunes_settings.json") },
                                onRestoreSettings = { restoreBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                            )
                        }
                    }
                }
            }
        } else {
            // Single-Pane Navigation with Slide-In from Right Animation
            AnimatedContent(
                targetState = activeSubmenu,
                transitionSpec = {
                    if (targetState != null) {
                        (slideInHorizontally(initialOffsetX = { fullWidth -> fullWidth }) + fadeIn()).togetherWith(
                            slideOutHorizontally(targetOffsetX = { fullWidth -> -fullWidth / 3 }) + fadeOut()
                        )
                    } else {
                        (slideInHorizontally(initialOffsetX = { fullWidth -> -fullWidth / 3 }) + fadeIn()).togetherWith(
                            slideOutHorizontally(targetOffsetX = { fullWidth -> fullWidth }) + fadeOut()
                        )
                    }
                },
                label = "SettingsSinglePaneTransition",
                modifier = Modifier.padding(paddingValues)
            ) { targetSubmenu ->
                if (targetSubmenu == null) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                    ) {
                        // Main Submenu Navigation List
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            // Standalone Items at the top without category label
                            standaloneSubmenus.forEach { submenu ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            coroutineScope.launch {
                                                settingsDataStore.setLastSettingsSubmenu(submenu.name)
                                            }
                                        }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(16.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = submenu.icon,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(16.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = submenu.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = submenu.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            // Grouped Submenus
                            groupedSubmenus.forEach { (_, submenus) ->
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    submenus.forEach { submenu ->
                                        Card(
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    coroutineScope.launch {
                                                        settingsDataStore.setLastSettingsSubmenu(submenu.name)
                                                    }
                                                }
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(16.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = submenu.icon,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(16.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = submenu.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Text(
                                                        text = submenu.description,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        SubmenuContent(
                            submenu = targetSubmenu,
                            settingsDataStore = settingsDataStore,
                            displaySettings = displaySettings,
                            themeSettings = themeSettings,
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
                            musicScanner = musicScanner,
                            normalizationMode = normalizationMode,
                            normalizationSettings = effectiveNormalizationSettings,
                            normalizationSummary = effectiveNormalizationSummary,
                            isAnalyzingVolume = currentIsAnalyzingVolume,
                            volumeAnalysisStatusMessage = currentVolumeStatusMessage,
                            volumeAnalysisProgressCurrent = currentVolumeProgress,
                            volumeAnalysisProgressTotal = totalVolumeProgress,
                            onSelectNormalizationMode = onSelectNormalizationMode,
                            onUpdateNormalizationSettings = { newSettings ->
                                coroutineScope.launch {
                                    settingsDataStore.setNormalizationSettings(newSettings)
                                }
                            },
                            onOpenNormalizationReport = {
                                coroutineScope.launch {
                                    reportSongs = musicDatabase?.getAllSongs() ?: emptyList()
                                    showNormalizationReportDialog = true
                                }
                            },
                            onAnalyzeVolumeLevels = onAnalyzeVolumeLevels,
                            onCancelAnalyzeVolumeLevels = onCancelAnalyzeVolumeLevels,
                            onToggleAutoRescan = onToggleAutoRescan,
                            availableFonts = availableFonts,
                            onPickMusicFolder = onPickMusicFolder,
                            onRescanMusicFolder = onRescanMusicFolder,
                            onDownloadMissingArt = onDownloadMissingArt,
                            onCancelDownloadArt = onCancelDownloadArt,
                            onEmbedCddbOverrides = onEmbedCddbOverrides,
                            onViewAudit = { showAuditDialog = true },
                            onOpenDownloadedArtBrowser = onOpenDownloadedArtBrowser,
                            onOpenDuplicateTrackIdentifier = onOpenDuplicateTrackIdentifier,
                            onBackupMetadata = { createMetadataBackupLauncher.launch("traveling_tunes_metadata_backup.json") },
                            onRestoreMetadata = { restoreMetadataLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            onAddFont = { fontPickerLauncher.launch(arrayOf("*/*")) },
                            onUpdateDisplaySettings = { newSettings ->
                                coroutineScope.launch {
                                    settingsDataStore.updateDisplaySettings(newSettings)
                                }
                            },
                            onOpenGestureAssignments = onOpenGestureAssignments,
                            onResetGestureAssignments = {
                                coroutineScope.launch {
                                    settingsDataStore.resetAllGestureBindings()
                                }
                            },
                            onSelectPreset = { presetName, isAuto ->
                                coroutineScope.launch {
                                    settingsDataStore.updateThemeSettings(themeSettings.copy(currentThemeName = presetName))
                                    settingsDataStore.updateDisplaySettings(displaySettings.copy(albumArtColors = isAuto))
                                }
                            },
                            onUpdateThemeSettings = { newTheme ->
                                coroutineScope.launch {
                                    settingsDataStore.updateThemeSettings(newTheme)
                                }
                            },
                            onOpenBgPicker = { activeColorPicker = "BG" },
                            onOpenSongPicker = { activeColorPicker = "SONG" },
                            onOpenArtistPicker = { activeColorPicker = "ARTIST" },
                            onOpenAlbumPicker = { activeColorPicker = "ALBUM" },
                            onOpenQuickStart = onOpenQuickStart,
                            onBackupSettings = { createBackupLauncher.launch("traveling_tunes_settings.json") },
                            onRestoreSettings = { restoreBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                        )
                    }
                }
            }
        }
    }
    }

    if (statusToastMessage != null) {
        AlertDialog(
            onDismissRequest = { statusToastMessage = null },
            title = { Text("Settings Backup & Restore") },
            text = { Text(statusToastMessage ?: "") },
            confirmButton = {
                TextButton(onClick = { statusToastMessage = null }) {
                    Text("OK")
                }
            }
        )
    }

    val currentAuditReport = lastAuditReport
    if (showAuditDialog && currentAuditReport != null) {
        AlbumArtAuditDialog(
            report = currentAuditReport,
            onDismiss = { showAuditDialog = false }
        )
    }

    if (showMetadataRestoreDialog && metadataRestoreJsonString != null) {
        MetadataRestoreDialog(
            jsonString = metadataRestoreJsonString!!,
            musicDatabase = activeMusicDatabase,
            onDismiss = {
                showMetadataRestoreDialog = false
                metadataRestoreJsonString = null
            },
            onRestoreComplete = { succ, fail ->
                showMetadataRestoreDialog = false
                metadataRestoreJsonString = null
                statusToastMessage = "Restored metadata for $succ tracks ($fail skipped)."
            }
        )
    }

    if (activeColorPicker != null) {
        val pickerType = activeColorPicker!!
        val titleText = when (pickerType) {
            "BG" -> "Background Color"
            "SONG" -> "Song Title Color"
            "ARTIST" -> "Artist Label Color"
            "ALBUM" -> "Album Label Color"
            else -> "Color Picker"
        }

        val initialRed = when (pickerType) {
            "BG" -> themeSettings.customBGRed
            "SONG" -> themeSettings.customSongTitleRed
            "ARTIST" -> themeSettings.customArtistTitleRed
            "ALBUM" -> themeSettings.customAlbumTitleRed
            else -> 128f
        }
        val initialGreen = when (pickerType) {
            "BG" -> themeSettings.customBGGreen
            "SONG" -> themeSettings.customSongTitleGreen
            "ARTIST" -> themeSettings.customArtistTitleGreen
            "ALBUM" -> themeSettings.customAlbumTitleGreen
            else -> 128f
        }
        val initialBlue = when (pickerType) {
            "BG" -> themeSettings.customBGBlue
            "SONG" -> themeSettings.customSongTitleBlue
            "ARTIST" -> themeSettings.customArtistTitleBlue
            "ALBUM" -> themeSettings.customAlbumTitleBlue
            else -> 128f
        }

        CustomColorPickerDialog(
            title = titleText,
            initialRed = initialRed,
            initialGreen = initialGreen,
            initialBlue = initialBlue,
            onDismiss = { activeColorPicker = null },
            onConfirmColor = { r, g, b ->
                coroutineScope.launch {
                    val baseTheme = when (pickerType) {
                        "BG" -> themeSettings.copy(customBGRed = r, customBGGreen = g, customBGBlue = b)
                        "SONG" -> themeSettings.copy(customSongTitleRed = r, customSongTitleGreen = g, customSongTitleBlue = b)
                        "ARTIST" -> themeSettings.copy(customArtistTitleRed = r, customArtistTitleGreen = g, customArtistTitleBlue = b)
                        "ALBUM" -> themeSettings.copy(customAlbumTitleRed = r, customAlbumTitleGreen = g, customAlbumTitleBlue = b)
                        else -> themeSettings
                    }
                    val newTheme = baseTheme.copy(currentThemeName = "Custom")
                    settingsDataStore.updateThemeSettings(newTheme)
                }
                activeColorPicker = null
            }
        )
    }
}

@Composable
private fun SubmenuContent(
    submenu: SettingsSubmenu,
    settingsDataStore: SettingsDataStore,
    displaySettings: DisplaySettings,
    themeSettings: ThemeSettings,
    musicDatabase: MusicDatabase? = null,
    musicFolderName: String?,
    lastScanTime: Long,
    libraryStats: LibraryStats,
    isScanning: Boolean,
    scanStatusMessage: String?,
    isDownloadingArt: Boolean,
    artDownloadStatusMessage: String?,
    artDownloadDownloadedCount: Int,
    artDownloadFailedCount: Int,
    artDownloadTotalCount: Int,
    lastAuditReport: AlbumArtAuditReport?,
    autoRescanEnabled: Boolean = false,
    autoRescanStatusMessage: String? = null,
    isAutoRescanWaiting: Boolean = false,
    cddbOverridesCount: Int = 0,
    isEmbeddingCddb: Boolean = false,
    cddbEmbeddingStatus: String? = null,
    musicScanner: MusicScanner? = null,
    normalizationMode: NormalizationMode = NormalizationMode.ALBUM,
    normalizationSettings: NormalizationSettings = NormalizationSettings(),
    normalizationSummary: NormalizationSummary = NormalizationSummary(),
    isAnalyzingVolume: Boolean = false,
    volumeAnalysisStatusMessage: String? = null,
    volumeAnalysisProgressCurrent: Int = 0,
    volumeAnalysisProgressTotal: Int = 0,
    onSelectNormalizationMode: (NormalizationMode) -> Unit = {},
    onUpdateNormalizationSettings: (NormalizationSettings) -> Unit = {},
    onOpenNormalizationReport: () -> Unit = {},
    onAnalyzeVolumeLevels: (forceRescan: Boolean) -> Unit = {},
    onCancelAnalyzeVolumeLevels: () -> Unit = {},
    onToggleAutoRescan: (Boolean) -> Unit = {},
    availableFonts: List<FontOption>,
    onPickMusicFolder: () -> Unit,
    onRescanMusicFolder: () -> Unit,
    onDownloadMissingArt: () -> Unit,
    onCancelDownloadArt: () -> Unit,
    onEmbedCddbOverrides: () -> Unit = {},
    onViewAudit: () -> Unit,
    onAddFont: () -> Unit,
    onUpdateDisplaySettings: (DisplaySettings) -> Unit,
    onOpenGestureAssignments: () -> Unit,
    onResetGestureAssignments: () -> Unit,
    onSelectPreset: (String, Boolean) -> Unit,
    onUpdateThemeSettings: (ThemeSettings) -> Unit,
    onOpenBgPicker: () -> Unit,
    onOpenSongPicker: () -> Unit,
    onOpenArtistPicker: () -> Unit,
    onOpenAlbumPicker: () -> Unit,
    onOpenQuickStart: () -> Unit,
    onOpenDownloadedArtBrowser: () -> Unit = {},
    onOpenDuplicateTrackIdentifier: () -> Unit = {},
    onBackupMetadata: () -> Unit = {},
    onRestoreMetadata: () -> Unit = {},
    onBackupSettings: () -> Unit = {},
    onRestoreSettings: () -> Unit = {}
) {
    val isLazySubmenu = submenu in listOf(
        SettingsSubmenu.SWIPE,
        SettingsSubmenu.TAP,
        SettingsSubmenu.BUTTON_ACTIONS,
        SettingsSubmenu.KEYBOARD,
        SettingsSubmenu.RADIAL_MENU
    )

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .then(
                        if (isLazySubmenu) Modifier
                        else Modifier.verticalScroll(rememberScrollState())
                    )
            ) {
                when (submenu) {
                    SettingsSubmenu.LIBRARY -> LibrarySettingsContent(
                        displaySettings = displaySettings,
                        onUpdateDisplaySettings = onUpdateDisplaySettings,
                        musicFolderName = musicFolderName,
                        isScanning = isScanning,
                        lastScanTime = lastScanTime,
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
                        onToggleAutoRescan = onToggleAutoRescan,
                        libraryStats = libraryStats,
                        onPickMusicFolder = onPickMusicFolder,
                        onRescanMusicFolder = onRescanMusicFolder,
                        onDownloadMissingArt = onDownloadMissingArt,
                        onCancelDownloadArt = onCancelDownloadArt,
                        onEmbedCddbOverrides = onEmbedCddbOverrides,
                        onViewAudit = onViewAudit,
                        onOpenDownloadedArtBrowser = onOpenDownloadedArtBrowser,
                        onOpenDuplicateTrackIdentifier = onOpenDuplicateTrackIdentifier,
                        onBackupMetadata = onBackupMetadata,
                        onRestoreMetadata = onRestoreMetadata,
                        onBackupSettings = onBackupSettings,
                        onRestoreSettings = onRestoreSettings
                    )

                    SettingsSubmenu.PLAYBACK -> PlaybackSettingsContent(
                        displaySettings = displaySettings,
                        settingsDataStore = settingsDataStore,
                        coroutineScope = rememberCoroutineScope(),
                        normalizationMode = normalizationMode,
                        normalizationSettings = normalizationSettings,
                        normalizationSummary = normalizationSummary,
                        isAnalyzingVolume = isAnalyzingVolume,
                        volumeAnalysisStatusMessage = volumeAnalysisStatusMessage,
                        volumeAnalysisProgressCurrent = volumeAnalysisProgressCurrent,
                        volumeAnalysisProgressTotal = volumeAnalysisProgressTotal,
                        onSelectNormalizationMode = onSelectNormalizationMode,
                        onUpdateNormalizationSettings = onUpdateNormalizationSettings,
                        onOpenNormalizationReport = onOpenNormalizationReport,
                        onAnalyzeVolumeLevels = onAnalyzeVolumeLevels,
                        onCancelAnalyzeVolumeLevels = onCancelAnalyzeVolumeLevels
                    )

                    SettingsSubmenu.TITLES -> TitlesSettingsContent(
                        displaySettings = displaySettings,
                        availableFonts = availableFonts,
                        onAddFont = onAddFont,
                        onUpdateDisplaySettings = onUpdateDisplaySettings
                    )

                    SettingsSubmenu.ART -> ArtSettingsContent(
                        displaySettings = displaySettings,
                        onUpdateDisplaySettings = onUpdateDisplaySettings
                    )

                    SettingsSubmenu.HUD -> HudSettingsContent(
                        displaySettings = displaySettings,
                        themeSettings = themeSettings,
                        onUpdateDisplaySettings = onUpdateDisplaySettings,
                        onUpdateThemeSettings = onUpdateThemeSettings
                    )

                    SettingsSubmenu.THEMES -> ThemesSettingsContent(
                        themeSettings = themeSettings,
                        displaySettings = displaySettings,
                        onUpdateDisplaySettings = onUpdateDisplaySettings,
                        onSelectPreset = onSelectPreset,
                        onOpenBgPicker = onOpenBgPicker,
                        onOpenSongPicker = onOpenSongPicker,
                        onOpenArtistPicker = onOpenArtistPicker,
                        onOpenAlbumPicker = onOpenAlbumPicker
                    )

                    SettingsSubmenu.ANDROID_AUTO -> AndroidAutoSettingsContent(
                        displaySettings = displaySettings,
                        onUpdateDisplaySettings = onUpdateDisplaySettings
                    )

                    SettingsSubmenu.SWIPE -> GestureSubmenuContent(
                        submenu = GestureSubmenu.SWIPE,
                        settingsDataStore = settingsDataStore,
                        displaySettings = displaySettings,
                        onResetGestureAssignments = onResetGestureAssignments
                    )

                    SettingsSubmenu.TAP -> GestureSubmenuContent(
                        submenu = GestureSubmenu.TAP,
                        settingsDataStore = settingsDataStore,
                        displaySettings = displaySettings,
                        onResetGestureAssignments = onResetGestureAssignments
                    )

                    SettingsSubmenu.BUTTON_ACTIONS -> GestureSubmenuContent(
                        submenu = GestureSubmenu.BUTTON,
                        settingsDataStore = settingsDataStore,
                        displaySettings = displaySettings,
                        onResetGestureAssignments = onResetGestureAssignments
                    )

                    SettingsSubmenu.KEYBOARD -> GestureSubmenuContent(
                        submenu = GestureSubmenu.KEYBOARD,
                        settingsDataStore = settingsDataStore,
                        displaySettings = displaySettings,
                        onResetGestureAssignments = onResetGestureAssignments
                    )

                    SettingsSubmenu.RADIAL_MENU -> GestureSubmenuContent(
                        submenu = GestureSubmenu.RADIAL_MENU,
                        settingsDataStore = settingsDataStore,
                        displaySettings = displaySettings,
                        onResetGestureAssignments = onResetGestureAssignments
                    )

                    SettingsSubmenu.BUTTONS -> ButtonsSettingsContent(
                        displaySettings = displaySettings,
                        onUpdateDisplaySettings = onUpdateDisplaySettings
                    )

                    SettingsSubmenu.CONNECTED_TO -> ConnectedToSettingsContent(
                        settingsDataStore = settingsDataStore
                    )

                    SettingsSubmenu.PROFILES -> ProfilesSettingsContent(
                        settingsDataStore = settingsDataStore
                    )

                    SettingsSubmenu.ADVANCED_TUNING -> AdvancedTuningSettingsContent(
                        settingsDataStore = settingsDataStore,
                        displaySettings = displaySettings
                    )

                    SettingsSubmenu.SYSTEM_LOGGING -> SystemLoggingSettingsContent(
                        musicDatabase = musicDatabase,
                        libraryStats = libraryStats,
                        onBackupSettings = onBackupSettings,
                        onRestoreSettings = onRestoreSettings
                    )

                    SettingsSubmenu.ABOUT -> AboutSettingsContent(
                        onOpenQuickStart = onOpenQuickStart
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaybackSettingsContent(
    displaySettings: DisplaySettings,
    settingsDataStore: SettingsDataStore,
    coroutineScope: kotlinx.coroutines.CoroutineScope,
    normalizationMode: NormalizationMode = NormalizationMode.ALBUM,
    normalizationSettings: NormalizationSettings = NormalizationSettings(),
    normalizationSummary: NormalizationSummary = NormalizationSummary(),
    isAnalyzingVolume: Boolean = false,
    volumeAnalysisStatusMessage: String? = null,
    volumeAnalysisProgressCurrent: Int = 0,
    volumeAnalysisProgressTotal: Int = 0,
    onSelectNormalizationMode: (NormalizationMode) -> Unit = {},
    onUpdateNormalizationSettings: (NormalizationSettings) -> Unit = {},
    onOpenNormalizationReport: () -> Unit = {},
    onAnalyzeVolumeLevels: (forceRescan: Boolean) -> Unit = {},
    onCancelAnalyzeVolumeLevels: () -> Unit = {}
) {
    val equalizerSettings by settingsDataStore.equalizerSettingsFlow.collectAsState(
        initial = EqualizerSettings()
    )

    Column {
        // --- 1. FULL-SPECTRUM EQUALIZER SECTION ---
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Full-Spectrum Equalizer",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "Precision 5-band frequency shaping with genre presets & custom curves",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = equalizerSettings.enabled,
                        onCheckedChange = { enabled ->
                            coroutineScope.launch {
                                settingsDataStore.setEqualizerEnabled(enabled)
                            }
                        }
                    )
                }

                if (equalizerSettings.enabled) {
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Genre Presets",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(bottom = 8.dp)
                    ) {
                        EqualizerPreset.ALL_PRESETS.forEach { preset ->
                            val isSelected = equalizerSettings.presetId.equals(preset.id, ignoreCase = true)
                            FilterChip(
                                selected = isSelected,
                                border = menuFilterChipBorder(isSelected),
                                onClick = {
                                    coroutineScope.launch {
                                        settingsDataStore.setEqualizerPreset(preset.id)
                                    }
                                },
                                label = {
                                    Text(
                                        text = preset.name,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            )
                        }
                    }

                    Text(
                        text = equalizerSettings.activePreset.description,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    val primaryColor = MaterialTheme.colorScheme.primary
                    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val midY = h / 2f

                            drawLine(
                                color = onSurfaceVariantColor.copy(alpha = 0.3f),
                                start = androidx.compose.ui.geometry.Offset(0f, midY),
                                end = androidx.compose.ui.geometry.Offset(w, midY),
                                strokeWidth = 1f
                            )

                            val gains = equalizerSettings.effectiveGainsDb
                            val numPoints = gains.size
                            if (numPoints > 1) {
                                val path = Path()
                                val stepX = w / (numPoints - 1)

                                for (i in 0 until numPoints) {
                                    val gainDb = gains[i].coerceIn(-12f, 12f)
                                    val y = midY - (gainDb / 12f) * (midY - 8f)
                                    val x = i * stepX

                                    if (i == 0) {
                                        path.moveTo(x, y)
                                    } else {
                                        val prevX = (i - 1) * stepX
                                        val prevGainDb = gains[i - 1].coerceIn(-12f, 12f)
                                        val prevY = midY - (prevGainDb / 12f) * (midY - 8f)
                                        val cx1 = prevX + stepX / 2f
                                        val cx2 = x - stepX / 2f
                                        path.cubicTo(cx1, prevY, cx2, y, x, y)
                                    }
                                }

                                drawPath(
                                    path = path,
                                    color = primaryColor,
                                    style = Stroke(width = 4f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = if (equalizerSettings.presetId.equals("CUSTOM", ignoreCase = true)) "Make Your Own Equalizer" else "Frequency Band Gain Adjustments",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    EqualizerPreset.BANDS.forEachIndexed { index, band ->
                        val currentDb = equalizerSettings.effectiveGainsDb.getOrElse(index) { 0f }
                        var sliderVal by remember(currentDb) { mutableFloatStateOf(currentDb) }

                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${band.formattedFreq} • ${band.name}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (sliderVal > 0f) "+%.1f dB".format(sliderVal) else "%.1f dB".format(sliderVal),
                                    fontSize = 12.sp,
                                    color = if (sliderVal != 0f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Slider(
                                value = sliderVal,
                                onValueChange = { newDb ->
                                    sliderVal = newDb
                                },
                                onValueChangeFinished = {
                                    val updatedList = equalizerSettings.effectiveGainsDb.toMutableList()
                                    while (updatedList.size < 5) updatedList.add(0f)
                                    updatedList[index] = sliderVal
                                    coroutineScope.launch {
                                        settingsDataStore.setEqualizerCustomGains(updatedList)
                                    }
                                },
                                valueRange = -12f..+12f,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (equalizerSettings.presetId.equals("CUSTOM", ignoreCase = true)) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    coroutineScope.launch {
                                        settingsDataStore.setEqualizerCustomGains(listOf(0f, 0f, 0f, 0f, 0f))
                                    }
                                }
                            ) {
                                Text("Reset to Flat (0 dB)")
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // --- 2. AUTOMATIC DENOISE FILTERS SECTION ---
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Automatic Denoise Filters",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Select an open-source real-time automatic denoise filter component for background noise removal.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                val filterOptions = listOf(
                    Triple("OFF", "Off", "No noise reduction processing applied."),
                    Triple("LIBSPECBLEACH", "libspecbleach", "Adaptive Noise Floor Estimation & Psychoacoustic Masking Veto (C/C++ Native)"),
                    Triple("AUDIO_DENOISE", "@audio/denoise", "Block-by-Block Streaming Wiener Filtering (Web/JS Engine)"),
                    Triple("WEBRTC", "WebRtc_noise_suppression", "Digital Suppression kLow / kModerate Thresholds (C++ Standard)")
                )

                filterOptions.forEach { (modeKey, title, desc) ->
                    val isSelected = displaySettings.denoiseFilterMode.equals(modeKey, ignoreCase = true)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                coroutineScope.launch {
                                    settingsDataStore.setDenoiseFilterMode(modeKey)
                                }
                            }
                            .padding(vertical = 4.dp)
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = {
                                coroutineScope.launch {
                                    settingsDataStore.setDenoiseFilterMode(modeKey)
                                }
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = title,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 14.sp
                            )
                            Text(
                                text = desc,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                Text(
                    text = "Denoise Filter Impact / Wet-Dry Mix",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Filter Impact Level", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${(displaySettings.denoiseDampeningIntensity * 100).toInt()}%",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Blends noise-suppressed 'wet' audio with original 'dry' audio for cassettes and vinyl rips (0% = clean dry, 100% = fully filtered).",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                var sliderIntensity by remember(displaySettings.denoiseDampeningIntensity) {
                    mutableFloatStateOf(displaySettings.denoiseDampeningIntensity)
                }
                Slider(
                    value = sliderIntensity,
                    onValueChange = { sliderIntensity = it },
                    onValueChangeFinished = {
                        coroutineScope.launch {
                            settingsDataStore.setDenoiseDampeningIntensity(sliderIntensity)
                        }
                    },
                    valueRange = 0.0f..1.0f,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // --- 3. VOLUME NORMALIZATION SECTION ---
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Volume Normalization",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Automatically adjusts song volume so quiet tracks are easy to hear and loud tracks don't blast your speakers.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                NormalizationMode.entries.forEach { mode ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectNormalizationMode(mode) }
                            .padding(vertical = 4.dp)
                    ) {
                        RadioButton(
                            selected = (normalizationMode == mode),
                            onClick = { onSelectNormalizationMode(mode) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = mode.displayName,
                                fontWeight = if (normalizationMode == mode) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 14.sp
                            )
                            val desc = when (mode) {
                                NormalizationMode.ALBUM -> "Matches volume across albums. Quiet intros stay quiet and big climaxes stay loud."
                                NormalizationMode.TRACK -> "Matches every song to the exact same average loudness."
                                NormalizationMode.OFF -> "Plays original recorded file volume with no changes."
                            }
                            Text(text = desc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                Text(
                    text = "Fine-Tune Volume Targets",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Target Loudness", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text(text = "${(normalizationSettings.targetRms * 100).toInt()}% Loudness", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    Text(text = "How loud songs should play on average.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                var sliderTargetRms by remember(normalizationSettings.targetRms) { mutableFloatStateOf(normalizationSettings.targetRms) }
                Slider(
                    value = sliderTargetRms,
                    onValueChange = { sliderTargetRms = it },
                    onValueChangeFinished = { onUpdateNormalizationSettings(normalizationSettings.copy(targetRms = sliderTargetRms)) },
                    valueRange = 0.08f..0.25f,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Max Peak Threshold", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text(text = "${(normalizationSettings.maxPeak * 100).toInt()}% Max Peak", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    Text(text = "Prevents distortion by limiting maximum peak amplitude.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                var sliderMaxPeak by remember(normalizationSettings.maxPeak) { mutableFloatStateOf(normalizationSettings.maxPeak) }
                Slider(
                    value = sliderMaxPeak,
                    onValueChange = { sliderMaxPeak = it },
                    onValueChangeFinished = { onUpdateNormalizationSettings(normalizationSettings.copy(maxPeak = sliderMaxPeak)) },
                    valueRange = 0.70f..0.98f,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Max Gain Boost", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text(text = "${"%.1f".format(normalizationSettings.maxGainBoost)}x Boost", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    Text(text = "Maximum gain boost allowed for quiet tracks.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                var sliderMaxGainBoost by remember(normalizationSettings.maxGainBoost) { mutableFloatStateOf(normalizationSettings.maxGainBoost) }
                Slider(
                    value = sliderMaxGainBoost,
                    onValueChange = { sliderMaxGainBoost = it },
                    onValueChangeFinished = { onUpdateNormalizationSettings(normalizationSettings.copy(maxGainBoost = sliderMaxGainBoost)) },
                    valueRange = 1.0f..5.0f,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                Text(
                    text = "Headphone Comfort & Hard-Stereo Crossfeed",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Fixes ear fatigue on older hard-panned stereo recordings (like 1960s Beatles or Jazz) by gently blending left & right channels for headphones.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                CrossfeedMode.entries.forEach { modeOption ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onUpdateNormalizationSettings(normalizationSettings.copy(crossfeedMode = modeOption)) }
                            .padding(vertical = 4.dp)
                    ) {
                        RadioButton(
                            selected = (normalizationSettings.crossfeedMode == modeOption),
                            onClick = { onUpdateNormalizationSettings(normalizationSettings.copy(crossfeedMode = modeOption)) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = modeOption.displayName,
                                fontWeight = if (normalizationSettings.crossfeedMode == modeOption) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp
                            )
                            val modeDesc = when (modeOption) {
                                CrossfeedMode.AUTO_DETECT -> "Smart Auto: Automatically detects hard-panned 1960s tracks and applies crossfeed only when needed."
                                CrossfeedMode.OFF -> "Off: Plays original stereo separation as recorded."
                                CrossfeedMode.ALWAYS_LOW -> "Subtle (10%): Gentle channel blend for all music."
                                CrossfeedMode.ALWAYS_MEDIUM -> "Medium (20%): Balanced speaker-like headphone listening for all music."
                                CrossfeedMode.ALWAYS_HIGH -> "High (30%): Strong channel blend for maximum ear fatigue relief."
                                CrossfeedMode.ALWAYS_STRONG -> "Strong (50%): High blending for wide stereo recordings."
                                CrossfeedMode.FULL_MONO -> "Full Mono (100%): Sums Left & Right into mono (ideal for testing DSP activity)."
                            }
                            Text(text = modeDesc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                if (isAnalyzingVolume) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            val progress = if (volumeAnalysisProgressTotal > 0) {
                                (volumeAnalysisProgressCurrent.toFloat() / volumeAnalysisProgressTotal.toFloat()).coerceIn(0f, 1f)
                            } else 0f
                            val pct = (progress * 100).toInt()

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Analyzing Volume ($pct%)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Text(
                                    text = "$volumeAnalysisProgressCurrent / $volumeAnalysisProgressTotal",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                            if (!volumeAnalysisStatusMessage.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = volumeAnalysisStatusMessage ?: "",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Normalization Summary",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val pct = if (normalizationSummary.totalSongs > 0) (normalizationSummary.analyzedSongs * 100 / normalizationSummary.totalSongs) else 0
                        Text(
                            text = "Analyzed: ${normalizationSummary.analyzedSongs} of ${normalizationSummary.totalSongs} songs ($pct%)",
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Avg RMS: ${"%.3f".format(normalizationSummary.avgRms)} • Peak Limited: ${normalizationSummary.peakLimitedCount} tracks",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Gain Range: ${"%.2f".format(normalizationSummary.minGain)}x – ${"%.2f".format(normalizationSummary.maxGain)}x",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val isPartialScan = normalizationSummary.analyzedSongs > 0 && normalizationSummary.analyzedSongs < normalizationSummary.totalSongs
                val isAllAnalyzed = normalizationSummary.totalSongs > 0 && normalizationSummary.analyzedSongs == normalizationSummary.totalSongs

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(onClick = onOpenNormalizationReport) {
                        Text("View Report", fontWeight = FontWeight.Bold)
                    }

                    if (isAnalyzingVolume) {
                        TextButton(onClick = onCancelAnalyzeVolumeLevels) {
                            Text("Pause Scan", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                        }
                    } else {
                        val buttonText = when {
                            isPartialScan -> "Resume Volume Scan"
                            isAllAnalyzed -> "Re-analyze Volume"
                            else -> "Analyze Volume"
                        }
                        val forceRescan = isAllAnalyzed

                        TextButton(
                            onClick = { onAnalyzeVolumeLevels(forceRescan) }
                        ) {
                            Text(
                                text = buttonText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibrarySettingsContent(
    displaySettings: DisplaySettings = DisplaySettings(),
    onUpdateDisplaySettings: (DisplaySettings) -> Unit = {},
    musicFolderName: String?,
    isScanning: Boolean,
    lastScanTime: Long,
    scanStatusMessage: String?,
    libraryStats: LibraryStats,
    isDownloadingArt: Boolean = false,
    artDownloadStatusMessage: String? = null,
    artDownloadDownloadedCount: Int = 0,
    artDownloadFailedCount: Int = 0,
    artDownloadTotalCount: Int = 0,
    lastAuditReport: AlbumArtAuditReport? = null,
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
    onCancelDownloadArt: () -> Unit = {},
    onEmbedCddbOverrides: () -> Unit = {},
    onViewAudit: () -> Unit = {},
    onOpenDownloadedArtBrowser: () -> Unit = {},
    onOpenDuplicateTrackIdentifier: () -> Unit = {},
    onBackupMetadata: () -> Unit = {},
    onRestoreMetadata: () -> Unit = {},
    onBackupSettings: () -> Unit = {},
    onRestoreSettings: () -> Unit = {}
) {
    Column {
        ListItem(
            headlineContent = { Text("Alphabet Skipping Bar on Left") },
            supportingContent = { Text("Position the picker alphabet skipping bar on the left side of the UI instead of the right side") },
            trailingContent = {
                Switch(
                    checked = displaySettings.pickerAlphabetBarOnLeft,
                    onCheckedChange = { checked ->
                        onUpdateDisplaySettings(displaySettings.copy(pickerAlphabetBarOnLeft = checked))
                    }
                )
            }
        )
        ListItem(
            headlineContent = { Text("Library Folder") },
            supportingContent = {
                Text(
                    if (!musicFolderName.isNullOrBlank()) musicFolderName
                    else "No folder selected. Tap to choose folder."
                )
            },
            modifier = Modifier.clickable { onPickMusicFolder() }
        )
        ListItem(
            headlineContent = { Text("Automatically Re-scan Library") },
            supportingContent = {
                if (!autoRescanStatusMessage.isNullOrBlank()) {
                    Text(
                        autoRescanStatusMessage,
                        color = if (isAutoRescanWaiting) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text("Monitor folder for file changes and auto-rescan after changes complete")
                }
            },
            trailingContent = {
                Switch(
                    checked = autoRescanEnabled,
                    onCheckedChange = { onToggleAutoRescan(it) }
                )
            }
        )
        ListItem(
            headlineContent = { Text("Rescan Music Folder") },
            supportingContent = {
                if (isScanning) {
                    Text(scanStatusMessage ?: "Scanning...", color = MaterialTheme.colorScheme.primary)
                } else if (lastScanTime > 0) {
                    val dateStr = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(Date(lastScanTime))
                    Text("Last scanned: $dateStr")
                } else {
                    Text("Tap to scan selected folder for music")
                }
            },
            modifier = Modifier.clickable(enabled = !isScanning && !musicFolderName.isNullOrBlank()) {
                onRescanMusicFolder()
            }
        )

        if (isDownloadingArt) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Downloading Missing Artwork...",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        TextButton(onClick = onCancelDownloadArt) {
                            Text("Stop", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    ArtDownloadProgressBar(
                        downloadedCount = artDownloadDownloadedCount,
                        failedCount = artDownloadFailedCount,
                        totalCount = artDownloadTotalCount
                    )
                    if (!artDownloadStatusMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = artDownloadStatusMessage ?: "",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        } else {
            ListItem(
                headlineContent = { Text("Download Missing Album Art") },
                supportingContent = {
                    Text("Search and download high-res square artwork for missing albums")
                },
                modifier = Modifier.clickable { onDownloadMissingArt() }
            )
        }

        ListItem(
            headlineContent = { Text("Art & Tags Editor") },
            supportingContent = {
                Text("View, edit, and embed album artwork and ID3/FLAC metadata tags across tracks, albums, artists, genres, and folders")
            },
            modifier = Modifier.clickable { onOpenDownloadedArtBrowser() }
        )

        ListItem(
            headlineContent = { Text("Duplicate Track Identifier") },
            supportingContent = {
                Text("Compare tracks by file name, size, and metadata to find & remove duplicates")
            },
            modifier = Modifier.clickable { onOpenDuplicateTrackIdentifier() }
        )

        if (lastAuditReport != null) {
            ListItem(
                headlineContent = { Text("View / Share Download Audit Log") },
                supportingContent = {
                    Text("Downloaded ${lastAuditReport.successCount} of ${lastAuditReport.totalProcessed} albums (${lastAuditReport.failedCount} missing)")
                },
                modifier = Modifier.clickable { onViewAudit() }
            )
        }

        if (cddbOverridesCount > 0) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "CDDB Track Overrides",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$cddbOverridesCount tracks ordered using CDDB metadata",
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = onEmbedCddbOverrides,
                        enabled = !isEmbeddingCddb
                    ) {
                        Text(
                            text = if (isEmbeddingCddb) (cddbEmbeddingStatus ?: "Embedding ID3 tags...") else "Embed CDDB Overrides as ID3 Tags",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Library Statistics", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(4.dp))
                Text("${libraryStats.totalSongs} Songs • ${libraryStats.totalAlbums} Albums")
                Text("${libraryStats.totalArtists} Artists • ${libraryStats.totalGenres} Genres")
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Backup & Restore",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Backup app settings or export ID3 metadata (genre, album art, ratings) to restore across devices.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text("App Settings", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onBackupSettings,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Backup Settings")
                    }
                    OutlinedButton(
                        onClick = onRestoreSettings,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Restore Settings")
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text("ID3 Music Metadata & Artwork", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onBackupMetadata,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Export Metadata")
                    }
                    OutlinedButton(
                        onClick = onRestoreMetadata,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Restore Metadata")
                    }
                }
            }
        }
    }
}

@Composable
private fun TitlesSettingsContent(
    displaySettings: DisplaySettings,
    availableFonts: List<FontOption>,
    onAddFont: () -> Unit,
    onUpdateDisplaySettings: (DisplaySettings) -> Unit
) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Font & Label Styling", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 16.sp)
            OutlinedButton(
                onClick = onAddFont,
                shape = RoundedCornerShape(20.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Font", fontSize = 13.sp)
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Reorder title rows and customize font family, size & alignment for each",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))

        val currentOrder = displaySettings.titleOrder
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                currentOrder.forEachIndexed { index, rowType ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            val (currentFontKey, isBold, isItalic, isUnderline) = when (rowType) {
                                TitleRowType.ARTIST -> Quadruple(displaySettings.artistFontKey, displaySettings.artistBold, displaySettings.artistItalic, displaySettings.artistUnderline)
                                TitleRowType.SONG -> Quadruple(displaySettings.songFontKey, displaySettings.songBold, displaySettings.songItalic, displaySettings.songUnderline)
                                TitleRowType.ALBUM -> Quadruple(displaySettings.albumFontKey, displaySettings.albumBold, displaySettings.albumItalic, displaySettings.albumUnderline)
                            }
                            val currentFontFamily = FontHelper.getFontFamily(currentFontKey)

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DragHandle,
                                    contentDescription = "Drag handle",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "${index + 1}. ${rowType.displayName}",
                                    fontFamily = currentFontFamily,
                                    fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
                                    fontStyle = if (isItalic) FontStyle.Italic else FontStyle.Normal,
                                    textDecoration = if (isUnderline) TextDecoration.Underline else TextDecoration.None,
                                    fontSize = 18.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )

                                if (index > 0) {
                                    IconButton(
                                        onClick = {
                                            val newOrder = currentOrder.toMutableList()
                                            val temp = newOrder[index]
                                            newOrder[index] = newOrder[index - 1]
                                            newOrder[index - 1] = temp
                                            onUpdateDisplaySettings(displaySettings.copy(titleOrder = newOrder))
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Move Up")
                                    }
                                }
                                if (index < currentOrder.size - 1) {
                                    IconButton(
                                        onClick = {
                                            val newOrder = currentOrder.toMutableList()
                                            val temp = newOrder[index]
                                            newOrder[index] = newOrder[index + 1]
                                            newOrder[index + 1] = temp
                                            onUpdateDisplaySettings(displaySettings.copy(titleOrder = newOrder))
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Move Down")
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                FontSelectorRow(
                                    currentFontKey = currentFontKey,
                                    availableFonts = availableFonts,
                                    onFontSelected = { key ->
                                        val newSettings = when (rowType) {
                                            TitleRowType.ARTIST -> displaySettings.copy(artistFontKey = key)
                                            TitleRowType.SONG -> displaySettings.copy(songFontKey = key)
                                            TitleRowType.ALBUM -> displaySettings.copy(albumFontKey = key)
                                        }
                                        onUpdateDisplaySettings(newSettings)
                                    },
                                    modifier = Modifier.weight(1f)
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    FilterChip(
                                        selected = isBold,
                                        border = menuFilterChipBorder(isBold),
                                        onClick = {
                                            val newSettings = when (rowType) {
                                                TitleRowType.ARTIST -> displaySettings.copy(artistBold = !isBold)
                                                TitleRowType.SONG -> displaySettings.copy(songBold = !isBold)
                                                TitleRowType.ALBUM -> displaySettings.copy(albumBold = !isBold)
                                            }
                                            onUpdateDisplaySettings(newSettings)
                                        },
                                        label = { Text("Bold", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                                    )
                                    FilterChip(
                                        selected = isItalic,
                                        border = menuFilterChipBorder(isItalic),
                                        onClick = {
                                            val newSettings = when (rowType) {
                                                TitleRowType.ARTIST -> displaySettings.copy(artistItalic = !isItalic)
                                                TitleRowType.SONG -> displaySettings.copy(songItalic = !isItalic)
                                                TitleRowType.ALBUM -> displaySettings.copy(albumItalic = !isItalic)
                                            }
                                            onUpdateDisplaySettings(newSettings)
                                        },
                                        label = { Text("Italic", fontStyle = FontStyle.Italic, fontSize = 11.sp) }
                                    )
                                    FilterChip(
                                        selected = isUnderline,
                                        border = menuFilterChipBorder(isUnderline),
                                        onClick = {
                                            val newSettings = when (rowType) {
                                                TitleRowType.ARTIST -> displaySettings.copy(artistUnderline = !isUnderline)
                                                TitleRowType.SONG -> displaySettings.copy(songUnderline = !isUnderline)
                                                TitleRowType.ALBUM -> displaySettings.copy(albumUnderline = !isUnderline)
                                            }
                                            onUpdateDisplaySettings(newSettings)
                                        },
                                        label = { Text("Underline", textDecoration = TextDecoration.Underline, fontSize = 11.sp) }
                                    )
                                }
                            }

                            val (currentSize, minRange, maxRange) = when (rowType) {
                                TitleRowType.ARTIST -> Triple(displaySettings.artistFontSize, 20f, 100f)
                                TitleRowType.SONG -> Triple(displaySettings.songFontSize, 30f, 120f)
                                TitleRowType.ALBUM -> Triple(displaySettings.albumFontSize, 20f, 100f)
                            }
                            val currentAlign = when (rowType) {
                                TitleRowType.ARTIST -> displaySettings.artistAlignment
                                TitleRowType.SONG -> displaySettings.songAlignment
                                TitleRowType.ALBUM -> displaySettings.albumAlignment
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${currentSize.toInt()} pt",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.width(42.dp)
                                )
                                Slider(
                                    value = currentSize,
                                    onValueChange = { newSize ->
                                        val newSettings = when (rowType) {
                                            TitleRowType.ARTIST -> displaySettings.copy(artistFontSize = newSize)
                                            TitleRowType.SONG -> displaySettings.copy(songFontSize = newSize)
                                            TitleRowType.ALBUM -> displaySettings.copy(albumFontSize = newSize)
                                        }
                                        onUpdateDisplaySettings(newSettings)
                                    },
                                    valueRange = minRange..maxRange,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextAlignmentOption.entries.forEach { option ->
                                        FilterChip(
                                            selected = currentAlign == option,
                                            border = menuFilterChipBorder(currentAlign == option),
                                            onClick = {
                                                val newSettings = when (rowType) {
                                                    TitleRowType.ARTIST -> displaySettings.copy(artistAlignment = option)
                                                    TitleRowType.SONG -> displaySettings.copy(songAlignment = option)
                                                    TitleRowType.ALBUM -> displaySettings.copy(albumAlignment = option)
                                                }
                                                onUpdateDisplaySettings(newSettings)
                                            },
                                            label = { Text(option.displayName, fontSize = 11.sp) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("Title Display Mode", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 16.sp)
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
        ) {
            FilterChip(
                selected = !displaySettings.titleScrollLong,
                border = menuFilterChipBorder(!displaySettings.titleScrollLong),
                onClick = {
                    onUpdateDisplaySettings(displaySettings.copy(titleScrollLong = false))
                },
                label = { Text("Wrap Titles", fontWeight = FontWeight.Bold) },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = displaySettings.titleScrollLong,
                border = menuFilterChipBorder(displaySettings.titleScrollLong),
                onClick = {
                    onUpdateDisplaySettings(displaySettings.copy(titleScrollLong = true))
                },
                label = { Text("Scrolling Marquee", fontWeight = FontWeight.Bold) },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        var isAdvancedExpanded by remember { mutableStateOf(displaySettings.titleAdvancedExpanded) }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            val newExpanded = !isAdvancedExpanded
                            isAdvancedExpanded = newExpanded
                            onUpdateDisplaySettings(displaySettings.copy(titleAdvancedExpanded = newExpanded))
                        }
                        .padding(vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Advanced Titles Options", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 16.sp)
                        Text("Drop shadows, solid box shadows, and text stroke outlines", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(
                        imageVector = if (isAdvancedExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isAdvancedExpanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                if (isAdvancedExpanded) {
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(10.dp))

                    // 1. Text Drop Shadow (Letter Shadow)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Text Drop Shadow", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Subtle halo shadow directly behind text glyphs & word spaces", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = displaySettings.titleDropShadow,
                            onCheckedChange = { checked ->
                                onUpdateDisplaySettings(displaySettings.copy(titleDropShadow = checked))
                            }
                        )
                    }

                    if (displaySettings.titleDropShadow) {
                        Column(modifier = Modifier.padding(start = 8.dp, top = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Blur
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Blur Radius", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text("${displaySettings.titleShadowBlur.toInt()} px", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = displaySettings.titleShadowBlur,
                                onValueChange = { onUpdateDisplaySettings(displaySettings.copy(titleShadowBlur = it)) },
                                valueRange = 0f..20f
                            )

                            // Alpha
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Shadow Opacity", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text("${(displaySettings.titleShadowAlpha * 100).toInt()}%", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = displaySettings.titleShadowAlpha,
                                onValueChange = { onUpdateDisplaySettings(displaySettings.copy(titleShadowAlpha = it)) },
                                valueRange = 0.10f..1.0f
                            )

                            // Color
                            Text("Shadow Color", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            val shadowColorOptions = listOf(
                                "Auto" to 0,
                                "Black" to 0xFF000000.toInt(),
                                "Charcoal" to 0xFF222222.toInt(),
                                "White" to 0xFFFFFFFF.toInt(),
                                "Red" to 0xFFFF0000.toInt(),
                                "Gold" to 0xFFFFD700.toInt(),
                                "Blue" to 0xFF1E88E5.toInt()
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                shadowColorOptions.forEach { (label, argb) ->
                                    val isSelected = displaySettings.titleShadowColor == argb
                                    FilterChip(
                                        selected = isSelected,
                                        border = menuFilterChipBorder(isSelected),
                                        onClick = { onUpdateDisplaySettings(displaySettings.copy(titleShadowColor = argb)) },
                                        label = { Text(label, fontSize = 10.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(12.dp))

                    // 2. Solid Shadow (Blurred Rounded Rectangle)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Solid Box Shadow", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Blurred rounded rectangle solid shadow behind title block", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = displaySettings.titleSolidShadow,
                            onCheckedChange = { checked ->
                                onUpdateDisplaySettings(displaySettings.copy(titleSolidShadow = checked))
                            }
                        )
                    }

                    if (displaySettings.titleSolidShadow) {
                        Column(modifier = Modifier.padding(start = 8.dp, top = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Blur
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Box Blur Radius", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text("${displaySettings.titleSolidShadowBlur.toInt()} px", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = displaySettings.titleSolidShadowBlur,
                                onValueChange = { onUpdateDisplaySettings(displaySettings.copy(titleSolidShadowBlur = it)) },
                                valueRange = 0f..30f
                            )

                            // Alpha
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Box Opacity", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text("${(displaySettings.titleSolidShadowAlpha * 100).toInt()}%", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = displaySettings.titleSolidShadowAlpha,
                                onValueChange = { onUpdateDisplaySettings(displaySettings.copy(titleSolidShadowAlpha = it)) },
                                valueRange = 0.10f..1.0f
                            )

                            // Color
                            Text("Box Shadow Color", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            val solidColorOptions = listOf(
                                "Auto" to 0,
                                "Black" to 0xFF000000.toInt(),
                                "Charcoal" to 0xFF222222.toInt(),
                                "White" to 0xFFFFFFFF.toInt(),
                                "Red" to 0xFFFF0000.toInt(),
                                "Gold" to 0xFFFFD700.toInt(),
                                "Blue" to 0xFF1E88E5.toInt()
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                solidColorOptions.forEach { (label, argb) ->
                                    val isSelected = displaySettings.titleSolidShadowColor == argb
                                    FilterChip(
                                        selected = isSelected,
                                        border = menuFilterChipBorder(isSelected),
                                        onClick = { onUpdateDisplaySettings(displaySettings.copy(titleSolidShadowColor = argb)) },
                                        label = { Text(label, fontSize = 10.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) }
                                    )
                                }
                            }

                            // Box Size / Padding
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Box Size / Padding", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text("${displaySettings.titleSolidShadowSize.toInt()} px", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = displaySettings.titleSolidShadowSize,
                                onValueChange = { onUpdateDisplaySettings(displaySettings.copy(titleSolidShadowSize = it)) },
                                valueRange = 2f..30f
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(12.dp))

                    // 3. Stroke Text (Outline Titles)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Stroke Text (Outline)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Outline title text characters with custom stroke width and join styles", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = displaySettings.titleStrokeText,
                            onCheckedChange = { checked ->
                                onUpdateDisplaySettings(displaySettings.copy(titleStrokeText = checked))
                            }
                        )
                    }

                    if (displaySettings.titleStrokeText) {
                        Column(modifier = Modifier.padding(start = 8.dp, top = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Thickness
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Stroke Thickness", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text("${displaySettings.titleStrokeThickness.toInt()} px", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = displaySettings.titleStrokeThickness,
                                onValueChange = { onUpdateDisplaySettings(displaySettings.copy(titleStrokeThickness = it)) },
                                valueRange = 1f..10f
                            )

                            // Stroke Color
                            Text("Stroke Color", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            val strokeColorOptions = listOf(
                                "Auto" to 0,
                                "Black" to 0xFF000000.toInt(),
                                "Charcoal" to 0xFF222222.toInt(),
                                "White" to 0xFFFFFFFF.toInt(),
                                "Red" to 0xFFFF0000.toInt(),
                                "Gold" to 0xFFFFD700.toInt(),
                                "Blue" to 0xFF1E88E5.toInt()
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                strokeColorOptions.forEach { (label, argb) ->
                                    val isSelected = displaySettings.titleStrokeColor == argb
                                    FilterChip(
                                        selected = isSelected,
                                        border = menuFilterChipBorder(isSelected),
                                        onClick = { onUpdateDisplaySettings(displaySettings.copy(titleStrokeColor = argb)) },
                                        label = { Text(label, fontSize = 10.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) }
                                    )
                                }
                            }

                            // Placement
                            Text("Stroke Placement", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("OUTER" to "Outer", "MIDDLE" to "Middle", "INNER" to "Inner").forEach { (key, label) ->
                                    val isSelected = displaySettings.titleStrokePlacement.equals(key, ignoreCase = true)
                                    FilterChip(
                                        selected = isSelected,
                                        border = menuFilterChipBorder(isSelected),
                                        onClick = { onUpdateDisplaySettings(displaySettings.copy(titleStrokePlacement = key)) },
                                        label = { Text(label, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) }
                                    )
                                }
                            }

                            // Corner Joins
                            Text("Corner Style", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("ROUNDED" to "Rounded Corners", "HARD" to "Hard Corners").forEach { (key, label) ->
                                    val isSelected = displaySettings.titleStrokeCorner.equals(key, ignoreCase = true)
                                    FilterChip(
                                        selected = isSelected,
                                        border = menuFilterChipBorder(isSelected),
                                        onClick = { onUpdateDisplaySettings(displaySettings.copy(titleStrokeCorner = key)) },
                                        label = { Text(label, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtSettingsContent(
    displaySettings: DisplaySettings,
    onUpdateDisplaySettings: (DisplaySettings) -> Unit
) {
    Column {
        Text("Album Art Display Options", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 16.sp)
        Spacer(modifier = Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Show Album Art", fontWeight = FontWeight.SemiBold)
                Text("Display album artwork on the player screen", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = displaySettings.showAlbumArt,
                onCheckedChange = { checked ->
                    onUpdateDisplaySettings(displaySettings.copy(showAlbumArt = checked))
                }
            )
        }

        if (displaySettings.showAlbumArt) {
            var localFade by remember(displaySettings.albumArtFade) { mutableFloatStateOf(displaySettings.albumArtFade) }
            Text("Album Art Opacity (Behind Titles): ${(localFade * 100).toInt()}%", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
            Slider(
                value = localFade,
                onValueChange = { fade -> localFade = fade },
                onValueChangeFinished = {
                    onUpdateDisplaySettings(displaySettings.copy(albumArtFade = localFade))
                },
                valueRange = 0.1f..1.0f
            )

            Spacer(modifier = Modifier.height(4.dp))

            var localSat by remember(displaySettings.albumArtSaturation) { mutableFloatStateOf(displaySettings.albumArtSaturation) }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Album Art Saturation (Behind Titles): ${(localSat * 100).toInt()}%", fontWeight = FontWeight.Bold)
                    Text("Adjust color saturation or desaturate (grayscale) artwork rendered behind titles", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (displaySettings.albumArtSaturation < 0.999f) {
                    TextButton(
                        onClick = {
                            onUpdateDisplaySettings(displaySettings.copy(albumArtSaturation = 1.0f))
                        }
                    ) {
                        Text("Reset", fontSize = 12.sp)
                    }
                } else {
                    TextButton(
                        onClick = {
                            onUpdateDisplaySettings(displaySettings.copy(albumArtSaturation = 0.0f))
                        }
                    ) {
                        Text("Desaturate", fontSize = 12.sp)
                    }
                }
            }
            Slider(
                value = localSat,
                onValueChange = { sat -> localSat = sat },
                onValueChangeFinished = {
                    onUpdateDisplaySettings(displaySettings.copy(albumArtSaturation = localSat))
                },
                valueRange = 0.0f..1.0f
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("Album Art Scale Mode", fontWeight = FontWeight.Bold)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp)
        ) {
            ArtScaleOption.entries.forEach { option ->
                FilterChip(
                    selected = displaySettings.albumArtScale == option,
                    onClick = {
                        onUpdateDisplaySettings(displaySettings.copy(albumArtScale = option))
                    },
                    label = { Text(option.displayName) }
                )
            }
        }

        if (displaySettings.albumArtScale == ArtScaleOption.ASPECT_FIT) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Stretch Art", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Expand outer edge colors of fitted artwork across surrounding margins (left & right when centered)",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = displaySettings.stretchArt,
                    onCheckedChange = { checked ->
                        onUpdateDisplaySettings(displaySettings.copy(stretchArt = checked))
                    }
                )
            }

            if (displaySettings.stretchArt) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, top = 2.dp, bottom = 4.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Fade Stretched Edge", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text(
                            "Fade stretched art out to transparent at the outer screen edge",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = displaySettings.stretchFadeEdge,
                        onCheckedChange = { checked ->
                            onUpdateDisplaySettings(displaySettings.copy(stretchFadeEdge = checked))
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Echo Art", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Place alpha-faded copies of artwork stacked behind the primary art into surrounding margins",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (displaySettings.echoArtEnabled) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text("Count: ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        IconButton(
                            onClick = {
                                val newCount = (displaySettings.echoArtCount - 1).coerceAtLeast(1)
                                onUpdateDisplaySettings(displaySettings.copy(echoArtCount = newCount))
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Text("-", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                        Text(
                            text = "${displaySettings.echoArtCount}",
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        IconButton(
                            onClick = {
                                val newCount = (displaySettings.echoArtCount + 1).coerceAtMost(5)
                                onUpdateDisplaySettings(displaySettings.copy(echoArtCount = newCount))
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Text("+", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }
                Switch(
                    checked = displaySettings.echoArtEnabled,
                    onCheckedChange = { checked ->
                        onUpdateDisplaySettings(displaySettings.copy(echoArtEnabled = checked))
                    }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Blur Art", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Display a smooth blurred version of the artwork in surrounding margins",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = displaySettings.blurArtEnabled,
                    onCheckedChange = { checked ->
                        onUpdateDisplaySettings(displaySettings.copy(blurArtEnabled = checked))
                    }
                )
            }

            if (displaySettings.blurArtEnabled) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, top = 2.dp, bottom = 6.dp)
                ) {
                    var localBlurRadius by remember(displaySettings.blurArtRadius) { mutableFloatStateOf(displaySettings.blurArtRadius) }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Blur Level: ${localBlurRadius.toInt()} dp",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Slider(
                        value = localBlurRadius,
                        onValueChange = { localBlurRadius = it },
                        onValueChangeFinished = {
                            onUpdateDisplaySettings(displaySettings.copy(blurArtRadius = localBlurRadius))
                        },
                        valueRange = 4f..60f
                    )
                }
            }

            var isAdvancedArtExpanded by remember { mutableStateOf(false) }

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isAdvancedArtExpanded = !isAdvancedArtExpanded }
                    .padding(vertical = 6.dp)
            ) {
                Text(
                    text = if (isAdvancedArtExpanded) "▼ Advanced Art Settings" else "▶ Advanced Art Settings",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }

            if (isAdvancedArtExpanded) {
                var localEchoSpread by remember(displaySettings.echoFadeSpread) { mutableFloatStateOf(displaySettings.echoFadeSpread) }
                var localEchoBase by remember(displaySettings.echoBaseAlpha) { mutableFloatStateOf(displaySettings.echoBaseAlpha) }
                var localBlendPoint by remember(displaySettings.stretchBlendPoint) { mutableFloatStateOf(displaySettings.stretchBlendPoint) }
                var localBlendDistance by remember(displaySettings.stretchBlendDistance) { mutableFloatStateOf(displaySettings.stretchBlendDistance) }
                var localSampleWidth by remember(displaySettings.stretchSampleWidth) { mutableFloatStateOf(displaySettings.stretchSampleWidth.toFloat()) }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, top = 4.dp, bottom = 8.dp)
                ) {
                    Text(
                        text = "Echo Feather Spread: ${(localEchoSpread * 100).toInt()}%",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Slider(
                            value = localEchoSpread,
                            onValueChange = { value -> localEchoSpread = value },
                            onValueChangeFinished = {
                                onUpdateDisplaySettings(displaySettings.copy(echoFadeSpread = localEchoSpread))
                            },
                            valueRange = 0.10f..1.00f,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedTextField(
                            value = "${(localEchoSpread * 100).toInt()}",
                            onValueChange = { str ->
                                val num = str.toIntOrNull()
                                if (num != null) {
                                    val clamped = (num / 100f).coerceIn(0.10f, 1.00f)
                                    localEchoSpread = clamped
                                    onUpdateDisplaySettings(displaySettings.copy(echoFadeSpread = clamped))
                                }
                            },
                            label = { Text("%", fontSize = 10.sp) },
                            singleLine = true,
                            modifier = Modifier.width(64.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Echo Base Opacity: ${(localEchoBase * 100).toInt()}%",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Slider(
                            value = localEchoBase,
                            onValueChange = { value -> localEchoBase = value },
                            onValueChangeFinished = {
                                onUpdateDisplaySettings(displaySettings.copy(echoBaseAlpha = localEchoBase))
                            },
                            valueRange = 0.10f..1.00f,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedTextField(
                            value = "${(localEchoBase * 100).toInt()}",
                            onValueChange = { str ->
                                val num = str.toIntOrNull()
                                if (num != null) {
                                    val clamped = (num / 100f).coerceIn(0.10f, 1.00f)
                                    localEchoBase = clamped
                                    onUpdateDisplaySettings(displaySettings.copy(echoBaseAlpha = clamped))
                                }
                            },
                            label = { Text("%", fontSize = 10.sp) },
                            singleLine = true,
                            modifier = Modifier.width(64.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Stretch Blend Point: ${(localBlendPoint * 100).toInt()}%",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Slider(
                            value = localBlendPoint,
                            onValueChange = { value -> localBlendPoint = value },
                            onValueChangeFinished = {
                                onUpdateDisplaySettings(displaySettings.copy(stretchBlendPoint = localBlendPoint))
                            },
                            valueRange = 0.10f..1.00f,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedTextField(
                            value = "${(localBlendPoint * 100).toInt()}",
                            onValueChange = { str ->
                                val num = str.toIntOrNull()
                                if (num != null) {
                                    val clamped = (num / 100f).coerceIn(0.10f, 1.00f)
                                    localBlendPoint = clamped
                                    onUpdateDisplaySettings(displaySettings.copy(stretchBlendPoint = clamped))
                                }
                            },
                            label = { Text("%", fontSize = 10.sp) },
                            singleLine = true,
                            modifier = Modifier.width(64.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Stretch Blend Distance: ${(localBlendDistance * 100).toInt()}%",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Slider(
                            value = localBlendDistance,
                            onValueChange = { value -> localBlendDistance = value },
                            onValueChangeFinished = {
                                onUpdateDisplaySettings(displaySettings.copy(stretchBlendDistance = localBlendDistance))
                            },
                            valueRange = 0.00f..0.50f,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedTextField(
                            value = "${(localBlendDistance * 100).toInt()}",
                            onValueChange = { str ->
                                val num = str.toIntOrNull()
                                if (num != null) {
                                    val clamped = (num / 100f).coerceIn(0.00f, 0.50f)
                                    localBlendDistance = clamped
                                    onUpdateDisplaySettings(displaySettings.copy(stretchBlendDistance = clamped))
                                }
                            },
                            label = { Text("%", fontSize = 10.sp) },
                            singleLine = true,
                            modifier = Modifier.width(64.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Stretch Sample Width: ${localSampleWidth.toInt()} px",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Slider(
                            value = localSampleWidth,
                            onValueChange = { value -> localSampleWidth = value },
                            onValueChangeFinished = {
                                onUpdateDisplaySettings(displaySettings.copy(stretchSampleWidth = localSampleWidth.toInt()))
                            },
                            valueRange = 1f..10f,
                            steps = 8,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedTextField(
                            value = "${localSampleWidth.toInt()}",
                            onValueChange = { str ->
                                val num = str.toIntOrNull()
                                if (num != null) {
                                    val clamped = num.coerceIn(1, 10)
                                    localSampleWidth = clamped.toFloat()
                                    onUpdateDisplaySettings(displaySettings.copy(stretchSampleWidth = clamped))
                                }
                            },
                            label = { Text("px", fontSize = 10.sp) },
                            singleLine = true,
                            modifier = Modifier.width(64.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onUpdateDisplaySettings(displaySettings.copy(blendPretreatment = !displaySettings.blendPretreatment))
                            }
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Apply Art Pre-Treatment to Blends",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "Stretched, blurred, and echoed background blends inherit album art fade and saturation settings.",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = displaySettings.blendPretreatment,
                            onCheckedChange = { checked ->
                                onUpdateDisplaySettings(displaySettings.copy(blendPretreatment = checked))
                            }
                        )
                    }
                }
            }
        }

        val isDocked = displaySettings.artDisplayLayout == ArtLayoutOption.DOCKED

        val rawPortraitOptions = if (displaySettings.albumArtScale == ArtScaleOption.FILL_SCREEN) {
            listOf(ArtAlignmentPortrait.LEFT, ArtAlignmentPortrait.CENTER, ArtAlignmentPortrait.RIGHT)
        } else {
            listOf(ArtAlignmentPortrait.TOP, ArtAlignmentPortrait.MIDDLE, ArtAlignmentPortrait.BOTTOM)
        }
        val portraitOptions = if (isDocked) {
            rawPortraitOptions.filter { it != ArtAlignmentPortrait.CENTER && it != ArtAlignmentPortrait.MIDDLE }
        } else {
            rawPortraitOptions
        }

        val rawLandscapeOptions = if (displaySettings.albumArtScale == ArtScaleOption.FILL_SCREEN) {
            listOf(ArtAlignmentLandscape.TOP, ArtAlignmentLandscape.MIDDLE, ArtAlignmentLandscape.BOTTOM)
        } else {
            listOf(ArtAlignmentLandscape.LEFT, ArtAlignmentLandscape.CENTER, ArtAlignmentLandscape.RIGHT)
        }
        val landscapeOptions = if (isDocked) {
            rawLandscapeOptions.filter { it != ArtAlignmentLandscape.CENTER && it != ArtAlignmentLandscape.MIDDLE }
        } else {
            rawLandscapeOptions
        }

        Text("Portrait Alignment", fontWeight = FontWeight.Bold)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp)
        ) {
            portraitOptions.forEach { option ->
                FilterChip(
                    selected = displaySettings.artAlignmentPortrait == option,
                    border = menuFilterChipBorder(displaySettings.artAlignmentPortrait == option),
                    onClick = {
                        onUpdateDisplaySettings(displaySettings.copy(artAlignmentPortrait = option))
                    },
                    label = { Text(option.displayName) }
                )
            }
        }

        Text("Landscape Alignment", fontWeight = FontWeight.Bold)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp)
        ) {
            landscapeOptions.forEach { option ->
                FilterChip(
                    selected = displaySettings.artAlignmentLandscape == option,
                    border = menuFilterChipBorder(displaySettings.artAlignmentLandscape == option),
                    onClick = {
                        onUpdateDisplaySettings(displaySettings.copy(artAlignmentLandscape = option))
                    },
                    label = { Text(option.displayName) }
                )
            }
        }

        Text("Album Art Layout", fontWeight = FontWeight.Bold)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp)
        ) {
            ArtLayoutOption.entries.forEach { option ->
                FilterChip(
                    selected = displaySettings.artDisplayLayout == option,
                    border = menuFilterChipBorder(displaySettings.artDisplayLayout == option),
                    onClick = {
                        var newPortrait = displaySettings.artAlignmentPortrait
                        var newLandscape = displaySettings.artAlignmentLandscape
                        if (option == ArtLayoutOption.DOCKED) {
                            if (newPortrait == ArtAlignmentPortrait.CENTER || newPortrait == ArtAlignmentPortrait.MIDDLE) {
                                newPortrait = ArtAlignmentPortrait.LEFT
                            }
                            if (newLandscape == ArtAlignmentLandscape.CENTER || newLandscape == ArtAlignmentLandscape.MIDDLE) {
                                newLandscape = ArtAlignmentLandscape.LEFT
                            }
                        }
                        onUpdateDisplaySettings(displaySettings.copy(
                            artDisplayLayout = option,
                            artAlignmentPortrait = newPortrait,
                            artAlignmentLandscape = newLandscape
                        ))
                    },
                    label = { Text(option.displayName) }
                )
            }
        }

        if (displaySettings.artDisplayLayout == ArtLayoutOption.DOCKED) {

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Adaptive Docked Art", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Temporarily displays art as Undocked (behind titles) when cramped split-screen space requires it.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = displaySettings.adaptiveDockedArt,
                    onCheckedChange = { checked ->
                        onUpdateDisplaySettings(
                            displaySettings.copy(
                                adaptiveDockedArt = checked
                            )
                        )
                    }
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Separate Touch Zones", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Art and Titles regions have separate gesture-mapped actions",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = displaySettings.separateTouchZones,
                    onCheckedChange = { checked ->
                        onUpdateDisplaySettings(
                            displaySettings.copy(
                                separateTouchZones = checked
                            )
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun HudSettingsContent(
    displaySettings: DisplaySettings,
    themeSettings: ThemeSettings,
    onUpdateDisplaySettings: (DisplaySettings) -> Unit,
    onUpdateThemeSettings: (ThemeSettings) -> Unit
) {
    Column {
        Text("HUD & Overlay Controls", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 16.sp)

        Text("Volume Bar Display Style", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        ) {
            HudTypeOption.entries.forEach { option ->
                FilterChip(
                    selected = displaySettings.hudType == option,
                    border = menuFilterChipBorder(displaySettings.hudType == option),
                    onClick = {
                        onUpdateDisplaySettings(displaySettings.copy(hudType = option))
                    },
                    label = { Text(option.displayName) }
                )
            }
        }

        Text("Progress Bar Display Style", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp, bottom = 4.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        ) {
            ScrubHudTypeOption.entries.forEach { option ->
                FilterChip(
                    selected = displaySettings.scrubHudType == option,
                    border = menuFilterChipBorder(displaySettings.scrubHudType == option),
                    onClick = {
                        onUpdateDisplaySettings(displaySettings.copy(scrubHudType = option))
                    },
                    label = { Text(option.displayName) }
                )
            }
        }

        Text("HUD Line & Bar Thickness: ${displaySettings.hudLineThickness.toInt()} dp", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
        Slider(
            value = displaySettings.hudLineThickness,
            onValueChange = { thickness ->
                onUpdateDisplaySettings(displaySettings.copy(hudLineThickness = thickness))
            },
            valueRange = 6f..40f
        )

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("HUD & Progress Bar Drop Shadow", fontWeight = FontWeight.Bold)
                Text("Draws a customizable drop shadow behind volume & progress bars", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = displaySettings.hudDropShadow,
                onCheckedChange = { checked ->
                    onUpdateDisplaySettings(displaySettings.copy(hudDropShadow = checked))
                }
            )
        }

        if (displaySettings.hudDropShadow) {
            Column(modifier = Modifier.fillMaxWidth().padding(start = 8.dp, top = 4.dp, bottom = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Shadow Blur Radius", modifier = Modifier.weight(1f), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text("${displaySettings.hudShadowBlur.toInt()} dp", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = displaySettings.hudShadowBlur,
                    onValueChange = { blur ->
                        onUpdateDisplaySettings(displaySettings.copy(hudShadowBlur = blur))
                    },
                    valueRange = 0f..24f
                )

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    Text("Shadow Opacity", modifier = Modifier.weight(1f), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text("${(displaySettings.hudShadowAlpha * 100).toInt()}%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = displaySettings.hudShadowAlpha,
                    onValueChange = { alpha ->
                        onUpdateDisplaySettings(displaySettings.copy(hudShadowAlpha = alpha))
                    },
                    valueRange = 0.10f..1.00f
                )

                Text("Shadow Color", fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 4.dp, bottom = 4.dp))
                val hudShadowColorOptions = listOf(
                    "Auto" to 0,
                    "Black" to 0xFF000000.toInt(),
                    "Charcoal" to 0xFF222222.toInt(),
                    "Theme" to -1,
                    "White" to 0xFFFFFFFF.toInt(),
                    "Red" to 0xFFFF0000.toInt(),
                    "Gold" to 0xFFFFD700.toInt(),
                    "Blue" to 0xFF1E88E5.toInt()
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    hudShadowColorOptions.forEach { (label, argb) ->
                        val isSelected = displaySettings.hudShadowColor == argb
                        FilterChip(
                            selected = isSelected,
                            border = menuFilterChipBorder(isSelected),
                            onClick = { onUpdateDisplaySettings(displaySettings.copy(hudShadowColor = argb)) },
                            label = { Text(label, fontSize = 10.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) }
                        )
                    }
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
        Text("Overlay Styles & Glass Features", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 16.sp)

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text("Rounded Corners", modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
            Switch(
                checked = themeSettings.isRounded,
                onCheckedChange = { checked ->
                    onUpdateThemeSettings(themeSettings.copy(isRounded = checked))
                }
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text("Glass Effect (Translucent & Blur)", modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
            Switch(
                checked = themeSettings.isGlass,
                onCheckedChange = { checked ->
                    onUpdateThemeSettings(themeSettings.copy(isGlass = checked))
                }
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
        Text("Screen & Display Modes", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 16.sp)

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Always Show Volume Overlay", fontWeight = FontWeight.SemiBold)
            }
            Switch(
                checked = displaySettings.volumeAlwaysOn,
                onCheckedChange = { checked ->
                    onUpdateDisplaySettings(displaySettings.copy(volumeAlwaysOn = checked))
                }
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Prevent Screen From Turning Off", fontWeight = FontWeight.SemiBold)
                Text("Keep screen awake while using the app", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = displaySettings.keepScreenOn,
                onCheckedChange = { checked ->
                    onUpdateDisplaySettings(displaySettings.copy(keepScreenOn = checked))
                }
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Immersive Mode (Hide Status Bar)", fontWeight = FontWeight.SemiBold)
                Text("Hide status bar on the play screen", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = displaySettings.immersiveMode,
                onCheckedChange = { checked ->
                    onUpdateDisplaySettings(displaySettings.copy(immersiveMode = checked))
                }
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
        Text("Edge Region Configuration", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 16.sp)

        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            val isDocked = displaySettings.artDisplayLayout == ArtLayoutOption.DOCKED
            val isSeparate = isDocked && displaySettings.separateTouchZones && !displaySettings.adaptiveDockedArt
            Text(
                text = if (isSeparate) "Number of Title Edge Regions: ${displaySettings.numEdgeRegions}" else "Number of Edge Regions: ${displaySettings.numEdgeRegions}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = if (isSeparate) "Configures active Title region slots (1 to 7) along top & bottom Title edges" else "Configures active region slots (1 to 7) along top & bottom screen edges",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Slider(
                value = displaySettings.numEdgeRegions.toFloat(),
                onValueChange = { newValue ->
                    onUpdateDisplaySettings(displaySettings.copy(numEdgeRegions = newValue.roundToInt()))
                },
                valueRange = 1f..7f,
                steps = 5
            )

            if (isSeparate) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Number of Art Edge Regions: ${displaySettings.numArtEdgeRegions}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Configures active Art region slots (1 to 7) along top & bottom Art edges",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Slider(
                    value = displaySettings.numArtEdgeRegions.toFloat(),
                    onValueChange = { newValue ->
                        onUpdateDisplaySettings(displaySettings.copy(numArtEdgeRegions = newValue.roundToInt()))
                    },
                    valueRange = 1f..7f,
                    steps = 5
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Edge Region Radial Fan Menus", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Long-pressing any edge region button pops up its assigned 12-item Radial Fan Menu",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = displaySettings.edgeButtonRadialMenu,
                    onCheckedChange = { checked ->
                        onUpdateDisplaySettings(displaySettings.copy(edgeButtonRadialMenu = checked))
                    }
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Long-Press Radial Menus for Options", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Long-pressing Repeat or Shuffle opens Radial Fan Menus (default). Disable for traditional pop-up modal dialogs.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = displaySettings.longPressRadialMenus,
                    onCheckedChange = { checked ->
                        onUpdateDisplaySettings(displaySettings.copy(longPressRadialMenus = checked))
                    }
                )
            }
        }
    }
}

@Composable
private fun ThemesSettingsContent(
    themeSettings: ThemeSettings,
    displaySettings: DisplaySettings,
    onUpdateDisplaySettings: (DisplaySettings) -> Unit = {},
    onSelectPreset: (String, Boolean) -> Unit,
    onOpenBgPicker: () -> Unit,
    onOpenSongPicker: () -> Unit,
    onOpenArtistPicker: () -> Unit,
    onOpenAlbumPicker: () -> Unit
) {
    Column {
        val isMatchAlbumArtActive = themeSettings.currentThemeName.equals("Match Album Art", ignoreCase = true) ||
                                    themeSettings.currentThemeName.equals("Auto By Art", ignoreCase = true) ||
                                    displaySettings.albumArtColors

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Match Album Art Theme", fontWeight = FontWeight.SemiBold)
                Text("Extract dynamic color palette from album art", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = isMatchAlbumArtActive,
                onCheckedChange = { checked ->
                    val newThemeName = if (checked) "Match Album Art" else "White on Grey"
                    onSelectPreset(newThemeName, checked)
                }
            )
        }

        if (isMatchAlbumArtActive) {
            Spacer(modifier = Modifier.height(8.dp))
            Text("Match Album Art Edge Focus", fontWeight = FontWeight.Bold)
            Text(
                "Prioritize center region, outer edges, or whole edge (with blending)",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp)
            ) {
                ArtColorPriority.entries.forEach { option ->
                    FilterChip(
                        selected = displaySettings.matchArtColorPriority == option,
                        border = menuFilterChipBorder(displaySettings.matchArtColorPriority == option),
                        onClick = {
                            onUpdateDisplaySettings(displaySettings.copy(matchArtColorPriority = option))
                        },
                        label = { Text(option.displayName) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("Color Presets", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

        ColorTheme.PRESETS.forEach { theme ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val isAuto = theme.name.equals("Match Album Art", ignoreCase = true) || theme.name.equals("Auto By Art", ignoreCase = true)
                        onSelectPreset(theme.name, isAuto)
                    }
                    .padding(vertical = 8.dp)
            ) {
                Text(
                    text = theme.name,
                    fontWeight = if (themeSettings.currentThemeName == theme.name) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.weight(1f)
                )
                if (themeSettings.currentThemeName == theme.name) {
                    Text("✓", color = MaterialTheme.colorScheme.primary)
                }
            }

            if (theme.name == "Custom" && themeSettings.currentThemeName == "Custom") {
                CustomColorPaintBucketsRow(
                    themeSettings = themeSettings,
                    onOpenBgPicker = onOpenBgPicker,
                    onOpenSongPicker = onOpenSongPicker,
                    onOpenArtistPicker = onOpenArtistPicker,
                    onOpenAlbumPicker = onOpenAlbumPicker
                )
            }
        }
    }
}

@Composable
private fun AboutSettingsContent(
    onOpenQuickStart: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    fun checkIsUnrestricted(): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        return pm?.isIgnoringBatteryOptimizations(context.packageName) == true
    }

    var isUnrestricted by remember { mutableStateOf(checkIsUnrestricted()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isUnrestricted = checkIsUnrestricted()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Background Playback & Battery Saver",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Android battery optimization may pause or stop background music services when the screen turns off. Setting TravelingTunes to 'Unrestricted' prevents background playback stops and notification loss.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isUnrestricted) "Battery Status: Unrestricted" else "Battery Status: Optimized (Restricted)",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = if (isUnrestricted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = if (isUnrestricted) "Background playback is protected from system sleep." else "Recommended: Tap to set TravelingTunes to Unrestricted.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = {
                            try {
                                val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                }
                                context.startActivity(intent)
                            } catch (_: Exception) {
                            }
                        }
                    ) {
                        Text(if (isUnrestricted) "Manage Settings" else "Unrestrict Battery", fontSize = 11.sp)
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                ListItem(
                    headlineContent = { Text("Show Quick Start Tutorial") },
                    supportingContent = { Text("Learn app gestures, controls, and playback tips") },
                    modifier = Modifier.clickable { onOpenQuickStart() }
                )
            }
        }

        Text(
            text = "Traveling Tunes v1.0",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}

@Composable
private fun StorageItemRow(
    title: String,
    subtitle: String,
    sizeText: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = sizeText,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun SystemLoggingSettingsContent(
    musicDatabase: MusicDatabase? = null,
    libraryStats: LibraryStats = LibraryStats(),
    onBackupSettings: () -> Unit = {},
    onRestoreSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    var selectedLogTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Backup & Restore App Settings", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Export all app settings or choose specific categories (Profiles, Display, Artwork, HUD, Themes, Gestures, Audio) to backup or restore.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onBackupSettings,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Backup Settings")
                    }
                    OutlinedButton(
                        onClick = onRestoreSettings,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Restore Settings")
                    }
                }
            }
        }
        var appCrashLogText by remember { mutableStateOf(CrashLogManager.getAppCrashLogHistoryText(context)) }
        var playbackErrorLogText by remember { mutableStateOf(CrashLogManager.getPlaybackErrorLogHistoryText(context)) }

        var songCount by remember { mutableIntStateOf(libraryStats.totalSongs) }
        var databaseBytes by remember { mutableLongStateOf(0L) }
        var albumArtCacheBytes by remember { mutableLongStateOf(0L) }
        var datastoreBytes by remember { mutableLongStateOf(0L) }
        var appTempCacheBytes by remember { mutableLongStateOf(0L) }

        fun calculateDirSize(dir: File?): Long {
            if (dir == null || !dir.exists()) return 0L
            if (dir.isFile) return dir.length()
            var total = 0L
            dir.listFiles()?.forEach { file ->
                total += if (file.isDirectory) calculateDirSize(file) else file.length()
            }
            return total
        }

        suspend fun refreshStorageMetrics() {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                if (musicDatabase != null) {
                    val stats = musicDatabase.getLibraryStats()
                    songCount = stats.totalSongs
                }
                val dbFile = context.getDatabasePath("music_database")
                databaseBytes = if (dbFile.exists()) dbFile.length() else 0L

                val artCacheDir = File(context.cacheDir, "album_art")
                albumArtCacheBytes = calculateDirSize(artCacheDir)

                val datastoreDir = File(context.filesDir, "datastore")
                datastoreBytes = calculateDirSize(datastoreDir)

                val tempCacheDir = context.cacheDir
                val tempTotal = calculateDirSize(tempCacheDir)
                appTempCacheBytes = (tempTotal - albumArtCacheBytes).coerceAtLeast(0L)
            }
        }

        LaunchedEffect(Unit) {
            refreshStorageMetrics()
        }

        fun formatBytes(bytes: Long): String {
            if (bytes <= 0) return "0 B"
            val units = arrayOf("B", "KB", "MB", "GB")
            val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt().coerceIn(0, units.size - 1)
            return "%.1f %s".format(Locale.US, bytes / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups])
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("App Memory & Storage Metrics", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(8.dp))

                StorageItemRow("Music Track Database", "$songCount indexed songs", formatBytes(databaseBytes))
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                StorageItemRow("Album Artwork Disk Cache", "Downloaded & auto-extracted cover art thumbnails", formatBytes(albumArtCacheBytes))
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                StorageItemRow("Settings & Preferences DataStore", "Stored key-value display, gesture & audio preferences", formatBytes(datastoreBytes))
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                StorageItemRow("Temporary App Cache", "Transient image & audio decoding buffers", formatBytes(appTempCacheBytes))
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("System Logs & Error History", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.primary)
                    IconButton(onClick = {
                        if (selectedLogTab == 2) {
                            com.travelingtunes.app.core.media.AutoHintLogger.clearLogs(context)
                        } else {
                            CrashLogManager.clearCrashLogs(context)
                            appCrashLogText = "No app crash logs recorded."
                            playbackErrorLogText = "No playback error logs recorded."
                        }
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = "Clear All Logs", tint = MaterialTheme.colorScheme.error)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                val autoHintEvents by com.travelingtunes.app.core.media.AutoHintLogger.hintEventsFlow.collectAsState()
                var showAutoHintDialogFromLogs by remember { mutableStateOf(false) }
                if (showAutoHintDialogFromLogs) {
                    AutoHintReportDialog(onDismiss = { showAutoHintDialogFromLogs = false })
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    FilterChip(
                        selected = selectedLogTab == 0,
                        border = menuFilterChipBorder(selectedLogTab == 0),
                        onClick = { selectedLogTab = 0 },
                        label = { Text("App Crashes") }
                    )
                    FilterChip(
                        selected = selectedLogTab == 1,
                        border = menuFilterChipBorder(selectedLogTab == 1),
                        onClick = { selectedLogTab = 1 },
                        label = { Text("Playback Errors") }
                    )
                    FilterChip(
                        selected = selectedLogTab == 2,
                        border = menuFilterChipBorder(selectedLogTab == 2),
                        onClick = { selectedLogTab = 2 },
                        label = { Text("Android Auto (${autoHintEvents.size})") }
                    )
                }

                var autoLogSearchQuery by remember { mutableStateOf("") }

                val rawLogText = when (selectedLogTab) {
                    0 -> appCrashLogText
                    1 -> playbackErrorLogText
                    else -> com.travelingtunes.app.core.media.AutoHintLogger.exportToMarkdownTableReport()
                }

                val currentLogText = remember(rawLogText, selectedLogTab, autoLogSearchQuery) {
                    if (selectedLogTab == 2 && autoLogSearchQuery.isNotBlank()) {
                        val q = autoLogSearchQuery.trim().lowercase()
                        rawLogText.lines().filter { line ->
                            line.lowercase().contains(q) || line.startsWith("|") || line.startsWith("#")
                        }.joinToString("\n")
                    } else {
                        rawLogText
                    }
                }

                if (selectedLogTab == 2) {
                    OutlinedTextField(
                        value = autoLogSearchQuery,
                        onValueChange = { autoLogSearchQuery = it },
                        placeholder = { Text("Filter Auto logs (e.g. sizeHintPx, gearhead, 63%, hints...)", fontSize = 11.sp) },
                        leadingIcon = {
                            Icon(androidx.compose.material.icons.Icons.Default.Search, contentDescription = "Search", modifier = Modifier.size(16.dp))
                        },
                        trailingIcon = {
                            if (autoLogSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { autoLogSearchQuery = "" }) {
                                    Icon(androidx.compose.material.icons.Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(14.dp))
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall
                    )
                }

                val isLogEmpty = currentLogText.startsWith("No ")

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                        .padding(8.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = currentLogText,
                        fontSize = 11.sp,
                        fontStyle = if (isLogEmpty) FontStyle.Italic else FontStyle.Normal,
                        color = if (isLogEmpty) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (!isLogEmpty) {
                        Button(
                            onClick = {
                                if (selectedLogTab == 2) {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                    clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("Android Auto Diagnostic Log", currentLogText))
                                    android.widget.Toast.makeText(context, "Android Auto log copied to clipboard", android.widget.Toast.LENGTH_SHORT).show()
                                } else {
                                    CrashLogManager.shareCrashLog(context, currentLogText)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (selectedLogTab == 2) "Copy Auto Log" else "Share Log")
                        }
                    }

                    if (selectedLogTab == 2) {
                        OutlinedButton(
                            onClick = { showAutoHintDialogFromLogs = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Assessment, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Open Table Dialog")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AndroidAutoSettingsContent(
    displaySettings: DisplaySettings,
    onUpdateDisplaySettings: (DisplaySettings) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Card 1: Root Browse Category Preference Order (Re-orderable)
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Browse Category Preference Order",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Re-order how music categories appear when browsing on your Android Auto screen",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                val currentCatOrder = displaySettings.autoCategoryOrder
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        currentCatOrder.forEachIndexed { index, category ->
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DragHandle,
                                        contentDescription = "Drag handle",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "${index + 1}. ${category.displayName}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (index > 0) {
                                        IconButton(
                                            onClick = {
                                                val newOrder = currentCatOrder.toMutableList()
                                                val temp = newOrder[index]
                                                newOrder[index] = newOrder[index - 1]
                                                newOrder[index - 1] = temp
                                                onUpdateDisplaySettings(displaySettings.copy(autoCategoryOrder = newOrder))
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.KeyboardArrowUp,
                                                contentDescription = "Move Up"
                                            )
                                        }
                                    }
                                    if (index < currentCatOrder.size - 1) {
                                        IconButton(
                                            onClick = {
                                                val newOrder = currentCatOrder.toMutableList()
                                                val temp = newOrder[index]
                                                newOrder[index] = newOrder[index + 1]
                                                newOrder[index + 1] = temp
                                                onUpdateDisplaySettings(displaySettings.copy(autoCategoryOrder = newOrder))
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.KeyboardArrowDown,
                                                contentDescription = "Move Down"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Card 2: Display Title Preference Order (Re-orderable)
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Display Title Preference Order",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Re-order title metadata fields (Artist, Song, Album)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                val currentTitleOrder = displaySettings.titleOrder
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        currentTitleOrder.forEachIndexed { index, rowType ->
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DragHandle,
                                        contentDescription = "Drag handle",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "${index + 1}. ${rowType.displayName}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (index > 0) {
                                        IconButton(
                                            onClick = {
                                                val newOrder = currentTitleOrder.toMutableList()
                                                val temp = newOrder[index]
                                                newOrder[index] = newOrder[index - 1]
                                                newOrder[index - 1] = temp
                                                onUpdateDisplaySettings(displaySettings.copy(titleOrder = newOrder))
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.KeyboardArrowUp,
                                                contentDescription = "Move Up"
                                            )
                                        }
                                    }
                                    if (index < currentTitleOrder.size - 1) {
                                        IconButton(
                                            onClick = {
                                                val newOrder = currentTitleOrder.toMutableList()
                                                val temp = newOrder[index]
                                                newOrder[index] = newOrder[index + 1]
                                                newOrder[index + 1] = temp
                                                onUpdateDisplaySettings(displaySettings.copy(titleOrder = newOrder))
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.KeyboardArrowDown,
                                                contentDescription = "Move Down"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Card 3: Android Auto Action Buttons & Order (Re-orderable)
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Android Auto Action Buttons",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Configure and re-order playback control buttons displayed on your Android Auto media player screen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                val currentAutoButtons = displaySettings.autoActionButtonOrder
                var showAddAutoDropdown by remember { mutableStateOf(false) }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        currentAutoButtons.forEachIndexed { index, action ->
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DragHandle,
                                        contentDescription = "Drag handle",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "${index + 1}. ${action.displayName}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (index > 0) {
                                        IconButton(
                                            onClick = {
                                                val newOrder = currentAutoButtons.toMutableList()
                                                val temp = newOrder[index]
                                                newOrder[index] = newOrder[index - 1]
                                                newOrder[index - 1] = temp
                                                onUpdateDisplaySettings(displaySettings.copy(autoActionButtonOrder = newOrder))
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.KeyboardArrowUp,
                                                contentDescription = "Move Up"
                                            )
                                        }
                                    }
                                    if (index < currentAutoButtons.size - 1) {
                                        IconButton(
                                            onClick = {
                                                val newOrder = currentAutoButtons.toMutableList()
                                                val temp = newOrder[index]
                                                newOrder[index] = newOrder[index + 1]
                                                newOrder[index + 1] = temp
                                                onUpdateDisplaySettings(displaySettings.copy(autoActionButtonOrder = newOrder))
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.KeyboardArrowDown,
                                                contentDescription = "Move Down"
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            val newOrder = currentAutoButtons.toMutableList().apply { removeAt(index) }
                                            onUpdateDisplaySettings(displaySettings.copy(autoActionButtonOrder = newOrder))
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Remove Action",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }

                        val availableAutoActions = GestureAction.entries.filter {
                            it != GestureAction.UNASSIGNED &&
                            it !in currentAutoButtons
                        }

                        if (availableAutoActions.isNotEmpty()) {
                            Box(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                                OutlinedButton(
                                    onClick = { showAddAutoDropdown = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Action Button")
                                }

                                if (showAddAutoDropdown) {
                                    ActionSelectionDialog(
                                        title = "Add Action Button",
                                        excludeRadialMenu = false,
                                        excludeUnassigned = true,
                                        onDismissRequest = { showAddAutoDropdown = false },
                                        onActionSelected = { act ->
                                            if (act !in currentAutoButtons) {
                                                val newOrder = currentAutoButtons.toMutableList().apply { add(act) }
                                                onUpdateDisplaySettings(displaySettings.copy(autoActionButtonOrder = newOrder))
                                            }
                                            showAddAutoDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Card 4: Android Auto Display & Behavior Options
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Android Auto Options",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Toggle: Show Album Art
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Show Album Art in Auto",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Display album cover artwork on vehicle screen items",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = displaySettings.autoShowAlbumArt,
                        onCheckedChange = { checked ->
                            onUpdateDisplaySettings(displaySettings.copy(autoShowAlbumArt = checked))
                        }
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                // Layout: Album Browse Style
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Album Browse Style",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Display albums in grid or list view on car screen",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = displaySettings.autoAlbumStyleGrid,
                            border = menuFilterChipBorder(displaySettings.autoAlbumStyleGrid),
                            onClick = {
                                onUpdateDisplaySettings(displaySettings.copy(autoAlbumStyleGrid = true))
                            },
                            label = { Text("Grid") }
                        )
                        FilterChip(
                            selected = !displaySettings.autoAlbumStyleGrid,
                            border = menuFilterChipBorder(!displaySettings.autoAlbumStyleGrid),
                            onClick = {
                                onUpdateDisplaySettings(displaySettings.copy(autoAlbumStyleGrid = false))
                            },
                            label = { Text("List") }
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                // Layout: Artist Browse Style
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Artist Browse Style",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Display artists in list or grid view on car screen",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = displaySettings.autoArtistStyleGrid,
                            border = menuFilterChipBorder(displaySettings.autoArtistStyleGrid),
                            onClick = {
                                onUpdateDisplaySettings(displaySettings.copy(autoArtistStyleGrid = true))
                            },
                            label = { Text("Grid") }
                        )
                        FilterChip(
                            selected = !displaySettings.autoArtistStyleGrid,
                            border = menuFilterChipBorder(!displaySettings.autoArtistStyleGrid),
                            onClick = {
                                onUpdateDisplaySettings(displaySettings.copy(autoArtistStyleGrid = false))
                            },
                            label = { Text("List") }
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                // Toggle: Auto-Play on Connect
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-Play on Connect",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Automatically resume playback when connected to Android Auto",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = displaySettings.autoAutoplayOnConnect,
                        onCheckedChange = { checked ->
                            onUpdateDisplaySettings(displaySettings.copy(autoAutoplayOnConnect = checked))
                        }
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                // Toggle: Voice Search Support
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Voice Search Support",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Enable voice search and Google Assistant media integration",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = displaySettings.autoVoiceSearch,
                        onCheckedChange = { checked ->
                            onUpdateDisplaySettings(displaySettings.copy(autoVoiceSearch = checked))
                        }
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                // Collapsible Section: Advanced Art Tweaks
                var showAdvancedArtTweaks by remember { mutableStateOf(false) }
                val context = LocalContext.current

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAdvancedArtTweaks = !showAdvancedArtTweaks }
                        .padding(vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Advanced Art Tweaks",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Safe zone ratio & letterbox background padding style for Android Auto",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { showAdvancedArtTweaks = !showAdvancedArtTweaks }) {
                        Icon(
                            imageVector = if (showAdvancedArtTweaks) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = if (showAdvancedArtTweaks) "Collapse" else "Expand"
                        )
                    }
                }

                if (showAdvancedArtTweaks) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, start = 8.dp, end = 8.dp)
                    ) {
                        // Toggle: Adaptive Auto-Scaling
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Adaptive Auto-Scaling",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Presents 100% full square art for large views and safe-zone padding for small split-screen views",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = displaySettings.autoAdaptiveScaling,
                                onCheckedChange = { checked ->
                                    onUpdateDisplaySettings(displaySettings.copy(autoAdaptiveScaling = checked))
                                }
                            )
                        }

                        HorizontalDivider(modifier = Modifier.padding(bottom = 12.dp))

                        // Size 1: Full Screen View (Always 100% Original Art)
                        Text(
                            text = "Full Screen View: 100% (Original Art)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Full screen view always uses the original artwork at 100% full scale.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(modifier = Modifier.padding(bottom = 12.dp))

                        // Size 2: Scale for Split View without Suggestions
                        val currentPercent = (displaySettings.autoSafeZoneRatio * 100).toInt()
                        Text(
                            text = "Scale for Split View without Suggestions: $currentPercent%",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Safe-zone artwork scale for split-screen views when maps or travel suggestions are not shown.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        var localAutoSafeZoneRatio by remember(displaySettings.autoSafeZoneRatio) { mutableFloatStateOf(displaySettings.autoSafeZoneRatio) }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Slider(
                                value = localAutoSafeZoneRatio,
                                onValueChange = { newValue -> localAutoSafeZoneRatio = newValue },
                                onValueChangeFinished = {
                                    onUpdateDisplaySettings(displaySettings.copy(autoSafeZoneRatio = localAutoSafeZoneRatio))
                                },
                                valueRange = 0.20f..1.00f,
                                steps = 79,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    val fingerprint = com.travelingtunes.app.core.media.captureCurrentAutoViewFingerprint(
                                        context = context,
                                        isMapsSuggestions = false,
                                        customRatio = localAutoSafeZoneRatio
                                    )
                                    onUpdateDisplaySettings(displaySettings.copy(
                                        autoSafeZoneRatio = localAutoSafeZoneRatio,
                                        learnedStandardViewFingerprint = fingerprint
                                    ))
                                    com.travelingtunes.app.core.media.MusicPlaybackService.activeAutoSafeZoneRatio = localAutoSafeZoneRatio
                                    com.travelingtunes.app.core.media.AutoArtworkCache.clearCache(context)
                                    com.travelingtunes.app.core.media.MusicPlaybackService.instance?.refreshCurrentTrackArtworkForAuto()

                                    val infoStr = if (fingerprint.sizeHintPx > 0) "${fingerprint.sizeHintPx}px hint" else "${fingerprint.width}x${fingerprint.height}"
                                    android.widget.Toast.makeText(context, "Captured view ($infoStr) & applied ${(localAutoSafeZoneRatio * 100).toInt()}% scale to Android Auto!", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Default.AutoFixHigh,
                                    contentDescription = "Capture / Learn This View",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        displaySettings.learnedStandardViewFingerprint?.let { learned ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp)
                            ) {
                                val infoStr = if (learned.sizeHintPx > 0) "${learned.sizeHintPx}px size hint" else "${learned.width}x${learned.height}"
                                val pctStr = (learned.customRatio * 100).toInt()
                                Text(
                                    text = "Learned View: $infoStr @ $pctStr%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Clear",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.clickable {
                                        onUpdateDisplaySettings(displaySettings.copy(learnedStandardViewFingerprint = null))
                                    }
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(bottom = 12.dp)
                        ) {
                            val presetValues = listOf(
                                0.50f to "50% (Compact)",
                                0.65f to "65% (Small Split)",
                                0.76f to "76% (Default)",
                                1.00f to "100% (Full)"
                            )
                            presetValues.forEach { (ratio, label) ->
                                val isSelected = Math.abs(displaySettings.autoSafeZoneRatio - ratio) < 0.02f
                                FilterChip(
                                    selected = isSelected,
                                    border = menuFilterChipBorder(isSelected),
                                    onClick = {
                                        onUpdateDisplaySettings(displaySettings.copy(autoSafeZoneRatio = ratio))
                                    },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        HorizontalDivider(modifier = Modifier.padding(bottom = 12.dp))

                        // Size 3: Scale for Split View with Suggestions
                        val mapsPercent = (displaySettings.autoMapsSafeZoneRatio * 100).toInt()
                        Text(
                            text = "Scale for Split View with Suggestions: $mapsPercent%",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Safe-zone artwork scale for split-screen views when maps or travel suggestions card is shown.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        var localAutoMapsSafeZoneRatio by remember(displaySettings.autoMapsSafeZoneRatio) { mutableFloatStateOf(displaySettings.autoMapsSafeZoneRatio) }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Slider(
                                value = localAutoMapsSafeZoneRatio,
                                onValueChange = { newValue -> localAutoMapsSafeZoneRatio = newValue },
                                onValueChangeFinished = {
                                    onUpdateDisplaySettings(displaySettings.copy(autoMapsSafeZoneRatio = localAutoMapsSafeZoneRatio))
                                },
                                valueRange = 0.20f..1.00f,
                                steps = 79,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    val fingerprint = com.travelingtunes.app.core.media.captureCurrentAutoViewFingerprint(
                                        context = context,
                                        isMapsSuggestions = true,
                                        customRatio = localAutoMapsSafeZoneRatio
                                    )
                                    onUpdateDisplaySettings(displaySettings.copy(
                                        autoMapsSafeZoneRatio = localAutoMapsSafeZoneRatio,
                                        learnedMapsViewFingerprint = fingerprint
                                    ))
                                    com.travelingtunes.app.core.media.MusicPlaybackService.activeAutoSafeZoneRatio = localAutoMapsSafeZoneRatio
                                    com.travelingtunes.app.core.media.AutoArtworkCache.clearCache(context)
                                    com.travelingtunes.app.core.media.MusicPlaybackService.instance?.refreshCurrentTrackArtworkForAuto()

                                    val infoStr = if (fingerprint.sizeHintPx > 0) "${fingerprint.sizeHintPx}px hint" else "${fingerprint.width}x${fingerprint.height}"
                                    android.widget.Toast.makeText(context, "Captured view ($infoStr) & applied ${(localAutoMapsSafeZoneRatio * 100).toInt()}% scale to Android Auto!", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Default.AutoFixHigh,
                                    contentDescription = "Capture / Learn This View",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        displaySettings.learnedMapsViewFingerprint?.let { learned ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp)
                            ) {
                                val infoStr = if (learned.sizeHintPx > 0) "${learned.sizeHintPx}px size hint" else "${learned.width}x${learned.height}"
                                val pctStr = (learned.customRatio * 100).toInt()
                                Text(
                                    text = "Learned View: $infoStr @ $pctStr%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Clear",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.clickable {
                                        onUpdateDisplaySettings(displaySettings.copy(learnedMapsViewFingerprint = null))
                                    }
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(bottom = 12.dp)
                        ) {
                            val mapsPresetValues = listOf(
                                0.50f to "50% (Compact)",
                                0.63f to "63% (Default)",
                                0.75f to "75% (Medium)",
                                1.00f to "100% (Full)"
                            )
                            mapsPresetValues.forEach { (ratio, label) ->
                                val isSelected = Math.abs(displaySettings.autoMapsSafeZoneRatio - ratio) < 0.02f
                                FilterChip(
                                    selected = isSelected,
                                    border = menuFilterChipBorder(isSelected),
                                    onClick = {
                                        onUpdateDisplaySettings(displaySettings.copy(autoMapsSafeZoneRatio = ratio))
                                    },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                        Text(
                            text = "Background Padding Style",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Controls how letterbox area outside the safe zone is rendered.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(bottom = 12.dp)
                        ) {
                            val isFill = displaySettings.autoArtPaddingMode.equals("FILL", ignoreCase = true)
                            val isStretch = displaySettings.autoArtPaddingMode.equals("STRETCH", ignoreCase = true)
                            val isEcho = displaySettings.autoArtPaddingMode.equals("ECHO", ignoreCase = true)
                            val isBlur = displaySettings.autoArtPaddingMode.equals("BLUR", ignoreCase = true)
                            FilterChip(
                                selected = isFill,
                                border = menuFilterChipBorder(isFill),
                                onClick = {
                                    onUpdateDisplaySettings(displaySettings.copy(autoArtPaddingMode = "FILL"))
                                },
                                label = { Text("Solid Fill", style = MaterialTheme.typography.labelSmall) }
                            )
                            FilterChip(
                                selected = isStretch,
                                border = menuFilterChipBorder(isStretch),
                                onClick = {
                                    onUpdateDisplaySettings(displaySettings.copy(autoArtPaddingMode = "STRETCH"))
                                },
                                label = { Text("Stretch Edges", style = MaterialTheme.typography.labelSmall) }
                            )
                            FilterChip(
                                selected = isEcho,
                                border = menuFilterChipBorder(isEcho),
                                onClick = {
                                    onUpdateDisplaySettings(displaySettings.copy(autoArtPaddingMode = "ECHO"))
                                },
                                label = { Text("Echo Art", style = MaterialTheme.typography.labelSmall) }
                            )
                            FilterChip(
                                selected = isBlur,
                                border = menuFilterChipBorder(isBlur),
                                onClick = {
                                    onUpdateDisplaySettings(displaySettings.copy(autoArtPaddingMode = "BLUR"))
                                },
                                label = { Text("Blurred Art", style = MaterialTheme.typography.labelSmall) }
                            )
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                        Text(
                            text = "Default Panel Mode Fallback",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Control fallback format for head units that omit display size hints.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        val fallbackOptions = com.travelingtunes.app.core.model.AutoPanelFallbackMode.entries
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(bottom = 12.dp)
                        ) {
                            fallbackOptions.forEach { option ->
                                val isSelected = displaySettings.autoPanelFallbackMode == option
                                FilterChip(
                                    selected = isSelected,
                                    border = menuFilterChipBorder(isSelected),
                                    onClick = {
                                        onUpdateDisplaySettings(displaySettings.copy(autoPanelFallbackMode = option))
                                    },
                                    label = { Text(option.displayName, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                        val activePanelName = com.travelingtunes.app.core.media.MusicPlaybackService.activeAutoPanelType?.name ?: "Auto / Default"
                        val sizeHintText = if (com.travelingtunes.app.core.media.MusicPlaybackService.activeAutoDisplaySizeHintPx > 0) {
                            "${com.travelingtunes.app.core.media.MusicPlaybackService.activeAutoDisplaySizeHintPx}px"
                        } else {
                            "None"
                        }
                        val connectionStatus = if (com.travelingtunes.app.core.media.MusicPlaybackService.isAutoControllerConnected) "Connected" else "Disconnected"

                        Text(
                            text = "Active Auto Session Status: $connectionStatus",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Panel Mode: $activePanelName | Size Hint: $sizeHintText",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        var showAutoHintDialog by remember { mutableStateOf(false) }
                        if (showAutoHintDialog) {
                            AutoHintReportDialog(onDismiss = { showAutoHintDialog = false })
                        }

                        Button(
                            onClick = { showAutoHintDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Default.Assessment,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("View Android Auto Screen Hint Diagnostic Log")
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = {
                                AutoArtworkCache.clearCache(context)
                                android.widget.Toast.makeText(context, "Android Auto artwork cache cleared", android.widget.Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Clear Android Auto Artwork Cache")
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Card 4: Traveling Mode & Volume Controls
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Traveling Mode & Volume Controls",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Toggle: Traveling Mode
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Traveling Mode",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Manually engage traveling mode for traveling-optimized behavior",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = displaySettings.drivingModeEnabled,
                        onCheckedChange = { checked ->
                            onUpdateDisplaySettings(
                                displaySettings.copy(
                                    drivingModeEnabled = checked,
                                    autoSpeedVolumeEnabled = if (!checked) false else displaySettings.autoSpeedVolumeEnabled,
                                    autoAmbientNoiseEnabled = if (!checked) false else displaySettings.autoAmbientNoiseEnabled
                                )
                            )
                        }
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                // Toggle: Automatically Enable Traveling Mode
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Automatically Enable Traveling Mode",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Engage traveling mode automatically when vehicular motion is detected",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = displaySettings.autoEnableDrivingMode,
                        onCheckedChange = { checked ->
                            onUpdateDisplaySettings(displaySettings.copy(autoEnableDrivingMode = checked))
                        }
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                // Hierarchically attached volume adjustments under Traveling Mode
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp)
                ) {
                    // Toggle: Speed-Based Volume Adjustment (Volume by Speed)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Speed-Based Volume Adjustment",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Automatically adjust volume based on vehicle speed",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = displaySettings.autoSpeedVolumeEnabled,
                            onCheckedChange = { checked ->
                                onUpdateDisplaySettings(
                                    displaySettings.copy(
                                        autoSpeedVolumeEnabled = checked,
                                        drivingModeEnabled = if (checked) true else displaySettings.drivingModeEnabled
                                    )
                                )
                            }
                        )
                    }

                    if (displaySettings.autoSpeedVolumeEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))

                        // Speed Unit Selector
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Speed Unit",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Choose units for speed measurements",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = displaySettings.autoSpeedUnit.equals("MPH", ignoreCase = true),
                                    onClick = {
                                        onUpdateDisplaySettings(displaySettings.copy(autoSpeedUnit = "MPH"))
                                    },
                                    label = { Text("MPH") }
                                )
                                FilterChip(
                                    selected = displaySettings.autoSpeedUnit.equals("KPH", ignoreCase = true),
                                    onClick = {
                                        onUpdateDisplaySettings(displaySettings.copy(autoSpeedUnit = "KPH"))
                                    },
                                    label = { Text("KPH") }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Configurable Default Volume
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Configurable Default Volume",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "${displaySettings.autoDefaultVolume}%",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "Baseline volume level before speed-based increase",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = displaySettings.autoDefaultVolume.toFloat(),
                                onValueChange = { value ->
                                    onUpdateDisplaySettings(displaySettings.copy(autoDefaultVolume = value.roundToInt()))
                                },
                                valueRange = 0f..100f,
                                steps = 99
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Minimum Speed Threshold
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Minimum Speed Threshold",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "${displaySettings.autoMinSpeedThreshold.roundToInt()} ${displaySettings.autoSpeedUnit}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "Speed at which volume auto-increase begins",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = displaySettings.autoMinSpeedThreshold,
                                onValueChange = { value ->
                                    onUpdateDisplaySettings(displaySettings.copy(autoMinSpeedThreshold = value))
                                },
                                valueRange = 5f..60f,
                                steps = 54
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Rate-of-Increase Ratio
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Volume Increase Rate",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "${"%.1f".format(displaySettings.autoSpeedVolumeRatio)} vol step / 10 ${displaySettings.autoSpeedUnit}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "Rate of volume increase per 10 ${displaySettings.autoSpeedUnit} above threshold",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = displaySettings.autoSpeedVolumeRatio,
                                onValueChange = { value ->
                                    onUpdateDisplaySettings(displaySettings.copy(autoSpeedVolumeRatio = value))
                                },
                                valueRange = 0.1f..5.0f,
                                steps = 48
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    // Toggle: Ambient Noise
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ambient Noise",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Listens for ambient sound level and raises volume to compensate",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = displaySettings.autoAmbientNoiseEnabled,
                            onCheckedChange = { checked ->
                                onUpdateDisplaySettings(
                                    displaySettings.copy(
                                        autoAmbientNoiseEnabled = checked,
                                        drivingModeEnabled = if (checked) true else displaySettings.drivingModeEnabled
                                    )
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ButtonsSettingsContent(
    displaySettings: DisplaySettings,
    onUpdateDisplaySettings: (DisplaySettings) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SmartButton,
                        contentDescription = "Mini-Player",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Mini-Player Action Buttons",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Configure and re-order playback control buttons displayed in your system notification and mini-player controls.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))

                val currentButtons = displaySettings.miniPlayerActionButtonOrder
                var showAddDropdown by remember { mutableStateOf(false) }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        currentButtons.forEachIndexed { index, action ->
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DragHandle,
                                        contentDescription = "Drag handle",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "${index + 1}. ${action.displayName}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (index > 0) {
                                        IconButton(
                                            onClick = {
                                                val newOrder = currentButtons.toMutableList()
                                                val temp = newOrder[index]
                                                newOrder[index] = newOrder[index - 1]
                                                newOrder[index - 1] = temp
                                                onUpdateDisplaySettings(displaySettings.copy(miniPlayerActionButtonOrder = newOrder))
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.KeyboardArrowUp,
                                                contentDescription = "Move Up"
                                            )
                                        }
                                    }
                                    if (index < currentButtons.size - 1) {
                                        IconButton(
                                            onClick = {
                                                val newOrder = currentButtons.toMutableList()
                                                val temp = newOrder[index]
                                                newOrder[index] = newOrder[index + 1]
                                                newOrder[index + 1] = temp
                                                onUpdateDisplaySettings(displaySettings.copy(miniPlayerActionButtonOrder = newOrder))
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.KeyboardArrowDown,
                                                contentDescription = "Move Down"
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            val newOrder = currentButtons.toMutableList().apply { removeAt(index) }
                                            onUpdateDisplaySettings(displaySettings.copy(miniPlayerActionButtonOrder = newOrder))
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Remove Action",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }

                        val availableActions = GestureAction.entries.filter {
                            it != GestureAction.UNASSIGNED &&
                            it !in currentButtons
                        }

                        if (availableActions.isNotEmpty()) {
                            Box(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                                OutlinedButton(
                                    onClick = { showAddDropdown = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Action Button")
                                }

                                if (showAddDropdown) {
                                    ActionSelectionDialog(
                                        title = "Add Action Button",
                                        excludeRadialMenu = false,
                                        excludeUnassigned = true,
                                        onDismissRequest = { showAddDropdown = false },
                                        onActionSelected = { act ->
                                            if (act !in currentButtons) {
                                                val newOrder = currentButtons.toMutableList().apply { add(act) }
                                                onUpdateDisplaySettings(displaySettings.copy(miniPlayerActionButtonOrder = newOrder))
                                            }
                                            showAddDropdown = false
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
}

@Composable
private fun ConnectedToSettingsContent(
    settingsDataStore: SettingsDataStore
) {
    val connectedDevices by settingsDataStore.connectedDevicesFlow.collectAsState(initial = emptyList())
    val coroutineScope = rememberCoroutineScope()

    var deviceToAddActionFor by remember { mutableStateOf<ConnectedDevice?>(null) }
    var showAddDeviceDialog by remember { mutableStateOf(false) }
    var newDeviceName by remember { mutableStateOf("") }
    var newDeviceType by remember { mutableStateOf(ConnectedDeviceType.BLUETOOTH) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section Header
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Devices,
                        contentDescription = "Connected Devices",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Connected to ...",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Configure custom action workflows to execute when specific audio devices connect (Bluetooth, Android Auto, Wired Headphones, etc.).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Connected Device History (${connectedDevices.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            TextButton(onClick = { showAddDeviceDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Device")
            }
        }

        if (connectedDevices.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.BluetoothSearching,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                    Text(
                        text = "No Connected Devices Recorded Yet",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Devices will automatically appear here when connected via Bluetooth, Android Auto, or wired headphones. You can also manually add a device above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        } else {
            connectedDevices.forEach { device ->
                ConnectedDeviceItemCard(
                    device = device,
                    onAddActionClick = { deviceToAddActionFor = device },
                    onUpdateActions = { newActions ->
                        coroutineScope.launch {
                            settingsDataStore.updateDeviceActions(device.id, newActions)
                        }
                    },
                    onRemoveDevice = {
                        coroutineScope.launch {
                            settingsDataStore.removeConnectedDevice(device.id)
                        }
                    }
                )
            }
        }
    }

    // Add Action Dialog
    deviceToAddActionFor?.let { device ->
        AddActionDialog(
            device = device,
            onDismiss = { deviceToAddActionFor = null },
            onSelectAction = { selectedAction ->
                val updatedActions = device.actions + selectedAction
                coroutineScope.launch {
                    settingsDataStore.updateDeviceActions(device.id, updatedActions)
                }
                deviceToAddActionFor = null
            }
        )
    }

    // Add Device Manual Dialog
    if (showAddDeviceDialog) {
        AlertDialog(
            onDismissRequest = { showAddDeviceDialog = false },
            title = { Text("Add Connected Device") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    androidx.compose.material3.OutlinedTextField(
                        value = newDeviceName,
                        onValueChange = { newDeviceName = it },
                        label = { Text("Device Name") },
                        placeholder = { Text("e.g. My Car, Headphones") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Text(
                        text = "Device Type",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Column {
                        ConnectedDeviceType.entries.forEach { type ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { newDeviceType = type }
                                    .padding(vertical = 4.dp)
                            ) {
                                RadioButton(
                                    selected = (newDeviceType == type),
                                    onClick = { newDeviceType = type }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(type.displayName)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val name = newDeviceName.ifBlank { newDeviceType.displayName }
                        val id = "manual_${newDeviceType.name.lowercase()}_${System.currentTimeMillis()}"
                        coroutineScope.launch {
                            settingsDataStore.recordDeviceConnected(id, name, newDeviceType)
                        }
                        showAddDeviceDialog = false
                        newDeviceName = ""
                    }
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDeviceDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ConnectedDeviceItemCard(
    device: ConnectedDevice,
    onAddActionClick: () -> Unit,
    onUpdateActions: (List<GestureAction>) -> Unit,
    onRemoveDevice: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row: Device Name & Type Icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    val icon = when (device.type) {
                        ConnectedDeviceType.BLUETOOTH -> Icons.Default.BluetoothConnected
                        ConnectedDeviceType.ANDROID_AUTO -> Icons.Default.DirectionsCar
                        ConnectedDeviceType.WIRED_HEADPHONES -> Icons.Default.Headphones
                        ConnectedDeviceType.CAST -> Icons.Default.CastConnected
                        ConnectedDeviceType.OTHER -> Icons.Default.Devices
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = device.type.displayName,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = device.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${device.type.displayName} • ${if (device.actions.isEmpty()) "Do nothing on connect" else "${device.actions.size} action(s)"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(onClick = onRemoveDevice) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Remove Device",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Indented Action List
            if (device.actions.isEmpty()) {
                Text(
                    text = "No actions assigned. Default: Do nothing on connect.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    modifier = Modifier.padding(start = 32.dp)
                )
            } else {
                Column(
                    modifier = Modifier.padding(start = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    device.actions.forEachIndexed { index, action ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "${index + 1}.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = action.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Move Up
                                IconButton(
                                    onClick = {
                                        if (index > 0) {
                                            val mutable = device.actions.toMutableList()
                                            val item = mutable.removeAt(index)
                                            mutable.add(index - 1, item)
                                            onUpdateActions(mutable)
                                        }
                                    },
                                    enabled = index > 0,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowUp,
                                        contentDescription = "Move Up"
                                    )
                                }

                                // Move Down
                                IconButton(
                                    onClick = {
                                        if (index < device.actions.size - 1) {
                                            val mutable = device.actions.toMutableList()
                                            val item = mutable.removeAt(index)
                                            mutable.add(index + 1, item)
                                            onUpdateActions(mutable)
                                        }
                                    },
                                    enabled = index < device.actions.size - 1,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Move Down"
                                    )
                                }

                                // Remove "-" button
                                IconButton(
                                    onClick = {
                                        val mutable = device.actions.toMutableList()
                                        mutable.removeAt(index)
                                        onUpdateActions(mutable)
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.RemoveCircleOutline,
                                        contentDescription = "Remove Action",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Add Action "+" button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 32.dp),
                horizontalArrangement = Arrangement.Start
            ) {
                OutlinedButton(
                    onClick = onAddActionClick,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Action",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Action")
                }
            }
        }
    }
}

@Composable
private fun AddActionDialog(
    device: ConnectedDevice,
    onDismiss: () -> Unit,
    onSelectAction: (GestureAction) -> Unit
) {
    val availableActions = remember {
        listOf(
            GestureAction.PLAY_PAUSE,
            GestureAction.PLAY,
            GestureAction.PAUSE,
            GestureAction.SHUFFLE_ALL_SONGS,
            GestureAction.PLAY_CURRENT_ALBUM,
            GestureAction.PLAY_CURRENT_ARTIST,
            GestureAction.NEXT,
            GestureAction.PREVIOUS,
            GestureAction.TOGGLE_SHUFFLE,
            GestureAction.TOGGLE_REPEAT,
            GestureAction.VOLUME_UP,
            GestureAction.VOLUME_DOWN,
            GestureAction.FAST_FORWARD,
            GestureAction.REWIND
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Action for ${device.name}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                availableActions.forEach { action ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectAction(action) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = action.displayName,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Icon(
                            imageVector = Icons.Default.AddCircleOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun ProfilesSettingsContent(
    settingsDataStore: SettingsDataStore
) {
    val coroutineScope = rememberCoroutineScope()
    val profiles by settingsDataStore.profilesFlow.collectAsState(initial = listOf(Profile.DEFAULT, Profile.TRAVELING))
    val activeProfile by settingsDataStore.activeProfileFlow.collectAsState(initial = Profile.DEFAULT)
    val activeStack by settingsDataStore.activeProfileStackFlow.collectAsState(initial = listOf(Profile.DEFAULT))
    val selectionMode by settingsDataStore.profileSelectionModeFlow.collectAsState(initial = ProfileSelectionMode.MENU)
    val switchTargets by settingsDataStore.profileSwitchTargetsFlow.collectAsState(initial = listOf(Profile.DEFAULT_ID, Profile.TRAVELING_ID))

    var showCreateDialog by remember { mutableStateOf(false) }
    var newProfileName by remember { mutableStateOf("") }
    var newProfileEmoji by remember { mutableStateOf("🏷️") }
    var newProfileParentId by remember { mutableStateOf(Profile.DEFAULT_ID) }

    var renamingProfileId by remember { mutableStateOf<String?>(null) }
    var renamingName by remember { mutableStateOf("") }
    var renamingEmoji by remember { mutableStateOf("🏷️") }
    var renamingParentId by remember { mutableStateOf<String?>(null) }

    var copyingProfile by remember { mutableStateOf<Profile?>(null) }
    var copyName by remember { mutableStateOf("") }
    var copyEmoji by remember { mutableStateOf("🏷️") }

    var showMoveSettingsDialog by remember { mutableStateOf(false) }
    var moveSourceProfileId by remember { mutableStateOf<String?>(null) }
    var moveTargetProfileId by remember { mutableStateOf<String?>(null) }
    var selectedMoveKeys by remember { mutableStateOf(setOf<String>()) }

    var expandedProfiles by remember { mutableStateOf(setOf<String>()) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Active Profile Stack & Priority Card
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Active Profile Stack (Priority Order)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Profiles near the top override profiles below them. Multiple profiles can be active together.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                activeStack.forEachIndexed { index, profile ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("#${index + 1}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                            MonochromeEmojiIcon(emoji = profile.emoji, tint = MaterialTheme.colorScheme.primary, iconSize = 20.dp)
                            Text(profile.name, fontWeight = FontWeight.Medium)
                            if (index == 0) {
                                Text("(Primary)", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                        }

                        Row {
                            if (index > 0) {
                                IconButton(
                                    onClick = {
                                        val newStack = activeStack.map { it.id }.toMutableList().apply {
                                            val tmp = this[index]
                                            this[index] = this[index - 1]
                                            this[index - 1] = tmp
                                        }
                                        coroutineScope.launch {
                                            settingsDataStore.setActiveProfileStack(newStack)
                                        }
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Move Up")
                                }
                            }
                            if (index < activeStack.size - 1) {
                                IconButton(
                                    onClick = {
                                        val newStack = activeStack.map { it.id }.toMutableList().apply {
                                            val tmp = this[index]
                                            this[index] = this[index + 1]
                                            this[index + 1] = tmp
                                        }
                                        coroutineScope.launch {
                                            settingsDataStore.setActiveProfileStack(newStack)
                                        }
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Move Down")
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text("Toggle Active Profiles:", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    profiles.forEach { profile ->
                        val isActiveInStack = activeStack.any { it.id == profile.id }
                        FilterChip(
                            selected = isActiveInStack,
                            onClick = {
                                val newStack = ProfileHierarchyHelper.computeUpdatedStack(
                                    profile.id,
                                    activeStack.map { it.id },
                                    profiles
                                )
                                coroutineScope.launch {
                                    settingsDataStore.setActiveProfileStack(newStack)
                                }
                            },

                            label = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    MonochromeEmojiIcon(
                                        emoji = profile.emoji,
                                        tint = if (isActiveInStack) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                        iconSize = 16.dp
                                    )
                                    Text(profile.name)
                                }
                            }
                        )
                    }
                }
            }
        }

        // All Profiles List Card
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "All Profiles",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            val sourceProf = profiles.firstOrNull { it.overrides.isNotEmpty() } ?: profiles.firstOrNull()
                            moveSourceProfileId = sourceProf?.id
                            moveTargetProfileId = profiles.firstOrNull { it.id != sourceProf?.id }?.id
                            selectedMoveKeys = sourceProf?.overrides?.keys ?: emptySet()
                            showMoveSettingsDialog = true
                        }) {
                            Text("Move Settings", fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = {
                            newProfileName = ""
                            newProfileEmoji = "🏷️"
                            newProfileParentId = Profile.DEFAULT_ID
                            showCreateDialog = true
                        }) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("New Profile", fontSize = 12.sp)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                profiles.forEach { profile ->
                    val currentParent = profiles.find { it.id == (profile.parentId ?: Profile.DEFAULT_ID) } ?: Profile.DEFAULT
                    val validParents = profiles.filter { candidate ->
                        candidate.id != profile.id && !candidate.getAncestorChain(profiles).any { it.id == profile.id }
                    }

                    ListItem(
                        headlineContent = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MonochromeEmojiIcon(
                                    emoji = profile.emoji,
                                    tint = MaterialTheme.colorScheme.primary,
                                    iconSize = 20.dp
                                )
                                Text(profile.name, fontWeight = FontWeight.SemiBold)
                                if (profile.id == activeProfile.id) {
                                    Text("(Active)", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                if (profile.isBuiltIn) {
                                    Text("(Built-in)", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                }
                            }
                        },
                        supportingContent = {
                            Column {
                                Text(
                                    when (profile.id) {
                                        Profile.DEFAULT_ID -> "Default baseline settings for TravelingTunes"
                                        Profile.TRAVELING_ID -> "Built-in profile inheriting from Default"
                                        Profile.DRIVING_ID -> "Built-in sub-profile inheriting from Traveling, configured for Speed-Based Driving"
                                        Profile.TRANSIT_ID -> "Built-in sub-profile inheriting from Traveling, configured for Ambient Noise in Transit"
                                        Profile.DOCKED_ID -> "Built-in profile inheriting from Default, configured for Docked Art mode"
                                        Profile.UNDOCKED_ID -> "Built-in profile inheriting from Default, configured for Undocked Art mode"
                                        else -> "Inherits from: ${currentParent.name}"
                                    }
                                )
                                if (!profile.isBuiltIn && validParents.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("Inherit from:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        validParents.forEach { parentCandidate ->
                                            FilterChip(
                                                selected = currentParent.id == parentCandidate.id,
                                                onClick = {
                                                    coroutineScope.launch {
                                                        settingsDataStore.setProfileParent(profile.id, parentCandidate.id)
                                                    }
                                                },
                                                label = {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        MonochromeEmojiIcon(emoji = parentCandidate.emoji, tint = if (currentParent.id == parentCandidate.id) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface, iconSize = 14.dp)
                                                        Text(parentCandidate.name, fontSize = 11.sp)
                                                    }
                                                },
                                                modifier = Modifier.height(28.dp)
                                            )
                                        }
                                    }
                                }

                                if (profile.overrides.isNotEmpty()) {
                                    val isExpanded = expandedProfiles.contains(profile.id)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable {
                                                expandedProfiles = if (isExpanded) expandedProfiles - profile.id else expandedProfiles + profile.id
                                            }
                                            .padding(vertical = 4.dp, horizontal = 2.dp)
                                    ) {
                                        Text(
                                            text = if (isExpanded) "Hide local changes (${profile.overrides.size})" else "Show local changes (${profile.overrides.size})",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                            contentDescription = if (isExpanded) "Hide local changes" else "Show local changes",
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    AnimatedVisibility(visible = isExpanded) {
                                        Column(modifier = Modifier.padding(top = 4.dp)) {
                                            profile.overrides.forEach { (key, value) ->
                                                val option = com.travelingtunes.app.core.model.ConfigOption.findByKey(key)
                                                val label = option?.title ?: key
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        "• $label: $value",
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    IconButton(
                                                        onClick = {
                                                            coroutineScope.launch {
                                                                settingsDataStore.revertSettingForProfile(profile.id, key)
                                                            }
                                                        },
                                                        modifier = Modifier.size(20.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Close,
                                                            contentDescription = "Revert $label",
                                                            modifier = Modifier.size(12.dp),
                                                            tint = MaterialTheme.colorScheme.error
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        trailingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (profile.overrides.isNotEmpty()) {
                                    IconButton(onClick = {
                                        moveSourceProfileId = profile.id
                                        moveTargetProfileId = profiles.firstOrNull { it.id != profile.id }?.id
                                        selectedMoveKeys = profile.overrides.keys
                                        showMoveSettingsDialog = true
                                    }) {
                                        Icon(Icons.Default.Tune, contentDescription = "Move Settings from ${profile.name}")
                                    }
                                }
                                IconButton(onClick = {
                                    copyingProfile = profile
                                    copyName = "${profile.name} Copy"
                                    copyEmoji = profile.emoji
                                }) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy Profile")
                                }
                                IconButton(onClick = {
                                    renamingProfileId = profile.id
                                    renamingName = profile.name
                                    renamingEmoji = profile.emoji
                                    renamingParentId = profile.parentId
                                }) {
                                    Icon(Icons.Default.FormatPaint, contentDescription = "Edit Profile")
                                }
                                if (!profile.isBuiltIn && profile.isDeletable) {
                                    IconButton(onClick = {
                                        coroutineScope.launch {
                                            settingsDataStore.deleteProfile(profile.id)
                                        }
                                    }) {
                                        Icon(Icons.Default.Close, contentDescription = "Delete Profile")
                                    }
                                }
                            }
                        }
                    )
                    HorizontalDivider()
                }

                if (activeProfile.id != Profile.DEFAULT_ID && activeProfile.overrides.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = {
                            coroutineScope.launch {
                                settingsDataStore.revertAllSettingsForActiveProfile()
                            }
                        }
                    ) {
                        Text("Revert All Overrides for ${activeProfile.name}")
                    }
                }
            }
        }

        // Action Configuration Card
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "'Select Profile' Action Mode",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Configure what happens when triggering the 'Select Profile' action",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                ProfileSelectionMode.entries.forEach { mode ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                coroutineScope.launch {
                                    settingsDataStore.setProfileSelectionMode(mode)
                                }
                            }
                            .padding(vertical = 4.dp)
                    ) {
                        RadioButton(
                            selected = selectionMode == mode,
                            onClick = {
                                coroutineScope.launch {
                                    settingsDataStore.setProfileSelectionMode(mode)
                                }
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(mode.displayName)
                    }
                }

                if (selectionMode == ProfileSelectionMode.SEQUENTIAL) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Quick Parent Selection:",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val parentProfiles = listOf(Profile.TRAVELING, Profile.DEFAULT)
                        parentProfiles.forEach { parent ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    val children = ProfileHierarchyHelper.getChildrenOfParent(parent.id, profiles)
                                    val childIds = children.map { it.id }.filterNot { it == Profile.DEFAULT_ID }
                                    coroutineScope.launch {
                                        settingsDataStore.setProfileSwitchTargets(childIds)
                                    }
                                },
                                label = {
                                    Text("Parent: ${parent.emoji} ${parent.name}", fontSize = 11.sp)
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Same-tier profiles included in switcher:",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    profiles.forEach { profile ->
                        val isChecked = switchTargets.contains(profile.id)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val newTargets = if (isChecked) {
                                        switchTargets.filterNot { it == profile.id }
                                    } else {
                                        switchTargets + profile.id
                                    }
                                    coroutineScope.launch {
                                        settingsDataStore.setProfileSwitchTargets(newTargets)
                                    }
                                }
                                .padding(vertical = 4.dp)
                        ) {
                            Switch(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    val newTargets = if (checked) {
                                        switchTargets + profile.id
                                    } else {
                                        switchTargets.filterNot { it == profile.id }
                                    }
                                    coroutineScope.launch {
                                        settingsDataStore.setProfileSwitchTargets(newTargets)
                                    }
                                }
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("${profile.emoji} ${profile.name}")
                        }
                    }
                }
            }
        }
    }


    // Dialog: Create Profile
    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create New Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Enter a name, emoji, and parent inheritance for the new profile:")
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        androidx.compose.material3.OutlinedTextField(
                            value = newProfileEmoji,
                            onValueChange = { newProfileEmoji = it.take(2) },
                            label = { Text("Emoji") },
                            singleLine = true,
                            modifier = Modifier.width(80.dp),
                            textStyle = androidx.compose.ui.text.TextStyle(
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                fontSize = 20.sp
                            )
                        )
                        androidx.compose.material3.OutlinedTextField(
                            value = newProfileName,
                            onValueChange = { newProfileName = it },
                            label = { Text("Profile Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Column {
                        Text("Inherit Settings From:", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            profiles.forEach { parentCandidate ->
                                FilterChip(
                                    selected = newProfileParentId == parentCandidate.id,
                                    onClick = { newProfileParentId = parentCandidate.id },
                                    label = {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            MonochromeEmojiIcon(emoji = parentCandidate.emoji, tint = if (newProfileParentId == parentCandidate.id) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface, iconSize = 14.dp)
                                            Text(parentCandidate.name, fontSize = 12.sp)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newProfileName.isNotBlank()) {
                            coroutineScope.launch {
                                settingsDataStore.createProfile(
                                    newProfileName.trim(),
                                    newProfileEmoji.trim().ifEmpty { "🏷️" },
                                    newProfileParentId
                                )
                            }
                        }
                        showCreateDialog = false
                    }
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Dialog: Rename/Edit Profile
    renamingProfileId?.let { profId ->
        val currentProf = profiles.find { it.id == profId }
        val validParents = profiles.filter { candidate ->
            candidate.id != profId && !candidate.getAncestorChain(profiles).any { it.id == profId }
        }
        AlertDialog(
            onDismissRequest = { renamingProfileId = null },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Update name, emoji, and parent inheritance:")
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        androidx.compose.material3.OutlinedTextField(
                            value = renamingEmoji,
                            onValueChange = { renamingEmoji = it.take(2) },
                            label = { Text("Emoji") },
                            singleLine = true,
                            modifier = Modifier.width(80.dp),
                            textStyle = androidx.compose.ui.text.TextStyle(
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                fontSize = 20.sp
                            )
                        )
                        androidx.compose.material3.OutlinedTextField(
                            value = renamingName,
                            onValueChange = { renamingName = it },
                            label = { Text("Profile Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (currentProf?.isBuiltIn == false && validParents.isNotEmpty()) {
                        Column {
                            Text("Inherit Settings From:", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                validParents.forEach { parentCandidate ->
                                    val isSelected = (renamingParentId ?: currentProf.parentId ?: Profile.DEFAULT_ID) == parentCandidate.id
                                    FilterChip(
                                        selected = isSelected,
                                        border = menuFilterChipBorder(isSelected),
                                        onClick = { renamingParentId = parentCandidate.id },
                                        label = {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                MonochromeEmojiIcon(emoji = parentCandidate.emoji, tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface, iconSize = 14.dp)
                                                Text(parentCandidate.name, fontSize = 12.sp)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (renamingName.isNotBlank()) {
                            coroutineScope.launch {
                                settingsDataStore.renameProfile(
                                    profId,
                                    renamingName.trim(),
                                    renamingEmoji.trim().ifEmpty { "🏷️" },
                                    renamingParentId
                                )
                            }
                        }
                        renamingProfileId = null
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingProfileId = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Dialog: Move Settings Between Profiles
    if (showMoveSettingsDialog) {
        val sourceProf = profiles.find { it.id == moveSourceProfileId }
            ?: profiles.firstOrNull { it.overrides.isNotEmpty() }
            ?: profiles.firstOrNull()
            ?: Profile.DEFAULT
        val availableTargets = profiles.filter { it.id != sourceProf.id }
        val targetProf = profiles.find { it.id == moveTargetProfileId && it.id != sourceProf.id }
            ?: availableTargets.firstOrNull()
            ?: Profile.DEFAULT
        val sourceOverrides = sourceProf.overrides

        AlertDialog(
            onDismissRequest = { showMoveSettingsDialog = false },
            title = { Text("Move Settings Between Profiles") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Source Profile Selector
                    Column {
                        Text("From Source Profile:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            profiles.forEach { prof ->
                                val isSelected = prof.id == sourceProf.id
                                val count = prof.overrides.size
                                FilterChip(
                                    selected = isSelected,
                                    border = menuFilterChipBorder(isSelected),
                                    onClick = {
                                        moveSourceProfileId = prof.id
                                        val newTargets = profiles.filter { it.id != prof.id }
                                        if (moveTargetProfileId == prof.id || moveTargetProfileId == null) {
                                            moveTargetProfileId = newTargets.firstOrNull()?.id
                                        }
                                        selectedMoveKeys = prof.overrides.keys
                                    },
                                    label = {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            MonochromeEmojiIcon(
                                                emoji = prof.emoji,
                                                tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                                iconSize = 14.dp
                                            )
                                            Text("${prof.name}${if (count > 0) " ($count)" else ""}", fontSize = 12.sp)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    // Target Profile Selector
                    Column {
                        Text("To Target Profile:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            availableTargets.forEach { prof ->
                                val isSelected = prof.id == targetProf.id
                                FilterChip(
                                    selected = isSelected,
                                    border = menuFilterChipBorder(isSelected),
                                    onClick = {
                                        moveTargetProfileId = prof.id
                                    },
                                    label = {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            MonochromeEmojiIcon(
                                                emoji = prof.emoji,
                                                tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                                iconSize = 14.dp
                                            )
                                            Text(prof.name, fontSize = 12.sp)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    HorizontalDivider()

                    // Settings list with select multiple
                    if (sourceOverrides.isEmpty()) {
                        Text(
                            "Source profile '${sourceProf.name}' has no local setting overrides to move.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Select Settings (${selectedMoveKeys.size}/${sourceOverrides.size}):",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                val allSelected = selectedMoveKeys.size == sourceOverrides.size
                                TextButton(
                                    onClick = {
                                        selectedMoveKeys = if (allSelected) emptySet() else sourceOverrides.keys
                                    },
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text(if (allSelected) "Deselect All" else "Select All", fontSize = 11.sp)
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))

                            Column(
                                modifier = Modifier
                                    .heightIn(max = 200.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                sourceOverrides.forEach { (key, value) ->
                                    val option = com.travelingtunes.app.core.model.ConfigOption.findByKey(key)
                                    val label = option?.title ?: key
                                    val isChecked = selectedMoveKeys.contains(key)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedMoveKeys = if (isChecked) {
                                                    selectedMoveKeys - key
                                                } else {
                                                    selectedMoveKeys + key
                                                }
                                            }
                                            .padding(vertical = 4.dp)
                                    ) {
                                        Checkbox(
                                            checked = isChecked,
                                            onCheckedChange = { checked ->
                                                selectedMoveKeys = if (checked) {
                                                    selectedMoveKeys + key
                                                } else {
                                                    selectedMoveKeys - key
                                                }
                                            }
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                            Text("Value: $value", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (selectedMoveKeys.isNotEmpty() && targetProf.id != sourceProf.id) {
                            coroutineScope.launch {
                                settingsDataStore.moveSettings(
                                    sourceProf.id,
                                    targetProf.id,
                                    selectedMoveKeys.toList()
                                )
                            }
                        }
                        showMoveSettingsDialog = false
                    },
                    enabled = selectedMoveKeys.isNotEmpty() && availableTargets.isNotEmpty() && sourceProf.id != targetProf.id
                ) {
                    Text("Move (${selectedMoveKeys.size}) Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMoveSettingsDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Dialog: Copy Profile
    copyingProfile?.let { srcProf ->
        val parentProf = profiles.find { it.id == (srcProf.parentId ?: Profile.DEFAULT_ID) } ?: Profile.DEFAULT
        AlertDialog(
            onDismissRequest = { copyingProfile = null },
            title = { Text("Copy Profile: ${srcProf.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Enter name and emoji for copied profile:")
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        androidx.compose.material3.OutlinedTextField(
                            value = copyEmoji,
                            onValueChange = { copyEmoji = it.take(2) },
                            label = { Text("Emoji") },
                            singleLine = true,
                            modifier = Modifier.width(80.dp),
                            textStyle = androidx.compose.ui.text.TextStyle(
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                fontSize = 20.sp
                            )
                        )
                        androidx.compose.material3.OutlinedTextField(
                            value = copyName,
                            onValueChange = { copyName = it },
                            label = { Text("Profile Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(12.dp)
                    ) {
                        Text("Inheritance Tier", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            "New copy will be created on the same inheritance tier as ${srcProf.name} (inheriting from ${parentProf.name}) with ${srcProf.overrides.size} setting overrides.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (copyName.isNotBlank()) {
                            coroutineScope.launch {
                                settingsDataStore.copyProfile(
                                    srcProf.id,
                                    copyName.trim(),
                                    newEmoji = copyEmoji.trim().ifEmpty { "🏷️" }
                                )
                            }
                        }
                        copyingProfile = null
                    }
                ) {
                    Text("Copy")
                }
            },
            dismissButton = {
                TextButton(onClick = { copyingProfile = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun CustomColorPaintBucketsRow(
    themeSettings: ThemeSettings,
    onOpenBgPicker: () -> Unit,
    onOpenSongPicker: () -> Unit,
    onOpenArtistPicker: () -> Unit,
    onOpenAlbumPicker: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Text(
            text = "Custom Theme Paint Buckets",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            val bgColor = Color(
                red = (themeSettings.customBGRed / 255f).coerceIn(0f, 1f),
                green = (themeSettings.customBGGreen / 255f).coerceIn(0f, 1f),
                blue = (themeSettings.customBGBlue / 255f).coerceIn(0f, 1f)
            )
            val songColor = Color(
                red = (themeSettings.customSongTitleRed / 255f).coerceIn(0f, 1f),
                green = (themeSettings.customSongTitleGreen / 255f).coerceIn(0f, 1f),
                blue = (themeSettings.customSongTitleBlue / 255f).coerceIn(0f, 1f)
            )
            val artistColor = Color(
                red = (themeSettings.customArtistTitleRed / 255f).coerceIn(0f, 1f),
                green = (themeSettings.customArtistTitleGreen / 255f).coerceIn(0f, 1f),
                blue = (themeSettings.customArtistTitleBlue / 255f).coerceIn(0f, 1f)
            )
            val albumColor = Color(
                red = (themeSettings.customAlbumTitleRed / 255f).coerceIn(0f, 1f),
                green = (themeSettings.customAlbumTitleGreen / 255f).coerceIn(0f, 1f),
                blue = (themeSettings.customAlbumTitleBlue / 255f).coerceIn(0f, 1f)
            )

            PaintBucketItem(label = "BG", color = bgColor, onClick = onOpenBgPicker)
            PaintBucketItem(label = "Song", color = songColor, onClick = onOpenSongPicker)
            PaintBucketItem(label = "Artist", color = artistColor, onClick = onOpenArtistPicker)
            PaintBucketItem(label = "Album", color = albumColor, onClick = onOpenAlbumPicker)
        }
    }
}

@Composable
private fun PaintBucketItem(
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(color)
                .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.FormatPaint,
                contentDescription = "$label Paint Bucket",
                tint = if (color.luminance() > 0.5f) Color.Black else Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun FontSelectorRow(
    currentFontKey: String,
    availableFonts: List<FontOption>,
    onFontSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedFontName = availableFonts.find { it.key == currentFontKey }?.displayName ?: "System Default"
    val selectedFontFamily = remember(currentFontKey) { FontHelper.getFontFamily(currentFontKey) }

    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = selectedFontName,
                    fontFamily = selectedFontFamily,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Select Font",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            availableFonts.forEach { fontOption ->
                val itemFontFamily = remember(fontOption.key) { FontHelper.getFontFamily(fontOption.key) }
                DropdownMenuItem(
                    text = {
                        Text(
                            text = fontOption.displayName,
                            fontFamily = itemFontFamily,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    onClick = {
                        onFontSelected(fontOption.key)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun CustomColorPickerDialog(
    title: String,
    initialRed: Float,
    initialGreen: Float,
    initialBlue: Float,
    onDismiss: () -> Unit,
    onConfirmColor: (Float, Float, Float) -> Unit
) {
    var red by remember { mutableFloatStateOf(initialRed) }
    var green by remember { mutableFloatStateOf(initialGreen) }
    var blue by remember { mutableFloatStateOf(initialBlue) }

    val currentColor = Color(
        red = (red / 255f).coerceIn(0f, 1f),
        green = (green / 255f).coerceIn(0f, 1f),
        blue = (blue / 255f).coerceIn(0f, 1f)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(currentColor)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                )
                Spacer(modifier = Modifier.height(12.dp))

                Text("Red: ${red.toInt()}", fontSize = 12.sp)
                Slider(
                    value = red,
                    onValueChange = { red = it },
                    valueRange = 0f..255f
                )

                Text("Green: ${green.toInt()}", fontSize = 12.sp)
                Slider(
                    value = green,
                    onValueChange = { green = it },
                    valueRange = 0f..255f
                )

                Text("Blue: ${blue.toInt()}", fontSize = 12.sp)
                Slider(
                    value = blue,
                    onValueChange = { blue = it },
                    valueRange = 0f..255f
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirmColor(red, green, blue) }) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun AdvancedTuningSettingsContent(
    settingsDataStore: SettingsDataStore,
    displaySettings: DisplaySettings
) {
    val coroutineScope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Advanced Tuning & Gesture Sensitivity",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Fine-tune verification delays, slop thresholds, and edge button reserved space. Adjust sliders or enter exact numeric values in text boxes to optimize responsiveness for your device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 1. Multi-Finger Touch Window
        TimingSliderCard(
            title = "Multi-Finger Touch Window",
            subtitle = "Delay window (30ms – 250ms) to detect multi-finger taps/swipes before confirming a 1-finger gesture.",
            currentValue = displaySettings.multiTouchWindowMs.toFloat(),
            range = 30f..250f,
            unit = "ms",
            onValueChange = { newVal ->
                coroutineScope.launch {
                    settingsDataStore.updateGestureTiming(multiTouchWindowMs = newVal.toInt())
                }
            }
        )

        // 2. Touch Slop Threshold
        TimingSliderCard(
            title = "Touch Slop Threshold",
            subtitle = "Minimum finger travel distance (2dp – 20dp) required before dragging engages. Lower values respond faster.",
            currentValue = displaySettings.touchSlopDp,
            range = 2f..20f,
            unit = "dp",
            onValueChange = { newVal ->
                coroutineScope.launch {
                    settingsDataStore.updateGestureTiming(touchSlopDp = newVal)
                }
            }
        )

        // 3. Long-Press & Radial Menu Delay
        TimingSliderCard(
            title = "Long-Press & Radial Menu Delay",
            subtitle = "Hold duration (150ms – 500ms) before long-press actions or Radial menus pop up.",
            currentValue = displaySettings.longPressThresholdMs.toFloat(),
            range = 150f..500f,
            unit = "ms",
            onValueChange = { newVal ->
                coroutineScope.launch {
                    settingsDataStore.updateGestureTiming(longPressThresholdMs = newVal.toLong())
                }
            }
        )

        // 4. Double-Tap Timeout
        TimingSliderCard(
            title = "Double-Tap Timeout",
            subtitle = "Max delay (100ms – 400ms) between consecutive taps to register a double-tap.",
            currentValue = displaySettings.doubleTapTimeoutMs.toFloat(),
            range = 100f..400f,
            unit = "ms",
            onValueChange = { newVal ->
                coroutineScope.launch {
                    settingsDataStore.updateGestureTiming(doubleTapTimeoutMs = newVal.toLong())
                }
            }
        )

        // 5. Bottom Button Reserved Space
        TimingSliderCard(
            title = "Bottom Button Reserved Space",
            subtitle = "Vertical reserved space (16dp – 80dp) for bottom edge buttons/HUD controls. Lower values give more room to title text.",
            currentValue = displaySettings.bottomButtonSpaceDp,
            range = 16f..80f,
            unit = "dp",
            onValueChange = { newVal ->
                coroutineScope.launch {
                    settingsDataStore.updateGestureTiming(bottomButtonSpaceDp = newVal)
                }
            }
        )

        // Reset Button
        Button(
            onClick = {
                coroutineScope.launch {
                    settingsDataStore.resetGestureTimingToDefaults()
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Reset Advanced Tuning to Optimized Defaults")
        }
    }
}

@Composable
private fun TimingSliderCard(
    title: String,
    subtitle: String,
    currentValue: Float,
    range: ClosedFloatingPointRange<Float>,
    unit: String,
    onValueChange: (Float) -> Unit
) {
    var textValue by remember(currentValue) {
        mutableStateOf(
            if (unit == "dp") "%.1f".format(currentValue) else currentValue.toInt().toString()
        )
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Spacer(modifier = Modifier.width(12.dp))

                OutlinedTextField(
                    value = textValue,
                    onValueChange = { input ->
                        textValue = input
                        val parsed = input.toFloatOrNull()
                        if (parsed != null && parsed in range) {
                            onValueChange(parsed)
                        }
                    },
                    modifier = Modifier.width(95.dp),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    suffix = { Text(unit, style = MaterialTheme.typography.labelSmall) }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Slider(
                value = currentValue.coerceIn(range.start, range.endInclusive),
                valueRange = range,
                onValueChange = { newVal ->
                    textValue = if (unit == "dp") "%.1f".format(newVal) else newVal.toInt().toString()
                    onValueChange(newVal)
                }
            )
        }
    }
}

@Composable
private fun GlobalSettingsSearchResults(
    query: String,
    displaySettings: DisplaySettings,
    settingsDataStore: SettingsDataStore
) {
    val coroutineScope = rememberCoroutineScope()
    val matchingOptions = remember(query) {
        val q = query.trim().lowercase()
        ConfigOption.ALL_OPTIONS.filter { option ->
            option.title.lowercase().contains(q) ||
            option.category.lowercase().contains(q) ||
            (option.targetValue?.lowercase()?.contains(q) == true)
        }
    }

    if (matchingOptions.isEmpty()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize().padding(32.dp)
        ) {
            Text("No settings found matching \"$query\"", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
        }
    } else {
        val grouped = remember(matchingOptions) { matchingOptions.groupBy { it.category } }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "Search Results (${matchingOptions.size})",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.primary
            )
            grouped.forEach { (_, options) ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        options.forEach { option ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        coroutineScope.launch {
                                            settingsDataStore.toggleOtherOption("", option.key)
                                        }
                                    }
                                    .padding(vertical = 6.dp, horizontal = 4.dp)
                            ) {
                                Text(option.title, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                if (option.isBooleanToggle) {
                                    val isChecked = when (option.key) {
                                        "DISPLAY_titleDropShadow" -> displaySettings.titleDropShadow
                                        "DISPLAY_hudDropShadow" -> displaySettings.hudDropShadow
                                        "DISPLAY_titleSolidShadow" -> displaySettings.titleSolidShadow
                                        "DISPLAY_titleStrokeText" -> displaySettings.titleStrokeText
                                        "DISPLAY_showAlbumArt" -> displaySettings.showAlbumArt
                                        "DISPLAY_albumArtColors" -> displaySettings.albumArtColors
                                        "DISPLAY_stretchArt" -> displaySettings.stretchArt
                                        "DISPLAY_echoArtEnabled" -> displaySettings.echoArtEnabled
                                        "DISPLAY_blurArtEnabled" -> displaySettings.blurArtEnabled
                                        "DISPLAY_adaptiveDockedArt" -> displaySettings.adaptiveDockedArt
                                        "DISPLAY_volumeAlwaysOn" -> displaySettings.volumeAlwaysOn
                                        "DISPLAY_showStatusBar" -> displaySettings.showStatusBar
                                        "DISPLAY_showActions" -> displaySettings.showActions
                                        "DISPLAY_keepScreenOn" -> displaySettings.keepScreenOn
                                        "DISPLAY_immersiveMode" -> displaySettings.immersiveMode
                                        else -> false
                                    }
                                    Switch(
                                        checked = isChecked,
                                        onCheckedChange = {
                                            coroutineScope.launch {
                                                settingsDataStore.toggleOtherOption("", option.key)
                                            }
                                        }
                                    )
                                } else {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Select", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


