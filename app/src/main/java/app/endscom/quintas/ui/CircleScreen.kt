package app.endscom.quintas.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.TextUnit
import app.endscom.quintas.music.CIRCLE
import app.endscom.quintas.music.degreeOf
import app.endscom.quintas.music.prettyNote
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

// Medidas de la rueda en una pantalla de 450 (se escalan a la real)
private const val OUTER_FROM = 150f   // anillo de afuera: tonalidades mayores
private const val OUTER_TO = 223f
private const val INNER_FROM = 76f    // anillo de adentro: relativas menores
private const val INNER_TO = 138f     // 12 de espacio negro entre los dos anillos
private const val OUTER_GAP_DEG = 2f  // separación entre gajos
private const val INNER_GAP_DEG = 3f

/** Píxeles de giro del bisel para pasar a la siguiente tonalidad. */
private const val ROTARY_STEP = 64f

@Composable
fun CircleScreen() {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    // true cuando se eligió un gajo de adentro: la tonalidad es la menor de esa posición
    var minorKey by rememberSaveable { mutableStateOf(false) }
    var rotaryAccumulated by remember { mutableFloatStateOf(0f) }
    val focusRequester = remember { FocusRequester() }
    val haptic = LocalHapticFeedback.current
    val textMeasurer = rememberTextMeasurer()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Palette.Background)
            // Girar el dedo por el bisel recorre el círculo
            .onRotaryScrollEvent { event ->
                rotaryAccumulated += event.verticalScrollPixels
                while (rotaryAccumulated >= ROTARY_STEP) {
                    selected = (selected + 1) % 12
                    rotaryAccumulated -= ROTARY_STEP
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                while (rotaryAccumulated <= -ROTARY_STEP) {
                    selected = (selected + 11) % 12
                    rotaryAccumulated += ROTARY_STEP
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                true
            }
            .focusRequester(focusRequester)
            .focusable(),
    ) {
        val s = rememberScale()
        val outerLabel = s.sp(36)
        val outerDegree = s.sp(16)
        val innerLabel = s.sp(24)
        val innerDegree = s.sp(17)
        val key = CIRCLE[selected]

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .semantics {
                    val name = if (minorKey) prettyNote(key.minor.removeSuffix("m")) + " menor"
                    else prettyNote(key.major) + " mayor"
                    contentDescription = "Tonalidad $name. Toca un gajo para cambiarla."
                }
                .pointerInput(Unit) {
                    detectTapGestures { tap ->
                        val unit = minOf(size.width, size.height) / 450f
                        val dx = (tap.x - size.width / 2f) / unit
                        val dy = (tap.y - size.height / 2f) / unit
                        val r = hypot(dx, dy)
                        if (r in INNER_FROM..OUTER_TO) {
                            // Ángulo desde las 12 en punto, en sentido horario
                            val deg = (Math.toDegrees(atan2(dx, -dy).toDouble()) + 360) % 360
                            selected = (deg / 30).roundToInt() % 12
                            minorKey = r < (INNER_TO + OUTER_FROM) / 2
                        }
                    }
                },
        ) {
            val unit = minOf(size.width, size.height) / 450f
            val center = Offset(size.width / 2f, size.height / 2f)

            CIRCLE.forEachIndexed { i, k ->
                val outer = degreeOf(i, selected, inner = false, minorKey = minorKey)
                val isTonic = !minorKey && i == selected
                drawSegment(
                    center, unit, i, OUTER_FROM, OUTER_TO, OUTER_GAP_DEG,
                    when {
                        isTonic -> Palette.Amber
                        outer != null -> Palette.AmberSoft
                        else -> Palette.KeyIdle
                    },
                )
                drawLabel(
                    textMeasurer, center, unit, i, (OUTER_FROM + OUTER_TO) / 2,
                    prettyNote(k.major), outer, outerLabel, outerDegree,
                    when {
                        isTonic -> Palette.AmberDark
                        outer != null -> Palette.AmberSoftText
                        else -> Palette.TextIdle
                    },
                )

                val inner = degreeOf(i, selected, inner = true, minorKey = minorKey)
                val isMinorTonic = minorKey && i == selected
                drawSegment(
                    center, unit, i, INNER_FROM, INNER_TO, INNER_GAP_DEG,
                    when {
                        isMinorTonic -> Palette.Teal
                        inner != null -> Palette.TealSoft
                        else -> Palette.MinorIdle
                    },
                )
                drawLabel(
                    textMeasurer, center, unit, i, (INNER_FROM + INNER_TO) / 2,
                    prettyNote(k.minor), inner, innerLabel, innerDegree,
                    when {
                        isMinorTonic -> Palette.TealDark
                        inner != null -> Palette.Teal
                        else -> Palette.TextMuted
                    },
                )
            }
        }
    }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }
}

/** Un gajo de la rueda: la posición [index] (0 = arriba) entre los radios [from] y [to]. */
internal fun DrawScope.drawSegment(
    center: Offset,
    unit: Float,
    index: Int,
    from: Float,
    to: Float,
    gapDeg: Float,
    color: Color,
) {
    val mid = (from + to) / 2 * unit
    val thickness = (to - from) * unit
    // Compose mide los ángulos desde las 3 en punto; arriba es −90°
    val start = -90f + index * 30f - 15f + gapDeg / 2
    drawArc(
        color = color,
        startAngle = start,
        sweepAngle = 30f - gapDeg,
        useCenter = false,
        topLeft = Offset(center.x - mid, center.y - mid),
        size = Size(mid * 2, mid * 2),
        style = Stroke(width = thickness),
    )
}

/** Nombre del acorde y, debajo, su grado, centrados en el gajo. */
internal fun DrawScope.drawLabel(
    textMeasurer: TextMeasurer,
    center: Offset,
    unit: Float,
    index: Int,
    radius: Float,
    label: String,
    degree: String?,
    labelSize: TextUnit,
    degreeSize: TextUnit,
    color: Color,
) {
    val angle = Math.toRadians(index * 30.0)
    val cx = center.x + radius * unit * sin(angle).toFloat()
    val cy = center.y - radius * unit * cos(angle).toFloat()
    val name = textMeasurer.measure(
        label,
        TextStyle(color = color, fontSize = labelSize, fontWeight = FontWeight.Bold, lineHeight = labelSize * 1.1f),
    )
    val deg = degree?.let {
        textMeasurer.measure(
            it,
            TextStyle(color = color, fontSize = degreeSize, fontWeight = FontWeight.ExtraBold, lineHeight = degreeSize * 1.1f),
        )
    }
    val total = name.size.height + (deg?.size?.height ?: 0)
    var top = cy - total / 2f
    drawText(name, topLeft = Offset(cx - name.size.width / 2f, top))
    top += name.size.height
    if (deg != null) drawText(deg, topLeft = Offset(cx - deg.size.width / 2f, top))
}
