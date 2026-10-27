package com.travelingtunes.app.core.datastore

import com.travelingtunes.app.core.model.DisplaySettings
import com.travelingtunes.app.core.model.GestureBinding
import com.travelingtunes.app.core.model.GestureTrigger
import com.travelingtunes.app.core.model.Profile
import com.travelingtunes.app.core.model.ThemeSettings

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
        version: Int = 1
    ): String {
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"version\": $version,\n")
        sb.append("  \"timestamp\": ${System.currentTimeMillis()},\n")

        // Profiles
        sb.append("  \"activeProfileId\": \"$activeProfileId\",\n")
        sb.append("  \"profiles\": ${Profile.listToJson(profiles)},\n")

        // Display Settings
        sb.append("  \"displaySettings\": {\n")
        sb.append("    \"artistFontSize\": ${display.artistFontSize},\n")
        sb.append("    \"songFontSize\": ${display.songFontSize},\n")
        sb.append("    \"albumFontSize\": ${display.albumFontSize},\n")
        sb.append("    \"artistAlignment\": \"${display.artistAlignment.name}\",\n")
        sb.append("    \"songAlignment\": \"${display.songAlignment.name}\",\n")
        sb.append("    \"albumAlignment\": \"${display.albumAlignment.name}\",\n")
        sb.append("    \"minimumFontSize\": ${display.minimumFontSize},\n")
        sb.append("    \"titleShrinkInPortrait\": ${display.titleShrinkInPortrait},\n")
        sb.append("    \"titleShrinkLong\": ${display.titleShrinkLong},\n")
        sb.append("    \"titleScrollLong\": ${display.titleScrollLong},\n")
        sb.append("    \"titleDropShadow\": ${display.titleDropShadow},\n")
        sb.append("    \"titleShadowBlur\": ${display.titleShadowBlur},\n")
        sb.append("    \"titleShadowAlpha\": ${display.titleShadowAlpha},\n")
        sb.append("    \"titleShadowColor\": ${display.titleShadowColor},\n")
        sb.append("    \"titleSolidShadow\": ${display.titleSolidShadow},\n")
        sb.append("    \"titleSolidShadowBlur\": ${display.titleSolidShadowBlur},\n")
        sb.append("    \"titleSolidShadowAlpha\": ${display.titleSolidShadowAlpha},\n")
        sb.append("    \"titleSolidShadowColor\": ${display.titleSolidShadowColor},\n")
        sb.append("    \"titleSolidShadowSize\": ${display.titleSolidShadowSize},\n")
        sb.append("    \"titleStrokeText\": ${display.titleStrokeText},\n")
        sb.append("    \"titleStrokeThickness\": ${display.titleStrokeThickness},\n")
        sb.append("    \"titleStrokeColor\": ${display.titleStrokeColor},\n")
        sb.append("    \"titleStrokePlacement\": \"${display.titleStrokePlacement}\",\n")
        sb.append("    \"titleStrokeCorner\": \"${display.titleStrokeCorner}\",\n")
        sb.append("    \"showAlbumArt\": ${display.showAlbumArt},\n")
        sb.append("    \"albumArtColors\": ${display.albumArtColors},\n")
        sb.append("    \"albumArtScale\": \"${display.albumArtScale.name}\",\n")
        sb.append("    \"artAlignmentPortrait\": \"${display.artAlignmentPortrait.name}\",\n")
        sb.append("    \"artAlignmentLandscape\": \"${display.artAlignmentLandscape.name}\",\n")
        sb.append("    \"albumArtFade\": ${display.albumArtFade},\n")
        sb.append("    \"albumArtSaturation\": ${display.albumArtSaturation},\n")
        sb.append("    \"artDisplayLayout\": \"${display.artDisplayLayout.name}\",\n")
        sb.append("    \"stretchArt\": ${display.stretchArt},\n")
        sb.append("    \"echoArtEnabled\": ${display.echoArtEnabled},\n")
        sb.append("    \"blurArtEnabled\": ${display.blurArtEnabled},\n")
        sb.append("    \"blurArtRadius\": ${display.blurArtRadius},\n")
        sb.append("    \"echoArtCount\": ${display.echoArtCount},\n")
        sb.append("    \"echoFadeSpread\": ${display.echoFadeSpread},\n")
        sb.append("    \"echoBaseAlpha\": ${display.echoBaseAlpha},\n")
        sb.append("    \"stretchBlendPoint\": ${display.stretchBlendPoint},\n")
        sb.append("    \"stretchBlendDistance\": ${display.stretchBlendDistance},\n")
        sb.append("    \"stretchSampleWidth\": ${display.stretchSampleWidth},\n")
        sb.append("    \"stretchFadeEdge\": ${display.stretchFadeEdge},\n")
        sb.append("    \"blendPretreatment\": ${display.blendPretreatment},\n")
        sb.append("    \"matchArtColorPriority\": \"${display.matchArtColorPriority.name}\",\n")
        sb.append("    \"adaptiveDockedArt\": ${display.adaptiveDockedArt},\n")
        sb.append("    \"separateTouchZones\": ${display.separateTouchZones},\n")
        sb.append("    \"hudType\": \"${display.hudType.name}\",\n")
        sb.append("    \"scrubHudType\": \"${display.scrubHudType.name}\",\n")
        sb.append("    \"volumeAlwaysOn\": ${display.volumeAlwaysOn},\n")
        sb.append("    \"showStatusBar\": ${display.showStatusBar},\n")
        sb.append("    \"showActions\": ${display.showActions},\n")
        sb.append("    \"hudLineThickness\": ${display.hudLineThickness},\n")
        sb.append("    \"hudDropShadow\": ${display.hudDropShadow},\n")
        sb.append("    \"hudShadowBlur\": ${display.hudShadowBlur},\n")
        sb.append("    \"hudShadowAlpha\": ${display.hudShadowAlpha},\n")
        sb.append("    \"hudShadowColor\": ${display.hudShadowColor},\n")
        sb.append("    \"artistFontKey\": \"${display.artistFontKey}\",\n")
        sb.append("    \"songFontKey\": \"${display.songFontKey}\",\n")
        sb.append("    \"albumFontKey\": \"${display.albumFontKey}\",\n")
        sb.append("    \"artistBold\": ${display.artistBold},\n")
        sb.append("    \"artistItalic\": ${display.artistItalic},\n")
        sb.append("    \"artistUnderline\": ${display.artistUnderline},\n")
        sb.append("    \"songBold\": ${display.songBold},\n")
        sb.append("    \"songItalic\": ${display.songItalic},\n")
        sb.append("    \"songUnderline\": ${display.songUnderline},\n")
        sb.append("    \"albumBold\": ${display.albumBold},\n")
        sb.append("    \"albumItalic\": ${display.albumItalic},\n")
        sb.append("    \"albumUnderline\": ${display.albumUnderline},\n")
        sb.append("    \"keepScreenOn\": ${display.keepScreenOn},\n")
        sb.append("    \"immersiveMode\": ${display.immersiveMode},\n")
        sb.append("    \"numEdgeRegions\": ${display.numEdgeRegions},\n")
        sb.append("    \"numArtEdgeRegions\": ${display.numArtEdgeRegions},\n")
        sb.append("    \"titleOrder\": \"${display.titleOrder.joinToString(",") { it.name }}\",\n")
        sb.append("    \"autoCategoryOrder\": \"${display.autoCategoryOrder.joinToString(",") { it.name }}\",\n")
        sb.append("    \"autoShowAlbumArt\": ${display.autoShowAlbumArt},\n")
        sb.append("    \"autoSafeZoneRatio\": ${display.autoSafeZoneRatio},\n")
        sb.append("    \"autoArtPaddingMode\": \"${display.autoArtPaddingMode}\",\n")
        sb.append("    \"autoAdaptiveScaling\": ${display.autoAdaptiveScaling},\n")
        sb.append("    \"autoAlbumStyleGrid\": ${display.autoAlbumStyleGrid},\n")
        sb.append("    \"autoArtistStyleGrid\": ${display.autoArtistStyleGrid},\n")
        sb.append("    \"autoAutoplayOnConnect\": ${display.autoAutoplayOnConnect},\n")
        sb.append("    \"autoVoiceSearch\": ${display.autoVoiceSearch},\n")
        sb.append("    \"autoSpeedVolumeEnabled\": ${display.autoSpeedVolumeEnabled},\n")
        sb.append("    \"autoAmbientNoiseEnabled\": ${display.autoAmbientNoiseEnabled},\n")
        sb.append("    \"autoDefaultVolume\": ${display.autoDefaultVolume},\n")
        sb.append("    \"autoMinSpeedThreshold\": ${display.autoMinSpeedThreshold},\n")
        sb.append("    \"autoSpeedVolumeRatio\": ${display.autoSpeedVolumeRatio},\n")
        sb.append("    \"autoSpeedUnit\": \"${display.autoSpeedUnit}\",\n")
        sb.append("    \"drivingModeEnabled\": ${display.drivingModeEnabled},\n")
        sb.append("    \"autoEnableDrivingMode\": ${display.autoEnableDrivingMode},\n")
        sb.append("    \"pickerAlphabetBarOnLeft\": ${display.pickerAlphabetBarOnLeft},\n")
        sb.append("    \"miniPlayerActionButtonOrder\": \"${display.miniPlayerActionButtonOrder.joinToString(",") { it.name }}\",\n")
        sb.append("    \"autoActionButtonOrder\": \"${display.autoActionButtonOrder.joinToString(",") { it.name }}\"\n")
        sb.append("  },\n")

        // Theme Settings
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
        sb.append("  },\n")

        // Gestures
        sb.append("  \"gestureBindings\": {\n")
        val bindingsList = bindings.entries.toList()
        bindingsList.forEachIndexed { index, (trigger, binding) ->
            val comma = if (index < bindingsList.size - 1) "," else ""
            sb.append("    \"${trigger.key}\": { \"action\": \"${binding.action.name}\", \"isContinuous\": ${binding.isContinuous}, \"artAction\": \"${binding.artAction.name}\", \"titleAction\": \"${binding.titleAction.name}\" }$comma\n")
        }
        sb.append("  },\n")

        // Other Flags
        sb.append("  \"gpsVolumeEnabled\": $gpsVolume,\n")
        sb.append("  \"gpsSensitivity\": $gpsSens,\n")
        sb.append("  \"autoRescan\": $autoRescan")

        // Dynamic rawPreferences
        if (rawPreferences.isNotEmpty()) {
            sb.append(",\n  \"rawPreferences\": {\n")
            val rawEntries = rawPreferences.entries.toList()
            rawEntries.forEachIndexed { index, (k, v) ->
                val comma = if (index < rawEntries.size - 1) "," else ""
                val formattedVal = if (v is String) "\"$v\"" else v.toString()
                sb.append("    \"$k\": $formattedVal$comma\n")
            }
            sb.append("  }\n")
        } else {
            sb.append("\n")
        }

        sb.append("}")
        return sb.toString()
    }
}
