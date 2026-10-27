package com.travelingtunes.app.core.model

enum class CrossfeedMode(val displayName: String) {
    OFF("Off"),
    AUTO_DETECT("Auto (Recommend for Hard Stereo)"),
    ALWAYS_LOW("Low (10%)"),
    ALWAYS_MEDIUM("Medium (20%)"),
    ALWAYS_HIGH("High (30%)"),
    ALWAYS_STRONG("Strong (50%)"),
    FULL_MONO("Full Mono (100%)")
}

data class NormalizationSettings(
    val targetRms: Float = 0.15f,
    val maxPeak: Float = 0.98f,
    val maxGainBoost: Float = 4.0f,
    val fullScanEnabled: Boolean = false,
    val crossfeedMode: CrossfeedMode = CrossfeedMode.AUTO_DETECT
)

data class NormalizationSummary(
    val totalSongs: Int = 0,
    val analyzedSongs: Int = 0,
    val stereoAnalyzedSongs: Int = 0,
    val avgRms: Float = 0f,
    val peakLimitedCount: Int = 0,
    val minGain: Float = 1.0f,
    val maxGain: Float = 1.0f,
    val hardStereoCount: Int = 0
) {
    val isFullyAnalyzed: Boolean
        get() = totalSongs > 0 && analyzedSongs >= totalSongs && stereoAnalyzedSongs >= totalSongs
}
