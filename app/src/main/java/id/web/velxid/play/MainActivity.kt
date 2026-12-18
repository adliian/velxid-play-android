package id.web.velxid.play

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import id.web.velxid.play.data.AppRepository
import id.web.velxid.play.data.AppSettings
import id.web.velxid.play.data.DefaultLayouts
import id.web.velxid.play.data.GameType
import id.web.velxid.play.data.SessionConfig
import id.web.velxid.play.ui.screens.ControllerEditorScreen
import id.web.velxid.play.ui.screens.HomeScreen
import id.web.velxid.play.ui.screens.PlayScreen
import id.web.velxid.play.ui.screens.SettingsScreen
import id.web.velxid.play.ui.theme.VelxidPlayTheme
import kotlinx.coroutines.launch

private sealed interface AppRoute {
    data object Home : AppRoute
    data class Play(val session: SessionConfig) : AppRoute
    data class Editor(val game: GameType, val returnSession: SessionConfig? = null) : AppRoute
    data object Settings : AppRoute
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        val repository = AppRepository(applicationContext)

        setContent {
            VelxidPlayTheme {
                VelxidPlayApp(repository = repository)
            }
        }
    }
}

@Composable
private fun VelxidPlayApp(repository: AppRepository) {
    val scope = rememberCoroutineScope()
    val profiles by repository.profiles.collectAsState(initial = emptyList())
    val settings by repository.settings.collectAsState(initial = AppSettings())
    val mcLayout by repository.layoutFor(GameType.MINECRAFT)
        .collectAsState(initial = DefaultLayouts.forGame(GameType.MINECRAFT))
    val rbxLayout by repository.layoutFor(GameType.ROBLOX)
        .collectAsState(initial = DefaultLayouts.forGame(GameType.ROBLOX))

    var route by remember { mutableStateOf<AppRoute>(AppRoute.Home) }

    BackHandler(enabled = route !is AppRoute.Home) {
        route = when (val r = route) {
            is AppRoute.Editor -> r.returnSession?.let { AppRoute.Play(it) } ?: AppRoute.Home
            is AppRoute.Play -> AppRoute.Home
            AppRoute.Settings -> AppRoute.Home
            AppRoute.Home -> AppRoute.Home
        }
    }

    when (val current = route) {
        AppRoute.Home -> {
            HomeScreen(
                profiles = profiles,
                hapticEnabled = settings.hapticFeedback,
                onConnect = { session -> route = AppRoute.Play(session) },
                onSaveProfile = { profile -> scope.launch { repository.upsertProfile(profile) } },
                onDeleteProfile = { id -> scope.launch { repository.deleteProfile(id) } },
                onOpenEditor = { game -> route = AppRoute.Editor(game) },
                onOpenSettings = { route = AppRoute.Settings }
            )
        }

        is AppRoute.Play -> {
            val controls = if (current.session.game == GameType.MINECRAFT) mcLayout else rbxLayout
            PlayScreen(
                session = current.session,
                settings = settings,
                controls = controls,
                onUpdateSettings = { transform -> scope.launch { repository.updateSettings(transform) } },
                onOpenEditor = {
                    route = AppRoute.Editor(
                        game = current.session.game,
                        returnSession = current.session
                    )
                },
                onExit = { route = AppRoute.Home }
            )
        }

        is AppRoute.Editor -> {
            ControllerEditorScreen(
                initialGame = current.game,
                minecraftLayout = mcLayout,
                robloxLayout = rbxLayout,
                onSave = { game, list -> scope.launch { repository.saveLayout(game, list) } },
                onExportJson = { game, list -> repository.exportLayoutJson(game, list) },
                onImportJson = { raw ->
                    repository.importLayoutJson(raw).map { it.game to it.controls }
                },
                onBack = {
                    route = current.returnSession?.let { AppRoute.Play(it) } ?: AppRoute.Home
                }
            )
        }

        AppRoute.Settings -> {
            SettingsScreen(
                settings = settings,
                onUpdateSettings = { transform -> scope.launch { repository.updateSettings(transform) } },
                onBack = { route = AppRoute.Home }
            )
        }
    }
}
