package com.travelingtunes.app.core.model

enum class TextAlignmentOption(val displayName: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}

enum class TitleRowType(val displayName: String) {
    ARTIST("Artist"),
    SONG("Song Title"),
    ALBUM("Album")
}

enum class TitleVerticalAlignment(val displayName: String) {
    TITLE("Align to Title"),
    EDGES("Top & Bottom Edges");

    companion object {
        fun fromOrdinal(ordinal: Int): TitleVerticalAlignment {
            return entries.getOrNull(ordinal) ?: TITLE
        }
    }
}

enum class AutoCategory(val displayName: String) {
    QUEUE("Current Queue"),
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    GENRES("Genres"),
    FOLDERS("Folders")
}

enum class RadialMenuStyle(val displayName: String) {
    FAN("Fan"),
    LIST("List"),
    RADIAL("Radial Circle")
}

data class RadialMenuConfig(
    val actions: List<GestureAction> = emptyList(),
    val optionKeys: List<String?> = emptyList(),
    val style: RadialMenuStyle = RadialMenuStyle.FAN
)

enum class ArtScaleOption(val displayName: String) {
    FILL_SCREEN("Fill Screen"),
    ASPECT_FIT("Fit Screen")
}

enum class ArtAlignmentPortrait(val displayName: String) {
    TOP("Top"),
    MIDDLE("Middle"),
    BOTTOM("Bottom"),
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}

enum class ArtAlignmentLandscape(val displayName: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right"),
    TOP("Top"),
    MIDDLE("Middle"),
    BOTTOM("Bottom")
}

enum class ArtLayoutOption(val displayName: String) {
    OVERLAY("Behind Titles"),
    DOCKED("Docked (Displace Titles)");

    companion object {
        fun fromOrdinal(ordinal: Int): ArtLayoutOption {
            return entries.getOrNull(ordinal) ?: OVERLAY
        }
    }
}

enum class ArtColorPriority(val displayName: String) {
    CENTER("Center"),
    OUTER_EDGE("Outer Edge"),
    WHOLE("Whole Edge");

    companion object {
        fun fromOrdinal(ordinal: Int): ArtColorPriority {
            return entries.getOrNull(ordinal) ?: CENTER
        }
    }
}

enum class HudTypeOption(val value: Int, val displayName: String) {
    NONE(0, "None"),
    EDGE_HUD(1, "Edge Bar"),
    NUMBER(2, "Line"),
    BAR_VOLUME(3, "Bar Fill")
}

enum class ScrubHudTypeOption(val value: Int, val displayName: String) {
    NONE(0, "None"),
    EDGE_HUD(1, "Edge Bar"),
    POPUP(2, "Line"),
    BAR_PROGRESS(3, "Bar Fill")
}

data class DisplaySettings(
    val artistFontSize: Float = 50f,
    val songFontSize: Float = 70f,
    val albumFontSize: Float = 55f,
    val artistAlignment: TextAlignmentOption = TextAlignmentOption.LEFT,
    val songAlignment: TextAlignmentOption = TextAlignmentOption.CENTER,
    val albumAlignment: TextAlignmentOption = TextAlignmentOption.RIGHT,
    val minimumFontSize: Float = 35f,
    val titleShrinkInPortrait: Boolean = true,
    val titleShrinkLong: Boolean = true,
    val titleScrollLong: Boolean = false,
    val titleDropShadow: Boolean = false,
    val titleShadowBlur: Float = 6.0f,
    val titleShadowAlpha: Float = 0.60f,
    val titleShadowColor: Int = 0, // 0 = Auto
    val titleSolidShadow: Boolean = false,
    val titleSolidShadowBlur: Float = 10.0f,
    val titleSolidShadowAlpha: Float = 0.50f,
    val titleSolidShadowColor: Int = 0, // 0 = Auto
    val titleSolidShadowSize: Float = 10.0f, // Padding size around text bounds
    val titleStrokeText: Boolean = false,
    val titleStrokeThickness: Float = 3.0f,
    val titleStrokeColor: Int = 0, // 0 = Auto
    val titleStrokePlacement: String = "OUTER",
    val titleStrokeCorner: String = "ROUNDED",
    val titleAdvancedExpanded: Boolean = false,
    val showAlbumArt: Boolean = true,
    val albumArtColors: Boolean = true,
    val albumArtScale: ArtScaleOption = ArtScaleOption.FILL_SCREEN,
    val artAlignmentPortrait: ArtAlignmentPortrait = ArtAlignmentPortrait.MIDDLE,
    val artAlignmentLandscape: ArtAlignmentLandscape = ArtAlignmentLandscape.CENTER,
    val albumArtFade: Float = 1.0f,
    val albumArtSaturation: Float = 1.0f,
    val artDisplayLayout: ArtLayoutOption = ArtLayoutOption.OVERLAY,
    val stretchArt: Boolean = false,
    val echoArtEnabled: Boolean = false,
    val blurArtEnabled: Boolean = false,
    val blurArtRadius: Float = 24.0f,
    val echoArtCount: Int = 1,
    val echoFadeSpread: Float = 0.45f,
    val echoBaseAlpha: Float = 0.70f,
    val stretchBlendPoint: Float = 0.90f,
    val stretchBlendDistance: Float = 0.10f,
    val stretchSampleWidth: Int = 2,
    val stretchFadeEdge: Boolean = false,
    val blendPretreatment: Boolean = true,
    val matchArtColorPriority: ArtColorPriority = ArtColorPriority.CENTER,
    val adaptiveDockedArt: Boolean = false,
    val separateTouchZones: Boolean = false,
    val hudType: HudTypeOption = HudTypeOption.BAR_VOLUME,
    val scrubHudType: ScrubHudTypeOption = ScrubHudTypeOption.EDGE_HUD,
    val volumeAlwaysOn: Boolean = true,
    val showStatusBar: Boolean = false,
    val showActions: Boolean = true,
    val hudLineThickness: Float = 16f,
    val hudDropShadow: Boolean = false,
    val hudShadowBlur: Float = 8.0f,
    val hudShadowAlpha: Float = 0.50f,
    val hudShadowColor: Int = 0, // 0 = Auto
    val denoiseFilterMode: String = "OFF",
    val denoiseDampeningIntensity: Float = 0.7f,
    val artistFontKey: String = "DEFAULT",
    val songFontKey: String = "DEFAULT",
    val albumFontKey: String = "DEFAULT",
    val artistBold: Boolean = true,
    val artistItalic: Boolean = false,
    val artistUnderline: Boolean = false,
    val songBold: Boolean = true,
    val songItalic: Boolean = false,
    val songUnderline: Boolean = false,
    val albumBold: Boolean = false,
    val albumItalic: Boolean = false,
    val albumUnderline: Boolean = false,
    val keepScreenOn: Boolean = true,
    val immersiveMode: Boolean = true,
    val numEdgeRegions: Int = 3,
    val numArtEdgeRegions: Int = 3,
    val multiTouchWindowMs: Int = 70,
    val touchSlopDp: Float = 5.0f,
    val longPressThresholdMs: Long = 280L,
    val doubleTapTimeoutMs: Long = 220L,
    val bottomButtonSpaceDp: Float = 36.0f,
    val edgeButtonRadialMenu: Boolean = false,
    val longPressRadialMenus: Boolean = true,
    val titleOrder: List<TitleRowType> = listOf(TitleRowType.ARTIST, TitleRowType.SONG, TitleRowType.ALBUM),
    val titleVerticalAlignment: TitleVerticalAlignment = TitleVerticalAlignment.TITLE,
    val autoCategoryOrder: List<AutoCategory> = listOf(AutoCategory.QUEUE, AutoCategory.SONGS, AutoCategory.ALBUMS, AutoCategory.ARTISTS, AutoCategory.GENRES, AutoCategory.FOLDERS),
    val autoShowAlbumArt: Boolean = true,
    val autoAlbumStyleGrid: Boolean = true,
    val autoArtistStyleGrid: Boolean = false,
    val autoAutoplayOnConnect: Boolean = false,
    val autoVoiceSearch: Boolean = true,
    val autoSpeedVolumeEnabled: Boolean = false,
    val autoAmbientNoiseEnabled: Boolean = false,
    val autoDefaultVolume: Int = 50,
    val autoMinSpeedThreshold: Float = 15f,
    val autoSpeedVolumeRatio: Float = 1.0f,
    val autoSpeedUnit: String = "MPH",
    val drivingModeEnabled: Boolean = false,
    val autoEnableDrivingMode: Boolean = false,
    val pickerAlphabetBarOnLeft: Boolean = false,
    val miniPlayerActionButtonOrder: List<GestureAction> = listOf(
        GestureAction.PLAY_CURRENT_ALBUM,
        GestureAction.PLAY_CURRENT_ARTIST,
        GestureAction.PLAY_PAUSE,
        GestureAction.NEXT,
        GestureAction.PREVIOUS,
        GestureAction.TOGGLE_SHUFFLE,
        GestureAction.TOGGLE_REPEAT,
        GestureAction.SHUFFLE_ALL_SONGS
    ),
    val autoActionButtonOrder: List<GestureAction> = listOf(
        GestureAction.PLAY_CURRENT_ALBUM,
        GestureAction.PLAY_CURRENT_ARTIST,
        GestureAction.PLAY_PAUSE,
        GestureAction.NEXT,
        GestureAction.PREVIOUS,
        GestureAction.TOGGLE_SHUFFLE,
        GestureAction.TOGGLE_REPEAT,
        GestureAction.SHUFFLE_ALL_SONGS
    ),
    val autoSafeZoneRatio: Float = 0.76f,
    val autoMapsSafeZoneRatio: Float = 0.63f,
    val autoArtPaddingMode: String = "FILL",
    val autoAdaptiveScaling: Boolean = true,
    val autoPanelFallbackMode: AutoPanelFallbackMode = AutoPanelFallbackMode.ADAPTIVE_AUTO_DETECT,
    val learnedMapsViewFingerprint: AutoViewFingerprint? = null,
    val learnedStandardViewFingerprint: AutoViewFingerprint? = null,
    val artCacheMode: ArtCacheMode = ArtCacheMode.BALANCED,
    val autoPurgeArtworkCache: Boolean = true,
    val artCacheQuotaMb: Int = 50
) {
    val stretchBlendSpan: Float get() = stretchBlendPoint

    fun isEffectiveDocked(isCramped: Boolean): Boolean {
        return artDisplayLayout == ArtLayoutOption.DOCKED && !(adaptiveDockedArt && isCramped)
    }
}

enum class AutoPanelFallbackMode(val displayName: String, val description: String) {
    ADAPTIVE_AUTO_DETECT("Adaptive Auto-Detect", "Automatically detects split view vs full screen using multi-signal analysis"),
    FORCE_MAPS_SUGGESTIONS_63("Force Split with Suggestions (63%)", "Forces 63% scale & bottom-center positioning for split-screen with maps"),
    FORCE_STANDARD_SPLIT_76("Force Standard Split View (76%)", "Forces 76% scale & center positioning for standard split-screen"),
    FORCE_FULL_SCREEN_100("Force Full Screen Mode (100%)", "Forces 100% full scale for widescreen displays")
}

enum class ArtCacheMode(val displayName: String, val description: String) {
    BALANCED("Balanced Hybrid", "Pre-caches active queue & purges old cache when quota is reached"),
    BATTERY_SAVER("Battery Saver", "Aggressively pre-caches artwork to minimize CPU/battery draw"),
    STORAGE_SAVER("Storage Saver", "Generates canvas effects on-the-fly to minimize disk usage")
}
