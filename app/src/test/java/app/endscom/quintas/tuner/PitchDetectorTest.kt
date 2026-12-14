package app.endscom.quintas.tuner

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class PitchDetectorTest {

    private val STANDARD = listOf(
        "E2" to 82.41, "A2" to 110.0, "D3" to 146.83, "G3" to 196.0, "B3" to 246.94, "E4" to 329.63,
        "C2 (Drop C)" to 65.41, "A1" to 55.0,
    )

    /** Señal parecida a una cuerda: fundamental débil y armónicos fuertes, como la 6ª cuerda. */
    private fun guitarLike(freq: Double, rate: Int, size: Int): FloatArray =
        FloatArray(size) { i ->
            val t = i.toDouble() / rate
            (0.3 * sin(2 * PI * freq * t) +
                0.8 * sin(2 * PI * 2 * freq * t) +
                0.5 * sin(2 * PI * 3 * freq * t) +
                0.3 * sin(2 * PI * 4 * freq * t)).toFloat() * 0.3f
        }

    @Test
    fun detectsEveryStandardString() {
        for (rate in intArrayOf(16_000, 44_100)) {
            val size = if (rate <= 16_000) 2048 else 4096
            val detector = PitchDetector(rate, size, minFrequency = 50.0) // igual que TunerEngine
            for ((name, freq) in STANDARD) {
                val found = detector.detect(guitarLike(freq, rate, size))
                    ?: error("No detectó $name a $rate Hz")
                // Menos de 2 cents de error
                assertEquals("$name a $rate Hz", freq, found.toDouble(), freq * 0.0012)
            }
        }
    }

    @Test
    fun detectsOutOfTuneString() {
        val detector = PitchDetector(16_000, 2048)
        val found = detector.detect(guitarLike(106.0, 16_000, 2048))!!
        assertEquals(106.0, found.toDouble(), 0.2)
    }

    /** Afinación medio tono abajo con ruido de fondo fuerte, como un micrófono de reloj lejos de la guitarra. */
    @Test
    fun detectsHalfStepDownWithNoise() {
        val halfStepDown = listOf(77.78, 103.83, 138.59, 185.0, 233.08, 311.13) // E♭ A♭ D♭ G♭ B♭ E♭
        val random = java.util.Random(7)
        val errors = halfStepDown.map { freq ->
            val detector = PitchDetector(16_000, 2048, minFrequency = 50.0)
            val signal = guitarLike(freq, 16_000, 2048)
            for (i in signal.indices) signal[i] += (random.nextGaussian() * 0.12).toFloat()
            val found = detector.detect(signal)
            freq to found?.let { 1200 * Math.log(it / freq) / Math.log(2.0) }
        }
        // Con tanto ruido una sola lectura puede errar unos cents (en la app la mediana lo suaviza),
        // pero nunca debe faltar la nota ni saltar de octava (±1200 cents)
        val bad = errors.filter { (_, cents) -> cents == null || Math.abs(cents) > 10 }
        assertEquals("Errores en cents por frecuencia: $errors", emptyList<Pair<Double, Double?>>(), bad)
    }

    @Test
    fun silenceIsNotANote() {
        val detector = PitchDetector(16_000, 2048)
        assertEquals(null, detector.detect(FloatArray(2048)))
    }
}
