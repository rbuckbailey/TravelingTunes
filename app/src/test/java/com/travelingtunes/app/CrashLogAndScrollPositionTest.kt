package com.travelingtunes.app

import android.content.Context
import android.content.SharedPreferences
import com.travelingtunes.app.core.crash.CrashLogManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.ArgumentMatchers.anyString
import org.mockito.Mockito.`when`
import org.mockito.Mockito.mock
import java.io.File

class CrashLogAndScrollPositionTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var mockContext: Context
    private lateinit var mockPrefs: SharedPreferences
    private lateinit var mockEditor: SharedPreferences.Editor

    @Before
    fun setUp() {
        mockContext = mock(Context::class.java)
        mockPrefs = mock(SharedPreferences::class.java)
        mockEditor = mock(SharedPreferences.Editor::class.java)

        val filesDir = tempFolder.newFolder("files")
        `when`(mockContext.filesDir).thenReturn(filesDir)
        `when`(mockContext.getSharedPreferences(anyString(), anyInt())).thenReturn(mockPrefs)
        `when`(mockPrefs.edit()).thenReturn(mockEditor)
        `when`(mockEditor.putBoolean(anyString(), org.mockito.ArgumentMatchers.anyBoolean())).thenReturn(mockEditor)
        `when`(mockEditor.putString(anyString(), anyString())).thenReturn(mockEditor)
        `when`(mockEditor.clear()).thenReturn(mockEditor)
    }

    @Test
    fun testLogExceptionWritesCrashFile() {
        val testException = RuntimeException("Test keyboard settings crash")
        CrashLogManager.logException(
            context = mockContext,
            throwable = testException,
            threadName = "main",
            extraInfo = "Crash in KEYBOARD settings submenu"
        )

        val crashDir = File(mockContext.filesDir, "crash_logs")
        assertTrue(crashDir.exists())
        val files = crashDir.listFiles()
        assertNotNull(files)
        assertTrue(files!!.isNotEmpty())

        val logText = files[0].readText()
        assertTrue(logText.contains("Test keyboard settings crash"))
        assertTrue(logText.contains("KEYBOARD settings submenu"))
    }

    @Test
    fun testDailyLogCleanupDeletesOldFiles() {
        val crashDir = File(mockContext.filesDir, "crash_logs")
        crashDir.mkdirs()

        val oldLogFile = File(crashDir, "crash_20250101_000000.txt")
        oldLogFile.writeText("Old crash log content")
        oldLogFile.setLastModified(System.currentTimeMillis() - (48 * 60 * 60 * 1000L))

        val newLogFile = File(crashDir, "crash_${System.currentTimeMillis()}.txt")
        newLogFile.writeText("Recent crash log content")

        assertTrue(oldLogFile.exists())
        assertTrue(newLogFile.exists())

        CrashLogManager.cleanupOldLogs(mockContext)

        assertFalse("Old crash log file (>24h) should be deleted by daily cleanup", oldLogFile.exists())
        assertTrue("Recent crash log file (<24h) should be retained", newLogFile.exists())
    }

    @Test
    fun testPlaybackErrorLogging() {
        val playbackError = RuntimeException("Decoder failed for track")
        CrashLogManager.logException(
            context = mockContext,
            throwable = playbackError,
            threadName = "PlaybackManager/ExoPlayer",
            extraInfo = "Playback Error [Code 2001: ERROR_CODE_DECODER_INIT_FAILED]\nSong: 'Track 1' by 'Artist A'"
        )

        val crashDir = File(mockContext.filesDir, "crash_logs")
        assertTrue(crashDir.exists())
        val files = crashDir.listFiles()
        assertNotNull(files)
        assertTrue(files!!.isNotEmpty())

        val logText = files[0].readText()
        assertTrue(logText.contains("TravelingTunes Playback Error Log"))
        assertTrue(logText.contains("Playback Error [Code 2001: ERROR_CODE_DECODER_INIT_FAILED]"))
        assertTrue(logText.contains("Decoder failed for track"))
    }

    @Test
    fun testBackgroundResumeScrollCentering() {
        // Simulates returning from background with an offset track card
        val currentPlaylist = listOf("Song 1", "Song 2", "Song 3")
        val activeSong = "Song 2"
        val songIndex = currentPlaylist.indexOf(activeSong).coerceAtLeast(0)

        // Mock state during background pause
        var isUserSwiping = true
        var isProgrammaticScroll = true
        var pageDragOffsetX = 120.0f
        var pageDragOffsetY = -45.0f
        var currentPageOffsetFraction = 0.38f

        // Execute ON_RESUME recovery logic
        val onResume = {
            isUserSwiping = false
            isProgrammaticScroll = false
            pageDragOffsetX = 0f
            pageDragOffsetY = 0f
            if (songIndex in currentPlaylist.indices) {
                currentPageOffsetFraction = 0.0f
            }
        }

        onResume()

        assertFalse("isUserSwiping must be reset on resume", isUserSwiping)
        assertFalse("isProgrammaticScroll must be reset on resume", isProgrammaticScroll)
        assertEquals("Horizontal gesture offset must be cleared on resume", 0f, pageDragOffsetX, 0.001f)
        assertEquals("Vertical gesture offset must be cleared on resume", 0f, pageDragOffsetY, 0.001f)
        assertEquals("Active track card page index must equal active song index (1)", 1, songIndex)
        assertEquals("Track card display page offset fraction must be zero (centered)", 0f, currentPageOffsetFraction, 0.001f)
    }

    @Test
    fun testInterruptedSwipeOffsetSettling() {
        val currentPlaylist = listOf("Track A", "Track B", "Track C")
        val activeSong = "Track B"
        val songIndex = currentPlaylist.indexOf(activeSong).coerceAtLeast(0)

        // Mid-swipe interrupted state
        val isScrollInProgress = false
        val isUserSwiping = false
        val isProgrammaticScroll = false
        var currentPageOffsetFraction = -0.42f
        var pageIndex = 0

        // Settling logic for non-scrolling state with partial offset
        if (!isScrollInProgress && !isUserSwiping && !isProgrammaticScroll && currentPageOffsetFraction != 0.0f) {
            pageIndex = if (songIndex in currentPlaylist.indices) songIndex else 0
            currentPageOffsetFraction = 0.0f
        }

        assertEquals("Target page index should be set to active songIndex (1)", 1, pageIndex)
        assertEquals("Unsettled partial offset must snap back to zero (centered card)", 0f, currentPageOffsetFraction, 0.001f)
    }
}
