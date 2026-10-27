package com.travelingtunes.app.core.media

object FolderUtils {
    private val DISC_SUBFOLDER_REGEX = Regex("""^(?i)(disc|cd|disk)[\s._\-]*(\d{1,3})(?:[\s._\-].*)?$""")

    data class ParsedFolderInfo(
        val albumFolder: String,
        val extractedDiscNumber: Int
    )

    /**
     * Parses a relative folder path (e.g., "Rock/Pink Floyd/The Wall/Disc 1").
     * If the last path segment matches "Disc X" or "CD X" where X is a counter,
     * returns the parent directory as the album folder and X as the disc number.
     * Otherwise, returns the input folder path unchanged and disc number 0.
     */
    fun parseFolderAndDisc(folderPath: String): ParsedFolderInfo {
        val trimmed = folderPath.trim().trimEnd('/')
        if (trimmed.isBlank()) {
            return ParsedFolderInfo("", 0)
        }
        val segments = trimmed.split('/')
        if (segments.size > 1) {
            val lastSegment = segments.last().trim()
            val match = DISC_SUBFOLDER_REGEX.find(lastSegment)
            if (match != null) {
                val discNum = match.groupValues[2].toIntOrNull() ?: 0
                val parentFolder = segments.dropLast(1).joinToString("/")
                return ParsedFolderInfo(parentFolder, discNum)
            }
        }
        return ParsedFolderInfo(trimmed, 0)
    }

    /**
     * Returns the folder name (last segment) of a folder path, defaulting to "Music" if blank.
     */
    fun getFolderName(folderPath: String): String {
        val trimmed = folderPath.trim().trimEnd('/')
        val name = trimmed.substringAfterLast('/')
        return name.ifBlank { "Music" }
    }

    /**
     * Checks if a raw album title is blank or generic ("Unknown", "Unknown Album", "<unknown>").
     */
    fun isGenericAlbum(album: String?): Boolean {
        if (album.isNullOrBlank()) return true
        val lower = album.lowercase().trim()
        return lower == "unknown" || lower == "unknown album" || lower == "<unknown>"
    }

    /**
     * Checks if a raw artist title is blank or generic ("Unknown", "Unknown Artist", "<unknown>").
     */
    fun isGenericArtist(artist: String?): Boolean {
        if (artist.isNullOrBlank()) return true
        val lower = artist.lowercase().trim()
        return lower == "unknown" || lower == "unknown artist" || lower == "<unknown>"
    }

    /**
     * Resolves the album title, falling back to folder name if generic or blank.
     */
    fun resolveAlbumName(rawAlbum: String?, folderPath: String): String {
        return if (!isGenericAlbum(rawAlbum)) {
            rawAlbum!!.trim()
        } else {
            getFolderName(parseFolderAndDisc(folderPath).albumFolder)
        }
    }
}
