package app.endscom.quintas.tuner

import org.junit.Assert.assertEquals
import org.junit.Test

class NotesTest {

    private fun name(f: Float) = noteFor(f).let { "${it.note}${it.octave}" }

    @Test
    fun namesStandardAndAlternateTunings() {
        assertEquals("E2", name(82.41f))
        assertEquals("A4", name(440f))
        assertEquals("D2", name(73.42f))   // Drop D
        assertEquals("C2", name(65.41f))   // Drop C
        assertEquals("D♯2", name(77.78f))  // medio tono abajo
        assertEquals("C♯4", name(277.18f))
        assertEquals("B3", name(246.94f))
    }

    @Test
    fun centsAreSignedAndWithinHalfSemitone() {
        val flat = noteFor(108f)       // La 2 un poco grave
        assertEquals("A", flat.note)
        assertEquals(-31.8f, flat.cents, 0.5f)
        val sharp = noteFor(445f)
        assertEquals("A", sharp.note)
        assertEquals(19.6f, sharp.cents, 0.5f)
        assertEquals(440.0, sharp.target, 0.001)
    }
}
