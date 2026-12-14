package app.endscom.quintas.music

/** Una posición del círculo: la tonalidad mayor (anillo externo) y su relativa menor (anillo interno). */
data class KeyPosition(val major: String, val minor: String)

/** Las 12 posiciones en orden de quintas, empezando por C arriba y avanzando en sentido horario. */
val CIRCLE = listOf(
    KeyPosition("C", "Am"),
    KeyPosition("G", "Em"),
    KeyPosition("D", "Bm"),
    KeyPosition("A", "F#m"),
    KeyPosition("E", "C#m"),
    KeyPosition("B", "G#m"),
    KeyPosition("F#", "D#m"),
    KeyPosition("Db", "Bbm"),
    KeyPosition("Ab", "Fm"),
    KeyPosition("Eb", "Cm"),
    KeyPosition("Bb", "Gm"),
    KeyPosition("F", "Dm"),
)

/**
 * Grado del acorde en la posición [index] cuando la tonalidad elegida está en [selected], o null si
 * ese acorde no pertenece a la tonalidad. Los acordes son la propia posición y sus dos vecinas.
 * - Tonalidad mayor ([minorKey] = false): fuera I, IV, V; dentro vi, ii, iii.
 * - Tonalidad menor ([minorKey] = true): dentro i, iv, v; fuera III, VI, VII.
 */
fun degreeOf(index: Int, selected: Int, inner: Boolean, minorKey: Boolean): String? {
    val step = (index - selected + 12) % 12
    return if (minorKey) {
        when (step) {
            0 -> if (inner) "i" else "III"
            11 -> if (inner) "iv" else "VI"
            1 -> if (inner) "v" else "VII"
            else -> null
        }
    } else {
        when (step) {
            0 -> if (inner) "vi" else "I"
            11 -> if (inner) "ii" else "IV"
            1 -> if (inner) "iii" else "V"
            else -> null
        }
    }
}

/** Cambia # y b por los símbolos musicales: "F#m" -> "F♯m", "Bb" -> "B♭". */
fun prettyNote(name: String): String =
    name.replace("#", "♯").replace(Regex("^([A-G])b"), "$1♭")
