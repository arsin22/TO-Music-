package com.example.audio

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.example.data.model.VocalIsolationMode
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.roundToInt

/**
 * Zero-dependency real-time stereo Mid/Side DSP processor that attenuates center vocals
 * (Karaoke / Instrumental) or isolates center vocals (Vocal Focus) directly inside ExoPlayer's
 * PCM AudioSink without AI model overhead or playback glitches when toggling live.
 */
@OptIn(UnstableApi::class)
class VocalIsolationAudioProcessor : BaseAudioProcessor() {

    private var lowMidState: Float = 0f
    private var lpAlpha: Float = 0.023f

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        val encoding = inputAudioFormat.encoding
        if (encoding != C.ENCODING_PCM_16BIT && encoding != C.ENCODING_PCM_FLOAT) {
            return AudioFormat.NOT_SET
        }
        val sr = inputAudioFormat.sampleRate.coerceAtLeast(8000).toFloat()
        val omega = 2f * PI.toFloat() * 165f
        lpAlpha = (omega / (omega + sr)).coerceIn(0.002f, 0.25f)
        return inputAudioFormat
    }

    override fun onFlush() {
        lowMidState = 0f
    }

    override fun onReset() {
        lowMidState = 0f
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining <= 0) return

        val mode = PlaybackService.vocalIsolationMode
        val channels = inputAudioFormat.channelCount
        val out = replaceOutputBuffer(remaining)

        if (mode == VocalIsolationMode.NORMAL || channels < 2) {
            out.put(inputBuffer)
            out.flip()
            return
        }

        val encoding = inputAudioFormat.encoding
        if (encoding == C.ENCODING_PCM_16BIT) {
            processPcm16(inputBuffer, out, channels, mode)
        } else if (encoding == C.ENCODING_PCM_FLOAT) {
            processPcmFloat(inputBuffer, out, channels, mode)
        } else {
            out.put(inputBuffer)
        }
        out.flip()
    }

    private fun processPcm16(
        src: ByteBuffer,
        dst: ByteBuffer,
        channels: Int,
        mode: VocalIsolationMode
    ) {
        val frameBytes = channels * 2
        while (src.remaining() >= frameBytes) {
            val lRaw = src.short
            val rRaw = src.short
            val l = lRaw / 32768f
            val r = rRaw / 32768f

            val mid = 0.5f * (l + r)
            val side = 0.5f * (l - r)
            lowMidState += lpAlpha * (mid - lowMidState)
            val highMid = mid - lowMidState

            val outL: Float
            val outR: Float
            if (mode == VocalIsolationMode.KARAOKE_INSTRUMENTAL) {
                val baseCenter = lowMidState * 0.94f + highMid * 0.10f
                val wideSide = side * 1.18f
                outL = (baseCenter + wideSide).coerceIn(-0.999f, 0.999f)
                outR = (baseCenter - wideSide).coerceIn(-0.999f, 0.999f)
            } else {
                val vocalCenter = lowMidState * 0.34f + highMid * 1.24f
                val subtleSide = side * 0.15f
                outL = (vocalCenter + subtleSide).coerceIn(-0.999f, 0.999f)
                outR = (vocalCenter - subtleSide).coerceIn(-0.999f, 0.999f)
            }

            dst.putShort((outL * 32767f).roundToInt().coerceIn(-32768, 32767).toShort())
            dst.putShort((outR * 32767f).roundToInt().coerceIn(-32768, 32767).toShort())

            for (ch in 2 until channels) {
                val extra = src.short
                dst.putShort(if (mode == VocalIsolationMode.VOCAL_FOCUS) (extra * 0.3f).roundToInt().toShort() else extra)
            }
        }
        if (src.hasRemaining()) {
            dst.put(src)
        }
    }

    private fun processPcmFloat(
        src: ByteBuffer,
        dst: ByteBuffer,
        channels: Int,
        mode: VocalIsolationMode
    ) {
        val frameBytes = channels * 4
        while (src.remaining() >= frameBytes) {
            val l = src.float.let { if (it.isFinite()) it else 0f }
            val r = src.float.let { if (it.isFinite()) it else 0f }

            val mid = 0.5f * (l + r)
            val side = 0.5f * (l - r)
            lowMidState += lpAlpha * (mid - lowMidState)
            val highMid = mid - lowMidState

            val outL: Float
            val outR: Float
            if (mode == VocalIsolationMode.KARAOKE_INSTRUMENTAL) {
                val baseCenter = lowMidState * 0.94f + highMid * 0.10f
                val wideSide = side * 1.18f
                outL = (baseCenter + wideSide).coerceIn(-1f, 1f)
                outR = (baseCenter - wideSide).coerceIn(-1f, 1f)
            } else {
                val vocalCenter = lowMidState * 0.34f + highMid * 1.24f
                val subtleSide = side * 0.15f
                outL = (vocalCenter + subtleSide).coerceIn(-1f, 1f)
                outR = (vocalCenter - subtleSide).coerceIn(-1f, 1f)
            }

            dst.putFloat(outL)
            dst.putFloat(outR)

            for (ch in 2 until channels) {
                val extra = src.float
                dst.putFloat(if (mode == VocalIsolationMode.VOCAL_FOCUS) extra * 0.3f else extra)
            }
        }
        if (src.hasRemaining()) {
            dst.put(src)
        }
    }
}
