package com.travelingtunes.app.core.media

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

@UnstableApi
class CrossfeedAudioProcessor : BaseAudioProcessor() {

    @Volatile
    var crossfeedAmount: Float = 0.0f
        set(value) {
            field = value.coerceIn(0.0f, 1.0f)
        }

    @Volatile
    private var pcmEncoding = C.ENCODING_PCM_16BIT

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.channelCount != 2) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        val isSupportedPcm = (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT) || (inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT)
        if (!isSupportedPcm) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        pcmEncoding = inputAudioFormat.encoding
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        var position = inputBuffer.position()
        val limit = inputBuffer.limit()
        val remaining = limit - position
        if (remaining <= 0) return

        val buffer = replaceOutputBuffer(remaining)

        val alpha = crossfeedAmount
        if (alpha <= 0.001f) {
            buffer.put(inputBuffer)
            buffer.flip()
            return
        }

        val directWeight = 1.0f - (alpha * 0.5f)
        val crossWeight = alpha * 0.5f

        inputBuffer.order(ByteOrder.LITTLE_ENDIAN)
        buffer.order(ByteOrder.LITTLE_ENDIAN)

        if (pcmEncoding == C.ENCODING_PCM_FLOAT) {
            while (position <= (limit - 8)) {
                val sampleL = inputBuffer.getFloat(position)
                val sampleR = inputBuffer.getFloat(position + 4)

                val outL = (sampleL * directWeight + sampleR * crossWeight).coerceIn(-1.0f, 1.0f)
                val outR = (sampleR * directWeight + sampleL * crossWeight).coerceIn(-1.0f, 1.0f)

                buffer.putFloat(outL)
                buffer.putFloat(outR)

                position += 8
            }
        } else {
            while (position <= (limit - 4)) {
                val sampleL = inputBuffer.getShort(position).toInt()
                val sampleR = inputBuffer.getShort(position + 2).toInt()

                val outL = (sampleL * directWeight + sampleR * crossWeight).roundToInt().coerceIn(-32768, 32767).toShort()
                val outR = (sampleR * directWeight + sampleL * crossWeight).roundToInt().coerceIn(-32768, 32767).toShort()

                buffer.putShort(outL)
                buffer.putShort(outR)

                position += 4
            }
        }

        inputBuffer.position(limit)
        buffer.flip()
    }
}
