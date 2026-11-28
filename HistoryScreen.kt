package com.roohu.ludonight

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DateFormat
import java.util.Date

@Composable
fun HistoryScreen(onBack: () -> Unit) {
    val p = LocalPrefs.current
    val rows = remember(p.history.value) { p.readHistory() }
    val fmt = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }
    Box(Modifier.fillMaxSize().background(screenBrush).systemBarsPadding()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleIconButton("\u2039", onBack)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("Match history", color = Palette.text, fontSize = 24.sp, fontWeight = FontWeight.Black)
                    Text("Last 20 finished matches", color = Palette.muted, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(16.dp))
            if (rows.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No matches yet", color = Palette.muted, fontSize = 16.sp)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(rows) { e ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Palette.surface).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Avatar(e.winner, e.color.main(), 40.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("${e.winner} won", color = Palette.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                val modeLabel = if (e.mode == Mode.PASS_PLAY) "Pass & Play" else "Vs Computer (${e.difficulty})"
                                Text("$modeLabel \u00B7 ${e.players} players", color = Palette.muted, fontSize = 12.sp)
                                Text(fmt.format(Date(e.time)), color = Palette.muted, fontSize = 11.sp)
                            }
                            Text(
                                if (e.won) "WIN" else "LOSS",
                                color = if (e.won) Color(0xFF58D68D) else Color(0xFFEC7063),
                                fontWeight = FontWeight.Black, fontSize = 13.sp, letterSpacing = 1.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
