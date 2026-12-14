package app.endscom.quintas.tuner

import kotlin.math.ln
import kotlin.math.roundToInt

/** Frecuencia de referencia: La 4 = 440 Hz. */
const val A4_HZ = 440.0

private val NOTE_NAMES = listOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B")

/**
 * Lo que el afinador escucha: la nota cromática más cercana, en cualquier octava.
 * [cents] es cuánto se aleja de esa nota (negativo = grave), entre −50 y +50.
 */
data class TunerReading(
    val note: String,
    val octave: Int,
    val cents: Float,
    val frequency: Float,
    /** Frecuencia exacta de la nota detectada, para comparar. */
    val target: Double,
)

/** La nota más cercana a [frequency] en la escala cromática (temperamento igual, La 4 = 440 Hz). */
fun noteFor(frequency: Float): TunerReading {
    // Número MIDI con decimales: 69 = La 4; cada semitono suma 1
    val midi = 69 + 12 * ln(frequency / A4_HZ) / ln(2.0)
    val nearest = midi.roundToInt()
    val cents = ((midi - nearest) * 100).toFloat()
    val target = A4_HZ * Math.pow(2.0, (nearest - 69) / 12.0)
    return TunerReading(
        note = NOTE_NAMES[Math.floorMod(nearest, 12)],
        octave = Math.floorDiv(nearest, 12) - 1,
        cents = cents,
        frequency = frequency,
        target = target,
    )
}
