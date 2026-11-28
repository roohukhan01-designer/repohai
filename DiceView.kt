package com.roohu.ludonight

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sin
import kotlin.random.Random

private val PIPS = mapOf(
    1 to listOf(1 to 1),
    2 to listOf(0 to 0, 2 to 2),
    3 to listOf(0 to 0, 1 to 1, 2 to 2),
    4 to listOf(0 to 0, 2 to 0, 0 to 2, 2 to 2),
    5 to listOf(0 to 0, 2 to 0, 1 to 1, 0 to 2, 2 to 2),
    6 to listOf(0 to 0, 2 to 0, 0 to 1, 2 to 1, 0 to 2, 2 to 2)
)

/**
 * Layered 3D-style dice. The result [value] always comes from the engine; this view only animates.
 * While [rolling]: spins with rapidly changing faces (decelerating), then lands with a bounce.
 */
@Composable
fun DiceView(
    value: Int, rolling: Boolean, enabled: Boolean, tint: Color, size: Dp, rollMs: Int, skin: Int = 0,
    modifier: Modifier = Modifier, onClick: () -> Unit
) {
    var face by remember { mutableIntStateOf(value) }
    val rot = remember { Animatable(0f) }
    val scale = remember { Animatable(1f) }
    val glow by rememberInfiniteTransition(label = "dg").animateFloat(
        0f, 1f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "g"
    )
    val density = LocalDensity.current.density

    LaunchedEffect(rolling, value) {
        if (rolling) {
            launch { rot.snapTo(0f); rot.animateTo(720f, tween(rollMs, easing = FastOutSlowInEasing)) }
            var d = 40L
            while (isActive) {
                face = Random.nextInt(1, 7)
                delay(d)
                d = minOf(d + 14L, 150L)
            }
        } else {
            face = value
            rot.snapTo(0f)
            scale.snapTo(0.82f)
            scale.animateTo(1f, spring(dampingRatio = 0.3f, stiffness = 380f))
        }
    }

    Canvas(
        modifier
            .size(size)
            .graphicsLayer {
                val rad = rot.value * (Math.PI / 180.0)
                rotationZ = rot.value * 0.5f
                rotationX = (sin(rad) * 20.0).toFloat()
                rotationY = (sin(rad * 0.5) * 20.0).toFloat()
                scaleX = scale.value; scaleY = scale.value
                cameraDistance = 14f * density
            }
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        val s = this.size.minDimension
        val die = s * 0.82f
        val tl = Offset((s - die) / 2f, (s - die) / 2f)
        val cr = CornerRadius(die * 0.2f)
        val body1 = when (skin) { 1 -> Color(0xFF3A4272); 2 -> Color(0xFFFFE08A); else -> Color(0xFFFFFFFF) }
        val body2 = when (skin) { 1 -> Color(0xFF12172F); 2 -> Color(0xFFD99A1E); else -> Color(0xFFD7DCEC) }
        val pipColor = when (skin) { 1 -> Color(0xFFF4F6FF); 2 -> Color(0xFF5A3A00); else -> tint }
        if (enabled && !rolling) {
            drawRoundRect(tint.copy(alpha = 0.25f + 0.5f * glow), tl - Offset(s * 0.04f, s * 0.04f),
                Size(die + s * 0.08f, die + s * 0.08f), CornerRadius(die * 0.24f), style = Stroke(s * 0.045f))
        }
        drawRoundRect(Color(0x55000000), tl + Offset(0f, die * 0.06f), Size(die, die), cr)
        drawRoundRect(Brush.linearGradient(listOf(body1, body2), tl, tl + Offset(die, die)), tl, Size(die, die), cr)
        drawRoundRect(Color(0x55FFFFFF), tl + Offset(die * 0.04f, die * 0.04f), Size(die * 0.92f, die * 0.5f), CornerRadius(die * 0.16f))
        drawRoundRect(Color(0x33000000), tl, Size(die, die), cr, style = Stroke(s * 0.02f))
        val pr = die * 0.085f
        for ((cx, cy) in PIPS.getValue(face.coerceIn(1, 6))) {
            val c = Offset(tl.x + die * (0.25f + 0.25f * cx), tl.y + die * (0.25f + 0.25f * cy))
            drawCircle(Color(0x33000000), pr * 1.1f, c + Offset(0f, pr * 0.18f))
            drawCircle(Brush.radialGradient(listOf(pipColor, pipColor.copy(alpha = 0.8f).compositeOverBlack()), c - Offset(pr * 0.3f, pr * 0.3f), pr * 1.3f), pr, c)
        }
    }
}

private fun Color.compositeOverBlack(): Color = androidx.compose.ui.graphics.lerp(this, Color.Black, 0.5f)
