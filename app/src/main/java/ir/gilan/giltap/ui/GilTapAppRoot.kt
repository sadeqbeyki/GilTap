package ir.gilan.giltap.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ir.gilan.giltap.GilTapApp
import ir.gilan.giltap.ui.capture.CaptureScreen
import ir.gilan.giltap.ui.capture.CaptureViewModel
import ir.gilan.giltap.ui.components.GvBottomBar
import ir.gilan.giltap.ui.entry.EntryScreen
import ir.gilan.giltap.ui.entry.EntryViewModel
import ir.gilan.giltap.ui.edit.EditScreen
import ir.gilan.giltap.ui.edit.EditViewModel
import ir.gilan.giltap.ui.home.HomeScreen
import ir.gilan.giltap.ui.home.HomeViewModel
import ir.gilan.giltap.ui.settings.SettingsScreen
import ir.gilan.giltap.ui.settings.SettingsViewModel
import kotlinx.coroutines.launch

private const val ROUTE_HOME = "home"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_CAPTURE = "capture"
private const val ROUTE_ENTRY = "entry/{entryId}"
private const val ROUTE_EDIT = "entry/{entryId}/edit"

@Composable
fun GilTapAppRoot() {
    val context = LocalContext.current
    val app = context.applicationContext as GilTapApp
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val showBar = route == ROUTE_HOME || route == ROUTE_SETTINGS
    val scope = rememberCoroutineScope()

    Box(Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = ROUTE_HOME,
        ) {
            composable(ROUTE_HOME) {
                val viewModel: HomeViewModel = viewModel(
                    factory = HomeViewModel.factory(app.repository, app.prefs, app.seedReady),
                )
                val state by viewModel.uiState.collectAsStateWithLifecycle()

                HomeScreen(
                    state = state,
                    onQueryChange = viewModel::setQuery,
                    onLanguage = viewModel::setLanguage,
                    onDialect = viewModel::setDialect,
                    onTag = viewModel::setTag,
                    onLetter = viewModel::toggleLetter,
                    onDismissTip = viewModel::dismissTip,
                    onEntryClick = { id -> navController.navigate("entry/$id") },
                    onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                    onAdd = { navController.navigate(ROUTE_CAPTURE) },
                    onAddDialect = viewModel::addDialect,
                    bottomPadding = if (showBar) 96.dp else 16.dp,
                )
            }

            composable(
                route = ROUTE_ENTRY,
                arguments = listOf(navArgument("entryId") { type = NavType.StringType }),
            ) { entry ->
                val entryId = entry.arguments?.getString("entryId").orEmpty()
                val viewModel: EntryViewModel = viewModel(
                    factory = EntryViewModel.factory(app.repository, entryId),
                )
                EntryScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate("entry/$entryId/edit") },
                )
            }

            composable(
                route = ROUTE_EDIT,
                arguments = listOf(navArgument("entryId") { type = NavType.StringType }),
            ) { entry ->
                val entryId = entry.arguments?.getString("entryId").orEmpty()
                val viewModel: EditViewModel = viewModel(
                    key = "edit-$entryId",
                    factory = EditViewModel.factory(app.repository, entryId),
                )
                EditScreen(
                    viewModel = viewModel,
                    onClose = { navController.popBackStack() },
                    onSaved = { },
                )
            }

            composable(ROUTE_CAPTURE) {
                val viewModel: CaptureViewModel = viewModel(
                    factory = CaptureViewModel.factory(
                        context = context,
                        repository = app.repository,
                        prefs = app.prefs,
                    ),
                )
                CaptureScreen(
                    viewModel = viewModel,
                    onClose = { navController.popBackStack() },
                    onSaved = { id ->
                        navController.navigate("entry/$id") {
                            popUpTo(ROUTE_CAPTURE) { inclusive = true }
                        }
                    },
                )
            }

            composable(ROUTE_SETTINGS) {
                val viewModel: SettingsViewModel = viewModel(
                    factory = SettingsViewModel.factory(app.repository, app.prefs),
                )
                SettingsScreen(
                    viewModel = viewModel,
                    onBack = {
                        if (!navController.popBackStack()) {
                            navController.navigate(ROUTE_HOME) {
                                launchSingleTop = true
                            }
                        }
                    },
                    onRestoreTip = {
                        scope.launch { app.prefs.restoreQuickTip() }
                    },
                    bottomPadding = if (showBar) 92.dp else 16.dp,
                )
            }
        }

        if (showBar) {
            GvBottomBar(
                onHome = {
                    if (route != ROUTE_HOME) navController.navigate(ROUTE_HOME) {
                        popUpTo(ROUTE_HOME) { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onAdd = { navController.navigate(ROUTE_CAPTURE) },
                onSettings = {
                    if (route != ROUTE_SETTINGS) navController.navigate(ROUTE_SETTINGS) {
                        launchSingleTop = true
                    }
                },
                homeSelected = route == ROUTE_HOME,
                settingsSelected = route == ROUTE_SETTINGS,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}
