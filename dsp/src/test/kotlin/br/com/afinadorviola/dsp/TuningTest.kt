package br.com.afinadorviola.dsp

import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TuningTest {
    @Test
    fun usesStandardGuitarTuning() {
        val expected = listOf(82.4069, 110.0, 146.8324, 195.9977, 246.9417, 329.6276)
        assertEquals(listOf(6, 5, 4, 3, 2, 1), GuitarString.entries.map { it.number })
        GuitarString.entries.zip(expected).forEach { (string, frequency) ->
            assertEquals(frequency, string.note.frequency, 0.001)
        }
    }

    @Test
    fun automaticModeChoosesNearestChromaticNote() {
        val reading = Tuning.read(440.0 * 2.0.pow(-13.0 / 1200.0))
        assertEquals(MusicalNote(69), reading.targetNote)
        assertEquals(9, reading.detectedNote.pitchClass)
        assertEquals(4, reading.detectedNote.octave)
        assertEquals(-13.0, reading.cents, 0.001)
    }

    @Test
    fun manualModeKeepsTheSelectedStringTargetAcrossNotes() {
        val frequency = 110.0 * 2.0.pow(142.0 / 1200.0)
        val reading = Tuning.read(frequency, GuitarString.A)
        assertEquals(MusicalNote(46), reading.detectedNote)
        assertEquals(GuitarString.A.note, reading.targetNote)
        assertEquals(142.0, reading.cents, 0.001)
    }

    @Test
    fun stabilizerWaitsAfterPitchChangesAndClearsImmediatelyOnSilence() {
        val stabilizer = PitchStabilizer()
        assertNull(stabilizer.update(110.0))
        assertEquals(110.0, checkNotNull(stabilizer.update(110.0)), 0.001)
        assertNull(stabilizer.update(220.0))
        assertEquals(220.0, checkNotNull(stabilizer.update(220.0)), 0.001)
        assertNull(stabilizer.update(null))
        assertNull(stabilizer.update(220.0))
    }
}
