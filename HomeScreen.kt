package com.roohu.ludonight

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roohu.ludonight.engine.PlayerColor

@Composable
fun HomeScreen(
    onQuick: () -> Unit, onResume: () -> Unit, onPass: () -> Unit, onCpu: () -> Unit, onSettings: () -> Unit, onStats: () -> Unit
) {
    val prefs = LocalPrefs.current
    val bob by rememberInfiniteTransition(label = "bob").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b"
    )
    Box(Modifier.fillMaxSize().background(screenBrush).systemBarsPadding()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Avatar(prefs.name.value, PlayerColor.BLUE.main(), 40.dp)
                Spacer(Modifier.width(10.dp))
                Text(prefs.name.value, color = Palette.text, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f), maxLines = 1)
                CircleIconButton(if (prefs.sfx.value) "\uD83D\uDD0A" else "\uD83D\uDD07", { prefs.sfx.value = !prefs.sfx.value })
            }
            Spacer(Modifier.weight(1f))

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                PlayerColor.values().forEachIndexed { i, c ->
                    val phase = if (i % 2 == 0) bob else 1f - bob
                    Canvas(Modifier.size(44.dp).offset(y = (-10 * phase).dp)) {
                        drawTokenArt(c.main(), Offset(size.width / 2, size.height / 2), size.minDimension * 0.36f)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("LUDO", color = Palette.text, fontSize = 60.sp, fontWeight = FontWeight.Black, letterSpacing = 10.sp)
            Text(
                "NIGHT",
                style = TextStyle(
                    brush = Brush.horizontalGradient(listOf(Color(0xFFFFE08A), Color(0xFFFF9F1C))),
                    fontSize = 60.sp, fontWeight = FontWeight.Black, letterSpacing = 10.sp
                )
            )
            Spacer(Modifier.height(6.dp))
            Text("BY ROOHU", color = Palette.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 5.sp)

            Spacer(Modifier.weight(1f))

            PrimaryButton("PLAY", Modifier.fillMaxWidth(), height = 72.dp, onClick = onQuick)
            Spacer(Modifier.height(14.dp))
            if (prefs.savedGame.value.isNotBlank()) {
                SecondaryButton("Resume match", Modifier.fillMaxWidth(), onClick = onResume)
                Spacer(Modifier.height(12.dp))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton("Pass & Play", Modifier.weight(1f), onClick = onPass)
                SecondaryButton("Vs Computer", Modifier.weight(1f), onClick = onCpu)
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton("Stats", Modifier.weight(1f), onClick = onStats)
                SecondaryButton("Settings", Modifier.weight(1f), onClick = onSettings)
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
