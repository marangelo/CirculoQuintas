package app.endscom.quintas.ui

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.wear.compose.material.Text
import app.endscom.quintas.music.CHROMATIC
import app.endscom.quintas.music.CircleChord
import app.endscom.quintas.music.generalCircle
import app.endscom.quintas.music.prettyNote
import app.endscom.quintas.music.spanishKeyName
import kotlinx.coroutines.CancellationException
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

// Anillo de las 12 notas, en una pantalla de 450 (se escala a la real)
private const val RING_FROM = 162f
private const val RING_TO = 223f
private const val RING_GAP_DEG = 2f

/** Píxeles de giro del bisel para pasar a la siguiente nota. */
private const val ROTARY_STEP = 64f

/**
 * Círculos generales: eliges la nota en el anillo (C, C♯, D…) y al centro aparecen los 4 acordes
 * de su círculo. El botón físico de abajo (Atrás) cambia entre mayor (I – vi – ii – V7, verde) y
 * menor (i – VII – VI – V7, celeste); deslizar a la derecha vuelve al menú, como en toda la app.
 */
@Composable
fun GeneralCircleScreen(onExit: () -> Unit) {
    var root by rememberSaveable { mutableIntStateOf(0) }
    var minor by rememberSaveable { mutableStateOf(false) }
    var rotaryAccumulated by remember { mutableFloatStateOf(0f) }
    val focusRequester = remember { FocusRequester() }
    val haptic = LocalHapticFeedback.current
    val textMeasurer = rememberTextMeasurer()
    val chords = generalCircle(root, minor)
    // Notas del anillo que forman parte del círculo elegido, para marcarlas
    val chordRoots = chords.drop(1).map { it.root }.toSet()
    // Verde para mayor, celeste para menor (como en el Círculo de Quintas)
    val accent = if (minor) Palette.Teal else Palette.Green
    val accentDark = if (minor) Palette.TealDark else Palette.GreenDark
    val accentSoft = if (minor) Palette.TealSoft else Palette.GreenDark

    // Wear OS entrega como "atrás" tanto el botón físico como el deslizamiento. Se distinguen por el
    // borde: el deslizamiento empieza en un borde de la pantalla y el botón llega sin borde.
    PredictiveBackHandler { progress ->
        var edge = -1 // sin borde: el botón físico no envía eventos de progreso
        try {
            progress.collect { edge = it.swipeEdge }
            if (edge == BackEventCompat.EDGE_LEFT || edge == BackEventCompat.EDGE_RIGHT) {
                onExit()
            } else {
                minor = !minor
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        } catch (e: CancellationException) {
            // Gesto cancelado: no se hace nada
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Palette.Background)
            // Girar el dedo por el bisel cambia la nota
            .onRotaryScrollEvent { event ->
                rotaryAccumulated += event.verticalScrollPixels
                while (rotaryAccumulated >= ROTARY_STEP) {
                    root = (root + 1) % 12
                    rotaryAccumulated -= ROTARY_STEP
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                while (rotaryAccumulated <= -ROTARY_STEP) {
                    root = (root + 11) % 12
                    rotaryAccumulated += ROTARY_STEP
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                true
            }
            .focusRequester(focusRequester)
            .focusable(),
        contentAlignment = Alignment.Center,
    ) {
        val s = rememberScale()
        val noteSize = s.sp(28)

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { tap ->
                        val unit = minOf(size.width, size.height) / 450f
                        val dx = (tap.x - size.width / 2f) / unit
                        val dy = (tap.y - size.height / 2f) / unit
                        if (hypot(dx, dy) in RING_FROM - 10..RING_TO + 2) {
                            val deg = (Math.toDegrees(atan2(dx, -dy).toDouble()) + 360) % 360
                            root = (deg / 30).roundToInt() % 12
                        }
                    }
                },
        ) {
            val unit = minOf(size.width, size.height) / 450f
            val center = Offset(size.width / 2f, size.height / 2f)
            CHROMATIC.forEachIndexed { i, note ->
                val selected = i == root
                val inCircle = i in chordRoots
                drawSegment(
                    center, unit, i, RING_FROM, RING_TO, RING_GAP_DEG,
                    when {
                        selected -> accent
                        inCircle -> accentSoft
                        else -> Palette.KeyIdle
                    },
                )
                drawLabel(
                    textMeasurer, center, unit, i, (RING_FROM + RING_TO) / 2,
                    prettyNote(note), null, noteSize, noteSize,
                    when {
                        selected -> accentDark
                        inCircle -> accent
                        else -> Palette.TextIdle
                    },
                )
            }
        }

        // Al centro los 4 acordes, grandes, en el orden de la fórmula
        Column(
            modifier = Modifier.semantics {
                contentDescription = "Círculo de ${spanishKeyName(root, minor)}: " +
                    chords.joinToString(", ") { prettyNote(it.chord) }
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(s.dp(10))) {
                ChordBox(s, chords[0], tonic = true, accent, accentDark)
                ChordBox(s, chords[1], tonic = false, accent, accentDark)
            }
            Row(
                modifier = Modifier.padding(top = s.dp(10)),
                horizontalArrangement = Arrangement.spacedBy(s.dp(10)),
            ) {
                ChordBox(s, chords[2], tonic = false, accent, accentDark)
                ChordBox(s, chords[3], tonic = false, accent, accentDark)
            }
        }
    }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }
}

@Composable
private fun ChordBox(s: Scale, chord: CircleChord, tonic: Boolean, accent: Color, accentDark: Color) {
    Box(
        modifier = Modifier
            .size(width = s.dp(128), height = s.dp(88))
            .clip(RoundedCornerShape(s.dp(24)))
            .background(if (tonic) accent else Palette.Surface),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                prettyNote(chord.chord),
                color = if (tonic) accentDark else Palette.Text,
                fontSize = s.sp(40),
                lineHeight = s.sp(42),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Text(
                chord.degree,
                color = if (tonic) accentDark else accent,
                fontSize = s.sp(25),
                lineHeight = s.sp(27),
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}
