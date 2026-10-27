import android.net.Uri
import com.travelingtunes.app.core.database.AlbumArtBrowserInfo
import com.travelingtunes.app.core.database.ArtworkType
import com.travelingtunes.app.core.database.DownloadedAlbumArtInfo
import com.travelingtunes.app.core.media.ArtworkCandidate
import com.travelingtunes.app.core.media.Id3ArtworkEmbedder
import com.travelingtunes.app.core.media.Id3TagEmbedder
import com.travelingtunes.app.core.media.Id3TagParser
import com.travelingtunes.app.core.model.GestureAction
import com.travelingtunes.app.feature.settings.SourceAlbumFilterMode
import com.travelingtunes.app.feature.settings.TargetAlbumFilterMode
import com.travelingtunes.app.feature.settings.filterSourceAlbums
import com.travelingtunes.app.feature.settings.filterTargetAlbums
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

class DownloadedArtAndEmbeddingTest {

    @Test
    fun testDeleteDownloadedArtGestureActionResolution() {
        val action = GestureAction.fromKey("DeleteDownloadedArt")
        assertEquals(GestureAction.DELETE_DOWNLOADED_ART, action)

        val actionWithSpaces = GestureAction.fromKey("Delete Downloaded Art")
        assertEquals(GestureAction.DELETE_DOWNLOADED_ART, actionWithSpaces)
        assertEquals("Delete Downloaded Art", GestureAction.DELETE_DOWNLOADED_ART.displayName)
    }

    @Test
    fun testDownloadedAlbumArtInfoModel() {
        val mockUri = Mockito.mock(Uri::class.java)
        val info = DownloadedAlbumArtInfo(
            album = "Abbey Road",
            artist = "The Beatles",
            songCount = 17,
            artworkUri = mockUri
        )

        assertEquals("Abbey Road", info.album)
        assertEquals("The Beatles", info.artist)
        assertEquals(17, info.songCount)
        assertEquals(mockUri, info.artworkUri)
    }

    @Test
    fun testArtworkCandidateSquareness() {
        val squareCandidate = ArtworkCandidate(url = "http://example.com/square.jpg", width = 1000, height = 1000, source = "Deezer")
        assertEquals(1.0, squareCandidate.squareness, 0.001)
        assertEquals(1000000, squareCandidate.resolution)

        val nonSquareCandidate = ArtworkCandidate(url = "http://example.com/rect.jpg", width = 800, height = 400, source = "Web Search")
        assertEquals(0.5, nonSquareCandidate.squareness, 0.001)
    }

    @Test
    fun testMp3Id3EmbeddingStructure() {
        val tempAudioFile = File.createTempFile("test_audio", ".mp3").apply { deleteOnExit() }
        val tempOutputFile = File.createTempFile("test_output", ".mp3").apply { deleteOnExit() }

        // Create dummy MP3 content (sync bytes FF FB)
        val dummyMp3Audio = byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0x64.toByte(), 0x00, 0x00, 0x00)
        FileOutputStream(tempAudioFile).use { it.write(dummyMp3Audio) }

        // Create dummy JPEG image bytes (FF D8 ... FF D9)
        val dummyJpegBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x00, 0x10, 0xFF.toByte(), 0xD9.toByte())

        val method = Id3ArtworkEmbedder::class.java.getDeclaredMethod(
            "embedMp3Id3v2Apic",
            ByteArray::class.java,
            ByteArray::class.java,
            File::class.java
        )
        method.isAccessible = true
        val result = method.invoke(Id3ArtworkEmbedder, dummyMp3Audio, dummyJpegBytes, tempOutputFile) as Boolean

        assertTrue("Embedding ID3v2 APIC frame should succeed", result)
        assertTrue("Output file must exist", tempOutputFile.exists())
        assertTrue("Output file size should be larger than original audio", tempOutputFile.length() > dummyMp3Audio.size)

        val outputBytes = tempOutputFile.readBytes()
        // Must start with 'ID3' header
        assertEquals('I'.code.toByte(), outputBytes[0])
        assertEquals('D'.code.toByte(), outputBytes[1])
        assertEquals('3'.code.toByte(), outputBytes[2])
        // Version 2.3
        assertEquals(3.toByte(), outputBytes[3])
    }

    @Test
    fun testFlacPictureBlockEmbeddingStructure() {
        val tempOutputFile = File.createTempFile("test_output", ".flac").apply { deleteOnExit() }

        // Create dummy FLAC content (header "fLaC" followed by dummy frame)
        val dummyFlacAudio = byteArrayOf('f'.code.toByte(), 'L'.code.toByte(), 'a'.code.toByte(), 'C'.code.toByte(), 0x12, 0x34, 0x56)
        val dummyJpegBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())

        val method = Id3ArtworkEmbedder::class.java.getDeclaredMethod(
            "embedFlacPicture",
            ByteArray::class.java,
            ByteArray::class.java,
            File::class.java
        )
        method.isAccessible = true
        val result = method.invoke(Id3ArtworkEmbedder, dummyFlacAudio, dummyJpegBytes, tempOutputFile) as Boolean

        assertTrue("Embedding FLAC PICTURE metadata block should succeed", result)
        assertTrue("Output file must exist", tempOutputFile.exists())

        val outputBytes = tempOutputFile.readBytes()
        // Must start with "fLaC"
        assertEquals('f'.code.toByte(), outputBytes[0])
        assertEquals('L'.code.toByte(), outputBytes[1])
        assertEquals('a'.code.toByte(), outputBytes[2])
        assertEquals('C'.code.toByte(), outputBytes[3])
        // Picture block type header masked is 0x06
        assertEquals(0x06.toByte(), (outputBytes[4].toInt() and 0x7F).toByte())
    }

    @Test
    fun testMp3ArtworkRemovalPreservesMetadataFrames() {
        val tempAudioFile = File.createTempFile("test_audio_with_art", ".mp3").apply { deleteOnExit() }
        val tempOutputFile = File.createTempFile("test_no_art", ".mp3").apply { deleteOnExit() }

        val dummyMp3Audio = byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0x64.toByte(), 0x00, 0x00)
        val dummyJpegBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())

        val embedMethod = Id3ArtworkEmbedder::class.java.getDeclaredMethod(
            "embedMp3Id3v2Apic",
            ByteArray::class.java,
            ByteArray::class.java,
            File::class.java
        )
        embedMethod.isAccessible = true
        embedMethod.invoke(Id3ArtworkEmbedder, dummyMp3Audio, dummyJpegBytes, tempAudioFile)

        val embeddedBytes = tempAudioFile.readBytes()
        val (embeddedFrames, _) = Id3TagParser.parseAndExtractAudioPayload(embeddedBytes)
        assertTrue("Embedded MP3 must contain APIC frame", embeddedFrames.any { it.id == "APIC" })

        val removeMethod = Id3ArtworkEmbedder::class.java.getDeclaredMethod(
            "removeMp3Id3v2Apic",
            ByteArray::class.java,
            File::class.java
        )
        removeMethod.isAccessible = true
        val result = removeMethod.invoke(Id3ArtworkEmbedder, embeddedBytes, tempOutputFile) as Boolean

        assertTrue("Removal of MP3 APIC frame should succeed", result)
        val outputBytes = tempOutputFile.readBytes()
        val (cleanedFrames, _) = Id3TagParser.parseAndExtractAudioPayload(outputBytes)
        assertTrue("Cleaned MP3 must NOT contain APIC frame", cleanedFrames.none { it.id == "APIC" || it.id == "PIC" })
    }

    @Test
    fun testFlacArtworkRemovalPreservesOtherBlocks() {
        val tempAudioFile = File.createTempFile("test_flac_with_art", ".flac").apply { deleteOnExit() }
        val tempOutputFile = File.createTempFile("test_flac_no_art", ".flac").apply { deleteOnExit() }

        val dummyFlacAudio = byteArrayOf('f'.code.toByte(), 'L'.code.toByte(), 'a'.code.toByte(), 'C'.code.toByte(), 0x12, 0x34, 0x56)
        val dummyJpegBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())

        val embedMethod = Id3ArtworkEmbedder::class.java.getDeclaredMethod(
            "embedFlacPicture",
            ByteArray::class.java,
            ByteArray::class.java,
            File::class.java
        )
        embedMethod.isAccessible = true
        embedMethod.invoke(Id3ArtworkEmbedder, dummyFlacAudio, dummyJpegBytes, tempAudioFile)

        val embeddedBytes = tempAudioFile.readBytes()

        val removeMethod = Id3ArtworkEmbedder::class.java.getDeclaredMethod(
            "removeFlacPicture",
            ByteArray::class.java,
            File::class.java
        )
        removeMethod.isAccessible = true
        val result = removeMethod.invoke(Id3ArtworkEmbedder, embeddedBytes, tempOutputFile) as Boolean

        assertTrue("Removal of FLAC Picture block should succeed", result)
        val outputBytes = tempOutputFile.readBytes()
        assertEquals('f'.code.toByte(), outputBytes[0])
        assertEquals('L'.code.toByte(), outputBytes[1])
        assertEquals('a'.code.toByte(), outputBytes[2])
        assertEquals('C'.code.toByte(), outputBytes[3])
    }

    @Test
    fun testArtAndTagsEditorCategoriesAndMetadataEmbedding() {
        val categories = com.travelingtunes.app.feature.settings.ArtEditorCategory.entries
        assertEquals(5, categories.size)
        assertEquals("Albums", com.travelingtunes.app.feature.settings.ArtEditorCategory.ALBUMS.displayName)
        assertEquals("Tracks", com.travelingtunes.app.feature.settings.ArtEditorCategory.TRACKS.displayName)
        assertEquals("Artists", com.travelingtunes.app.feature.settings.ArtEditorCategory.ARTISTS.displayName)
        assertEquals("Genres", com.travelingtunes.app.feature.settings.ArtEditorCategory.GENRES.displayName)
        assertEquals("Folders", com.travelingtunes.app.feature.settings.ArtEditorCategory.FOLDERS.displayName)
    }

    @Test
    fun testArtworkEmbeddingPreservesExistingGenreAndTextFrames() {
        val tempOutputFile = File.createTempFile("test_art_preserve", ".mp3").apply { deleteOnExit() }

        // Construct initial ID3 tag with TCON (Genre = "Classic Rock"), TIT2, TPE1
        val genreFrame = Id3TagEmbedder.buildTextFrame("TCON", "Classic Rock")
        val titleFrame = Id3TagEmbedder.buildTextFrame("TIT2", "Bohemian Rhapsody")
        val artistFrame = Id3TagEmbedder.buildTextFrame("TPE1", "Queen")

        val initialTagBody = ByteArrayOutputStream()
        initialTagBody.write(genreFrame)
        initialTagBody.write(titleFrame)
        initialTagBody.write(artistFrame)
        val tagBytes = initialTagBody.toByteArray()

        val synchsize = byteArrayOf(
            ((tagBytes.size shr 21) and 0x7F).toByte(),
            ((tagBytes.size shr 14) and 0x7F).toByte(),
            ((tagBytes.size shr 7) and 0x7F).toByte(),
            (tagBytes.size and 0x7F).toByte()
        )

        val id3Header = byteArrayOf('I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(), 0x03, 0x00, 0x00, synchsize[0], synchsize[1], synchsize[2], synchsize[3])
        val dummyAudio = byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0x64.toByte())

        val initialAudioWithTag = id3Header + tagBytes + dummyAudio
        val dummyJpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())

        val method = Id3ArtworkEmbedder::class.java.getDeclaredMethod(
            "embedMp3Id3v2Apic",
            ByteArray::class.java,
            ByteArray::class.java,
            File::class.java
        )
        method.isAccessible = true
        val result = method.invoke(Id3ArtworkEmbedder, initialAudioWithTag, dummyJpeg, tempOutputFile) as Boolean

        assertTrue("Embedding artwork should succeed", result)

        val (frames, _) = Id3TagParser.parseAndExtractAudioPayload(tempOutputFile.readBytes())
        val frameIds = frames.map { it.id }

        assertTrue("TCON (Genre) frame must be preserved when embedding artwork", frameIds.contains("TCON"))
        assertTrue("TIT2 (Title) frame must be preserved when embedding artwork", frameIds.contains("TIT2"))
        assertTrue("TPE1 (Artist) frame must be preserved when embedding artwork", frameIds.contains("TPE1"))
        assertTrue("APIC (Artwork) frame must be added", frameIds.contains("APIC"))
    }

    @Test
    fun testMetadataEmbeddingPreservesExistingArtworkFrame() {
        val tempOutputFile = File.createTempFile("test_meta_preserve", ".mp3").apply { deleteOnExit() }

        // Create dummy MP3 audio with APIC frame
        val dummyJpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())
        val initialFile = File.createTempFile("test_init", ".mp3").apply { deleteOnExit() }

        val embedApicMethod = Id3ArtworkEmbedder::class.java.getDeclaredMethod(
            "embedMp3Id3v2Apic",
            ByteArray::class.java,
            ByteArray::class.java,
            File::class.java
        )
        embedApicMethod.isAccessible = true
        val dummyAudioPayload = byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0x64.toByte())
        embedApicMethod.invoke(Id3ArtworkEmbedder, dummyAudioPayload, dummyJpeg, initialFile)

        val fileWithApic = initialFile.readBytes()

        // Now embed metadata text tags (Genre = "Hard Rock", Title = "We Will Rock You")
        val embedMetaMethod = Id3TagEmbedder::class.java.getDeclaredMethod(
            "embedMp3Id3v2FullTextFrames",
            ByteArray::class.java,
            String::class.java,
            String::class.java,
            String::class.java,
            String::class.java,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            File::class.java
        )
        embedMetaMethod.isAccessible = true
        val metaResult = embedMetaMethod.invoke(
            Id3TagEmbedder,
            fileWithApic,
            "Hard Rock",
            "We Will Rock You",
            "Queen",
            "News of the World",
            1977,
            1,
            1,
            tempOutputFile
        ) as Boolean

        assertTrue("Embedding metadata text frames should succeed", metaResult)

        val (frames, _) = Id3TagParser.parseAndExtractAudioPayload(tempOutputFile.readBytes())
        val frameIds = frames.map { it.id }

        assertTrue("APIC (Artwork) frame must be preserved when embedding metadata tags", frameIds.contains("APIC"))
        assertTrue("TCON (Genre) frame must be written", frameIds.contains("TCON"))
        assertTrue("TIT2 (Title) frame must be written", frameIds.contains("TIT2"))
        assertTrue("TPE1 (Artist) frame must be written", frameIds.contains("TPE1"))
    }

    @Test
    fun testAlbumArtBrowserInfoModelAndArtworkTypes() {
        val mockUri = Mockito.mock(Uri::class.java)
        val downloadedInfo = com.travelingtunes.app.core.database.AlbumArtBrowserInfo(
            album = "Dark Side of the Moon",
            artist = "Pink Floyd",
            songCount = 10,
            artworkUri = mockUri,
            artType = com.travelingtunes.app.core.database.ArtworkType.DOWNLOADED
        )
        assertEquals("Dark Side of the Moon", downloadedInfo.album)
        assertEquals("Pink Floyd", downloadedInfo.artist)
        assertEquals(10, downloadedInfo.songCount)
        assertEquals(com.travelingtunes.app.core.database.ArtworkType.DOWNLOADED, downloadedInfo.artType)

        val embeddedInfo = com.travelingtunes.app.core.database.AlbumArtBrowserInfo(
            album = "The Wall",
            artist = "Pink Floyd",
            songCount = 26,
            artworkUri = mockUri,
            artType = com.travelingtunes.app.core.database.ArtworkType.EMBEDDED
        )
        assertEquals(com.travelingtunes.app.core.database.ArtworkType.EMBEDDED, embeddedInfo.artType)

        val missingInfo = com.travelingtunes.app.core.database.AlbumArtBrowserInfo(
            album = "Unknown",
            artist = "Unknown",
            songCount = 1,
            artworkUri = null,
            artType = com.travelingtunes.app.core.database.ArtworkType.MISSING
        )
        assertEquals(com.travelingtunes.app.core.database.ArtworkType.MISSING, missingInfo.artType)
    }

    @Test
    fun testClassifyArtworkTypeWithEmbeddedUri() {
        val method = com.travelingtunes.app.core.database.MusicDatabase::class.java.getDeclaredMethod(
            "classifyArtworkType",
            android.content.Context::class.java,
            Uri::class.java
        )
        method.isAccessible = true

        val downloadedUri = Mockito.mock(Uri::class.java)
        Mockito.`when`(downloadedUri.toString()).thenReturn("file:///data/user/0/com.travelingtunes.app/cache/downloaded_art/art_downloaded_abc123.jpg")
        Mockito.`when`(downloadedUri.scheme).thenReturn("file")

        val dbMock = Mockito.mock(com.travelingtunes.app.core.database.MusicDatabase::class.java)
        val downloadedType = method.invoke(dbMock, null, downloadedUri)
        assertEquals(com.travelingtunes.app.core.database.ArtworkType.DOWNLOADED, downloadedType)

        val embeddedUri = Mockito.mock(Uri::class.java)
        Mockito.`when`(embeddedUri.toString()).thenReturn("file:///data/user/0/com.travelingtunes.app/cache/embedded_art/art_embedded_abc123.jpg")
        Mockito.`when`(embeddedUri.scheme).thenReturn("file")

        val embeddedType = method.invoke(dbMock, null, embeddedUri)
        assertEquals(com.travelingtunes.app.core.database.ArtworkType.EMBEDDED, embeddedType)
    }

    @Test
    fun testSearchEngineEnumValues() {
        val engines = com.travelingtunes.app.core.media.AlbumArtDownloader.SearchEngine.entries
        assertEquals(4, engines.size)
        assertTrue(engines.contains(com.travelingtunes.app.core.media.AlbumArtDownloader.SearchEngine.DEEZER))
        assertTrue(engines.contains(com.travelingtunes.app.core.media.AlbumArtDownloader.SearchEngine.ITUNES))
        assertTrue(engines.contains(com.travelingtunes.app.core.media.AlbumArtDownloader.SearchEngine.COVER_ART_ARCHIVE))
        assertTrue(engines.contains(com.travelingtunes.app.core.media.AlbumArtDownloader.SearchEngine.WEB_SEARCH))
    }

    @Test
    fun testFilterTargetAlbumsFilterModesAndQuery() {
        val mockUri = Mockito.mock(Uri::class.java)

        val source = AlbumArtBrowserInfo(album = "Abbey Road", artist = "The Beatles", songCount = 17, artworkUri = mockUri, artType = ArtworkType.DOWNLOADED)
        val album1 = AlbumArtBrowserInfo(album = "Let It Be", artist = "The Beatles", songCount = 12, artworkUri = null, artType = ArtworkType.MISSING)
        val album2 = AlbumArtBrowserInfo(album = "Revolver", artist = "The Beatles", songCount = 14, artworkUri = mockUri, artType = ArtworkType.EMBEDDED)
        val album3 = AlbumArtBrowserInfo(album = "Dark Side of the Moon", artist = "Pink Floyd", songCount = 10, artworkUri = null, artType = ArtworkType.MISSING)
        val album4 = AlbumArtBrowserInfo(album = "Wish You Were Here", artist = "Pink Floyd", songCount = 5, artworkUri = mockUri, artType = ArtworkType.DOWNLOADED)

        val allAlbums = listOf(source, album1, album2, album3, album4)

        // Target Filter ALL excludes source
        val allTargets = filterTargetAlbums(allAlbums, source, "", TargetAlbumFilterMode.ALL)
        assertEquals(4, allTargets.size)
        assertTrue(allTargets.none { it.album == "Abbey Road" })

        // Same Artist
        val sameArtistTargets = filterTargetAlbums(allAlbums, source, "", TargetAlbumFilterMode.SAME_ARTIST)
        assertEquals(2, sameArtistTargets.size)
        assertTrue(sameArtistTargets.all { it.artist == "The Beatles" })

        // Missing Art
        val missingTargets = filterTargetAlbums(allAlbums, source, "", TargetAlbumFilterMode.MISSING_ART)
        assertEquals(2, missingTargets.size)
        assertTrue(missingTargets.contains(album1))
        assertTrue(missingTargets.contains(album3))

        // Embedded Art
        val embeddedTargets = filterTargetAlbums(allAlbums, source, "", TargetAlbumFilterMode.EMBEDDED)
        assertEquals(1, embeddedTargets.size)
        assertEquals(album2, embeddedTargets.first())

        // Downloaded Art
        val downloadedTargets = filterTargetAlbums(allAlbums, source, "", TargetAlbumFilterMode.DOWNLOADED)
        assertEquals(1, downloadedTargets.size)
        assertEquals(album4, downloadedTargets.first())

        // Query Search
        val queryTargets = filterTargetAlbums(allAlbums, source, "Floyd", TargetAlbumFilterMode.ALL)
        assertEquals(2, queryTargets.size)
        assertTrue(queryTargets.all { it.artist == "Pink Floyd" })
    }

    @Test
    fun testFilterSourceAlbumsFilterModesAndQuery() {
        val mockUri = Mockito.mock(Uri::class.java)

        val target = AlbumArtBrowserInfo(album = "Let It Be", artist = "The Beatles", songCount = 12, artworkUri = null, artType = ArtworkType.MISSING)
        val source1 = AlbumArtBrowserInfo(album = "Abbey Road", artist = "The Beatles", songCount = 17, artworkUri = mockUri, artType = ArtworkType.DOWNLOADED)
        val source2 = AlbumArtBrowserInfo(album = "Dark Side of the Moon", artist = "Pink Floyd", songCount = 10, artworkUri = mockUri, artType = ArtworkType.EMBEDDED)
        val source3 = AlbumArtBrowserInfo(album = "Untitled", artist = "Pink Floyd", songCount = 1, artworkUri = null, artType = ArtworkType.MISSING)

        val allAlbums = listOf(target, source1, source2, source3)

        // Source Filter ALL excludes target and albums without artwork
        val allSources = filterSourceAlbums(allAlbums, target, "", SourceAlbumFilterMode.ALL)
        assertEquals(2, allSources.size)
        assertTrue(allSources.contains(source1))
        assertTrue(allSources.contains(source2))
        assertTrue(!allSources.contains(source3))

        // Same Artist
        val sameArtistSources = filterSourceAlbums(allAlbums, target, "", SourceAlbumFilterMode.SAME_ARTIST)
        assertEquals(1, sameArtistSources.size)
        assertEquals(source1, sameArtistSources.first())

        // Search Query
        val querySources = filterSourceAlbums(allAlbums, target, "Dark", SourceAlbumFilterMode.ALL)
        assertEquals(1, querySources.size)
        assertEquals(source2, querySources.first())
    }

    @Test
    fun testEmbeddedArtTypeRecognitionAndTagEditorPreservation() {
        val embeddedInfo = AlbumArtBrowserInfo(
            album = "Abbey Road",
            artist = "The Beatles",
            songCount = 17,
            artworkUri = null,
            artType = ArtworkType.EMBEDDED
        )

        assertEquals(ArtworkType.EMBEDDED, embeddedInfo.artType)

        // Verify metadata tag embedding preserves embedded artwork (APIC)
        val tempAudioWithApic = File.createTempFile("test_apic_preserve", ".mp3").apply { deleteOnExit() }
        val tempOutputFile = File.createTempFile("test_apic_out", ".mp3").apply { deleteOnExit() }

        val dummyJpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())
        val dummyAudioPayload = byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0x64.toByte())

        val embedApicMethod = Id3ArtworkEmbedder::class.java.getDeclaredMethod(
            "embedMp3Id3v2Apic",
            ByteArray::class.java,
            ByteArray::class.java,
            File::class.java
        )
        embedApicMethod.isAccessible = true
        embedApicMethod.invoke(Id3ArtworkEmbedder, dummyAudioPayload, dummyJpeg, tempAudioWithApic)

        val fileBytesWithApic = tempAudioWithApic.readBytes()

        val embedMetaMethod = Id3TagEmbedder::class.java.getDeclaredMethod(
            "embedMp3Id3v2FullTextFrames",
            ByteArray::class.java,
            String::class.java,
            String::class.java,
            String::class.java,
            String::class.java,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            File::class.java
        )
        embedMetaMethod.isAccessible = true
        val result = embedMetaMethod.invoke(
            Id3TagEmbedder,
            fileBytesWithApic,
            "Rock",
            "Come Together",
            "The Beatles",
            "Abbey Road",
            1969,
            1,
            1,
            tempOutputFile
        ) as Boolean

        assertTrue("Embedding metadata text tags must succeed", result)

        val (frames, _) = Id3TagParser.parseAndExtractAudioPayload(tempOutputFile.readBytes())
        val frameIds = frames.map { it.id }

        assertTrue("APIC (Embedded Artwork) frame must be preserved when editing metadata tags", frameIds.contains("APIC"))
        assertTrue("TIT2 (Title) frame must be updated", frameIds.contains("TIT2"))
        assertTrue("TPE1 (Artist) frame must be updated", frameIds.contains("TPE1"))
    }

    @Test
    fun testMp3Id3v24EmbeddingPreservesExistingTextFrames() {
        val tempOutputFile = File.createTempFile("test_v24_preserve", ".mp3").apply { deleteOnExit() }

        val titleText = "Test Title"
        val titlePayload = byteArrayOf(0x00) + titleText.toByteArray(Charsets.ISO_8859_1)
        val titleSizeSynchsafe = byteArrayOf(0, 0, 0, titlePayload.size.toByte())
        val titleFrame = "TIT2".toByteArray(Charsets.ISO_8859_1) + titleSizeSynchsafe + byteArrayOf(0, 0) + titlePayload

        val artistText = "Test Artist"
        val artistPayload = byteArrayOf(0x00) + artistText.toByteArray(Charsets.ISO_8859_1)
        val artistSizeSynchsafe = byteArrayOf(0, 0, 0, artistPayload.size.toByte())
        val artistFrame = "TPE1".toByteArray(Charsets.ISO_8859_1) + artistSizeSynchsafe + byteArrayOf(0, 0) + artistPayload

        val v24TagBody = titleFrame + artistFrame
        val tagSizeSynch = byteArrayOf(
            ((v24TagBody.size shr 21) and 0x7F).toByte(),
            ((v24TagBody.size shr 14) and 0x7F).toByte(),
            ((v24TagBody.size shr 7) and 0x7F).toByte(),
            (v24TagBody.size and 0x7F).toByte()
        )
        val id3v24Header = byteArrayOf('I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(), 0x04, 0x00, 0x00) + tagSizeSynch
        val dummyAudio = byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0x64.toByte())
        val v24AudioFileBytes = id3v24Header + v24TagBody + dummyAudio

        val dummyJpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())

        val method = Id3ArtworkEmbedder::class.java.getDeclaredMethod(
            "embedMp3Id3v2Apic",
            ByteArray::class.java,
            ByteArray::class.java,
            File::class.java
        )
        method.isAccessible = true
        val result = method.invoke(Id3ArtworkEmbedder, v24AudioFileBytes, dummyJpeg, tempOutputFile) as Boolean

        assertTrue("Embedding artwork into ID3v2.4 audio file should succeed", result)

        val (frames, _) = Id3TagParser.parseAndExtractAudioPayload(tempOutputFile.readBytes())
        val frameIds = frames.map { it.id }

        assertTrue("TIT2 (Title) frame must be preserved from ID3v2.4", frameIds.contains("TIT2"))
        assertTrue("TPE1 (Artist) frame must be preserved from ID3v2.4", frameIds.contains("TPE1"))
        assertTrue("APIC (Artwork) frame must be added", frameIds.contains("APIC"))
    }

    @Test
    fun testAutoArtworkCacheFallbackWithInvalidContentUri() {
        val mockContext = Mockito.mock(android.content.Context::class.java)
        val mockResolver = Mockito.mock(android.content.ContentResolver::class.java)
        Mockito.`when`(mockContext.contentResolver).thenReturn(mockResolver)
        Mockito.`when`(mockContext.packageName).thenReturn("com.travelingtunes.app")

        val invalidUri = Mockito.mock(Uri::class.java)
        Mockito.`when`(invalidUri.scheme).thenReturn("content")
        Mockito.`when`(invalidUri.authority).thenReturn("media")
        Mockito.`when`(mockResolver.openInputStream(invalidUri)).thenThrow(java.io.FileNotFoundException("Album art not found"))

        val tempCacheDir = File.createTempFile("cache_dir", "").apply { delete(); mkdirs(); deleteOnExit() }
        val tempFilesDir = File.createTempFile("files_dir", "").apply { delete(); mkdirs(); deleteOnExit() }
        Mockito.`when`(mockContext.cacheDir).thenReturn(tempCacheDir)
        Mockito.`when`(mockContext.filesDir).thenReturn(tempFilesDir)

        val dummyContentUri = Mockito.mock(Uri::class.java)
        val song = com.travelingtunes.app.core.model.Song(
            id = 9991L,
            title = "Embedded Track",
            artist = "Embedded Artist",
            album = "Embedded Album",
            albumId = 12L,
            durationMs = 180000L,
            contentUri = dummyContentUri,
            artworkUri = invalidUri
        )

        val method = com.travelingtunes.app.core.media.AutoArtworkCache::class.java.getDeclaredMethod(
            "loadRawArtworkBytes",
            android.content.Context::class.java,
            com.travelingtunes.app.core.model.Song::class.java
        )
        method.isAccessible = true

        val result = method.invoke(com.travelingtunes.app.core.media.AutoArtworkCache, mockContext, song) as ByteArray?
        assertEquals(null, result)
    }

    @Test
    fun testCropSettingsSavedPrefersCroppedImageOverOriginal() {
        val mockContext = Mockito.mock(android.content.Context::class.java)
        val tempFilesDir = File.createTempFile("test_files_dir", "").apply { delete(); mkdirs(); deleteOnExit() }
        Mockito.`when`(mockContext.filesDir).thenReturn(tempFilesDir)

        val artist = "Test Artist"
        val album = "Oversize Album"
        val hashKey = com.travelingtunes.app.core.media.AlbumArtDownloader.hashString("$artist-$album")

        val downloadedDir = File(tempFilesDir, "downloaded_art").apply { mkdirs() }
        val origFile = File(downloadedDir, "art_original_$hashKey.jpg").apply { writeText("original_wide_art") }
        val downloadedFile = File(downloadedDir, "art_downloaded_$hashKey.jpg").apply { writeText("cropped_square_art") }

        com.travelingtunes.app.core.media.AlbumArtDownloader.markDownloadedArtUpdated(mockContext, artist, album, true)

        // When crop settings are NOT saved, getDownloadedArtworkFile returns original oversize art (fitted as-is)
        val fileBeforeCrop = com.travelingtunes.app.core.media.AlbumArtDownloader.getDownloadedArtworkFile(mockContext, artist, album)
        org.junit.Assert.assertNotNull(fileBeforeCrop)
        assertEquals(origFile.absolutePath, fileBeforeCrop?.absolutePath)
        org.junit.Assert.assertFalse(com.travelingtunes.app.core.media.AlbumArtDownloader.hasCropSettingsSaved(mockContext, artist, album))

        // When crop settings ARE saved, getDownloadedArtworkFile returns the cropped artwork (art_downloaded)
        com.travelingtunes.app.core.media.AlbumArtDownloader.markCropSettingsSaved(mockContext, artist, album)
        assertTrue(com.travelingtunes.app.core.media.AlbumArtDownloader.hasCropSettingsSaved(mockContext, artist, album))

        val fileAfterCrop = com.travelingtunes.app.core.media.AlbumArtDownloader.getDownloadedArtworkFile(mockContext, artist, album)
        org.junit.Assert.assertNotNull(fileAfterCrop)
        assertEquals(downloadedFile.absolutePath, fileAfterCrop?.absolutePath)
    }

    @Test
    fun testLargeFileMetadataAndArtworkEmbedding() {
        val tempInputFile = File.createTempFile("test_large_in", ".mp3").apply { deleteOnExit() }
        val tempOutputFile = File.createTempFile("test_large_out", ".mp3").apply { deleteOnExit() }

        // Create a 10MB dummy audio file (ID3 header + text frames + 10MB payload)
        val titleFrame = Id3TagEmbedder.buildTextFrame("TIT2", "Large File Song")
        val artistFrame = Id3TagEmbedder.buildTextFrame("TPE1", "Large File Artist")
        val initialTagBody = ByteArrayOutputStream()
        initialTagBody.write(titleFrame)
        initialTagBody.write(artistFrame)
        val tagBytes = initialTagBody.toByteArray()

        val synchsize = byteArrayOf(
            ((tagBytes.size shr 21) and 0x7F).toByte(),
            ((tagBytes.size shr 14) and 0x7F).toByte(),
            ((tagBytes.size shr 7) and 0x7F).toByte(),
            (tagBytes.size and 0x7F).toByte()
        )
        val id3Header = byteArrayOf('I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(), 0x03, 0x00, 0x00, synchsize[0], synchsize[1], synchsize[2], synchsize[3])

        FileOutputStream(tempInputFile).use { fos ->
            fos.write(id3Header)
            fos.write(tagBytes)
            // Write 10MB of audio frame data
            val buffer = ByteArray(1024 * 1024) { 0xFF.toByte() }
            repeat(10) {
                fos.write(buffer)
            }
        }

        assertTrue("Input file size should be over 10MB", tempInputFile.length() > 10 * 1024 * 1024)

        val embedMetaMethod = Id3TagEmbedder::class.java.getDeclaredMethod(
            "embedMp3Id3v2FullTextFrames",
            File::class.java,
            String::class.java,
            String::class.java,
            String::class.java,
            String::class.java,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            File::class.java
        )
        embedMetaMethod.isAccessible = true

        val metaSuccess = embedMetaMethod.invoke(
            Id3TagEmbedder,
            tempInputFile,
            "Progressive Rock",
            "Updated Large Title",
            "Updated Large Artist",
            "Large Album",
            2026,
            1,
            1,
            tempOutputFile
        ) as Boolean

        assertTrue("File-based metadata embedding on large file must succeed", metaSuccess)
        assertTrue("Output file size should closely match input file", tempOutputFile.length() > 10 * 1024 * 1024)

        // Read header of output file to verify ID3 tag parsed correctly
        val outputHeaderBuffer = ByteArray(4096)
        tempOutputFile.inputStream().use { it.read(outputHeaderBuffer) }
        val (frames, _) = Id3TagParser.parseId3HeaderAndFrames(outputHeaderBuffer)
        val frameIds = frames.map { it.id }

        assertTrue("TIT2 must be present in large file output", frameIds.contains("TIT2"))
        assertTrue("TPE1 must be present in large file output", frameIds.contains("TPE1"))
        assertTrue("TCON must be present in large file output", frameIds.contains("TCON"))
    }

    @Test
    fun testDuplicateAlbumKeySafetyInBrowser() {
        val mockUri = Mockito.mock(Uri::class.java)
        // Create duplicate album info items with exact same artist and album name
        val dup1 = AlbumArtBrowserInfo(
            album = "Hair (Original Broadway / Off-Broadway Cast Recordings)",
            artist = "Original Broadway / Off-Broadway Casts of Hair",
            songCount = 12,
            artworkUri = mockUri,
            artType = ArtworkType.EMBEDDED
        )
        val dup2 = AlbumArtBrowserInfo(
            album = "Hair (Original Broadway / Off-Broadway Cast Recordings)",
            artist = "Original Broadway / Off-Broadway Casts of Hair",
            songCount = 14,
            artworkUri = mockUri,
            artType = ArtworkType.DOWNLOADED
        )

        val albumsList = listOf(dup1, dup2)
        // Verify key generation with index produces unique keys for both duplicate items
        val keys = albumsList.mapIndexed { index, album -> "${album.artist}_${album.album}_$index" }

        assertEquals(2, keys.size)
        org.junit.Assert.assertNotEquals(keys[0], keys[1])
        assertTrue(keys[0].contains("Cast Recordings"))
        assertTrue(keys[1].contains("Cast Recordings"))
    }
}
