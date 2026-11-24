package com.travelingtunes.app.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.travelingtunes.app.core.model.ArtAlignmentLandscape
import com.travelingtunes.app.core.model.ArtAlignmentPortrait
import com.travelingtunes.app.core.model.ArtColorPriority
import com.travelingtunes.app.core.model.ArtLayoutOption
import com.travelingtunes.app.core.model.ArtScaleOption
import com.travelingtunes.app.core.model.AutoCategory
import com.travelingtunes.app.core.model.ColorTheme
import com.travelingtunes.app.core.model.ConfigOption
import com.travelingtunes.app.core.model.CrossfeedMode
import com.travelingtunes.app.core.model.DisplaySettings
import com.travelingtunes.app.core.model.GestureAction
import com.travelingtunes.app.core.model.GestureBinding
import com.travelingtunes.app.core.model.GestureCategory
import com.travelingtunes.app.core.model.ConnectedDevice
import com.travelingtunes.app.core.model.ConnectedDeviceType
import com.travelingtunes.app.core.model.GestureTrigger
import com.travelingtunes.app.core.model.HudTypeOption
import com.travelingtunes.app.core.model.NormalizationMode
import com.travelingtunes.app.core.model.NormalizationSettings
import com.travelingtunes.app.core.model.Profile
import com.travelingtunes.app.core.model.ProfileHierarchyHelper
import com.travelingtunes.app.core.model.RadialMenuStyle
import com.travelingtunes.app.core.model.ProfileSelectionMode
import com.travelingtunes.app.core.model.RepeatMode
import com.travelingtunes.app.core.model.ScrubHudTypeOption
import com.travelingtunes.app.core.model.ShuffleMode
import com.travelingtunes.app.core.model.TextAlignmentOption
import com.travelingtunes.app.core.model.ThemeSettings
import com.travelingtunes.app.core.model.TitleRowType
import com.travelingtunes.app.core.model.TitleVerticalAlignment
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "traveling_tunes_settings")

data class SavedPlaybackState(
    val queueIds: List<Long> = emptyList(),
    val activeSongId: Long = -1L,
    val activeSongIndex: Int = 0,
    val positionMs: Long = 0L,
    val isShuffle: Boolean = false,
    val isRepeat: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val shuffleMode: ShuffleMode = ShuffleMode.OFF,
)

class SettingsDataStore(private val context: Context) {

    // Keys
    companion object {
        val KEY_MUSIC_FOLDER_URI = stringPreferencesKey("musicFolderUri")
        val KEY_MUSIC_FOLDER_NAME = stringPreferencesKey("musicFolderName")
        val KEY_LAST_SCAN_TIME = longPreferencesKey("lastScanTime")
        val KEY_FIRST_RUN_PROMPTED = booleanPreferencesKey("firstRunPrompted")
        val KEY_AUTO_RESCAN = booleanPreferencesKey("autoRescan")
        val KEY_NORMALIZATION_MODE = stringPreferencesKey("normalizationMode")
        val KEY_TARGET_RMS = floatPreferencesKey("targetRms")
        val KEY_MAX_PEAK = floatPreferencesKey("maxPeak")
        val KEY_MAX_GAIN_BOOST = floatPreferencesKey("maxGainBoost")
        val KEY_FULL_SCAN_ENABLED = booleanPreferencesKey("fullScanEnabled")
        val KEY_CROSSFEED_MODE = stringPreferencesKey("crossfeedMode")
        val KEY_ALBUM_CROSSFEED_MAP = stringPreferencesKey("album_crossfeed_map")

        val KEY_DENOISE_FILTER_MODE = stringPreferencesKey("denoiseFilterMode")
        val KEY_DENOISE_INTENSITY = floatPreferencesKey("denoiseDampeningIntensity")

        val KEY_EQUALIZER_ENABLED = booleanPreferencesKey("equalizerEnabled")
        val KEY_EQUALIZER_PRESET_ID = stringPreferencesKey("equalizerPresetId")
        val KEY_EQUALIZER_CUSTOM_GAINS = stringPreferencesKey("equalizerCustomGains")

        val KEY_GPS_SENSITIVITY = floatPreferencesKey("gpsSensitivity")
        val KEY_GPS_VOLUME = booleanPreferencesKey("gpsVolume")
        val KEY_DISABLE_AUTOLOCK = booleanPreferencesKey("disableAutolock")

        // Display
        val KEY_ARTIST_FONT_SIZE = floatPreferencesKey("artistFontSize")
        val KEY_SONG_FONT_SIZE = floatPreferencesKey("songFontSize")
        val KEY_ALBUM_FONT_SIZE = floatPreferencesKey("albumFontSize")
        val KEY_ARTIST_ALIGNMENT = stringPreferencesKey("artistAlignment")
        val KEY_SONG_ALIGNMENT = stringPreferencesKey("songAlignment")
        val KEY_ALBUM_ALIGNMENT = stringPreferencesKey("albumAlignment")
        val KEY_MINIMUM_FONT_SIZE = floatPreferencesKey("minimumFontSize")
        val KEY_TITLE_SHRINK_PORTRAIT = booleanPreferencesKey("titleShrinkInPortrait")
        val KEY_TITLE_SHRINK_LONG = booleanPreferencesKey("titleShrinkLong")
        val KEY_TITLE_SCROLL_LONG = booleanPreferencesKey("titleScrollLong")
        val KEY_TITLE_DROP_SHADOW = booleanPreferencesKey("titleDropShadow")
        val KEY_TITLE_SHADOW_BLUR = floatPreferencesKey("titleShadowBlur")
        val KEY_TITLE_SHADOW_ALPHA = floatPreferencesKey("titleShadowAlpha")
        val KEY_TITLE_SHADOW_COLOR = intPreferencesKey("titleShadowColor")
        val KEY_TITLE_SOLID_SHADOW = booleanPreferencesKey("titleSolidShadow")
        val KEY_TITLE_SOLID_SHADOW_BLUR = floatPreferencesKey("titleSolidShadowBlur")
        val KEY_TITLE_SOLID_SHADOW_ALPHA = floatPreferencesKey("titleSolidShadowAlpha")
        val KEY_TITLE_SOLID_SHADOW_COLOR = intPreferencesKey("titleSolidShadowColor")
        val KEY_TITLE_SOLID_SHADOW_SIZE = floatPreferencesKey("titleSolidShadowSize")
        val KEY_TITLE_STROKE_TEXT = booleanPreferencesKey("titleStrokeText")
        val KEY_TITLE_STROKE_THICKNESS = floatPreferencesKey("titleStrokeThickness")
        val KEY_TITLE_STROKE_COLOR = intPreferencesKey("titleStrokeColor")
        val KEY_TITLE_STROKE_PLACEMENT = stringPreferencesKey("titleStrokePlacement")
        val KEY_TITLE_STROKE_CORNER = stringPreferencesKey("titleStrokeCorner")
        val KEY_TITLE_VERTICAL_ALIGNMENT = stringPreferencesKey("titleVerticalAlignment")
        val KEY_TITLE_ADVANCED_EXPANDED = booleanPreferencesKey("titleAdvancedExpanded")
        val KEY_SHOW_ALBUM_ART = booleanPreferencesKey("showAlbumArt")
        val KEY_ALBUM_ART_COLORS = booleanPreferencesKey("albumArtColors")
        val KEY_ALBUM_ART_SCALE = intPreferencesKey("albumArtScale")
        val KEY_ART_ALIGNMENT_PORTRAIT = stringPreferencesKey("artAlignmentPortrait")
        val KEY_ART_ALIGNMENT_LANDSCAPE = stringPreferencesKey("artAlignmentLandscape")
        val KEY_ALBUM_ART_FADE = floatPreferencesKey("albumArtFade")
        val KEY_ALBUM_ART_SATURATION = floatPreferencesKey("albumArtSaturation")
        val KEY_ART_DISPLAY_LAYOUT = intPreferencesKey("artDisplayLayout")
        val KEY_STRETCH_ART = booleanPreferencesKey("stretchArt")
        val KEY_ECHO_ART_ENABLED = booleanPreferencesKey("echoArtEnabled")
        val KEY_BLUR_ART_ENABLED = booleanPreferencesKey("blurArtEnabled")
        val KEY_BLUR_ART_RADIUS = floatPreferencesKey("blurArtRadius")
        val KEY_ECHO_ART_COUNT = intPreferencesKey("echoArtCount")
        val KEY_ECHO_FADE_SPREAD = floatPreferencesKey("echoFadeSpread")
        val KEY_ECHO_BASE_ALPHA = floatPreferencesKey("echoBaseAlpha")
        val KEY_STRETCH_BLEND_POINT = floatPreferencesKey("stretchBlendPoint")
        val KEY_STRETCH_BLEND_DISTANCE = floatPreferencesKey("stretchBlendDistance")
        val KEY_STRETCH_BLEND_SPAN = floatPreferencesKey("stretchBlendSpan")
        val KEY_STRETCH_SAMPLE_WIDTH = intPreferencesKey("stretchSampleWidth")
        val KEY_STRETCH_FADE_EDGE = booleanPreferencesKey("stretchFadeEdge")
        val KEY_BLEND_PRETREATMENT = booleanPreferencesKey("blendPretreatment")
        val KEY_MATCH_ART_COLOR_PRIORITY = intPreferencesKey("matchArtColorPriority")
        val KEY_ADAPTIVE_DOCKED_ART = booleanPreferencesKey("adaptiveDockedArt")
        val KEY_SEPARATE_TOUCH_ZONES = booleanPreferencesKey("separateTouchZones")
        val KEY_HUD_TYPE = intPreferencesKey("hudType")
        val KEY_SCRUB_HUD_TYPE = intPreferencesKey("scrubHudType")
        val KEY_VOLUME_ALWAYS_ON = booleanPreferencesKey("volumeAlwaysOn")
        val KEY_SHOW_STATUS_BAR = booleanPreferencesKey("showStatusBar")
        val KEY_SHOW_ACTIONS = booleanPreferencesKey("showActions")
        val KEY_HUD_LINE_THICKNESS = floatPreferencesKey("hudLineThickness")
        val KEY_HUD_DROP_SHADOW = booleanPreferencesKey("hudDropShadow")
        val KEY_HUD_SHADOW_BLUR = floatPreferencesKey("hudShadowBlur")
        val KEY_HUD_SHADOW_ALPHA = floatPreferencesKey("hudShadowAlpha")
        val KEY_HUD_SHADOW_COLOR = intPreferencesKey("hudShadowColor")
        val KEY_ARTIST_FONT_KEY = stringPreferencesKey("artistFontKey")
        val KEY_SONG_FONT_KEY = stringPreferencesKey("songFontKey")
        val KEY_ALBUM_FONT_KEY = stringPreferencesKey("albumFontKey")
        val KEY_ARTIST_BOLD = booleanPreferencesKey("artistBold")
        val KEY_ARTIST_ITALIC = booleanPreferencesKey("artistItalic")
        val KEY_ARTIST_UNDERLINE = booleanPreferencesKey("artistUnderline")
        val KEY_SONG_BOLD = booleanPreferencesKey("songBold")
        val KEY_SONG_ITALIC = booleanPreferencesKey("songItalic")
        val KEY_SONG_UNDERLINE = booleanPreferencesKey("songUnderline")
        val KEY_ALBUM_BOLD = booleanPreferencesKey("albumBold")
        val KEY_ALBUM_ITALIC = booleanPreferencesKey("albumItalic")
        val KEY_ALBUM_UNDERLINE = booleanPreferencesKey("albumUnderline")
        val KEY_KEEP_SCREEN_ON = booleanPreferencesKey("keepScreenOn")
        val KEY_IMMERSIVE_MODE = booleanPreferencesKey("immersiveMode")
        val KEY_NUM_EDGE_REGIONS = intPreferencesKey("numEdgeRegions")
        val KEY_NUM_ART_EDGE_REGIONS = intPreferencesKey("numArtEdgeRegions")
        val KEY_MULTI_TOUCH_WINDOW_MS = intPreferencesKey("multiTouchWindowMs")
        val KEY_TOUCH_SLOP_DP = floatPreferencesKey("touchSlopDp")
        val KEY_LONG_PRESS_THRESHOLD_MS = longPreferencesKey("longPressThresholdMs")
        val KEY_DOUBLE_TAP_TIMEOUT_MS = longPreferencesKey("doubleTapTimeoutMs")
        val KEY_BOTTOM_BUTTON_SPACE_DP = floatPreferencesKey("bottomButtonSpaceDp")
        val KEY_EDGE_BUTTON_RADIAL_MENU = booleanPreferencesKey("edgeButtonRadialMenu")
        val KEY_LONG_PRESS_RADIAL_MENUS = booleanPreferencesKey("longPressRadialMenus")
        val KEY_TITLE_ORDER = stringPreferencesKey("titleOrder")

        // Android Auto Preferences
        val KEY_AUTO_CATEGORY_ORDER = stringPreferencesKey("autoCategoryOrder")
        val KEY_AUTO_SHOW_ALBUM_ART = booleanPreferencesKey("autoShowAlbumArt")
        val KEY_AUTO_SAFE_ZONE_RATIO = floatPreferencesKey("autoSafeZoneRatio")
        val KEY_AUTO_MAPS_SAFE_ZONE_RATIO = floatPreferencesKey("autoMapsSafeZoneRatio")
        val KEY_AUTO_ART_PADDING_MODE = stringPreferencesKey("autoArtPaddingMode")
        val KEY_AUTO_ADAPTIVE_SCALING = booleanPreferencesKey("autoAdaptiveScaling")
        val KEY_AUTO_PANEL_FALLBACK_MODE = stringPreferencesKey("autoPanelFallbackMode")
        val KEY_LEARNED_MAPS_VIEW_FINGERPRINT = stringPreferencesKey("learnedMapsViewFingerprint")
        val KEY_LEARNED_STANDARD_VIEW_FINGERPRINT = stringPreferencesKey("learnedStandardViewFingerprint")
        val KEY_ART_CACHE_MODE = stringPreferencesKey("artCacheMode")
        val KEY_AUTO_PURGE_ARTWORK_CACHE = booleanPreferencesKey("autoPurgeArtworkCache")
        val KEY_ART_CACHE_QUOTA_MB = intPreferencesKey("artCacheQuotaMb")
        val KEY_AUTO_ALBUM_STYLE_GRID = booleanPreferencesKey("autoAlbumStyleGrid")
        val KEY_AUTO_ARTIST_STYLE_GRID = booleanPreferencesKey("autoArtistStyleGrid")
        val KEY_AUTO_AUTOPLAY_ON_CONNECT = booleanPreferencesKey("autoAutoplayOnConnect")
        val KEY_AUTO_VOICE_SEARCH = booleanPreferencesKey("autoVoiceSearch")
        val KEY_AUTO_SPEED_VOLUME_ENABLED = booleanPreferencesKey("autoSpeedVolumeEnabled")
        val KEY_AUTO_AMBIENT_NOISE_ENABLED = booleanPreferencesKey("autoAmbientNoiseEnabled")
        val KEY_AUTO_DEFAULT_VOLUME = intPreferencesKey("autoDefaultVolume")
        val KEY_AUTO_MIN_SPEED_THRESHOLD = floatPreferencesKey("autoMinSpeedThreshold")
        val KEY_AUTO_SPEED_VOLUME_RATIO = floatPreferencesKey("autoSpeedVolumeRatio")
        val KEY_AUTO_SPEED_UNIT = stringPreferencesKey("autoSpeedUnit")
        val KEY_DRIVING_MODE_ENABLED = booleanPreferencesKey("drivingModeEnabled")
        val KEY_AUTO_ENABLE_DRIVING_MODE = booleanPreferencesKey("autoEnableDrivingMode")
        val KEY_PICKER_ALPHABET_BAR_ON_LEFT = booleanPreferencesKey("pickerAlphabetBarOnLeft")
        val KEY_MINI_PLAYER_ACTION_BUTTON_ORDER = stringPreferencesKey("miniPlayerActionButtonOrder")
        val KEY_AUTO_ACTION_BUTTON_ORDER = stringPreferencesKey("autoActionButtonOrder")

        // Navigation / Menu State Persistence
        val KEY_LAST_SETTINGS_SUBMENU = stringPreferencesKey("lastSettingsSubmenu")

        // Connected Devices Persistence
        val KEY_CONNECTED_DEVICES_JSON = stringPreferencesKey("connectedDevicesJson")

        // Profiles Persistence
        val KEY_ACTIVE_PROFILE_ID = stringPreferencesKey("activeProfileId")
        val KEY_ACTIVE_PROFILE_STACK = stringPreferencesKey("activeProfileStack")
        val KEY_PROFILES_JSON = stringPreferencesKey("profilesJson")
        val KEY_PROFILE_SELECTION_MODE = stringPreferencesKey("profileSelectionMode")
        val KEY_PROFILE_SWITCH_TARGETS = stringPreferencesKey("profileSwitchTargets")
        val KEY_LAST_VOLUME_SCAN_SONG_ID = longPreferencesKey("lastVolumeScanSongId")

        // Theme
        val KEY_CURRENT_THEME = stringPreferencesKey("currentTheme")
        val KEY_PRIOR_THEME = stringPreferencesKey("priorTheme")
        val KEY_CUSTOM_TEXT_RED = floatPreferencesKey("customTextRed")
        val KEY_CUSTOM_TEXT_GREEN = floatPreferencesKey("customTextGreen")
        val KEY_CUSTOM_TEXT_BLUE = floatPreferencesKey("customTextBlue")
        val KEY_CUSTOM_SONG_TITLE_RED = floatPreferencesKey("customSongTitleRed")
        val KEY_CUSTOM_SONG_TITLE_GREEN = floatPreferencesKey("customSongTitleGreen")
        val KEY_CUSTOM_SONG_TITLE_BLUE = floatPreferencesKey("customSongTitleBlue")
        val KEY_CUSTOM_ARTIST_TITLE_RED = floatPreferencesKey("customArtistTitleRed")
        val KEY_CUSTOM_ARTIST_TITLE_GREEN = floatPreferencesKey("customArtistTitleGreen")
        val KEY_CUSTOM_ARTIST_TITLE_BLUE = floatPreferencesKey("customArtistTitleBlue")
        val KEY_CUSTOM_ALBUM_TITLE_RED = floatPreferencesKey("customAlbumTitleRed")
        val KEY_CUSTOM_ALBUM_TITLE_GREEN = floatPreferencesKey("customAlbumTitleGreen")
        val KEY_CUSTOM_ALBUM_TITLE_BLUE = floatPreferencesKey("customAlbumTitleBlue")
        val KEY_CUSTOM_BG_RED = floatPreferencesKey("customBGRed")
        val KEY_CUSTOM_BG_GREEN = floatPreferencesKey("customBGGreen")
        val KEY_CUSTOM_BG_BLUE = floatPreferencesKey("customBGBlue")
        val KEY_DIM_AT_NIGHT = booleanPreferencesKey("dimAtNight")
        val KEY_INVERT_AT_NIGHT = booleanPreferencesKey("invertAtNight")
        val KEY_SUNRISE_HOUR = intPreferencesKey("sunRiseHour")
        val KEY_SUNSET_HOUR = intPreferencesKey("sunSetHour")
        val KEY_THEME_ROUNDED = booleanPreferencesKey("themeRounded")
        val KEY_THEME_GLASS = booleanPreferencesKey("themeGlass")

        // Playback Persistence
        val KEY_SAVED_QUEUE_IDS = stringPreferencesKey("savedQueueIds")
        val KEY_ACTIVE_SONG_ID = longPreferencesKey("activeSongId")
        val KEY_ACTIVE_SONG_INDEX = intPreferencesKey("activeSongIndex")
        val KEY_PLAYBACK_POSITION_MS = longPreferencesKey("playbackPositionMs")
        val KEY_SAVED_SHUFFLE = booleanPreferencesKey("savedShuffle")
        val KEY_SAVED_REPEAT = booleanPreferencesKey("savedRepeat")
        val KEY_SAVED_REPEAT_MODE = stringPreferencesKey("savedRepeatMode")
        val KEY_SAVED_SHUFFLE_MODE = stringPreferencesKey("savedShuffleMode")

        val DEFAULT_RADIAL_ACTIONS = listOf(
            GestureAction.PLAY_PAUSE,
            GestureAction.NEXT,
            GestureAction.PREVIOUS,
            GestureAction.VOLUME_UP,
            GestureAction.VOLUME_DOWN,
            GestureAction.FAST_FORWARD,
            GestureAction.REWIND,
            GestureAction.SONG_PICKER,
        )
    }

    val displaySettingsFlow: Flow<DisplaySettings> = context.dataStore.data.map { prefs ->
        val activeProfileId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
        val rawStackStr = prefs[KEY_ACTIVE_PROFILE_STACK] ?: activeProfileId
        val stackIds = rawStackStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON])
        val activeStack = stackIds.mapNotNull { id -> profiles.find { it.id == id } }.ifEmpty {
            listOf(profiles.find { it.id == activeProfileId } ?: Profile.DEFAULT)
        }

        fun getBool(prefKey: Preferences.Key<Boolean>, overrideKey: String, defaultVal: Boolean): Boolean {
            val ov = Profile.resolveEffectiveOverride(overrideKey, activeStack, profiles)
                ?: Profile.resolveEffectiveOverride(prefKey.name, activeStack, profiles)
            if (ov != null) return ov.toBooleanStrictOrNull() ?: defaultVal
            return prefs[prefKey] ?: defaultVal
        }

        fun getFloat(prefKey: Preferences.Key<Float>, overrideKey: String, defaultVal: Float): Float {
            val ov = Profile.resolveEffectiveOverride(overrideKey, activeStack, profiles)
                ?: Profile.resolveEffectiveOverride(prefKey.name, activeStack, profiles)
            if (ov != null) return ov.toFloatOrNull() ?: defaultVal
            return prefs[prefKey] ?: defaultVal
        }

        fun getInt(prefKey: Preferences.Key<Int>, overrideKey: String, defaultVal: Int): Int {
            val ov = Profile.resolveEffectiveOverride(overrideKey, activeStack, profiles)
                ?: Profile.resolveEffectiveOverride(prefKey.name, activeStack, profiles)
            if (ov != null) return ov.toIntOrNull() ?: defaultVal
            return prefs[prefKey] ?: defaultVal
        }

        fun getLong(prefKey: Preferences.Key<Long>, overrideKey: String, defaultVal: Long): Long {
            val ov = Profile.resolveEffectiveOverride(overrideKey, activeStack, profiles)
                ?: Profile.resolveEffectiveOverride(prefKey.name, activeStack, profiles)
            if (ov != null) return ov.toLongOrNull() ?: defaultVal
            return prefs[prefKey] ?: defaultVal
        }

        fun getString(prefKey: Preferences.Key<String>, overrideKey: String, defaultVal: String): String {
            return Profile.resolveEffectiveOverride(overrideKey, activeStack, profiles)
                ?: Profile.resolveEffectiveOverride(prefKey.name, activeStack, profiles)
                ?: prefs[prefKey]
                ?: defaultVal
        }

        val artScaleOv = Profile.resolveEffectiveOverride("albumArtScale", activeStack, profiles) ?: Profile.resolveEffectiveOverride("DISPLAY_albumArtScale", activeStack, profiles)
        val albumArtScale = if (artScaleOv != null) {
            ArtScaleOption.entries.find { it.name.equals(artScaleOv, ignoreCase = true) }
                ?: ArtScaleOption.entries.getOrNull(artScaleOv.toIntOrNull() ?: -1)
                ?: ArtScaleOption.FILL_SCREEN
        } else {
            ArtScaleOption.entries.getOrElse(prefs[KEY_ALBUM_ART_SCALE] ?: 0) { ArtScaleOption.FILL_SCREEN }
        }

        val portAlignOv = Profile.resolveEffectiveOverride("artAlignmentPortrait", activeStack, profiles) ?: Profile.resolveEffectiveOverride("DISPLAY_artAlignmentPortrait", activeStack, profiles)
        val artAlignmentPortrait = if (portAlignOv != null) {
            ArtAlignmentPortrait.entries.find { it.name.equals(portAlignOv, ignoreCase = true) } ?: ArtAlignmentPortrait.MIDDLE
        } else {
            ArtAlignmentPortrait.entries.find { it.name.equals(prefs[KEY_ART_ALIGNMENT_PORTRAIT], ignoreCase = true) } ?: ArtAlignmentPortrait.MIDDLE
        }

        val landAlignOv = Profile.resolveEffectiveOverride("artAlignmentLandscape", activeStack, profiles) ?: Profile.resolveEffectiveOverride("DISPLAY_artAlignmentLandscape", activeStack, profiles)
        val artAlignmentLandscape = if (landAlignOv != null) {
            ArtAlignmentLandscape.entries.find { it.name.equals(landAlignOv, ignoreCase = true) } ?: ArtAlignmentLandscape.CENTER
        } else {
            ArtAlignmentLandscape.entries.find { it.name.equals(prefs[KEY_ART_ALIGNMENT_LANDSCAPE], ignoreCase = true) } ?: ArtAlignmentLandscape.CENTER
        }

        val prioOv = Profile.resolveEffectiveOverride("matchArtColorPriority", activeStack, profiles) ?: Profile.resolveEffectiveOverride("DISPLAY_matchArtColorPriority", activeStack, profiles)
        val matchArtColorPriority = if (prioOv != null) {
            ArtColorPriority.entries.find { it.name.equals(prioOv, ignoreCase = true) }
                ?: ArtColorPriority.entries.getOrNull(prioOv.toIntOrNull() ?: -1)
                ?: ArtColorPriority.CENTER
        } else {
            ArtColorPriority.entries.getOrElse(prefs[KEY_MATCH_ART_COLOR_PRIORITY] ?: 0) { ArtColorPriority.CENTER }
        }

        val hudOv = Profile.resolveEffectiveOverride("hudType", activeStack, profiles) ?: Profile.resolveEffectiveOverride("DISPLAY_hudType", activeStack, profiles)
        val hudType = if (hudOv != null) {
            HudTypeOption.entries.find { it.name.equals(hudOv, ignoreCase = true) || it.value == hudOv.toIntOrNull() } ?: HudTypeOption.BAR_VOLUME
        } else {
            HudTypeOption.entries.find { it.value == (prefs[KEY_HUD_TYPE] ?: 1) } ?: HudTypeOption.BAR_VOLUME
        }

        val scrubOv = Profile.resolveEffectiveOverride("scrubHudType", activeStack, profiles) ?: Profile.resolveEffectiveOverride("DISPLAY_scrubHudType", activeStack, profiles)
        val scrubHudType = if (scrubOv != null) {
            ScrubHudTypeOption.entries.find { it.name.equals(scrubOv, ignoreCase = true) || it.value == scrubOv.toIntOrNull() } ?: ScrubHudTypeOption.EDGE_HUD
        } else {
            ScrubHudTypeOption.entries.find { it.value == (prefs[KEY_SCRUB_HUD_TYPE] ?: 2) } ?: ScrubHudTypeOption.EDGE_HUD
        }

        val titleOrderStr = getString(KEY_TITLE_ORDER, "titleOrder", prefs[KEY_TITLE_ORDER] ?: "ARTIST,SONG,ALBUM")
        val titleOrder = titleOrderStr.split(",")
            .mapNotNull { name -> runCatching { TitleRowType.valueOf(name.trim()) }.getOrNull() }
            .ifEmpty { listOf(TitleRowType.ARTIST, TitleRowType.SONG, TitleRowType.ALBUM) }

        val catOrderStr = getString(KEY_AUTO_CATEGORY_ORDER, "autoCategoryOrder", prefs[KEY_AUTO_CATEGORY_ORDER] ?: "QUEUE,SONGS,ALBUMS,ARTISTS,GENRES,FOLDERS")
        val parsedCatOrder = catOrderStr.split(",")
            .mapNotNull { name -> runCatching { AutoCategory.valueOf(name.trim()) }.getOrNull() }
            .ifEmpty { listOf(AutoCategory.QUEUE, AutoCategory.SONGS, AutoCategory.ALBUMS, AutoCategory.ARTISTS, AutoCategory.GENRES, AutoCategory.FOLDERS) }
        val autoCategoryOrder = (parsedCatOrder + AutoCategory.entries).distinct()

        val miniPlayerActionOrderStr = getString(KEY_MINI_PLAYER_ACTION_BUTTON_ORDER, "miniPlayerActionButtonOrder", prefs[KEY_MINI_PLAYER_ACTION_BUTTON_ORDER] ?: "PLAY_CURRENT_ALBUM,PLAY_CURRENT_ARTIST,PLAY_PAUSE,NEXT,PREVIOUS,TOGGLE_SHUFFLE,TOGGLE_REPEAT,SHUFFLE_ALL_SONGS")
        val miniPlayerActionButtonOrder = miniPlayerActionOrderStr.split(",")
            .asSequence()
            .mapNotNull { name -> runCatching { GestureAction.valueOf(name.trim()) }.getOrNull() ?: GestureAction.fromKey(name.trim()) }
            .filter { (it != GestureAction.UNASSIGNED) && (it != GestureAction.OTHER_OPTION) }
            .toList()
            .ifEmpty {
                listOf(
                    GestureAction.PLAY_CURRENT_ALBUM,
                    GestureAction.PLAY_CURRENT_ARTIST,
                    GestureAction.PLAY_PAUSE,
                    GestureAction.NEXT,
                    GestureAction.PREVIOUS,
                    GestureAction.TOGGLE_SHUFFLE,
                    GestureAction.TOGGLE_REPEAT,
                    GestureAction.SHUFFLE_ALL_SONGS
                )
            }

        val actionOrderStr = getString(KEY_AUTO_ACTION_BUTTON_ORDER, "autoActionButtonOrder", prefs[KEY_AUTO_ACTION_BUTTON_ORDER] ?: "PLAY_CURRENT_ALBUM,PLAY_CURRENT_ARTIST,PLAY_PAUSE,NEXT,PREVIOUS,TOGGLE_SHUFFLE,TOGGLE_REPEAT,SHUFFLE_ALL_SONGS")
        val autoActionButtonOrder = actionOrderStr.split(",")
            .asSequence()
            .mapNotNull { name -> runCatching { GestureAction.valueOf(name.trim()) }.getOrNull() ?: GestureAction.fromKey(name.trim()) }
            .filter { (it != GestureAction.UNASSIGNED) && (it != GestureAction.OTHER_OPTION) }
            .toList()
            .ifEmpty {
                listOf(
                    GestureAction.PLAY_CURRENT_ALBUM,
                    GestureAction.PLAY_CURRENT_ARTIST,
                    GestureAction.PLAY_PAUSE,
                    GestureAction.NEXT,
                    GestureAction.PREVIOUS,
                    GestureAction.TOGGLE_SHUFFLE,
                    GestureAction.TOGGLE_REPEAT,
                    GestureAction.SHUFFLE_ALL_SONGS,
                )
            }

        DisplaySettings(
            artistFontSize = getFloat(KEY_ARTIST_FONT_SIZE, "DISPLAY_artistFontSize", 50f),
            songFontSize = getFloat(KEY_SONG_FONT_SIZE, "DISPLAY_songFontSize", 70f),
            albumFontSize = getFloat(KEY_ALBUM_FONT_SIZE, "DISPLAY_albumFontSize", 55f),
            artistAlignment = TextAlignmentOption.entries.find {
                it.name.equals(getString(KEY_ARTIST_ALIGNMENT, "ALIGN_ARTIST", "LEFT"), ignoreCase = true)
            } ?: TextAlignmentOption.LEFT,
            songAlignment = TextAlignmentOption.entries.find {
                it.name.equals(getString(KEY_SONG_ALIGNMENT, "ALIGN_SONG", "CENTER"), ignoreCase = true)
            } ?: TextAlignmentOption.CENTER,
            albumAlignment = TextAlignmentOption.entries.find {
                it.name.equals(getString(KEY_ALBUM_ALIGNMENT, "ALIGN_ALBUM", "RIGHT"), ignoreCase = true)
            } ?: TextAlignmentOption.RIGHT,
            minimumFontSize = getFloat(KEY_MINIMUM_FONT_SIZE, "DISPLAY_minimumFontSize", 35f),
            titleShrinkInPortrait = getBool(KEY_TITLE_SHRINK_PORTRAIT, "DISPLAY_titleShrinkInPortrait", true),
            titleShrinkLong = getBool(KEY_TITLE_SHRINK_LONG, "DISPLAY_titleShrinkLong", true),
            titleScrollLong = getBool(KEY_TITLE_SCROLL_LONG, "DISPLAY_titleScrollLong", false),
            titleDropShadow = getBool(KEY_TITLE_DROP_SHADOW, "DISPLAY_titleDropShadow", false),
            titleShadowBlur = getFloat(KEY_TITLE_SHADOW_BLUR, "titleShadowBlur", 6.0f).coerceIn(0.0f, 20.0f),
            titleShadowAlpha = getFloat(KEY_TITLE_SHADOW_ALPHA, "titleShadowAlpha", 0.60f).coerceIn(0.0f, 1.0f),
            titleShadowColor = getInt(KEY_TITLE_SHADOW_COLOR, "titleShadowColor", 0),
            titleSolidShadow = getBool(KEY_TITLE_SOLID_SHADOW, "DISPLAY_titleSolidShadow", false),
            titleSolidShadowBlur = getFloat(KEY_TITLE_SOLID_SHADOW_BLUR, "titleSolidShadowBlur", 10.0f).coerceIn(0.0f, 30.0f),
            titleSolidShadowAlpha = getFloat(KEY_TITLE_SOLID_SHADOW_ALPHA, "titleSolidShadowAlpha", 0.50f).coerceIn(0.0f, 1.0f),
            titleSolidShadowColor = getInt(KEY_TITLE_SOLID_SHADOW_COLOR, "titleSolidShadowColor", 0),
            titleSolidShadowSize = getFloat(KEY_TITLE_SOLID_SHADOW_SIZE, "titleSolidShadowSize", 10.0f).coerceIn(2.0f, 30.0f),
            titleStrokeText = getBool(KEY_TITLE_STROKE_TEXT, "DISPLAY_titleStrokeText", false),
            titleStrokeThickness = getFloat(KEY_TITLE_STROKE_THICKNESS, "titleStrokeThickness", 3.0f).coerceIn(1.0f, 10.0f),
            titleStrokeColor = getInt(KEY_TITLE_STROKE_COLOR, "titleStrokeColor", 0),
            titleStrokePlacement = getString(KEY_TITLE_STROKE_PLACEMENT, "titleStrokePlacement", "OUTER"),
            titleStrokeCorner = getString(KEY_TITLE_STROKE_CORNER, "titleStrokeCorner", "ROUNDED"),
            titleVerticalAlignment = TitleVerticalAlignment.entries.find {
                it.name.equals(getString(KEY_TITLE_VERTICAL_ALIGNMENT, "titleVerticalAlignment", "TITLE"), ignoreCase = true)
            } ?: TitleVerticalAlignment.TITLE,
            titleAdvancedExpanded = getBool(KEY_TITLE_ADVANCED_EXPANDED, "titleAdvancedExpanded", false),
            showAlbumArt = getBool(KEY_SHOW_ALBUM_ART, "DISPLAY_showAlbumArt", true),
            albumArtColors = getBool(KEY_ALBUM_ART_COLORS, "DISPLAY_albumArtColors", true),
            albumArtScale = albumArtScale,
            artAlignmentPortrait = artAlignmentPortrait,
            artAlignmentLandscape = artAlignmentLandscape,
            albumArtFade = getFloat(KEY_ALBUM_ART_FADE, "albumArtFade", 1.0f).takeIf { it >= 0.05f } ?: 1.0f,
            albumArtSaturation = getFloat(KEY_ALBUM_ART_SATURATION, "albumArtSaturation", 1.0f).coerceIn(0.0f, 1.0f),
            artDisplayLayout = run {
                val artLayoutOverride = Profile.resolveEffectiveOverride("DISPLAY_artDisplayLayout", activeStack, profiles)
                    ?: Profile.resolveEffectiveOverride("artDisplayLayout", activeStack, profiles)
                    ?: Profile.resolveEffectiveOverride("ART_LAYOUT_DOCKED", activeStack, profiles)?.let { if (it.toBooleanStrictOrNull() == true) ArtLayoutOption.DOCKED.name else null }
                    ?: Profile.resolveEffectiveOverride("ART_LAYOUT_OVERLAY", activeStack, profiles)?.let { if (it.toBooleanStrictOrNull() == true) ArtLayoutOption.OVERLAY.name else null }
                if (artLayoutOverride != null) {
                    ArtLayoutOption.entries.find { it.name.equals(artLayoutOverride, ignoreCase = true) }
                        ?: ArtLayoutOption.entries.getOrNull(artLayoutOverride.toIntOrNull() ?: -1)
                        ?: ArtLayoutOption.entries.getOrElse(prefs[KEY_ART_DISPLAY_LAYOUT] ?: 0) { ArtLayoutOption.OVERLAY }
                } else {
                    ArtLayoutOption.entries.getOrElse(prefs[KEY_ART_DISPLAY_LAYOUT] ?: 0) { ArtLayoutOption.OVERLAY }
                }
            },
            stretchArt = getBool(KEY_STRETCH_ART, "DISPLAY_stretchArt", false),
            echoArtEnabled = getBool(KEY_ECHO_ART_ENABLED, "DISPLAY_echoArtEnabled", false),
            blurArtEnabled = getBool(KEY_BLUR_ART_ENABLED, "DISPLAY_blurArtEnabled", false),
            blurArtRadius = getFloat(KEY_BLUR_ART_RADIUS, "DISPLAY_blurArtRadius", 24.0f).coerceIn(4.0f, 60.0f),
            echoArtCount = getInt(KEY_ECHO_ART_COUNT, "DISPLAY_echoArtCount", 1).coerceIn(1, 5),
            echoFadeSpread = getFloat(KEY_ECHO_FADE_SPREAD, "DISPLAY_echoFadeSpread", 0.45f).coerceIn(0.10f, 1.0f),
            echoBaseAlpha = getFloat(KEY_ECHO_BASE_ALPHA, "DISPLAY_echoBaseAlpha", 0.70f).coerceIn(0.10f, 1.0f),
            stretchBlendPoint = getFloat(KEY_STRETCH_BLEND_POINT, "DISPLAY_stretchBlendPoint", getFloat(KEY_STRETCH_BLEND_SPAN, "DISPLAY_stretchBlendSpan", 0.90f)).coerceIn(0.10f, 1.0f),
            stretchBlendDistance = getFloat(KEY_STRETCH_BLEND_DISTANCE, "DISPLAY_stretchBlendDistance", 0.10f).coerceIn(0.0f, 0.50f),
            stretchSampleWidth = getInt(KEY_STRETCH_SAMPLE_WIDTH, "DISPLAY_stretchSampleWidth", 2).coerceIn(1, 10),
            stretchFadeEdge = getBool(KEY_STRETCH_FADE_EDGE, "DISPLAY_stretchFadeEdge", false),
            blendPretreatment = getBool(KEY_BLEND_PRETREATMENT, "DISPLAY_blendPretreatment", true),
            matchArtColorPriority = matchArtColorPriority,
            adaptiveDockedArt = getBool(KEY_ADAPTIVE_DOCKED_ART, "DISPLAY_adaptiveDockedArt", false),
            separateTouchZones = getBool(KEY_SEPARATE_TOUCH_ZONES, "DISPLAY_separateTouchZones", false),
            hudType = hudType,
            scrubHudType = scrubHudType,
            volumeAlwaysOn = getBool(KEY_VOLUME_ALWAYS_ON, "DISPLAY_volumeAlwaysOn", true),
            showStatusBar = getBool(KEY_SHOW_STATUS_BAR, "DISPLAY_showStatusBar", false),
            showActions = getBool(KEY_SHOW_ACTIONS, "DISPLAY_showActions", true),
            hudLineThickness = getFloat(KEY_HUD_LINE_THICKNESS, "DISPLAY_hudLineThickness", 16f),
            hudDropShadow = getBool(KEY_HUD_DROP_SHADOW, "DISPLAY_hudDropShadow", false),
            hudShadowBlur = getFloat(KEY_HUD_SHADOW_BLUR, "hudShadowBlur", 8.0f).coerceIn(0.0f, 24.0f),
            hudShadowAlpha = getFloat(KEY_HUD_SHADOW_ALPHA, "hudShadowAlpha", 0.50f).coerceIn(0.0f, 1.0f),
            hudShadowColor = getInt(KEY_HUD_SHADOW_COLOR, "hudShadowColor", 0),
            artistFontKey = getString(KEY_ARTIST_FONT_KEY, "DISPLAY_artistFontKey", "DEFAULT"),
            songFontKey = getString(KEY_SONG_FONT_KEY, "DISPLAY_songFontKey", "DEFAULT"),
            albumFontKey = getString(KEY_ALBUM_FONT_KEY, "DISPLAY_albumFontKey", "DEFAULT"),
            artistBold = getBool(KEY_ARTIST_BOLD, "DISPLAY_artistBold", true),
            artistItalic = getBool(KEY_ARTIST_ITALIC, "DISPLAY_artistItalic", false),
            artistUnderline = getBool(KEY_ARTIST_UNDERLINE, "DISPLAY_artistUnderline", false),
            songBold = getBool(KEY_SONG_BOLD, "DISPLAY_songBold", true),
            songItalic = getBool(KEY_SONG_ITALIC, "DISPLAY_songItalic", false),
            songUnderline = getBool(KEY_SONG_UNDERLINE, "DISPLAY_songUnderline", false),
            albumBold = getBool(KEY_ALBUM_BOLD, "DISPLAY_albumBold", false),
            albumItalic = getBool(KEY_ALBUM_ITALIC, "DISPLAY_albumItalic", false),
            albumUnderline = getBool(KEY_ALBUM_UNDERLINE, "DISPLAY_albumUnderline", false),
            keepScreenOn = getBool(KEY_KEEP_SCREEN_ON, "DISPLAY_keepScreenOn", true),
            immersiveMode = getBool(KEY_IMMERSIVE_MODE, "DISPLAY_immersiveMode", true),
            numEdgeRegions = getInt(KEY_NUM_EDGE_REGIONS, "numEdgeRegions", 3),
            numArtEdgeRegions = getInt(KEY_NUM_ART_EDGE_REGIONS, "numArtEdgeRegions", 3),
            multiTouchWindowMs = getInt(KEY_MULTI_TOUCH_WINDOW_MS, "multiTouchWindowMs", 70),
            touchSlopDp = getFloat(KEY_TOUCH_SLOP_DP, "touchSlopDp", 5.0f),
            longPressThresholdMs = getLong(KEY_LONG_PRESS_THRESHOLD_MS, "longPressThresholdMs", 280L),
            doubleTapTimeoutMs = getLong(KEY_DOUBLE_TAP_TIMEOUT_MS, "doubleTapTimeoutMs", 220L),
            bottomButtonSpaceDp = getFloat(KEY_BOTTOM_BUTTON_SPACE_DP, "bottomButtonSpaceDp", 36.0f),
            edgeButtonRadialMenu = getBool(KEY_EDGE_BUTTON_RADIAL_MENU, "DISPLAY_edgeButtonRadialMenu", false),
            longPressRadialMenus = getBool(KEY_LONG_PRESS_RADIAL_MENUS, "DISPLAY_longPressRadialMenus", true),
            titleOrder = titleOrder,
            autoCategoryOrder = autoCategoryOrder,
            autoShowAlbumArt = getBool(KEY_AUTO_SHOW_ALBUM_ART, "AUTO_autoShowAlbumArt", true),
            autoAlbumStyleGrid = getBool(KEY_AUTO_ALBUM_STYLE_GRID, "AUTO_autoAlbumStyleGrid", true),
            autoArtistStyleGrid = getBool(KEY_AUTO_ARTIST_STYLE_GRID, "AUTO_autoArtistStyleGrid", false),
            autoAutoplayOnConnect = getBool(KEY_AUTO_AUTOPLAY_ON_CONNECT, "AUTO_autoAutoplayOnConnect", false),
            autoVoiceSearch = getBool(KEY_AUTO_VOICE_SEARCH, "AUTO_autoVoiceSearch", true),
            autoSpeedVolumeEnabled = getBool(KEY_AUTO_SPEED_VOLUME_ENABLED, "AUTO_speedVolume", false),
            autoAmbientNoiseEnabled = getBool(KEY_AUTO_AMBIENT_NOISE_ENABLED, "AUTO_ambientNoise", false),
            autoDefaultVolume = getInt(KEY_AUTO_DEFAULT_VOLUME, "autoDefaultVolume", 50),
            autoMinSpeedThreshold = getFloat(KEY_AUTO_MIN_SPEED_THRESHOLD, "autoMinSpeedThreshold", 15f),
            autoSpeedVolumeRatio = getFloat(KEY_AUTO_SPEED_VOLUME_RATIO, "autoSpeedVolumeRatio", 1.0f),
            autoSpeedUnit = getString(KEY_AUTO_SPEED_UNIT, "AUTO_autoSpeedUnit", "MPH"),
            drivingModeEnabled = getBool(KEY_DRIVING_MODE_ENABLED, "AUTO_drivingMode", false),
            autoEnableDrivingMode = getBool(KEY_AUTO_ENABLE_DRIVING_MODE, "AUTO_autoEnableDrivingMode", false),
            pickerAlphabetBarOnLeft = getBool(KEY_PICKER_ALPHABET_BAR_ON_LEFT, "LIBRARY_pickerAlphabetBarOnLeft", false),
            denoiseFilterMode = getString(KEY_DENOISE_FILTER_MODE, "DENOISE_FILTER_MODE", "OFF"),
            denoiseDampeningIntensity = getFloat(KEY_DENOISE_INTENSITY, "DENOISE_INTENSITY", 0.7f),
            miniPlayerActionButtonOrder = miniPlayerActionButtonOrder,
            autoActionButtonOrder = autoActionButtonOrder,
            autoSafeZoneRatio = getFloat(KEY_AUTO_SAFE_ZONE_RATIO, "AUTO_autoSafeZoneRatio", 0.76f),
            autoMapsSafeZoneRatio = getFloat(KEY_AUTO_MAPS_SAFE_ZONE_RATIO, "AUTO_autoMapsSafeZoneRatio", 0.63f),
            autoArtPaddingMode = getString(KEY_AUTO_ART_PADDING_MODE, "AUTO_autoArtPaddingMode", "FILL"),
            autoAdaptiveScaling = getBool(KEY_AUTO_ADAPTIVE_SCALING, "AUTO_autoAdaptiveScaling", true),
            autoPanelFallbackMode = try {
                com.travelingtunes.app.core.model.AutoPanelFallbackMode.valueOf(
                    getString(KEY_AUTO_PANEL_FALLBACK_MODE, "AUTO_autoPanelFallbackMode", "ADAPTIVE_AUTO_DETECT")
                )
            } catch (_: Exception) { com.travelingtunes.app.core.model.AutoPanelFallbackMode.ADAPTIVE_AUTO_DETECT },
            learnedMapsViewFingerprint = com.travelingtunes.app.core.model.AutoViewFingerprint.fromJson(
                getString(KEY_LEARNED_MAPS_VIEW_FINGERPRINT, "AUTO_learnedMapsViewFingerprint", "")
            ),
            learnedStandardViewFingerprint = com.travelingtunes.app.core.model.AutoViewFingerprint.fromJson(
                getString(KEY_LEARNED_STANDARD_VIEW_FINGERPRINT, "AUTO_learnedStandardViewFingerprint", "")
            ),
            artCacheMode = try {
                com.travelingtunes.app.core.model.ArtCacheMode.valueOf(getString(KEY_ART_CACHE_MODE, "ART_artCacheMode", "BALANCED"))
            } catch (_: Exception) { com.travelingtunes.app.core.model.ArtCacheMode.BALANCED },
            autoPurgeArtworkCache = getBool(KEY_AUTO_PURGE_ARTWORK_CACHE, "ART_autoPurgeArtworkCache", true),
            artCacheQuotaMb = getInt(KEY_ART_CACHE_QUOTA_MB, "ART_artCacheQuotaMb", 50)
        )
    }

    val themeSettingsFlow: Flow<ThemeSettings> = context.dataStore.data.map { prefs ->
        val activeProfileId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
        val rawStackStr = prefs[KEY_ACTIVE_PROFILE_STACK] ?: activeProfileId
        val stackIds = rawStackStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON])
        val activeStack = stackIds.mapNotNull { id -> profiles.find { it.id == id } }.ifEmpty {
            listOf(profiles.find { it.id == activeProfileId } ?: Profile.DEFAULT)
        }

        fun getBool(prefKey: Preferences.Key<Boolean>, overrideKey: String, defaultVal: Boolean): Boolean {
            val ov = Profile.resolveEffectiveOverride(overrideKey, activeStack, profiles)
                ?: Profile.resolveEffectiveOverride(prefKey.name, activeStack, profiles)
            if (ov != null) return ov.toBooleanStrictOrNull() ?: defaultVal
            return prefs[prefKey] ?: defaultVal
        }

        fun getFloat(prefKey: Preferences.Key<Float>, overrideKey: String, defaultVal: Float): Float {
            val ov = Profile.resolveEffectiveOverride(overrideKey, activeStack, profiles)
                ?: Profile.resolveEffectiveOverride(prefKey.name, activeStack, profiles)
            if (ov != null) return ov.toFloatOrNull() ?: defaultVal
            return prefs[prefKey] ?: defaultVal
        }

        fun getInt(prefKey: Preferences.Key<Int>, overrideKey: String, defaultVal: Int): Int {
            val ov = Profile.resolveEffectiveOverride(overrideKey, activeStack, profiles)
                ?: Profile.resolveEffectiveOverride(prefKey.name, activeStack, profiles)
            if (ov != null) return ov.toIntOrNull() ?: defaultVal
            return prefs[prefKey] ?: defaultVal
        }

        fun getLong(prefKey: Preferences.Key<Long>, overrideKey: String, defaultVal: Long): Long {
            val ov = Profile.resolveEffectiveOverride(overrideKey, activeStack, profiles)
                ?: Profile.resolveEffectiveOverride(prefKey.name, activeStack, profiles)
            if (ov != null) return ov.toLongOrNull() ?: defaultVal
            return prefs[prefKey] ?: defaultVal
        }

        fun getString(prefKey: Preferences.Key<String>, overrideKey: String, defaultVal: String): String {
            return Profile.resolveEffectiveOverride(overrideKey, activeStack, profiles)
                ?: Profile.resolveEffectiveOverride(prefKey.name, activeStack, profiles)
                ?: prefs[prefKey]
                ?: defaultVal
        }

        val textRed = getFloat(KEY_CUSTOM_TEXT_RED, "customTextRed", 22f)
        val textGreen = getFloat(KEY_CUSTOM_TEXT_GREEN, "customTextGreen", 22f)
        val textBlue = getFloat(KEY_CUSTOM_TEXT_BLUE, "customTextBlue", 180f)

        ThemeSettings(
            currentThemeName = getString(KEY_CURRENT_THEME, "THEME_currentThemeName", getString(KEY_CURRENT_THEME, "currentThemeName", ColorTheme.MATCH_ALBUM_ART.name)),
            customTextRed = textRed,
            customTextGreen = textGreen,
            customTextBlue = textBlue,
            customSongTitleRed = getFloat(KEY_CUSTOM_SONG_TITLE_RED, "customSongTitleRed", textRed),
            customSongTitleGreen = getFloat(KEY_CUSTOM_SONG_TITLE_GREEN, "customSongTitleGreen", textGreen),
            customSongTitleBlue = getFloat(KEY_CUSTOM_SONG_TITLE_BLUE, "customSongTitleBlue", textBlue),
            customArtistTitleRed = getFloat(KEY_CUSTOM_ARTIST_TITLE_RED, "customArtistTitleRed", textRed),
            customArtistTitleGreen = getFloat(KEY_CUSTOM_ARTIST_TITLE_GREEN, "customArtistTitleGreen", textGreen),
            customArtistTitleBlue = getFloat(KEY_CUSTOM_ARTIST_TITLE_BLUE, "customArtistTitleBlue", textBlue),
            customAlbumTitleRed = getFloat(KEY_CUSTOM_ALBUM_TITLE_RED, "customAlbumTitleRed", textRed),
            customAlbumTitleGreen = getFloat(KEY_CUSTOM_ALBUM_TITLE_GREEN, "customAlbumTitleGreen", textGreen),
            customAlbumTitleBlue = getFloat(KEY_CUSTOM_ALBUM_TITLE_BLUE, "customAlbumTitleBlue", textBlue),
            customBGRed = getFloat(KEY_CUSTOM_BG_RED, "customBGRed", 200f),
            customBGGreen = getFloat(KEY_CUSTOM_BG_GREEN, "customBGGreen", 200f),
            customBGBlue = getFloat(KEY_CUSTOM_BG_BLUE, "customBGBlue", 100f),
            dimAtNight = getBool(KEY_DIM_AT_NIGHT, "THEME_dimAtNight", true),
            invertAtNight = getBool(KEY_INVERT_AT_NIGHT, "THEME_invertAtNight", false),
            sunRiseHour = getInt(KEY_SUNRISE_HOUR, "sunRiseHour", 6),
            sunSetHour = getInt(KEY_SUNSET_HOUR, "sunSetHour", 19),
            isRounded = getBool(KEY_THEME_ROUNDED, "THEME_isRounded", false),
            isGlass = getBool(KEY_THEME_GLASS, "THEME_isGlass", false)
        )
    }

    val gestureBindingsFlow: Flow<Map<GestureTrigger, GestureBinding>> = context.dataStore.data.map { prefs ->
        val activeProfileId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
        val rawStackStr = prefs[KEY_ACTIVE_PROFILE_STACK] ?: activeProfileId
        val stackIds = rawStackStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON])
        val activeStack = stackIds.mapNotNull { id -> profiles.find { it.id == id } }.ifEmpty {
            listOf(profiles.find { it.id == activeProfileId } ?: Profile.DEFAULT)
        }

        fun getString(key: String, defaultVal: String): String {
            return Profile.resolveEffectiveOverride(key, activeStack, profiles)
                ?: prefs[stringPreferencesKey(key)]
                ?: defaultVal
        }

        fun getBool(key: String, defaultVal: Boolean): Boolean {
            val ov = Profile.resolveEffectiveOverride(key, activeStack, profiles)
            if (ov != null) return ov.toBooleanStrictOrNull() ?: defaultVal
            return prefs[booleanPreferencesKey(key)] ?: defaultVal
        }

        GestureTrigger.entries.associateWith { trigger ->
            val actionKey = getString(trigger.key, trigger.defaultActionKey)
            val isContinuous = getBool("${trigger.key}Continuous", trigger.isContinuousDefault)
            val otherOptionKey = getString("${trigger.key}_other_target", "")

            val artActionKey = getString("${trigger.key}_art", GestureAction.UNASSIGNED.name)
            val artOtherOptionKey = getString("${trigger.key}_art_other_target", "")

            val defaultTitleKey = if (trigger.category == GestureCategory.SCREEN_REGION) actionKey else GestureAction.UNASSIGNED.name
            val titleActionKey = getString("${trigger.key}_title", defaultTitleKey)
            val titleOtherOptionKey = getString("${trigger.key}_title_other_target", "")

            val profileTargetsStr = getString("profileSwitchTargets_${trigger.key}", "")
            val profileParentId = getString("profileParent_${trigger.key}", "")

            GestureBinding(
                trigger = trigger,
                action = GestureAction.fromKey(actionKey),
                isContinuous = isContinuous,
                otherOptionKey = otherOptionKey.ifEmpty { null },
                artAction = GestureAction.fromKey(artActionKey),
                artOtherOptionKey = artOtherOptionKey.ifEmpty { null },
                titleAction = GestureAction.fromKey(titleActionKey),
                titleOtherOptionKey = titleOtherOptionKey.ifEmpty { null },
                profileSwitchTargets = profileTargetsStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { null },
                profileParentId = profileParentId.ifEmpty { null }
            )
        }
    }

    fun getRadialMenuActionsFlow(triggerKey: String): Flow<List<GestureAction>> {
        return context.dataStore.data.map { prefs ->
            val activeProfileId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
            val rawStackStr = prefs[KEY_ACTIVE_PROFILE_STACK] ?: activeProfileId
            val stackIds = rawStackStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON])
            val activeStack = stackIds.mapNotNull { id -> profiles.find { it.id == id } }.ifEmpty {
                listOf(profiles.find { it.id == activeProfileId } ?: Profile.DEFAULT)
            }

            val rawStr = Profile.resolveEffectiveOverride("radial_actions_$triggerKey", activeStack, profiles)
                ?: prefs[stringPreferencesKey("radial_actions_$triggerKey")]

            if (rawStr.isNullOrEmpty()) {
                DEFAULT_RADIAL_ACTIONS
            } else {
                rawStr.split(",").map { GestureAction.fromKey(it) }
            }
        }
    }

    val gpsVolumeEnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        val activeProfileId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
        val rawStackStr = prefs[KEY_ACTIVE_PROFILE_STACK] ?: activeProfileId
        val stackIds = rawStackStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON])
        val activeStack = stackIds.mapNotNull { id -> profiles.find { it.id == id } }.ifEmpty {
            listOf(profiles.find { it.id == activeProfileId } ?: Profile.DEFAULT)
        }

        val ov = Profile.resolveEffectiveOverride("LIBRARY_gpsVolume", activeStack, profiles)
            ?: Profile.resolveEffectiveOverride("gpsVolume", activeStack, profiles)
        if (ov != null) return@map ov.toBooleanStrictOrNull() ?: false
        prefs[KEY_GPS_VOLUME] ?: false
    }

    val gpsSensitivityFlow: Flow<Float> = context.dataStore.data.map { prefs ->
        val activeProfileId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
        val rawStackStr = prefs[KEY_ACTIVE_PROFILE_STACK] ?: activeProfileId
        val stackIds = rawStackStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON])
        val activeStack = stackIds.mapNotNull { id -> profiles.find { it.id == id } }.ifEmpty {
            listOf(profiles.find { it.id == activeProfileId } ?: Profile.DEFAULT)
        }

        val ov = Profile.resolveEffectiveOverride("LIBRARY_gpsSensitivity", activeStack, profiles)
            ?: Profile.resolveEffectiveOverride("gpsSensitivity", activeStack, profiles)
        if (ov != null) return@map ov.toFloatOrNull() ?: 0.5f
        prefs[KEY_GPS_SENSITIVITY] ?: 0.5f
    }

    val musicFolderUriFlow: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_MUSIC_FOLDER_URI]
    }

    val musicFolderNameFlow: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_MUSIC_FOLDER_NAME]
    }

    val lastScanTimeFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[KEY_LAST_SCAN_TIME] ?: 0L
    }

    val firstRunPromptedFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_FIRST_RUN_PROMPTED] ?: false
    }

    val autoRescanFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        val activeProfileId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
        val rawStackStr = prefs[KEY_ACTIVE_PROFILE_STACK] ?: activeProfileId
        val stackIds = rawStackStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON])
        val activeStack = stackIds.mapNotNull { id -> profiles.find { it.id == id } }.ifEmpty {
            listOf(profiles.find { it.id == activeProfileId } ?: Profile.DEFAULT)
        }

        val ov = Profile.resolveEffectiveOverride("LIBRARY_autoRescan", activeStack, profiles)
            ?: Profile.resolveEffectiveOverride("autoRescan", activeStack, profiles)
        if (ov != null) return@map ov.toBooleanStrictOrNull() ?: false
        prefs[KEY_AUTO_RESCAN] ?: false
    }

    val normalizationModeFlow: Flow<NormalizationMode> = context.dataStore.data.map { prefs ->
        val activeProfileId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
        val rawStackStr = prefs[KEY_ACTIVE_PROFILE_STACK] ?: activeProfileId
        val stackIds = rawStackStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON])
        val activeStack = stackIds.mapNotNull { id -> profiles.find { it.id == id } }.ifEmpty {
            listOf(profiles.find { it.id == activeProfileId } ?: Profile.DEFAULT)
        }

        val modeName = Profile.resolveEffectiveOverride("normalizationMode", activeStack, profiles)
            ?: prefs[KEY_NORMALIZATION_MODE]
        if (modeName != null) {
            NormalizationMode.entries.find { it.name.equals(modeName, ignoreCase = true) } ?: NormalizationMode.ALBUM
        } else {
            NormalizationMode.ALBUM
        }
    }

    suspend fun setNormalizationMode(mode: NormalizationMode) {
        context.dataStore.edit { prefs ->
            prefs[KEY_NORMALIZATION_MODE] = mode.name
        }
    }

    val normalizationSettingsFlow: Flow<NormalizationSettings> = context.dataStore.data.map { prefs ->
        val activeProfileId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
        val rawStackStr = prefs[KEY_ACTIVE_PROFILE_STACK] ?: activeProfileId
        val stackIds = rawStackStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON])
        val activeStack = stackIds.mapNotNull { id -> profiles.find { it.id == id } }.ifEmpty {
            listOf(profiles.find { it.id == activeProfileId } ?: Profile.DEFAULT)
        }

        val crossfeedOv = Profile.resolveEffectiveOverride("crossfeedMode", activeStack, profiles)
        val crossfeedName = crossfeedOv ?: prefs[KEY_CROSSFEED_MODE]
        val crossfeedMode = if (crossfeedName != null) {
            CrossfeedMode.entries.find { it.name.equals(crossfeedName, ignoreCase = true) } ?: CrossfeedMode.AUTO_DETECT
        } else {
            CrossfeedMode.AUTO_DETECT
        }

        val targetRmsOv = Profile.resolveEffectiveOverride("targetRms", activeStack, profiles)
        val maxPeakOv = Profile.resolveEffectiveOverride("maxPeak", activeStack, profiles)
        val maxGainBoostOv = Profile.resolveEffectiveOverride("maxGainBoost", activeStack, profiles)
        val fullScanOv = Profile.resolveEffectiveOverride("fullScanEnabled", activeStack, profiles)

        NormalizationSettings(
            targetRms = targetRmsOv?.toFloatOrNull() ?: prefs[KEY_TARGET_RMS] ?: 0.15f,
            maxPeak = maxPeakOv?.toFloatOrNull() ?: prefs[KEY_MAX_PEAK] ?: 0.98f,
            maxGainBoost = maxGainBoostOv?.toFloatOrNull() ?: prefs[KEY_MAX_GAIN_BOOST] ?: 4.0f,
            fullScanEnabled = fullScanOv?.toBooleanStrictOrNull() ?: prefs[KEY_FULL_SCAN_ENABLED] ?: false,
            crossfeedMode = crossfeedMode
        )
    }

    suspend fun setNormalizationSettings(settings: NormalizationSettings) {
        context.dataStore.edit { prefs ->
            val activeId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
            prefs[KEY_TARGET_RMS] = settings.targetRms.coerceIn(0.05f, 0.30f)
            prefs[KEY_MAX_PEAK] = settings.maxPeak.coerceIn(0.80f, 0.999f)
            prefs[KEY_MAX_GAIN_BOOST] = settings.maxGainBoost.coerceIn(1.0f, 10.0f)
            prefs[KEY_FULL_SCAN_ENABLED] = settings.fullScanEnabled
            prefs[KEY_CROSSFEED_MODE] = settings.crossfeedMode.name

            if (activeId != Profile.DEFAULT_ID) {
                val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON]).map { profile ->
                    if (profile.id == activeId) {
                        val updatedMap = profile.overrides.toMutableMap()
                        updatedMap["targetRms"] = settings.targetRms.coerceIn(0.05f, 0.30f).toString()
                        updatedMap["maxPeak"] = settings.maxPeak.coerceIn(0.80f, 0.999f).toString()
                        updatedMap["maxGainBoost"] = settings.maxGainBoost.coerceIn(1.0f, 10.0f).toString()
                        updatedMap["fullScanEnabled"] = settings.fullScanEnabled.toString()
                        updatedMap["crossfeedMode"] = settings.crossfeedMode.name
                        profile.copy(overrides = updatedMap)
                    } else profile
                }
                prefs[KEY_PROFILES_JSON] = Profile.listToJson(profiles)
            }
        }
    }

    val lastSettingsSubmenuFlow: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_LAST_SETTINGS_SUBMENU]
    }

    suspend fun setLastSettingsSubmenu(submenuName: String?) {
        context.dataStore.edit { prefs ->
            if (submenuName == null) {
                prefs.remove(KEY_LAST_SETTINGS_SUBMENU)
            } else {
                prefs[KEY_LAST_SETTINGS_SUBMENU] = submenuName
            }
        }
    }

    val savedPlaybackStateFlow: Flow<SavedPlaybackState> = context.dataStore.data.map { prefs ->
        val queueStr = prefs[KEY_SAVED_QUEUE_IDS] ?: ""
        val queueIds = queueStr.split(",").mapNotNull { it.trim().toLongOrNull() }
        val isShuffle = prefs[KEY_SAVED_SHUFFLE] ?: false
        val isRepeat = prefs[KEY_SAVED_REPEAT] ?: false

        val repeatModeName = prefs[KEY_SAVED_REPEAT_MODE]
        val repeatMode = if (repeatModeName != null) {
            RepeatMode.entries.find { it.name.equals(repeatModeName, ignoreCase = true) } ?: RepeatMode.OFF
        } else {
            if (isRepeat) RepeatMode.SONG else RepeatMode.OFF
        }

        val shuffleModeName = prefs[KEY_SAVED_SHUFFLE_MODE]
        val shuffleMode = if (shuffleModeName != null) {
            ShuffleMode.entries.find { it.name.equals(shuffleModeName, ignoreCase = true) } ?: ShuffleMode.OFF
        } else {
            if (isShuffle) ShuffleMode.SONGS else ShuffleMode.OFF
        }

        SavedPlaybackState(
            queueIds = queueIds,
            activeSongId = prefs[KEY_ACTIVE_SONG_ID] ?: -1L,
            activeSongIndex = prefs[KEY_ACTIVE_SONG_INDEX] ?: 0,
            positionMs = prefs[KEY_PLAYBACK_POSITION_MS] ?: 0L,
            isShuffle = isShuffle,
            isRepeat = isRepeat,
            repeatMode = repeatMode,
            shuffleMode = shuffleMode
        )
    }

    suspend fun savePlaybackState(
        queueIds: List<Long>,
        activeSongId: Long,
        activeSongIndex: Int,
        positionMs: Long,
        isShuffle: Boolean,
        isRepeat: Boolean,
        repeatMode: RepeatMode = if (isRepeat) RepeatMode.SONG else RepeatMode.OFF,
        shuffleMode: ShuffleMode = if (isShuffle) ShuffleMode.SONGS else ShuffleMode.OFF
    ) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SAVED_QUEUE_IDS] = queueIds.joinToString(",")
            prefs[KEY_ACTIVE_SONG_ID] = activeSongId
            prefs[KEY_ACTIVE_SONG_INDEX] = activeSongIndex
            prefs[KEY_PLAYBACK_POSITION_MS] = positionMs
            prefs[KEY_SAVED_SHUFFLE] = isShuffle
            prefs[KEY_SAVED_REPEAT] = isRepeat
            prefs[KEY_SAVED_REPEAT_MODE] = repeatMode.name
            prefs[KEY_SAVED_SHUFFLE_MODE] = shuffleMode.name
        }
    }

    suspend fun setMusicFolder(uri: String?, name: String?) {
        context.dataStore.edit { prefs ->
            if (uri != null) prefs[KEY_MUSIC_FOLDER_URI] = uri else prefs.remove(KEY_MUSIC_FOLDER_URI)
            if (name != null) prefs[KEY_MUSIC_FOLDER_NAME] = name else prefs.remove(KEY_MUSIC_FOLDER_NAME)
        }
    }

    suspend fun setLastScanTime(time: Long) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LAST_SCAN_TIME] = time
        }
    }

    suspend fun setFirstRunPrompted(prompted: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_FIRST_RUN_PROMPTED] = prompted
        }
    }

    suspend fun setAutoRescan(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            val activeId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
            if (activeId == Profile.DEFAULT_ID) {
                prefs[KEY_AUTO_RESCAN] = enabled
            } else {
                val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON]).map { profile ->
                    if (profile.id == activeId) {
                        val updatedMap = profile.overrides.toMutableMap()
                        updatedMap["LIBRARY_autoRescan"] = enabled.toString()
                        updatedMap["autoRescan"] = enabled.toString()
                        profile.copy(overrides = updatedMap)
                    } else profile
                }
                prefs[KEY_PROFILES_JSON] = Profile.listToJson(profiles)
            }
        }
    }

    suspend fun setDrivingModeEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DRIVING_MODE_ENABLED] = enabled
            if (!enabled) {
                prefs[KEY_AUTO_SPEED_VOLUME_ENABLED] = false
                prefs[KEY_AUTO_AMBIENT_NOISE_ENABLED] = false
            }
            val activeId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
            if (activeId != Profile.DEFAULT_ID) {
                val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON]).map { profile ->
                    if (profile.id == activeId) {
                        val updatedMap = profile.overrides.toMutableMap()
                        updatedMap["AUTO_drivingMode"] = enabled.toString()
                        updatedMap["drivingModeEnabled"] = enabled.toString()
                        if (!enabled) {
                            updatedMap["AUTO_speedVolume"] = "false"
                            updatedMap["autoSpeedVolumeEnabled"] = "false"
                            updatedMap["AUTO_ambientNoise"] = "false"
                            updatedMap["autoAmbientNoiseEnabled"] = "false"
                        } else {
                            updatedMap["AUTO_speedVolume"] = (prefs[KEY_AUTO_SPEED_VOLUME_ENABLED] ?: false).toString()
                            updatedMap["autoSpeedVolumeEnabled"] = (prefs[KEY_AUTO_SPEED_VOLUME_ENABLED] ?: false).toString()
                            updatedMap["AUTO_ambientNoise"] = (prefs[KEY_AUTO_AMBIENT_NOISE_ENABLED] ?: false).toString()
                            updatedMap["autoAmbientNoiseEnabled"] = (prefs[KEY_AUTO_AMBIENT_NOISE_ENABLED] ?: false).toString()
                        }
                        profile.copy(overrides = updatedMap)
                    } else profile
                }
                prefs[KEY_PROFILES_JSON] = Profile.listToJson(profiles)
            }
        }
    }

    suspend fun setAutoDefaultVolume(volumePercent: Int) {
        context.dataStore.edit { prefs ->
            val activeId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
            if (activeId == Profile.DEFAULT_ID) {
                prefs[KEY_AUTO_DEFAULT_VOLUME] = volumePercent.coerceIn(0, 100)
            } else {
                val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON]).map { profile ->
                    if (profile.id == activeId) {
                        val updatedMap = profile.overrides.toMutableMap()
                        updatedMap["autoDefaultVolume"] = volumePercent.coerceIn(0, 100).toString()
                        profile.copy(overrides = updatedMap)
                    } else profile
                }
                prefs[KEY_PROFILES_JSON] = Profile.listToJson(profiles)
            }
        }
    }

    suspend fun setDenoiseFilterMode(mode: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DENOISE_FILTER_MODE] = mode
        }
    }

    suspend fun setDenoiseDampeningIntensity(intensity: Float) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DENOISE_INTENSITY] = intensity.coerceIn(0.0f, 1.0f)
        }
    }

    val equalizerSettingsFlow: Flow<com.travelingtunes.app.core.model.EqualizerSettings> = context.dataStore.data.map { prefs ->
        val enabled = prefs[KEY_EQUALIZER_ENABLED] ?: false
        val presetId = prefs[KEY_EQUALIZER_PRESET_ID] ?: "FLAT"
        val customStr = prefs[KEY_EQUALIZER_CUSTOM_GAINS] ?: "0.0,0.0,0.0,0.0,0.0"
        val customGains = customStr.split(",").mapNotNull { it.trim().toFloatOrNull() }.takeIf { it.size == 5 }
            ?: listOf(0f, 0f, 0f, 0f, 0f)
        com.travelingtunes.app.core.model.EqualizerSettings(
            enabled = enabled,
            presetId = presetId,
            customGainsDb = customGains
        )
    }

    suspend fun setEqualizerEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_EQUALIZER_ENABLED] = enabled
        }
    }

    suspend fun setEqualizerPreset(presetId: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_EQUALIZER_PRESET_ID] = presetId
        }
    }

    suspend fun setEqualizerCustomGains(gainsDb: List<Float>) {
        context.dataStore.edit { prefs ->
            prefs[KEY_EQUALIZER_PRESET_ID] = "CUSTOM"
            prefs[KEY_EQUALIZER_CUSTOM_GAINS] = gainsDb.joinToString(",") { "%.1f".format(it) }
        }
    }

    suspend fun toggleDrivingMode() {
        context.dataStore.edit { prefs ->
            val activeId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
            val rawStackStr = prefs[KEY_ACTIVE_PROFILE_STACK] ?: activeId
            val stackIds = rawStackStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON])
            val activeStack = stackIds.mapNotNull { id -> profiles.find { it.id == id } }.ifEmpty {
                listOf(profiles.find { it.id == activeId } ?: Profile.DEFAULT)
            }
            val ov = Profile.resolveEffectiveOverride("AUTO_drivingMode", activeStack, profiles)
                ?: Profile.resolveEffectiveOverride("drivingModeEnabled", activeStack, profiles)
            val currentEffective = ov?.toBooleanStrictOrNull() ?: (prefs[KEY_DRIVING_MODE_ENABLED] ?: false)
            val next = !currentEffective

            prefs[KEY_DRIVING_MODE_ENABLED] = next
            if (!next) {
                prefs[KEY_AUTO_SPEED_VOLUME_ENABLED] = false
                prefs[KEY_AUTO_AMBIENT_NOISE_ENABLED] = false
            }
            if (activeId != Profile.DEFAULT_ID) {
                val updatedProfiles = profiles.map { profile ->
                    if (profile.id == activeId) {
                        val updatedMap = profile.overrides.toMutableMap()
                        updatedMap["AUTO_drivingMode"] = next.toString()
                        updatedMap["drivingModeEnabled"] = next.toString()
                        if (!next) {
                            updatedMap["AUTO_speedVolume"] = "false"
                            updatedMap["autoSpeedVolumeEnabled"] = "false"
                            updatedMap["AUTO_ambientNoise"] = "false"
                            updatedMap["autoAmbientNoiseEnabled"] = "false"
                        } else {
                            updatedMap["AUTO_speedVolume"] = (prefs[KEY_AUTO_SPEED_VOLUME_ENABLED] ?: false).toString()
                            updatedMap["autoSpeedVolumeEnabled"] = (prefs[KEY_AUTO_SPEED_VOLUME_ENABLED] ?: false).toString()
                            updatedMap["AUTO_ambientNoise"] = (prefs[KEY_AUTO_AMBIENT_NOISE_ENABLED] ?: false).toString()
                            updatedMap["autoAmbientNoiseEnabled"] = (prefs[KEY_AUTO_AMBIENT_NOISE_ENABLED] ?: false).toString()
                        }
                        profile.copy(overrides = updatedMap)
                    } else profile
                }
                prefs[KEY_PROFILES_JSON] = Profile.listToJson(updatedProfiles)
            }
        }
    }

    suspend fun updateGestureBinding(
        trigger: GestureTrigger,
        action: GestureAction = GestureAction.UNASSIGNED,
        isContinuous: Boolean = false,
        otherOptionKey: String? = null,
        artAction: GestureAction = GestureAction.UNASSIGNED,
        artOtherOptionKey: String? = null,
        titleAction: GestureAction = GestureAction.UNASSIGNED,
        titleOtherOptionKey: String? = null,
        profileSwitchTargets: List<String>? = null,
        profileParentId: String? = null
    ) {
        context.dataStore.edit { prefs ->
            val activeId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
            val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON]).map { profile ->
                if (profile.id == activeId) {
                    val updatedMap = profile.overrides.toMutableMap()
                    updatedMap[trigger.key] = action.name
                    updatedMap["${trigger.key}Continuous"] = isContinuous.toString()
                    if (otherOptionKey != null) {
                        updatedMap["${trigger.key}_other_target"] = otherOptionKey
                    } else {
                        updatedMap.remove("${trigger.key}_other_target")
                    }

                    updatedMap["${trigger.key}_art"] = artAction.name
                    if (artOtherOptionKey != null) {
                        updatedMap["${trigger.key}_art_other_target"] = artOtherOptionKey
                    } else {
                        updatedMap.remove("${trigger.key}_art_other_target")
                    }

                    updatedMap["${trigger.key}_title"] = titleAction.name
                    if (titleOtherOptionKey != null) {
                        updatedMap["${trigger.key}_title_other_target"] = titleOtherOptionKey
                    } else {
                        updatedMap.remove("${trigger.key}_title_other_target")
                    }

                    if (profileSwitchTargets != null) {
                        updatedMap["profileSwitchTargets_${trigger.key}"] = profileSwitchTargets.joinToString(",")
                    }
                    if (profileParentId != null) {
                        updatedMap["profileParent_${trigger.key}"] = profileParentId
                    }
                    profile.copy(overrides = updatedMap)
                } else profile
            }
            prefs[KEY_PROFILES_JSON] = Profile.listToJson(profiles)

            if (activeId == Profile.DEFAULT_ID) {
                prefs[stringPreferencesKey(trigger.key)] = action.name
                prefs[booleanPreferencesKey("${trigger.key}Continuous")] = isContinuous
                if (otherOptionKey != null) {
                    prefs[stringPreferencesKey("${trigger.key}_other_target")] = otherOptionKey
                } else {
                    prefs.remove(stringPreferencesKey("${trigger.key}_other_target"))
                }

                prefs[stringPreferencesKey("${trigger.key}_art")] = artAction.name
                if (artOtherOptionKey != null) {
                    prefs[stringPreferencesKey("${trigger.key}_art_other_target")] = artOtherOptionKey
                } else {
                    prefs.remove(stringPreferencesKey("${trigger.key}_art_other_target"))
                }

                prefs[stringPreferencesKey("${trigger.key}_title")] = titleAction.name
                if (titleOtherOptionKey != null) {
                    prefs[stringPreferencesKey("${trigger.key}_title_other_target")] = titleOtherOptionKey
                } else {
                    prefs.remove(stringPreferencesKey("${trigger.key}_title_other_target"))
                }

                if (profileSwitchTargets != null) {
                    prefs[stringPreferencesKey("profileSwitchTargets_${trigger.key}")] = profileSwitchTargets.joinToString(",")
                }
                if (profileParentId != null) {
                    prefs[stringPreferencesKey("profileParent_${trigger.key}")] = profileParentId
                }
            }
        }
    }

    fun getRadialOtherOptionFlow(triggerKey: String, slotIndex: Int): Flow<String?> {
        return context.dataStore.data.map { prefs ->
            prefs[stringPreferencesKey("radial_target_${triggerKey}_$slotIndex")]
        }
    }

    suspend fun updateRadialOtherOption(triggerKey: String, slotIndex: Int, targetKey: String?) {
        context.dataStore.edit { prefs ->
            if (targetKey != null) {
                prefs[stringPreferencesKey("radial_target_${triggerKey}_$slotIndex")] = targetKey
            } else {
                prefs.remove(stringPreferencesKey("radial_target_${triggerKey}_$slotIndex"))
            }
        }
    }

    fun getRadialMenuStyleFlow(triggerKey: String): Flow<RadialMenuStyle> {
        return context.dataStore.data.map { prefs ->
            val raw = prefs[stringPreferencesKey("radial_style_$triggerKey")]
            when (raw) {
                "FAN" -> RadialMenuStyle.FAN
                "LIST" -> RadialMenuStyle.LIST
                "RADIAL" -> RadialMenuStyle.RADIAL
                else -> RadialMenuStyle.FAN
            }
        }
    }

    fun getAllRadialMenuConfigsFlow(): Flow<Map<String, com.travelingtunes.app.core.model.RadialMenuConfig>> {
        return context.dataStore.data.map { prefs ->
            val activeProfileId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
            val rawStackStr = prefs[KEY_ACTIVE_PROFILE_STACK] ?: activeProfileId
            val stackIds = rawStackStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON])
            val activeStack = stackIds.mapNotNull { id -> profiles.find { it.id == id } }.ifEmpty {
                listOf(profiles.find { it.id == activeProfileId } ?: Profile.DEFAULT)
            }

            val result = mutableMapOf<String, com.travelingtunes.app.core.model.RadialMenuConfig>()
            for (trigger in com.travelingtunes.app.core.model.GestureTrigger.entries) {
                val triggerKey = trigger.key
                val rawStr = Profile.resolveEffectiveOverride("radial_actions_$triggerKey", activeStack, profiles)
                    ?: prefs[stringPreferencesKey("radial_actions_$triggerKey")]

                val actions = if (rawStr.isNullOrEmpty()) {
                    DEFAULT_RADIAL_ACTIONS
                } else {
                    rawStr.split(",").map { GestureAction.fromKey(it) }
                }

                val optionKeys = actions.indices.map { i ->
                    prefs[stringPreferencesKey("radial_target_${triggerKey}_$i")]
                }

                val rawStyle = prefs[stringPreferencesKey("radial_style_$triggerKey")]
                val style = when (rawStyle) {
                    "FAN" -> RadialMenuStyle.FAN
                    "LIST" -> RadialMenuStyle.LIST
                    "RADIAL" -> RadialMenuStyle.RADIAL
                    else -> RadialMenuStyle.FAN
                }

                result[triggerKey] = com.travelingtunes.app.core.model.RadialMenuConfig(actions, optionKeys, style)
            }
            result
        }
    }

    val albumCrossfeedMapFlow: Flow<Map<String, Float>> = context.dataStore.data.map { prefs ->
        val rawJson = prefs[KEY_ALBUM_CROSSFEED_MAP] ?: ""
        parseAlbumCrossfeedMap(rawJson)
    }

    suspend fun saveAlbumCrossfeedOverride(albumKey: String, amount: Float) {
        context.dataStore.edit { prefs ->
            val currentMap = parseAlbumCrossfeedMap(prefs[KEY_ALBUM_CROSSFEED_MAP] ?: "").toMutableMap()
            currentMap[albumKey] = amount
            prefs[KEY_ALBUM_CROSSFEED_MAP] = albumCrossfeedMapToJson(currentMap)
        }
    }

    suspend fun removeAlbumCrossfeedOverride(albumKey: String) {
        context.dataStore.edit { prefs ->
            val currentMap = parseAlbumCrossfeedMap(prefs[KEY_ALBUM_CROSSFEED_MAP] ?: "").toMutableMap()
            currentMap.remove(albumKey)
            prefs[KEY_ALBUM_CROSSFEED_MAP] = albumCrossfeedMapToJson(currentMap)
        }
    }

    suspend fun updateRadialMenuStyle(triggerKey: String, style: RadialMenuStyle) {
        context.dataStore.edit { prefs ->
            prefs[stringPreferencesKey("radial_style_$triggerKey")] = style.name
        }
    }

    suspend fun swapRadialOtherOptions(triggerKey: String, index1: Int, index2: Int) {
        context.dataStore.edit { prefs ->
            val key1 = stringPreferencesKey("radial_target_${triggerKey}_$index1")
            val key2 = stringPreferencesKey("radial_target_${triggerKey}_$index2")
            val val1 = prefs[key1]
            val val2 = prefs[key2]
            if (val2 != null) prefs[key1] = val2 else prefs.remove(key1)
            if (val1 != null) prefs[key2] = val1 else prefs.remove(key2)
        }
    }

    suspend fun toggleOtherOption(triggerKey: String, optionKey: String) {
        if (optionKey.startsWith("PROFILE_", ignoreCase = true)) {
            val targetId = optionKey.substringAfter("PROFILE_").lowercase()
            context.dataStore.edit { prefs ->
                val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON])
                if (profiles.any { it.id.equals(targetId, ignoreCase = true) }) {
                    val activeId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
                    val rawStackStr = prefs[KEY_ACTIVE_PROFILE_STACK] ?: activeId
                    val currentStackIds = rawStackStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    val matchedProfile = profiles.find { it.id.equals(targetId, ignoreCase = true) } ?: return@edit
                    val newStack = ProfileHierarchyHelper.computeUpdatedStack(matchedProfile.id, currentStackIds, profiles)
                    prefs[KEY_ACTIVE_PROFILE_STACK] = newStack.joinToString(",")
                    prefs[KEY_ACTIVE_PROFILE_ID] = newStack.firstOrNull() ?: Profile.DEFAULT_ID
                }
            }
            return
        }
        val option = ConfigOption.findByKey(optionKey) ?: return

        context.dataStore.edit { prefs ->
            val activeId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
            if (activeId != Profile.DEFAULT_ID) {
                val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON]).map { profile ->
                    if (profile.id == activeId) {
                        val updatedMap = profile.overrides.toMutableMap()
                        if (option.isBooleanToggle) {
                            val rawStackStr = prefs[KEY_ACTIVE_PROFILE_STACK] ?: activeId
                            val stackIds = rawStackStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                            val allProfs = Profile.listFromJson(prefs[KEY_PROFILES_JSON])
                            val activeStack = stackIds.mapNotNull { id -> allProfs.find { it.id == id } }.ifEmpty {
                                listOf(profile)
                            }
                            val shortKey = option.key.removePrefix("DISPLAY_").removePrefix("THEME_").removePrefix("LIBRARY_").removePrefix("AUTO_")
                            val ov = Profile.resolveEffectiveOverride(option.key, activeStack, allProfs)
                                ?: Profile.resolveEffectiveOverride(shortKey, activeStack, allProfs)
                            val currentVal = ov?.toBooleanStrictOrNull()
                                ?: profile.overrides[option.key]?.toBooleanStrictOrNull()
                                ?: profile.overrides[shortKey]?.toBooleanStrictOrNull()
                                ?: false
                            val nextVal = !currentVal
                            updatedMap[option.key] = nextVal.toString()
                            updatedMap[shortKey] = nextVal.toString()
                        } else if (option.targetValue != null) {
                            updatedMap[option.key] = option.targetValue
                            when {
                                option.key.startsWith("THEME_") -> {
                                    updatedMap["THEME_currentThemeName"] = option.targetValue
                                    updatedMap["currentThemeName"] = option.targetValue
                                }
                                option.key.startsWith("ALIGN_ARTIST_") -> {
                                    updatedMap["ALIGN_ARTIST"] = option.targetValue
                                    updatedMap["artistAlignment"] = option.targetValue
                                }
                                option.key.startsWith("ALIGN_SONG_") -> {
                                    updatedMap["ALIGN_SONG"] = option.targetValue
                                    updatedMap["songAlignment"] = option.targetValue
                                }
                                option.key.startsWith("ALIGN_ALBUM_") -> {
                                    updatedMap["ALIGN_ALBUM"] = option.targetValue
                                    updatedMap["albumAlignment"] = option.targetValue
                                }
                                option.key.startsWith("ART_SCALE_") -> {
                                    updatedMap["albumArtScale"] = option.targetValue
                                }
                                option.key.startsWith("ART_LAYOUT_") -> {
                                    updatedMap["DISPLAY_artDisplayLayout"] = option.targetValue
                                    updatedMap["artDisplayLayout"] = option.targetValue
                                }
                                option.key.startsWith("ART_ALIGN_PORT_") -> {
                                    updatedMap["artAlignmentPortrait"] = option.targetValue
                                }
                                option.key.startsWith("ART_ALIGN_LAND_") -> {
                                    updatedMap["artAlignmentLandscape"] = option.targetValue
                                }
                                option.key.startsWith("HUD_TYPE_") -> {
                                    updatedMap["hudType"] = option.targetValue
                                }
                                option.key.startsWith("SCRUB_HUD_TYPE_") -> {
                                    updatedMap["scrubHudType"] = option.targetValue
                                }
                            }
                        }
                        profile.copy(overrides = updatedMap)
                    } else profile
                }
                prefs[KEY_PROFILES_JSON] = Profile.listToJson(profiles)
                return@edit
            }

            if (option.isBooleanToggle) {
                when (option.key) {
                    "DISPLAY_showAlbumArt" -> prefs[KEY_SHOW_ALBUM_ART] = !(prefs[KEY_SHOW_ALBUM_ART] ?: true)
                    "DISPLAY_albumArtColors" -> prefs[KEY_ALBUM_ART_COLORS] = !(prefs[KEY_ALBUM_ART_COLORS] ?: true)
                    "DISPLAY_stretchArt" -> prefs[KEY_STRETCH_ART] = !(prefs[KEY_STRETCH_ART] ?: false)
                    "DISPLAY_stretchFadeEdge" -> prefs[KEY_STRETCH_FADE_EDGE] = !(prefs[KEY_STRETCH_FADE_EDGE] ?: false)
                    "DISPLAY_echoArtEnabled" -> prefs[KEY_ECHO_ART_ENABLED] = !(prefs[KEY_ECHO_ART_ENABLED] ?: false)
                    "DISPLAY_blurArtEnabled" -> prefs[KEY_BLUR_ART_ENABLED] = !(prefs[KEY_BLUR_ART_ENABLED] ?: false)
                    "DISPLAY_adaptiveDockedArt" -> prefs[KEY_ADAPTIVE_DOCKED_ART] = !(prefs[KEY_ADAPTIVE_DOCKED_ART] ?: false)
                    "DISPLAY_separateTouchZones" -> prefs[KEY_SEPARATE_TOUCH_ZONES] = !(prefs[KEY_SEPARATE_TOUCH_ZONES] ?: false)
                    "DISPLAY_edgeButtonRadialMenu" -> prefs[KEY_EDGE_BUTTON_RADIAL_MENU] = !(prefs[KEY_EDGE_BUTTON_RADIAL_MENU] ?: false)
                    "DISPLAY_longPressRadialMenus" -> prefs[KEY_LONG_PRESS_RADIAL_MENUS] = !(prefs[KEY_LONG_PRESS_RADIAL_MENUS] ?: true)
                    "DISPLAY_titleShrinkInPortrait" -> prefs[KEY_TITLE_SHRINK_PORTRAIT] = !(prefs[KEY_TITLE_SHRINK_PORTRAIT] ?: true)
                    "DISPLAY_titleShrinkLong" -> prefs[KEY_TITLE_SHRINK_LONG] = !(prefs[KEY_TITLE_SHRINK_LONG] ?: true)
                    "DISPLAY_titleScrollLong" -> prefs[KEY_TITLE_SCROLL_LONG] = !(prefs[KEY_TITLE_SCROLL_LONG] ?: false)
                    "DISPLAY_titleDropShadow" -> prefs[KEY_TITLE_DROP_SHADOW] = !(prefs[KEY_TITLE_DROP_SHADOW] ?: false)
                    "DISPLAY_titleVerticalAlignment" -> prefs[KEY_TITLE_VERTICAL_ALIGNMENT] = if ((prefs[KEY_TITLE_VERTICAL_ALIGNMENT] ?: "TITLE") == "EDGES") "TITLE" else "EDGES"
                    "DISPLAY_hudDropShadow" -> prefs[KEY_HUD_DROP_SHADOW] = !(prefs[KEY_HUD_DROP_SHADOW] ?: false)
                    "DISPLAY_titleSolidShadow" -> prefs[KEY_TITLE_SOLID_SHADOW] = !(prefs[KEY_TITLE_SOLID_SHADOW] ?: false)
                    "DISPLAY_titleStrokeText" -> prefs[KEY_TITLE_STROKE_TEXT] = !(prefs[KEY_TITLE_STROKE_TEXT] ?: false)
                    "DISPLAY_volumeAlwaysOn" -> prefs[KEY_VOLUME_ALWAYS_ON] = !(prefs[KEY_VOLUME_ALWAYS_ON] ?: true)
                    "DISPLAY_showStatusBar" -> prefs[KEY_SHOW_STATUS_BAR] = !(prefs[KEY_SHOW_STATUS_BAR] ?: false)
                    "DISPLAY_showActions" -> prefs[KEY_SHOW_ACTIONS] = !(prefs[KEY_SHOW_ACTIONS] ?: true)
                    "DISPLAY_keepScreenOn" -> prefs[KEY_KEEP_SCREEN_ON] = !(prefs[KEY_KEEP_SCREEN_ON] ?: true)
                    "DISPLAY_immersiveMode" -> prefs[KEY_IMMERSIVE_MODE] = !(prefs[KEY_IMMERSIVE_MODE] ?: true)
                    "DISPLAY_artistBold" -> prefs[KEY_ARTIST_BOLD] = !(prefs[KEY_ARTIST_BOLD] ?: true)
                    "DISPLAY_artistItalic" -> prefs[KEY_ARTIST_ITALIC] = !(prefs[KEY_ARTIST_ITALIC] ?: false)
                    "DISPLAY_artistUnderline" -> prefs[KEY_ARTIST_UNDERLINE] = !(prefs[KEY_ARTIST_UNDERLINE] ?: false)
                    "DISPLAY_songBold" -> prefs[KEY_SONG_BOLD] = !(prefs[KEY_SONG_BOLD] ?: true)
                    "DISPLAY_songItalic" -> prefs[KEY_SONG_ITALIC] = !(prefs[KEY_SONG_ITALIC] ?: false)
                    "DISPLAY_songUnderline" -> prefs[KEY_SONG_UNDERLINE] = !(prefs[KEY_SONG_UNDERLINE] ?: false)
                    "DISPLAY_albumBold" -> prefs[KEY_ALBUM_BOLD] = !(prefs[KEY_ALBUM_BOLD] ?: false)
                    "DISPLAY_albumItalic" -> prefs[KEY_ALBUM_ITALIC] = !(prefs[KEY_ALBUM_ITALIC] ?: false)
                    "DISPLAY_albumUnderline" -> prefs[KEY_ALBUM_UNDERLINE] = !(prefs[KEY_ALBUM_UNDERLINE] ?: false)
                    "THEME_dimAtNight" -> prefs[KEY_DIM_AT_NIGHT] = !(prefs[KEY_DIM_AT_NIGHT] ?: true)
                    "THEME_invertAtNight" -> prefs[KEY_INVERT_AT_NIGHT] = !(prefs[KEY_INVERT_AT_NIGHT] ?: false)
                    "THEME_isRounded" -> prefs[KEY_THEME_ROUNDED] = !(prefs[KEY_THEME_ROUNDED] ?: false)
                    "THEME_isGlass" -> prefs[KEY_THEME_GLASS] = !(prefs[KEY_THEME_GLASS] ?: false)
                    "LIBRARY_autoRescan" -> prefs[KEY_AUTO_RESCAN] = !(prefs[KEY_AUTO_RESCAN] ?: false)
                    "LIBRARY_gpsVolume" -> prefs[KEY_GPS_VOLUME] = !(prefs[KEY_GPS_VOLUME] ?: false)
                    "LIBRARY_pickerAlphabetBarOnLeft" -> prefs[KEY_PICKER_ALPHABET_BAR_ON_LEFT] = !(prefs[KEY_PICKER_ALPHABET_BAR_ON_LEFT] ?: false)
                    "AUTO_drivingMode" -> {
                        val activeId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
                        val rawStackStr = prefs[KEY_ACTIVE_PROFILE_STACK] ?: activeId
                        val stackIds = rawStackStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON])
                        val activeStack = stackIds.mapNotNull { id -> profiles.find { it.id == id } }.ifEmpty {
                            listOf(profiles.find { it.id == activeId } ?: Profile.DEFAULT)
                        }
                        val ov = Profile.resolveEffectiveOverride("AUTO_drivingMode", activeStack, profiles)
                            ?: Profile.resolveEffectiveOverride("drivingModeEnabled", activeStack, profiles)
                        val currentEffective = ov?.toBooleanStrictOrNull() ?: (prefs[KEY_DRIVING_MODE_ENABLED] ?: false)
                        val next = !currentEffective
                        prefs[KEY_DRIVING_MODE_ENABLED] = next
                        if (!next) {
                            prefs[KEY_AUTO_SPEED_VOLUME_ENABLED] = false
                            prefs[KEY_AUTO_AMBIENT_NOISE_ENABLED] = false
                        }
                    }
                    "AUTO_autoEnableDrivingMode" -> prefs[KEY_AUTO_ENABLE_DRIVING_MODE] = !(prefs[KEY_AUTO_ENABLE_DRIVING_MODE] ?: false)
                    "AUTO_speedVolume" -> {
                        val current = prefs[KEY_AUTO_SPEED_VOLUME_ENABLED] ?: false
                        val next = !current
                        prefs[KEY_AUTO_SPEED_VOLUME_ENABLED] = next
                        if (next) {
                            prefs[KEY_DRIVING_MODE_ENABLED] = true
                        }
                    }
                    "AUTO_ambientNoise" -> {
                        val current = prefs[KEY_AUTO_AMBIENT_NOISE_ENABLED] ?: false
                        val next = !current
                        prefs[KEY_AUTO_AMBIENT_NOISE_ENABLED] = next
                        if (next) {
                            prefs[KEY_DRIVING_MODE_ENABLED] = true
                        }
                    }
                }
            } else {
                val priorKey = stringPreferencesKey("${triggerKey}_prior_value")
                val priorArtColorsKey = booleanPreferencesKey("${triggerKey}_prior_art_colors")
                val targetVal = option.targetValue ?: return@edit

                fun isSameThemeName(a: String?, b: String?): Boolean {
                    if ((a == null) || (b == null)) return false
                    if (a.equals(b, ignoreCase = true)) return true
                    val isAMatch = a.equals("Match Album Art", ignoreCase = true) || a.equals("Auto By Art", ignoreCase = true)
                    val isBMatch = b.equals("Match Album Art", ignoreCase = true) || b.equals("Auto By Art", ignoreCase = true)
                    return isAMatch && isBMatch
                }

                when {
                    option.key.startsWith("THEME_") -> {
                        val currentVal = prefs[KEY_CURRENT_THEME] ?: ColorTheme.MATCH_ALBUM_ART.name
                        val currentArtColors = prefs[KEY_ALBUM_ART_COLORS] ?: true
                        val isCurrentTargetMatch = isSameThemeName(currentVal, targetVal)
                        if (isCurrentTargetMatch) {
                            var priorVal = prefs[priorKey]
                            if ((priorVal == null) || isSameThemeName(priorVal, targetVal)) {
                                val globalPrior = prefs[KEY_PRIOR_THEME]
                                priorVal = if ((globalPrior != null) && !isSameThemeName(globalPrior, targetVal)) {
                                    globalPrior
                                } else {
                                    if (targetVal.equals("Match Album Art", ignoreCase = true) || targetVal.equals("Auto By Art", ignoreCase = true)) {
                                        ColorTheme.WHITE_ON_GREY.name
                                    } else {
                                        ColorTheme.MATCH_ALBUM_ART.name
                                    }
                                }
                            }
                            val priorArtColors = prefs[priorArtColorsKey] ?: (priorVal.equals("Match Album Art", true) || priorVal.equals("Auto By Art", true))
                            prefs[KEY_CURRENT_THEME] = priorVal
                            prefs[KEY_ALBUM_ART_COLORS] = priorArtColors
                            prefs[priorKey] = currentVal
                            prefs[priorArtColorsKey] = currentArtColors
                            prefs[KEY_PRIOR_THEME] = currentVal
                        } else {
                            prefs[priorKey] = currentVal
                            prefs[priorArtColorsKey] = currentArtColors
                            prefs[KEY_PRIOR_THEME] = currentVal
                            prefs[KEY_CURRENT_THEME] = targetVal
                            prefs[KEY_ALBUM_ART_COLORS] = (targetVal.equals("Match Album Art", true) || targetVal.equals("Auto By Art", true))
                            if (targetVal.equals("Mondrian", ignoreCase = true)) {
                                prefs[KEY_ART_DISPLAY_LAYOUT] = ArtLayoutOption.OVERLAY.ordinal
                            }
                        }
                    }
                    option.key.startsWith("ALIGN_ARTIST_") -> {
                        val currentVal = prefs[KEY_ARTIST_ALIGNMENT] ?: TextAlignmentOption.LEFT.name
                        if (currentVal.equals(targetVal, ignoreCase = true)) {
                            var priorVal = prefs[priorKey]
                            if ((priorVal == null) || priorVal.equals(targetVal, ignoreCase = true)) {
                                priorVal = if (targetVal.equals("LEFT", true)) "CENTER" else "LEFT"
                            }
                            prefs[KEY_ARTIST_ALIGNMENT] = priorVal
                            prefs[priorKey] = currentVal
                        } else {
                            prefs[priorKey] = currentVal
                            prefs[KEY_ARTIST_ALIGNMENT] = targetVal
                        }
                    }
                    option.key.startsWith("ALIGN_SONG_") -> {
                        val currentVal = prefs[KEY_SONG_ALIGNMENT] ?: TextAlignmentOption.CENTER.name
                        if (currentVal.equals(targetVal, ignoreCase = true)) {
                            var priorVal = prefs[priorKey]
                            if (priorVal == null || priorVal.equals(targetVal, ignoreCase = true)) {
                                priorVal = if (targetVal.equals("CENTER", true)) "LEFT" else "CENTER"
                            }
                            prefs[KEY_SONG_ALIGNMENT] = priorVal
                            prefs[priorKey] = currentVal
                        } else {
                            prefs[priorKey] = currentVal
                            prefs[KEY_SONG_ALIGNMENT] = targetVal
                        }
                    }
                    option.key.startsWith("ALIGN_ALBUM_") -> {
                        val currentVal = prefs[KEY_ALBUM_ALIGNMENT] ?: TextAlignmentOption.RIGHT.name
                        if (currentVal.equals(targetVal, ignoreCase = true)) {
                            var priorVal = prefs[priorKey]
                            if (priorVal == null || priorVal.equals(targetVal, ignoreCase = true)) {
                                priorVal = if (targetVal.equals("RIGHT", true)) "LEFT" else "RIGHT"
                            }
                            prefs[KEY_ALBUM_ALIGNMENT] = priorVal
                            prefs[priorKey] = currentVal
                        } else {
                            prefs[priorKey] = currentVal
                            prefs[KEY_ALBUM_ALIGNMENT] = targetVal
                        }
                    }
                    option.key.startsWith("ART_SCALE_") -> {
                        val currentOrdinal = prefs[KEY_ALBUM_ART_SCALE] ?: 0
                        val currentName = ArtScaleOption.entries.getOrNull(currentOrdinal)?.name ?: ArtScaleOption.FILL_SCREEN.name
                        if (currentName.equals(targetVal, ignoreCase = true)) {
                            var priorVal = prefs[priorKey]
                            if (priorVal == null || priorVal.equals(targetVal, ignoreCase = true)) {
                                priorVal = if (targetVal.equals("FILL_SCREEN", true)) ArtScaleOption.ASPECT_FIT.name else ArtScaleOption.FILL_SCREEN.name
                            }
                            val newOrdinal = ArtScaleOption.entries.find { it.name.equals(priorVal, true) }?.ordinal ?: 0
                            prefs[KEY_ALBUM_ART_SCALE] = newOrdinal
                            prefs[priorKey] = currentName
                        } else {
                            prefs[priorKey] = currentName
                            val newOrdinal = ArtScaleOption.entries.find { it.name.equals(targetVal, true) }?.ordinal ?: 0
                            prefs[KEY_ALBUM_ART_SCALE] = newOrdinal
                        }
                    }
                    option.key.startsWith("ART_LAYOUT_") -> {
                        val currentOrdinal = prefs[KEY_ART_DISPLAY_LAYOUT] ?: 0
                        val currentName = ArtLayoutOption.entries.getOrNull(currentOrdinal)?.name ?: ArtLayoutOption.OVERLAY.name
                        val targetOrdinal = if (currentName.equals(targetVal, ignoreCase = true)) {
                            var priorVal = prefs[priorKey]
                            if (priorVal == null || priorVal.equals(targetVal, ignoreCase = true)) {
                                priorVal = if (targetVal.equals("OVERLAY", true)) ArtLayoutOption.DOCKED.name else ArtLayoutOption.OVERLAY.name
                            }
                            prefs[priorKey] = currentName
                            ArtLayoutOption.entries.find { it.name.equals(priorVal, true) }?.ordinal ?: 0
                        } else {
                            prefs[priorKey] = currentName
                            ArtLayoutOption.entries.find { it.name.equals(targetVal, true) }?.ordinal ?: 0
                        }
                        prefs[KEY_ART_DISPLAY_LAYOUT] = targetOrdinal
                    }
                    option.key.startsWith("ART_ALIGN_PORT_") -> {
                        val currentVal = prefs[KEY_ART_ALIGNMENT_PORTRAIT] ?: ArtAlignmentPortrait.MIDDLE.name
                        if (currentVal.equals(targetVal, ignoreCase = true)) {
                            var priorVal = prefs[priorKey]
                            if (priorVal == null || priorVal.equals(targetVal, ignoreCase = true)) {
                                priorVal = if (targetVal.equals("MIDDLE", true)) ArtAlignmentPortrait.TOP.name else ArtAlignmentPortrait.MIDDLE.name
                            }
                            prefs[KEY_ART_ALIGNMENT_PORTRAIT] = priorVal
                            prefs[priorKey] = currentVal
                        } else {
                            prefs[priorKey] = currentVal
                            prefs[KEY_ART_ALIGNMENT_PORTRAIT] = targetVal
                        }
                    }
                    option.key.startsWith("ART_ALIGN_LAND_") -> {
                        val currentVal = prefs[KEY_ART_ALIGNMENT_LANDSCAPE] ?: ArtAlignmentLandscape.CENTER.name
                        if (currentVal.equals(targetVal, ignoreCase = true)) {
                            var priorVal = prefs[priorKey]
                            if (priorVal == null || priorVal.equals(targetVal, ignoreCase = true)) {
                                priorVal = if (targetVal.equals("CENTER", true)) ArtAlignmentLandscape.LEFT.name else ArtAlignmentLandscape.CENTER.name
                            }
                            prefs[KEY_ART_ALIGNMENT_LANDSCAPE] = priorVal
                            prefs[priorKey] = currentVal
                        } else {
                            prefs[priorKey] = currentVal
                            prefs[KEY_ART_ALIGNMENT_LANDSCAPE] = targetVal
                        }
                    }
                    option.key.startsWith("HUD_TYPE_") -> {
                        val currentValInt = prefs[KEY_HUD_TYPE] ?: 1
                        val currentOption = HudTypeOption.entries.find { it.value == currentValInt } ?: HudTypeOption.BAR_VOLUME
                        if (currentOption.name.equals(targetVal, ignoreCase = true)) {
                            var priorVal = prefs[priorKey]
                            if (priorVal == null || priorVal.equals(targetVal, ignoreCase = true)) {
                                priorVal = if (targetVal.equals("BAR_VOLUME", true)) HudTypeOption.NONE.name else HudTypeOption.BAR_VOLUME.name
                            }
                            val targetHud = HudTypeOption.entries.find { it.name.equals(priorVal, true) } ?: HudTypeOption.BAR_VOLUME
                            prefs[KEY_HUD_TYPE] = targetHud.value
                            prefs[priorKey] = currentOption.name
                        } else {
                            prefs[priorKey] = currentOption.name
                            val targetHud = HudTypeOption.entries.find { it.name.equals(targetVal, true) } ?: HudTypeOption.BAR_VOLUME
                            prefs[KEY_HUD_TYPE] = targetHud.value
                        }
                    }
                    option.key.startsWith("SCRUB_HUD_TYPE_") -> {
                        val currentValInt = prefs[KEY_SCRUB_HUD_TYPE] ?: 2
                        val currentOption = ScrubHudTypeOption.entries.find { it.value == currentValInt } ?: ScrubHudTypeOption.EDGE_HUD
                        if (currentOption.name.equals(targetVal, ignoreCase = true)) {
                            var priorVal = prefs[priorKey]
                            if (priorVal == null || priorVal.equals(targetVal, ignoreCase = true)) {
                                priorVal = if (targetVal.equals("EDGE_HUD", true)) ScrubHudTypeOption.NONE.name else ScrubHudTypeOption.EDGE_HUD.name
                            }
                            val targetHud = ScrubHudTypeOption.entries.find { it.name.equals(priorVal, true) } ?: ScrubHudTypeOption.EDGE_HUD
                            prefs[KEY_SCRUB_HUD_TYPE] = targetHud.value
                            prefs[priorKey] = currentOption.name
                        } else {
                            prefs[priorKey] = currentOption.name
                            val targetHud = ScrubHudTypeOption.entries.find { it.name.equals(targetVal, true) } ?: ScrubHudTypeOption.EDGE_HUD
                            prefs[KEY_SCRUB_HUD_TYPE] = targetHud.value
                        }
                    }
                }
            }
        }
    }

    suspend fun updateDisplaySettings(update: DisplaySettings) {
        context.dataStore.edit { prefs ->
            val activeId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
            val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON]).map { profile ->
                if (profile.id == activeId) {
                        val updatedMap = profile.overrides.toMutableMap()
                        updatedMap["DISPLAY_showAlbumArt"] = update.showAlbumArt.toString()
                        updatedMap["DISPLAY_albumArtColors"] = update.albumArtColors.toString()
                        updatedMap["DISPLAY_echoArtEnabled"] = update.echoArtEnabled.toString()
                        updatedMap["DISPLAY_stretchArt"] = update.stretchArt.toString()
                        updatedMap["DISPLAY_blurArtEnabled"] = update.blurArtEnabled.toString()
                        updatedMap["DISPLAY_blurArtRadius"] = update.blurArtRadius.toString()
                        updatedMap["DISPLAY_echoArtCount"] = update.echoArtCount.toString()
                        updatedMap["DISPLAY_echoFadeSpread"] = update.echoFadeSpread.toString()
                        updatedMap["DISPLAY_echoBaseAlpha"] = update.echoBaseAlpha.toString()
                        updatedMap["DISPLAY_stretchBlendPoint"] = update.stretchBlendPoint.toString()
                        updatedMap["DISPLAY_stretchBlendDistance"] = update.stretchBlendDistance.toString()
                        updatedMap["DISPLAY_stretchSampleWidth"] = update.stretchSampleWidth.toString()
                        updatedMap["DISPLAY_stretchFadeEdge"] = update.stretchFadeEdge.toString()
                        updatedMap["DISPLAY_blendPretreatment"] = update.blendPretreatment.toString()
                        updatedMap["DISPLAY_artDisplayLayout"] = update.artDisplayLayout.name
                        updatedMap["DISPLAY_adaptiveDockedArt"] = update.adaptiveDockedArt.toString()
                        updatedMap["DISPLAY_separateTouchZones"] = update.separateTouchZones.toString()
                        updatedMap["DISPLAY_hudLineThickness"] = update.hudLineThickness.toString()
                        updatedMap["DISPLAY_volumeAlwaysOn"] = update.volumeAlwaysOn.toString()
                        updatedMap["DISPLAY_showStatusBar"] = update.showStatusBar.toString()
                        updatedMap["DISPLAY_showActions"] = update.showActions.toString()
                        updatedMap["DISPLAY_keepScreenOn"] = update.keepScreenOn.toString()
                        updatedMap["DISPLAY_immersiveMode"] = update.immersiveMode.toString()
                        updatedMap["DISPLAY_artistFontSize"] = update.artistFontSize.toString()
                        updatedMap["DISPLAY_songFontSize"] = update.songFontSize.toString()
                        updatedMap["DISPLAY_albumFontSize"] = update.albumFontSize.toString()
                        updatedMap["DISPLAY_artistFontKey"] = update.artistFontKey
                        updatedMap["DISPLAY_songFontKey"] = update.songFontKey
                        updatedMap["DISPLAY_albumFontKey"] = update.albumFontKey
                        updatedMap["DISPLAY_artistBold"] = update.artistBold.toString()
                        updatedMap["DISPLAY_artistItalic"] = update.artistItalic.toString()
                        updatedMap["DISPLAY_artistUnderline"] = update.artistUnderline.toString()
                        updatedMap["DISPLAY_songBold"] = update.songBold.toString()
                        updatedMap["DISPLAY_songItalic"] = update.songItalic.toString()
                        updatedMap["DISPLAY_songUnderline"] = update.songUnderline.toString()
                        updatedMap["DISPLAY_albumBold"] = update.albumBold.toString()
                        updatedMap["DISPLAY_albumItalic"] = update.albumItalic.toString()
                        updatedMap["DISPLAY_albumUnderline"] = update.albumUnderline.toString()
                        updatedMap["DISPLAY_titleShrinkInPortrait"] = update.titleShrinkInPortrait.toString()
                        updatedMap["DISPLAY_titleShrinkLong"] = update.titleShrinkLong.toString()
                        updatedMap["DISPLAY_titleScrollLong"] = update.titleScrollLong.toString()
                        updatedMap["DISPLAY_titleVerticalAlignment"] = update.titleVerticalAlignment.name
                        updatedMap["DISPLAY_edgeButtonRadialMenu"] = update.edgeButtonRadialMenu.toString()
                        updatedMap["DISPLAY_longPressRadialMenus"] = update.longPressRadialMenus.toString()
                        updatedMap["AUTO_speedVolume"] = update.autoSpeedVolumeEnabled.toString()
                        updatedMap["AUTO_ambientNoise"] = update.autoAmbientNoiseEnabled.toString()
                        updatedMap["AUTO_drivingMode"] = update.drivingModeEnabled.toString()
                        updatedMap["LIBRARY_pickerAlphabetBarOnLeft"] = update.pickerAlphabetBarOnLeft.toString()
                        updatedMap["AUTO_autoSafeZoneRatio"] = update.autoSafeZoneRatio.toString()
                        updatedMap["AUTO_autoMapsSafeZoneRatio"] = update.autoMapsSafeZoneRatio.toString()
                        updatedMap["AUTO_autoAdaptiveScaling"] = update.autoAdaptiveScaling.toString()
                        updatedMap["AUTO_autoArtPaddingMode"] = update.autoArtPaddingMode
                        updatedMap["ART_artCacheMode"] = update.artCacheMode.name
                        updatedMap["ART_autoPurgeArtworkCache"] = update.autoPurgeArtworkCache.toString()
                        updatedMap["ART_artCacheQuotaMb"] = update.artCacheQuotaMb.toString()

                        val legacyDuplicates = listOf(
                            "showAlbumArt", "albumArtColors", "echoArtEnabled", "stretchArt", "blurArtEnabled",
                            "blurArtRadius", "echoArtCount", "echoFadeSpread", "echoBaseAlpha", "stretchBlendPoint",
                            "stretchBlendDistance", "stretchSampleWidth", "stretchFadeEdge", "blendPretreatment",
                            "artDisplayLayout", "adaptiveDockedArt", "separateTouchZones", "hudLineThickness",
                            "volumeAlwaysOn", "showStatusBar", "showActions", "keepScreenOn", "immersiveMode",
                            "artistFontSize", "songFontSize", "albumFontSize", "artistFontKey", "songFontKey",
                            "albumFontKey", "artistBold", "artistItalic", "artistUnderline", "songBold",
                            "songItalic", "songUnderline", "albumBold", "albumItalic", "albumUnderline",
                            "titleShrinkInPortrait", "titleShrinkLong", "titleScrollLong", "autoSpeedVolumeEnabled",
                            "autoAmbientNoiseEnabled", "drivingModeEnabled", "pickerAlphabetBarOnLeft",
                            "autoSafeZoneRatio", "autoMapsSafeZoneRatio", "autoAdaptiveScaling", "autoArtPaddingMode"
                        )
                        for (legKey in legacyDuplicates) {
                            updatedMap.remove(legKey)
                        }
                        profile.copy(overrides = updatedMap)
                    } else profile
                }
                prefs[KEY_PROFILES_JSON] = Profile.listToJson(profiles)

            if (activeId == Profile.DEFAULT_ID) {
                prefs[KEY_ARTIST_FONT_SIZE] = update.artistFontSize
                prefs[KEY_SONG_FONT_SIZE] = update.songFontSize
                prefs[KEY_ALBUM_FONT_SIZE] = update.albumFontSize
                prefs[KEY_ARTIST_ALIGNMENT] = update.artistAlignment.name
                prefs[KEY_SONG_ALIGNMENT] = update.songAlignment.name
                prefs[KEY_ALBUM_ALIGNMENT] = update.albumAlignment.name
                prefs[KEY_MINIMUM_FONT_SIZE] = update.minimumFontSize
                prefs[KEY_TITLE_SHRINK_PORTRAIT] = update.titleShrinkInPortrait
                prefs[KEY_TITLE_SHRINK_LONG] = update.titleShrinkLong
                prefs[KEY_TITLE_SCROLL_LONG] = update.titleScrollLong
                prefs[KEY_TITLE_DROP_SHADOW] = update.titleDropShadow
                prefs[KEY_TITLE_SHADOW_BLUR] = update.titleShadowBlur.coerceIn(0.0f, 20.0f)
                prefs[KEY_TITLE_SHADOW_ALPHA] = update.titleShadowAlpha.coerceIn(0.0f, 1.0f)
                prefs[KEY_TITLE_SHADOW_COLOR] = update.titleShadowColor
                prefs[KEY_TITLE_SOLID_SHADOW] = update.titleSolidShadow
                prefs[KEY_TITLE_SOLID_SHADOW_BLUR] = update.titleSolidShadowBlur.coerceIn(0.0f, 30.0f)
                prefs[KEY_TITLE_SOLID_SHADOW_ALPHA] = update.titleSolidShadowAlpha.coerceIn(0.0f, 1.0f)
                prefs[KEY_TITLE_SOLID_SHADOW_COLOR] = update.titleSolidShadowColor
                prefs[KEY_TITLE_SOLID_SHADOW_SIZE] = update.titleSolidShadowSize.coerceIn(2.0f, 30.0f)
                prefs[KEY_TITLE_STROKE_TEXT] = update.titleStrokeText
                prefs[KEY_TITLE_STROKE_THICKNESS] = update.titleStrokeThickness.coerceIn(1.0f, 10.0f)
                prefs[KEY_TITLE_STROKE_COLOR] = update.titleStrokeColor
                prefs[KEY_TITLE_STROKE_PLACEMENT] = update.titleStrokePlacement
                prefs[KEY_TITLE_STROKE_CORNER] = update.titleStrokeCorner
                prefs[KEY_TITLE_VERTICAL_ALIGNMENT] = update.titleVerticalAlignment.name
                prefs[KEY_EDGE_BUTTON_RADIAL_MENU] = update.edgeButtonRadialMenu
                prefs[KEY_LONG_PRESS_RADIAL_MENUS] = update.longPressRadialMenus
                prefs[KEY_TITLE_ADVANCED_EXPANDED] = update.titleAdvancedExpanded
                prefs[KEY_SHOW_ALBUM_ART] = update.showAlbumArt
                prefs[KEY_ALBUM_ART_COLORS] = update.albumArtColors
                prefs[KEY_ALBUM_ART_SCALE] = update.albumArtScale.ordinal
                prefs[KEY_ART_ALIGNMENT_PORTRAIT] = update.artAlignmentPortrait.name
                prefs[KEY_ART_ALIGNMENT_LANDSCAPE] = update.artAlignmentLandscape.name
                prefs[KEY_ALBUM_ART_FADE] = update.albumArtFade
                prefs[KEY_ALBUM_ART_SATURATION] = update.albumArtSaturation.coerceIn(0.0f, 1.0f)
                prefs[KEY_ART_DISPLAY_LAYOUT] = update.artDisplayLayout.ordinal
                prefs[KEY_STRETCH_ART] = update.stretchArt
                prefs[KEY_ECHO_ART_ENABLED] = update.echoArtEnabled
                prefs[KEY_BLUR_ART_ENABLED] = update.blurArtEnabled
                prefs[KEY_BLUR_ART_RADIUS] = update.blurArtRadius.coerceIn(4.0f, 60.0f)
                prefs[KEY_ECHO_ART_COUNT] = update.echoArtCount.coerceIn(1, 5)
                prefs[KEY_ECHO_FADE_SPREAD] = update.echoFadeSpread.coerceIn(0.10f, 1.0f)
                prefs[KEY_ECHO_BASE_ALPHA] = update.echoBaseAlpha.coerceIn(0.10f, 1.0f)
                prefs[KEY_STRETCH_BLEND_POINT] = update.stretchBlendPoint.coerceIn(0.10f, 1.0f)
                prefs[KEY_STRETCH_BLEND_DISTANCE] = update.stretchBlendDistance.coerceIn(0.0f, 0.50f)
                prefs[KEY_STRETCH_BLEND_SPAN] = update.stretchBlendPoint.coerceIn(0.10f, 1.0f)
                prefs[KEY_STRETCH_SAMPLE_WIDTH] = update.stretchSampleWidth.coerceIn(1, 10)
                prefs[KEY_STRETCH_FADE_EDGE] = update.stretchFadeEdge
                prefs[KEY_BLEND_PRETREATMENT] = update.blendPretreatment
                prefs[KEY_MATCH_ART_COLOR_PRIORITY] = update.matchArtColorPriority.ordinal
                prefs[KEY_ADAPTIVE_DOCKED_ART] = update.adaptiveDockedArt
                prefs[KEY_SEPARATE_TOUCH_ZONES] = update.separateTouchZones
                prefs[KEY_HUD_TYPE] = update.hudType.value
                prefs[KEY_SCRUB_HUD_TYPE] = update.scrubHudType.value
                prefs[KEY_VOLUME_ALWAYS_ON] = update.volumeAlwaysOn
                prefs[KEY_SHOW_STATUS_BAR] = update.showStatusBar
                prefs[KEY_SHOW_ACTIONS] = update.showActions
                prefs[KEY_HUD_LINE_THICKNESS] = update.hudLineThickness
                prefs[KEY_HUD_DROP_SHADOW] = update.hudDropShadow
                prefs[KEY_HUD_SHADOW_BLUR] = update.hudShadowBlur.coerceIn(0.0f, 24.0f)
                prefs[KEY_HUD_SHADOW_ALPHA] = update.hudShadowAlpha.coerceIn(0.0f, 1.0f)
                prefs[KEY_HUD_SHADOW_COLOR] = update.hudShadowColor
                prefs[KEY_ARTIST_FONT_KEY] = update.artistFontKey
                prefs[KEY_SONG_FONT_KEY] = update.songFontKey
                prefs[KEY_ALBUM_FONT_KEY] = update.albumFontKey
                prefs[KEY_ARTIST_BOLD] = update.artistBold
                prefs[KEY_ARTIST_ITALIC] = update.artistItalic
                prefs[KEY_ARTIST_UNDERLINE] = update.artistUnderline
                prefs[KEY_SONG_BOLD] = update.songBold
                prefs[KEY_SONG_ITALIC] = update.songItalic
                prefs[KEY_SONG_UNDERLINE] = update.songUnderline
                prefs[KEY_ALBUM_BOLD] = update.albumBold
                prefs[KEY_ALBUM_ITALIC] = update.albumItalic
                prefs[KEY_ALBUM_UNDERLINE] = update.albumUnderline
                prefs[KEY_KEEP_SCREEN_ON] = update.keepScreenOn
                prefs[KEY_IMMERSIVE_MODE] = update.immersiveMode
                prefs[KEY_NUM_EDGE_REGIONS] = update.numEdgeRegions
                prefs[KEY_NUM_ART_EDGE_REGIONS] = update.numArtEdgeRegions
                prefs[KEY_MULTI_TOUCH_WINDOW_MS] = update.multiTouchWindowMs
                prefs[KEY_TOUCH_SLOP_DP] = update.touchSlopDp
                prefs[KEY_LONG_PRESS_THRESHOLD_MS] = update.longPressThresholdMs
                prefs[KEY_DOUBLE_TAP_TIMEOUT_MS] = update.doubleTapTimeoutMs
                prefs[KEY_BOTTOM_BUTTON_SPACE_DP] = update.bottomButtonSpaceDp
                prefs[KEY_TITLE_ORDER] = update.titleOrder.joinToString(",") { it.name }
                prefs[KEY_AUTO_CATEGORY_ORDER] = update.autoCategoryOrder.joinToString(",") { it.name }
                prefs[KEY_AUTO_SHOW_ALBUM_ART] = update.autoShowAlbumArt
                prefs[KEY_AUTO_ALBUM_STYLE_GRID] = update.autoAlbumStyleGrid
                prefs[KEY_AUTO_ARTIST_STYLE_GRID] = update.autoArtistStyleGrid
                prefs[KEY_AUTO_AUTOPLAY_ON_CONNECT] = update.autoAutoplayOnConnect
                prefs[KEY_AUTO_VOICE_SEARCH] = update.autoVoiceSearch
                prefs[KEY_AUTO_SPEED_VOLUME_ENABLED] = update.autoSpeedVolumeEnabled
                prefs[KEY_AUTO_AMBIENT_NOISE_ENABLED] = update.autoAmbientNoiseEnabled
                prefs[KEY_AUTO_DEFAULT_VOLUME] = update.autoDefaultVolume
                prefs[KEY_AUTO_MIN_SPEED_THRESHOLD] = update.autoMinSpeedThreshold
                prefs[KEY_AUTO_SPEED_VOLUME_RATIO] = update.autoSpeedVolumeRatio
                prefs[KEY_AUTO_SPEED_UNIT] = update.autoSpeedUnit
                prefs[KEY_DRIVING_MODE_ENABLED] = update.drivingModeEnabled
                prefs[KEY_AUTO_ENABLE_DRIVING_MODE] = update.autoEnableDrivingMode
                prefs[KEY_PICKER_ALPHABET_BAR_ON_LEFT] = update.pickerAlphabetBarOnLeft
                prefs[KEY_MINI_PLAYER_ACTION_BUTTON_ORDER] = update.miniPlayerActionButtonOrder.joinToString(",") { it.name }
                prefs[KEY_AUTO_ACTION_BUTTON_ORDER] = update.autoActionButtonOrder.joinToString(",") { it.name }
                prefs[KEY_AUTO_SAFE_ZONE_RATIO] = update.autoSafeZoneRatio
                prefs[KEY_AUTO_MAPS_SAFE_ZONE_RATIO] = update.autoMapsSafeZoneRatio
                prefs[KEY_AUTO_ART_PADDING_MODE] = update.autoArtPaddingMode
                prefs[KEY_AUTO_ADAPTIVE_SCALING] = update.autoAdaptiveScaling
                prefs[KEY_AUTO_PANEL_FALLBACK_MODE] = update.autoPanelFallbackMode.name
                update.learnedMapsViewFingerprint?.toJson()?.let { prefs[KEY_LEARNED_MAPS_VIEW_FINGERPRINT] = it } ?: prefs.remove(KEY_LEARNED_MAPS_VIEW_FINGERPRINT)
                update.learnedStandardViewFingerprint?.toJson()?.let { prefs[KEY_LEARNED_STANDARD_VIEW_FINGERPRINT] = it } ?: prefs.remove(KEY_LEARNED_STANDARD_VIEW_FINGERPRINT)
                prefs[KEY_ART_CACHE_MODE] = update.artCacheMode.name
                prefs[KEY_AUTO_PURGE_ARTWORK_CACHE] = update.autoPurgeArtworkCache
                prefs[KEY_ART_CACHE_QUOTA_MB] = update.artCacheQuotaMb
            }
        }
    }

    suspend fun updateGestureTiming(
        multiTouchWindowMs: Int? = null,
        touchSlopDp: Float? = null,
        longPressThresholdMs: Long? = null,
        doubleTapTimeoutMs: Long? = null,
        bottomButtonSpaceDp: Float? = null
    ) {
        context.dataStore.edit { prefs ->
            multiTouchWindowMs?.let { prefs[KEY_MULTI_TOUCH_WINDOW_MS] = it }
            touchSlopDp?.let { prefs[KEY_TOUCH_SLOP_DP] = it }
            longPressThresholdMs?.let { prefs[KEY_LONG_PRESS_THRESHOLD_MS] = it }
            doubleTapTimeoutMs?.let { prefs[KEY_DOUBLE_TAP_TIMEOUT_MS] = it }
            bottomButtonSpaceDp?.let { prefs[KEY_BOTTOM_BUTTON_SPACE_DP] = it }
        }
    }

    suspend fun resetGestureTimingToDefaults() {
        context.dataStore.edit { prefs ->
            prefs[KEY_MULTI_TOUCH_WINDOW_MS] = 70
            prefs[KEY_TOUCH_SLOP_DP] = 5.0f
            prefs[KEY_LONG_PRESS_THRESHOLD_MS] = 280L
            prefs[KEY_DOUBLE_TAP_TIMEOUT_MS] = 220L
            prefs[KEY_BOTTOM_BUTTON_SPACE_DP] = 36.0f
        }
    }

    suspend fun updateThemeSettings(update: ThemeSettings) {
        context.dataStore.edit { prefs ->
            val activeId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
            if (activeId != Profile.DEFAULT_ID) {
                val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON]).map { profile ->
                    if (profile.id == activeId) {
                        val updatedMap = profile.overrides.toMutableMap()
                        updatedMap["THEME_currentThemeName"] = update.currentThemeName
                        updatedMap["currentThemeName"] = update.currentThemeName
                        updatedMap["THEME_dimAtNight"] = update.dimAtNight.toString()
                        updatedMap["dimAtNight"] = update.dimAtNight.toString()
                        updatedMap["THEME_invertAtNight"] = update.invertAtNight.toString()
                        updatedMap["invertAtNight"] = update.invertAtNight.toString()
                        updatedMap["THEME_isRounded"] = update.isRounded.toString()
                        updatedMap["isRounded"] = update.isRounded.toString()
                        updatedMap["THEME_isGlass"] = update.isGlass.toString()
                        updatedMap["isGlass"] = update.isGlass.toString()
                        updatedMap["customTextRed"] = update.customTextRed.toString()
                        updatedMap["customTextGreen"] = update.customTextGreen.toString()
                        updatedMap["customTextBlue"] = update.customTextBlue.toString()
                        updatedMap["customSongTitleRed"] = update.customSongTitleRed.toString()
                        updatedMap["customSongTitleGreen"] = update.customSongTitleGreen.toString()
                        updatedMap["customSongTitleBlue"] = update.customSongTitleBlue.toString()
                        updatedMap["customArtistTitleRed"] = update.customArtistTitleRed.toString()
                        updatedMap["customArtistTitleGreen"] = update.customArtistTitleGreen.toString()
                        updatedMap["customArtistTitleBlue"] = update.customArtistTitleBlue.toString()
                        updatedMap["customAlbumTitleRed"] = update.customAlbumTitleRed.toString()
                        updatedMap["customAlbumTitleGreen"] = update.customAlbumTitleGreen.toString()
                        updatedMap["customAlbumTitleBlue"] = update.customAlbumTitleBlue.toString()
                        updatedMap["customBGRed"] = update.customBGRed.toString()
                        updatedMap["customBGGreen"] = update.customBGGreen.toString()
                        updatedMap["customBGBlue"] = update.customBGBlue.toString()
                        profile.copy(overrides = updatedMap)
                    } else profile
                }
                prefs[KEY_PROFILES_JSON] = Profile.listToJson(profiles)
            }

            val oldTheme = prefs[KEY_CURRENT_THEME] ?: ColorTheme.MATCH_ALBUM_ART.name
            if (!oldTheme.equals(update.currentThemeName, ignoreCase = true)) {
                prefs[KEY_PRIOR_THEME] = oldTheme
            }
            if (update.currentThemeName.equals("Mondrian", ignoreCase = true)) {
                prefs[KEY_ART_DISPLAY_LAYOUT] = ArtLayoutOption.OVERLAY.ordinal
            }
            prefs[KEY_CURRENT_THEME] = update.currentThemeName
            prefs[KEY_CUSTOM_TEXT_RED] = update.customTextRed
            prefs[KEY_CUSTOM_TEXT_GREEN] = update.customTextGreen
            prefs[KEY_CUSTOM_TEXT_BLUE] = update.customTextBlue
            prefs[KEY_CUSTOM_SONG_TITLE_RED] = update.customSongTitleRed
            prefs[KEY_CUSTOM_SONG_TITLE_GREEN] = update.customSongTitleGreen
            prefs[KEY_CUSTOM_SONG_TITLE_BLUE] = update.customSongTitleBlue
            prefs[KEY_CUSTOM_ARTIST_TITLE_RED] = update.customArtistTitleRed
            prefs[KEY_CUSTOM_ARTIST_TITLE_GREEN] = update.customArtistTitleGreen
            prefs[KEY_CUSTOM_ARTIST_TITLE_BLUE] = update.customArtistTitleBlue
            prefs[KEY_CUSTOM_ALBUM_TITLE_RED] = update.customAlbumTitleRed
            prefs[KEY_CUSTOM_ALBUM_TITLE_GREEN] = update.customAlbumTitleGreen
            prefs[KEY_CUSTOM_ALBUM_TITLE_BLUE] = update.customAlbumTitleBlue
            prefs[KEY_CUSTOM_BG_RED] = update.customBGRed
            prefs[KEY_CUSTOM_BG_GREEN] = update.customBGGreen
            prefs[KEY_CUSTOM_BG_BLUE] = update.customBGBlue
            prefs[KEY_DIM_AT_NIGHT] = update.dimAtNight
            prefs[KEY_INVERT_AT_NIGHT] = update.invertAtNight
            prefs[KEY_SUNRISE_HOUR] = update.sunRiseHour
            prefs[KEY_SUNSET_HOUR] = update.sunSetHour
            prefs[KEY_THEME_ROUNDED] = update.isRounded
            prefs[KEY_THEME_GLASS] = update.isGlass
        }
    }

    suspend fun resetAllGestureBindings() {
        context.dataStore.edit { prefs ->
            GestureTrigger.entries.forEach { trigger ->
                prefs[stringPreferencesKey(trigger.key)] = trigger.defaultActionKey
                prefs[booleanPreferencesKey("${trigger.key}Continuous")] = trigger.isContinuousDefault
                prefs.remove(stringPreferencesKey("${trigger.key}_other_target"))
                prefs.remove(stringPreferencesKey("${trigger.key}_art"))
                prefs.remove(stringPreferencesKey("${trigger.key}_art_other_target"))
                prefs.remove(stringPreferencesKey("${trigger.key}_title"))
                prefs.remove(stringPreferencesKey("${trigger.key}_title_other_target"))
                prefs.remove(stringPreferencesKey("radial_actions_${trigger.key}"))
            }
        }
    }

    suspend fun updateRadialMenuActions(triggerKey: String, actions: List<GestureAction>) {
        val validActions = actions.take(12)
        val strValue = validActions.joinToString(",") { it.name }
        context.dataStore.edit { prefs ->
            prefs[stringPreferencesKey("radial_actions_$triggerKey")] = strValue
        }
    }

    suspend fun resetRadialMenuActions(triggerKey: String) {
        context.dataStore.edit { prefs ->
            prefs.remove(stringPreferencesKey("radial_actions_$triggerKey"))
        }
    }

    suspend fun exportSettingsToJson(
        categories: Set<BackupCategory> = BackupCategory.entries.toSet()
    ): String {
        val display = displaySettingsFlow.first()
        val theme = themeSettingsFlow.first()
        val bindings = gestureBindingsFlow.first()
        val gpsVolume = gpsVolumeEnabledFlow.first()
        val gpsSens = gpsSensitivityFlow.first()
        val autoRescan = autoRescanFlow.first()
        val profiles = profilesFlow.first()
        val activeId = activeProfileIdFlow.first()

        return SettingsBackupHelper.exportToJson(
            display = display,
            theme = theme,
            bindings = bindings,
            gpsVolume = gpsVolume,
            gpsSens = gpsSens,
            autoRescan = autoRescan,
            profiles = profiles,
            activeProfileId = activeId,
            categories = categories
        )
    }

    suspend fun importSettingsFromJson(
        jsonString: String,
        categories: Set<BackupCategory> = BackupCategory.entries.toSet()
    ): Boolean {
        return try {
            val json = org.json.JSONObject(jsonString)

            if (BackupCategory.PROFILES in categories && json.has("profiles")) {
                val profilesArray = json.getJSONArray("profiles")
                val importedProfiles = Profile.listFromJson(profilesArray.toString())
                context.dataStore.edit { prefs ->
                    prefs[KEY_PROFILES_JSON] = Profile.listToJson(importedProfiles)
                }
            }
            if (BackupCategory.PROFILES in categories && json.has("activeProfileId")) {
                val activeId = json.getString("activeProfileId")
                context.dataStore.edit { prefs ->
                    prefs[KEY_ACTIVE_PROFILE_ID] = activeId
                }
            }

            if (json.has("displaySettings")) {
                val dJson = json.getJSONObject("displaySettings")
                val currentDisplay = displaySettingsFlow.first()
                val isDisplay = BackupCategory.DISPLAY in categories
                val isArt = BackupCategory.ARTWORK in categories
                val isHud = BackupCategory.HUD_EDGE in categories
                val isAuto = BackupCategory.AUDIO_AUTO in categories

                val newDisplay = currentDisplay.copy(
                    artistFontSize = if (isDisplay) dJson.optDouble("artistFontSize", currentDisplay.artistFontSize.toDouble()).toFloat() else currentDisplay.artistFontSize,
                    songFontSize = if (isDisplay) dJson.optDouble("songFontSize", currentDisplay.songFontSize.toDouble()).toFloat() else currentDisplay.songFontSize,
                    albumFontSize = if (isDisplay) dJson.optDouble("albumFontSize", currentDisplay.albumFontSize.toDouble()).toFloat() else currentDisplay.albumFontSize,
                    artistAlignment = if (isDisplay) runCatching { TextAlignmentOption.valueOf(dJson.getString("artistAlignment")) }.getOrDefault(currentDisplay.artistAlignment) else currentDisplay.artistAlignment,
                    songAlignment = if (isDisplay) runCatching { TextAlignmentOption.valueOf(dJson.getString("songAlignment")) }.getOrDefault(currentDisplay.songAlignment) else currentDisplay.songAlignment,
                    albumAlignment = if (isDisplay) runCatching { TextAlignmentOption.valueOf(dJson.getString("albumAlignment")) }.getOrDefault(currentDisplay.albumAlignment) else currentDisplay.albumAlignment,
                    minimumFontSize = if (isDisplay) dJson.optDouble("minimumFontSize", currentDisplay.minimumFontSize.toDouble()).toFloat() else currentDisplay.minimumFontSize,
                    titleShrinkInPortrait = if (isDisplay) dJson.optBoolean("titleShrinkInPortrait", currentDisplay.titleShrinkInPortrait) else currentDisplay.titleShrinkInPortrait,
                    titleShrinkLong = if (isDisplay) dJson.optBoolean("titleShrinkLong", currentDisplay.titleShrinkLong) else currentDisplay.titleShrinkLong,
                    titleScrollLong = if (isDisplay) dJson.optBoolean("titleScrollLong", currentDisplay.titleScrollLong) else currentDisplay.titleScrollLong,
                    titleVerticalAlignment = if (isDisplay) runCatching { TitleVerticalAlignment.valueOf(dJson.getString("titleVerticalAlignment")) }.getOrDefault(currentDisplay.titleVerticalAlignment) else currentDisplay.titleVerticalAlignment,
                    artistFontKey = if (isDisplay) dJson.optString("artistFontKey", currentDisplay.artistFontKey) else currentDisplay.artistFontKey,
                    songFontKey = if (isDisplay) dJson.optString("songFontKey", currentDisplay.songFontKey) else currentDisplay.songFontKey,
                    albumFontKey = if (isDisplay) dJson.optString("albumFontKey", currentDisplay.albumFontKey) else currentDisplay.albumFontKey,
                    artistBold = if (isDisplay) dJson.optBoolean("artistBold", currentDisplay.artistBold) else currentDisplay.artistBold,
                    artistItalic = if (isDisplay) dJson.optBoolean("artistItalic", currentDisplay.artistItalic) else currentDisplay.artistItalic,
                    artistUnderline = if (isDisplay) dJson.optBoolean("artistUnderline", currentDisplay.artistUnderline) else currentDisplay.artistUnderline,
                    songBold = if (isDisplay) dJson.optBoolean("songBold", currentDisplay.songBold) else currentDisplay.songBold,
                    songItalic = if (isDisplay) dJson.optBoolean("songItalic", currentDisplay.songItalic) else currentDisplay.songItalic,
                    songUnderline = if (isDisplay) dJson.optBoolean("songUnderline", currentDisplay.songUnderline) else currentDisplay.songUnderline,
                    albumBold = if (isDisplay) dJson.optBoolean("albumBold", currentDisplay.albumBold) else currentDisplay.albumBold,
                    albumItalic = if (isDisplay) dJson.optBoolean("albumItalic", currentDisplay.albumItalic) else currentDisplay.albumItalic,
                    albumUnderline = if (isDisplay) dJson.optBoolean("albumUnderline", currentDisplay.albumUnderline) else currentDisplay.albumUnderline,
                    keepScreenOn = if (isDisplay) dJson.optBoolean("keepScreenOn", currentDisplay.keepScreenOn) else currentDisplay.keepScreenOn,
                    immersiveMode = if (isDisplay) dJson.optBoolean("immersiveMode", currentDisplay.immersiveMode) else currentDisplay.immersiveMode,
                    titleOrder = if (isDisplay) dJson.optString("titleOrder", "")
                        .split(",")
                        .mapNotNull { name -> runCatching { TitleRowType.valueOf(name.trim()) }.getOrNull() }
                        .ifEmpty { currentDisplay.titleOrder } else currentDisplay.titleOrder,

                    showAlbumArt = if (isArt) dJson.optBoolean("showAlbumArt", currentDisplay.showAlbumArt) else currentDisplay.showAlbumArt,
                    albumArtColors = if (isArt) dJson.optBoolean("albumArtColors", currentDisplay.albumArtColors) else currentDisplay.albumArtColors,
                    albumArtScale = if (isArt) runCatching { ArtScaleOption.valueOf(dJson.getString("albumArtScale")) }.getOrDefault(currentDisplay.albumArtScale) else currentDisplay.albumArtScale,
                    artAlignmentPortrait = if (isArt) runCatching { ArtAlignmentPortrait.valueOf(dJson.getString("artAlignmentPortrait")) }.getOrDefault(currentDisplay.artAlignmentPortrait) else currentDisplay.artAlignmentPortrait,
                    artAlignmentLandscape = if (isArt) runCatching { ArtAlignmentLandscape.valueOf(dJson.getString("artAlignmentLandscape")) }.getOrDefault(currentDisplay.artAlignmentLandscape) else currentDisplay.artAlignmentLandscape,
                    albumArtFade = if (isArt) dJson.optDouble("albumArtFade", currentDisplay.albumArtFade.toDouble()).toFloat() else currentDisplay.albumArtFade,
                    albumArtSaturation = if (isArt) dJson.optDouble("albumArtSaturation", currentDisplay.albumArtSaturation.toDouble()).toFloat().coerceIn(0.0f, 1.0f) else currentDisplay.albumArtSaturation,
                    artDisplayLayout = if (isArt) runCatching { ArtLayoutOption.valueOf(dJson.getString("artDisplayLayout")) }.getOrDefault(currentDisplay.artDisplayLayout) else currentDisplay.artDisplayLayout,
                    stretchArt = if (isArt) dJson.optBoolean("stretchArt", currentDisplay.stretchArt) else currentDisplay.stretchArt,
                    echoArtEnabled = if (isArt) dJson.optBoolean("echoArtEnabled", currentDisplay.echoArtEnabled) else currentDisplay.echoArtEnabled,
                    blurArtEnabled = if (isArt) dJson.optBoolean("blurArtEnabled", currentDisplay.blurArtEnabled) else currentDisplay.blurArtEnabled,
                    blurArtRadius = if (isArt) dJson.optDouble("blurArtRadius", currentDisplay.blurArtRadius.toDouble()).toFloat().coerceIn(4.0f, 60.0f) else currentDisplay.blurArtRadius,
                    echoArtCount = if (isArt) dJson.optInt("echoArtCount", currentDisplay.echoArtCount).coerceIn(1, 5) else currentDisplay.echoArtCount,
                    echoFadeSpread = if (isArt) dJson.optDouble("echoFadeSpread", currentDisplay.echoFadeSpread.toDouble()).toFloat().coerceIn(0.10f, 1.0f) else currentDisplay.echoFadeSpread,
                    echoBaseAlpha = if (isArt) dJson.optDouble("echoBaseAlpha", currentDisplay.echoBaseAlpha.toDouble()).toFloat().coerceIn(0.10f, 1.0f) else currentDisplay.echoBaseAlpha,
                    stretchBlendPoint = if (isArt) dJson.optDouble("stretchBlendPoint", dJson.optDouble("stretchBlendSpan", currentDisplay.stretchBlendPoint.toDouble())).toFloat().coerceIn(0.10f, 1.0f) else currentDisplay.stretchBlendPoint,
                    stretchBlendDistance = if (isArt) dJson.optDouble("stretchBlendDistance", currentDisplay.stretchBlendDistance.toDouble()).toFloat().coerceIn(0.0f, 0.50f) else currentDisplay.stretchBlendDistance,
                    stretchSampleWidth = if (isArt) dJson.optInt("stretchSampleWidth", currentDisplay.stretchSampleWidth).coerceIn(1, 10) else currentDisplay.stretchSampleWidth,
                    stretchFadeEdge = if (isArt) dJson.optBoolean("stretchFadeEdge", currentDisplay.stretchFadeEdge) else currentDisplay.stretchFadeEdge,
                    blendPretreatment = if (isArt) dJson.optBoolean("blendPretreatment", currentDisplay.blendPretreatment) else currentDisplay.blendPretreatment,
                    matchArtColorPriority = if (isArt) runCatching { ArtColorPriority.valueOf(dJson.getString("matchArtColorPriority")) }.getOrDefault(currentDisplay.matchArtColorPriority) else currentDisplay.matchArtColorPriority,
                    adaptiveDockedArt = if (isArt) dJson.optBoolean("adaptiveDockedArt", currentDisplay.adaptiveDockedArt) else currentDisplay.adaptiveDockedArt,
                    separateTouchZones = if (isArt) dJson.optBoolean("separateTouchZones", currentDisplay.separateTouchZones) else currentDisplay.separateTouchZones,

                    edgeButtonRadialMenu = if (isHud) dJson.optBoolean("edgeButtonRadialMenu", currentDisplay.edgeButtonRadialMenu) else currentDisplay.edgeButtonRadialMenu,
                    hudType = if (isHud) runCatching { HudTypeOption.valueOf(dJson.getString("hudType")) }.getOrDefault(currentDisplay.hudType) else currentDisplay.hudType,
                    scrubHudType = if (isHud) runCatching { ScrubHudTypeOption.valueOf(dJson.getString("scrubHudType")) }.getOrDefault(currentDisplay.scrubHudType) else currentDisplay.scrubHudType,
                    volumeAlwaysOn = if (isHud) dJson.optBoolean("volumeAlwaysOn", currentDisplay.volumeAlwaysOn) else currentDisplay.volumeAlwaysOn,
                    showStatusBar = if (isHud) dJson.optBoolean("showStatusBar", currentDisplay.showStatusBar) else currentDisplay.showStatusBar,
                    showActions = if (isHud) dJson.optBoolean("showActions", currentDisplay.showActions) else currentDisplay.showActions,
                    hudLineThickness = if (isHud) dJson.optDouble("hudLineThickness", currentDisplay.hudLineThickness.toDouble()).toFloat() else currentDisplay.hudLineThickness,
                    hudDropShadow = if (isHud) dJson.optBoolean("hudDropShadow", currentDisplay.hudDropShadow) else currentDisplay.hudDropShadow,
                    hudShadowBlur = if (isHud) dJson.optDouble("hudShadowBlur", currentDisplay.hudShadowBlur.toDouble()).toFloat().coerceIn(0.0f, 24.0f) else currentDisplay.hudShadowBlur,
                    hudShadowAlpha = if (isHud) dJson.optDouble("hudShadowAlpha", currentDisplay.hudShadowAlpha.toDouble()).toFloat().coerceIn(0.0f, 1.0f) else currentDisplay.hudShadowAlpha,
                    hudShadowColor = if (isHud) dJson.optInt("hudShadowColor", currentDisplay.hudShadowColor) else currentDisplay.hudShadowColor,
                    numEdgeRegions = if (isHud) dJson.optInt("numEdgeRegions", currentDisplay.numEdgeRegions) else currentDisplay.numEdgeRegions,
                    numArtEdgeRegions = if (isHud) dJson.optInt("numArtEdgeRegions", currentDisplay.numArtEdgeRegions) else currentDisplay.numArtEdgeRegions,

                    autoCategoryOrder = if (isAuto) dJson.optString("autoCategoryOrder", "")
                        .split(",")
                        .mapNotNull { name -> runCatching { AutoCategory.valueOf(name.trim()) }.getOrNull() }
                        .ifEmpty { currentDisplay.autoCategoryOrder } else currentDisplay.autoCategoryOrder,
                    autoShowAlbumArt = if (isAuto) dJson.optBoolean("autoShowAlbumArt", currentDisplay.autoShowAlbumArt) else currentDisplay.autoShowAlbumArt,
                    autoAlbumStyleGrid = if (isAuto) dJson.optBoolean("autoAlbumStyleGrid", currentDisplay.autoAlbumStyleGrid) else currentDisplay.autoAlbumStyleGrid,
                    autoArtistStyleGrid = if (isAuto) dJson.optBoolean("autoArtistStyleGrid", currentDisplay.autoArtistStyleGrid) else currentDisplay.autoArtistStyleGrid,
                    autoAutoplayOnConnect = if (isAuto) dJson.optBoolean("autoAutoplayOnConnect", currentDisplay.autoAutoplayOnConnect) else currentDisplay.autoAutoplayOnConnect,
                    autoVoiceSearch = if (isAuto) dJson.optBoolean("autoVoiceSearch", currentDisplay.autoVoiceSearch) else currentDisplay.autoVoiceSearch,
                    autoSpeedVolumeEnabled = if (isAuto) dJson.optBoolean("autoSpeedVolumeEnabled", currentDisplay.autoSpeedVolumeEnabled) else currentDisplay.autoSpeedVolumeEnabled,
                    autoAmbientNoiseEnabled = if (isAuto) dJson.optBoolean("autoAmbientNoiseEnabled", currentDisplay.autoAmbientNoiseEnabled) else currentDisplay.autoAmbientNoiseEnabled,
                    autoDefaultVolume = if (isAuto) dJson.optInt("autoDefaultVolume", currentDisplay.autoDefaultVolume) else currentDisplay.autoDefaultVolume,
                    autoMinSpeedThreshold = if (isAuto) dJson.optDouble("autoMinSpeedThreshold", currentDisplay.autoMinSpeedThreshold.toDouble()).toFloat() else currentDisplay.autoMinSpeedThreshold,
                    autoSpeedVolumeRatio = if (isAuto) dJson.optDouble("autoSpeedVolumeRatio", currentDisplay.autoSpeedVolumeRatio.toDouble()).toFloat() else currentDisplay.autoSpeedVolumeRatio,
                    autoSpeedUnit = if (isAuto) dJson.optString("autoSpeedUnit", currentDisplay.autoSpeedUnit) else currentDisplay.autoSpeedUnit,
                    drivingModeEnabled = if (isAuto) dJson.optBoolean("drivingModeEnabled", currentDisplay.drivingModeEnabled) else currentDisplay.drivingModeEnabled,
                    autoEnableDrivingMode = if (isAuto) dJson.optBoolean("autoEnableDrivingMode", currentDisplay.autoEnableDrivingMode) else currentDisplay.autoEnableDrivingMode,
                    autoSafeZoneRatio = if (isAuto) dJson.optDouble("autoSafeZoneRatio", currentDisplay.autoSafeZoneRatio.toDouble()).toFloat() else currentDisplay.autoSafeZoneRatio,
                    autoMapsSafeZoneRatio = if (isAuto) dJson.optDouble("autoMapsSafeZoneRatio", currentDisplay.autoMapsSafeZoneRatio.toDouble()).toFloat() else currentDisplay.autoMapsSafeZoneRatio,
                    autoArtPaddingMode = if (isAuto) dJson.optString("autoArtPaddingMode", currentDisplay.autoArtPaddingMode) else currentDisplay.autoArtPaddingMode,
                    pickerAlphabetBarOnLeft = if (isAuto) dJson.optBoolean("pickerAlphabetBarOnLeft", currentDisplay.pickerAlphabetBarOnLeft) else currentDisplay.pickerAlphabetBarOnLeft,
                    miniPlayerActionButtonOrder = if (isAuto) dJson.optString("miniPlayerActionButtonOrder", "")
                        .split(",")
                        .asSequence()
                        .mapNotNull { name -> runCatching { GestureAction.valueOf(name.trim()) }.getOrNull() ?: GestureAction.fromKey(name.trim()) }
                        .filter { (it != GestureAction.UNASSIGNED) && (it != GestureAction.OTHER_OPTION) }
                        .toList()
                        .ifEmpty { currentDisplay.miniPlayerActionButtonOrder } else currentDisplay.miniPlayerActionButtonOrder,
                    autoActionButtonOrder = if (isAuto) dJson.optString("autoActionButtonOrder", "")
                        .split(",")
                        .asSequence()
                        .mapNotNull { name -> runCatching { GestureAction.valueOf(name.trim()) }.getOrNull() ?: GestureAction.fromKey(name.trim()) }
                        .filter { (it != GestureAction.UNASSIGNED) && (it != GestureAction.OTHER_OPTION) }
                        .toList()
                        .ifEmpty { currentDisplay.autoActionButtonOrder } else currentDisplay.autoActionButtonOrder
                )
                updateDisplaySettings(newDisplay)
            }

            if (BackupCategory.THEMES in categories && json.has("themeSettings")) {
                val tJson = json.getJSONObject("themeSettings")
                val currentTheme = themeSettingsFlow.first()
                val newTheme = currentTheme.copy(
                    currentThemeName = tJson.optString("currentThemeName", currentTheme.currentThemeName),
                    customTextRed = tJson.optDouble("customTextRed", currentTheme.customTextRed.toDouble()).toFloat(),
                    customTextGreen = tJson.optDouble("customTextGreen", currentTheme.customTextGreen.toDouble()).toFloat(),
                    customTextBlue = tJson.optDouble("customTextBlue", currentTheme.customTextBlue.toDouble()).toFloat(),
                    customSongTitleRed = tJson.optDouble("customSongTitleRed", currentTheme.customSongTitleRed.toDouble()).toFloat(),
                    customSongTitleGreen = tJson.optDouble("customSongTitleGreen", currentTheme.customSongTitleGreen.toDouble()).toFloat(),
                    customSongTitleBlue = tJson.optDouble("customSongTitleBlue", currentTheme.customSongTitleBlue.toDouble()).toFloat(),
                    customArtistTitleRed = tJson.optDouble("customArtistTitleRed", currentTheme.customArtistTitleRed.toDouble()).toFloat(),
                    customArtistTitleGreen = tJson.optDouble("customArtistTitleGreen", currentTheme.customArtistTitleGreen.toDouble()).toFloat(),
                    customArtistTitleBlue = tJson.optDouble("customArtistTitleBlue", currentTheme.customArtistTitleBlue.toDouble()).toFloat(),
                    customAlbumTitleRed = tJson.optDouble("customAlbumTitleRed", currentTheme.customAlbumTitleRed.toDouble()).toFloat(),
                    customAlbumTitleGreen = tJson.optDouble("customAlbumTitleGreen", currentTheme.customAlbumTitleGreen.toDouble()).toFloat(),
                    customAlbumTitleBlue = tJson.optDouble("customAlbumTitleBlue", currentTheme.customAlbumTitleBlue.toDouble()).toFloat(),
                    customBGRed = tJson.optDouble("customBGRed", currentTheme.customBGRed.toDouble()).toFloat(),
                    customBGGreen = tJson.optDouble("customBGGreen", currentTheme.customBGGreen.toDouble()).toFloat(),
                    customBGBlue = tJson.optDouble("customBGBlue", currentTheme.customBGBlue.toDouble()).toFloat(),
                    dimAtNight = tJson.optBoolean("dimAtNight", currentTheme.dimAtNight),
                    invertAtNight = tJson.optBoolean("invertAtNight", currentTheme.invertAtNight),
                    sunRiseHour = tJson.optInt("sunRiseHour", currentTheme.sunRiseHour),
                    sunSetHour = tJson.optInt("sunSetHour", currentTheme.sunSetHour),
                    isRounded = tJson.optBoolean("isRounded", currentTheme.isRounded),
                    isGlass = tJson.optBoolean("isGlass", currentTheme.isGlass)
                )
                updateThemeSettings(newTheme)
            }

            if (BackupCategory.GESTURES in categories && json.has("gestureBindings")) {
                val gJson = json.getJSONObject("gestureBindings")
                GestureTrigger.entries.forEach { trigger ->
                    if (gJson.has(trigger.key)) {
                        val bJson = gJson.getJSONObject(trigger.key)
                        val actionName = bJson.optString("action", trigger.defaultActionKey)
                        val action = GestureAction.fromKey(actionName)
                        val isContinuous = bJson.optBoolean("isContinuous", trigger.isContinuousDefault)
                        val artActionName = bJson.optString("artAction", GestureAction.UNASSIGNED.name)
                        val artAction = GestureAction.fromKey(artActionName)
                        val titleActionName = bJson.optString("titleAction", GestureAction.UNASSIGNED.name)
                        val titleAction = GestureAction.fromKey(titleActionName)
                        updateGestureBinding(
                            trigger = trigger,
                            action = action,
                            isContinuous = isContinuous,
                            artAction = artAction,
                            titleAction = titleAction
                        )
                    }
                }
            }

            if (json.has("gpsVolumeEnabled")) {
                val gpsVolume = json.getBoolean("gpsVolumeEnabled")
                context.dataStore.edit { prefs -> prefs[KEY_GPS_VOLUME] = gpsVolume }
            }
            if (json.has("gpsSensitivity")) {
                val gpsSens = json.getDouble("gpsSensitivity").toFloat()
                context.dataStore.edit { prefs -> prefs[KEY_GPS_SENSITIVITY] = gpsSens }
            }
            if (json.has("autoRescan")) {
                setAutoRescan(json.getBoolean("autoRescan"))
            }

            if (json.has("albumCrossfeedMap")) {
                val crossfeedJson = json.getString("albumCrossfeedMap")
                context.dataStore.edit { prefs -> prefs[KEY_ALBUM_CROSSFEED_MAP] = crossfeedJson }
            }

            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    // Profiles Flow & Helpers
    val profilesFlow: Flow<List<Profile>> = context.dataStore.data.map { prefs ->
        Profile.listFromJson(prefs[KEY_PROFILES_JSON])
    }

    val activeProfileIdFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
    }

    val activeProfileFlow: Flow<Profile> = context.dataStore.data.map { prefs ->
        val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON])
        val activeId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
        profiles.find { it.id == activeId } ?: profiles.find { it.id == Profile.DEFAULT_ID } ?: Profile.DEFAULT
    }

    val profileSelectionModeFlow: Flow<ProfileSelectionMode> = context.dataStore.data.map { prefs ->
        ProfileSelectionMode.fromKey(prefs[KEY_PROFILE_SELECTION_MODE])
    }

    val profileSwitchTargetsFlow: Flow<List<String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[KEY_PROFILE_SWITCH_TARGETS] ?: "${Profile.DEFAULT_ID},${Profile.TRAVELING_ID},${Profile.DRIVING_ID},${Profile.TRANSIT_ID},${Profile.DOCKED_ID},${Profile.UNDOCKED_ID}"
        raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    }

    suspend fun setActiveProfile(profileId: String) {
        context.dataStore.edit { prefs ->
            val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON])
            if (profiles.any { it.id == profileId }) {
                prefs[KEY_ACTIVE_PROFILE_ID] = profileId
                prefs[KEY_ACTIVE_PROFILE_STACK] = profileId
            }
        }
    }

    val activeProfileStackFlow: Flow<List<Profile>> = context.dataStore.data.map { prefs ->
        val activeProfileId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
        val rawStackStr = prefs[KEY_ACTIVE_PROFILE_STACK] ?: activeProfileId
        val stackIds = rawStackStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON])
        val activeStack = stackIds.mapNotNull { id -> profiles.find { it.id == id } }.ifEmpty {
            listOf(profiles.find { it.id == activeProfileId } ?: Profile.DEFAULT)
        }
        activeStack
    }

    suspend fun setActiveProfileStack(profileIds: List<String>) {
        context.dataStore.edit { prefs ->
            val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON])
            val validIds = profileIds.filter { id -> profiles.any { it.id == id } }
            if (validIds.isNotEmpty()) {
                prefs[KEY_ACTIVE_PROFILE_STACK] = validIds.joinToString(",")
                prefs[KEY_ACTIVE_PROFILE_ID] = validIds.first()
            }
        }
    }

    suspend fun updateAllProfiles(newProfiles: List<Profile>) {
        context.dataStore.edit { prefs ->
            prefs[KEY_PROFILES_JSON] = Profile.listToJson(newProfiles)
        }
    }

    suspend fun switchProfileForAdaptiveArt(targetProfileId: String) {
        context.dataStore.edit { prefs ->
            val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON])
            if (!profiles.any { it.id == targetProfileId }) return@edit

            val activeId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
            val rawStackStr = prefs[KEY_ACTIVE_PROFILE_STACK] ?: activeId
            val currentStackIds = rawStackStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }

            val newStack = ProfileHierarchyHelper.computeUpdatedStack(targetProfileId, currentStackIds, profiles)
            prefs[KEY_ACTIVE_PROFILE_STACK] = newStack.joinToString(",")
            prefs[KEY_ACTIVE_PROFILE_ID] = newStack.firstOrNull() ?: Profile.DEFAULT_ID
        }
    }

    val lastVolumeScanSongIdFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[KEY_LAST_VOLUME_SCAN_SONG_ID] ?: -1L
    }

    suspend fun setLastVolumeScanSongId(songId: Long) {
        context.dataStore.edit { prefs ->
            if (songId == -1L) {
                prefs.remove(KEY_LAST_VOLUME_SCAN_SONG_ID)
            } else {
                prefs[KEY_LAST_VOLUME_SCAN_SONG_ID] = songId
            }
        }
    }

    suspend fun createProfile(name: String, emoji: String = "🏷️", parentId: String? = Profile.DEFAULT_ID): String {
        val newId = "profile_" + System.currentTimeMillis()
        context.dataStore.edit { prefs ->
            val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON]).toMutableList()
            val newProfile = Profile(
                id = newId,
                name = name.ifBlank { "New Profile" },
                emoji = emoji.ifBlank { "🏷️" },
                isBuiltIn = false,
                isDeletable = true,
                overrides = emptyMap(),
                parentId = if (parentId == newId) Profile.DEFAULT_ID else (parentId ?: Profile.DEFAULT_ID)
            )
            profiles.add(newProfile)
            prefs[KEY_PROFILES_JSON] = Profile.listToJson(profiles)
            prefs[KEY_ACTIVE_PROFILE_ID] = newId
        }
        return newId
    }

    suspend fun renameProfile(profileId: String, newName: String, newEmoji: String? = null, newParentId: String? = null) {
        val builtInIds = setOf(Profile.DEFAULT_ID, Profile.TRAVELING_ID, Profile.DRIVING_ID, Profile.TRANSIT_ID, Profile.DOCKED_ID, Profile.UNDOCKED_ID, "dock")
        context.dataStore.edit { prefs ->
            val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON])
            val profile = profiles.find { it.id == profileId }
            if (profile == null) return@edit
            val updated = profiles.map {
                if (it.id == profileId) {
                    it.copy(
                        name = if (newName.isNotBlank()) newName else it.name,
                        emoji = if (!newEmoji.isNullOrBlank()) newEmoji else it.emoji,
                        parentId = if (!it.isBuiltIn && profileId !in builtInIds && newParentId != null && newParentId != profileId) newParentId else it.parentId
                    )
                } else it
            }
            prefs[KEY_PROFILES_JSON] = Profile.listToJson(updated)
        }
    }

    suspend fun deleteProfile(profileId: String) {
        context.dataStore.edit { prefs ->
            val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON])
            val profile = profiles.find { it.id == profileId }
            if (profile == null || profile.isBuiltIn || !profile.isDeletable) return@edit
            val updated = profiles.filterNot { it.id == profileId }
            prefs[KEY_PROFILES_JSON] = Profile.listToJson(updated)
            val currentActive = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
            if (currentActive == profileId) {
                prefs[KEY_ACTIVE_PROFILE_ID] = Profile.DEFAULT_ID
            }
        }
    }

    suspend fun overrideSettingForActiveProfile(key: String, value: String) {
        context.dataStore.edit { prefs ->
            val activeId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
            if (activeId == Profile.DEFAULT_ID) return@edit
            val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON]).map { profile ->
                if (profile.id == activeId) {
                    val updatedMap = profile.overrides.toMutableMap()
                    updatedMap[key] = value
                    profile.copy(overrides = updatedMap)
                } else profile
            }
            prefs[KEY_PROFILES_JSON] = Profile.listToJson(profiles)
        }
    }

    suspend fun revertSettingForActiveProfile(key: String) {
        context.dataStore.edit { prefs ->
            val activeId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
            if (activeId == Profile.DEFAULT_ID) return@edit
            val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON]).map { profile ->
                if (profile.id == activeId) {
                    val updatedMap = profile.overrides.toMutableMap()
                    updatedMap.remove(key)
                    profile.copy(overrides = updatedMap)
                } else profile
            }
            prefs[KEY_PROFILES_JSON] = Profile.listToJson(profiles)
        }
    }

    suspend fun revertSettingForProfile(profileId: String, key: String) {
        context.dataStore.edit { prefs ->
            val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON]).map { profile ->
                if (profile.id == profileId) {
                    val updatedMap = profile.overrides.toMutableMap()
                    updatedMap.remove(key)
                    profile.copy(overrides = updatedMap)
                } else profile
            }
            prefs[KEY_PROFILES_JSON] = Profile.listToJson(profiles)
        }
    }

    suspend fun revertAllSettingsForActiveProfile() {
        context.dataStore.edit { prefs ->
            val activeId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
            if (activeId == Profile.DEFAULT_ID) return@edit
            val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON]).map { profile ->
                if (profile.id == activeId) {
                    profile.copy(overrides = emptyMap())
                } else profile
            }
            prefs[KEY_PROFILES_JSON] = Profile.listToJson(profiles)
        }
    }

    suspend fun setProfileSelectionMode(mode: ProfileSelectionMode) {
        context.dataStore.edit { prefs ->
            prefs[KEY_PROFILE_SELECTION_MODE] = mode.name
        }
    }

    suspend fun setProfileSwitchTargets(targetIds: List<String>) {
        context.dataStore.edit { prefs ->
            prefs[KEY_PROFILE_SWITCH_TARGETS] = targetIds.joinToString(",")
        }
    }

    suspend fun setProfileSwitchTargetsForTrigger(triggerKey: String, targetIds: List<String>, parentId: String? = null) {
        context.dataStore.edit { prefs ->
            prefs[stringPreferencesKey("profileSwitchTargets_$triggerKey")] = targetIds.joinToString(",")
            if (parentId != null) {
                prefs[stringPreferencesKey("profileParent_$triggerKey")] = parentId
            } else {
                prefs.remove(stringPreferencesKey("profileParent_$triggerKey"))
            }
        }
    }

    suspend fun cycleToNextProfileForTrigger(triggerKey: String, customTargets: List<String>? = null): Profile {
        var nextProfile = Profile.DEFAULT
        context.dataStore.edit { prefs ->
            val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON])
            val activeId = prefs[KEY_ACTIVE_PROFILE_ID] ?: Profile.DEFAULT_ID
            val rawStackStr = prefs[KEY_ACTIVE_PROFILE_STACK] ?: activeId
            val currentStackIds = rawStackStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }

            val triggerTargetsRaw = if (!customTargets.isNullOrEmpty()) {
                customTargets.joinToString(",")
            } else {
                prefs[stringPreferencesKey("profileSwitchTargets_$triggerKey")]
                    ?: prefs[KEY_PROFILE_SWITCH_TARGETS]
                    ?: "${Profile.DEFAULT_ID},${Profile.TRAVELING_ID},${Profile.DRIVING_ID},${Profile.TRANSIT_ID},${Profile.DOCKED_ID},${Profile.UNDOCKED_ID}"
            }

            val targetIds = triggerTargetsRaw.split(",").map { it.trim() }.filter { id -> profiles.any { it.id == id } }
                .ifEmpty { profiles.map { it.id } }

            val currentActiveInTarget = targetIds.firstOrNull { currentStackIds.contains(it) }
            val currentIndex = if (currentActiveInTarget != null) targetIds.indexOf(currentActiveInTarget) else -1
            val nextIndex = (currentIndex + 1) % targetIds.size
            val nextTargetId = targetIds[nextIndex]

            val newStack = ProfileHierarchyHelper.computeUpdatedStack(nextTargetId, currentStackIds, profiles)
            prefs[KEY_ACTIVE_PROFILE_STACK] = newStack.joinToString(",")
            prefs[KEY_ACTIVE_PROFILE_ID] = newStack.firstOrNull() ?: Profile.DEFAULT_ID
            nextProfile = profiles.find { it.id == nextTargetId } ?: Profile.DEFAULT
        }
        return nextProfile
    }

    suspend fun cycleToNextProfile(): Profile {
        return cycleToNextProfileForTrigger("global")
    }

    suspend fun moveSettings(
        sourceProfileId: String,
        targetProfileId: String,
        settingKeys: List<String>
    ) {
        if (sourceProfileId == targetProfileId || settingKeys.isEmpty()) return
        context.dataStore.edit { prefs ->
            val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON]).toMutableList()
            val sourceIdx = profiles.indexOfFirst { it.id == sourceProfileId }
            val targetIdx = profiles.indexOfFirst { it.id == targetProfileId }
            if (sourceIdx < 0 || targetIdx < 0) return@edit

            val sourceProfile = profiles[sourceIdx]
            val targetProfile = profiles[targetIdx]

            val movedEntries = mutableMapOf<String, String>()
            val updatedSourceOverrides = sourceProfile.overrides.toMutableMap()
            for (key in settingKeys) {
                val value = updatedSourceOverrides.remove(key)
                if (value != null) {
                    movedEntries[key] = value
                }
            }

            val updatedTargetOverrides = targetProfile.overrides.toMutableMap()
            updatedTargetOverrides.putAll(movedEntries)

            profiles[sourceIdx] = sourceProfile.copy(overrides = updatedSourceOverrides)
            profiles[targetIdx] = targetProfile.copy(overrides = updatedTargetOverrides)

            prefs[KEY_PROFILES_JSON] = Profile.listToJson(profiles)
        }
    }

    suspend fun copyProfile(
        sourceProfileId: String,
        newName: String,
        linkForInheritance: Boolean = false,
        newEmoji: String? = null
    ): String {
        val newId = "profile_" + System.currentTimeMillis()
        context.dataStore.edit { prefs ->
            val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON]).toMutableList()
            val sourceProfile = profiles.find { it.id == sourceProfileId } ?: Profile.DEFAULT
            val targetEmoji = if (!newEmoji.isNullOrBlank()) newEmoji else sourceProfile.emoji

            val targetParentId = if (sourceProfile.id == Profile.DEFAULT_ID) {
                Profile.DEFAULT_ID
            } else {
                sourceProfile.parentId ?: Profile.DEFAULT_ID
            }

            val newProfile = Profile(
                id = newId,
                name = newName.ifBlank { "${sourceProfile.name} Copy" },
                emoji = targetEmoji,
                isBuiltIn = false,
                isDeletable = true,
                overrides = sourceProfile.overrides.toMap(),
                parentId = targetParentId
            )
            profiles.add(newProfile)
            prefs[KEY_PROFILES_JSON] = Profile.listToJson(profiles)
            prefs[KEY_ACTIVE_PROFILE_ID] = newId
        }
        return newId
    }

    suspend fun setProfileParent(profileId: String, newParentId: String?) {
        val builtInIds = setOf(Profile.DEFAULT_ID, Profile.TRAVELING_ID, Profile.DRIVING_ID, Profile.TRANSIT_ID, Profile.DOCKED_ID, Profile.UNDOCKED_ID, "dock")
        if (profileId in builtInIds) return
        context.dataStore.edit { prefs ->
            val profiles = Profile.listFromJson(prefs[KEY_PROFILES_JSON]).toMutableList()
            val index = profiles.indexOfFirst { it.id == profileId }
            if (index >= 0) {
                val targetProfile = profiles[index]
                if (targetProfile.isBuiltIn) return@edit
                val updatedProfile = targetProfile.copy(parentId = newParentId)
                val testList = profiles.toMutableList().apply { set(index, updatedProfile) }

                var current: Profile? = updatedProfile
                val visited = mutableSetOf<String>()
                var hasCycle = false
                while (current != null) {
                    if (!visited.add(current.id)) {
                        hasCycle = true
                        break
                    }
                    val nextParentId = current.parentId
                    current = if (nextParentId != null) testList.find { it.id == nextParentId } else null
                }

                if (!hasCycle) {
                    profiles[index] = updatedProfile
                    prefs[KEY_PROFILES_JSON] = Profile.listToJson(profiles)
                }
            }
        }
    }

    // Connected Devices Flow & Helpers
    val connectedDevicesFlow: Flow<List<ConnectedDevice>> = context.dataStore.data.map { prefs ->
        val jsonStr = prefs[KEY_CONNECTED_DEVICES_JSON]
        if (jsonStr.isNullOrBlank()) {
            emptyList()
        } else {
            try {
                val jsonArray = org.json.JSONArray(jsonStr)
                val list = mutableListOf<ConnectedDevice>()
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.optJSONObject(i)
                    if (obj != null) {
                        val dev = ConnectedDevice.fromJson(obj)
                        if (dev != null) list.add(dev)
                    }
                }
                list.sortedByDescending { it.lastConnectedMs }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }

    suspend fun recordDeviceConnected(
        id: String,
        name: String,
        type: ConnectedDeviceType
    ): ConnectedDevice {
        var updatedDevice: ConnectedDevice? = null
        context.dataStore.edit { prefs ->
            val jsonStr = prefs[KEY_CONNECTED_DEVICES_JSON]
            val currentList = if (jsonStr.isNullOrBlank()) {
                mutableListOf()
            } else {
                try {
                    val jsonArray = org.json.JSONArray(jsonStr)
                    val list = mutableListOf<ConnectedDevice>()
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.optJSONObject(i)
                        if (obj != null) {
                            val dev = ConnectedDevice.fromJson(obj)
                            if (dev != null) list.add(dev)
                        }
                    }
                    list
                } catch (_: Exception) {
                    mutableListOf()
                }
            }

            val existingIndex = currentList.indexOfFirst { it.id == id }
            val now = System.currentTimeMillis()
            if (existingIndex != -1) {
                val existing = currentList[existingIndex]
                val updated = existing.copy(
                    name = if (name.isNotBlank()) name else existing.name,
                    type = type,
                    lastConnectedMs = now
                )
                currentList[existingIndex] = updated
                updatedDevice = updated
            } else {
                val newDevice = ConnectedDevice(
                    id = id,
                    name = if (name.isNotBlank()) name else type.displayName,
                    type = type,
                    lastConnectedMs = now,
                    actions = emptyList()
                )
                currentList.add(newDevice)
                updatedDevice = newDevice
            }

            val outputArray = org.json.JSONArray().apply {
                currentList.forEach { put(it.toJson()) }
            }
            prefs[KEY_CONNECTED_DEVICES_JSON] = outputArray.toString()
        }
        return updatedDevice ?: ConnectedDevice(id, name, type)
    }

    suspend fun updateDeviceActions(deviceId: String, actions: List<GestureAction>) {
        context.dataStore.edit { prefs ->
            val jsonStr = prefs[KEY_CONNECTED_DEVICES_JSON] ?: return@edit
            try {
                val jsonArray = org.json.JSONArray(jsonStr)
                val list = mutableListOf<ConnectedDevice>()
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.optJSONObject(i)
                    if (obj != null) {
                        val dev = ConnectedDevice.fromJson(obj)
                        if (dev != null) list.add(dev)
                    }
                }
                val idx = list.indexOfFirst { it.id == deviceId }
                if (idx != -1) {
                    list[idx] = list[idx].copy(actions = actions)
                    val outputArray = org.json.JSONArray().apply {
                        list.forEach { put(it.toJson()) }
                    }
                    prefs[KEY_CONNECTED_DEVICES_JSON] = outputArray.toString()
                }
            } catch (_: Exception) {}
        }
    }

    suspend fun removeConnectedDevice(deviceId: String) {
        context.dataStore.edit { prefs ->
            val jsonStr = prefs[KEY_CONNECTED_DEVICES_JSON] ?: return@edit
            try {
                val jsonArray = org.json.JSONArray(jsonStr)
                val list = mutableListOf<ConnectedDevice>()
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.optJSONObject(i)
                    if (obj != null) {
                        val dev = ConnectedDevice.fromJson(obj)
                        if (dev != null && dev.id != deviceId) list.add(dev)
                    }
                }
                val outputArray = org.json.JSONArray().apply {
                    list.forEach { put(it.toJson()) }
                }
                prefs[KEY_CONNECTED_DEVICES_JSON] = outputArray.toString()
            } catch (_: Exception) {}
        }
    }
}

fun parseAlbumCrossfeedMap(json: String): Map<String, Float> {
    if (json.isBlank()) return emptyMap()
    val map = mutableMapOf<String, Float>()
    try {
        val obj = org.json.JSONObject(json)
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            map[key] = obj.getDouble(key).toFloat()
        }
    } catch (_: Exception) {}
    return map
}

fun albumCrossfeedMapToJson(map: Map<String, Float>): String {
    val obj = org.json.JSONObject()
    for ((key, value) in map) {
        obj.put(key, value.toDouble())
    }
    return obj.toString()
}

