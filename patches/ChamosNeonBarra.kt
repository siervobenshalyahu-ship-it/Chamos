package io.element.android.features.home.impl

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SweepGradientShader
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import io.element.android.compound.theme.ChamosEstilo

private val ARCOIRIS = listOf(
    Color(0xFFFF2D55), Color(0xFFFF9500), Color(0xFFFFE600), Color(0xFF34C759),
    Color(0xFF00E5FF), Color(0xFF2F8BFF), Color(0xFFB026FF), Color(0xFFFF2D55),
)

/**
 * Neón de las barras plegables. Usa el mismo ajuste de Estilos que el aro de los estados:
 * 0 multicolor, 1 un solo color elegido, 2 igual al marco de la app, 3 todo combinado (marco + multicolor).
 */
internal fun Modifier.neonBarra(): Modifier = composed {
    val modo = ChamosEstilo.aroModo
    val neon = ChamosEstilo.neonColores
    val marcoIdx = ChamosEstilo.marcoColor
    val elegido = neon[ChamosEstilo.aroColor.coerceIn(0, neon.lastIndex)]
    val colores: List<Color> = when (modo) {
        1 -> listOf(elegido, elegido)
        2 -> if (marcoIdx >= neon.size) ARCOIRIS else neon[marcoIdx].let { listOf(it, it) }
        3 -> {
            val m = if (marcoIdx >= neon.size) ARCOIRIS[0] else neon[marcoIdx]
            ARCOIRIS.dropLast(1).flatMap { listOf(it, m) } + ARCOIRIS[0]
        }
        else -> ARCOIRIS
    }
    val giro by rememberInfiniteTransition(label = "neonBarra").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart),
        label = "neonBarraGiro",
    )
    this
        .padding(horizontal = 4.dp, vertical = 3.dp)
        .drawWithContent {
            drawContent()
            val pincel = object : ShaderBrush() {
                override fun createShader(size: Size): android.graphics.Shader {
                    val sh = SweepGradientShader(Offset(size.width / 2f, size.height / 2f), colores)
                    val m = android.graphics.Matrix()
                    m.postRotate(giro, size.width / 2f, size.height / 2f)
                    sh.setLocalMatrix(m)
                    return sh
                }
            }
            val radio = CornerRadius(size.height / 2f)
            // resplandor en capas y luego el aro nítido, como un tubo de neón
            listOf(10.dp.toPx() to 0.14f, 6.dp.toPx() to 0.24f).forEach { (ancho, a) ->
                drawRoundRect(pincel, cornerRadius = radio, style = Stroke(width = ancho), alpha = a)
            }
            drawRoundRect(pincel, cornerRadius = radio, style = Stroke(width = 2.5.dp.toPx()))
        }
}
