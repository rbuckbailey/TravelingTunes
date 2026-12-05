package com.travelingtunes.app.core.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.net.Uri
import com.travelingtunes.app.core.model.Song
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LibraryStats(
    val totalSongs: Int = 0,
    val totalAlbums: Int = 0,
    val totalArtists: Int = 0,
    val totalGenres: Int = 0,
)

data class AlbumInfo(
    val name: String,
    val artist: String,
    val songCount: Int,
    val artworkUri: Uri?,
)

enum class ArtworkType { DOWNLOADED, EMBEDDED, MISSING }

data class AlbumArtBrowserInfo(
    val album: String,
    val artist: String,
    val songCount: Int,
    val artworkUri: Uri?,
    val artType: ArtworkType,
)

data class VolumeBatchItem(
    val songId: Long,
    val avgVolume: Float,
    val peakVolume: Float,
    val trackGain: Float,
    val albumGain: Float = 1.0f,
    val channelCorrelation: Float = 1.0f,
    val recommendedCrossfeed: Float = 0.0f
)

data class DownloadedAlbumArtInfo(
    val album: String,
    val artist: String,
    val songCount: Int,
    val artworkUri: Uri,
)

data class CddbOverrideRecord(
    val album: String,
    val artist: String,
    val songId: Long,
    val discNumber: Int,
    val trackNumber: Int,
    val title: String,
    val cddbId: String,
)

class MusicDatabase(private val context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "traveling_tunes_music.db"
        private const val DATABASE_VERSION = 5

        private const val TABLE_SONGS = "songs"
        private const val TABLE_CDDB_OVERRIDES = "cddb_overrides"

        private const val COL_ID = "id"
        private const val COL_TITLE = "title"
        private const val COL_ARTIST = "artist"
        private const val COL_ALBUM = "album"
        private const val COL_ALBUM_ID = "album_id"
        private const val COL_GENRE = "genre"
        private const val COL_DURATION_MS = "duration_ms"
        private const val COL_CONTENT_URI = "content_uri"
        private const val COL_ARTWORK_URI = "artwork_uri"
        private const val COL_FOLDER_PATH = "folder_path"
        private const val COL_FILE_NAME = "file_name"
        private const val COL_TRACK_NUMBER = "track_number"
        private const val COL_DISC_NUMBER = "disc_number"
        private const val COL_YEAR = "year"
        private const val COL_USER_RATING = "user_rating"
        private const val COL_AVG_VOLUME = "avg_volume"
        private const val COL_PEAK_VOLUME = "peak_volume"
        private const val COL_TRACK_GAIN = "track_gain"
        private const val COL_ALBUM_GAIN = "album_gain"
        private const val COL_ALBUM_ARTIST = "album_artist"
        private const val COL_LAST_MODIFIED = "last_modified"
        private const val COL_CHANNEL_CORRELATION = "channel_correlation"
        private const val COL_RECOMMENDED_CROSSFEED = "recommended_crossfeed"
        private const val COL_CUSTOM_CROSSFEED = "custom_crossfeed"

        private const val COL_SONG_ID = "song_id"
        private const val COL_CDDB_ID = "cddb_id"

        const val CURRENT_ANALYSIS_VERSION = 2
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createSongsTable = """
            CREATE TABLE $TABLE_SONGS (
                $COL_ID INTEGER PRIMARY KEY,
                $COL_TITLE TEXT NOT NULL,
                $COL_ARTIST TEXT NOT NULL,
                $COL_ALBUM TEXT NOT NULL,
                $COL_ALBUM_ID INTEGER NOT NULL DEFAULT 0,
                $COL_GENRE TEXT NOT NULL DEFAULT 'Unknown Genre',
                $COL_DURATION_MS INTEGER NOT NULL DEFAULT 0,
                $COL_CONTENT_URI TEXT NOT NULL,
                $COL_ARTWORK_URI TEXT,
                $COL_FOLDER_PATH TEXT NOT NULL DEFAULT '',
                $COL_FILE_NAME TEXT NOT NULL DEFAULT '',
                $COL_TRACK_NUMBER INTEGER NOT NULL DEFAULT 0,
                $COL_DISC_NUMBER INTEGER NOT NULL DEFAULT 0,
                $COL_YEAR INTEGER NOT NULL DEFAULT 0,
                $COL_USER_RATING INTEGER NOT NULL DEFAULT 0,
                $COL_AVG_VOLUME REAL NOT NULL DEFAULT 0.0,
                $COL_PEAK_VOLUME REAL NOT NULL DEFAULT 0.0,
                $COL_TRACK_GAIN REAL NOT NULL DEFAULT 1.0,
                $COL_ALBUM_GAIN REAL NOT NULL DEFAULT 1.0,
                $COL_ALBUM_ARTIST TEXT NOT NULL DEFAULT '',
                $COL_LAST_MODIFIED INTEGER NOT NULL DEFAULT 0,
                $COL_CHANNEL_CORRELATION REAL NOT NULL DEFAULT -999.0,
                $COL_RECOMMENDED_CROSSFEED REAL NOT NULL DEFAULT 0.0,
                $COL_CUSTOM_CROSSFEED REAL NOT NULL DEFAULT -1.0,
                analysis_version INTEGER NOT NULL DEFAULT 1
            )
        """.trimIndent()
        db.execSQL(createSongsTable)

        val createCddbTable = """
            CREATE TABLE IF NOT EXISTS $TABLE_CDDB_OVERRIDES (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_ALBUM TEXT NOT NULL,
                $COL_ARTIST TEXT NOT NULL,
                $COL_SONG_ID INTEGER NOT NULL,
                $COL_DISC_NUMBER INTEGER NOT NULL DEFAULT 1,
                $COL_TRACK_NUMBER INTEGER NOT NULL DEFAULT 0,
                $COL_TITLE TEXT NOT NULL,
                $COL_CDDB_ID TEXT NOT NULL DEFAULT '',
                UNIQUE($COL_ALBUM, $COL_ARTIST, $COL_SONG_ID) ON CONFLICT REPLACE
            )
        """.trimIndent()
        db.execSQL(createCddbTable)
    }

    override fun onOpen(db: SQLiteDatabase) {
        super.onOpen(db)
        ensureColumnExists(db, TABLE_SONGS, COL_ALBUM_ARTIST, "TEXT NOT NULL DEFAULT ''")
        ensureColumnExists(db, TABLE_SONGS, COL_AVG_VOLUME, "REAL NOT NULL DEFAULT 0.0")
        ensureColumnExists(db, TABLE_SONGS, COL_PEAK_VOLUME, "REAL NOT NULL DEFAULT 0.0")
        ensureColumnExists(db, TABLE_SONGS, COL_TRACK_GAIN, "REAL NOT NULL DEFAULT 1.0")
        ensureColumnExists(db, TABLE_SONGS, COL_ALBUM_GAIN, "REAL NOT NULL DEFAULT 1.0")
        ensureColumnExists(db, TABLE_SONGS, COL_LAST_MODIFIED, "INTEGER NOT NULL DEFAULT 0")
        ensureColumnExists(db, TABLE_SONGS, COL_CHANNEL_CORRELATION, "REAL NOT NULL DEFAULT -999.0")
        ensureColumnExists(db, TABLE_SONGS, COL_RECOMMENDED_CROSSFEED, "REAL NOT NULL DEFAULT 0.0")
        ensureColumnExists(db, TABLE_SONGS, COL_CUSTOM_CROSSFEED, "REAL NOT NULL DEFAULT -1.0")
        ensureColumnExists(db, TABLE_SONGS, "analysis_version", "INTEGER NOT NULL DEFAULT 1")

        try {
            db.execSQL("UPDATE $TABLE_SONGS SET $COL_CHANNEL_CORRELATION = -999.0 WHERE $COL_CHANNEL_CORRELATION = 1.0 AND $COL_RECOMMENDED_CROSSFEED = 0.0")
            // Reset old version-1 analyzed songs so they get re-analyzed by the new multi-segment scanner
            db.execSQL("UPDATE $TABLE_SONGS SET $COL_AVG_VOLUME = 0.0, $COL_PEAK_VOLUME = 0.0, $COL_TRACK_GAIN = 1.0, $COL_ALBUM_GAIN = 1.0, $COL_CHANNEL_CORRELATION = -999.0, $COL_RECOMMENDED_CROSSFEED = 0.0, analysis_version = $CURRENT_ANALYSIS_VERSION WHERE analysis_version < $CURRENT_ANALYSIS_VERSION")
        } catch (_: Exception) {}
    }

    private fun ensureColumnExists(db: SQLiteDatabase, table: String, column: String, columnDef: String) {
        try {
            val cursor = db.rawQuery("PRAGMA table_info($table)", null)
            cursor.use { c ->
                val nameIndex = c.getColumnIndex("name")
                if (nameIndex != -1) {
                    while (c.moveToNext()) {
                        if (c.getString(nameIndex) == column) {
                            return
                        }
                    }
                }
            }
            db.execSQL("ALTER TABLE $table ADD COLUMN $column $columnDef")
        } catch (_: Exception) {}
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 3) {
            try {
                db.execSQL("ALTER TABLE $TABLE_SONGS ADD COLUMN $COL_AVG_VOLUME REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE $TABLE_SONGS ADD COLUMN $COL_PEAK_VOLUME REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE $TABLE_SONGS ADD COLUMN $COL_TRACK_GAIN REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE $TABLE_SONGS ADD COLUMN $COL_ALBUM_GAIN REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE $TABLE_SONGS ADD COLUMN $COL_ALBUM_ARTIST TEXT NOT NULL DEFAULT ''")
            } catch (_: Exception) {
                db.execSQL("DROP TABLE IF EXISTS $TABLE_SONGS")
                db.execSQL("DROP TABLE IF EXISTS $TABLE_CDDB_OVERRIDES")
                onCreate(db)
            }
        } else if (oldVersion < 4) {
            try {
                db.execSQL("ALTER TABLE $TABLE_SONGS ADD COLUMN $COL_ALBUM_ARTIST TEXT NOT NULL DEFAULT ''")
            } catch (_: Exception) {}
        } else if (oldVersion < 5) {
            try {
                db.execSQL("ALTER TABLE $TABLE_SONGS ADD COLUMN $COL_CHANNEL_CORRELATION REAL NOT NULL DEFAULT -999.0")
                db.execSQL("ALTER TABLE $TABLE_SONGS ADD COLUMN $COL_RECOMMENDED_CROSSFEED REAL NOT NULL DEFAULT 0.0")
            } catch (_: Exception) {}
        }
    }

    suspend fun insertOrReplaceSongs(songs: List<Song>) = withContext(Dispatchers.IO) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (song in songs) {
                val cv = ContentValues().apply {
                    put(COL_ID, song.id)
                    put(COL_TITLE, song.title)
                    put(COL_ARTIST, song.artist)
                    put(COL_ALBUM, song.album)
                    put(COL_ALBUM_ID, song.albumId)
                    put(COL_GENRE, song.genre)
                    put(COL_DURATION_MS, song.durationMs)
                    put(COL_CONTENT_URI, song.contentUri.toString())
                    put(COL_ARTWORK_URI, song.artworkUri?.toString())
                    put(COL_FOLDER_PATH, song.folderPath)
                    put(COL_FILE_NAME, song.fileName)
                    put(COL_TRACK_NUMBER, song.trackNumber)
                    put(COL_DISC_NUMBER, song.discNumber)
                    put(COL_YEAR, song.year)
                    put(COL_USER_RATING, song.userRating)
                    put(COL_AVG_VOLUME, song.avgVolume)
                    put(COL_PEAK_VOLUME, song.peakVolume)
                    put(COL_TRACK_GAIN, song.trackGain)
                    put(COL_ALBUM_GAIN, song.albumGain)
                    put(COL_ALBUM_ARTIST, song.albumArtist)
                    put(COL_LAST_MODIFIED, song.lastModified)
                    put(COL_CHANNEL_CORRELATION, song.channelCorrelation)
                    put(COL_RECOMMENDED_CROSSFEED, song.recommendedCrossfeed)
                    put(COL_CUSTOM_CROSSFEED, song.customCrossfeed)
                }
                db.insertWithOnConflict(TABLE_SONGS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    suspend fun clearDatabase() = withContext(Dispatchers.IO) {
        writableDatabase.execSQL("DELETE FROM $TABLE_SONGS")
    }

    suspend fun deleteSong(songId: Long) = withContext(Dispatchers.IO) {
        writableDatabase.delete(TABLE_SONGS, "$COL_ID = ?", arrayOf(songId.toString()))
    }

    suspend fun updateSongArtwork(songId: Long, artworkUri: Uri) = withContext(Dispatchers.IO) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put(COL_ARTWORK_URI, artworkUri.toString())
        }
        db.update(TABLE_SONGS, cv, "$COL_ID = ?", arrayOf(songId.toString()))
    }

    suspend fun updateSongMetadata(
        songId: Long,
        title: String? = null,
        artist: String? = null,
        album: String? = null,
        genre: String? = null,
        year: Int? = null,
        trackNumber: Int? = null,
        discNumber: Int? = null,
        userRating: Int? = null,
        artworkUri: Uri? = null
    ) = withContext(Dispatchers.IO) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            title?.let { put(COL_TITLE, it) }
            artist?.let { put(COL_ARTIST, it) }
            album?.let { put(COL_ALBUM, it) }
            genre?.let { put(COL_GENRE, it) }
            year?.let { put(COL_YEAR, it) }
            trackNumber?.let { put(COL_TRACK_NUMBER, it) }
            discNumber?.let { put(COL_DISC_NUMBER, it) }
            userRating?.let { put(COL_USER_RATING, it) }
            artworkUri?.let { put(COL_ARTWORK_URI, it.toString()) }
        }
        if (cv.size() > 0) {
            db.update(TABLE_SONGS, cv, "$COL_ID = ?", arrayOf(songId.toString()))
        }
    }

    suspend fun updateSongTrackAndDisc(songId: Long, trackNumber: Int, discNumber: Int) = withContext(Dispatchers.IO) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put(COL_TRACK_NUMBER, trackNumber)
            put(COL_DISC_NUMBER, discNumber)
        }
        db.update(TABLE_SONGS, cv, "$COL_ID = ?", arrayOf(songId.toString()))
    }

    suspend fun insertCddbOverride(
        album: String,
        artist: String,
        songId: Long,
        discNumber: Int,
        trackNumber: Int,
        title: String,
        cddbId: String
    ) = withContext(Dispatchers.IO) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put(COL_ALBUM, album)
            put(COL_ARTIST, artist)
            put(COL_SONG_ID, songId)
            put(COL_DISC_NUMBER, discNumber)
            put(COL_TRACK_NUMBER, trackNumber)
            put(COL_TITLE, title)
            put(COL_CDDB_ID, cddbId)
        }
        db.insertWithOnConflict(TABLE_CDDB_OVERRIDES, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        updateSongTrackAndDisc(songId, trackNumber, discNumber)
    }

    suspend fun getCddbOverridesCount(): Int = withContext(Dispatchers.IO) {
        val db = readableDatabase
        var count = 0
        db.rawQuery("SELECT COUNT(*) FROM $TABLE_CDDB_OVERRIDES", null).use { c ->
            if (c.moveToFirst()) count = c.getInt(0)
        }
        count
    }

    suspend fun getCddbOverrides(): List<CddbOverrideRecord> = withContext(Dispatchers.IO) {
        val overrides = mutableListOf<CddbOverrideRecord>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_CDDB_OVERRIDES ORDER BY $COL_ARTIST ASC, $COL_ALBUM ASC, $COL_DISC_NUMBER ASC, $COL_TRACK_NUMBER ASC", null)
        cursor.use { c ->
            while (c.moveToNext()) {
                val album = c.getString(c.getColumnIndexOrThrow(COL_ALBUM))
                val artist = c.getString(c.getColumnIndexOrThrow(COL_ARTIST))
                val songId = c.getLong(c.getColumnIndexOrThrow(COL_SONG_ID))
                val discNumber = c.getInt(c.getColumnIndexOrThrow(COL_DISC_NUMBER))
                val trackNumber = c.getInt(c.getColumnIndexOrThrow(COL_TRACK_NUMBER))
                val title = c.getString(c.getColumnIndexOrThrow(COL_TITLE))
                val cddbId = c.getString(c.getColumnIndexOrThrow(COL_CDDB_ID))

                overrides.add(
                    CddbOverrideRecord(
                        album = album,
                        artist = artist,
                        songId = songId,
                        discNumber = discNumber,
                        trackNumber = trackNumber,
                        title = title,
                        cddbId = cddbId
                    )
                )
            }
        }
        overrides
    }

    suspend fun updateAlbumArtwork(albumName: String, artistName: String, artworkUri: Uri) = withContext(Dispatchers.IO) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put(COL_ARTWORK_URI, artworkUri.toString())
        }
        db.update(
            TABLE_SONGS,
            cv,
            "$COL_ALBUM = ? AND $COL_ARTIST = ?",
            arrayOf(albumName, artistName)
        )
    }

    suspend fun updateSongMetadata(
        songId: Long,
        title: String? = null,
        artist: String? = null,
        album: String? = null,
        genre: String? = null,
        year: Int? = null,
        trackNumber: Int? = null,
        discNumber: Int? = null
    ) = withContext(Dispatchers.IO) {
        val db = writableDatabase
        val cv = ContentValues()
        if (title != null) cv.put(COL_TITLE, title)
        if (artist != null) cv.put(COL_ARTIST, artist)
        if (album != null) cv.put(COL_ALBUM, album)
        if (genre != null) cv.put(COL_GENRE, genre)
        if (year != null) cv.put(COL_YEAR, year)
        if (trackNumber != null) cv.put(COL_TRACK_NUMBER, trackNumber)
        if (discNumber != null) cv.put(COL_DISC_NUMBER, discNumber)

        if (cv.size() > 0) {
            db.update(TABLE_SONGS, cv, "$COL_ID = ?", arrayOf(songId.toString()))
        }
    }

    suspend fun clearAlbumArtwork(albumName: String, artistName: String) = withContext(Dispatchers.IO) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            putNull(COL_ARTWORK_URI)
        }
        db.update(
            TABLE_SONGS,
            cv,
            "$COL_ALBUM = ? AND $COL_ARTIST = ?",
            arrayOf(albumName, artistName)
        )
    }

    suspend fun hasSongs(): Boolean = withContext(Dispatchers.IO) {
        val db = readableDatabase
        db.rawQuery("SELECT 1 FROM $TABLE_SONGS LIMIT 1", null).use { c ->
            c.moveToFirst()
        }
    }

    suspend fun getSongCount(): Int = withContext(Dispatchers.IO) {
        val db = readableDatabase
        db.rawQuery("SELECT COUNT(*) FROM $TABLE_SONGS", null).use { c ->
            if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    suspend fun getSongsByAlbumAndArtist(albumName: String, artistName: String): List<Song> = withContext(Dispatchers.IO) {
        val db = readableDatabase
        val sql = "SELECT * FROM $TABLE_SONGS WHERE $COL_ALBUM = ? OR $COL_ARTIST = ? OR $COL_ALBUM_ARTIST = ? ORDER BY CASE WHEN $COL_DISC_NUMBER > 0 THEN $COL_DISC_NUMBER ELSE 999999 END ASC, CASE WHEN $COL_TRACK_NUMBER > 0 THEN $COL_TRACK_NUMBER ELSE 999999 END ASC, $COL_TITLE COLLATE NOCASE ASC"
        val cursor = db.rawQuery(sql, arrayOf(albumName, artistName, artistName))
        val candidateSongs = cursor.use { c ->
            val songs = ArrayList<Song>(c.count.coerceAtLeast(0))
            val idx = SongColumnIndices(c)
            while (c.moveToNext()) {
                songs.add(cursorToSong(c, idx))
            }
            songs
        }
        val matched = candidateSongs.filter { song ->
            (song.effectiveAlbum.equals(albumName, ignoreCase = true) || song.album.equals(albumName, ignoreCase = true)) &&
            (song.effectiveAlbumArtist.equals(artistName, ignoreCase = true) || song.artist.equals(artistName, ignoreCase = true) || song.albumArtist.equals(artistName, ignoreCase = true) || song.folderName.equals(artistName, ignoreCase = true))
        }
        if (matched.isNotEmpty()) {
            matched
        } else {
            val albumOnly = candidateSongs.filter { song ->
                song.effectiveAlbum.equals(albumName, ignoreCase = true) || song.album.equals(albumName, ignoreCase = true)
            }
            if (albumOnly.isNotEmpty()) {
                albumOnly
            } else {
                getSongsByAlbum(albumName)
            }
        }
    }

    suspend fun getSongsByAlbumKey(albumKey: String): List<Song> = withContext(Dispatchers.IO) {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_SONGS ORDER BY $COL_ARTIST COLLATE NOCASE ASC, $COL_ALBUM COLLATE NOCASE ASC, CASE WHEN $COL_DISC_NUMBER > 0 THEN $COL_DISC_NUMBER ELSE 999999 END ASC, CASE WHEN $COL_TRACK_NUMBER > 0 THEN $COL_TRACK_NUMBER ELSE 999999 END ASC, $COL_TITLE COLLATE NOCASE ASC", null)
        cursor.use { c ->
            val songs = ArrayList<Song>()
            val idx = SongColumnIndices(c)
            while (c.moveToNext()) {
                val rawAlbum = if (idx.album != -1) c.getString(idx.album) ?: "" else ""
                val albumArtist = if (idx.albumArtist != -1) c.getString(idx.albumArtist) ?: "" else ""
                val folderPath = if (idx.folderPath != -1) c.getString(idx.folderPath) ?: "" else ""

                val effectiveAlbum = com.travelingtunes.app.core.media.FolderUtils.resolveAlbumName(rawAlbum, folderPath)
                val albumGroupFolder = com.travelingtunes.app.core.media.FolderUtils.parseFolderAndDisc(folderPath).albumFolder
                val folderName = com.travelingtunes.app.core.media.FolderUtils.getFolderName(albumGroupFolder)
                val effectiveArtist = albumArtist.ifBlank { folderName }

                val groupPath = albumGroupFolder.ifBlank { folderName }.lowercase().trim()
                val artistPart = effectiveArtist.lowercase().trim()
                val albumPart = effectiveAlbum.lowercase().trim()
                val key = "$groupPath|$artistPart|$albumPart"

                if (key == albumKey) {
                    songs.add(cursorToSong(c, idx))
                }
            }
            songs
        }
    }

    suspend fun getAllSongs(): List<Song> = withContext(Dispatchers.IO) {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_SONGS ORDER BY $COL_ARTIST COLLATE NOCASE ASC, $COL_ALBUM COLLATE NOCASE ASC, CASE WHEN $COL_DISC_NUMBER > 0 THEN $COL_DISC_NUMBER ELSE 999999 END ASC, CASE WHEN $COL_TRACK_NUMBER > 0 THEN $COL_TRACK_NUMBER ELSE 999999 END ASC, $COL_TITLE COLLATE NOCASE ASC", null)
        cursor.use { c ->
            val songs = ArrayList<Song>(c.count.coerceAtLeast(0))
            val idx = SongColumnIndices(c)
            while (c.moveToNext()) {
                songs.add(cursorToSong(c, idx))
            }
            songs
        }
    }

    suspend fun searchSongs(query: String): List<Song> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext getAllSongs()
        val db = readableDatabase
        val pattern = "%${query.trim()}%"
        val sql = """
            SELECT * FROM $TABLE_SONGS 
            WHERE $COL_TITLE LIKE ? 
               OR $COL_ARTIST LIKE ? 
               OR $COL_ALBUM LIKE ? 
               OR $COL_GENRE LIKE ? 
               OR $COL_FOLDER_PATH LIKE ? 
               OR $COL_FILE_NAME LIKE ? 
            ORDER BY $COL_ARTIST COLLATE NOCASE ASC, $COL_ALBUM COLLATE NOCASE ASC, CASE WHEN $COL_DISC_NUMBER > 0 THEN $COL_DISC_NUMBER ELSE 999999 END ASC, CASE WHEN $COL_TRACK_NUMBER > 0 THEN $COL_TRACK_NUMBER ELSE 999999 END ASC, $COL_TITLE COLLATE NOCASE ASC
        """.trimIndent()
        val cursor = db.rawQuery(sql, arrayOf(pattern, pattern, pattern, pattern, pattern, pattern))
        cursor.use { c ->
            val songs = ArrayList<Song>(c.count.coerceAtLeast(0))
            val idx = SongColumnIndices(c)
            while (c.moveToNext()) {
                songs.add(cursorToSong(c, idx))
            }
            songs
        }
    }

    suspend fun getSongsByArtist(artist: String): List<Song> = withContext(Dispatchers.IO) {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_SONGS WHERE $COL_ARTIST = ? ORDER BY $COL_ALBUM COLLATE NOCASE ASC, CASE WHEN $COL_DISC_NUMBER > 0 THEN $COL_DISC_NUMBER ELSE 999999 END ASC, CASE WHEN $COL_TRACK_NUMBER > 0 THEN $COL_TRACK_NUMBER ELSE 999999 END ASC, $COL_TITLE COLLATE NOCASE ASC", arrayOf(artist))
        cursor.use { c ->
            val songs = ArrayList<Song>(c.count.coerceAtLeast(0))
            val idx = SongColumnIndices(c)
            while (c.moveToNext()) {
                songs.add(cursorToSong(c, idx))
            }
            songs
        }
    }

    suspend fun getSongsByAlbum(album: String): List<Song> = withContext(Dispatchers.IO) {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_SONGS WHERE $COL_ALBUM = ? ORDER BY CASE WHEN $COL_DISC_NUMBER > 0 THEN $COL_DISC_NUMBER ELSE 999999 END ASC, CASE WHEN $COL_TRACK_NUMBER > 0 THEN $COL_TRACK_NUMBER ELSE 999999 END ASC, $COL_TITLE COLLATE NOCASE ASC", arrayOf(album))
        cursor.use { c ->
            val songs = ArrayList<Song>(c.count.coerceAtLeast(0))
            val idx = SongColumnIndices(c)
            while (c.moveToNext()) {
                songs.add(cursorToSong(c, idx))
            }
            songs
        }
    }

    suspend fun getSongsByGenre(genre: String): List<Song> = withContext(Dispatchers.IO) {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_SONGS WHERE $COL_GENRE = ? ORDER BY $COL_ARTIST COLLATE NOCASE ASC, $COL_ALBUM COLLATE NOCASE ASC, CASE WHEN $COL_DISC_NUMBER > 0 THEN $COL_DISC_NUMBER ELSE 999999 END ASC, CASE WHEN $COL_TRACK_NUMBER > 0 THEN $COL_TRACK_NUMBER ELSE 999999 END ASC, $COL_TITLE COLLATE NOCASE ASC", arrayOf(genre))
        cursor.use { c ->
            val songs = ArrayList<Song>(c.count.coerceAtLeast(0))
            val idx = SongColumnIndices(c)
            while (c.moveToNext()) {
                songs.add(cursorToSong(c, idx))
            }
            songs
        }
    }

    suspend fun getSongsByFolder(folderPath: String): List<Song> = withContext(Dispatchers.IO) {
        val db = readableDatabase
        val prefix = if (folderPath.endsWith("/")) folderPath else "$folderPath/"
        val cursor = db.rawQuery("SELECT * FROM $TABLE_SONGS WHERE $COL_FOLDER_PATH = ? OR $COL_FOLDER_PATH LIKE ? ORDER BY $COL_TITLE COLLATE NOCASE ASC", arrayOf(folderPath, "$prefix%"))
        cursor.use { c ->
            val songs = ArrayList<Song>(c.count.coerceAtLeast(0))
            val idx = SongColumnIndices(c)
            while (c.moveToNext()) {
                songs.add(cursorToSong(c, idx))
            }
            songs
        }
    }

    suspend fun getAllAlbumsWithArtInfo(): List<AlbumArtBrowserInfo> = withContext(Dispatchers.IO) {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT $COL_ALBUM, $COL_ARTIST, $COL_ALBUM_ARTIST, $COL_FOLDER_PATH, $COL_ARTWORK_URI, $COL_CONTENT_URI FROM $TABLE_SONGS", null)
        cursor.use { c ->
            val idxAlbum = c.getColumnIndex(COL_ALBUM)
            val idxArtist = c.getColumnIndex(COL_ARTIST)
            val idxAlbumArtist = c.getColumnIndex(COL_ALBUM_ARTIST)
            val idxFolderPath = c.getColumnIndex(COL_FOLDER_PATH)
            val idxArtworkUri = c.getColumnIndex(COL_ARTWORK_URI)
            val idxContentUri = c.getColumnIndex(COL_CONTENT_URI)

            class AlbumArtData(
                val effectiveAlbum: String,
                val effectiveArtist: String,
                var count: Int = 0,
                var artworkUri: Uri? = null,
                var contentUri: Uri? = null
            )

            val albumMap = LinkedHashMap<String, AlbumArtData>()
            while (c.moveToNext()) {
                val rawAlbum = if (idxAlbum != -1) c.getString(idxAlbum) ?: "" else ""
                val artist = if (idxArtist != -1) c.getString(idxArtist) ?: "" else ""
                val albumArtist = if (idxAlbumArtist != -1) c.getString(idxAlbumArtist) ?: "" else ""
                val folderPath = if (idxFolderPath != -1) c.getString(idxFolderPath) ?: "" else ""
                val artworkUriStr = if (idxArtworkUri != -1) c.getString(idxArtworkUri) else null
                val contentUriStr = if (idxContentUri != -1) c.getString(idxContentUri) ?: "" else ""

                val effectiveAlbum = com.travelingtunes.app.core.media.FolderUtils.resolveAlbumName(rawAlbum, folderPath)
                val albumGroupFolder = com.travelingtunes.app.core.media.FolderUtils.parseFolderAndDisc(folderPath).albumFolder
                val folderName = com.travelingtunes.app.core.media.FolderUtils.getFolderName(albumGroupFolder)
                val effectiveArtist = albumArtist.ifBlank { artist.ifBlank { folderName } }

                val groupPath = albumGroupFolder.ifBlank { folderName }.lowercase().trim()
                val artistPart = effectiveArtist.lowercase().trim()
                val albumPart = effectiveAlbum.lowercase().trim()
                val albumKey = "$groupPath|$artistPart|$albumPart"

                var entry = albumMap[albumKey]
                if (entry == null) {
                    entry = AlbumArtData(effectiveAlbum, effectiveArtist)
                    albumMap[albumKey] = entry
                }
                entry.count++
                if (entry.artworkUri == null && !artworkUriStr.isNullOrBlank()) {
                    entry.artworkUri = artworkUriStr.toUri()
                }
                if (entry.contentUri == null && contentUriStr.isNotBlank()) {
                    entry.contentUri = contentUriStr.toUri()
                }
            }

            albumMap.values.map { entry ->
                val artUri = entry.artworkUri
                var type = classifyArtworkType(artUri)
                if (type == ArtworkType.MISSING && entry.contentUri != null) {
                    val mmr = android.media.MediaMetadataRetriever()
                    try {
                        mmr.setDataSource(context, entry.contentUri)
                        if (mmr.embeddedPicture != null) {
                            type = ArtworkType.EMBEDDED
                        }
                    } catch (_: Exception) {
                    } finally {
                        try { mmr.release() } catch (_: Exception) {}
                    }
                }
                AlbumArtBrowserInfo(
                    album = entry.effectiveAlbum,
                    artist = entry.effectiveArtist,
                    songCount = entry.count,
                    artworkUri = artUri,
                    artType = type
                )
            }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.album })
        }
    }

    @Suppress("unused", "UNUSED_PARAMETER")
    private fun classifyArtworkType(context: Context?, artUri: Uri?): ArtworkType = classifyArtworkType(artUri)

    private fun classifyArtworkType(artUri: Uri?): ArtworkType {
        if (artUri == null) return ArtworkType.MISSING
        val uriStr = artUri.toString()
        if (uriStr.isBlank()) return ArtworkType.MISSING

        if (uriStr.contains("downloaded_art") || uriStr.contains("art_downloaded") || uriStr.contains("art_custom")) {
            return ArtworkType.DOWNLOADED
        }
        if (uriStr.contains("art_embedded") || uriStr.contains("album_art")) {
            return ArtworkType.EMBEDDED
        }

        if (artUri.scheme == "file") {
            val file = java.io.File(artUri.path ?: "")
            if (!file.exists() || (file.length() == 0L)) {
                return ArtworkType.MISSING
            }
            return ArtworkType.EMBEDDED
        }

        return ArtworkType.EMBEDDED
    }

    suspend fun getArtists(): List<String> = withContext(Dispatchers.IO) {
        val artists = mutableListOf<String>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT DISTINCT $COL_ARTIST FROM $TABLE_SONGS ORDER BY $COL_ARTIST ASC", null)
        cursor.use { c ->
            while (c.moveToNext()) {
                artists.add(c.getString(0))
            }
        }
        artists
    }

    suspend fun getAlbums(): List<AlbumInfo> = withContext(Dispatchers.IO) {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT $COL_ALBUM, $COL_ARTIST, $COL_ALBUM_ARTIST, $COL_FOLDER_PATH, $COL_ARTWORK_URI FROM $TABLE_SONGS", null)
        cursor.use { c ->
            val idxAlbum = c.getColumnIndex(COL_ALBUM)
            val idxArtist = c.getColumnIndex(COL_ARTIST)
            val idxAlbumArtist = c.getColumnIndex(COL_ALBUM_ARTIST)
            val idxFolderPath = c.getColumnIndex(COL_FOLDER_PATH)
            val idxArtworkUri = c.getColumnIndex(COL_ARTWORK_URI)

            class AlbumData(
                val name: String,
                val artist: String,
                var count: Int = 0,
                var artworkUri: Uri? = null
            )

            val albumMap = LinkedHashMap<String, AlbumData>()
            while (c.moveToNext()) {
                val rawAlbum = if (idxAlbum != -1) c.getString(idxAlbum) ?: "" else ""
                val artist = if (idxArtist != -1) c.getString(idxArtist) ?: "" else ""
                val albumArtist = if (idxAlbumArtist != -1) c.getString(idxAlbumArtist) ?: "" else ""
                val folderPath = if (idxFolderPath != -1) c.getString(idxFolderPath) ?: "" else ""
                val artworkUriStr = if (idxArtworkUri != -1) c.getString(idxArtworkUri) else null

                val effectiveAlbum = com.travelingtunes.app.core.media.FolderUtils.resolveAlbumName(rawAlbum, folderPath)
                val albumGroupFolder = com.travelingtunes.app.core.media.FolderUtils.parseFolderAndDisc(folderPath).albumFolder
                val folderName = com.travelingtunes.app.core.media.FolderUtils.getFolderName(albumGroupFolder)
                val effectiveArtist = albumArtist.ifBlank { artist.ifBlank { folderName } }

                val groupPath = albumGroupFolder.ifBlank { folderName }.lowercase().trim()
                val artistPart = effectiveArtist.lowercase().trim()
                val albumPart = effectiveAlbum.lowercase().trim()
                val albumKey = "$groupPath|$artistPart|$albumPart"

                var entry = albumMap[albumKey]
                if (entry == null) {
                    entry = AlbumData(effectiveAlbum, effectiveArtist)
                    albumMap[albumKey] = entry
                }
                entry.count++
                if (entry.artworkUri == null && !artworkUriStr.isNullOrBlank()) {
                    entry.artworkUri = artworkUriStr.toUri()
                }
            }

            albumMap.values.map {
                AlbumInfo(
                    name = it.name,
                    artist = it.artist,
                    songCount = it.count,
                    artworkUri = it.artworkUri
                )
            }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
        }
    }

    suspend fun getGenres(): List<String> = withContext(Dispatchers.IO) {
        val genres = mutableListOf<String>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT DISTINCT $COL_GENRE FROM $TABLE_SONGS ORDER BY $COL_GENRE ASC", null)
        cursor.use { c ->
            while (c.moveToNext()) {
                genres.add(c.getString(0))
            }
        }
        genres
    }

    suspend fun getFolders(): List<String> = withContext(Dispatchers.IO) {
        val folders = mutableListOf<String>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT DISTINCT $COL_FOLDER_PATH FROM $TABLE_SONGS ORDER BY $COL_FOLDER_PATH ASC", null)
        cursor.use { c ->
            while (c.moveToNext()) {
                val f = c.getString(0)
                if (f.isNotBlank()) folders.add(f)
            }
        }
        folders
    }

    suspend fun getLibraryStats(): LibraryStats = withContext(Dispatchers.IO) {
        val db = readableDatabase
        var totalSongs = 0
        var totalAlbums = 0
        var totalArtists = 0
        var totalGenres = 0

        db.rawQuery("SELECT COUNT(*), COUNT(DISTINCT $COL_ALBUM), COUNT(DISTINCT $COL_ARTIST), COUNT(DISTINCT $COL_GENRE) FROM $TABLE_SONGS", null).use { c ->
            if (c.moveToFirst()) {
                totalSongs = c.getInt(0)
                totalAlbums = c.getInt(1)
                totalArtists = c.getInt(2)
                totalGenres = c.getInt(3)
            }
        }
        LibraryStats(totalSongs, totalAlbums, totalArtists, totalGenres)
    }

    suspend fun getNormalizationSummary(
        settings: com.travelingtunes.app.core.model.NormalizationSettings = com.travelingtunes.app.core.model.NormalizationSettings()
    ): com.travelingtunes.app.core.model.NormalizationSummary = withContext(Dispatchers.IO) {
        val songs = getAllSongs()
        com.travelingtunes.app.core.media.AudioVolumeAnalyzer.calculateNormalizationSummary(songs, settings)
    }

    suspend fun getPendingVolumeAnalysisSongs(): List<Song> = withContext(Dispatchers.IO) {
        val songs = mutableListOf<Song>()
        val db = readableDatabase
        val query = "SELECT * FROM $TABLE_SONGS WHERE $COL_AVG_VOLUME <= 0.0001 OR $COL_CHANNEL_CORRELATION <= -900.0 OR analysis_version < $CURRENT_ANALYSIS_VERSION"
        val cursor = db.rawQuery(query, null)
        cursor.use { c ->
            val idx = SongColumnIndices(c)
            while (c.moveToNext()) {
                songs.add(cursorToSong(c, idx))
            }
        }
        songs
    }

    suspend fun updateSongVolumeAnalysisBatch(
        items: List<VolumeBatchItem>
    ) = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (item in items) {
                val cv = ContentValues().apply {
                    put(COL_AVG_VOLUME, item.avgVolume)
                    put(COL_PEAK_VOLUME, item.peakVolume)
                    put(COL_TRACK_GAIN, item.trackGain)
                    put(COL_ALBUM_GAIN, item.albumGain)
                    put(COL_CHANNEL_CORRELATION, item.channelCorrelation)
                    put(COL_RECOMMENDED_CROSSFEED, item.recommendedCrossfeed)
                    put("analysis_version", CURRENT_ANALYSIS_VERSION)
                }
                db.update(TABLE_SONGS, cv, "$COL_ID = ?", arrayOf(item.songId.toString()))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    suspend fun updateSongVolumeAnalysis(
        songId: Long,
        avgVolume: Float,
        peakVolume: Float,
        trackGain: Float,
        albumGain: Float = 1f,
        channelCorrelation: Float = 1.0f,
        recommendedCrossfeed: Float = 0.0f
    ) = withContext(Dispatchers.IO) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put(COL_AVG_VOLUME, avgVolume)
            put(COL_PEAK_VOLUME, peakVolume)
            put(COL_TRACK_GAIN, trackGain)
            put(COL_ALBUM_GAIN, albumGain)
            put(COL_CHANNEL_CORRELATION, channelCorrelation)
            put(COL_RECOMMENDED_CROSSFEED, recommendedCrossfeed)
            put("analysis_version", CURRENT_ANALYSIS_VERSION)
        }
        db.update(TABLE_SONGS, cv, "$COL_ID = ?", arrayOf(songId.toString()))
    }

    suspend fun updateAlbumGain(
        albumName: String,
        artistName: String,
        albumGain: Float
    ) = withContext(Dispatchers.IO) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put(COL_ALBUM_GAIN, albumGain)
        }
        db.update(
            TABLE_SONGS,
            cv,
            "$COL_ALBUM = ? AND $COL_ARTIST = ?",
            arrayOf(albumName, artistName)
        )
    }

    suspend fun updateAlbumCrossfeed(
        albumName: String,
        artistName: String,
        crossfeedAmount: Float
    ) = withContext(Dispatchers.IO) {
        val db = writableDatabase
        val songsInAlbum = getSongsByAlbumAndArtist(albumName, artistName)
        if (songsInAlbum.isEmpty()) return@withContext
        db.beginTransaction()
        try {
            for (song in songsInAlbum) {
                val cv = ContentValues().apply {
                    put(COL_CUSTOM_CROSSFEED, crossfeedAmount.coerceIn(0.0f, 1.0f))
                }
                db.update(TABLE_SONGS, cv, "$COL_ID = ?", arrayOf(song.id.toString()))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    suspend fun resetAlbumCrossfeedToAuto(
        albumName: String,
        artistName: String
    ) = withContext(Dispatchers.IO) {
        val db = writableDatabase
        val songsInAlbum = getSongsByAlbumAndArtist(albumName, artistName)
        if (songsInAlbum.isEmpty()) return@withContext
        db.beginTransaction()
        try {
            for (song in songsInAlbum) {
                val cv = ContentValues().apply {
                    put(COL_CUSTOM_CROSSFEED, -1.0f)
                }
                db.update(TABLE_SONGS, cv, "$COL_ID = ?", arrayOf(song.id.toString()))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private class SongColumnIndices(c: android.database.Cursor) {
        val id = c.getColumnIndex(COL_ID)
        val title = c.getColumnIndex(COL_TITLE)
        val artist = c.getColumnIndex(COL_ARTIST)
        val album = c.getColumnIndex(COL_ALBUM)
        val albumId = c.getColumnIndex(COL_ALBUM_ID)
        val genre = c.getColumnIndex(COL_GENRE)
        val durationMs = c.getColumnIndex(COL_DURATION_MS)
        val contentUri = c.getColumnIndex(COL_CONTENT_URI)
        val artworkUri = c.getColumnIndex(COL_ARTWORK_URI)
        val folderPath = c.getColumnIndex(COL_FOLDER_PATH)
        val fileName = c.getColumnIndex(COL_FILE_NAME)
        val trackNumber = c.getColumnIndex(COL_TRACK_NUMBER)
        val discNumber = c.getColumnIndex(COL_DISC_NUMBER)
        val year = c.getColumnIndex(COL_YEAR)
        val userRating = c.getColumnIndex(COL_USER_RATING)
        val avgVolume = c.getColumnIndex(COL_AVG_VOLUME)
        val peakVolume = c.getColumnIndex(COL_PEAK_VOLUME)
        val trackGain = c.getColumnIndex(COL_TRACK_GAIN)
        val albumGain = c.getColumnIndex(COL_ALBUM_GAIN)
        val albumArtist = c.getColumnIndex(COL_ALBUM_ARTIST)
        val lastModified = c.getColumnIndex(COL_LAST_MODIFIED)
        val channelCorrelation = c.getColumnIndex(COL_CHANNEL_CORRELATION)
        val recommendedCrossfeed = c.getColumnIndex(COL_RECOMMENDED_CROSSFEED)
        val customCrossfeed = c.getColumnIndex(COL_CUSTOM_CROSSFEED)
    }

    private fun cursorToSong(c: android.database.Cursor, idx: SongColumnIndices = SongColumnIndices(c)): Song {
        val id = if (idx.id != -1) c.getLong(idx.id) else 0L
        val rawTitle = if (idx.title != -1) c.getString(idx.title) ?: "" else ""
        val artist = if (idx.artist != -1) c.getString(idx.artist) ?: "" else ""
        val album = if (idx.album != -1) c.getString(idx.album) ?: "" else ""
        val albumId = if (idx.albumId != -1) c.getLong(idx.albumId) else 0L
        val genre = if (idx.genre != -1) c.getString(idx.genre) ?: "" else ""
        val durationMs = if (idx.durationMs != -1) c.getLong(idx.durationMs) else 0L
        val contentUriStr = if (idx.contentUri != -1) c.getString(idx.contentUri) ?: "" else ""
        val artworkUriStr = if (idx.artworkUri != -1) c.getString(idx.artworkUri) else null
        val folderPath = if (idx.folderPath != -1) c.getString(idx.folderPath) ?: "" else ""
        val fileName = if (idx.fileName != -1) c.getString(idx.fileName) ?: "" else ""
        val rawTrackNumber = if (idx.trackNumber != -1) c.getInt(idx.trackNumber) else 0

        val trackAndTitle = com.travelingtunes.app.core.media.TrackNumberExtractor.resolveTrackAndTitle(
            currentTrackNumber = rawTrackNumber,
            title = rawTitle,
            fileName = fileName
        )
        val trackNumber = trackAndTitle.trackNumber
        val title = trackAndTitle.cleanTitle
        val discNumber = if (idx.discNumber != -1) c.getInt(idx.discNumber) else 0
        val year = if (idx.year != -1) c.getInt(idx.year) else 0
        val userRating = if (idx.userRating != -1) c.getInt(idx.userRating) else 0

        val avgVolume = if (idx.avgVolume != -1) c.getFloat(idx.avgVolume) else 0f
        val peakVolume = if (idx.peakVolume != -1) c.getFloat(idx.peakVolume) else 0f
        val trackGain = if (idx.trackGain != -1) c.getFloat(idx.trackGain) else 1f
        val albumGain = if (idx.albumGain != -1) c.getFloat(idx.albumGain) else 1f
        val albumArtist = if (idx.albumArtist != -1) c.getString(idx.albumArtist) ?: "" else ""
        val lastModified = if (idx.lastModified != -1) c.getLong(idx.lastModified) else 0L
        val channelCorrelation = if (idx.channelCorrelation != -1) c.getFloat(idx.channelCorrelation) else -999.0f
        val recommendedCrossfeed = if (idx.recommendedCrossfeed != -1) c.getFloat(idx.recommendedCrossfeed) else 0.0f
        val customCrossfeed = if (idx.customCrossfeed != -1) c.getFloat(idx.customCrossfeed) else -1.0f

        return Song(
            id = id,
            title = title,
            artist = artist,
            album = album,
            albumId = albumId,
            durationMs = durationMs,
            contentUri = contentUriStr.toUri(),
            artworkUri = artworkUriStr?.toUri(),
            userRating = userRating,
            genre = genre,
            folderPath = folderPath,
            fileName = fileName,
            trackNumber = trackNumber,
            discNumber = discNumber,
            year = year,
            avgVolume = avgVolume,
            peakVolume = peakVolume,
            trackGain = trackGain,
            albumGain = albumGain,
            albumArtist = albumArtist,
            lastModified = lastModified,
            channelCorrelation = channelCorrelation,
            recommendedCrossfeed = recommendedCrossfeed,
            customCrossfeed = customCrossfeed
        )
    }
}
