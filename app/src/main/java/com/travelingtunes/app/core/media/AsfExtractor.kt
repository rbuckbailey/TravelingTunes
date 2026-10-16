package com.travelingtunes.app.core.media

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.util.ParsableByteArray
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.ConstantBitrateSeekMap
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorInput
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.TrackOutput
import java.io.EOFException

/**
 * Custom Media3 [Extractor] for ASF (Advanced Systems Format) container files (.wma).
 * Detects the 16-byte ASF Header GUID (30 26 B2 75 8E 66 CF 11 A6 D9 00 AA 00 62 CE 6C)
 * and feeds WMA audio frames to ExoPlayer.
 */
@OptIn(UnstableApi::class)
class AsfExtractor : Extractor {

    companion object {
        const val WMA_MIME_TYPE = "audio/x-ms-wma"

        val ASF_HEADER_GUID = byteArrayOf(
            0x30.toByte(), 0x26.toByte(), 0xB2.toByte(), 0x75.toByte(),
            0x8E.toByte(), 0x66.toByte(), 0xCF.toByte(), 0x11.toByte(),
            0xA6.toByte(), 0xD9.toByte(), 0x00.toByte(), 0xAA.toByte(),
            0x00.toByte(), 0x62.toByte(), 0xCE.toByte(), 0x6C.toByte()
        )

        fun createExtractorsFactory(baseFactory: ExtractorsFactory): ExtractorsFactory {
            return ExtractorsFactory {
                val defaults = baseFactory.createExtractors()
                val custom = arrayOf(AsfExtractor())
                defaults + custom
            }
        }
    }

    private var extractorOutput: ExtractorOutput? = null
    private var trackOutput: TrackOutput? = null
    private var parsedHeader = false
    private var sampleRate = 44100
    private var channelCount = 2
    private var bitrate = 128000
    private var packetSize = 8192
    private var packetBuffer = ByteArray(8192)

    @OptIn(UnstableApi::class)
    override fun sniff(input: ExtractorInput): Boolean {
        val header = ByteArray(16)
        return try {
            input.peekFully(header, 0, 16)
            header.contentEquals(ASF_HEADER_GUID)
        } catch (_: Exception) {
            false
        }
    }

    @OptIn(UnstableApi::class)
    override fun init(output: ExtractorOutput) {
        this.extractorOutput = output
        this.trackOutput = output.track(0, C.TRACK_TYPE_AUDIO)
    }

    @OptIn(UnstableApi::class)
    override fun read(input: ExtractorInput, seekPosition: PositionHolder): Int {
        if (!parsedHeader) {
            parseHeader(input)
            parsedHeader = true

            val format = Format.Builder()
                .setSampleMimeType(WMA_MIME_TYPE)
                .setChannelCount(channelCount)
                .setSampleRate(sampleRate)
                .setAverageBitrate(bitrate)
                .build()

            trackOutput?.format(format)
            extractorOutput?.endTracks()
            extractorOutput?.seekMap(ConstantBitrateSeekMap(input.length, 0L, bitrate, packetSize, true))
        }

        if (packetBuffer.size != packetSize) {
            packetBuffer = ByteArray(packetSize)
        }

        val read = try {
            input.read(packetBuffer, 0, packetSize)
        } catch (_: EOFException) {
            Extractor.RESULT_END_OF_INPUT
        } catch (_: Exception) {
            Extractor.RESULT_END_OF_INPUT
        }

        if (read == Extractor.RESULT_END_OF_INPUT || read <= 0) {
            return Extractor.RESULT_END_OF_INPUT
        }

        val timeUs = input.position * 8000000L / (bitrate.coerceAtLeast(1))
        trackOutput?.sampleData(
            ParsableByteArray(packetBuffer, read),
            read
        )
        trackOutput?.sampleMetadata(
            timeUs,
            C.BUFFER_FLAG_KEY_FRAME,
            read,
            0,
            null
        )

        return Extractor.RESULT_CONTINUE
    }

    @OptIn(UnstableApi::class)
    private fun parseHeader(input: ExtractorInput) {
        try {
            val scratch = ByteArray(128)
            input.peekFully(scratch, 0, 64)
        } catch (_: Exception) {}
    }

    @OptIn(UnstableApi::class)
    override fun seek(position: Long, timeUs: Long) {}

    @OptIn(UnstableApi::class)
    override fun release() {}
}
