package com.travelingtunes.app.core.datastore

import com.travelingtunes.app.core.model.DisplaySettings
import com.travelingtunes.app.core.model.GestureBinding
import com.travelingtunes.app.core.model.GestureTrigger
import com.travelingtunes.app.core.model.Profile
import com.travelingtunes.app.core.model.ThemeSettings

enum class BackupCategory(val displayName: String, val description: String) {
    PROFILES("Profiles & Inheritance", "Profiles, active profile stack, and profile overrides"),
    DISPLAY("Display & Typography", "Font sizes, alignments, text scrolling, and vertical alignment"),
    ARTWORK("Artwork & Layout", "Album art display layout, colors, scale, and pretreatments"),
    HUD_EDGE("HUD & Edge Region Setup", "HUD style, thickness, edge region slots, and radial fan menus"),
    THEMES("Themes & Colors", "Color themes, custom RGB text/BG colors, night mode, glass effects"),
    GESTURES("Gestures & Controls", "Swipe, tap, button, keyboard, and radial gesture action assignments"),
    AUDIO_AUTO("Audio & Auto Mode", "Auto-speed volume, ambient noise, safe zones, and driving mode")
}

object SettingsBackupHelper {
    fun exportToJson(
        display: DisplaySettings,
        theme: ThemeSettings,
        bindings: Map<GestureTrigger, GestureBinding>,
        gpsVolume: Boolean,
        gpsSens: Float,
        autoRescan: Boolean,
        profiles: List<Profile> = listOf(Profile.DEFAULT, Profile.TRAVELING, Profile.DOCKED, Profile.UNDOCKED),
        activeProfileId: String = Profile.DEFAULT_ID,
        rawPreferences: Map<String, Any> = emptyMap(),
        categories: Set<BackupCategory> = BackupCategory.entries.toSet(),
        version: Int = 1
    ): String {
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"version\": $version,\n")
        sb.append("  \"timestamp\": ${System.currentTimeMillis()}")

        // Profiles
        if (BackupCategory.PROFILES in categories) {
            sb.append(",\n")
            sb.append("  \"activeProfileId\": \"$activeProfileId\",\n")
            sb.append("  \"profiles\": ${Profile.listToJson(profiles)}")
        }

        // Display Settings
        val hasDisplayCategory = categories.any { it in setOf(BackupCategory.DISPLAY, BackupCategory.ARTWORK, BackupCategory.HUD_EDGE, BackupCategory.AUDIO_AUTO) }
        if (hasDisplayCategory) {
            sb.append(",\n")
            sb.append("  \"displaySettings\": {\n")
            val displayLines = mutableListOf<String>()

            if (BackupCategory.DISPLAY in categories) {
                displayLines.add("    \"artistFontSize\": ${display.artistFontSize}")
                displayLines.add("    \"songFontSize\": ${display.songFontSize}")
                displayLines.add("    \"albumFontSize\": ${display.albumFontSize}")
                displayLines.add("    \"artistAlignment\": \"${display.artistAlignment.name}\"")
                displayLines.add("    \"songAlignment\": \"${display.songAlignment.name}\"")
                displayLines.add("    \"albumAlignment\": \"${display.albumAlignment.name}\"")
                displayLines.add("    \"minimumFontSize\": ${display.minimumFontSize}")
                displayLines.add("    \"titleShrinkInPortrait\": ${display.titleShrinkInPortrait}")
                displayLines.add("    \"titleShrinkLong\": ${display.titleShrinkLong}")
                displayLines.add("    \"titleScrollLong\": ${display.titleScrollLong}")
                displayLines.add("    \"titleDropShadow\": ${display.titleDropShadow}")
                displayLines.add("    \"titleShadowBlur\": ${display.titleShadowBlur}")
                displayLines.add("    \"titleShadowAlpha\": ${display.titleShadowAlpha}")
                displayLines.add("    \"titleShadowColor\": ${display.titleShadowColor}")
                displayLines.add("    \"titleSolidShadow\": ${display.titleSolidShadow}")
                displayLines.add("    \"titleSolidShadowBlur\": ${display.titleSolidShadowBlur}")
                displayLines.add("    \"titleSolidShadowAlpha\": ${display.titleSolidShadowAlpha}")
                displayLines.add("    \"titleSolidShadowColor\": ${display.titleSolidShadowColor}")
                displayLines.add("    \"titleSolidShadowSize\": ${display.titleSolidShadowSize}")
                displayLines.add("    \"titleStrokeText\": ${display.titleStrokeText}")
                displayLines.add("    \"titleStrokeThickness\": ${display.titleStrokeThickness}")
                displayLines.add("    \"titleStrokeColor\": ${display.titleStrokeColor}")
                displayLines.add("    \"titleStrokePlacement\": \"${display.titleStrokePlacement}\"")
                displayLines.add("    \"titleStrokeCorner\": \"${display.titleStrokeCorner}\"")
                displayLines.add("    \"titleVerticalAlignment\": \"${display.titleVerticalAlignment.name}\"")
                displayLines.add("    \"artistFontKey\": \"${display.artistFontKey}\"")
                displayLines.add("    \"songFontKey\": \"${display.songFontKey}\"")
                displayLines.add("    \"albumFontKey\": \"${display.albumFontKey}\"")
                displayLines.add("    \"artistBold\": ${display.artistBold}")
                displayLines.add("    \"artistItalic\": ${display.artistItalic}")
                displayLines.add("    \"artistUnderline\": ${display.artistUnderline}")
                displayLines.add("    \"songBold\": ${display.songBold}")
                displayLines.add("    \"songItalic\": ${display.songItalic}")
                displayLines.add("    \"songUnderline\": ${display.songUnderline}")
                displayLines.add("    \"albumBold\": ${display.albumBold}")
                displayLines.add("    \"albumItalic\": ${display.albumItalic}")
                displayLines.add("    \"albumUnderline\": ${display.albumUnderline}")
                displayLines.add("    \"keepScreenOn\": ${display.keepScreenOn}")
                displayLines.add("    \"immersiveMode\": ${display.immersiveMode}")
                displayLines.add("    \"titleOrder\": \"${display.titleOrder.joinToString(",") { it.name }}\"")
            }

            if (BackupCategory.ARTWORK in categories) {
                displayLines.add("    \"showAlbumArt\": ${display.showAlbumArt}")
                displayLines.add("    \"albumArtColors\": ${display.albumArtColors}")
                displayLines.add("    \"albumArtScale\": \"${display.albumArtScale.name}\"")
                displayLines.add("    \"artAlignmentPortrait\": \"${display.artAlignmentPortrait.name}\"")
                displayLines.add("    \"artAlignmentLandscape\": \"${display.artAlignmentLandscape.name}\"")
                displayLines.add("    \"albumArtFade\": ${display.albumArtFade}")
                displayLines.add("    \"albumArtSaturation\": ${display.albumArtSaturation}")
                displayLines.add("    \"artDisplayLayout\": \"${display.artDisplayLayout.name}\"")
                displayLines.add("    \"stretchArt\": ${display.stretchArt}")
                displayLines.add("    \"echoArtEnabled\": ${display.echoArtEnabled}")
                displayLines.add("    \"blurArtEnabled\": ${display.blurArtEnabled}")
                displayLines.add("    \"blurArtRadius\": ${display.blurArtRadius}")
                displayLines.add("    \"echoArtCount\": ${display.echoArtCount}")
                displayLines.add("    \"echoFadeSpread\": ${display.echoFadeSpread}")
                displayLines.add("    \"echoBaseAlpha\": ${display.echoBaseAlpha}")
                displayLines.add("    \"stretchBlendPoint\": ${display.stretchBlendPoint}")
                displayLines.add("    \"stretchBlendDistance\": ${display.stretchBlendDistance}")
                displayLines.add("    \"stretchSampleWidth\": ${display.stretchSampleWidth}")
                displayLines.add("    \"stretchFadeEdge\": ${display.stretchFadeEdge}")
                displayLines.add("    \"blendPretreatment\": ${display.blendPretreatment}")
                displayLines.add("    \"matchArtColorPriority\": \"${display.matchArtColorPriority.name}\"")
                displayLines.add("    \"adaptiveDockedArt\": ${display.adaptiveDockedArt}")
                displayLines.add("    \"separateTouchZones\": ${display.separateTouchZones}")
            }

            if (BackupCategory.HUD_EDGE in categories) {
                displayLines.add("    \"edgeButtonRadialMenu\": ${display.edgeButtonRadialMenu}")
                displayLines.add("    \"hudType\": \"${display.hudType.name}\"")
                displayLines.add("    \"scrubHudType\": \"${display.scrubHudType.name}\"")
                displayLines.add("    \"volumeAlwaysOn\": ${display.volumeAlwaysOn}")
                displayLines.add("    \"showStatusBar\": ${display.showStatusBar}")
                displayLines.add("    \"showActions\": ${display.showActions}")
                displayLines.add("    \"hudLineThickness\": ${display.hudLineThickness}")
                displayLines.add("    \"hudDropShadow\": ${display.hudDropShadow}")
                displayLines.add("    \"hudShadowBlur\": ${display.hudShadowBlur}")
                displayLines.add("    \"hudShadowAlpha\": ${display.hudShadowAlpha}")
                displayLines.add("    \"hudShadowColor\": ${display.hudShadowColor}")
                displayLines.add("    \"numEdgeRegions\": ${display.numEdgeRegions}")
                displayLines.add("    \"numArtEdgeRegions\": ${display.numArtEdgeRegions}")
            }

            if (BackupCategory.AUDIO_AUTO in categories) {
                displayLines.add("    \"autoCategoryOrder\": \"${display.autoCategoryOrder.joinToString(",") { it.name }}\"")
                displayLines.add("    \"autoShowAlbumArt\": ${display.autoShowAlbumArt}")
                displayLines.add("    \"autoSafeZoneRatio\": ${display.autoSafeZoneRatio}")
                displayLines.add("    \"autoMapsSafeZoneRatio\": ${display.autoMapsSafeZoneRatio}")
                displayLines.add("    \"autoArtPaddingMode\": \"${display.autoArtPaddingMode}\"")
                displayLines.add("    \"autoAdaptiveScaling\": ${display.autoAdaptiveScaling}")
                displayLines.add("    \"autoAlbumStyleGrid\": ${display.autoAlbumStyleGrid}")
                displayLines.add("    \"autoArtistStyleGrid\": ${display.autoArtistStyleGrid}")
                displayLines.add("    \"autoAutoplayOnConnect\": ${display.autoAutoplayOnConnect}")
                displayLines.add("    \"autoVoiceSearch\": ${display.autoVoiceSearch}")
                displayLines.add("    \"autoSpeedVolumeEnabled\": ${display.autoSpeedVolumeEnabled}")
                displayLines.add("    \"autoAmbientNoiseEnabled\": ${display.autoAmbientNoiseEnabled}")
                displayLines.add("    \"autoDefaultVolume\": ${display.autoDefaultVolume}")
                displayLines.add("    \"autoMinSpeedThreshold\": ${display.autoMinSpeedThreshold}")
                displayLines.add("    \"autoSpeedVolumeRatio\": ${display.autoSpeedVolumeRatio}")
                displayLines.add("    \"autoSpeedUnit\": \"${display.autoSpeedUnit}\"")
                displayLines.add("    \"drivingModeEnabled\": ${display.drivingModeEnabled}")
                displayLines.add("    \"autoEnableDrivingMode\": ${display.autoEnableDrivingMode}")
                displayLines.add("    \"pickerAlphabetBarOnLeft\": ${display.pickerAlphabetBarOnLeft}")
                displayLines.add("    \"miniPlayerActionButtonOrder\": \"${display.miniPlayerActionButtonOrder.joinToString(",") { it.name }}\"")
                displayLines.add("    \"autoActionButtonOrder\": \"${display.autoActionButtonOrder.joinToString(",") { it.name }}\"")
            }

            sb.append(displayLines.joinToString(",\n"))
            sb.append("\n  }")
        }

        // Theme Settings
        if (BackupCategory.THEMES in categories) {
            sb.append(",\n")
            sb.append("  \"themeSettings\": {\n")
            sb.append("    \"currentThemeName\": \"${theme.currentThemeName}\",\n")
            sb.append("    \"customTextRed\": ${theme.customTextRed},\n")
            sb.append("    \"customTextGreen\": ${theme.customTextGreen},\n")
            sb.append("    \"customTextBlue\": ${theme.customTextBlue},\n")
            sb.append("    \"customSongTitleRed\": ${theme.customSongTitleRed},\n")
            sb.append("    \"customSongTitleGreen\": ${theme.customSongTitleGreen},\n")
            sb.append("    \"customSongTitleBlue\": ${theme.customSongTitleBlue},\n")
            sb.append("    \"customArtistTitleRed\": ${theme.customArtistTitleRed},\n")
            sb.append("    \"customArtistTitleGreen\": ${theme.customArtistTitleGreen},\n")
            sb.append("    \"customArtistTitleBlue\": ${theme.customArtistTitleBlue},\n")
            sb.append("    \"customAlbumTitleRed\": ${theme.customAlbumTitleRed},\n")
            sb.append("    \"customAlbumTitleGreen\": ${theme.customAlbumTitleGreen},\n")
            sb.append("    \"customAlbumTitleBlue\": ${theme.customAlbumTitleBlue},\n")
            sb.append("    \"customBGRed\": ${theme.customBGRed},\n")
            sb.append("    \"customBGGreen\": ${theme.customBGGreen},\n")
            sb.append("    \"customBGBlue\": ${theme.customBGBlue},\n")
            sb.append("    \"dimAtNight\": ${theme.dimAtNight},\n")
            sb.append("    \"invertAtNight\": ${theme.invertAtNight},\n")
            sb.append("    \"sunRiseHour\": ${theme.sunRiseHour},\n")
            sb.append("    \"sunSetHour\": ${theme.sunSetHour},\n")
            sb.append("    \"isRounded\": ${theme.isRounded},\n")
            sb.append("    \"isGlass\": ${theme.isGlass}\n")
            sb.append("  }")
        }

        // Gestures
        if (BackupCategory.GESTURES in categories) {
            sb.append(",\n")
            sb.append("  \"gestureBindings\": {\n")
            val bindingsList = bindings.entries.toList()
            bindingsList.forEachIndexed { index, (trigger, binding) ->
                val comma = if (index < bindingsList.size - 1) "," else ""
                sb.append("    \"${trigger.key}\": { \"action\": \"${binding.action.name}\", \"isContinuous\": ${binding.isContinuous}, \"artAction\": \"${binding.artAction.name}\", \"titleAction\": \"${binding.titleAction.name}\" }$comma\n")
            }
            sb.append("  }")
        }

        // Other Flags
        if (BackupCategory.AUDIO_AUTO in categories) {
            sb.append(",\n")
            sb.append("  \"gpsVolumeEnabled\": $gpsVolume,\n")
            sb.append("  \"gpsSensitivity\": $gpsSens,\n")
            sb.append("  \"autoRescan\": $autoRescan")
        }

        // Dynamic rawPreferences
        if (rawPreferences.isNotEmpty()) {
            sb.append(",\n  \"rawPreferences\": {\n")
            val rawEntries = rawPreferences.entries.toList()
            rawEntries.forEachIndexed { index, (k, v) ->
                val comma = if (index < rawEntries.size - 1) "," else ""
                val formattedVal = if (v is String) "\"$v\"" else v.toString()
                sb.append("    \"$k\": $formattedVal$comma\n")
            }
            sb.append("  }")
        }

        sb.append("\n}")
        return sb.toString()
    }
}
