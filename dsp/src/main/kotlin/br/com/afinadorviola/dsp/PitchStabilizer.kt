package br.com.afinadorviola.dsp

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln

/** Clears stale readings on silence and waits for a second frame after a pitch jump. */
class PitchStabilizer {
    private var previous: Double? = null

    fun update(frequency: Double?): Double? {
        val last = previous
        if (frequency == null || last == null ||
            abs(Tuning.centsBetween(frequency, last)) > 35.0
        ) {
            previous = frequency
            return null
        }

        val smoothed = exp(0.45 * ln(last) + 0.55 * ln(frequency))
        previous = smoothed
        return smoothed
    }
}
