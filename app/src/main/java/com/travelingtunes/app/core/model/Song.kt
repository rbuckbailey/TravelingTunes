package com.travelingtunes.app.core.model

import android.net.Uri

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val contentUri: Uri,
    val artworkUri: Uri? = null,
    val userRating: Int = 0, // 0 to 5 stars
    val genre: String = "Unknown Genre",
    val folderPath: String = "",
    val fileName: String = "",
    val trackNumber: Int = 0,
    val discNumber: Int = 0,
    val year: Int = 0,
    val avgVolume: Float = 0f,
    val peakVolume: Float = 0f,
    val trackGain: Float = 1f,
    val albumGain: Float = 1f,
    val albumArtist: String = "",
    val lastModified: Long = 0L,
    val channelCorrelation: Float = -999.0f,
    val recommendedCrossfeed: Float = 0.0f,
    val customCrossfeed: Float = -1.0f
) {
    val effectiveCrossfeed: Float
        get() = if (customCrossfeed >= 0.0f) customCrossfeed else recommendedCrossfeed

    val isVolumeAnalyzed: Boolean
        get() = avgVolume > 0.0001f

    val isStereoAnalyzed: Boolean
        get() = channelCorrelation > -900.0f

    val isFullyAnalyzed: Boolean
        get() = isVolumeAnalyzed && isStereoAnalyzed

    val effectiveArtist: String
        get() = albumArtist.ifBlank { artist }

    val albumGroupFolder: String
        get() = com.travelingtunes.app.core.media.FolderUtils.parseFolderAndDisc(folderPath).albumFolder

    val folderName: String
        get() = com.travelingtunes.app.core.media.FolderUtils.getFolderName(albumGroupFolder)

    val effectiveAlbum: String
        get() = com.travelingtunes.app.core.media.FolderUtils.resolveAlbumName(album, folderPath)

    val effectiveAlbumArtist: String
        get() = albumArtist.ifBlank { folderName }

    val albumKey: String
        get() {
            val groupPath = albumGroupFolder.ifBlank { folderName }.lowercase().trim()
            val artistPart = effectiveAlbumArtist.lowercase().trim()
            val albumPart = effectiveAlbum.lowercase().trim()
            return "$groupPath|$artistPart|$albumPart"
        }
}
