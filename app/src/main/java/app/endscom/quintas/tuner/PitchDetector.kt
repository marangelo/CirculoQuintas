package app.endscom.quintas.tuner

/**
 * Detecta la frecuencia fundamental de un bloque de audio con el algoritmo YIN
 * (de Cheveigné y Kawahara, 2002). Funciona bien con cuerdas de guitarra porque no se confunde
 * con los armónicos, que en la 6ª cuerda suenan más fuerte que la nota fundamental.
 */
class PitchDetector(
    private val sampleRate: Int,
    private val frameSize: Int,
    minFrequency: Double = 60.0,
    maxFrequency: Double = 1000.0,
) {
    // +2 de margen: la interpolación necesita un punto a cada lado del periodo de la nota más grave
    private val maxTau = (sampleRate / minFrequency).toInt() + 2
    private val minTau = (sampleRate / maxFrequency).toInt().coerceAtLeast(2)
    private val window = frameSize - maxTau
    private val diff = FloatArray(maxTau + 2)

    init {
        require(window > maxTau) { "El bloque de audio es muy corto para la frecuencia mínima" }
    }

    /** Frecuencia en Hz del bloque [frame] (largo [frameSize]), o null si no se reconoce una nota. */
    fun detect(frame: FloatArray): Float? {
        // 1. Función diferencia: cuánto se parece la señal a sí misma desplazada tau muestras
        for (tau in 1..maxTau) {
            var sum = 0f
            for (j in 0 until window) {
                val d = frame[j] - frame[j + tau]
                sum += d * d
            }
            diff[tau] = sum
        }
        // 2. Diferencia normalizada acumulada
        diff[0] = 1f
        var running = 0f
        for (tau in 1..maxTau) {
            running += diff[tau]
            diff[tau] = if (running == 0f) 1f else diff[tau] * tau / running
        }
        // 3. Primer mínimo bajo el umbral = periodo de la nota
        var tau = minTau
        var found = -1
        var best = minTau
        while (tau <= maxTau) {
            if (diff[tau] < diff[best]) best = tau
            if (diff[tau] < THRESHOLD) {
                while (tau + 1 <= maxTau && diff[tau + 1] < diff[tau]) tau++
                found = tau
                break
            }
            tau++
        }
        // Señal menos limpia (cuerda floja, ruido, reloj lejos): se acepta el mejor mínimo si es razonable
        if (found < 0 && diff[best] < FALLBACK_THRESHOLD) {
            // El mejor mínimo puede ser 2 o 3 veces el periodo real (una octava o más abajo): se toma
            // el primer mínimo que sea casi igual de bueno, que corresponde a la nota real
            found = best
            for (t in minTau + 1 until best) {
                if (diff[t] < diff[best] + OCTAVE_MARGIN && diff[t] <= diff[t - 1] && diff[t] <= diff[t + 1]) {
                    found = t
                    break
                }
            }
        }
        lastClarity = if (found < 0) 1f - diff[best] else 1f - diff[found]
        if (found < 0) return null
        // 4. Interpolación parabólica para afinar el periodo entre muestras
        val period = if (found in 2 until maxTau) {
            val s0 = diff[found - 1]
            val s1 = diff[found]
            val s2 = diff[found + 1]
            val denom = s0 + s2 - 2 * s1
            if (denom != 0f) found + (s0 - s2) / (2 * denom) else found.toFloat()
        } else {
            found.toFloat()
        }
        return sampleRate / period
    }

    /** Qué tan clara fue la última señal analizada: 1 = nota pura, 0 = ruido. Para diagnóstico. */
    var lastClarity = 0f
        private set

    private companion object {
        const val THRESHOLD = 0.15f
        const val FALLBACK_THRESHOLD = 0.35f
        const val OCTAVE_MARGIN = 0.1f
    }
}
