package app.endscom.quintas.music

/**
 * "Círculos" de la guitarra popular.
 * - Mayor: I – vi – ii – V7. Ejemplo en Do: C – Am – Dm – G7.
 * - Menor: i – VII – VI – V7. Ejemplo en La menor: Am – G – F – E7.
 */
const val MAJOR_CIRCLE_FORMULA = "I – vi – ii – V7"
const val MINOR_CIRCLE_FORMULA = "i – VII – VI – V7"

/** Las 12 notas en orden cromático, con sostenidos. */
val CHROMATIC = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

/** Las mismas notas con bemoles, para las tonalidades que se escriben con bemol. */
private val CHROMATIC_FLAT = listOf("C", "Db", "D", "Eb", "E", "F", "Gb", "G", "Ab", "A", "Bb", "B")

/** Tonalidades menores que llevan bemoles en la armadura: Dm, Gm, Cm, Fm. */
private val FLAT_MINOR_KEYS = setOf(2, 7, 0, 5)

private val SPANISH = listOf("Do", "Do♯", "Re", "Re♯", "Mi", "Fa", "Fa♯", "Sol", "Sol♯", "La", "La♯", "Si")

/** Nombre equivalente con bemol de las notas con sostenido (Do♯ = Re♭), o null para las naturales. */
private val FLAT_EQUIVALENT = mapOf(1 to "Re♭", 3 to "Mi♭", 6 to "Sol♭", 8 to "La♭", 10 to "Si♭")

/** Un acorde del círculo: su grado, su nombre y la nota de su raíz (índice en [CHROMATIC]). */
data class CircleChord(val degree: String, val chord: String, val root: Int)

/** Los 4 acordes del círculo de la nota [root] (índice en [CHROMATIC]), mayor o [minor]. */
fun generalCircle(root: Int, minor: Boolean = false): List<CircleChord> {
    val names = if (minor && root in FLAT_MINOR_KEYS) CHROMATIC_FLAT else CHROMATIC
    fun chord(degree: String, semitones: Int, suffix: String): CircleChord {
        val r = (root + semitones) % 12
        return CircleChord(degree, names[r] + suffix, r)
    }
    return if (minor) {
        listOf(
            chord("i", 0, "m"),     // tónica menor
            chord("VII", 10, ""),   // un tono abajo
            chord("VI", 8, ""),
            chord("V7", 7, "7"),    // dominante mayor: vuelve a la tónica
        )
    } else {
        listOf(
            chord("I", 0, ""),      // tónica
            chord("vi", 9, "m"),    // relativa menor
            chord("ii", 2, "m"),
            chord("V7", 7, "7"),    // dominante: vuelve a la tónica
        )
    }
}

/** "Do mayor", "Do♯ menor (Re♭)". */
fun spanishKeyName(root: Int, minor: Boolean = false): String {
    val flat = FLAT_EQUIVALENT[root]
    return SPANISH[root] + (if (minor) " menor" else " mayor") + (flat?.let { " ($it)" } ?: "")
}
