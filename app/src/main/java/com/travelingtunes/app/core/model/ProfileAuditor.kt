package com.travelingtunes.app.core.model

data class AuditRedundantOverride(
    val profileId: String,
    val profileName: String,
    val key: String,
    val value: String,
    val parentProfileName: String,
    val reason: String
)

data class AuditHoistCandidate(
    val parentProfileId: String,
    val parentProfileName: String,
    val key: String,
    val value: String,
    val childProfileNames: List<String>
)

data class AuditDeprecatedKey(
    val profileId: String,
    val profileName: String,
    val key: String,
    val value: String
)

data class AuditConflict(
    val profileId: String,
    val profileName: String,
    val title: String,
    val description: String
)

data class AuditFlattenSuggestion(
    val profileId: String,
    val profileName: String,
    val overrideCount: Int,
    val parentName: String,
    val reason: String
)

data class ProfileAuditResult(
    val redundantOverrides: List<AuditRedundantOverride> = emptyList(),
    val hoistCandidates: List<AuditHoistCandidate> = emptyList(),
    val deprecatedKeys: List<AuditDeprecatedKey> = emptyList(),
    val conflicts: List<AuditConflict> = emptyList(),
    val flattenSuggestions: List<AuditFlattenSuggestion> = emptyList()
) {
    val totalIssueCount: Int
        get() = redundantOverrides.size + hoistCandidates.size + deprecatedKeys.size + conflicts.size + flattenSuggestions.size

    val hasIssues: Boolean
        get() = totalIssueCount > 0
}

object ProfileAuditor {

    // Active registered setting keys across the app
    private val KNOWN_VALID_KEYS = setOf(
        "artDisplayLayout", "ART_artDisplayLayout", "DISPLAY_artDisplayLayout",
        "separateTouchZones", "DISPLAY_separateTouchZones",
        "artScaleOption", "ART_artScaleOption", "DISPLAY_artScaleOption",
        "adaptiveDockedArt", "DISPLAY_adaptiveDockedArt",
        "artAlignmentLandscape", "DISPLAY_artAlignmentLandscape",
        "artAlignmentPortrait", "DISPLAY_artAlignmentPortrait",
        "autoSafeZoneRatio", "AUTO_autoSafeZoneRatio",
        "autoMapsSafeZoneRatio", "AUTO_autoMapsSafeZoneRatio",
        "autoAdaptiveScaling", "AUTO_autoAdaptiveScaling",
        "autoArtPaddingMode", "AUTO_autoArtPaddingMode",
        "autoEnableDrivingMode", "AUTO_autoEnableDrivingMode",
        "autoSpeedVolumeEnabled", "AUTO_autoSpeedVolumeEnabled",
        "autoAmbientNoiseEnabled", "AUTO_autoAmbientNoiseEnabled",
        "autoDefaultVolume", "AUTO_autoDefaultVolume",
        "autoMinSpeedThreshold", "AUTO_autoMinSpeedThreshold",
        "autoSpeedVolumeRatio", "AUTO_autoSpeedVolumeRatio",
        "autoSpeedUnit", "AUTO_autoSpeedUnit",
        "gpsVolume", "LIBRARY_gpsVolume",
        "drivingModeEnabled", "AUTO_drivingMode",
        "speedVolume", "AUTO_speedVolume",
        "ambientNoise", "AUTO_ambientNoise",
        "showAlbumArt", "DISPLAY_showAlbumArt",
        "matchArtColorPrimary", "DISPLAY_matchArtColorPrimary",
        "matchArtColorSecondary", "DISPLAY_matchArtColorSecondary",
        "numEdgeRegions", "DISPLAY_numEdgeRegions",
        "numArtEdgeRegions", "DISPLAY_numArtEdgeRegions",
        "hudType", "HUD_hudType",
        "scrubHudType", "HUD_scrubHudType",
        "keepScreenOn", "DISPLAY_keepScreenOn",
        "immersiveMode", "DISPLAY_immersiveMode",
        "echoArtCount", "DISPLAY_echoArtCount",
        "stretchBlendPoint", "DISPLAY_stretchBlendPoint"
    )

    fun runAudit(allProfiles: List<Profile>): ProfileAuditResult {
        val redundant = mutableListOf<AuditRedundantOverride>()
        val hoistList = mutableListOf<AuditHoistCandidate>()
        val deprecated = mutableListOf<AuditDeprecatedKey>()
        val conflicts = mutableListOf<AuditConflict>()
        val flattenList = mutableListOf<AuditFlattenSuggestion>()

        val profileMap = allProfiles.associateBy { it.id }

        for (profile in allProfiles) {
            val parentId = profile.parentId ?: if (profile.id != Profile.DEFAULT_ID) Profile.DEFAULT_ID else null
            val parent = if (parentId != null) profileMap[parentId] else null

            // 1. Scan for Deprecated / Unknown Keys
            for ((k, v) in profile.overrides) {
                if (!KNOWN_VALID_KEYS.contains(k) && !k.startsWith("GESTURE_") && !k.startsWith("RADIAL_")) {
                    deprecated.add(AuditDeprecatedKey(profile.id, profile.name, k, v))
                }
            }

            // 2. Scan for Parent-Child Redundant Overrides
            if (parent != null) {
                for ((k, v) in profile.overrides) {
                    val parentVal = parent.getEffectiveOverride(k, allProfiles)
                    if (parentVal == v) {
                        redundant.add(
                            AuditRedundantOverride(
                                profileId = profile.id,
                                profileName = profile.name,
                                key = k,
                                value = v,
                                parentProfileName = parent.name,
                                reason = "Identical to value in parent '${parent.name}'"
                            )
                        )
                    }
                }
            }

            // 3. Scan for Flattening Opportunities
            if (parent != null && profile.overrides.size >= 6) {
                val inheritedCount = parent.overrides.size
                val overrideCount = profile.overrides.size
                if (overrideCount > inheritedCount) {
                    flattenList.add(
                        AuditFlattenSuggestion(
                            profileId = profile.id,
                            profileName = profile.name,
                            overrideCount = overrideCount,
                            parentName = parent.name,
                            reason = "Overrides $overrideCount settings independently. Flattening into a standalone profile will decouple it from parent edits."
                        )
                    )
                }
            }

            // 4. Scan for Logical Setting Conflicts within Profile
            val overrides = profile.overrides
            val isSeparate = overrides["separateTouchZones"] == "true" || overrides["DISPLAY_separateTouchZones"] == "true"
            val layout = overrides["artDisplayLayout"] ?: overrides["DISPLAY_artDisplayLayout"]
            val isAdaptiveDocked = overrides["adaptiveDockedArt"] == "true" || overrides["DISPLAY_adaptiveDockedArt"] == "true"

            if (isSeparate && (layout == "OVERLAY" || isAdaptiveDocked)) {
                conflicts.add(
                    AuditConflict(
                        profileId = profile.id,
                        profileName = profile.name,
                        title = "Separate Touch Zones vs Overlay Layout",
                        description = "Separate Touch Zones is enabled, but layout is set to OVERLAY / Adaptive Docked, which suppresses touch region separation."
                    )
                )
            }
        }

        // 5. Scan for Hoisting Candidates (All children of parent have matching override)
        for (parent in allProfiles) {
            val children = allProfiles.filter { it.parentId == parent.id }
            if (children.size >= 2) {
                val firstChild = children.first()
                for ((k, v) in firstChild.overrides) {
                    if (children.all { child -> child.overrides[k] == v }) {
                        val parentHasVal = parent.overrides[k] == v
                        if (!parentHasVal) {
                            hoistList.add(
                                AuditHoistCandidate(
                                    parentProfileId = parent.id,
                                    parentProfileName = parent.name,
                                    key = k,
                                    value = v,
                                    childProfileNames = children.map { it.name }
                                )
                            )
                        }
                    }
                }
            }
        }

        return ProfileAuditResult(
            redundantOverrides = redundant,
            hoistCandidates = hoistList,
            deprecatedKeys = deprecated,
            conflicts = conflicts,
            flattenSuggestions = flattenList
        )
    }

    fun applyOptimizations(
        allProfiles: List<Profile>,
        removeRedundant: Boolean = true,
        hoistCandidates: Boolean = true,
        purgeDeprecated: Boolean = true
    ): List<Profile> {
        val audit = runAudit(allProfiles)
        var updated = allProfiles.toList()

        if (removeRedundant && audit.redundantOverrides.isNotEmpty()) {
            val redundantByProfile = audit.redundantOverrides.groupBy { it.profileId }
            updated = updated.map { profile ->
                val toRemove = redundantByProfile[profile.id]?.map { it.key }?.toSet() ?: emptySet()
                if (toRemove.isNotEmpty()) {
                    profile.copy(overrides = profile.overrides.filterKeys { !toRemove.contains(it) })
                } else profile
            }
        }

        if (purgeDeprecated && audit.deprecatedKeys.isNotEmpty()) {
            val deprecatedByProfile = audit.deprecatedKeys.groupBy { it.profileId }
            updated = updated.map { profile ->
                val toRemove = deprecatedByProfile[profile.id]?.map { it.key }?.toSet() ?: emptySet()
                if (toRemove.isNotEmpty()) {
                    profile.copy(overrides = profile.overrides.filterKeys { !toRemove.contains(it) })
                } else profile
            }
        }

        if (hoistCandidates && audit.hoistCandidates.isNotEmpty()) {
            for (candidate in audit.hoistCandidates) {
                val parentId = candidate.parentProfileId
                val key = candidate.key
                val value = candidate.value

                updated = updated.map { profile ->
                    if (profile.id == parentId) {
                        profile.copy(overrides = profile.overrides + (key to value))
                    } else if (profile.parentId == parentId && profile.overrides[key] == value) {
                        profile.copy(overrides = profile.overrides - key)
                    } else profile
                }
            }
        }

        return updated
    }

    fun flattenProfile(allProfiles: List<Profile>, profileId: String): List<Profile> {
        val target = allProfiles.find { it.id == profileId } ?: return allProfiles
        val effectiveOverrides = mutableMapOf<String, String>()

        val ancestorChain = target.getAncestorChain(allProfiles).reversed()
        for (ancestor in ancestorChain) {
            effectiveOverrides.putAll(ancestor.overrides)
        }

        val flattened = target.copy(
            parentId = null,
            overrides = effectiveOverrides
        )

        return allProfiles.map { if (it.id == profileId) flattened else it }
    }
}
