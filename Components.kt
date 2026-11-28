package com.roohu.ludonight

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun PrimaryButton(
    text: String,
    modifier: Modifier = Modifier,
    height: Dp = 64.dp,
    colors: List<Color> = listOf(Color(0xFFFFD166), Color(0xFFFF9F1C)),
    textColor: Color = Color(0xFF2B1B00),
    onClick: () -> Unit
) {
    val fx = LocalFx.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, spring(dampingRatio = 0.55f, stiffness = 500f), label = "btn")
    Box(
        modifier
            .height(height)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(if (pressed) 2.dp else 10.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(colors))
            .clickable(interactionSource = src, indication = LocalIndication.current) { fx.click(); onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = textColor, fontWeight = FontWeight.Black, fontSize = 20.sp, letterSpacing = 1.5.sp)
    }
}

@Composable
fun SecondaryButton(text: String, modifier: Modifier = Modifier, height: Dp = 54.dp, onClick: () -> Unit) {
    val fx = LocalFx.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, spring(dampingRatio = 0.55f, stiffness = 500f), label = "btn2")
    Box(
        modifier
            .height(height)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(18.dp))
            .background(Palette.surface)
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(18.dp))
            .clickable(interactionSource = src, indication = LocalIndication.current) { fx.click(); onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Palette.text, fontWeight = FontWeight.Bold, fontSize = 15.sp, letterSpacing = 0.6.sp)
    }
}

@Composable
fun Segmented(options: List<String>, selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    val fx = LocalFx.current
    Row(
        modifier.clip(RoundedCornerShape(16.dp)).background(Palette.surface).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (on) Palette.accent else Color.Transparent)
                    .clickable { fx.select(); onSelect(i) },
                contentAlignment = Alignment.Center
            ) {
                Text(label, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                    color = if (on) Color(0xFF2B1B00) else Palette.muted)
            }
        }
    }
}

@Composable
fun CircleIconButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val fx = LocalFx.current
    Box(
        modifier.size(44.dp).clip(CircleShape).background(Palette.surface)
            .border(1.dp, Color(0x33FFFFFF), CircleShape)
            .clickable { fx.click(); onClick() },
        contentAlignment = Alignment.Center
    ) { Text(label, fontSize = 18.sp, color = Palette.text) }
}

@Composable
fun Avatar(initial: String, color: Color, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size).clip(CircleShape)
            .background(Brush.radialGradient(listOf(lerpWhite(color), color)))
            .border(2.dp, Color(0x66FFFFFF), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(initial.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Black, fontSize = (size.value * 0.42f).sp)
    }
}

private fun lerpWhite(c: Color) = androidx.compose.ui.graphics.lerp(c, Color.White, 0.35f)

/** Shared token artwork. style: 0 = glossy, 1 = flat, 2 = pawn. */
fun DrawScope.drawTokenArt(base: Color, center: Offset, radius: Float, style: Int = 0) {
    val light = androidx.compose.ui.graphics.lerp(base, Color.White, 0.5f)
    val dark = androidx.compose.ui.graphics.lerp(base, Color.Black, 0.45f)
    when (style) {
        1 -> {
            drawOval(Color(0x44000000), Offset(center.x - radius, center.y + radius * 0.55f), androidx.compose.ui.geometry.Size(radius * 2f, radius * 0.6f))
            drawCircle(base, radius, center)
            drawCircle(Color.White, radius * 0.9f, center, style = androidx.compose.ui.graphics.drawscope.Stroke(radius * 0.14f))
            drawCircle(dark.copy(alpha = 0.5f), radius * 0.3f, center)
        }
        2 -> {
            val r = radius
            drawOval(Color(0x55000000), Offset(center.x - r * 0.9f, center.y + r * 0.55f), androidx.compose.ui.geometry.Size(r * 1.8f, r * 0.55f))
            drawOval(dark, Offset(center.x - r * 0.8f, center.y + r * 0.42f), androidx.compose.ui.geometry.Size(r * 1.6f, r * 0.55f))
            val body = androidx.compose.ui.graphics.Path().apply {
                moveTo(center.x - r * 0.62f, center.y + r * 0.6f)
                lineTo(center.x - r * 0.2f, center.y - r * 0.1f)
                lineTo(center.x + r * 0.2f, center.y - r * 0.1f)
                lineTo(center.x + r * 0.62f, center.y + r * 0.6f)
                close()
            }
            drawPath(body, Brush.horizontalGradient(listOf(light, base, dark), center.x - r * 0.62f, center.x + r * 0.62f))
            drawCircle(Brush.radialGradient(listOf(light, base), Offset(center.x - r * 0.12f, center.y - r * 0.6f), r * 0.5f), r * 0.38f, Offset(center.x, center.y - r * 0.42f))
            drawCircle(Color(0x99FFFFFF), r * 0.1f, Offset(center.x - r * 0.14f, center.y - r * 0.55f))
        }
        else -> {
            drawOval(Color(0x55000000), Offset(center.x - radius, center.y + radius * 0.55f), androidx.compose.ui.geometry.Size(radius * 2f, radius * 0.7f))
            drawCircle(dark, radius, center)
            drawCircle(
                Brush.radialGradient(listOf(light, base), center = Offset(center.x - radius * 0.3f, center.y - radius * 0.35f), radius = radius * 1.1f),
                radius * 0.84f, center
            )
            drawCircle(Color(0x55FFFFFF), radius * 0.5f, center, style = androidx.compose.ui.graphics.drawscope.Stroke(radius * 0.08f))
            drawCircle(Color(0x99FFFFFF), radius * 0.16f, Offset(center.x - radius * 0.32f, center.y - radius * 0.38f))
        }
    }
}
