package com.roohu.ludonight

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.roohu.ludonight.engine.Difficulty
import com.roohu.ludonight.engine.PlayerColor

private enum class Screen { HOME, SETUP_PASS, SETUP_CPU, GAME, SETTINGS, STATS, HISTORY }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as LudoApp
        setContent {
            LudoTheme {
                CompositionLocalProvider(LocalFx provides app.fx, LocalPrefs provides app.prefs) {
                    Root()
                }
            }
        }
    }
}

@Composable
private fun Root() {
    val prefs = LocalPrefs.current
    val vm: GameViewModel = viewModel()
    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
    val view = LocalView.current

    // Immersive board while a match is running.
    LaunchedEffect(screen) {
        val window = (view.context as android.app.Activity).window
        val c = WindowCompat.getInsetsController(window, view)
        if (screen == Screen.GAME) {
            c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            c.hide(WindowInsetsCompat.Type.systemBars())
        } else c.show(WindowInsetsCompat.Type.systemBars())
    }

    // A match cannot survive process death; never land on a dead game screen.
    LaunchedEffect(Unit) { if (screen == Screen.GAME && vm.ui.seats.isEmpty()) screen = Screen.HOME }

    if (screen != Screen.HOME && screen != Screen.GAME) BackHandler { screen = if (screen == Screen.HISTORY) Screen.STATS else Screen.HOME }

    AnimatedContent(
        targetState = screen,
        transitionSpec = { (fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 14 }) togetherWith fadeOut(tween(140)) },
        label = "nav"
    ) { s ->
        when (s) {
            Screen.HOME -> HomeScreen(
                onQuick = {
                    vm.start(
                        MatchConfig(
                            Mode.VS_CPU,
                            listOf(
                                Seat(PlayerColor.RED, prefs.name.value.ifBlank { "Player" }, false),
                                Seat(PlayerColor.YELLOW, CPU_NAMES[0], true)
                            ),
                            Difficulty.MEDIUM
                        )
                    )
                    screen = Screen.GAME
                },
                onResume = { if (vm.resume()) screen = Screen.GAME },
                onPass = { screen = Screen.SETUP_PASS },
                onCpu = { screen = Screen.SETUP_CPU },
                onSettings = { screen = Screen.SETTINGS },
                onStats = { screen = Screen.STATS }
            )
            Screen.SETUP_PASS -> SetupScreen(Mode.PASS_PLAY, { screen = Screen.HOME }) { vm.start(it); screen = Screen.GAME }
            Screen.SETUP_CPU -> SetupScreen(Mode.VS_CPU, { screen = Screen.HOME }) { vm.start(it); screen = Screen.GAME }
            Screen.GAME -> GameScreen(vm) { screen = Screen.HOME }
            Screen.SETTINGS -> SettingsScreen { screen = Screen.HOME }
            Screen.STATS -> StatsScreen({ screen = Screen.HOME }, { screen = Screen.HISTORY })
            Screen.HISTORY -> HistoryScreen { screen = Screen.STATS }
        }
    }
}
