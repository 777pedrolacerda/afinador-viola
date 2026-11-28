package br.com.afinadorviola.dsp

import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToInt

data class MusicalNote(val midi: Int) {
    val pitchClass: Int get() = midi % 12
    val octave: Int get() = midi / 12 - 1
    val frequency: Double get() = 440.0 * 2.0.pow((midi - 69) / 12.0)
}

enum class GuitarString(val number: Int, val note: MusicalNote) {
    LOW_E(6, MusicalNote(40)),
    A(5, MusicalNote(45)),
    D(4, MusicalNote(50)),
    G(3, MusicalNote(55)),
    B(2, MusicalNote(59)),
    HIGH_E(1, MusicalNote(64)),
}

data class TuningReading(
    val frequency: Double,
    val detectedNote: MusicalNote,
    val targetNote: MusicalNote,
    val cents: Double,
)

object Tuning {
    const val IN_TUNE_CENTS = 5.0
    const val METER_LIMIT_CENTS = 50.0

    fun read(frequency: Double, string: GuitarString? = null): TuningReading {
        require(frequency.isFinite() && frequency > 0.0)
        val nearest = MusicalNote((69.0 + 12.0 * log2(frequency / 440.0)).roundToInt())
        val target = string?.note ?: nearest
        return TuningReading(frequency, nearest, target, centsBetween(frequency, target.frequency))
    }

    internal fun centsBetween(frequency: Double, reference: Double): Double =
        1200.0 * log2(frequency / reference)
}
