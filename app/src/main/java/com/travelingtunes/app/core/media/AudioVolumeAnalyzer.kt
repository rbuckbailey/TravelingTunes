package com.travelingtunes.app.core.media

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import com.travelingtunes.app.core.database.MusicDatabase
import com.travelingtunes.app.core.model.NormalizationSettings
import com.travelingtunes.app.core.model.NormalizationSummary
import com.travelingtunes.app.core.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer

data class VolumeAnalysisResult(
    val avgVolume: Float,
    val peakVolume: Float,
    val trackGain: Float,
    val channelCorrelation: Float = 1.0f,
    val recommendedCrossfeed: Float = 0.0f
)

@UnstableApi
class RealtimeAudioAnalyzerProcessor : BaseAudioProcessor() {

    @Volatile
    var currentSongId: Long = -1L

    @Volatile
    private var sumSquares = 0.0
    @Volatile
    private var totalSamples = 0L
    @Volatile
    private var maxPeakVal = 0.0f
    @Volatile
    private var sumSqL = 0.0
    @Volatile
    private var sumSqR = 0.0
    @Volatile
    private var sumLR = 0.0
    @Volatile
    private var samplePairs = 0L

    @Volatile
    private var pcmEncoding = C.ENCODING_PCM_16BIT

    @Volatile
    var onAnalysisUpdate: ((songId: Long, result: VolumeAnalysisResult, isFinal: Boolean) -> Unit)? = null

    @Volatile
    private var lastUpdateMs = 0L

    fun startNewSong(songId: Long) {
        currentSongId = songId
        sumSquares = 0.0
        totalSamples = 0L
        maxPeakVal = 0.0f
        sumSqL = 0.0
        sumSqR = 0.0
        sumLR = 0.0
        samplePairs = 0L
        lastUpdateMs = System.currentTimeMillis()
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.channelCount != 2) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        pcmEncoding = inputAudioFormat.encoding
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val songId = currentSongId
        if (songId == -1L) {
            val buffer = replaceOutputBuffer(inputBuffer.remaining())
            buffer.put(inputBuffer)
            buffer.flip()
            return
        }

        val position = inputBuffer.position()
        val limit = inputBuffer.limit()
        val remaining = limit - position
        if (remaining <= 0) return

        val buffer = replaceOutputBuffer(remaining)

        inputBuffer.order(ByteOrder.LITTLE_ENDIAN)

        if (pcmEncoding == C.ENCODING_PCM_FLOAT) {
            val floatBuf = inputBuffer.asFloatBuffer()
            val remainingFloats = floatBuf.remaining()
            if (remainingFloats > 0) {
                var sIdx = 0
                while (sIdx < remainingFloats - 1) {
                    val sampleL = floatBuf.get(sIdx).coerceIn(-1.0f, 1.0f)
                    val sampleR = floatBuf.get(sIdx + 1).coerceIn(-1.0f, 1.0f)
                    val absL = abs(sampleL)
                    val absR = abs(sampleR)

                    sumSquares += (sampleL * sampleL) + (sampleR * sampleR)
                    if (absL > maxPeakVal) maxPeakVal = absL
                    if (absR > maxPeakVal) maxPeakVal = absR

                    sumSqL += (sampleL * sampleL)
                    sumSqR += (sampleR * sampleR)
                    sumLR += (sampleL * sampleR)
                    samplePairs++

                    sIdx += 4
                }
                totalSamples += (remainingFloats / 2)
            }
        } else {
            val shortBuf = inputBuffer.asShortBuffer()
            val remainingShorts = shortBuf.remaining()
            if (remainingShorts > 0) {
                var sIdx = 0
                while (sIdx < remainingShorts - 1) {
                    val sampleL = shortBuf.get(sIdx).toFloat() / 32768.0f
                    val sampleR = shortBuf.get(sIdx + 1).toFloat() / 32768.0f
                    val absL = abs(sampleL)
                    val absR = abs(sampleR)

                    sumSquares += (sampleL * sampleL) + (sampleR * sampleR)
                    if (absL > maxPeakVal) maxPeakVal = absL
                    if (absR > maxPeakVal) maxPeakVal = absR

                    sumSqL += (sampleL * sampleL)
                    sumSqR += (sampleR * sampleR)
                    sumLR += (sampleL * sampleR)
                    samplePairs++

                    sIdx += 4
                }
                totalSamples += (remainingShorts / 2)
            }
        }

        buffer.put(inputBuffer)
        buffer.flip()

        val now = System.currentTimeMillis()
        if (totalSamples > 8000L && now - lastUpdateMs > 1500L) {
            lastUpdateMs = now
            val result = computeAnalysisResult()
            onAnalysisUpdate?.invoke(songId, result, false)
        }
    }

    fun computeAnalysisResult(): VolumeAnalysisResult {
        val avgVolume = if (totalSamples > 0) sqrt(sumSquares / totalSamples).toFloat() else 0.15f
        val peakVolume = if (maxPeakVal > 0.001f) maxPeakVal else 0.85f
        val trackGain = AudioVolumeAnalyzer.calculateTrackGain(avgVolume, peakVolume)

        val channelCorrelation = if (samplePairs > 0 && sumSqL > 0.00001 && sumSqR > 0.00001) {
            val denom = sqrt(sumSqL * sumSqR)
            (sumLR / denom).toFloat().coerceIn(-1.0f, 1.0f)
        } else {
            1.0f
        }
        val recommendedCrossfeed = AudioVolumeAnalyzer.calculateRecommendedCrossfeed(channelCorrelation)

        return VolumeAnalysisResult(
            avgVolume = avgVolume,
            peakVolume = peakVolume,
            trackGain = trackGain,
            channelCorrelation = channelCorrelation,
            recommendedCrossfeed = recommendedCrossfeed
        )
    }

    fun finishSongAnalysis(): VolumeAnalysisResult? {
        val songId = currentSongId
        if (songId == -1L || totalSamples == 0L) return null
        val result = computeAnalysisResult()
        onAnalysisUpdate?.invoke(songId, result, true)
        currentSongId = -1L
        return result
    }
}

object AudioVolumeAnalyzer {

    const val TARGET_RMS = 0.15f
    const val MAX_PEAK = 0.98f

    fun calculateRecommendedCrossfeed(correlation: Float): Float {
        if (correlation >= 0.35f) return 0.0f
        val rawAlpha = (0.35f - correlation) * 0.7f
        return rawAlpha.coerceIn(0.0f, 0.35f)
    }

    fun calculateTrackGain(
        rms: Float,
        peak: Float,
        targetRms: Float = TARGET_RMS,
        maxPeak: Float = MAX_PEAK,
        maxGainBoost: Float = 4.0f
    ): Float {
        if (rms <= 0.0001f) return 1.0f
        val rawGain = targetRms / rms
        val maxGain = if (peak > 0.0001f) (maxPeak / peak) else maxGainBoost
        return min(rawGain, maxGain).coerceIn(0.25f, maxGainBoost)
    }

    fun calculateAlbumGain(
        songs: List<Song>,
        targetRms: Float = TARGET_RMS,
        maxPeak: Float = MAX_PEAK,
        maxGainBoost: Float = 4.0f
    ): Float {
        val validSongs = songs.filter { it.avgVolume > 0.0001f }
        if (validSongs.isEmpty()) return 1.0f

        val sumRmsSq = validSongs.fold(0.0) { acc, song -> acc + (song.avgVolume * song.avgVolume) }
        val albumAvgRms = sqrt(sumRmsSq / validSongs.size).toFloat()
        val albumMaxPeak = validSongs.maxOfOrNull { it.peakVolume } ?: 0.9f

        if (albumAvgRms <= 0.0001f) return 1.0f
        val rawGain = targetRms / albumAvgRms
        val maxGain = if (albumMaxPeak > 0.0001f) (maxPeak / albumMaxPeak) else maxGainBoost
        return min(rawGain, maxGain).coerceIn(0.25f, maxGainBoost)
    }

    fun calculateNormalizationSummary(
        songs: List<Song>,
        settings: NormalizationSettings = NormalizationSettings()
    ): NormalizationSummary {
        val totalSongs = songs.size
        val validVolumeSongs = songs.filter { it.isVolumeAnalyzed }
        val validStereoSongs = songs.filter { it.isStereoAnalyzed }
        val analyzedCount = validVolumeSongs.size
        val stereoAnalyzedCount = validStereoSongs.size

        if (validVolumeSongs.isEmpty()) {
            return NormalizationSummary(totalSongs = totalSongs, analyzedSongs = 0, stereoAnalyzedSongs = stereoAnalyzedCount)
        }

        val sumRmsSq = validVolumeSongs.fold(0.0) { acc, song -> acc + (song.avgVolume * song.avgVolume) }
        val avgRms = sqrt(sumRmsSq / validVolumeSongs.size).toFloat()

        val peakLimitedCount = validVolumeSongs.count { song ->
            val rawGain = settings.targetRms / song.avgVolume
            val maxPeakGain = if (song.peakVolume > 0.0001f) settings.maxPeak / song.peakVolume else settings.maxGainBoost
            maxPeakGain < rawGain - 0.01f
        }

        val minGain = validVolumeSongs.minOfOrNull { it.trackGain } ?: 1.0f
        val maxGain = validVolumeSongs.maxOfOrNull { it.trackGain } ?: 1.0f
        val hardStereoCount = validVolumeSongs.count { it.recommendedCrossfeed > 0.01f }

        return NormalizationSummary(
            totalSongs = totalSongs,
            analyzedSongs = analyzedCount,
            stereoAnalyzedSongs = stereoAnalyzedCount,
            avgRms = avgRms,
            peakLimitedCount = peakLimitedCount,
            minGain = minGain,
            maxGain = maxGain,
            hardStereoCount = hardStereoCount
        )
    }

    suspend fun analyzeSong(
        context: Context,
        song: Song,
        settings: NormalizationSettings = NormalizationSettings()
    ): VolumeAnalysisResult = withContext(Dispatchers.IO) {
        val result = withTimeoutOrNull(3000L) {
            analyzeSongInternal(context, song, settings)
        }
        result ?: VolumeAnalysisResult(
            avgVolume = if (song.avgVolume > 0.0001f) song.avgVolume else 0.15f,
            peakVolume = if (song.peakVolume > 0.0001f) song.peakVolume else 0.85f,
            trackGain = if (song.trackGain > 0.001f) song.trackGain else 1.0f,
            channelCorrelation = if (song.channelCorrelation != 0f) song.channelCorrelation else 1.0f,
            recommendedCrossfeed = song.recommendedCrossfeed
        )
    }

    private fun analyzeSongInternal(
        context: Context,
        song: Song,
        settings: NormalizationSettings
    ): VolumeAnalysisResult {
        val startTime = System.currentTimeMillis()
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        var pfd: android.os.ParcelFileDescriptor? = null

        var sumSquares = 0.0
        var totalSamples = 0L
        var maxPeakVal = 0.0f
        var sumSqL = 0.0
        var sumSqR = 0.0
        var sumLR = 0.0
        var samplePairs = 0L

        try {
            pfd = try {
                context.contentResolver.openFileDescriptor(song.contentUri, "r")
            } catch (_: Exception) {
                null
            }

            if (pfd != null) {
                extractor.setDataSource(pfd.fileDescriptor)
            } else {
                extractor.setDataSource(context, song.contentUri, null)
            }

            var audioTrackIndex = -1
            var format: MediaFormat? = null

            for (i in 0 until extractor.trackCount) {
                val trackFormat = extractor.getTrackFormat(i)
                val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = trackFormat
                    break
                }
            }

            if (audioTrackIndex >= 0 && format != null) {
                extractor.selectTrack(audioTrackIndex)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
                codec = MediaCodec.createDecoderByType(mime)
                codec.configure(format, null, null, 0)
                codec.start()

                val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                    format.getLong(MediaFormat.KEY_DURATION)
                } else {
                    song.durationMs * 1000L
                }

                val pcmEncoding = if (format.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                    format.getInteger(MediaFormat.KEY_PCM_ENCODING)
                } else {
                    android.media.AudioFormat.ENCODING_PCM_16BIT
                }

                val seekPoints = if (settings.fullScanEnabled && durationUs > 5000000L) {
                    listOf(
                        (durationUs * 0.10).toLong(),
                        (durationUs * 0.30).toLong(),
                        (durationUs * 0.50).toLong(),
                        (durationUs * 0.70).toLong(),
                        (durationUs * 0.90).toLong()
                    )
                } else if (durationUs > 2000000L) {
                    listOf(
                        (durationUs * 0.20).toLong(),
                        (durationUs * 0.50).toLong(),
                        (durationUs * 0.80).toLong()
                    )
                } else {
                    listOf(0L)
                }

                val framesPerWindow = if (settings.fullScanEnabled) 600 else 400
                val bufferInfo = MediaCodec.BufferInfo()

                for (targetUs in seekPoints) {
                    if (targetUs > 0L) {
                        try {
                            extractor.seekTo(targetUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                            codec.flush()
                        } catch (_: Exception) {}
                    }

                    var isEOS = false
                    var decodedFrames = 0
                    var emptyAttempts = 0
                    val maxEmptyAttempts = 50

                    while (!isEOS && decodedFrames < framesPerWindow && emptyAttempts < maxEmptyAttempts) {
                        var processedSomething = false

                        val inputIdx = codec.dequeueInputBuffer(0L)
                        if (inputIdx >= 0) {
                            val inputBuf = codec.getInputBuffer(inputIdx)
                            if (inputBuf != null) {
                                val sampleSize = extractor.readSampleData(inputBuf, 0)
                                if (sampleSize < 0) {
                                    codec.queueInputBuffer(inputIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                    isEOS = true
                                } else {
                                    val sampleTime = extractor.sampleTime
                                    codec.queueInputBuffer(inputIdx, 0, sampleSize, sampleTime, 0)
                                    extractor.advance()
                                }
                                processedSomething = true
                            }
                        }

                        val outputIdx = codec.dequeueOutputBuffer(bufferInfo, 0L)
                        if (outputIdx >= 0) {
                            val outputBuf = codec.getOutputBuffer(outputIdx)
                            if (outputBuf != null && bufferInfo.size > 0) {
                                outputBuf.position(bufferInfo.offset)
                                outputBuf.limit(bufferInfo.offset + bufferInfo.size)
                                outputBuf.order(ByteOrder.LITTLE_ENDIAN)

                                if (pcmEncoding == android.media.AudioFormat.ENCODING_PCM_FLOAT) {
                                    val floatBuf = outputBuf.asFloatBuffer()
                                    val remainingFloats = floatBuf.remaining()
                                    if (remainingFloats > 0) {
                                        var sIdx = 0
                                        while (sIdx < remainingFloats - 1) {
                                            val sampleL = floatBuf.get(sIdx).coerceIn(-1.0f, 1.0f)
                                            val sampleR = floatBuf.get(sIdx + 1).coerceIn(-1.0f, 1.0f)
                                            val absL = abs(sampleL)
                                            val absR = abs(sampleR)

                                            sumSquares += (sampleL * sampleL) + (sampleR * sampleR)
                                            if (absL > maxPeakVal) maxPeakVal = absL
                                            if (absR > maxPeakVal) maxPeakVal = absR

                                            sumSqL += (sampleL * sampleL)
                                            sumSqR += (sampleR * sampleR)
                                            sumLR += (sampleL * sampleR)
                                            samplePairs++

                                            sIdx += 4
                                        }
                                        totalSamples += (remainingFloats / 2)
                                    }
                                } else {
                                    val shortBuf = outputBuf.asShortBuffer()
                                    val remainingShorts = shortBuf.remaining()
                                    if (remainingShorts > 0) {
                                        var sIdx = 0
                                        while (sIdx < remainingShorts - 1) {
                                            val sampleL = shortBuf.get(sIdx).toFloat() / 32768.0f
                                            val sampleR = shortBuf.get(sIdx + 1).toFloat() / 32768.0f
                                            val absL = abs(sampleL)
                                            val absR = abs(sampleR)

                                            sumSquares += (sampleL * sampleL) + (sampleR * sampleR)
                                            if (absL > maxPeakVal) maxPeakVal = absL
                                            if (absR > maxPeakVal) maxPeakVal = absR

                                            sumSqL += (sampleL * sampleL)
                                            sumSqR += (sampleR * sampleR)
                                            sumLR += (sampleL * sampleR)
                                            samplePairs++

                                            sIdx += 4
                                        }
                                        totalSamples += (remainingShorts / 2)
                                    }
                                }
                                decodedFrames++
                                processedSomething = true
                            }
                            codec.releaseOutputBuffer(outputIdx, false)
                        }

                        if (!processedSomething) {
                            emptyAttempts++
                        } else {
                            emptyAttempts = 0
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            try {
                codec?.stop()
            } catch (_: Exception) {}
            try {
                codec?.release()
            } catch (_: Exception) {}
            try {
                extractor.release()
            } catch (_: Exception) {}
            try {
                pfd?.close()
            } catch (_: Exception) {}
        }

        val elapsed = System.currentTimeMillis() - startTime
        if (elapsed > 0) {
            android.util.Log.d("AudioVolumeAnalyzer", "Analyzed volume for '${song.title}' (${totalSamples} samples in ${elapsed}ms: ${totalSamples / elapsed} samples/ms)")
        }

        val avgVolume = if (totalSamples > 0) sqrt(sumSquares / totalSamples).toFloat() else 0.15f
        val peakVolume = if (maxPeakVal > 0.001f) maxPeakVal else 0.85f
        val trackGain = calculateTrackGain(
            rms = avgVolume,
            peak = peakVolume,
            targetRms = settings.targetRms,
            maxPeak = settings.maxPeak,
            maxGainBoost = settings.maxGainBoost
        )

        val channelCorrelation = if (samplePairs > 0 && sumSqL > 0.00001 && sumSqR > 0.00001) {
            val denom = sqrt(sumSqL * sumSqR)
            (sumLR / denom).toFloat().coerceIn(-1.0f, 1.0f)
        } else {
            1.0f
        }
        val recommendedCrossfeed = calculateRecommendedCrossfeed(channelCorrelation)

        return VolumeAnalysisResult(
            avgVolume = avgVolume,
            peakVolume = peakVolume,
            trackGain = trackGain,
            channelCorrelation = channelCorrelation,
            recommendedCrossfeed = recommendedCrossfeed
        )
    }

    suspend fun analyzeAllSongsInDatabase(
        context: Context,
        database: MusicDatabase,
        settings: NormalizationSettings = NormalizationSettings(),
        forceRescan: Boolean = false,
        resumeSongId: Long = -1L,
        onProgress: (current: Int, total: Int, status: String, currentSongId: Long) -> Unit = { _, _, _, _ -> }
    ): Pair<Int, Int> = BackgroundTaskGate.runAsBackgroundTask {
        val allSongs = database.getAllSongs()
        if (allSongs.isEmpty()) return@runAsBackgroundTask Pair(0, 0)

        val total = allSongs.size
        val pendingSongs = if (forceRescan) allSongs else database.getPendingVolumeAnalysisSongs()

        if (pendingSongs.isEmpty()) {
            onProgress(total, total, "All songs analyzed ($total/$total)", -1L)
            return@runAsBackgroundTask Pair(total, 0)
        }

        var analyzedCount = total - pendingSongs.size
        var failedCount = 0

        val startIndex = if (resumeSongId != -1L) {
            val idx = pendingSongs.indexOfFirst { it.id == resumeSongId }
            if (idx != -1) idx else 0
        } else {
            0
        }

        val batchItems = mutableListOf<com.travelingtunes.app.core.database.VolumeBatchItem>()

        for (i in startIndex until pendingSongs.size) {
            val song = pendingSongs[i]
            BackgroundTaskGate.checkYieldAndPause()

            val currentProgressIndex = total - pendingSongs.size + i + 1
            val statusMsg = if (song.isVolumeAnalyzed && !song.isStereoAnalyzed) {
                "Analyzing stereo correlation ($currentProgressIndex/$total): ${song.title}"
            } else {
                "Analyzing volume & stereo ($currentProgressIndex/$total): ${song.title}"
            }
            onProgress(currentProgressIndex, total, statusMsg, song.id)

            try {
                val result = analyzeSong(context, song, settings)
                batchItems.add(
                    com.travelingtunes.app.core.database.VolumeBatchItem(
                        songId = song.id,
                        avgVolume = result.avgVolume,
                        peakVolume = result.peakVolume,
                        trackGain = result.trackGain,
                        albumGain = 1.0f,
                        channelCorrelation = result.channelCorrelation,
                        recommendedCrossfeed = result.recommendedCrossfeed
                    )
                )
                analyzedCount++

                if (batchItems.size >= 25) {
                    database.updateSongVolumeAnalysisBatch(batchItems)
                    batchItems.clear()
                }
            } catch (_: Exception) {
                failedCount++
            }
            kotlinx.coroutines.delay(20L)
        }

        if (batchItems.isNotEmpty()) {
            database.updateSongVolumeAnalysisBatch(batchItems)
            batchItems.clear()
        }

        // Single-pass album gain calculation on updated songs
        val updatedSongs = database.getAllSongs()
        val albumGroups = updatedSongs.groupBy { it.albumKey }
        val albumBatchItems = mutableListOf<com.travelingtunes.app.core.database.VolumeBatchItem>()

        for ((_, albumSongs) in albumGroups) {
            BackgroundTaskGate.checkYieldAndPause()
            val albumGain = calculateAlbumGain(
                songs = albumSongs,
                targetRms = settings.targetRms,
                maxPeak = settings.maxPeak,
                maxGainBoost = settings.maxGainBoost
            )
            for (song in albumSongs) {
                albumBatchItems.add(
                    com.travelingtunes.app.core.database.VolumeBatchItem(
                        songId = song.id,
                        avgVolume = song.avgVolume,
                        peakVolume = song.peakVolume,
                        trackGain = song.trackGain,
                        albumGain = albumGain,
                        channelCorrelation = song.channelCorrelation,
                        recommendedCrossfeed = song.recommendedCrossfeed
                    )
                )
            }
        }

        if (albumBatchItems.isNotEmpty()) {
            database.updateSongVolumeAnalysisBatch(albumBatchItems)
        }

        onProgress(total, total, "Volume analysis complete ($analyzedCount analyzed)", -1L)
        Pair(analyzedCount, failedCount)
    }
}
