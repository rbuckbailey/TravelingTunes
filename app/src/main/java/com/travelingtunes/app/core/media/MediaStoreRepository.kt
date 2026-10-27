package com.travelingtunes.app.core.media

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import androidx.core.net.toUri
import com.travelingtunes.app.core.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaStoreRepository(private val context: Context) {

    suspend fun getAllSongs(): List<Song> = withContext(Dispatchers.IO) {
        val songs = mutableListOf<Song>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.TRACK,
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            sortOrder,
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val displayNameColumn = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
            val dataColumn = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            val trackColumn = cursor.getColumnIndex(MediaStore.Audio.Media.TRACK)
            val discColumn = cursor.getColumnIndex("disc_number")

            val albumArtistColumn = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ARTIST)
            } else {
                cursor.getColumnIndex("album_artist")
            }

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val rawTitle = cursor.getString(titleColumn)?.trim()
                val rawArtist = cursor.getString(artistColumn)?.trim()
                val rawAlbum = cursor.getString(albumColumn)?.trim()
                val rawAlbumArtist = if (albumArtistColumn != -1) cursor.getString(albumArtistColumn)?.trim() else null
                val albumId = cursor.getLong(albumIdColumn)
                val duration = cursor.getLong(durationColumn)
                val trackVal = if (trackColumn != -1) cursor.getInt(trackColumn) else 0
                val initialTrackNumber = if (trackVal > 0) (trackVal % 1000) else 0
                val discNumberFromTrack = if (trackVal >= 1000) (trackVal / 1000) else 0
                val discVal = if (discColumn != -1) cursor.getInt(discColumn) else 0
                val initialDiscNumber = if (discVal > 0) discVal else discNumberFromTrack

                val displayName = if (displayNameColumn != -1) cursor.getString(displayNameColumn)?.trim() else null
                val filePath = if (dataColumn != -1) cursor.getString(dataColumn)?.trim() else null

                val fileName = displayName ?: filePath?.substringAfterLast('/') ?: "Track $id"
                val cleanFileName = fileName.substringBeforeLast('.').ifBlank { fileName }

                val folderName = if (!filePath.isNullOrBlank() && filePath.contains('/')) {
                    val parentPath = filePath.substringBeforeLast('/')
                    parentPath.substringAfterLast('/').ifBlank { "Music" }
                } else {
                    "Music"
                }

                val initialTitle = if (!rawTitle.isNullOrBlank() && !rawTitle.equals("<unknown>", ignoreCase = true) && !rawTitle.equals("Unknown Title", ignoreCase = true) && !rawTitle.equals("Unknown", ignoreCase = true)) {
                    rawTitle
                } else {
                    cleanFileName
                }

                val trackAndTitle = TrackNumberExtractor.resolveTrackAndTitle(
                    currentTrackNumber = initialTrackNumber,
                    title = initialTitle,
                    fileName = fileName
                )
                val trackNumber = trackAndTitle.trackNumber
                val title = trackAndTitle.cleanTitle

                val parsedFolder = FolderUtils.parseFolderAndDisc(folderName)

                val album = FolderUtils.resolveAlbumName(rawAlbum, folderName)

                val artist = if (!rawArtist.isNullOrBlank() && !rawArtist.equals("<unknown>", ignoreCase = true) && !rawArtist.equals("Unknown Artist", ignoreCase = true) && !rawArtist.equals("Unknown", ignoreCase = true)) {
                    rawArtist
                } else {
                    FolderUtils.getFolderName(parsedFolder.albumFolder)
                }

                val albumArtist = if (!rawAlbumArtist.isNullOrBlank() && !rawAlbumArtist.equals("<unknown>", ignoreCase = true) && !rawAlbumArtist.equals("Unknown", ignoreCase = true)) {
                    rawAlbumArtist
                } else ""

                val discNumber = if (initialDiscNumber > 0) initialDiscNumber else parsedFolder.extractedDiscNumber

                val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                val artworkUri = ContentUris.withAppendedId("content://media/external/audio/albumart".toUri(), albumId)

                songs.add(
                    Song(
                        id = id,
                        title = title,
                        artist = artist,
                        album = album,
                        albumId = albumId,
                        durationMs = duration,
                        contentUri = contentUri,
                        artworkUri = artworkUri,
                        folderPath = folderName,
                        fileName = fileName,
                        trackNumber = trackNumber,
                        discNumber = discNumber,
                        albumArtist = albumArtist
                    )
                )
            }
        }
        songs.sortedWith(
            compareBy(
                String.CASE_INSENSITIVE_ORDER
            ) { song: Song -> song.effectiveAlbumArtist }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { song -> song.effectiveAlbum }
                .thenBy { song -> if (song.discNumber > 0) song.discNumber else Int.MAX_VALUE }
                .thenBy { song -> if (song.trackNumber > 0) song.trackNumber else Int.MAX_VALUE }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { song -> song.title }
        )
    }
}
