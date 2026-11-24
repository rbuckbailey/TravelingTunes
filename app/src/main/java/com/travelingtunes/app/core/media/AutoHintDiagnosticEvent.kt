package com.travelingtunes.app.core.media

import com.travelingtunes.app.core.media.ArtAlignmentPosition
import com.travelingtunes.app.core.media.AutoPanelType

data class AutoHintDiagnosticEvent(
    val id: Long,
    val isSessionInitial: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis(),
    val relativeOffsetMs: Long = 0L,
    var durationMs: Long? = null,
    val controllerPkg: String = "",
    val rawHintsMap: Map<String, String> = emptyMap(),
    val extractedSizeHintPx: Int = -1,
    val extractedMapsSuggestions: Boolean = false,
    val displayWidth: Int = 0,
    val displayHeight: Int = 0,
    val resolvedPanelType: AutoPanelType = AutoPanelType.SMALL_PORTRAIT_MAPS,
    val resolvedSafeZoneRatio: Float = 0.63f,
    val resolvedAlignment: ArtAlignmentPosition = ArtAlignmentPosition.BOTTOM_CENTER,
    val decisionReason: String = "",
    val generatedArtUri: String? = null
)
