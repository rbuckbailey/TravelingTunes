package com.travelingtunes.app.core.media

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import com.travelingtunes.app.core.model.Song
import com.travelingtunes.app.feature.player.decodeSampledBitmapFromByteArray
import java.io.ByteArrayOutputStream
import java.io.File

object AutoArtworkCache {

    fun getAutoArtwork(
        context: Context,
        song: Song,
        safeZoneRatio: Float,
        paddingModeStr: String
    ): Uri? {
        val panelType = MusicPlaybackService.activeAutoPanelType ?: ArtCropFillHelper.determineAutoPanelType(
            safeZoneRatio = safeZoneRatio
        )
        return getAutoArtwork(
            context = context,
            song = song,
            panelType = panelType,
            paddingModeStr = paddingModeStr,
            safeZoneRatio = safeZoneRatio
        )
    }

    fun getAutoArtwork(
        context: Context,
        song: Song,
        surfaceContainer: SurfaceContainer? = null,
        configuration: android.content.res.Configuration? = null,
        extras: android.os.Bundle? = null,
        connectionHints: android.os.Bundle? = null,
        hasMapsSuggestions: Boolean = false,
        paddingModeStr: String = "FILL",
        safeZoneRatio: Float = 0.60f
    ): Uri? {
        val hasExplicitHints = surfaceContainer != null || configuration != null ||
            extras?.containsKey("android.media.extras.MEDIA_ART_SIZE_PIXELS") == true ||
            extras?.containsKey("android.media.extras.MEDIA_ART_SIZE_HINT_PX") == true ||
            extras?.containsKey("EXTRA_MEDIA_ART_SIZE_HINT_PX") == true ||
            connectionHints?.containsKey("android.media.extras.MEDIA_ART_SIZE_PIXELS") == true ||
            connectionHints?.containsKey("android.media.extras.MEDIA_ART_SIZE_HINT_PX") == true ||
            connectionHints?.containsKey("EXTRA_MEDIA_ART_SIZE_HINT_PX") == true

        val panelType = (if (hasExplicitHints) {
            ArtCropFillHelper.determineAutoPanelType(
                surfaceContainer = surfaceContainer,
                configuration = configuration,
                extras = extras,
                connectionHints = connectionHints,
                hasMapsSuggestions = hasMapsSuggestions,
                safeZoneRatio = safeZoneRatio
            )
        } else null)
            ?: MusicPlaybackService.activeAutoPanelType
            ?: ArtCropFillHelper.determineAutoPanelType(
                surfaceContainer = surfaceContainer,
                configuration = configuration,
                extras = extras,
                connectionHints = connectionHints,
                hasMapsSuggestions = hasMapsSuggestions,
                safeZoneRatio = safeZoneRatio
            )
        return getAutoArtwork(context, song, panelType, paddingModeStr, safeZoneRatio)
    }

    fun getAutoArtwork(
        context: Context,
        song: Song,
        carContext: CarContext,
        hasMapsSuggestions: Boolean = false,
        paddingModeStr: String = "FILL",
        safeZoneRatio: Float = 0.60f
    ): Uri? {
        val panelType = ArtCropFillHelper.determineAutoPanelType(carContext, hasMapsSuggestions)
        return getAutoArtwork(context, song, panelType, paddingModeStr, safeZoneRatio)
    }

    private const val CACHE_VERSION = "v2"

    fun getAutoArtwork(
        context: Context,
        song: Song,
        panelType: AutoPanelType,
        paddingModeStr: String = "FILL",
        safeZoneRatio: Float = 0.60f,
        alignment: ArtAlignmentPosition = MusicPlaybackService.activeAutoAlignment
    ): Uri? {
        val effectiveAlignment = if (panelType == AutoPanelType.SMALL_PORTRAIT_MAPS) {
            ArtAlignmentPosition.BOTTOM_CENTER
        } else {
            alignment
        }
        val ratio = safeZoneRatio
        val ratioPercent = (ratio * 100).toInt()
        val mode = when (paddingModeStr.uppercase()) {
            "STRETCH" -> ArtCropFillMode.STRETCH
            "BLUR" -> ArtCropFillMode.BLUR
            "ECHO" -> ArtCropFillMode.ECHO
            else -> ArtCropFillMode.FILL
        }

        val discSanitized = "${song.artist}_${song.album}_d${song.discNumber}".lowercase().replace("[^a-z0-9]".toRegex(), "_")
        val cacheKey = "disc_${CACHE_VERSION}_${discSanitized}_${ratioPercent}_${mode.name}_${panelType.name}_${effectiveAlignment.name}"
        val cacheDir = File(context.cacheDir, "auto_art").apply { mkdirs() }
        purgeOutdatedCacheFiles(cacheDir)
        enforceCacheQuota(context)
        val cacheFile = File(cacheDir, "$cacheKey.webp")

        if (cacheFile.exists() && cacheFile.length() > 0L) {
            val uri = getFileProviderUri(context, cacheFile)
            grantAutoUriPermissions(context, uri)
            return uri
        }

        val originalBytes = loadRawArtworkBytes(context, song) ?: return null
        val originalBitmap = decodeSampledBitmapFromByteArray(originalBytes, 800, 800) ?: return null

        val processedBitmap = ArtCropFillHelper.processAutoArtworkForPanel(
            original = originalBitmap,
            panelType = panelType,
            mode = mode,
            canvasDim = 800,
            safeZoneRatio = safeZoneRatio,
            alignment = effectiveAlignment
        )

        val bos = ByteArrayOutputStream()
        val compressFormat = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
        processedBitmap.compress(compressFormat, 82, bos)
        val resultBytes = bos.toByteArray()

        try {
            cacheFile.writeBytes(resultBytes)
        } catch (_: Exception) {}

        val uri = getFileProviderUri(context, cacheFile)
        grantAutoUriPermissions(context, uri)
        return uri
    }

    fun getRawArtworkUri(context: Context, song: Song): Uri? {
        val downloadedFile = AlbumArtDownloader.getDownloadedArtworkFile(context, song.artist, song.album)
        if (downloadedFile != null && downloadedFile.exists() && downloadedFile.length() > 0L) {
            val uri = getFileProviderUri(context, downloadedFile)
            grantAutoUriPermissions(context, uri)
            return uri
        }

        if (song.artworkUri != null) {
            grantAutoUriPermissions(context, song.artworkUri)
            return song.artworkUri
        }

        try {
            val md = java.security.MessageDigest.getInstance("MD5")
            val digest = md.digest("${song.artist}-${song.album}".toByteArray())
            val hashKey = digest.joinToString("") { "%02x".format(it) }

            val cacheArtFile = File(context.cacheDir, "album_art/art_$hashKey.jpg")
            val embeddedArtFile = File(context.cacheDir, "embedded_art/art_embedded_$hashKey.jpg")
            val downloadedArtFile = File(context.filesDir, "downloaded_art/art_downloaded_$hashKey.jpg")

            val targetFile = when {
                downloadedArtFile.exists() && downloadedArtFile.length() > 0L -> downloadedArtFile
                embeddedArtFile.exists() && embeddedArtFile.length() > 0L -> embeddedArtFile
                cacheArtFile.exists() && cacheArtFile.length() > 0L -> cacheArtFile
                else -> null
            }

            if (targetFile != null) {
                val uri = getFileProviderUri(context, targetFile)
                grantAutoUriPermissions(context, uri)
                return uri
            }

            val rawBytes = loadRawArtworkBytes(context, song)
            if (rawBytes != null && rawBytes.isNotEmpty()) {
                val rawCacheDir = File(context.cacheDir, "raw_art").apply { mkdirs() }
                val rawCacheFile = File(rawCacheDir, "raw_$hashKey.jpg")
                if (!rawCacheFile.exists() || rawCacheFile.length() == 0L) {
                    rawCacheFile.writeBytes(rawBytes)
                }
                val uri = getFileProviderUri(context, rawCacheFile)
                grantAutoUriPermissions(context, uri)
                return uri
            }
        } catch (_: Exception) {}

        return null
    }

    fun clearCache(context: Context) {
        try {
            val cacheDir = File(context.cacheDir, "auto_art")
            if (cacheDir.exists()) {
                cacheDir.listFiles()?.forEach { it.delete() }
            }
        } catch (_: Exception) {}
    }

    private fun purgeOutdatedCacheFiles(cacheDir: File) {
        try {
            cacheDir.listFiles()?.forEach { file ->
                if (file.isFile && !file.name.contains("_${CACHE_VERSION}_")) {
                    file.delete()
                }
            }
        } catch (_: Exception) {}
    }

    fun enforceCacheQuota(
        context: Context,
        autoPurgeEnabled: Boolean = MusicPlaybackService.currentAutoDisplaySettings.autoPurgeArtworkCache,
        quotaMb: Int = MusicPlaybackService.currentAutoDisplaySettings.artCacheQuotaMb
    ) {
        if (!autoPurgeEnabled) return
        try {
            val cacheDir = File(context.cacheDir, "auto_art")
            if (!cacheDir.exists()) return
            val maxBytes = quotaMb * 1024 * 1024L
            val files = cacheDir.listFiles()?.filter { it.isFile }?.sortedBy { it.lastModified() } ?: return
            var currentTotal = files.sumOf { it.length() }

            if (currentTotal > maxBytes) {
                for (file in files) {
                    if (currentTotal <= maxBytes) break
                    val len = file.length()
                    if (file.delete()) {
                        currentTotal -= len
                    }
                }
            }
        } catch (_: Exception) {}
    }

    private fun getFileProviderUri(context: Context, file: File): Uri {
        return try {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } catch (_: Exception) {
            Uri.fromFile(file)
        }
    }

    private fun loadRawArtworkBytes(context: Context, song: Song): ByteArray? {
        try {
            // 1. Check downloaded artwork file
            val downloadedFile = AlbumArtDownloader.getDownloadedArtworkFile(context, song.artist, song.album)
            if (downloadedFile != null && downloadedFile.exists() && downloadedFile.length() > 0L) {
                return downloadedFile.readBytes()
            }

            // 2. Check song.artworkUri with isolated exception handling
            val uri = song.artworkUri
            if (uri != null) {
                val bytes = try {
                    if (uri.scheme == "file" && uri.path != null) {
                        val file = File(uri.path!!)
                        if (file.exists() && file.length() > 0L) file.readBytes() else null
                    } else {
                        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    }
                } catch (_: Exception) {
                    null
                }
                if (bytes != null && bytes.isNotEmpty()) return bytes
            }

            // 3. Check cached artwork files by artist-album hash
            try {
                val md = java.security.MessageDigest.getInstance("MD5")
                val digest = md.digest("${song.artist}-${song.album}".toByteArray())
                val hashKey = digest.joinToString("") { "%02x".format(it) }

                val cacheArtFile = File(context.cacheDir, "album_art/art_$hashKey.jpg")
                val embeddedArtFile = File(context.cacheDir, "embedded_art/art_embedded_$hashKey.jpg")
                val downloadedArtFile = File(context.filesDir, "downloaded_art/art_downloaded_$hashKey.jpg")

                val targetFile = when {
                    downloadedArtFile.exists() && downloadedArtFile.length() > 0L -> downloadedArtFile
                    embeddedArtFile.exists() && embeddedArtFile.length() > 0L -> embeddedArtFile
                    cacheArtFile.exists() && cacheArtFile.length() > 0L -> cacheArtFile
                    else -> null
                }

                if (targetFile != null) {
                    val bytes = targetFile.readBytes()
                    if (bytes.isNotEmpty()) return bytes
                }
            } catch (_: Exception) {}

            // 4. Extract embedded picture using MediaMetadataRetriever
            val mmr = android.media.MediaMetadataRetriever()
            try {
                var rawBytes: ByteArray? = null
                try {
                    mmr.setDataSource(context, song.contentUri)
                    rawBytes = mmr.embeddedPicture
                } catch (_: Exception) {
                    try {
                        context.contentResolver.openFileDescriptor(song.contentUri, "r")?.use { pfd ->
                            mmr.setDataSource(pfd.fileDescriptor)
                            rawBytes = mmr.embeddedPicture
                        }
                    } catch (_: Exception) {}
                }
                if (rawBytes != null && rawBytes.isNotEmpty()) return rawBytes
            } finally {
                try { mmr.release() } catch (_: Exception) {}
            }

            // 5. Fallback: ContentResolver.loadThumbnail on Android 10+
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                try {
                    val bitmap = context.contentResolver.loadThumbnail(song.contentUri, android.util.Size(800, 800), null)
                    val stream = ByteArrayOutputStream()
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream)
                    val bytes = stream.toByteArray()
                    if (bytes.isNotEmpty()) return bytes
                } catch (_: Exception) {}
            }

            return null
        } catch (_: Exception) {
            return null
        }
    }
}
