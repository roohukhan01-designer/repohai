package com.roohu.ludonight

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roohu.ludonight.engine.Difficulty

@Composable
fun SetupScreen(mode: Mode, onBack: () -> Unit, onStart: (MatchConfig) -> Unit) {
    val prefs = LocalPrefs.current
    var count by rememberSaveable { mutableIntStateOf(if (mode == Mode.VS_CPU) 2 else 2) }
    var diff by rememberSaveable { mutableIntStateOf(1) }
    val names = remember { mutableStateListOf("Player 1", "Player 2", "Player 3", "Player 4") }
    val colors = colorsFor(count)

    Box(Modifier.fillMaxSize().background(screenBrush).systemBarsPadding()) {
        Column(Modifier.fillMaxSize().padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleIconButton("\u2039", onBack)
                Spacer(Modifier.width(14.dp))
                Text(if (mode == Mode.PASS_PLAY) "Pass & Play" else "Vs Computer",
                    color = Palette.text, fontSize = 24.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.height(24.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Label("PLAYERS")
                Segmented(listOf("2", "3", "4"), count - 2, Modifier.fillMaxWidth()) { count = it + 2 }
                Spacer(Modifier.height(22.dp))
                Label("SEATS")
                colors.forEachIndexed { i, c ->
                    val cpu = mode == Mode.VS_CPU && i > 0
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(16.dp))
                            .background(Palette.surface).padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Avatar(if (cpu) "C" else (if (mode == Mode.VS_CPU) prefs.name.value else names[i]), c.main(), 38.dp)
                        Spacer(Modifier.width(12.dp))
                        if (mode == Mode.PASS_PLAY) {
                            OutlinedTextField(
                                value = names[i], onValueChange = { if (it.length <= 12) names[i] = it },
                                singleLine = true, modifier = Modifier.weight(1f),
                                keyboardOptions = KeyboardOptions.Default
                            )
                        } else {
                            Text(if (cpu) "CPU ${CPU_NAMES[i - 1]}" else prefs.name.value,
                                color = Palette.text, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                        }
                    }
                }
                if (mode == Mode.VS_CPU) {
                    Spacer(Modifier.height(22.dp))
                    Label("DIFFICULTY")
                    Segmented(listOf("Easy", "Medium", "Hard"), diff, Modifier.fillMaxWidth()) { diff = it }
                }
            }
            Spacer(Modifier.height(12.dp))
            PrimaryButton("START", Modifier.fillMaxWidth(), height = 66.dp) {
                val seats = colors.mapIndexed { i, c ->
                    when {
                        mode == Mode.VS_CPU && i == 0 -> Seat(c, prefs.name.value.ifBlank { "Player" }, false)
                        mode == Mode.VS_CPU -> Seat(c, CPU_NAMES[i - 1], true)
                        else -> Seat(c, names[i].ifBlank { "Player ${i + 1}" }, false)
                    }
                }
                onStart(MatchConfig(mode, seats, Difficulty.values()[diff]))
            }
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, color = Palette.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp,
        modifier = Modifier.padding(bottom = 8.dp))
}
