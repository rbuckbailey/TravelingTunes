package com.travelingtunes.app.core.media

import android.content.Context
import android.database.ContentObserver
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.DocumentsContract
import androidx.compose.ui.graphics.asImageBitmap
import androidx.documentfile.provider.DocumentFile
import com.travelingtunes.app.core.database.MusicDatabase
import com.travelingtunes.app.core.model.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

class MusicScanner(
    private val context: Context,
    private val musicDatabase: MusicDatabase
) {

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scannedCount = MutableStateFlow(0)
    val scannedCount: StateFlow<Int> = _scannedCount.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val albumArtDownloader = AlbumArtDownloader(context, musicDatabase)
    val cddbManager = CddbManager(context, musicDatabase)

    val isDownloadingArt: StateFlow<Boolean> = albumArtDownloader.isDownloading
    val artDownloadStatusMessage: StateFlow<String?> = albumArtDownloader.statusMessage
    val artDownloadDownloadedCount: StateFlow<Int> = albumArtDownloader.downloadedCount
    val artDownloadFailedCount: StateFlow<Int> = albumArtDownloader.failedCount
    val artDownloadTotalCount: StateFlow<Int> = albumArtDownloader.totalToDownload
    val lastAuditReport: StateFlow<AlbumArtAuditReport?> = albumArtDownloader.lastAuditReport

    val isEmbeddingCddb: StateFlow<Boolean> = cddbManager.isEmbeddingCddb
    val cddbStatusMessage: StateFlow<String?> = cddbManager.embeddingCddbStatusMessage

    private val _isAnalyzingVolume = MutableStateFlow(false)
    val isAnalyzingVolume: StateFlow<Boolean> = _isAnalyzingVolume.asStateFlow()

    private val _volumeAnalysisStatusMessage = MutableStateFlow<String?>(null)
    val volumeAnalysisStatusMessage: StateFlow<String?> = _volumeAnalysisStatusMessage.asStateFlow()

    private val _volumeAnalysisProgressCurrent = MutableStateFlow(0)
    val volumeAnalysisProgressCurrent: StateFlow<Int> = _volumeAnalysisProgressCurrent.asStateFlow()

    private val _volumeAnalysisProgressTotal = MutableStateFlow(0)
    val volumeAnalysisProgressTotal: StateFlow<Int> = _volumeAnalysisProgressTotal.asStateFlow()

    private val _cachedDuplicatePairs = MutableStateFlow<List<DuplicateMatchPair>?>(null)
    val cachedDuplicatePairs: StateFlow<List<DuplicateMatchPair>?> = _cachedDuplicatePairs.asStateFlow()

    private val _isAnalyzingDuplicates = MutableStateFlow(false)
    val isAnalyzingDuplicates: StateFlow<Boolean> = _isAnalyzingDuplicates.asStateFlow()

    val duplicateScanProgressCurrent = MutableStateFlow(0)
    val duplicateScanProgressTotal = MutableStateFlow(0)

    suspend fun getOrScanDuplicates(
        musicFolderName: String? = null,
        forceRescan: Boolean = false
    ): List<DuplicateMatchPair> = BackgroundTaskGate.runAsBackgroundTask {
        if (!forceRescan && _cachedDuplicatePairs.value != null) {
            return@runAsBackgroundTask _cachedDuplicatePairs.value!!
        }
        if (_isAnalyzingDuplicates.value) {
            return@runAsBackgroundTask _cachedDuplicatePairs.value ?: emptyList()
        }

        _isAnalyzingDuplicates.value = true
        val songs = musicDatabase.getAllSongs()
        val pairs = DuplicateTrackFinder.findDuplicates(
            context = context,
            songs = songs,
            musicFolderName = musicFolderName,
            onProgress = { current, total ->
                duplicateScanProgressCurrent.value = current
                duplicateScanProgressTotal.value = total
            }
        )
        _cachedDuplicatePairs.value = pairs
        _isAnalyzingDuplicates.value = false
        pairs
    }

    fun removeSongFromDuplicateCache(songId: Long) {
        val current = _cachedDuplicatePairs.value ?: return
        val updated = current.filter { pair ->
            pair.trackA.song.id != songId && pair.trackB.song.id != songId
        }
        _cachedDuplicatePairs.value = updated
    }

    fun clearDuplicateCache() {
        _cachedDuplicatePairs.value = null
    }

    suspend fun getCddbOverridesCount(): Int = cddbManager.getCddbOverridesCount()
    suspend fun embedCddbOverrides(): Pair<Int, Int> = cddbManager.embedAllCddbOverrides()

    suspend fun downloadMissingArtwork(): Int = albumArtDownloader.downloadMissingArtwork()
    fun cancelDownloadArt() = albumArtDownloader.cancelDownload()

    fun cancelVolumeAnalysis() {
        _isAnalyzingVolume.value = false
        _volumeAnalysisStatusMessage.value = "Volume analysis paused."
    }

    suspend fun analyzeLibraryVolumeLevels(
        customSettings: com.travelingtunes.app.core.model.NormalizationSettings? = null,
        forceRescan: Boolean = false
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        if (_isAnalyzingVolume.value) return@withContext Pair(0, 0)
        _isAnalyzingVolume.value = true
        _volumeAnalysisStatusMessage.value = "Starting volume level analysis..."
        _volumeAnalysisProgressCurrent.value = 0
        _volumeAnalysisProgressTotal.value = 0

        val dataStore = com.travelingtunes.app.core.datastore.SettingsDataStore(context)
        val normSettings = customSettings ?: dataStore.normalizationSettingsFlow.first()
        val savedResumeSongId = if (forceRescan) -1L else dataStore.lastVolumeScanSongIdFlow.first()

        var lastProgressEmitMs = 0L

        val (succ, fail) = AudioVolumeAnalyzer.analyzeAllSongsInDatabase(
            context = context,
            database = musicDatabase,
            settings = normSettings,
            forceRescan = forceRescan,
            resumeSongId = savedResumeSongId,
            onProgress = { current, total, status, currentSongId ->
                val now = System.currentTimeMillis()
                if (current == total || currentSongId == -1L || now - lastProgressEmitMs > 100L) {
                    lastProgressEmitMs = now
                    _volumeAnalysisProgressCurrent.value = current
                    _volumeAnalysisProgressTotal.value = total
                    _volumeAnalysisStatusMessage.value = status
                }
                if (currentSongId != -1L) {
                    CoroutineScope(Dispatchers.IO).launch {
                        dataStore.setLastVolumeScanSongId(currentSongId)
                    }
                }
            }
        )

        dataStore.setLastVolumeScanSongId(-1L)
        val summary = "Analyzed volume for $succ songs ($fail failed)."
        _volumeAnalysisStatusMessage.value = summary
        _isAnalyzingVolume.value = false
        Pair(succ, fail)
    }

    private val _isAutoRescanWaiting = MutableStateFlow(false)
    val isAutoRescanWaiting: StateFlow<Boolean> = _isAutoRescanWaiting.asStateFlow()

    private val _autoRescanStatusMessage = MutableStateFlow<String?>(null)
    val autoRescanStatusMessage: StateFlow<String?> = _autoRescanStatusMessage.asStateFlow()

    @Volatile
    private var contentObserver: ContentObserver? = null
    private var autoRescanJob: Job? = null
    private var lastChangeTimestamp = 0L

    fun startAutoRescanWatcher(
        treeUri: Uri,
        coroutineScope: CoroutineScope,
        debounceMs: Long = 3000L,
        onScanComplete: suspend () -> Unit = {}
    ) {
        stopAutoRescanWatcher()

        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                super.onChange(selfChange, uri)
                onFolderChangeDetected(treeUri, coroutineScope, debounceMs, onScanComplete)
            }
        }

        try {
            context.contentResolver.registerContentObserver(treeUri, true, observer)
            context.contentResolver.registerContentObserver(
                android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                true,
                observer
            )
            contentObserver = observer
            _autoRescanStatusMessage.value = "Monitoring folder for changes..."
        } catch (e: Exception) {
            e.printStackTrace()
            _autoRescanStatusMessage.value = "Auto-rescan setup failed: ${e.localizedMessage}"
        }
    }

    fun stopAutoRescanWatcher() {
        contentObserver?.let {
            try {
                context.contentResolver.unregisterContentObserver(it)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        contentObserver = null
        autoRescanJob?.cancel()
        autoRescanJob = null
        _isAutoRescanWaiting.value = false
        _autoRescanStatusMessage.value = null
    }

    private fun onFolderChangeDetected(
        treeUri: Uri,
        coroutineScope: CoroutineScope,
        debounceMs: Long,
        onScanComplete: suspend () -> Unit
    ) {
        lastChangeTimestamp = System.currentTimeMillis()
        _isAutoRescanWaiting.value = true
        _autoRescanStatusMessage.value = "File changes detected. Waiting for folder to stabilize..."

        autoRescanJob?.cancel()
        autoRescanJob = coroutineScope.launch(Dispatchers.IO) {
            while (isActive) {
                val timeSinceLastChange = System.currentTimeMillis() - lastChangeTimestamp
                if (timeSinceLastChange >= debounceMs) {
                    break
                }
                delay(debounceMs - timeSinceLastChange)
            }

            if (!isActive) return@launch

            _autoRescanStatusMessage.value = "Checking folder stability..."
            val rootDoc = DocumentFile.fromTreeUri(context, treeUri)
            val initialCount = rootDoc?.listFiles()?.size ?: 0
            delay(500L)
            val secondCount = rootDoc?.listFiles()?.size ?: 0

            if (initialCount != secondCount) {
                onFolderChangeDetected(treeUri, coroutineScope, debounceMs, onScanComplete)
                return@launch
            }

            while (_isScanning.value && isActive) {
                delay(500L)
            }

            if (!isActive) return@launch

            _autoRescanStatusMessage.value = "Folder stable. Auto-rescanning library..."
            scanFolder(treeUri)
            _isAutoRescanWaiting.value = false
            _autoRescanStatusMessage.value = "Auto-scan complete"
            onScanComplete()
        }
    }

    private val _isEmbeddingArt = MutableStateFlow(false)
    val isEmbeddingArt: StateFlow<Boolean> = _isEmbeddingArt.asStateFlow()

    private val _embeddingStatusMessage = MutableStateFlow<String?>(null)
    val embeddingStatusMessage: StateFlow<String?> = _embeddingStatusMessage.asStateFlow()

    private val _embeddingProgressCurrent = MutableStateFlow(0)
    val embeddingProgressCurrent: StateFlow<Int> = _embeddingProgressCurrent.asStateFlow()

    private val _embeddingProgressTotal = MutableStateFlow(0)
    val embeddingProgressTotal: StateFlow<Int> = _embeddingProgressTotal.asStateFlow()

    private val _embeddingResultSummary = MutableStateFlow<String?>(null)
    val embeddingResultSummary: StateFlow<String?> = _embeddingResultSummary.asStateFlow()

    @Volatile
    private var isEmbeddingCancelled = false
    private var activeEmbeddingJob: kotlinx.coroutines.Job? = null

    fun cancelEmbedding() {
        isEmbeddingCancelled = true
        activeEmbeddingJob?.cancel()
        _isEmbeddingArt.value = false
        _embeddingStatusMessage.value = "ID3 artwork embedding cancelled"
    }

    suspend fun embedArtworkInBackground(
        targets: List<Pair<String, String>>,
        artworkUris: Map<Pair<String, String>, Uri?> = emptyMap(),
        playbackManager: PlaybackManager? = null
    ): Pair<Int, Int> = BackgroundTaskGate.runAsBackgroundTask {
        if (_isEmbeddingArt.value || targets.isEmpty()) return@runAsBackgroundTask Pair(0, 0)
        _isEmbeddingArt.value = true
        isEmbeddingCancelled = false

        _embeddingProgressCurrent.value = 0
        _embeddingProgressTotal.value = targets.size
        _embeddingStatusMessage.value = "Starting ID3 artwork embedding..."
        _embeddingResultSummary.value = null

        var totalEmbedded = 0
        var totalFailed = 0

        for ((index, pair) in targets.withIndex()) {
            BackgroundTaskGate.checkYieldAndPause()
            if (isEmbeddingCancelled) {
                _embeddingStatusMessage.value = "Embedding stopped ($totalEmbedded songs updated)"
                break
            }

            val (album, artist) = pair
            _embeddingProgressCurrent.value = index + 1
            _embeddingStatusMessage.value = "Embedding artwork: \"$album\" (${index + 1}/${targets.size})"

            val songs = musicDatabase.getSongsByAlbumAndArtist(album, artist)
            val uri = artworkUris[pair] ?: songs.firstOrNull()?.artworkUri
            if (uri != null) {
                val (succ, fail) = Id3ArtworkEmbedder.embedArtworkIntoAlbum(context, songs, uri)
                totalEmbedded += succ
                totalFailed += fail

                if (succ > 0) {
                    try {
                        val hashKey = hashString("$artist-$album")
                        val embeddedDir = File(context.cacheDir, "embedded_art").apply { mkdirs() }
                        val embeddedFile = File(embeddedDir, "art_embedded_$hashKey.jpg")

                        val bytes = try {
                            if (uri.scheme == "file") {
                                File(uri.path ?: "").readBytes()
                            } else {
                                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            }
                        } catch (_: Exception) {
                            null
                        }

                        if (bytes != null && bytes.isNotEmpty()) {
                            FileOutputStream(embeddedFile).use { fos -> fos.write(bytes) }
                            if (embeddedFile.exists() && embeddedFile.length() > 0) {
                                val embeddedUri = Uri.fromFile(embeddedFile)
                                musicDatabase.updateAlbumArtwork(album, artist, embeddedUri)

                                val bitmap = com.travelingtunes.app.feature.player.decodeSampledBitmapFromByteArray(bytes, 800, 800)
                                if (bitmap != null) {
                                    val imgBmp = bitmap.asImageBitmap()
                                    for (song in songs) {
                                        AlbumArtCache.instance.put(song.id, imgBmp)
                                    }
                                }
                            }
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            } else {
                totalFailed += songs.size
            }
        }

        val summary = "Embedded artwork into $totalEmbedded tracks across ${targets.size} albums ($totalFailed failed)."
        _embeddingResultSummary.value = summary
        _embeddingStatusMessage.value = summary
        _isEmbeddingArt.value = false
        playbackManager?.refreshCurrentSongArtwork()
        Pair(totalEmbedded, totalFailed)
    }

    fun clearEmbeddingResultSummary() {
        _embeddingResultSummary.value = null
    }

    private val supportedExtensions = setOf("mp3", "m4a", "flac", "wav", "aac", "ogg", "opus", "wma")

    @Volatile
    private var lastProgressUpdateMs = 0L

    private fun emitProgressThrottled(count: Int, title: String, force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (force || now - lastProgressUpdateMs >= 150L) {
            lastProgressUpdateMs = now
            _scannedCount.value = count
            _statusMessage.value = "Indexed: $title"
        }
    }

    private data class FastDocEntry(
        val docId: String,
        val displayName: String,
        val mimeType: String,
        val isDirectory: Boolean,
        val lastModified: Long,
        val docUri: Uri
    )

    private data class PendingAudioFile(
        val contentUri: Uri,
        val fileName: String,
        val fileLastModified: Long,
        val folderName: String,
        val relativePath: String,
        val folderArtUri: Uri?,
        val idSeed: Long,
        val existingSong: Song?
    )

    private fun queryChildDocuments(parentDocId: String, treeUri: Uri): List<FastDocEntry> {
        val results = mutableListOf<FastDocEntry>()
        val childrenUri = try {
            DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        } catch (e: Exception) {
            android.util.Log.e("MusicScanner", "Error building child URI for $parentDocId", e)
            return emptyList()
        }

        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )

        try {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val mtimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                while (cursor.moveToNext()) {
                    val docId = if (idCol != -1) cursor.getString(idCol) ?: "" else ""
                    if (docId.isBlank()) continue
                    val name = if (nameCol != -1) cursor.getString(nameCol) ?: "" else ""
                    val mime = if (mimeCol != -1) cursor.getString(mimeCol) ?: "" else ""
                    val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
                    val mtime = if (mtimeCol != -1) cursor.getLong(mtimeCol) else 0L
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)

                    results.add(
                        FastDocEntry(
                            docId = docId,
                            displayName = name,
                            mimeType = mime,
                            isDirectory = isDir,
                            lastModified = mtime,
                            docUri = docUri
                        )
                    )
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("MusicScanner", "Error querying childrenUri $childrenUri", e)
        }
        return results
    }

    private fun selectFolderArtUri(imageEntries: List<FastDocEntry>): Uri? {
        if (imageEntries.isEmpty()) return null
        val preferredKeywords = listOf("cover", "folder", "album", "art", "artwork", "front")
        for (keyword in preferredKeywords) {
            val match = imageEntries.find { entry ->
                val nameWithoutExt = entry.displayName.substringBeforeLast('.').lowercase()
                nameWithoutExt == keyword || nameWithoutExt.contains(keyword)
            }
            if (match != null) return match.docUri
        }
        return imageEntries.first().docUri
    }

    private fun selectFolderArtUriFromDocumentFiles(imageFiles: List<DocumentFile>): Uri? {
        if (imageFiles.isEmpty()) return null
        val preferredKeywords = listOf("cover", "folder", "album", "art", "artwork", "front")
        for (keyword in preferredKeywords) {
            val match = imageFiles.find { file ->
                val nameWithoutExt = file.name.orEmpty().substringBeforeLast('.').lowercase()
                nameWithoutExt == keyword || nameWithoutExt.contains(keyword)
            }
            if (match != null) return match.uri
        }
        return imageFiles.first().uri
    }

    private suspend fun traverseDocumentTreeFast(
        treeUri: Uri,
        parentDocId: String,
        folderName: String,
        relativePath: String,
        foundSongs: MutableList<Song>,
        existingMap: Map<String, Song>,
        artworkCacheDir: File,
        pendingAudioFiles: MutableList<PendingAudioFile>
    ) {
        BackgroundTaskGate.checkYieldAndPause()
        val entries = queryChildDocuments(parentDocId, treeUri)
        if (entries.isEmpty()) return

        val imageExtensions = setOf("jpg", "jpeg", "png", "webp")
        val imageEntries = entries.filter { !it.isDirectory && imageExtensions.contains(it.displayName.substringAfterLast('.', "").lowercase()) }
        val folderArtUri = selectFolderArtUri(imageEntries)

        for (entry in entries) {
            if (entry.isDirectory) {
                val subFolder = if (relativePath.isEmpty()) entry.displayName else "$relativePath/${entry.displayName}"
                val subFolderName = entry.displayName.ifBlank { folderName }
                traverseDocumentTreeFast(
                    treeUri = treeUri,
                    parentDocId = entry.docId,
                    folderName = subFolderName,
                    relativePath = subFolder,
                    foundSongs = foundSongs,
                    existingMap = existingMap,
                    artworkCacheDir = artworkCacheDir,
                    pendingAudioFiles = pendingAudioFiles
                )
            } else {
                val name = entry.displayName
                val ext = name.substringAfterLast('.', "").lowercase()
                if (supportedExtensions.contains(ext)) {
                    val uriStr = entry.docUri.toString()
                    val existing = existingMap[uriStr]
                    val fileMtime = entry.lastModified

                    if (existing != null && fileMtime > 0L && existing.lastModified > 0L && fileMtime <= existing.lastModified) {
                        // Unchanged file: fast path reusing existing song without re-reading media tags
                        foundSongs.add(existing)
                        emitProgressThrottled(foundSongs.size + pendingAudioFiles.size, existing.title)
                    } else {
                        // Pending file to parse metadata
                        pendingAudioFiles.add(
                            PendingAudioFile(
                                contentUri = entry.docUri,
                                fileName = name,
                                fileLastModified = fileMtime,
                                folderName = folderName,
                                relativePath = relativePath,
                                folderArtUri = folderArtUri,
                                idSeed = existing?.id ?: (foundSongs.size + pendingAudioFiles.size + 1L),
                                existingSong = existing
                            )
                        )
                        emitProgressThrottled(foundSongs.size + pendingAudioFiles.size, name)
                    }
                }
            }
        }
    }

    private suspend fun traverseDocumentTreeFallback(
        rootDir: DocumentFile,
        currentDir: DocumentFile,
        relativePath: String,
        foundSongs: MutableList<Song>,
        existingMap: Map<String, Song>,
        artworkCacheDir: File,
        pendingAudioFiles: MutableList<PendingAudioFile>
    ) {
        BackgroundTaskGate.checkYieldAndPause()
        val files = currentDir.listFiles()
        val imageExtensions = setOf("jpg", "jpeg", "png", "webp")
        val imageFiles = files.filter { file ->
            file.isFile && imageExtensions.contains(file.name.orEmpty().substringAfterLast('.', "").lowercase())
        }
        val folderArtUri = selectFolderArtUriFromDocumentFiles(imageFiles)
        val folderName = when {
            relativePath.isNotBlank() -> relativePath.substringAfterLast('/')
            !currentDir.name.isNullOrBlank() -> currentDir.name!!
            else -> "Music"
        }

        for (file in files) {
            if (file.isDirectory) {
                val subFolder = if (relativePath.isEmpty()) file.name.orEmpty() else "$relativePath/${file.name}"
                traverseDocumentTreeFallback(
                    rootDir = rootDir,
                    currentDir = file,
                    relativePath = subFolder,
                    foundSongs = foundSongs,
                    existingMap = existingMap,
                    artworkCacheDir = artworkCacheDir,
                    pendingAudioFiles = pendingAudioFiles
                )
            } else if (file.isFile) {
                val name = file.name.orEmpty()
                val ext = name.substringAfterLast('.', "").lowercase()
                if (supportedExtensions.contains(ext)) {
                    val uriStr = file.uri.toString()
                    val existing = existingMap[uriStr]
                    val fileMtime = file.lastModified()

                    if (existing != null && fileMtime > 0L && existing.lastModified > 0L && fileMtime <= existing.lastModified) {
                        foundSongs.add(existing)
                        emitProgressThrottled(foundSongs.size + pendingAudioFiles.size, existing.title)
                    } else {
                        pendingAudioFiles.add(
                            PendingAudioFile(
                                contentUri = file.uri,
                                fileName = name,
                                fileLastModified = fileMtime,
                                folderName = folderName,
                                relativePath = relativePath,
                                folderArtUri = folderArtUri,
                                idSeed = existing?.id ?: (foundSongs.size + pendingAudioFiles.size + 1L),
                                existingSong = existing
                            )
                        )
                        emitProgressThrottled(foundSongs.size + pendingAudioFiles.size, name)
                    }
                }
            }
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    suspend fun scanFolder(treeUri: Uri) = BackgroundTaskGate.runAsBackgroundTask {
        if (_isScanning.value) return@runAsBackgroundTask
        _isScanning.value = true
        _scannedCount.value = 0
        _statusMessage.value = "Updating library from Music folder..."

        val rootDoc = DocumentFile.fromTreeUri(context, treeUri)
        val rootDocId = try {
            DocumentsContract.getDocumentId(treeUri)
        } catch (_: Exception) {
            try {
                DocumentsContract.getTreeDocumentId(treeUri)
            } catch (_: Exception) {
                null
            }
        }

        if (rootDocId == null && (rootDoc == null || !rootDoc.canRead())) {
            _statusMessage.value = "Cannot read selected folder"
            _isScanning.value = false
            return@runAsBackgroundTask
        }

        val existingSongs = musicDatabase.getAllSongs()
        val existingMap = existingSongs.associateBy { it.contentUri.toString() }

        val foundSongs = mutableListOf<Song>()
        val pendingAudioFiles = mutableListOf<PendingAudioFile>()
        val artworkCacheDir = File(context.cacheDir, "album_art").apply { mkdirs() }

        if (rootDocId != null) {
            val folderName = rootDoc?.name ?: "Music"
            traverseDocumentTreeFast(
                treeUri = treeUri,
                parentDocId = rootDocId,
                folderName = folderName,
                relativePath = "",
                foundSongs = foundSongs,
                existingMap = existingMap,
                artworkCacheDir = artworkCacheDir,
                pendingAudioFiles = pendingAudioFiles
            )
        }

        if (foundSongs.isEmpty() && pendingAudioFiles.isEmpty() && rootDoc != null && rootDoc.canRead()) {
            traverseDocumentTreeFallback(
                rootDir = rootDoc,
                currentDir = rootDoc,
                relativePath = "",
                foundSongs = foundSongs,
                existingMap = existingMap,
                artworkCacheDir = artworkCacheDir,
                pendingAudioFiles = pendingAudioFiles
            )
        }

        val processedSongs = if (pendingAudioFiles.isNotEmpty()) {
            val totalPending = pendingAudioFiles.size
            val unchangedCount = foundSongs.size
            val processedCount = java.util.concurrent.atomic.AtomicInteger(0)

            val limitedDispatcher = Dispatchers.IO.limitedParallelism(2)
            withContext(limitedDispatcher) {
                pendingAudioFiles.map { pending ->
                    async {
                        val song = processAudioFile(
                            contentUri = pending.contentUri,
                            fileName = pending.fileName,
                            fileLastModified = pending.fileLastModified,
                            folderName = pending.folderName,
                            relativePath = pending.relativePath,
                            artworkCacheDir = artworkCacheDir,
                            folderArtUri = pending.folderArtUri,
                            idSeed = pending.idSeed,
                            existingSong = pending.existingSong
                        )
                        val currentDone = processedCount.incrementAndGet()
                        if (song != null) {
                            emitProgressThrottled(
                                count = unchangedCount + currentDone,
                                title = "${song.title} ($currentDone/$totalPending)"
                            )
                        }
                        song
                    }
                }.mapNotNull { it.await() }
            }
        } else {
            emptyList()
        }

        for (song in processedSongs) {
            foundSongs.add(song)
        }

        if (processedSongs.isNotEmpty()) {
            musicDatabase.insertOrReplaceSongs(processedSongs)
        }

        emitProgressThrottled(foundSongs.size, "Scan complete", force = true)

        // Find songs in database that are no longer in the Music folder
        val scannedUris = foundSongs.map { it.contentUri.toString() }.toSet()
        val removedSongs = existingSongs.filter { it.contentUri.toString() !in scannedUris }

        for (removed in removedSongs) {
            musicDatabase.deleteSong(removed.id)
            removeSongFromDuplicateCache(removed.id)
        }

        val addedCount = processedSongs.count { it.contentUri.toString() !in existingMap }
        val updatedCount = processedSongs.size - addedCount
        val removedCount = removedSongs.size
        val totalCount = foundSongs.size

        if (foundSongs.isNotEmpty()) {
            if (addedCount > 0 || updatedCount > 0 || removedCount > 0) {
                val summary = "Library updated: $addedCount added, $updatedCount updated, $removedCount removed ($totalCount total)"
                if (addedCount > 0) {
                    _statusMessage.value = "$summary. Analyzing volume..."
                    analyzeLibraryVolumeLevels(forceRescan = false)
                } else {
                    _statusMessage.value = summary
                }
            } else {
                _statusMessage.value = "Library up to date ($totalCount songs scanned)"
            }
        } else if (removedSongs.isNotEmpty()) {
            _statusMessage.value = "Library updated: ${removedSongs.size} removed (0 songs total)"
        } else {
            _statusMessage.value = "No audio files found in selected folder"
        }

        _isScanning.value = false
    }

    private fun processAudioFile(
        contentUri: Uri,
        fileName: String,
        fileLastModified: Long,
        folderName: String,
        relativePath: String,
        artworkCacheDir: File,
        folderArtUri: Uri? = null,
        idSeed: Long,
        existingSong: Song? = null
    ): Song? {
        val cleanFileName = fileName.substringBeforeLast('.').ifBlank { fileName }
        val songLastModified = if (fileLastModified > 0L) fileLastModified else System.currentTimeMillis()
        val mmr = MediaMetadataRetriever()

        return try {
            mmr.setDataSource(context, contentUri)

            val rawTitle = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.trim()
            val rawArtist = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.trim()
            val rawAlbum = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.trim()
            val rawAlbumArtist = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)?.trim()
            val rawGenre = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)?.trim()

            val parsedFolder = FolderUtils.parseFolderAndDisc(relativePath)
            val effectiveFolderName = FolderUtils.getFolderName(parsedFolder.albumFolder)

            val initialTitle = if (!rawTitle.isNullOrBlank() && !rawTitle.equals("Unknown", ignoreCase = true) && !rawTitle.equals("Unknown Title", ignoreCase = true) && !rawTitle.equals("<unknown>", ignoreCase = true)) {
                rawTitle
            } else {
                cleanFileName
            }

            val album = FolderUtils.resolveAlbumName(rawAlbum, relativePath)

            val artist = if (!rawArtist.isNullOrBlank() && !rawArtist.equals("Unknown", ignoreCase = true) && !rawArtist.equals("Unknown Artist", ignoreCase = true) && !rawArtist.equals("<unknown>", ignoreCase = true)) {
                rawArtist
            } else {
                effectiveFolderName
            }

            val albumArtist = if (!rawAlbumArtist.isNullOrBlank() && !rawAlbumArtist.equals("Unknown", ignoreCase = true) && !rawAlbumArtist.equals("<unknown>", ignoreCase = true)) {
                rawAlbumArtist
            } else ""

            val genre = if (!rawGenre.isNullOrBlank() && !rawGenre.equals("Unknown", ignoreCase = true) && !rawGenre.equals("Unknown Genre", ignoreCase = true)) rawGenre else "Unknown Genre"
            val durationMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val trackStr = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
            val initialTrackNumber = trackStr?.substringBefore('/')?.trim()?.toIntOrNull() ?: 0

            val trackAndTitle = TrackNumberExtractor.resolveTrackAndTitle(
                currentTrackNumber = initialTrackNumber,
                title = initialTitle,
                fileName = fileName
            )
            val trackNumber = trackAndTitle.trackNumber
            val title = trackAndTitle.cleanTitle

            val discStr = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DISC_NUMBER)
            val tagDiscNumber = discStr?.substringBefore('/')?.trim()?.toIntOrNull() ?: 0
            val discNumber = if (tagDiscNumber > 0) tagDiscNumber else parsedFolder.extractedDiscNumber
            val yearStr = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)
            val year = yearStr?.trim()?.toIntOrNull() ?: 0

            val extractedArtUri = folderArtUri ?: extractAndSaveArtwork(mmr, album, artist, artworkCacheDir)
            val finalArtworkUri = existingSong?.artworkUri ?: extractedArtUri

            // Generate stable numeric ID from Uri string
            val songId = existingSong?.id ?: kotlin.math.abs(contentUri.toString().hashCode().toLong())

            Song(
                id = if (songId != 0L) songId else idSeed,
                title = title,
                artist = artist,
                album = album,
                albumId = album.hashCode().toLong(),
                durationMs = durationMs,
                contentUri = contentUri,
                artworkUri = finalArtworkUri,
                userRating = existingSong?.userRating ?: 0,
                genre = genre,
                folderPath = relativePath,
                fileName = fileName,
                trackNumber = trackNumber,
                discNumber = discNumber,
                year = year,
                avgVolume = existingSong?.avgVolume ?: 0f,
                peakVolume = existingSong?.peakVolume ?: 0f,
                trackGain = existingSong?.trackGain ?: 1f,
                albumGain = existingSong?.albumGain ?: 1f,
                albumArtist = albumArtist,
                lastModified = songLastModified,
                channelCorrelation = existingSong?.channelCorrelation ?: -999.0f,
                recommendedCrossfeed = existingSong?.recommendedCrossfeed ?: 0.0f,
                customCrossfeed = existingSong?.customCrossfeed ?: -1.0f
            )
        } catch (e: Exception) {
            e.printStackTrace()
            // Fallback Song
            val songId = existingSong?.id ?: kotlin.math.abs(contentUri.toString().hashCode().toLong())
            Song(
                id = if (songId != 0L) songId else idSeed,
                title = cleanFileName,
                artist = folderName,
                album = folderName,
                albumId = folderName.hashCode().toLong(),
                durationMs = 0L,
                contentUri = contentUri,
                artworkUri = existingSong?.artworkUri,
                userRating = existingSong?.userRating ?: 0,
                genre = "Unknown Genre",
                folderPath = relativePath,
                fileName = fileName,
                avgVolume = existingSong?.avgVolume ?: 0f,
                peakVolume = existingSong?.peakVolume ?: 0f,
                trackGain = existingSong?.trackGain ?: 1f,
                albumGain = existingSong?.albumGain ?: 1f,
                lastModified = songLastModified,
                channelCorrelation = existingSong?.channelCorrelation ?: -999.0f,
                recommendedCrossfeed = existingSong?.recommendedCrossfeed ?: 0.0f,
                customCrossfeed = existingSong?.customCrossfeed ?: -1.0f
            )
        } finally {
            try {
                mmr.release()
            } catch (ignored: Exception) {}
        }
    }

    private fun extractAndSaveArtwork(
        mmr: MediaMetadataRetriever,
        album: String,
        artist: String,
        artworkCacheDir: File
    ): Uri? {
        val bytes = mmr.embeddedPicture ?: return null
        return try {
            val hashKey = hashString("$artist-$album")
            val artFile = File(artworkCacheDir, "art_$hashKey.jpg")
            if (!artFile.exists()) {
                FileOutputStream(artFile).use { fos ->
                    fos.write(bytes)
                }
            }
            Uri.fromFile(artFile)
        } catch (e: Exception) {
            null
        }
    }

    private fun hashString(input: String): String {
        val md = MessageDigest.getInstance("MD5")
        val digest = md.digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
