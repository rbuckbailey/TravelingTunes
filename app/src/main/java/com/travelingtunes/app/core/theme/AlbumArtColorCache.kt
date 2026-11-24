package com.travelingtunes.app.core.theme

import android.content.Context
import androidx.compose.ui.graphics.asAndroidBitmap
import com.travelingtunes.app.core.media.AlbumArtCache
import com.travelingtunes.app.core.model.ArtColorPriority
import com.travelingtunes.app.core.model.ColorTheme
import com.travelingtunes.app.core.model.Song
import com.travelingtunes.app.feature.player.loadSongArtwork
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AlbumArtColorCache private constructor() {

    private val maxSize = 100
    private val themeCache = java.util.Collections.synchronizedMap(
        object : java.util.LinkedHashMap<String, ColorTheme>(maxSize, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ColorTheme>?): Boolean {
                return size > maxSize
            }
        }
    )
    private val scope = CoroutineScope(Dispatchers.IO + Job())

    companion object {
        val instance = AlbumArtColorCache()
        private const val CURRENT_CACHE_VERSION = 4

        fun makeKey(songId: Long, priority: ArtColorPriority): String {
            return "v${CURRENT_CACHE_VERSION}_${songId}_${priority.name}"
        }

        fun makeKey(songId: Long, innerEdge: InnerEdge?, priority: ArtColorPriority): String {
            return makeKey(songId, priority)
        }
    }

    fun get(key: String): ColorTheme? {
        return themeCache.get(key)
    }

    fun get(songId: Long, priority: ArtColorPriority): ColorTheme? {
        return themeCache.get(makeKey(songId, priority))
    }

    fun get(songId: Long, innerEdge: InnerEdge?, priority: ArtColorPriority): ColorTheme? {
        return get(songId, priority)
    }

    fun getAnyForSong(songId: Long): ColorTheme? {
        val prefix = "${songId}_"
        synchronized(themeCache) {
            val entry = themeCache.entries.firstOrNull { it.key.startsWith(prefix) }
            return entry?.value
        }
    }

    fun put(key: String, theme: ColorTheme) {
        themeCache.put(key, theme)
    }

    fun put(songId: Long, priority: ArtColorPriority, theme: ColorTheme) {
        themeCache.put(makeKey(songId, priority), theme)
    }

    fun put(songId: Long, innerEdge: InnerEdge?, priority: ArtColorPriority, theme: ColorTheme) {
        put(songId, priority, theme)
    }

    fun clear() {
        themeCache.clear()
    }

    fun removeForSong(songId: Long) {
        val prefix = "${songId}_"
        synchronized(themeCache) {
            val keysToRemove = themeCache.keys.filter { it.startsWith(prefix) }
            keysToRemove.forEach { themeCache.remove(it) }
        }
    }

    private val inFlightJobs = java.util.concurrent.ConcurrentHashMap<String, kotlinx.coroutines.Deferred<ColorTheme>>()

    suspend fun getOrExtract(
        context: Context,
        song: Song,
        innerEdge: InnerEdge? = null,
        priority: ArtColorPriority = ArtColorPriority.CENTER
    ): ColorTheme = kotlinx.coroutines.coroutineScope {
        val key = makeKey(song.id, priority)
        val cached = themeCache.get(key)
        if (cached != null) return@coroutineScope cached

        val existingJob = inFlightJobs[key]
        if (existingJob != null) {
            return@coroutineScope existingJob.await()
        }

        val deferred = async(Dispatchers.IO) {
            val cachedBitmap = AlbumArtCache.instance.get(song.id)?.asAndroidBitmap()?.takeIf { !it.isRecycled }
            val bitmap = cachedBitmap ?: loadSongArtwork(context, song, reqSize = 400)
            val extracted = if (bitmap != null) {
                AlbumArtColorExtractor.extractThemeFromBitmap(
                    bitmap = bitmap,
                    innerEdge = null,
                    priority = priority
                )
            } else {
                ColorTheme.MATCH_ALBUM_ART
            }
            themeCache.put(key, extracted)
            inFlightJobs.remove(key)
            extracted
        }

        inFlightJobs[key] = deferred
        deferred.await()
    }

    fun preCacheSongTheme(
        context: Context,
        song: Song,
        innerEdge: InnerEdge? = null,
        priority: ArtColorPriority = ArtColorPriority.CENTER
    ) {
        val key = makeKey(song.id, priority)
        if (themeCache.get(key) != null) return

        scope.launch {
            getOrExtract(context, song, innerEdge, priority)
        }
    }

    fun preCacheSongs(
        context: Context,
        songs: List<Song?>,
        innerEdge: InnerEdge? = null,
        priority: ArtColorPriority = ArtColorPriority.CENTER
    ) {
        val nonNullSongs = songs.filterNotNull().distinctBy { it.id }
        if (nonNullSongs.isEmpty()) return

        scope.launch {
            for (song in nonNullSongs) {
                getOrExtract(context, song, innerEdge, priority)
            }
        }
    }
}
