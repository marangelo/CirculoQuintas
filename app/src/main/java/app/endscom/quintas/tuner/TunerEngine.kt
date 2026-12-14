package app.endscom.quintas.tuner

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.SystemClock
import android.util.Log
import app.endscom.quintas.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sqrt

/**
 * Afinador cromático: escucha el micrófono en segundo plano y publica en [reading] la nota que
 * suena, sea cual sea la afinación de la guitarra. [reading] vale null cuando no suena nada.
 */
class TunerEngine {
    private val _reading = MutableStateFlow<TunerReading?>(null)
    val reading: StateFlow<TunerReading?> = _reading.asStateFlow()

    /** false si el reloj no pudo abrir el micrófono. */
    private val _micAvailable = MutableStateFlow(true)
    val micAvailable: StateFlow<Boolean> = _micAvailable.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null

    fun start() {
        if (job?.isActive == true) return
        job = scope.launch { listen() }
    }

    fun stop() {
        job?.cancel()
        job = null
        _reading.value = null
    }

    fun release() {
        scope.cancel()
    }

    @SuppressLint("MissingPermission") // La pantalla del afinador pide el permiso antes de llamar a start()
    private fun CoroutineScope.listen() {
        val record = openMicrophone()
        if (record == null) {
            _micAvailable.value = false
            return
        }
        _micAvailable.value = true
        val sampleRate = record.sampleRate
        val frameSize = if (sampleRate <= 16_000) 2048 else 4096
        val hop = frameSize / 2
        // Desde ~50 Hz: cubre La 1 (55 Hz) aunque esté grave, para Drop C o guitarras barítono
        val detector = PitchDetector(sampleRate, frameSize, minFrequency = 50.0)
        val frame = FloatArray(frameSize)
        val chunk = ShortArray(hop)
        val recent = ArrayDeque<Float>()
        var lastHeard = 0L
        var lastLog = 0L

        // Filtro paso bajo (~1,5 kHz): quita el siseo del micrófono, que confunde al detector
        val lowPass = (1 - exp(-2 * PI * LOW_PASS_HZ / sampleRate)).toFloat()
        var smoothed = 0f
        // Quita el nivel constante (DC) que algunos micrófonos agregan
        var dc = 0f
        // Ruido de fondo del lugar: el umbral de silencio se adapta a él
        var noiseFloor = MIN_RMS

        try {
            record.startRecording()
            while (isActive) {
                val read = record.read(chunk, 0, hop)
                if (read <= 0) continue
                // Desliza el bloque y agrega las muestras nuevas al final
                System.arraycopy(frame, read, frame, 0, frameSize - read)
                var energy = 0f
                for (i in 0 until read) {
                    val raw = chunk[i] / 32768f
                    dc += (raw - dc) * 0.001f
                    smoothed += (raw - dc - smoothed) * lowPass
                    frame[frameSize - read + i] = smoothed
                    energy += smoothed * smoothed
                }
                val rms = sqrt(energy / read)
                val now = SystemClock.elapsedRealtime()

                // El ruido de fondo baja de inmediato y sube despacio, así una nota no lo arrastra
                noiseFloor = if (rms < noiseFloor) rms else noiseFloor + (rms - noiseFloor) * 0.005f
                val gate = maxOf(MIN_RMS, noiseFloor * 2.5f)
                val pitch = if (rms > gate) detector.detect(frame) else null

                if (BuildConfig.DEBUG && now - lastLog > 500) {
                    lastLog = now
                    Log.d(
                        TAG,
                        "rms=%.4f umbral=%.4f claridad=%.2f nota=%s".format(
                            rms, gate, detector.lastClarity, pitch?.let { "%.1f Hz".format(it) } ?: "-",
                        ),
                    )
                }
                if (pitch != null) {
                    // Si cambió de cuerda (más de un semitono), se empieza de cero para responder rápido
                    val last = recent.lastOrNull()
                    if (last != null && abs(1200 * ln(pitch / last) / ln(2f)) > 100) recent.clear()
                    // Mediana de las últimas lecturas: la aguja no salta con un error suelto
                    recent.addLast(pitch)
                    if (recent.size > SMOOTHING) recent.removeFirst()
                    val smooth = recent.sorted()[recent.size / 2]
                    _reading.value = noteFor(smooth)
                    lastHeard = now
                } else if (now - lastHeard > HOLD_MS) {
                    recent.clear()
                    _reading.value = null
                }
            }
        } finally {
            runCatching { record.stop() }
            record.release()
        }
    }

    @SuppressLint("MissingPermission")
    private fun openMicrophone(): AudioRecord? {
        for (rate in intArrayOf(16_000, 22_050, 44_100)) {
            val minBuffer = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            if (minBuffer <= 0) continue
            val record = try {
                // VOICE_RECOGNITION llega sin filtros de ruido ni control de volumen, mejor para medir notas
                AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    rate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    maxOf(minBuffer, 8192),
                )
            } catch (e: Exception) {
                null
            }
            if (record?.state == AudioRecord.STATE_INITIALIZED) return record
            record?.release()
        }
        return null
    }

    private companion object {
        const val TAG = "Afinador"
        /** Umbral de silencio mínimo; se sube solo si el lugar tiene ruido. */
        const val MIN_RMS = 0.002f
        const val LOW_PASS_HZ = 1500.0
        const val SMOOTHING = 5
        const val HOLD_MS = 1500L
    }
}
