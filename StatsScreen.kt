package com.roohu.ludonight

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roohu.ludonight.engine.PlayerColor

@Composable
fun StatsScreen(onBack: () -> Unit, onHistory: () -> Unit) {
    val p = LocalPrefs.current
    var confirm by remember { mutableStateOf(false) }
    val m = p.matches.value
    val w = p.wins.value
    val winPct = if (m == 0) "0%" else "${(w * 100f / m).toInt()}%"
    val fav = when {
        p.passPlayCount.value == 0 && p.cpuCount.value == 0 -> "-"
        p.passPlayCount.value >= p.cpuCount.value -> "Pass & Play"
        else -> "Vs Computer"
    }
    val tiles = listOf(
        "Matches" to "$m", "Wins" to "$w", "Losses" to "${m - w}", "Win rate" to winPct,
        "Best streak" to "${p.bestStreak.value}", "Captures" to "${p.captures.value}"
    )
    val achievements = listOf(
        Triple("First Victory", "Win a match", w >= 1),
        Triple("Hat-trick", "Win 3 matches in a row", p.bestStreak.value >= 3),
        Triple("Regular", "Play 10 matches", m >= 10),
        Triple("Hunter", "Capture 10 tokens", p.captures.value >= 10),
        Triple("Master Strategist", "Beat the Hard computer", p.winsHard.value >= 1)
    )
    Box(Modifier.fillMaxSize().background(screenBrush).systemBarsPadding()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleIconButton("\u2039", onBack)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Stats", color = Palette.text, fontSize = 24.sp, fontWeight = FontWeight.Black)
                    Text("Player 1 of each match", color = Palette.muted, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(16.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                tiles.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { (label, value) ->
                            Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(Palette.surface).padding(16.dp)
                            ) {
                                Text(value, color = Palette.text, fontSize = 28.sp, fontWeight = FontWeight.Black)
                                Text(label, color = Palette.muted, fontSize = 13.sp)
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Palette.surface).padding(16.dp)) {
                    Text("Favorite mode", color = Palette.muted, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text(fav, color = Palette.text, fontWeight = FontWeight.Bold)
                }
                Text("ACHIEVEMENTS", color = Palette.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, modifier = Modifier.padding(top = 12.dp))
                achievements.forEach { (title, desc, done) ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Palette.surface).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Avatar(if (done) "\u2713" else "?", if (done) PlayerColor.GREEN.main() else Color(0xFF39426E), 36.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(title, color = if (done) Palette.text else Palette.muted, fontWeight = FontWeight.Bold)
                            Text(desc, color = Palette.muted, fontSize = 12.sp)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                SecondaryButton("Match history", Modifier.fillMaxWidth(), onClick = onHistory)
                SecondaryButton("Reset statistics", Modifier.fillMaxWidth()) { confirm = true }
                Spacer(Modifier.height(20.dp))
            }
        }
        if (confirm) AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Reset statistics?") },
            text = { Text("This clears matches, wins, streaks and achievements on this device.") },
            confirmButton = { TextButton({ p.resetStats(); confirm = false }) { Text("Reset") } },
            dismissButton = { TextButton({ confirm = false }) { Text("Cancel") } }
        )
    }
}
