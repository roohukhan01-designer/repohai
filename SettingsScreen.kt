package com.roohu.ludonight

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val p = LocalPrefs.current
    val fx = LocalFx.current
    Box(Modifier.fillMaxSize().background(screenBrush).systemBarsPadding()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleIconButton("\u2039", onBack)
                Spacer(Modifier.width(14.dp))
                Text("Settings", color = Palette.text, fontSize = 24.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.height(16.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Section("PROFILE")
                OutlinedTextField(
                    value = p.name.value, onValueChange = { if (it.length <= 12) p.name.value = it },
                    label = { Text("Player name") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                Section("AUDIO & FEEL")
                ToggleRow("Sound effects", p.sfx.value) { p.sfx.value = it }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Volume", color = Palette.text, fontSize = 15.sp, modifier = Modifier.width(80.dp))
                    Slider(value = p.volume.value, onValueChange = { p.volume.value = it }, onValueChangeFinished = { fx.click() }, valueRange = 0f..1f, modifier = Modifier.weight(1f))
                }
                ToggleRow("Haptic feedback", p.haptics.value) { p.haptics.value = it }
                ToggleRow("Fast animations", p.fastAnim.value) { p.fastAnim.value = it }
                ToggleRow("Pass-the-phone prompt (Pass & Play)", p.handoff.value) { p.handoff.value = it }
                ToggleRow("Auto-move when only one choice", p.autoMove.value) { p.autoMove.value = it }
                Section("BOARD THEME")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BoardThemes.forEachIndexed { i, t ->
                        val on = p.theme.value == i
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(Palette.surface)
                                .border(2.dp, if (on) Palette.accent else Color.Transparent, RoundedCornerShape(16.dp))
                                .clickable { fx.select(); p.theme.value = i }.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(Modifier.clip(RoundedCornerShape(8.dp))) {
                                Box(Modifier.size(22.dp).background(t.frame)); Box(Modifier.size(22.dp).background(t.cell)); Box(Modifier.size(22.dp).background(t.border))
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(t.name, color = if (on) Palette.accent else Palette.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Section("DICE SKIN")
                Segmented(listOf("Ivory", "Obsidian", "Gold"), p.diceSkin.value, Modifier.fillMaxWidth()) { p.diceSkin.value = it }
                Section("TOKEN STYLE")
                Segmented(listOf("Glossy", "Flat", "Pawn"), p.tokenStyle.value, Modifier.fillMaxWidth()) { p.tokenStyle.value = it }
                Section("RULES (apply to the next match)")
                ToggleRow("Extra turn after a capture", p.extraOnCapture.value) { p.extraOnCapture.value = it }
                ToggleRow("Extra turn after reaching home", p.extraOnFinish.value) { p.extraOnFinish.value = it }
                ToggleRow("Three sixes in a row lose the turn", p.threeSixes.value) { p.threeSixes.value = it }
                Text(
                    "Always on: a six is needed to leave the yard, an exact roll is needed to finish, a six gives another roll, star and start squares are safe.",
                    color = Palette.muted, fontSize = 12.sp
                )
                Section("PRIVACY")
                Text("Everything stays on this device. No account, no ads, no analytics, no network access.", color = Palette.muted, fontSize = 13.sp)
                Section("ABOUT")
                Text("LUDO NIGHT 1.0\nBY ROOHU", color = Palette.muted, fontSize = 13.sp)
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun Section(text: String) {
    Text(text, color = Palette.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, modifier = Modifier.padding(top = 12.dp))
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val fx = LocalFx.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Palette.surface)
            .clickable { fx.select(); onChange(!checked) }.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Palette.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = { fx.select(); onChange(it) })
    }
}
