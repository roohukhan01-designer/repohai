package com.roohu.ludonight

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roohu.ludonight.engine.PlayerColor
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun GameScreen(vm: GameViewModel, onExit: () -> Unit) {
    val prefs = LocalPrefs.current
    val ui = vm.ui
    var menu by remember { mutableStateOf(false) }
    val view = LocalView.current
    DisposableEffect(Unit) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }
    BackHandler { menu = !menu }

    val theme = BoardThemes[prefs.theme.value.coerceIn(0, BoardThemes.lastIndex)]
    val tint = ui.current.deep()

    Box(Modifier.fillMaxSize().background(screenBrush)) {
        BoxWithConstraints(Modifier.fillMaxSize().systemBarsPadding()) {
            val side = minOf(maxWidth - 24.dp, maxHeight - 340.dp).coerceAtLeast(240.dp)
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircleIconButton("\u2630", { menu = true })
                    Text("LUDO NIGHT", color = Palette.muted, fontSize = 13.sp, fontWeight = FontWeight.Black,
                        letterSpacing = 4.sp, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    CircleIconButton(if (prefs.sfx.value) "\uD83D\uDD0A" else "\uD83D\uDD07", { prefs.sfx.value = !prefs.sfx.value })
                }
                Spacer(Modifier.weight(1f))
                SeatRow(ui, PlayerColor.RED, PlayerColor.GREEN, Modifier.width(side))
                Spacer(Modifier.height(8.dp))
                BoardView(ui, theme, vm.stepMs, { c, i -> vm.onTokenTap(c, i) }, Modifier.size(side))
                Spacer(Modifier.height(8.dp))
                SeatRow(ui, PlayerColor.BLUE, PlayerColor.YELLOW, Modifier.width(side))
                Spacer(Modifier.weight(1f))
                Box(Modifier.height(26.dp), contentAlignment = Alignment.Center) {
                    androidx.compose.animation.AnimatedVisibility(visible = ui.banner != null, enter = fadeIn() + slideInVertically { it / 2 }, exit = fadeOut()) {
                        Text(ui.banner ?: "", color = Palette.accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
                DiceView(
                    value = ui.dice, rolling = ui.rolling,
                    enabled = ui.diceReady && !ui.rolling && ui.winner == null && !menu,
                    tint = tint, size = 100.dp, rollMs = vm.rollMs, skin = prefs.diceSkin.value,
                    onClick = { vm.onDiceTap() }
                )
                Spacer(Modifier.height(14.dp))
            }
        }

        if (ui.handoff != null && ui.winner == null) HandoffOverlay(ui) { vm.dismissHandoff() }
        if (ui.winner != null) WinOverlay(ui, onRematch = { vm.rematch() }, onHome = { vm.exit(); onExit() })
        if (menu) MenuOverlay(
            onResume = { menu = false },
            onRestart = { menu = false; vm.rematch() },
            onQuit = { menu = false; vm.exit(); onExit() }
        )
    }
}

@Composable
private fun SeatRow(ui: GameUi, left: PlayerColor, right: PlayerColor, modifier: Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { SeatChip(ui, left) }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { SeatChip(ui, right) }
    }
}

@Composable
private fun SeatChip(ui: GameUi, color: PlayerColor) {
    val seat = ui.seats.firstOrNull { it.color == color } ?: return
    val active = ui.current == color && ui.winner == null
    val glow by rememberInfiniteTransition(label = "chip").animateFloat(
        0.35f, 1f, infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "c"
    )
    val scale by animateFloatAsState(if (active) 1.04f else 1f, label = "cs")
    Row(
        Modifier.fillMaxWidth().height(54.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (active) 1f else 0.62f }
            .clip(RoundedCornerShape(16.dp)).background(Palette.surface)
            .border(2.dp, if (active) color.main().copy(alpha = glow) else Color(0x22FFFFFF), RoundedCornerShape(16.dp))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(if (seat.cpu) "C" else seat.name, color.main(), 36.dp)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(seat.name, color = Palette.text, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 4.dp)) {
                val done = ui.finished(color)
                repeat(4) { i ->
                    Box(Modifier.size(9.dp).clip(CircleShape).background(if (i < done) color.main() else Color(0x33FFFFFF)))
                }
            }
        }
    }
}

@Composable
private fun Scrim(content: @Composable BoxScope.() -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Color(0xCC050814))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center, content = content
    )
}

@Composable
private fun HandoffOverlay(ui: GameUi, onReady: () -> Unit) {
    val c = ui.handoff ?: return
    val seat = ui.seats.first { it.color == c }
    Scrim {
        Column(Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("PASS THE PHONE TO", color = Palette.muted, fontWeight = FontWeight.Black, fontSize = 13.sp, letterSpacing = 4.sp)
            Avatar(seat.name, c.main(), 92.dp)
            Text(seat.name, color = c.light(), fontWeight = FontWeight.Black, fontSize = 32.sp)
            Spacer(Modifier.height(16.dp))
            PrimaryButton("I'M READY", Modifier.fillMaxWidth(), colors = listOf(c.light(), c.main()), textColor = Color.White, onClick = onReady)
        }
    }
}

@Composable
private fun MenuOverlay(onResume: () -> Unit, onRestart: () -> Unit, onQuit: () -> Unit) {
    val prefs = LocalPrefs.current
    Scrim {
        Column(
            Modifier.padding(32.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Palette.surface).padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("PAUSED", color = Palette.text, fontWeight = FontWeight.Black, fontSize = 22.sp, letterSpacing = 4.sp)
            PrimaryButton("RESUME", Modifier.fillMaxWidth(), onClick = onResume)
            SecondaryButton("Restart match", Modifier.fillMaxWidth(), onClick = onRestart)
            SecondaryButton(if (prefs.sfx.value) "Sound: On" else "Sound: Off", Modifier.fillMaxWidth()) { prefs.sfx.value = !prefs.sfx.value }
            SecondaryButton("Quit to menu", Modifier.fillMaxWidth(), onClick = onQuit)
        }
    }
}

@Composable
private fun WinOverlay(ui: GameUi, onRematch: () -> Unit, onHome: () -> Unit) {
    val w = ui.winner ?: return
    val seat = ui.seats.first { it.color == w }
    Scrim {
        Confetti(Modifier.fillMaxSize())
        Column(Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("\uD83C\uDFC6", fontSize = 72.sp)
            Text("WINNER", color = Palette.muted, fontWeight = FontWeight.Black, fontSize = 14.sp, letterSpacing = 6.sp)
            Avatar(seat.name, w.main(), 84.dp)
            Text(seat.name, color = w.light(), fontWeight = FontWeight.Black, fontSize = 34.sp)
            Spacer(Modifier.height(16.dp))
            PrimaryButton("REMATCH", Modifier.fillMaxWidth(), onClick = onRematch)
            SecondaryButton("Home", Modifier.fillMaxWidth(), onClick = onHome)
        }
    }
}

private class Particle(val x: Float, val y: Float, val speed: Float, val sway: Float, val phase: Float, val size: Float, val color: Color, val spin: Float)

@Composable
private fun Confetti(modifier: Modifier = Modifier) {
    val palette = listOf(Color(0xFFE5393F), Color(0xFF2EAD5A), Color(0xFFF5C518), Color(0xFF2F7DE1), Color(0xFFFFFFFF), Color(0xFFFF9F1C))
    val parts = remember {
        val r = Random(42)
        List(110) {
            Particle(r.nextFloat(), r.nextFloat(), 0.25f + r.nextFloat() * 0.4f, 2f + r.nextFloat() * 3f,
                r.nextFloat() * 6.28f, 6f + r.nextFloat() * 8f, palette[r.nextInt(palette.size)], 90f + r.nextFloat() * 300f)
        }
    }
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { t = (it - start) / 1_000_000_000f }
    }
    Canvas(modifier) {
        for (p in parts) {
            val x = (p.x + sin(t * p.sway + p.phase) * 0.04f) * size.width
            val y = (((p.y + t * p.speed) % 1.2f) - 0.1f) * size.height
            rotate(p.spin * t, Offset(x, y)) {
                drawRect(p.color, Offset(x - p.size / 2, y - p.size / 3), Size(p.size, p.size * 0.6f))
            }
        }
    }
}
