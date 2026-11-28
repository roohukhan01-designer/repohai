package com.roohu.ludonight

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.roohu.ludonight.engine.Board
import com.roohu.ludonight.engine.PlayerColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class TokenDraw(val key: TokenKey, val base: Offset, val progress: Int)

private fun stackOffset(k: Int, n: Int): Offset = when {
    n <= 1 -> Offset.Zero
    n == 2 -> Offset(if (k == 0) -0.2f else 0.2f, 0f)
    n == 3 -> listOf(Offset(-0.2f, -0.15f), Offset(0.2f, -0.15f), Offset(0f, 0.2f))[k]
    else -> listOf(Offset(-0.2f, -0.2f), Offset(0.2f, -0.2f), Offset(-0.2f, 0.2f), Offset(0.2f, 0.2f))[k % 4]
}

@Composable
fun BoardView(
    ui: GameUi,
    theme: BoardTheme,
    stepMs: Int,
    onTokenTap: (PlayerColor, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokenStyle = LocalPrefs.current.tokenStyle.value
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        0f, 1f, infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "p"
    )
    BoxWithConstraints(modifier.shadow(16.dp, RoundedCornerShape(14.dp))) {
        val sizePx = constraints.maxWidth.toFloat()
        val cell = sizePx / 15f
        val density = LocalDensity.current

        Canvas(Modifier.fillMaxSize()) { drawBoard(theme) }

        val draws = ArrayList<TokenDraw>()
        for (seat in ui.seats) {
            val list = ui.shown[seat.color] ?: continue
            list.forEachIndexed { i, p ->
                draws += TokenDraw(TokenKey(seat.color, i), BoardLayout.center(seat.color, p, i), p)
            }
        }
        val groups = draws.filter { it.progress in 0 until Board.FINISH }
            .groupBy { (it.base.x * 100).roundToInt() to (it.base.y * 100).roundToInt() }
        for (t in draws) {
            var off = Offset.Zero
            var scale = 1f
            val g = groups[(t.base.x * 100).roundToInt() to (t.base.y * 100).roundToInt()]
            if (g != null && t.progress in 0 until Board.FINISH && g.size > 1) {
                off = stackOffset(g.indexOf(t), g.size)
                scale = 0.78f
            }
            val legal = ui.legal.contains(t.key.index) && ui.current == t.key.color && !ui.rolling && ui.winner == null
            val box = cell * 1.3f
            val target = Offset((t.base.x + off.x) * cell - box / 2f, (t.base.y + off.y) * cell - box / 2f)
            key(t.key) {
                TokenView(
                    color = t.key.color, target = target, boxPx = box, scale = scale, legal = legal,
                    returning = ui.returning.contains(t.key), pulse = pulse, stepMs = stepMs,
                    density = density.density, style = tokenStyle, onClick = { onTokenTap(t.key.color, t.key.index) }
                )
            }
        }

        ui.burst?.let { b ->
            key(b.id) { BurstFx(Offset(b.pos.x * cell, b.pos.y * cell), cell, b.color) }
        }
    }
}

@Composable
private fun TokenView(
    color: PlayerColor, target: Offset, boxPx: Float, scale: Float, legal: Boolean, returning: Boolean,
    pulse: Float, stepMs: Int, density: Float, style: Int, onClick: () -> Unit
) {
    val pos by animateOffsetAsState(
        target,
        if (returning) tween(520, easing = FastOutSlowInEasing) else tween(stepMs, easing = LinearEasing),
        label = "tok"
    )
    val s = scale * (if (legal) 1f + 0.14f * pulse else 1f)
    Canvas(
        Modifier
            .offset { IntOffset(pos.x.roundToInt(), pos.y.roundToInt()) }
            .size((boxPx / density).dp)
            .zIndex(if (legal) 3f else if (returning) 2f else 1f)
            .graphicsLayer { scaleX = s; scaleY = s }
            .then(
                if (legal) Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
                else Modifier
            )
    ) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.30f
        if (legal) {
            drawCircle(Color.White.copy(alpha = 0.35f + 0.45f * pulse), r * 1.35f, c, style = Stroke(r * 0.18f))
        }
        drawTokenArt(color.main(), c, r, style)
    }
}

@Composable
private fun BurstFx(center: Offset, cell: Float, color: PlayerColor) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) { p.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
    Canvas(Modifier.fillMaxSize()) {
        val v = p.value
        val a = (1f - v).coerceIn(0f, 1f)
        val rad = cell * (0.4f + 1.7f * v)
        drawCircle(color.light().copy(alpha = a), rad, center, style = Stroke(cell * 0.18f * (1f - v) + 1f))
        for (i in 0 until 12) {
            val ang = i * (2 * PI / 12).toFloat()
            val d0 = rad * 0.55f; val d1 = rad * 1.0f
            drawLine(
                Color.White.copy(alpha = a),
                Offset(center.x + cos(ang) * d0, center.y + sin(ang) * d0),
                Offset(center.x + cos(ang) * d1, center.y + sin(ang) * d1),
                strokeWidth = cell * 0.09f
            )
        }
    }
}

// ---------------- board painting ----------------

private fun DrawScope.drawBoard(theme: BoardTheme) {
    val cs = size.width / 15f
    drawRoundRect(theme.frame, size = size, cornerRadius = CornerRadius(cs * 0.5f))

    for (color in PlayerColor.values()) {
        val o = BoardLayout.yardOrigin.getValue(color)
        drawRoundRect(color.main(), Offset(o.first * cs, o.second * cs).let { it + Offset(cs * 0.12f, cs * 0.12f) },
            Size(6 * cs - cs * 0.24f, 6 * cs - cs * 0.24f), CornerRadius(cs * 0.45f))
        drawRoundRect(theme.yardInner, Offset((o.first + 1) * cs, (o.second + 1) * cs), Size(4 * cs, 4 * cs), CornerRadius(cs * 0.5f))
        for (s in BoardLayout.yardSlots) {
            val c = Offset((o.first + s.first) * cs, (o.second + s.second) * cs)
            drawCircle(color.main().copy(alpha = 0.28f), cs * 0.55f, c)
            drawCircle(color.main().copy(alpha = 0.6f), cs * 0.55f, c, style = Stroke(cs * 0.06f))
        }
    }

    val inset = cs * 0.04f
    val corner = CornerRadius(cs * 0.12f)
    fun cellRect(c: Int, r: Int, fill: Color, border: Color?) {
        drawRoundRect(fill, Offset(c * cs + inset, r * cs + inset), Size(cs - 2 * inset, cs - 2 * inset), corner)
        if (border != null) drawRoundRect(border, Offset(c * cs + inset, r * cs + inset), Size(cs - 2 * inset, cs - 2 * inset), corner, style = Stroke(cs * 0.035f))
    }
    for ((c, r) in BoardLayout.ring) cellRect(c, r, theme.cell, theme.border)
    for (color in PlayerColor.values()) {
        for ((c, r) in BoardLayout.homeColumn.getValue(color)) cellRect(c, r, color.main().copy(alpha = 0.92f), color.deep())
        val (sc, sr) = BoardLayout.ring[color.startOffset]
        cellRect(sc, sr, color.main(), color.deep())
    }
    for (i in Board.STAR_CELLS) {
        drawStar(BoardLayout.ringCenter(i) * cs, cs * 0.34f, theme.star)
    }
    for (color in PlayerColor.values()) {
        drawStar(BoardLayout.ringCenter(color.startOffset) * cs, cs * 0.30f, Color.White.copy(alpha = 0.9f))
    }

    // centre
    fun tri(a: Offset, b: Offset, c: Offset, color: Color) {
        val p = Path().apply { moveTo(a.x * cs, a.y * cs); lineTo(b.x * cs, b.y * cs); lineTo(c.x * cs, c.y * cs); close() }
        drawPath(p, color)
        drawPath(p, Color.Black.copy(alpha = 0.25f), style = Stroke(cs * 0.04f))
    }
    val m = Offset(7.5f, 7.5f)
    tri(Offset(6f, 6f), Offset(6f, 9f), m, PlayerColor.RED.main())
    tri(Offset(6f, 6f), Offset(9f, 6f), m, PlayerColor.GREEN.main())
    tri(Offset(9f, 6f), Offset(9f, 9f), m, PlayerColor.YELLOW.main())
    tri(Offset(6f, 9f), Offset(9f, 9f), m, PlayerColor.BLUE.main())
    drawCircle(theme.frame, cs * 0.42f, m * cs)
    drawCircle(Color.White.copy(alpha = 0.85f), cs * 0.42f, m * cs, style = Stroke(cs * 0.06f))
}


private fun DrawScope.drawStar(c: Offset, r: Float, color: Color) {
    val p = Path()
    for (i in 0 until 10) {
        val rad = if (i % 2 == 0) r else r * 0.45f
        val a = -PI / 2 + i * PI / 5
        val x = c.x + (rad * cos(a)).toFloat()
        val y = c.y + (rad * sin(a)).toFloat()
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    drawPath(p, color)
}
