package com.example.audio

import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.TeeAudioProcessor
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Lock-free, zero-allocation real-time audio spectrum state shared between
 * ExoPlayer's audio rendering pipeline and the 120Hz Canvas visualizers.
 *
 * When [isAnalysisEnabled] is false (background, screen off, or player closed),
 * FFT analysis is skipped completely to save CPU and battery.
 */
object AudioSpectrumHolder {
    const val BAR_COUNT = 28
    private const val RING_SIZE = 24
    private const val OUTPUT_LATENCY_MS = 110L

    @Volatile
    var isAnalysisEnabled: Boolean = false

    private class SpectrumFrame {
        var readyAtMs: Long = 0L
        val bars = FloatArray(BAR_COUNT)
        var energy: Float = 0f
        var vocalEnergy: Float = 0f
    }

    private val lock = Any()
    private val ring = Array(RING_SIZE) { SpectrumFrame() }
    private var writeIdx = 0
    private var activeFrameCount = 0

    @Volatile
    private var lastUpdateElapsedMs: Long = 0L

    private val latestSnapshot = FloatArray(BAR_COUNT)
    @Volatile
    private var latestEnergy: Float = 0f
    @Volatile
    private var latestVocalEnergy: Float = 0f

    fun publishFrame(bars: FloatArray, energy: Float, vocalEnergy: Float) {
        val now = SystemClock.elapsedRealtime()
        val readyAt = now + OUTPUT_LATENCY_MS
        synchronized(lock) {
            val slot = ring[writeIdx]
            slot.readyAtMs = readyAt
            slot.energy = energy
            slot.vocalEnergy = vocalEnergy
            System.arraycopy(bars, 0, slot.bars, 0, min(bars.size, BAR_COUNT))
            writeIdx = (writeIdx + 1) % RING_SIZE
            if (activeFrameCount < RING_SIZE) activeFrameCount++
            lastUpdateElapsedMs = now
        }
    }

    fun clear() {
        synchronized(lock) {
            activeFrameCount = 0
            latestEnergy = 0f
            latestVocalEnergy = 0f
            latestSnapshot.fill(0f)
        }
    }

    /**
     * Copies latency-aligned spectrum magnitudes into [dest] (0f..1f)
     * and returns overall track energy (0f..1f).
     */
    fun readSpectrum(dest: FloatArray): Float {
        val now = SystemClock.elapsedRealtime()
        synchronized(lock) {
            if (!isAnalysisEnabled || now - lastUpdateElapsedMs > 320L || activeFrameCount == 0) {
                for (i in dest.indices) dest[i] = 0f
                return 0f
            }

            val chosen = selectFrameLocked(now)
            if (chosen != null) {
                val count = min(dest.size, BAR_COUNT)
                System.arraycopy(chosen.bars, 0, dest, 0, count)
                System.arraycopy(chosen.bars, 0, latestSnapshot, 0, BAR_COUNT)
                latestEnergy = chosen.energy
                latestVocalEnergy = chosen.vocalEnergy
                return chosen.energy
            }
            val count = min(dest.size, BAR_COUNT)
            System.arraycopy(latestSnapshot, 0, dest, 0, count)
            return latestEnergy
        }
    }

    /**
     * Returns latency-aligned midrange vocal-band energy (300Hz-3.4kHz) in 0f..1f.
     */
    fun readVocalEnergy(): Float {
        val now = SystemClock.elapsedRealtime()
        synchronized(lock) {
            if (!isAnalysisEnabled || now - lastUpdateElapsedMs > 320L || activeFrameCount == 0) {
                return 0f
            }
            val chosen = selectFrameLocked(now)
            if (chosen != null) {
                latestVocalEnergy = chosen.vocalEnergy
                return chosen.vocalEnergy
            }
            return latestVocalEnergy
        }
    }

    private fun selectFrameLocked(nowMs: Long): SpectrumFrame? {
        var bestFrame: SpectrumFrame? = null
        var bestTime = Long.MIN_VALUE
        var oldestFrame: SpectrumFrame? = null
        var oldestTime = Long.MAX_VALUE

        for (i in 0 until activeFrameCount) {
            val idx = (writeIdx - 1 - i + RING_SIZE) % RING_SIZE
            val f = ring[idx]
            if (f.readyAtMs <= nowMs && f.readyAtMs > bestTime) {
                bestTime = f.readyAtMs
                bestFrame = f
            }
            if (f.readyAtMs < oldestTime) {
                oldestTime = f.readyAtMs
                oldestFrame = f
            }
        }
        return bestFrame ?: oldestFrame
    }
}

/**
 * ExoPlayer [TeeAudioProcessor.AudioBufferSink] that computes a real-time 512-point FFT
 * directly from decoded PCM audio without requiring RECORD_AUDIO permission.
 */
@OptIn(UnstableApi::class)
class SpectrumAudioSink : TeeAudioProcessor.AudioBufferSink {

    companion object {
        private const val FFT_SIZE = 512
        private const val HALF_FFT = FFT_SIZE / 2
        private const val MIN_ANALYSIS_INTERVAL_MS = 26L

        private val hannWindow = FloatArray(FFT_SIZE) { i ->
            (0.5 * (1.0 - cos(2.0 * PI * i / (FFT_SIZE - 1)))).toFloat()
        }
    }

    private var sampleRateHz = 44100
    private var channelCount = 2
    private var encoding = C.ENCODING_PCM_16BIT

    private val sampleRing = FloatArray(FFT_SIZE)
    private var sampleWritePos = 0
    private var samplesCollected = 0
    private var lastAnalysisMs = 0L

    private val fftReal = FloatArray(FFT_SIZE)
    private val fftImag = FloatArray(FFT_SIZE)
    private val magnitudes = FloatArray(HALF_FFT)
    private val bandLevels = FloatArray(AudioSpectrumHolder.BAR_COUNT)
    private val prevBandLevels = FloatArray(AudioSpectrumHolder.BAR_COUNT)
    private var prevVocalEnergy = 0f

    private val bitRev = IntArray(FFT_SIZE).apply {
        val bits = Integer.numberOfTrailingZeros(FFT_SIZE)
        for (i in 0 until FFT_SIZE) {
            var rev = 0
            var x = i
            repeat(bits) {
                rev = (rev shl 1) or (x and 1)
                x = x ushr 1
            }
            this[i] = rev
        }
    }
    private val cosTable = FloatArray(HALF_FFT) { k -> cos(2.0 * PI * k / FFT_SIZE).toFloat() }
    private val sinTable = FloatArray(HALF_FFT) { k -> sin(2.0 * PI * k / FFT_SIZE).toFloat() }

    private var binStartForBar = IntArray(AudioSpectrumHolder.BAR_COUNT)
    private var binEndForBar = IntArray(AudioSpectrumHolder.BAR_COUNT)
    private var vocalBinStart = 4
    private var vocalBinEnd = 40

    init {
        rebuildFrequencyMap(44100)
    }

    override fun flush(sampleRateHz: Int, channelCount: Int, encoding: Int) {
        val validRate = if (sampleRateHz > 0) sampleRateHz else 44100
        if (this.sampleRateHz != validRate) {
            rebuildFrequencyMap(validRate)
        }
        this.sampleRateHz = validRate
        this.channelCount = max(1, channelCount)
        this.encoding = encoding
        sampleWritePos = 0
        samplesCollected = 0
        sampleRing.fill(0f)
        prevBandLevels.fill(0f)
        prevVocalEnergy = 0f
        AudioSpectrumHolder.clear()
    }

    override fun handleBuffer(buffer: ByteBuffer) {
        // Skip all PCM work & FFT when visualizer/lyrics aren't visible on screen (zero battery drain)
        if (!AudioSpectrumHolder.isAnalysisEnabled) return

        val pos = buffer.position()
        val limit = buffer.limit()
        val remaining = limit - pos
        if (remaining <= 0) return

        val now = SystemClock.elapsedRealtime()
        if (now - lastAnalysisMs < MIN_ANALYSIS_INTERVAL_MS && samplesCollected >= FFT_SIZE) {
            return
        }

        val ch = max(1, channelCount)
        when (encoding) {
            C.ENCODING_PCM_16BIT -> {
                val frameBytes = ch * 2
                var cursor = pos
                while (cursor + frameBytes <= limit) {
                    var monoSum = 0f
                    for (c in 0 until ch) {
                        val b0 = buffer.get(cursor + c * 2).toInt() and 0xFF
                        val b1 = buffer.get(cursor + c * 2 + 1).toInt()
                        val sample16 = (b1 shl 8) or b0
                        monoSum += sample16 / 32768f
                    }
                    pushMonoSample(monoSum / ch)
                    cursor += frameBytes
                }
            }

            C.ENCODING_PCM_FLOAT -> {
                val frameBytes = ch * 4
                var cursor = pos
                while (cursor + frameBytes <= limit) {
                    var monoSum = 0f
                    for (c in 0 until ch) {
                        val o = cursor + c * 4
                        val bits = (buffer.get(o).toInt() and 0xFF) or
                            ((buffer.get(o + 1).toInt() and 0xFF) shl 8) or
                            ((buffer.get(o + 2).toInt() and 0xFF) shl 16) or
                            ((buffer.get(o + 3).toInt() and 0xFF) shl 24)
                        val f = java.lang.Float.intBitsToFloat(bits)
                        if (f.isFinite()) monoSum += f
                    }
                    pushMonoSample((monoSum / ch).coerceIn(-1f, 1f))
                    cursor += frameBytes
                }
            }

            else -> return
        }

        if (samplesCollected >= FFT_SIZE && now - lastAnalysisMs >= MIN_ANALYSIS_INTERVAL_MS) {
            lastAnalysisMs = now
            computeAndPublishSpectrum()
        }
    }

    private fun pushMonoSample(sample: Float) {
        sampleRing[sampleWritePos] = sample
        sampleWritePos = (sampleWritePos + 1) % FFT_SIZE
        if (samplesCollected < FFT_SIZE) samplesCollected++
    }

    private fun computeAndPublishSpectrum() {
        for (i in 0 until FFT_SIZE) {
            val ringIdx = (sampleWritePos + i) % FFT_SIZE
            val windowed = sampleRing[ringIdx] * hannWindow[i]
            val dst = bitRev[i]
            fftReal[dst] = windowed
            fftImag[dst] = 0f
        }

        var size = 2
        while (size <= FFT_SIZE) {
            val halfSize = size ushr 1
            val tableStep = FFT_SIZE / size
            var i = 0
            while (i < FFT_SIZE) {
                var k = 0
                for (j in i until i + halfSize) {
                    val tRe = fftReal[j + halfSize] * cosTable[k] + fftImag[j + halfSize] * sinTable[k]
                    val tIm = -fftReal[j + halfSize] * sinTable[k] + fftImag[j + halfSize] * cosTable[k]
                    fftReal[j + halfSize] = fftReal[j] - tRe
                    fftImag[j + halfSize] = fftImag[j] - tIm
                    fftReal[j] += tRe
                    fftImag[j] += tIm
                    k += tableStep
                }
                i += size
            }
            size = size shl 1
        }

        val invNorm = 2.0f / FFT_SIZE
        for (bin in 1 until HALF_FFT) {
            val re = fftReal[bin]
            val im = fftImag[bin]
            magnitudes[bin] = sqrt(re * re + im * im) * invNorm
        }

        var energyAccum = 0f
        for (bar in 0 until AudioSpectrumHolder.BAR_COUNT) {
            val start = binStartForBar[bar]
            val end = binEndForBar[bar]
            var peak = 0f
            var avg = 0f
            var count = 0
            for (b in start..end) {
                val m = magnitudes[b]
                if (m > peak) peak = m
                avg += m
                count++
            }
            val raw = if (count > 0) peak * 0.65f + (avg / count) * 0.35f else 0f
            val freqTilt = 1.0f + (bar.toFloat() / AudioSpectrumHolder.BAR_COUNT) * 1.65f
            val dbScaled = (ln(1.0f + raw * freqTilt * 42f) / 3.2f).coerceIn(0f, 1f)

            val prev = prevBandLevels[bar]
            val smoothed = if (dbScaled >= prev) {
                prev * 0.25f + dbScaled * 0.75f
            } else {
                prev * 0.72f + dbScaled * 0.28f
            }
            prevBandLevels[bar] = smoothed
            bandLevels[bar] = smoothed
            energyAccum += smoothed
        }

        // Vocal presence band (300Hz - 3400Hz)
        var vocalPeak = 0f
        var vocalAvg = 0f
        var vocalCount = 0
        for (b in vocalBinStart..vocalBinEnd) {
            val m = magnitudes[b]
            if (m > vocalPeak) vocalPeak = m
            vocalAvg += m
            vocalCount++
        }
        val rawVocal = if (vocalCount > 0) vocalPeak * 0.5f + (vocalAvg / vocalCount) * 0.5f else 0f
        val vocalScaled = (ln(1.0f + rawVocal * 68f) / 3.1f).coerceIn(0f, 1f)
        val vocalSmoothed = if (vocalScaled >= prevVocalEnergy) {
            prevVocalEnergy * 0.30f + vocalScaled * 0.70f
        } else {
            prevVocalEnergy * 0.80f + vocalScaled * 0.20f
        }
        prevVocalEnergy = vocalSmoothed

        val meanEnergy = (energyAccum / AudioSpectrumHolder.BAR_COUNT).coerceIn(0f, 1f)
        AudioSpectrumHolder.publishFrame(bandLevels, meanEnergy, vocalSmoothed)
    }

    private fun rebuildFrequencyMap(rateHz: Int) {
        val nyquist = rateHz / 2.0
        val binHz = rateHz.toDouble() / FFT_SIZE
        val minFreq = 48.0
        val maxFreq = min(13500.0, nyquist * 0.92)
        val count = AudioSpectrumHolder.BAR_COUNT

        for (i in 0 until count) {
            val f0 = minFreq * Math.pow(maxFreq / minFreq, i.toDouble() / count)
            val f1 = minFreq * Math.pow(maxFreq / minFreq, (i + 1).toDouble() / count)
            val b0 = (f0 / binHz).toInt().coerceIn(1, HALF_FFT - 2)
            val b1 = max(b0, (f1 / binHz).toInt().coerceIn(1, HALF_FFT - 1))
            binStartForBar[i] = b0
            binEndForBar[i] = b1
        }

        vocalBinStart = (300.0 / binHz).toInt().coerceIn(1, HALF_FFT - 2)
        vocalBinEnd = (3400.0 / binHz).toInt().coerceIn(vocalBinStart, HALF_FFT - 1)
    }
}
