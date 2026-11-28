package br.com.afinadorviola.dsp

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.sqrt

/** YIN for a single mono PCM16 frame. One instance belongs to one capture session. */
class YinPitchDetector(private val sampleRate: Int, private val frameSize: Int) {
    // Averaging before decimation reduces high-frequency noise and the cost of YIN.
    private val analysisRate = sampleRate.toDouble() / DECIMATION
    private val minLag = floor(analysisRate / MAX_FREQUENCY).toInt().coerceAtLeast(2)
    private val maxLag = ceil(analysisRate / MIN_FREQUENCY).toInt()
    private val signal = DoubleArray(frameSize / DECIMATION)
    private val difference = DoubleArray(maxLag + 2)
    private val comparisonSize = signal.size - maxLag - 1

    init {
        require(minLag < maxLag && comparisonSize >= maxLag)
    }

    fun detect(frame: ShortArray): Double? {
        require(frame.size == frameSize)

        var sum = 0.0
        var squaredSum = 0.0
        for (i in signal.indices) {
            val start = i * DECIMATION
            var block = 0
            for (j in 0 until DECIMATION) {
                block += frame[start + j]
            }
            val value = block / (32768.0 * DECIMATION)
            signal[i] = value
            sum += value
            squaredSum += value * value
        }

        val mean = sum / signal.size
        val rms = sqrt((squaredSum / signal.size - mean * mean).coerceAtLeast(0.0))
        if (rms < MIN_RMS) return null

        difference[0] = 1.0
        var runningSum = 0.0
        for (lag in 1..maxLag + 1) {
            var squaredDifference = 0.0
            for (i in 0 until comparisonSize) {
                val delta = signal[i] - signal[i + lag]
                squaredDifference += delta * delta
            }

            // Cumulative mean normalized difference (CMNDF).
            runningSum += squaredDifference
            difference[lag] = if (runningSum > 0.0) {
                squaredDifference * lag / runningSum
            } else {
                1.0
            }
        }

        for (lag in minLag..maxLag) {
            if (difference[lag] >= YIN_THRESHOLD) continue

            var valley = lag
            while (valley < maxLag && difference[valley + 1] < difference[valley]) {
                valley++
            }

            val period = interpolatePeriod(valley)
            val frequency = analysisRate / period
            return frequency.takeIf { it in MIN_FREQUENCY..MAX_FREQUENCY }
        }
        return null
    }

    private fun interpolatePeriod(lag: Int): Double {
        val before = difference[lag - 1]
        val center = difference[lag]
        val after = difference[lag + 1]
        val curvature = before - 2.0 * center + after
        if (abs(curvature) < 1e-12) return lag.toDouble()
        return lag + ((before - after) / (2.0 * curvature)).coerceIn(-0.5, 0.5)
    }

    private companion object {
        const val DECIMATION = 4
        const val MIN_FREQUENCY = 60.0
        const val MAX_FREQUENCY = 1200.0
        const val MIN_RMS = 0.004
        const val YIN_THRESHOLD = 0.14
    }
}
