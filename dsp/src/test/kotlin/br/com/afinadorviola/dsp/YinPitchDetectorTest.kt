package br.com.afinadorviola.dsp

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YinPitchDetectorTest {
    private val sampleRate = 44_100
    private val frameSize = 4096
    private val detector = YinPitchDetector(sampleRate, frameSize)

    @Test
    fun detectsAllSixOpenStringsWithinTwoCents() {
        for (string in GuitarString.entries) {
            val expected = string.note.frequency
            val actual = checkNotNull(detector.detect(tone(expected))) { string.name }
            assertEquals(string.name, 0.0, Tuning.centsBetween(actual, expected), 2.0)
        }
    }

    @Test
    fun detectsDecayingFundamentalWithHarmonicsAndNoise() {
        val expected = GuitarString.A.note.frequency
        val random = Random(42)
        val frame = ShortArray(frameSize) { i ->
            val angle = 2.0 * PI * expected * i / sampleRate
            val envelope = exp(-i / 8500.0)
            val signal = 0.33 * sin(angle) + 0.52 * sin(2 * angle) + 0.10 * sin(3 * angle)
            ((envelope * signal + random.nextDouble(-0.04, 0.04)) * 24_000).toInt().toShort()
        }
        val actual = checkNotNull(detector.detect(frame))
        assertTrue(abs(Tuning.centsBetween(actual, expected)) < 5.0)
    }

    @Test
    fun rejectsSilenceDcOffsetWeakSignalsAndWhiteNoise() {
        val random = Random(24)
        assertNull(detector.detect(ShortArray(frameSize)))
        assertNull(detector.detect(ShortArray(frameSize) { 5000 }))
        assertNull(detector.detect(tone(110.0, amplitude = 80)))
        assertNull(detector.detect(ShortArray(frameSize) { random.nextInt(-7000, 7000).toShort() }))
    }

    @Test
    fun detectsAClearNoteBetweenOpenStringPitches() {
        val expected = 440.0 * 2.0.pow(1.0 / 12.0)
        val actual = checkNotNull(detector.detect(tone(expected)))
        assertEquals(70, Tuning.read(actual).detectedNote.midi)
    }

    private fun tone(frequency: Double, amplitude: Int = 12_000): ShortArray =
        ShortArray(frameSize) { i ->
            (amplitude * sin(2.0 * PI * frequency * i / sampleRate)).toInt().toShort()
        }
}
