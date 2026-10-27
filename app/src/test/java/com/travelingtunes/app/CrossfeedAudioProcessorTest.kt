package com.travelingtunes.app

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import com.travelingtunes.app.core.media.CrossfeedAudioProcessor
import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class CrossfeedAudioProcessorTest {

    @Test
    fun testConfigureSupportPcm16BitAndFloatStereo() {
        val processor = CrossfeedAudioProcessor()
        val validFormat16 = AudioProcessor.AudioFormat(44100, 2, C.ENCODING_PCM_16BIT)
        val configured16 = processor.configure(validFormat16)

        assertEquals(44100, configured16.sampleRate)
        assertEquals(2, configured16.channelCount)
        assertEquals(C.ENCODING_PCM_16BIT, configured16.encoding)

        val validFormatFloat = AudioProcessor.AudioFormat(48000, 2, C.ENCODING_PCM_FLOAT)
        val configuredFloat = processor.configure(validFormatFloat)

        assertEquals(48000, configuredFloat.sampleRate)
        assertEquals(2, configuredFloat.channelCount)
        assertEquals(C.ENCODING_PCM_FLOAT, configuredFloat.encoding)

        val invalidMonoFormat = AudioProcessor.AudioFormat(44100, 1, C.ENCODING_PCM_16BIT)
        val unconfigured = processor.configure(invalidMonoFormat)
        assertEquals(AudioProcessor.AudioFormat.NOT_SET, unconfigured)
    }

    @Test
    fun testCrossfeedBlendingFloatWhenActive() {
        val processor = CrossfeedAudioProcessor()
        processor.crossfeedAmount = 0.20f // alpha = 0.20 => directWeight = 0.90, crossWeight = 0.10
        val format = AudioProcessor.AudioFormat(44100, 2, C.ENCODING_PCM_FLOAT)
        processor.configure(format)
        processor.flush()

        val input = ByteBuffer.allocateDirect(8).order(ByteOrder.LITTLE_ENDIAN)
        input.putFloat(1.0f) // L = 1.0
        input.putFloat(0.0f) // R = 0.0
        input.flip()

        processor.queueInput(input)
        val output = processor.output
        output.order(ByteOrder.LITTLE_ENDIAN)

        // Expected L_out = 1.0 * 0.9 + 0.0 * 0.1 = 0.9
        // Expected R_out = 0.0 * 0.9 + 1.0 * 0.1 = 0.1
        val outL = output.float
        val outR = output.float

        assertEquals(0.9f, outL, 0.001f)
        assertEquals(0.1f, outR, 0.001f)
    }

    @Test
    fun testCrossfeedPassThroughWhenZero() {
        val processor = CrossfeedAudioProcessor()
        processor.crossfeedAmount = 0.0f
        val format = AudioProcessor.AudioFormat(44100, 2, C.ENCODING_PCM_16BIT)
        processor.configure(format)
        processor.flush()

        val input = ByteBuffer.allocateDirect(8).order(ByteOrder.LITTLE_ENDIAN)
        input.putShort(10000.toShort()) // Left
        input.putShort(0.toShort())     // Right
        input.putShort(0.toShort())     // Left
        input.putShort(20000.toShort()) // Right
        input.flip()

        processor.queueInput(input)
        val output = processor.output
        output.order(ByteOrder.LITTLE_ENDIAN)

        assertEquals(8, output.remaining())
        assertEquals(10000.toShort(), output.short)
        assertEquals(0.toShort(), output.short)
        assertEquals(0.toShort(), output.short)
        assertEquals(20000.toShort(), output.short)
    }

    @Test
    fun testCrossfeedBlendingWhenActive() {
        val processor = CrossfeedAudioProcessor()
        processor.crossfeedAmount = 0.20f // alpha = 0.20 => directWeight = 0.90, crossWeight = 0.10
        val format = AudioProcessor.AudioFormat(44100, 2, C.ENCODING_PCM_16BIT)
        processor.configure(format)
        processor.flush()

        val input = ByteBuffer.allocateDirect(4).order(ByteOrder.LITTLE_ENDIAN)
        input.putShort(10000.toShort()) // L = 10000
        input.putShort(0.toShort())     // R = 0
        input.flip()

        processor.queueInput(input)
        val output = processor.output
        output.order(ByteOrder.LITTLE_ENDIAN)

        // Expected L_out = 10000 * 0.9 + 0 * 0.1 = 9000
        // Expected R_out = 0 * 0.9 + 10000 * 0.1 = 1000
        val outL = output.short
        val outR = output.short

        assertEquals(9000.toShort(), outL)
        assertEquals(1000.toShort(), outR)
    }
}
