package org.notifledger.app.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable

@Composable
fun NotifLedgerNavGraph(navController: NavHostController) {
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val fastSpatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<IntOffset>()
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val fastEffectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    NavHost(
        navController = navController,
        startDestination = Screen.Main.route,
        // Spatial specs move the screen, effects specs fade it: the Material
        // motion guidance keeps opacity off the underdamped spatial springs.
        enterTransition = {
            slideInHorizontally(spatialSpec) { it / 8 } + fadeIn(effectsSpec)
        },
        exitTransition = { fadeOut(fastEffectsSpec) },
        popEnterTransition = { fadeIn(fastEffectsSpec) },
        popExitTransition = {
            slideOutHorizontally(fastSpatialSpec) { it / 8 } + fadeOut(fastEffectsSpec)
        },
    ) {
        composable(Screen.Main.route) { MainDestination(navController) }
        composable(Screen.QuickAdd.route) { QuickAddDestination(navController) }
        composable(Screen.Logs.route) { LogsDestination(navController) }
        composable(Screen.RawJournal.route) { RawJournalDestination(navController) }
        composable(Screen.CategorizationRules.route) { CategorizationRulesDestination(navController) }
        composable(Screen.NotificationSources.route) { NotificationSourcesDestination(navController) }
        composable(Screen.Settings.route) { SettingsDestination(navController) }
        composable(Screen.Statistics.route) { StatisticsDestination(navController) }
        composable(Screen.CategoryIcons.route) { CategoryIconsDestination(navController) }
    }
}

@Composable
private fun MainDestination(navController: NavHostController) {
    val viewModel: MainViewModel = viewModel()
    MainScreen(
        viewModel = viewModel,
        navController = navController,
        onNavigateToQuickAdd = { navController.navigate(Screen.QuickAdd.route) },
        onNavigateToNotificationSources = { navController.navigate(Screen.NotificationSources.route) },
        onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
    )
}

@Composable
private fun QuickAddDestination(navController: NavHostController) {
    val viewModel: QuickAddViewModel = viewModel()
    QuickAddScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
}

@Composable
private fun LogsDestination(navController: NavHostController) {
    val viewModel: LogsViewModel = viewModel()
    LogsScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
}

@Composable
private fun RawJournalDestination(navController: NavHostController) {
    val viewModel: RawJournalViewModel = viewModel()
    RawJournalScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
}

@Composable
private fun CategorizationRulesDestination(navController: NavHostController) {
    val viewModel: CategorizationRulesViewModel = viewModel()
    CategorizationRulesScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
}

@Composable
private fun NotificationSourcesDestination(navController: NavHostController) {
    val viewModel: NotificationSourcesViewModel = viewModel()
    NotificationSourcesScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
}

@Composable
private fun SettingsDestination(navController: NavHostController) {
    val viewModel: SettingsViewModel = viewModel()
    SettingsScreen(
        viewModel = viewModel,
        onBack = { navController.popBackStack() },
        onNavigateToSources = { navController.navigate(Screen.NotificationSources.route) },
        onNavigateToLogs = { navController.navigate(Screen.Logs.route) },
    )
}

@Composable
private fun CategoryIconsDestination(navController: NavHostController) {
    val viewModel: CategoryIconsViewModel = viewModel()
    CategoryIconsScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
}

@Composable
private fun StatisticsDestination(navController: NavHostController) {
    val mainEntry = remember(navController) { navController.getBackStackEntry(Screen.Main.route) }
    val statisticsViewModel: StatisticsViewModel = viewModel()
    val mainViewModel: MainViewModel = viewModel(mainEntry)
    StatisticsScreen(
        viewModel = statisticsViewModel,
        onBack = { navController.popBackStack() },
        onCategoryClick = { account, label ->
            mainViewModel.showCategoryFilter(account, label)
            navController.popBackStack()
        },
    )
}
