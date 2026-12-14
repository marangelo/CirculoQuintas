package app.endscom.quintas.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.wear.compose.material.Text
import app.endscom.quintas.BuildConfig
import kotlinx.coroutines.launch

@Composable
fun MenuScreen(onOpenCircle: () -> Unit, onOpenGeneral: () -> Unit, onOpenTuner: () -> Unit) {
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(Palette.Background),
        contentAlignment = Alignment.Center,
    ) {
        val s = rememberScale()
        // Con tres opciones no caben todas en la pantalla redonda: el menú se desliza con el dedo o el bisel
        Column(
            modifier = Modifier
                .fillMaxSize()
                .onRotaryScrollEvent { event ->
                    // El bisel táctil entrega pocos píxeles por giro: se multiplican para que el menú avance rápido
                    scope.launch { scroll.scrollBy(event.verticalScrollPixels * ROTARY_SPEED) }
                    true
                }
                .focusRequester(focusRequester)
                .focusable()
                .verticalScroll(scroll)
                .padding(vertical = s.dp(70)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(s.dp(14)),
        ) {
            Text(
                "MÚSICA",
                color = Palette.Amber,
                fontSize = s.sp(20),
                fontWeight = FontWeight.SemiBold,
                letterSpacing = s.sp(1.6),
                modifier = Modifier.padding(bottom = s.dp(4)),
            )
            MenuPill(
                s = s,
                title = "Círculo Quintas",
                subtitle = "Tonalidades y acordes",
                iconBackground = Palette.Amber,
                onClick = onOpenCircle,
            ) { drawCircleIcon(Palette.AmberDark) }
            MenuPill(
                s = s,
                title = "Círculos Generales",
                subtitle = "Mayores y menores",
                iconBackground = Palette.Green,
                onClick = onOpenGeneral,
            ) { drawLoopIcon(Palette.GreenDark) }
            MenuPill(
                s = s,
                title = "Afinador",
                subtitle = "Guitarra acústica",
                iconBackground = Palette.Teal,
                onClick = onOpenTuner,
            ) { drawForkIcon(Palette.TealDark) }
            Text(
                "v${BuildConfig.VERSION_NAME}",
                color = Palette.TextMuted,
                fontSize = s.sp(15),
                modifier = Modifier.padding(top = s.dp(6)),
            )
        }
    }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
}

@Composable
private fun MenuPill(
    s: Scale,
    title: String,
    subtitle: String,
    iconBackground: Color,
    onClick: () -> Unit,
    icon: DrawScope.() -> Unit,
) {
    Row(
        modifier = Modifier
            .width(s.dp(380))
            .heightIn(min = s.dp(100))
            .clip(RoundedCornerShape(s.dp(50)))
            .background(Palette.Surface)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = s.dp(18), end = s.dp(24), top = s.dp(10), bottom = s.dp(10)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(s.dp(64)).clip(CircleShape).background(iconBackground),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(s.dp(38)), onDraw = icon)
        }
        Spacer(Modifier.width(s.dp(16)))
        Column {
            Text(title, color = Palette.Text, fontSize = s.sp(34), lineHeight = s.sp(38), fontWeight = FontWeight.SemiBold, maxLines = 2)
            Text(subtitle, color = Palette.TextMuted, fontSize = s.sp(19), lineHeight = s.sp(23), maxLines = 1)
        }
    }
}

/** Flecha en círculo: una progresión que vuelve al inicio. Coordenadas en una caja de 28. */
private fun DrawScope.drawLoopIcon(color: Color) {
    val k = size.width / 28f
    drawArc(
        color, startAngle = -60f, sweepAngle = 300f, useCenter = false,
        topLeft = Offset(5f * k, 5f * k), size = androidx.compose.ui.geometry.Size(18f * k, 18f * k),
        style = Stroke(width = 2.4f * k, cap = StrokeCap.Round),
    )
    // Punta de flecha al final del arco (arriba a la derecha)
    val tip = Path().apply {
        moveTo(18.5f * k, 3.5f * k)
        lineTo(19.5f * k, 9.5f * k)
        lineTo(13.5f * k, 8.5f * k)
        close()
    }
    drawPath(tip, color)
}

/** Dos anillos con tres puntos arriba, como el círculo de quintas. Coordenadas en una caja de 28. */
private fun DrawScope.drawCircleIcon(color: Color) {
    val k = size.width / 28f
    val stroke = Stroke(width = 2f * k)
    drawCircle(color, radius = 10f * k, center = Offset(14f * k, 14f * k), style = stroke)
    drawCircle(color, radius = 5f * k, center = Offset(14f * k, 14f * k), style = stroke)
    drawCircle(color, radius = 2.2f * k, center = Offset(14f * k, 4f * k))
    drawCircle(color, radius = 1.6f * k, center = Offset(23f * k, 9f * k))
    drawCircle(color, radius = 1.6f * k, center = Offset(5f * k, 9f * k))
}

/** Diapasón. Coordenadas en una caja de 28. */
private fun DrawScope.drawForkIcon(color: Color) {
    val k = size.width / 28f
    val path = Path().apply {
        moveTo(9f * k, 3f * k)
        lineTo(9f * k, 12f * k)
        cubicTo(9f * k, 18.7f * k, 19f * k, 18.7f * k, 19f * k, 12f * k)
        lineTo(19f * k, 3f * k)
        moveTo(14f * k, 17f * k)
        lineTo(14f * k, 25f * k)
    }
    drawPath(path, color, style = Stroke(width = 2.2f * k, cap = StrokeCap.Round))
}

/** Cuánto avanza el menú por cada píxel de giro del bisel. */
private const val ROTARY_SPEED = 3f
