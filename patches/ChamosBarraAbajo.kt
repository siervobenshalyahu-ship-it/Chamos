package io.element.android.features.home.impl

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.padding as paddingAro
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SweepGradientShader
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Barra de abajo plegable: desliza el dedo hacia la derecha y se esconde dejando un solo icono;
 * desliza hacia la izquierda (o toca el icono) y se abre de nuevo.
 */
@Composable
internal fun ChamosBarraAbajo(modifier: Modifier = Modifier, contenido: @Composable () -> Unit) {
    var abierta by rememberSaveable { mutableStateOf(true) }
    Box(
        modifier = modifier
            .animateContentSize()
            .pointerInput(Unit) {
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onHorizontalDrag = { _, arrastre -> total += arrastre },
                    onDragEnd = {
                        if (total < -24f) abierta = true else if (total > 24f) abierta = false
                    },
                    onDragCancel = { total = 0f },
                )
            },
    ) {
        if (abierta) {
            val giro by rememberInfiniteTransition(label = "aro").animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart),
                label = "aroGiro",
            )
            Box(
                modifier = Modifier
                    .paddingAro(horizontal = 4.dp, vertical = 3.dp)
                    .drawWithContent {
                        drawContent()
                        val colores = listOf(
                            Color(0xFFFF2D55), Color(0xFFFF9500), Color(0xFFFFE600), Color(0xFF34C759),
                            Color(0xFF00E5FF), Color(0xFF2F8BFF), Color(0xFFB026FF), Color(0xFFFF2D55),
                        )
                        val pincel = object : ShaderBrush() {
                            override fun createShader(size: Size): android.graphics.Shader {
                                val sh = SweepGradientShader(androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f), colores)
                                val m = android.graphics.Matrix()
                                m.postRotate(giro, size.width / 2f, size.height / 2f)
                                sh.setLocalMatrix(m)
                                return sh
                            }
                        }
                        val radio = CornerRadius(size.height / 2f)
                        // resplandor suave y luego el aro nítido
                        drawRoundRect(pincel, cornerRadius = radio, style = Stroke(width = 9.dp.toPx()), alpha = 0.28f)
                        drawRoundRect(pincel, cornerRadius = radio, style = Stroke(width = 2.5.dp.toPx()))
                    },
            ) { contenido() }
        } else {
            val forma = RoundedCornerShape(50)
            androidx.compose.material3.Text(
                text = "☰",
                color = Color.White,
                fontSize = 20.sp,
                modifier = Modifier
                    .clip(forma)
                    .background(Color(0xE61B2250))
                    .border(1.5.dp, Color(0xFF2F8BFF), forma)
                    .clickable { abierta = true }
                    .padding(horizontal = 18.dp, vertical = 12.dp),
            )
        }
    }
}
