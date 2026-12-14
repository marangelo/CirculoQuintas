package app.endscom.quintas.music

import org.junit.Assert.assertEquals
import org.junit.Test

class GeneralCircleTest {

    private fun chords(root: String, minor: Boolean = false) =
        generalCircle(CHROMATIC.indexOf(root), minor).map { it.chord }

    /** La lista de referencia de círculos mayores: I – vi – ii – V7. */
    @Test
    fun majorMatchesReferenceList() {
        assertEquals(listOf("C", "Am", "Dm", "G7"), chords("C"))
        assertEquals(listOf("D", "Bm", "Em", "A7"), chords("D"))
        assertEquals(listOf("E", "C#m", "F#m", "B7"), chords("E"))
        assertEquals(listOf("F", "Dm", "Gm", "C7"), chords("F"))
        assertEquals(listOf("G", "Em", "Am", "D7"), chords("G"))
        assertEquals(listOf("A", "F#m", "Bm", "E7"), chords("A"))
        assertEquals(listOf("B", "G#m", "C#m", "F#7"), chords("B"))
    }

    /** La lista de referencia de círculos menores: i – VII – VI – V7. */
    @Test
    fun minorMatchesReferenceList() {
        assertEquals(listOf("Cm", "Bb", "Ab", "G7"), chords("C", minor = true))
        assertEquals(listOf("Dm", "C", "Bb", "A7"), chords("D", minor = true))
        assertEquals(listOf("Em", "D", "C", "B7"), chords("E", minor = true))
        assertEquals(listOf("Fm", "Eb", "Db", "C7"), chords("F", minor = true))
        assertEquals(listOf("Gm", "F", "Eb", "D7"), chords("G", minor = true))
        assertEquals(listOf("Am", "G", "F", "E7"), chords("A", minor = true))
        assertEquals(listOf("Bm", "A", "G", "F#7"), chords("B", minor = true))
    }

    @Test
    fun sharpKeys() {
        assertEquals(listOf("C#", "A#m", "D#m", "G#7"), chords("C#"))
        assertEquals(listOf("A#", "Gm", "Cm", "F7"), chords("A#"))
        assertEquals(listOf("C#m", "B", "A", "G#7"), chords("C#", minor = true))
        assertEquals(listOf("F#m", "E", "D", "C#7"), chords("F#", minor = true))
        assertEquals("Do♯ mayor (Re♭)", spanishKeyName(1))
        assertEquals("La menor", spanishKeyName(9, minor = true))
    }
}
