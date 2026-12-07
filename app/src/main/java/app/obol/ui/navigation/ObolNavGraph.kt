package app.obol.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.obol.di.AppContainer
import app.obol.di.obolViewModelFactory
import app.obol.domain.model.UserPreferences
import app.obol.ui.screens.categories.CategoriesScreen
import app.obol.ui.screens.categories.CategoriesViewModel
import app.obol.ui.screens.changelog.ChangelogScreen
import app.obol.ui.screens.onboarding.OnboardingScreen
import app.obol.ui.screens.overview.OverviewScreen
import app.obol.ui.screens.overview.OverviewViewModel
import app.obol.ui.screens.periodic.PeriodicScreen
import app.obol.ui.screens.periodic.PeriodicViewModel
import app.obol.ui.screens.settings.SettingsScreen
import app.obol.ui.screens.settings.SettingsViewModel
import app.obol.ui.screens.transactions.TransactionsScreen
import app.obol.ui.screens.transactions.TransactionsViewModel

object ObolRoutes {
    const val ONBOARDING = "onboarding"
    const val OVERVIEW = "overview"
    const val LEDGER = "transactions"
    const val PERIODIC = "periodic"
    const val SETTINGS = "settings"
    const val CATEGORIES = "categories"
    const val CHANGELOG = "changelog"
}

private data class TopLevelTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val topLevelTabs = listOf(
    TopLevelTab(ObolRoutes.OVERVIEW, "Overview", Icons.Rounded.DonutLarge),
    TopLevelTab(ObolRoutes.LEDGER, "Ledger", Icons.AutoMirrored.Rounded.ReceiptLong),
    TopLevelTab(ObolRoutes.PERIODIC, "Periodic", Icons.Rounded.AutoMode),
    TopLevelTab(ObolRoutes.SETTINGS, "Settings", Icons.Rounded.Settings)
)

@Composable
fun ObolApp(
    container: AppContainer,
    preferences: UserPreferences
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val startDestination = remember {
        if (preferences.hasCompletedOnboarding) {
            ObolRoutes.OVERVIEW
        } else {
            ObolRoutes.ONBOARDING
        }
    }

    val showBottomBar = currentRoute in topLevelTabs.map { it.route }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(ObolRoutes.OVERVIEW) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    topLevelTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { navigateToTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        val bottomPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding())
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottomPadding)
                .consumeWindowInsets(bottomPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = startDestination,
                enterTransition = { fadeIn() },
                exitTransition = { fadeOut() }
            ) {
                composable(ObolRoutes.ONBOARDING) {
                    OnboardingScreen(
                        initialCurrencyCode = preferences.currencyCode,
                        preferencesRepository = container.preferencesRepository,
                        onCompleted = {
                            navController.navigate(ObolRoutes.OVERVIEW) {
                                popUpTo(ObolRoutes.ONBOARDING) { inclusive = true }
                            }
                        }
                    )
                }

                composable(ObolRoutes.OVERVIEW) {
                    val vm: OverviewViewModel = viewModel(
                        factory = obolViewModelFactory {
                            OverviewViewModel(
                                repository = container.repository,
                                preferencesRepository = container.preferencesRepository
                            )
                        }
                    )
                    OverviewScreen(
                        viewModel = vm,
                        onNavigateToLedger = { navigateToTab(ObolRoutes.LEDGER) },
                        onNavigateToPeriodic = { navigateToTab(ObolRoutes.PERIODIC) }
                    )
                }

                composable(ObolRoutes.LEDGER) {
                    val vm: TransactionsViewModel = viewModel(
                        factory = obolViewModelFactory {
                            TransactionsViewModel(
                                repository = container.repository,
                                preferencesRepository = container.preferencesRepository
                            )
                        }
                    )
                    TransactionsScreen(viewModel = vm)
                }

                composable(ObolRoutes.PERIODIC) {
                    val vm: PeriodicViewModel = viewModel(
                        factory = obolViewModelFactory {
                            PeriodicViewModel(
                                repository = container.repository,
                                preferencesRepository = container.preferencesRepository
                            )
                        }
                    )
                    PeriodicScreen(viewModel = vm)
                }

                composable(ObolRoutes.SETTINGS) {
                    val vm: SettingsViewModel = viewModel(
                        factory = obolViewModelFactory {
                            SettingsViewModel(
                                preferencesRepository = container.preferencesRepository,
                                portabilityManager = container.dataPortabilityManager
                            )
                        }
                    )
                    SettingsScreen(
                        viewModel = vm,
                        onNavigateToCategories = { navController.navigate(ObolRoutes.CATEGORIES) },
                        onNavigateToChangelog = { navController.navigate(ObolRoutes.CHANGELOG) }
                    )
                }

                composable(ObolRoutes.CATEGORIES) {
                    val vm: CategoriesViewModel = viewModel(
                        factory = obolViewModelFactory {
                            CategoriesViewModel(repository = container.repository)
                        }
                    )
                    CategoriesScreen(
                        viewModel = vm,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(ObolRoutes.CHANGELOG) {
                    ChangelogScreen(
                        changelogLoader = container.changelogLoader,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
