package app.endscom.quintas.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.Text
import app.endscom.quintas.tuner.TunerEngine
import app.endscom.quintas.tuner.TunerReading
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Margen en cents para considerar la cuerda afinada. */
private const val IN_TUNE_CENTS = 5f

// Arco por el borde del reloj, en una pantalla de 450: de −50 cents (izquierda) a +50 (derecha)
private const val RIM_RADIUS = 204f
private const val ARC_HALF_DEG = 120f              // el arco cubre 240°, deja libre la parte de abajo
private const val DEG_PER_CENT = ARC_HALF_DEG / 50f
private const val HZ_RADIUS = 182f               // frecuencia en el hueco de abajo

@Composable
fun TunerScreen() {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) {
        if (!granted) launcher.launch(Manifest.permission.RECORD_AUDIO)
    }

    if (!granted) {
        MessageScreen("El afinador necesita el micrófono para escuchar la guitarra.", "Permitir") {
            launcher.launch(Manifest.permission.RECORD_AUDIO)
        }
        return
    }

    val engine = remember { TunerEngine() }
    DisposableEffect(engine) { onDispose { engine.release() } }
    // El micrófono solo escucha mientras el afinador está a la vista
    LifecycleStartEffect(engine) {
        engine.start()
        onStopOrDispose { engine.stop() }
    }
    // Mientras afinas la pantalla no se apaga
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    val reading by engine.reading.collectAsStateWithLifecycle()
    val micAvailable by engine.micAvailable.collectAsStateWithLifecycle()
    if (!micAvailable) {
        MessageScreen("No se pudo abrir el micrófono del reloj.", null) {}
        return
    }
    TunerContent(reading)
}

@Composable
private fun TunerContent(reading: TunerReading?) {
    val inTune = reading != null && abs(reading.cents) <= IN_TUNE_CENTS
    val statusColor by animateColorAsState(
        when {
            reading == null -> Palette.Tick
            inTune -> Palette.Green
            else -> Palette.Amber
        },
        label = "statusColor",
    )
    val markerDeg by animateFloatAsState(
        (reading?.cents ?: 0f).coerceIn(-50f, 50f) * DEG_PER_CENT,
        animationSpec = tween(120),
        label = "marker",
    )
    val string = reading
    val rounded = reading?.cents?.roundToInt() ?: 0
    val statusText = when {
        reading == null -> "Escuchando…"
        inTune -> "Afinado"
        rounded < 0 -> "−${-rounded}  tensa"
        else -> "+$rounded  afloja"
    }
    val textMeasurer = rememberTextMeasurer()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Palette.Background)
            .semantics {
                contentDescription = if (string == null) statusText else "${string.note}${string.octave}, $statusText"
            },
        contentAlignment = Alignment.Center,
    ) {
        val s = rememberScale()
        val hzStyle = TextStyle(color = Palette.TextMuted, fontSize = s.sp(20), fontWeight = FontWeight.SemiBold)

        Canvas(Modifier.fillMaxSize()) {
            val unit = minOf(size.width, size.height) / 450f
            val center = Offset(size.width / 2f, size.height / 2f)
            val r = RIM_RADIUS * unit
            val arcTopLeft = Offset(center.x - r, center.y - r)
            val arcSize = Size(2 * r, 2 * r)
            val width = 12f * unit
            // Compose mide los ángulos desde las 3 en punto; arriba es −90°
            fun compose(deg: Float) = -90f + deg

            // Pista completa y zona afinada arriba
            drawArc(Palette.Track, compose(-ARC_HALF_DEG), 2 * ARC_HALF_DEG, false, arcTopLeft, arcSize,
                style = Stroke(width, cap = StrokeCap.Round))
            val zone = IN_TUNE_CENTS * DEG_PER_CENT
            drawArc(Palette.Green.copy(alpha = 0.35f), compose(-zone), 2 * zone, false, arcTopLeft, arcSize,
                style = Stroke(width))

            // Marcas cada 10 cents, más larga en el centro
            for (c in -50..50 step 10) {
                val a = Math.toRadians((c * DEG_PER_CENT).toDouble())
                val inner = (if (c == 0) 178f else 186f) * unit
                val outer = 194f * unit
                drawLine(
                    if (c == 0) Palette.Green else Palette.Tick,
                    Offset(center.x + inner * sin(a).toFloat(), center.y - inner * cos(a).toFloat()),
                    Offset(center.x + outer * sin(a).toFloat(), center.y - outer * cos(a).toFloat()),
                    strokeWidth = (if (c == 0) 4f else 2.5f) * unit,
                    cap = StrokeCap.Round,
                )
            }

            if (reading != null) {
                // Barra desde el centro del arco hasta la desafinación, y un punto grande al final
                drawArc(statusColor, compose(minOf(0f, markerDeg)), abs(markerDeg), false, arcTopLeft, arcSize,
                    style = Stroke(width, cap = StrokeCap.Round))
                val a = Math.toRadians(markerDeg.toDouble())
                val dot = Offset(center.x + r * sin(a).toFloat(), center.y - r * cos(a).toFloat())
                drawCircle(Palette.Background, radius = 19f * unit, center = dot)
                drawCircle(statusColor, radius = 15f * unit, center = dot)
            }

            // La frecuencia que se escucha, en el hueco de abajo del arco
            if (reading != null) {
                val hz = textMeasurer.measure("%.1f Hz".format(reading.frequency), hzStyle)
                drawText(
                    hz,
                    topLeft = Offset(center.x - hz.size.width / 2f, center.y + HZ_RADIUS * unit - hz.size.height / 2f),
                )
            }
        }

        // La nota que está sonando, grande al centro
        Column(
            modifier = Modifier.offset(y = s.dp(-12)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    string?.note ?: "–",
                    color = statusColor,
                    fontSize = s.sp(150),
                    lineHeight = s.sp(156),
                    fontWeight = FontWeight.Bold,
                )
                if (string != null) {
                    Text(
                        string.octave.toString(),
                        color = Palette.TextMuted,
                        fontSize = s.sp(36),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = s.dp(28)),
                    )
                }
            }
            Text(
                statusText,
                color = if (reading == null) Palette.TextMuted else statusColor,
                fontSize = s.sp(24),
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun MessageScreen(text: String, action: String?, onClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(Palette.Background).padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, textAlign = TextAlign.Center, color = Palette.Text)
        if (action != null) {
            Chip(
                onClick = onClick,
                label = { Text(action, color = Palette.AmberDark) },
                colors = ChipDefaults.primaryChipColors(backgroundColor = Palette.Amber),
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}
