package app.endscom.quintas.ui

import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType

/** Colores del mockup. */
object Palette {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF1E1E22)
    val KeyIdle = Color(0xFF1C1C20)
    val MinorIdle = Color(0xFF141416)
    val Text = Color(0xFFF5F5F7)
    val TextIdle = Color(0xFFE8E8EA)
    val TextMuted = Color(0xFFA8A8B0)
    val Amber = Color(0xFFFFB340)
    val AmberDark = Color(0xFF1A1200)
    val AmberSoft = Color(0xFF4A3A14)
    val AmberSoftText = Color(0xFFFFD58A)
    val Teal = Color(0xFF7FE3F0)
    val TealDark = Color(0xFF06252B)
    val TealSoft = Color(0xFF103A44)
    val Green = Color(0xFF4ADE80)
    val GreenDark = Color(0xFF0B2A17)
    val Track = Color(0xFF2A2A30)
    val Tick = Color(0xFF6B6B73)
    val Mic = Color(0xFFFF6B6B)
}

/**
 * Las pantallas se diseñaron para 450 px (Galaxy Watch 5 de 44 mm). Scale convierte esas medidas
 * a la pantalla real, así se ven igual en el modelo de 40 mm.
 */
class Scale(private val unit: Dp, private val fontScale: Float) {
    fun dp(value: Number): Dp = unit * value.toFloat()
    fun sp(value: Number): TextUnit = TextUnit(unit.value * value.toFloat() / fontScale, TextUnitType.Sp)
}

@Composable
fun BoxWithConstraintsScope.rememberScale(): Scale {
    val d = LocalDensity.current
    val side = if (maxWidth < maxHeight) maxWidth else maxHeight
    return Scale(side / 450f, d.fontScale)
}
