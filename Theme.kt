package com.roohu.ludonight

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.roohu.ludonight.engine.PlayerColor

object Palette {
    val bg0 = Color(0xFF080C1A)
    val bg1 = Color(0xFF16204A)
    val surface = Color(0xFF1C2650)
    val surfaceHi = Color(0xFF2A376E)
    val accent = Color(0xFFFFC145)
    val text = Color(0xFFEEF1FA)
    val muted = Color(0xFF8F99C2)
}

val screenBrush = Brush.verticalGradient(listOf(Palette.bg1, Palette.bg0))

fun PlayerColor.main(): Color = when (this) {
    PlayerColor.RED -> Color(0xFFE5393F)
    PlayerColor.GREEN -> Color(0xFF2EAD5A)
    PlayerColor.YELLOW -> Color(0xFFF5C518)
    PlayerColor.BLUE -> Color(0xFF2F7DE1)
}
fun PlayerColor.light(): Color = lerp(main(), Color.White, 0.45f)
fun PlayerColor.deep(): Color = lerp(main(), Color.Black, 0.4f)

val LocalFx = staticCompositionLocalOf<Fx> { error("Fx not provided") }
val LocalPrefs = staticCompositionLocalOf<Prefs> { error("Prefs not provided") }

@Composable
fun LudoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Palette.accent, onPrimary = Color(0xFF2B1B00),
            background = Palette.bg0, surface = Palette.surface, onSurface = Palette.text,
            onBackground = Palette.text, surfaceVariant = Palette.surfaceHi, onSurfaceVariant = Palette.muted
        ),
        content = content
    )
}

data class BoardTheme(
    val name: String, val frame: Color, val cell: Color, val border: Color, val yardInner: Color, val star: Color
)

val BoardThemes = listOf(
    BoardTheme("Midnight", Color(0xFF0E1530), Color(0xFFE9ECF5), Color(0xFF9AA3C2), Color(0xFF0B1126), Color(0xFF8A93B5)),
    BoardTheme("Classic", Color(0xFF5A3A22), Color(0xFFF6E7C8), Color(0xFFB89868), Color(0xFFF6E7C8), Color(0xFFA17F45)),
    BoardTheme("Emerald", Color(0xFF0B3D2E), Color(0xFFE5F2EA), Color(0xFF8DB8A2), Color(0xFF0A2A20), Color(0xFF6E9C86))
)
