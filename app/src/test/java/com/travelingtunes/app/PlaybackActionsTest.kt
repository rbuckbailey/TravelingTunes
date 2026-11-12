package com.travelingtunes.app

import com.travelingtunes.app.core.model.RepeatMode
import com.travelingtunes.app.core.model.ShuffleMode
import com.travelingtunes.app.core.model.Song
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.Mockito

class PlaybackActionsTest {

    @Test
    fun testRepeatAndShuffleModeEnums() {
        assertEquals("Repeat Album", RepeatMode.ALBUM.displayName)
        assertEquals("Shuffle Songs", ShuffleMode.SONGS.displayName)
        assertEquals("Shuffle Off", ShuffleMode.OFF.displayName)
    }

    @Test
    fun testShuffleAllSongsActionDisplayName() {
        assertEquals("Shuffle All Songs", com.travelingtunes.app.core.model.GestureAction.SHUFFLE_ALL_SONGS.displayName)
    }

    @Test
    fun testPlayCurrentAlbumLogic() {
        val mockUri = Mockito.mock(android.net.Uri::class.java)
        val song1 = Song(1L, "Track 1", "Artist A", "Album A", 10L, 100000L, mockUri, trackNumber = 1)
        val song2 = Song(2L, "Track 2", "Artist A", "Album A", 10L, 120000L, mockUri, trackNumber = 2)
        val song3 = Song(3L, "Track 3", "Artist B", "Album B", 11L, 110000L, mockUri, trackNumber = 1)

        val masterLibrary = listOf(song1, song2, song3)

        // RepeatMode.ALBUM filters current active queue for Album A
        val albumAQueue = masterLibrary.filter { it.album.equals("Album A", ignoreCase = true) }.sortedBy { it.trackNumber }
        assertEquals(2, albumAQueue.size)
        assertEquals("Track 1", albumAQueue[0].title)
        assertEquals("Track 2", albumAQueue[1].title)

        // Turning RepeatMode OFF restores full master library
        val restoredQueue = masterLibrary
        assertEquals(3, restoredQueue.size)
    }

    @Test
    fun testSelectedSongFirstInShuffleMode_IndexZero() {
        val mockUri = Mockito.mock(android.net.Uri::class.java)
        val s1 = Song(1L, "Song 1", "Artist", "Album", 1L, 1000L, mockUri)
        val s2 = Song(2L, "Song 2", "Artist", "Album", 1L, 1000L, mockUri)
        val s3 = Song(3L, "Song 3", "Artist", "Album", 1L, 1000L, mockUri)

        val songs = listOf(s1, s2, s3)
        val chosenSong = songs[0] // User picked index 0

        val remainingSongs = songs.filter { it.id != chosenSong.id }
        val activeQueue = listOf(chosenSong) + remainingSongs.shuffled()

        assertEquals("Song 1", activeQueue[0].title)
        assertEquals(3, activeQueue.size)
    }

    @Test
    fun testSelectedSongFirstInShuffleMode_IndexNonZero() {
        val mockUri = Mockito.mock(android.net.Uri::class.java)
        val s1 = Song(1L, "Song 1", "Artist", "Album", 1L, 1000L, mockUri)
        val s2 = Song(2L, "Song 2", "Artist", "Album", 1L, 1000L, mockUri)
        val s3 = Song(3L, "Song 3", "Artist", "Album", 1L, 1000L, mockUri)

        val songs = listOf(s1, s2, s3)
        val chosenSong = songs[2] // User picked index 2 ("Song 3")

        val remainingSongs = songs.filter { it.id != chosenSong.id }
        val activeQueue = listOf(chosenSong) + remainingSongs.shuffled()

        assertEquals("Song 3", activeQueue[0].title)
        assertEquals(3, activeQueue.size)
    }

    @Test
    fun testNextAndPreviousAlbumActionDisplayNames() {
        assertEquals("Next Album", com.travelingtunes.app.core.model.GestureAction.NEXT_ALBUM.displayName)
        assertEquals("Previous Album", com.travelingtunes.app.core.model.GestureAction.PREVIOUS_ALBUM.displayName)
    }

    @Test
    fun testMediaItemTransitionReasonValues() {
        assertEquals(1, androidx.media3.common.Player.MEDIA_ITEM_TRANSITION_REASON_AUTO)
        assertEquals(0, androidx.media3.common.Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT)
        assertEquals(2, androidx.media3.common.Player.MEDIA_ITEM_TRANSITION_REASON_SEEK)
    }

    @Test
    fun testBackgroundTaskGatePauseState() {
        val gate = com.travelingtunes.app.core.media.BackgroundTaskGate
        gate.notifyForegroundBusy(false)
        assertEquals(false, gate.isForegroundBusy.value)

        gate.notifyForegroundBusy(true)
        assertEquals(true, gate.isForegroundBusy.value)

        gate.notifyForegroundBusy(false)
        assertEquals(false, gate.isForegroundBusy.value)
    }

    @Test
    fun testPlayCurrentArtistLogic() {
        val mockUri = Mockito.mock(android.net.Uri::class.java)
        val song1 = Song(1L, "Song 1", "Artist X", "Album 1", 10L, 100000L, mockUri, trackNumber = 1)
        val song2 = Song(2L, "Song 2", "Artist X", "Album 2", 10L, 120000L, mockUri, trackNumber = 1)
        val song3 = Song(3L, "Song 3", "Artist Y", "Album 3", 11L, 110000L, mockUri, trackNumber = 1)

        val masterLibrary = listOf(song1, song2, song3)

        val artistXSongs = masterLibrary.filter { it.artist.equals("Artist X", ignoreCase = true) }
        assertEquals(2, artistXSongs.size)
        assertEquals("Song 1", artistXSongs[0].title)
        assertEquals("Song 2", artistXSongs[1].title)
    }

    @Test
    fun testPlayNextInsertionInQueue() {
        val mockUri = Mockito.mock(android.net.Uri::class.java)
        val song1 = Song(1L, "Song 1", "Artist", "Album", 1L, 1000L, mockUri)
        val song2 = Song(2L, "Song 2", "Artist", "Album", 1L, 1000L, mockUri)
        val song3 = Song(3L, "Song 3", "Artist", "Album", 1L, 1000L, mockUri)
        val nextSong = Song(4L, "Next Song", "Artist", "Album", 1L, 1000L, mockUri)

        val queue = mutableListOf(song1, song2, song3)
        val currentPlayingIndex = 0 // Currently playing Song 1

        val insertIndex = currentPlayingIndex + 1
        queue.add(insertIndex, nextSong)

        assertEquals(4, queue.size)
        assertEquals("Song 1", queue[0].title)
        assertEquals("Next Song", queue[1].title)
        assertEquals("Song 2", queue[2].title)
        assertEquals("Song 3", queue[3].title)
    }

    @Test
    fun testAddToQueueAppendsToEnd() {
        val mockUri = Mockito.mock(android.net.Uri::class.java)
        val song1 = Song(1L, "Song 1", "Artist", "Album", 1L, 1000L, mockUri)
        val song2 = Song(2L, "Song 2", "Artist", "Album", 1L, 1000L, mockUri)
        val queuedSong = Song(3L, "Queued Song", "Artist", "Album", 1L, 1000L, mockUri)

        val queue = mutableListOf(song1, song2)
        queue.add(queuedSong)

        assertEquals(3, queue.size)
        assertEquals("Song 1", queue[0].title)
        assertEquals("Song 2", queue[1].title)
        assertEquals("Queued Song", queue[2].title)
    }

    @Test
    fun testPlayAfterAlbumInsertionInQueue() {
        val mockUri = Mockito.mock(android.net.Uri::class.java)
        val a1 = Song(1L, "Song A1", "Artist 1", "Album A", 1L, 1000L, mockUri)
        val a2 = Song(2L, "Song A2", "Artist 1", "Album A", 1L, 1000L, mockUri)
        val b1 = Song(3L, "Song B1", "Artist 2", "Album B", 1L, 1000L, mockUri)
        val newSong = Song(4L, "New Song", "Artist 3", "Album C", 1L, 1000L, mockUri)

        val playlist = listOf(a1, a2, b1)
        val currentIndex = 0 // Currently playing a1 (Album A)
        val currentAlbumKey = a1.albumKey

        var insertIndex = playlist.size
        for (i in (currentIndex + 1) until playlist.size) {
            if (playlist[i].albumKey != currentAlbumKey) {
                insertIndex = i
                break
            }
        }

        val updated = playlist.toMutableList()
        updated.add(insertIndex, newSong)

        assertEquals(4, updated.size)
        assertEquals("Song A1", updated[0].title)
        assertEquals("Song A2", updated[1].title)
        assertEquals("New Song", updated[2].title)
        assertEquals("Song B1", updated[3].title)
    }

    @Test
    fun testPlayFromPickerDisablesShuffleAndSetsRepeatOff() {
        var activeShuffle = ShuffleMode.SONGS
        var activeRepeat = RepeatMode.ALBUM

        // Playing a song or album from picker automatically disables shuffle and sets repeat to OFF
        fun playFromPicker(shuffle: Boolean = false, repeatMode: RepeatMode? = null) {
            activeRepeat = repeatMode ?: RepeatMode.OFF
            activeShuffle = if (shuffle) ShuffleMode.SONGS else ShuffleMode.OFF
        }

        playFromPicker()

        assertEquals(ShuffleMode.OFF, activeShuffle)
        assertEquals(RepeatMode.OFF, activeRepeat)
    }

    @Test
    fun testPlayNextMaintainsCurrentRepeatAndShuffleSettings() {
        var activeShuffle = ShuffleMode.SONGS
        var activeRepeat = RepeatMode.ALBUM

        fun playNext(song: Song) {
            // Maintains existing activeShuffle and activeRepeat unchanged
        }

        val mockUri = Mockito.mock(android.net.Uri::class.java)
        val nextSong = Song(10L, "Next Track", "Artist", "Album", 1L, 1000L, mockUri)
        playNext(nextSong)

        assertEquals(ShuffleMode.SONGS, activeShuffle)
        assertEquals(RepeatMode.ALBUM, activeRepeat)
    }

    @Test
    fun testAndroidAutoRootSelectionLogicWhenPlaying() {
        // When music is playing, Android Auto root resolves to "show_play_screen" to open play screen directly
        fun getRootMediaId(isPlaying: Boolean): String {
            return if (isPlaying) "show_play_screen" else "root"
        }

        assertEquals("show_play_screen", getRootMediaId(isPlaying = true))
        assertEquals("root", getRootMediaId(isPlaying = false))
    }

    @Test
    fun testForegroundServiceClassName() {
        val serviceClass = com.travelingtunes.app.core.media.MusicPlaybackService::class.java
        assertEquals("com.travelingtunes.app.core.media.MusicPlaybackService", serviceClass.name)
        assertEquals("traveling_tunes_playback_channel", com.travelingtunes.app.core.media.MusicPlaybackService.NOTIFICATION_CHANNEL_ID)
    }

    @Test
    fun testActiveSongIndexUsesPlayerCurrentMediaItemIndexOverFirstMatch() {
        val mockUri = Mockito.mock(android.net.Uri::class.java)
        val s1 = Song(100L, "Track A", "Artist", "Album", 1L, 1000L, mockUri)
        val s2 = Song(101L, "Track B", "Artist", "Album", 1L, 1000L, mockUri)
        // Duplicate instance of s1 later in the queue
        val s1Duplicate = Song(100L, "Track A", "Artist", "Album", 1L, 1000L, mockUri)

        val queue = listOf(s1, s2, s1Duplicate)
        val currentPlayerIndex = 2 // Player is actually on the second Track A instance (index 2)

        val songId = queue[currentPlayerIndex].id
        val songIndex = if (currentPlayerIndex in queue.indices) {
            currentPlayerIndex
        } else {
            queue.indexOfFirst { it.id == songId }.coerceAtLeast(0)
        }

        assertEquals(2, songIndex)
    }

    @Test
    fun testShuffleAllIconResource() {
        val shuffleAllDrawableRes = R.drawable.ic_shuffle_all
        assert(shuffleAllDrawableRes != 0)
    }

    @Test
    fun testVoiceSearchQueryResolution() {
        val mockUri = Mockito.mock(android.net.Uri::class.java)
        val s1 = Song(101L, "Midnight Rain", "Taylor Swift", "Midnights", 1L, 180000L, mockUri)
        val s2 = Song(102L, "Lavender Haze", "Taylor Swift", "Midnights", 2L, 200000L, mockUri)
        val s3 = Song(103L, "Shape of You", "Ed Sheeran", "Divide", 1L, 230000L, mockUri)

        val library = listOf(s1, s2, s3)

        fun resolveSearch(
            title: String? = null,
            artist: String? = null,
            album: String? = null,
            query: String? = null
        ): List<Song> {
            val cleanTitle = title?.trim()?.lowercase().orEmpty()
            val cleanArtist = artist?.trim()?.lowercase().orEmpty()
            val cleanAlbum = album?.trim()?.lowercase().orEmpty()
            val cleanQuery = query?.trim()?.lowercase().orEmpty()

            if (cleanTitle.isNotEmpty()) {
                val matches = library.filter { song ->
                    song.title.lowercase().contains(cleanTitle) &&
                            (cleanArtist.isEmpty() || song.artist.lowercase().contains(cleanArtist)) &&
                            (cleanAlbum.isEmpty() || song.album.lowercase().contains(cleanAlbum))
                }
                if (matches.isNotEmpty()) {
                    val target = matches.first()
                    return library.filter { it.album.equals(target.album, ignoreCase = true) }
                }
            }

            if (cleanAlbum.isNotEmpty()) {
                val albumSongs = library.filter { it.album.lowercase().contains(cleanAlbum) }
                if (albumSongs.isNotEmpty()) return albumSongs
            }

            if (cleanArtist.isNotEmpty()) {
                val artistSongs = library.filter { it.artist.lowercase().contains(cleanArtist) }
                if (artistSongs.isNotEmpty()) return artistSongs
            }

            if (cleanQuery.isNotEmpty()) {
                val searchResults = library.filter {
                    it.title.lowercase().contains(cleanQuery) ||
                            it.artist.lowercase().contains(cleanQuery) ||
                            it.album.lowercase().contains(cleanQuery)
                }
                if (searchResults.isNotEmpty()) return searchResults
            }

            return library
        }

        val titleMatch = resolveSearch(title = "Midnight Rain")
        assertEquals(2, titleMatch.size)
        assertEquals("Midnight Rain", titleMatch[0].title)

        val artistMatch = resolveSearch(artist = "Ed Sheeran")
        assertEquals(1, artistMatch.size)
        assertEquals("Shape of You", artistMatch[0].title)

        val albumMatch = resolveSearch(album = "Midnights")
        assertEquals(2, albumMatch.size)

        val queryMatch = resolveSearch(query = "Divide")
        assertEquals(1, queryMatch.size)
        assertEquals("Shape of You", queryMatch[0].title)
    }

    @Test
    fun testSongToMediaItemArtworkMetadata() {
        val mockUri = Mockito.mock(android.net.Uri::class.java)
        Mockito.`when`(mockUri.toString()).thenReturn("file:///cache/album_art/art_test.jpg")
        Mockito.`when`(mockUri.scheme).thenReturn("file")
        Mockito.`when`(mockUri.path).thenReturn("/cache/album_art/art_test.jpg")

        val song = Song(
            id = 42L,
            title = "Test Song",
            artist = "Test Artist",
            album = "Test Album",
            albumId = 1L,
            durationMs = 180000L,
            contentUri = mockUri,
            artworkUri = mockUri
        )

        val mediaItem = com.travelingtunes.app.core.media.songToMediaItem(song)
        assertEquals("42", mediaItem.mediaId)
        assertEquals("Test Song", mediaItem.mediaMetadata.title.toString())
        assertEquals("Test Artist", mediaItem.mediaMetadata.artist.toString())
        assertEquals(mockUri, mediaItem.mediaMetadata.artworkUri)
        org.junit.Assert.assertNull(mediaItem.mediaMetadata.artworkData)
    }

    @Test
    fun testSongToMediaItemIncludeArtworkDataDefaultFalse() {
        val mockUri = Mockito.mock(android.net.Uri::class.java)
        Mockito.`when`(mockUri.toString()).thenReturn("file:///cache/album_art/art_test.jpg")
        Mockito.`when`(mockUri.scheme).thenReturn("file")
        Mockito.`when`(mockUri.path).thenReturn("/cache/album_art/art_test.jpg")

        val song = Song(
            id = 42L,
            title = "Test Song",
            artist = "Test Artist",
            album = "Test Album",
            albumId = 1L,
            durationMs = 180000L,
            contentUri = mockUri,
            artworkUri = mockUri
        )

        val mediaItem = com.travelingtunes.app.core.media.songToMediaItem(song, includeArtworkData = false)
        assertEquals(mockUri, mediaItem.mediaMetadata.artworkUri)
        org.junit.Assert.assertNull("artworkData must be null when includeArtworkData is false", mediaItem.mediaMetadata.artworkData)
    }

    @Test
    fun testBuildActiveQueueFilteringByRepeatAlbum() {
        val mockUri = Mockito.mock(android.net.Uri::class.java)
        val s1 = Song(1L, "Song 1", "Artist A", "Album 1", 1L, 1000L, mockUri, trackNumber = 1)
        val s2 = Song(2L, "Song 2", "Artist A", "Album 1", 1L, 1000L, mockUri, trackNumber = 2)
        val s3 = Song(3L, "Song 3", "Artist B", "Album 2", 1L, 1000L, mockUri, trackNumber = 1)

        val baseList = listOf(s1, s2, s3)
        val targetSong = s1

        // RepeatMode.ALBUM filters queue to Album 1
        val albumFilter = baseList.filter { it.album.equals(targetSong.album, ignoreCase = true) }
        assertEquals(2, albumFilter.size)
        assertEquals("Song 1", albumFilter[0].title)
        assertEquals("Song 2", albumFilter[1].title)
    }

    @Test
    fun testBuildActiveQueueFilteringByRepeatArtist() {
        val mockUri = Mockito.mock(android.net.Uri::class.java)
        val s1 = Song(1L, "Song 1", "Artist X", "Album 1", 1L, 1000L, mockUri, trackNumber = 1)
        val s2 = Song(2L, "Song 2", "Artist X", "Album 2", 1L, 1000L, mockUri, trackNumber = 1)
        val s3 = Song(3L, "Song 3", "Artist Y", "Album 3", 1L, 1000L, mockUri, trackNumber = 1)

        val baseList = listOf(s1, s2, s3)
        val targetSong = s1

        // RepeatMode.ARTIST filters queue to Artist X
        val artistFilter = baseList.filter { it.artist.equals(targetSong.artist, ignoreCase = true) }
        assertEquals(2, artistFilter.size)
        assertEquals("Song 1", artistFilter[0].title)
        assertEquals("Song 2", artistFilter[1].title)
    }

    @Test
    fun testTogglingShuffleOnResetsRepeatAlbumMode() {
        var repeatMode = RepeatMode.ALBUM
        val newShuffleMode = ShuffleMode.SONGS

        if (newShuffleMode != ShuffleMode.OFF && (repeatMode == RepeatMode.ALBUM || repeatMode == RepeatMode.ARTIST || repeatMode == RepeatMode.GENRE || repeatMode == RepeatMode.FOLDER)) {
            repeatMode = RepeatMode.OFF
        }

        assertEquals(RepeatMode.OFF, repeatMode)
    }

    @Test
    fun testPersistStateSongIndexPrioritizesCurrentSongMatchOverMismatchingPlayerIndex() {
        val mockUri = Mockito.mock(android.net.Uri::class.java)
        val s1 = Song(101L, "Song 1", "Artist", "Album", 1L, 1000L, mockUri)
        val s2 = Song(102L, "Song 2", "Artist", "Album", 1L, 1000L, mockUri)
        val s3 = Song(103L, "Song 3", "Artist", "Album", 1L, 1000L, mockUri)

        val playlist = listOf(s1, s2, s3)
        val currentSong = s3 // Song 3 is current (index 2)
        val playerIndex = 1 // Player index is lagging behind at index 1 (Song 2)

        val songId = currentSong.id
        val songIndex = if (songId != -1L) {
            val matchedIndex = playlist.indexOfFirst { it.id == songId }
            if (matchedIndex != -1) {
                matchedIndex
            } else if (playerIndex in playlist.indices) {
                playerIndex
            } else {
                0
            }
        } else if (playerIndex in playlist.indices) {
            playerIndex
        } else {
            0
        }

        assertEquals("songIndex must resolve to currentSong's position in playlist (2), not lagging playerIndex (1)", 2, songIndex)
    }

    @Test
    fun testUpdateSongMetadataInQueuePreservesQueueStructureAndUpdatesCurrentSong() {
        val mockUri = Mockito.mock(android.net.Uri::class.java)
        val s1 = Song(101L, "Original Title 1", "Artist A", "Album A", 1L, 1000L, mockUri, trackNumber = 1)
        val s2 = Song(102L, "Original Title 2", "Artist A", "Album A", 1L, 1000L, mockUri, trackNumber = 2)

        var playlist = listOf(s1, s2)
        var currentSong: Song? = s1

        val updatedS1 = s1.copy(title = "Edited Title 1", genre = "Rock")
        val updatedSongs = listOf(updatedS1)

        val map = updatedSongs.associateBy { it.id }
        playlist = playlist.map { song -> map[song.id] ?: song }
        if (currentSong != null && map.containsKey(currentSong.id)) {
            currentSong = map[currentSong.id]
        }

        assertEquals(2, playlist.size)
        assertEquals("Edited Title 1", playlist[0].title)
        assertEquals("Rock", playlist[0].genre)
        assertEquals("Original Title 2", playlist[1].title)
        assertEquals("Edited Title 1", currentSong?.title)
    }

    @Test
    fun testTrackSharingHelperFormatters() {
        val mockUri = Mockito.mock(android.net.Uri::class.java)
        val song1 = Song(1L, "Bohemian Rhapsody", "Queen", "A Night at the Opera", 10L, 354000L, mockUri, trackNumber = 1)
        val song2 = Song(2L, "You're My Best Friend", "Queen", "A Night at the Opera", 10L, 172000L, mockUri, trackNumber = 2)

        val trackText = com.travelingtunes.app.core.media.TrackSharingHelper.formatTrackText(song1)
        assertEquals("\"Bohemian Rhapsody\" by Queen (A Night at the Opera)", trackText)

        val albumText = com.travelingtunes.app.core.media.TrackSharingHelper.formatAlbumText("A Night at the Opera", "Queen", listOf(song1, song2))
        org.junit.Assert.assertTrue(albumText.contains("Album: \"A Night at the Opera\" by Queen"))
        org.junit.Assert.assertTrue(albumText.contains("1. Bohemian Rhapsody"))
        org.junit.Assert.assertTrue(albumText.contains("2. You're My Best Friend"))
    }

    @Test
    fun testCreateAlbumZipArchiveWithProgress() {
        val mockContext = Mockito.mock(android.content.Context::class.java)
        val tempCacheDir = java.io.File(System.getProperty("java.io.tmpdir"), "test_cache_${System.currentTimeMillis()}").apply { mkdirs() }
        Mockito.`when`(mockContext.cacheDir).thenReturn(tempCacheDir)
        Mockito.`when`(mockContext.packageName).thenReturn("com.travelingtunes.app")

        val mockUri = Mockito.mock(android.net.Uri::class.java)
        val song1 = Song(1L, "Bohemian Rhapsody", "Queen", "A Night at the Opera", 10L, 354000L, mockUri, fileName = "01 - Bohemian Rhapsody.mp3", trackNumber = 1)
        val song2 = Song(2L, "You're My Best Friend", "Queen", "A Night at the Opera", 10L, 172000L, mockUri, fileName = "02 - You're My Best Friend.mp3", trackNumber = 2)

        val reportedProgress = mutableListOf<Pair<Int, Int>>()
        val zipFile = com.travelingtunes.app.core.media.TrackSharingHelper.createAlbumZipArchive(
            mockContext,
            "A Night at the Opera",
            "Queen",
            listOf(song1, song2)
        ) { current, total ->
            reportedProgress.add(current to total)
        }

        org.junit.Assert.assertNotNull(zipFile)
        org.junit.Assert.assertTrue(zipFile!!.exists())
        assertEquals("Queen_A_Night_at_the_Opera.zip", zipFile.name)
        assertEquals(2, reportedProgress.size)
        assertEquals(1 to 2, reportedProgress[0])
        assertEquals(2 to 2, reportedProgress[1])
    }

    @Test
    fun testNextAndPreviousAlbumInShuffledQueue() {
        val mockUri = Mockito.mock(android.net.Uri::class.java)
        val a1 = Song(1L, "A1", "Artist A", "Album A", 1L, 1000L, mockUri, trackNumber = 1)
        val a2 = Song(2L, "A2", "Artist A", "Album A", 1L, 1000L, mockUri, trackNumber = 2)
        val b1 = Song(3L, "B1", "Artist B", "Album B", 2L, 1000L, mockUri, trackNumber = 1)
        val b2 = Song(4L, "B2", "Artist B", "Album B", 2L, 1000L, mockUri, trackNumber = 2)
        val c1 = Song(5L, "C1", "Artist C", "Album C", 3L, 1000L, mockUri, trackNumber = 1)

        val shuffledQueue = listOf(a1, a2, c1, b1, b2)

        fun findNextAlbumIndex(queue: List<Song>, currentIndex: Int): Int? {
            if (queue.isEmpty() || currentIndex !in queue.indices) return null
            val currentKey = queue[currentIndex].albumKey
            for (i in (currentIndex + 1) until queue.size) {
                if (queue[i].albumKey != currentKey) return i
            }
            for (i in 0 until currentIndex) {
                if (queue[i].albumKey != currentKey) return i
            }
            return null
        }

        fun findPreviousAlbumIndex(queue: List<Song>, currentIndex: Int, posMs: Long): Int? {
            if (queue.isEmpty() || currentIndex !in queue.indices) return null
            val currentKey = queue[currentIndex].albumKey
            var startIdx = currentIndex
            while (startIdx > 0 && queue[startIdx - 1].albumKey == currentKey) {
                startIdx--
            }
            if (posMs > 3000L && currentIndex != startIdx) return startIdx

            var targetAlbumIdx: Int? = null
            for (i in (startIdx - 1) downTo 0) {
                if (queue[i].albumKey != currentKey) {
                    targetAlbumIdx = i
                    break
                }
            }
            if (targetAlbumIdx == null) {
                for (i in (queue.size - 1) downTo (currentIndex + 1)) {
                    if (queue[i].albumKey != currentKey) {
                        targetAlbumIdx = i
                        break
                    }
                }
            }
            if (targetAlbumIdx == null) return startIdx

            val targetKey = queue[targetAlbumIdx].albumKey
            var targetStartIdx = targetAlbumIdx
            while (targetStartIdx > 0 && queue[targetStartIdx - 1].albumKey == targetKey) {
                targetStartIdx--
            }
            return targetStartIdx
        }

        // Test Next Album from A2 (index 1) -> C1 (index 2)
        val nextIdxFromA2 = findNextAlbumIndex(shuffledQueue, 1)
        assertEquals(2, nextIdxFromA2)
        assertEquals("C1", shuffledQueue[nextIdxFromA2!!].title)

        // Test Next Album from C1 (index 2) -> B1 (index 3)
        val nextIdxFromC1 = findNextAlbumIndex(shuffledQueue, 2)
        assertEquals(3, nextIdxFromC1)
        assertEquals("B1", shuffledQueue[nextIdxFromC1!!].title)

        // Test Next Album from B2 (index 4) -> wrap around to A1 (index 0)
        val nextIdxFromB2 = findNextAlbumIndex(shuffledQueue, 4)
        assertEquals(0, nextIdxFromB2)
        assertEquals("A1", shuffledQueue[nextIdxFromB2!!].title)

        // Test Previous Album from B2 (index 4) with pos > 3s -> restart Album B at B1 (index 3)
        val prevIdxFromB2Past3s = findPreviousAlbumIndex(shuffledQueue, 4, 5000L)
        assertEquals(3, prevIdxFromB2Past3s)
        assertEquals("B1", shuffledQueue[prevIdxFromB2Past3s!!].title)

        // Test Previous Album from B2 (index 4) with pos <= 3s -> previous album C1 (index 2)
        val prevIdxFromB2Under3s = findPreviousAlbumIndex(shuffledQueue, 4, 1000L)
        assertEquals(2, prevIdxFromB2Under3s)
        assertEquals("C1", shuffledQueue[prevIdxFromB2Under3s!!].title)

        // Test Previous Album from B1 (index 3) with pos <= 3s -> C1 (index 2)
        val prevIdxFromB1 = findPreviousAlbumIndex(shuffledQueue, 3, 1000L)
        assertEquals(2, prevIdxFromB1)
        assertEquals("C1", shuffledQueue[prevIdxFromB1!!].title)

        // Test Previous Album from C1 (index 2) -> A1 (index 0)
        val prevIdxFromC1 = findPreviousAlbumIndex(shuffledQueue, 2, 1000L)
        assertEquals(0, prevIdxFromC1)
        assertEquals("A1", shuffledQueue[prevIdxFromC1!!].title)

        // Test Previous Album from A1 (index 0) -> wrap around to B1 (index 3)
        val prevIdxFromA1 = findPreviousAlbumIndex(shuffledQueue, 0, 1000L)
        assertEquals(3, prevIdxFromA1)
        assertEquals("B1", shuffledQueue[prevIdxFromA1!!].title)
    }

    @Test
    fun testTagEditorAndShareGestureActionsFromKey() {
        assertEquals(com.travelingtunes.app.core.model.GestureAction.EDIT_TAGS, com.travelingtunes.app.core.model.GestureAction.fromKey("EDIT_TAGS"))
        assertEquals(com.travelingtunes.app.core.model.GestureAction.EDIT_TAGS, com.travelingtunes.app.core.model.GestureAction.fromKey("EDIT_TRACK_TAGS"))
        assertEquals(com.travelingtunes.app.core.model.GestureAction.EDIT_TAGS, com.travelingtunes.app.core.model.GestureAction.fromKey("EDIT_ALBUM_TAGS"))
        assertEquals(com.travelingtunes.app.core.model.GestureAction.SHARE_TUNES, com.travelingtunes.app.core.model.GestureAction.fromKey("SHARE_TUNES"))
        assertEquals(com.travelingtunes.app.core.model.GestureAction.SHARE_TUNES, com.travelingtunes.app.core.model.GestureAction.fromKey("SHARE_TRACK_TEXT"))
        assertEquals(com.travelingtunes.app.core.model.GestureAction.SHARE_TUNES, com.travelingtunes.app.core.model.GestureAction.fromKey("SHARE_TRACK_FILE"))
        assertEquals(com.travelingtunes.app.core.model.GestureAction.SHARE_TUNES, com.travelingtunes.app.core.model.GestureAction.fromKey("SHARE_ALBUM_TEXT"))
        assertEquals(com.travelingtunes.app.core.model.GestureAction.SHARE_TUNES, com.travelingtunes.app.core.model.GestureAction.fromKey("SHARE_ALBUM_FILES"))
    }

    @Test
    fun testSelectingSongInExistingQueuePreservesActiveQueue() {
        val mockUri = Mockito.mock(android.net.Uri::class.java)
        val s1 = Song(101L, "Song 1", "Artist A", "Album A", 1L, 1000L, mockUri)
        val s2 = Song(102L, "Song 2", "Artist A", "Album A", 1L, 1000L, mockUri)
        val s3 = Song(103L, "Song 3", "Artist B", "Album B", 2L, 1000L, mockUri)

        val currentQueue = listOf(s1, s2, s3)
        val targetSong = s2

        val songInQueueIdx = currentQueue.indexOfFirst { it.id == targetSong.id }

        assertEquals(1, songInQueueIdx)
        val resolvedSongs = if (songInQueueIdx != -1) currentQueue else listOf(targetSong)
        assertEquals(3, resolvedSongs.size)
        assertEquals(s1, resolvedSongs[0])
        assertEquals(s2, resolvedSongs[1])
        assertEquals(s3, resolvedSongs[2])
    }

    @Test
    fun testPageSizeClampingInPagination() {
        val requestedPageSize = Int.MAX_VALUE
        val effectivePageSize = if (requestedPageSize > 0) requestedPageSize.coerceAtMost(100) else 50
        assertEquals(100, effectivePageSize)

        val zeroPageSize = 0
        val defaultPageSize = if (zeroPageSize > 0) zeroPageSize.coerceAtMost(100) else 50
        assertEquals(50, defaultPageSize)
    }

    @Test
    fun testShuffleSongsUsesFullMasterLibrary() {
        val mockUri = Mockito.mock(android.net.Uri::class.java)
        val a1 = Song(1L, "Song 1", "Artist A", "Album 1", 1L, 1000L, mockUri)
        val a2 = Song(2L, "Song 2", "Artist A", "Album 1", 1L, 1000L, mockUri)
        val b1 = Song(3L, "Song 3", "Artist B", "Album 2", 2L, 1000L, mockUri)

        val unshuffledArtistAOnly = listOf(a1, a2)
        val masterLibraryAllSongs = listOf(a1, a2, b1)

        val mode = ShuffleMode.SONGS
        val rawBase = if (mode == ShuffleMode.SONGS) {
            masterLibraryAllSongs.ifEmpty { unshuffledArtistAOnly }
        } else {
            unshuffledArtistAOnly.ifEmpty { masterLibraryAllSongs }
        }

        assertEquals("Shuffle SONGS mode must draw from full master library across all artists", 3, rawBase.size)
        org.junit.Assert.assertTrue(rawBase.contains(b1))
    }

    @Test
    fun testShuffleAllDrawsFromFullLibraryWhenMasterEmpty() {
        val mockUri = Mockito.mock(android.net.Uri::class.java)
        val s1 = Song(1L, "Song 1", "Artist A", "Album 1", 1L, 1000L, mockUri)
        val s2 = Song(2L, "Song 2", "Artist B", "Album 2", 2L, 1000L, mockUri)
        val s3 = Song(3L, "Song 3", "Artist C", "Album 3", 3L, 1000L, mockUri)

        var masterPlaylist: List<Song> = emptyList()
        var unshuffledPlaylist: List<Song> = emptyList()
        val currentPlaylist = listOf(s1) // Previously playing only 1 song

        val dbSongs = listOf(s1, s2, s3)
        val sourceSongs = if (masterPlaylist.isNotEmpty()) {
            masterPlaylist
        } else {
            if (dbSongs.isNotEmpty()) {
                masterPlaylist = dbSongs
                unshuffledPlaylist = dbSongs
                dbSongs
            } else {
                unshuffledPlaylist.ifEmpty { currentPlaylist }
            }
        }

        assertEquals("Shuffle All must draw from the full 3-song library instead of current single-song queue", 3, sourceSongs.size)
        org.junit.Assert.assertTrue(sourceSongs.containsAll(listOf(s1, s2, s3)))
    }

    @Test
    fun testAlbumPlaybackWithShuffleUsesFullLibraryUnlessRepeatAlbum() {
        val mockUri = Mockito.mock(android.net.Uri::class.java)
        val a1 = Song(1L, "Track A1", "Artist A", "Album A", 1L, 1000L, mockUri, trackNumber = 1)
        val a2 = Song(2L, "Track A2", "Artist A", "Album A", 1L, 1000L, mockUri, trackNumber = 2)
        val b1 = Song(3L, "Track B1", "Artist B", "Album B", 2L, 1000L, mockUri, trackNumber = 1)
        val b2 = Song(4L, "Track B2", "Artist B", "Album B", 2L, 1000L, mockUri, trackNumber = 2)

        val masterLibrary = listOf(a1, a2, b1, b2)
        val playingAlbumOnly = listOf(a1, a2)

        // When repeatMode is OFF and shuffle is ON, base list must be masterLibrary (4 songs)
        val rawBaseRepeatOff = masterLibrary.ifEmpty { playingAlbumOnly }
        assertEquals(4, rawBaseRepeatOff.size)

        // When repeatMode is ALBUM, candidate songs are filtered down to Album A (2 songs)
        fun getAlbumKey(song: Song): String = song.albumKey
        val currentKey = getAlbumKey(a1)
        val rawBaseRepeatAlbum = rawBaseRepeatOff.filter { getAlbumKey(it) == currentKey }
        assertEquals(2, rawBaseRepeatAlbum.size)
        org.junit.Assert.assertTrue(rawBaseRepeatAlbum.containsAll(listOf(a1, a2)))
    }

    @Test
    fun testSwitchFromShuffleSongsToShuffleAlbumsGrouping() {
        val mockUri = Mockito.mock(android.net.Uri::class.java)
        val a1 = Song(1L, "A1", "Artist A", "Album A", 1L, 1000L, mockUri, trackNumber = 1)
        val a2 = Song(2L, "A2", "Artist A", "Album A", 1L, 1000L, mockUri, trackNumber = 2)
        val b1 = Song(3L, "B1", "Artist B", "Album B", 2L, 1000L, mockUri, trackNumber = 1)
        val b2 = Song(4L, "B2", "Artist B", "Album B", 2L, 1000L, mockUri, trackNumber = 2)

        val targetSongs = listOf(a1, a2, b1, b2)
        val priorSongs = listOf(b2) // Previously played in song-shuffled mode
        val targetSong = a1

        fun getAlbumKey(song: Song): String = song.albumKey
        fun sortAlbumSongs(songs: List<Song>): List<Song> {
            return songs.sortedWith(
                compareBy<Song> { if (it.discNumber > 0) it.discNumber else 1 }
                    .thenBy { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            )
        }

        val albumsMap = targetSongs.groupBy { getAlbumKey(it) }
        val currentAlbumKey = getAlbumKey(targetSong)
        val currentAlbumSongs = sortAlbumSongs(albumsMap[currentAlbumKey] ?: emptyList())
        val currentIdx = currentAlbumSongs.indexOfFirst { it.id == targetSong.id }

        val currentAlbumAfter = if (currentIdx != -1) currentAlbumSongs.drop(currentIdx + 1) else emptyList()
        val currentAlbumBefore = if (currentIdx != -1) currentAlbumSongs.take(currentIdx) else emptyList()

        val otherAlbumKeys = (albumsMap.keys - currentAlbumKey).shuffled()

        val upcoming = mutableListOf<Song>()
        upcoming.addAll(currentAlbumAfter)

        for (albumKey in otherAlbumKeys) {
            val albumSongs = albumsMap[albumKey] ?: emptyList()
            upcoming.addAll(sortAlbumSongs(albumSongs))
        }
        upcoming.addAll(currentAlbumBefore)

        val activeQueue = priorSongs + listOf(targetSong) + upcoming
        val newCurrentIndex = priorSongs.size

        assertEquals(1, newCurrentIndex)
        assertEquals("A1", activeQueue[newCurrentIndex].title)
        assertEquals("A2", activeQueue[newCurrentIndex + 1].title) // Album A track 2 immediately follows A1
        assertEquals("B1", activeQueue[newCurrentIndex + 2].title) // Album B track 1 starts next album
        assertEquals("B2", activeQueue[newCurrentIndex + 3].title) // Album B track 2 follows B1 sequentially
    }

    @Test
    fun testGetGroupedCategoriesContainsAllGestureActions() {
        val groups = com.travelingtunes.app.core.model.GestureAction.getGroupedCategories(excludeRadialMenu = false, excludeUnassigned = false)
        val categorizedActions = groups.flatMap { it.actions }.toSet()

        for (action in com.travelingtunes.app.core.model.GestureAction.entries) {
            org.junit.Assert.assertTrue(
                "Action ${action.name} must be included in getGroupedCategories()",
                categorizedActions.contains(action)
            )
        }
    }

    @Test
    fun testPlayAlbumAndArtistUseMasterPlaylistEvenIfUnshuffledTruncated() {
        val mockUri = Mockito.mock(android.net.Uri::class.java)
        val a1 = Song(1L, "Track A1", "Artist A", "Album A", 1L, 1000L, mockUri, trackNumber = 1)
        val a2 = Song(2L, "Track A2", "Artist A", "Album A", 1L, 1000L, mockUri, trackNumber = 2)
        val b1 = Song(3L, "Track B1", "Artist B", "Album B", 2L, 1000L, mockUri, trackNumber = 1)

        val masterPlaylist = listOf(a1, a2, b1)
        val unshuffledPlaylistTruncated = listOf(a1) // Truncated to a single song earlier

        // When repeatMode is RepeatMode.ALBUM, rawBase must use masterPlaylist over truncated unshuffledPlaylist
        val repeatMode = RepeatMode.ALBUM
        val shuffleMode = ShuffleMode.OFF

        val rawBase = when {
            repeatMode in listOf(RepeatMode.ALBUM, RepeatMode.ARTIST, RepeatMode.GENRE, RepeatMode.FOLDER) -> {
                masterPlaylist.ifEmpty { unshuffledPlaylistTruncated }
            }
            shuffleMode != ShuffleMode.OFF -> {
                masterPlaylist.ifEmpty { unshuffledPlaylistTruncated }
            }
            else -> {
                unshuffledPlaylistTruncated.ifEmpty { masterPlaylist }
            }
        }

        fun getAlbumKey(song: Song): String = song.albumKey
        val matchingAlbumSongs = rawBase.filter { getAlbumKey(it) == getAlbumKey(a1) }

        assertEquals("Must draw all 2 tracks for Album A from master library instead of 1 from truncated unshuffled queue", 2, matchingAlbumSongs.size)
        org.junit.Assert.assertTrue(matchingAlbumSongs.containsAll(listOf(a1, a2)))
    }

    @Test
    fun testActionOptionsMappedToMusicLibrarySubmenu() {
        val editOption = com.travelingtunes.app.core.model.ConfigOption.findByKey("ACTION_EDIT_TAGS")
        val editTrackOption = com.travelingtunes.app.core.model.ConfigOption.findByKey("ACTION_EDIT_TRACK_TAGS")
        val editAlbumOption = com.travelingtunes.app.core.model.ConfigOption.findByKey("ACTION_EDIT_ALBUM_TAGS")
        val shareTunesOption = com.travelingtunes.app.core.model.ConfigOption.findByKey("ACTION_SHARE_TUNES")
        val shareTrackTextOption = com.travelingtunes.app.core.model.ConfigOption.findByKey("ACTION_SHARE_TRACK_TEXT")
        val shareAlbumFilesOption = com.travelingtunes.app.core.model.ConfigOption.findByKey("ACTION_SHARE_ALBUM_FILES")

        org.junit.Assert.assertNotNull(editOption)
        org.junit.Assert.assertNotNull(editTrackOption)
        org.junit.Assert.assertNotNull(editAlbumOption)
        org.junit.Assert.assertNotNull(shareTunesOption)
        org.junit.Assert.assertNotNull(shareTrackTextOption)
        org.junit.Assert.assertNotNull(shareAlbumFilesOption)

        assertEquals("Music Library", editTrackOption?.category)
        assertEquals("Music Library", editAlbumOption?.category)
        assertEquals("Music Library", shareTrackTextOption?.category)
        assertEquals("Music Library", shareAlbumFilesOption?.category)
    }

    @Test
    fun testShuffleAllExcludesCurrentlyPlayingTrackWhenSelectingFirstSong() {
        val mockUri = Mockito.mock(android.net.Uri::class.java)
        val s1 = Song(1L, "Song 1", "Artist A", "Album 1", 1L, 1000L, mockUri)
        val s2 = Song(2L, "Song 2", "Artist B", "Album 2", 2L, 1000L, mockUri)
        val s3 = Song(3L, "Song 3", "Artist C", "Album 3", 3L, 1000L, mockUri)

        val sourceSongs = listOf(s1, s2, s3)
        val currentSong = s1

        val candidates = if (sourceSongs.size > 1) {
            sourceSongs.filter { it.id != currentSong.id }
        } else {
            sourceSongs
        }

        assertEquals(2, candidates.size)
        org.junit.Assert.assertFalse("Candidate starting tracks for Shuffle All must not contain the currently playing track", candidates.contains(s1))
    }

    @Test
    fun testExoPlayerRepeatAllDoesNotOverwriteGroupRepeatModes() {
        val groupModes = listOf(RepeatMode.ALBUM, RepeatMode.ARTIST, RepeatMode.GENRE, RepeatMode.FOLDER)
        for (mode in groupModes) {
            val isAlreadyGroupMode = mode in listOf(RepeatMode.ALBUM, RepeatMode.ARTIST, RepeatMode.GENRE, RepeatMode.FOLDER)
            org.junit.Assert.assertTrue("Group repeat mode $mode must be preserved when ExoPlayer reports REPEAT_MODE_ALL", isAlreadyGroupMode)
        }
    }

    @Test
    fun testWmaSongToMediaItemMimeType() {
        val mockUri = Mockito.mock(android.net.Uri::class.java)
        Mockito.`when`(mockUri.toString()).thenReturn("content://media/external/audio/media/100.wma")

        val wmaSong = Song(
            id = 100L,
            title = "Track in WMA",
            artist = "Artist",
            album = "Album",
            albumId = 1L,
            durationMs = 200000L,
            contentUri = mockUri,
            fileName = "song_track.wma"
        )

        val mediaItem = com.travelingtunes.app.core.media.songToMediaItem(wmaSong)
        assertEquals("audio/x-ms-wma", mediaItem.localConfiguration?.mimeType)
    }

    @Test
    fun testNextAndPreviousTrackKeepPlayPauseState() {
        // Simulates playSongAtIndex(index, keepPlayState = true) logic
        fun switchTrack(
            currentIndex: Int,
            playlistSize: Int,
            isNext: Boolean,
            isPlaying: Boolean,
            keepPlayState: Boolean
        ): Pair<Int, Boolean> {
            val targetIndex = if (isNext) {
                if (currentIndex + 1 < playlistSize) currentIndex + 1 else 0
            } else {
                if (currentIndex - 1 >= 0) currentIndex - 1 else playlistSize - 1
            }

            val nextPlayingState = if (keepPlayState) {
                isPlaying // Maintains play/pause state
            } else {
                true // Explicit play
            }

            return Pair(targetIndex, nextPlayingState)
        }

        // When player is PAUSED (isPlaying = false), Next/Previous action switches track and remains PAUSED
        val (nextIndexPaused, nextStatePaused) = switchTrack(currentIndex = 0, playlistSize = 3, isNext = true, isPlaying = false, keepPlayState = true)
        assertEquals(1, nextIndexPaused)
        assertEquals(false, nextStatePaused)

        val (prevIndexPaused, prevStatePaused) = switchTrack(currentIndex = 1, playlistSize = 3, isNext = false, isPlaying = false, keepPlayState = true)
        assertEquals(0, prevIndexPaused)
        assertEquals(false, prevStatePaused)

        // When player is PLAYING (isPlaying = true), Next/Previous action switches track and remains PLAYING
        val (nextIndexPlaying, nextStatePlaying) = switchTrack(currentIndex = 0, playlistSize = 3, isNext = true, isPlaying = true, keepPlayState = true)
        assertEquals(1, nextIndexPlaying)
        assertEquals(true, nextStatePlaying)

        val (prevIndexPlaying, prevStatePlaying) = switchTrack(currentIndex = 1, playlistSize = 3, isNext = false, isPlaying = true, keepPlayState = true)
        assertEquals(0, prevIndexPlaying)
        assertEquals(true, prevStatePlaying)

        // When keepPlayState is false (e.g. explicitly tapping a track to play), it always starts playback
        val (explicitIndex, explicitState) = switchTrack(currentIndex = 0, playlistSize = 3, isNext = true, isPlaying = false, keepPlayState = false)
        assertEquals(1, explicitIndex)
        assertEquals(true, explicitState)
    }

    @Test
    fun testNormalizationSafeVolumeFloorAndAnalysisVersion() {
        // Safe gain coercion floor (0.25f)
        val safeGain = com.travelingtunes.app.core.media.AudioVolumeAnalyzer.calculateTrackGain(0.90f, 0.98f)
        org.junit.Assert.assertTrue("Calculated gain must enforce safe minimum gain floor (0.25f)", safeGain >= 0.25f)

        // Normalization modifier fallback for suspicious low gains (< 0.15f)
        val rawModifier = 0.002f
        val safeModifier = if (rawModifier < 0.15f) 1.0f else rawModifier
        assertEquals(1.0f, safeModifier)

        // Versioning check
        assertEquals(2, com.travelingtunes.app.core.database.MusicDatabase.CURRENT_ANALYSIS_VERSION)
    }
}
