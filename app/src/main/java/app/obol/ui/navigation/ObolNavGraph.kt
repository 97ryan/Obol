package app.obol.ui.navigation

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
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
    TopLevelTab(ObolRoutes.PERIODIC, "Recurring", Icons.Rounded.AutoMode),
    TopLevelTab(ObolRoutes.SETTINGS, "Settings", Icons.Rounded.Settings)
)

private val tabIndexMap: Map<String, Int> = topLevelTabs
    .mapIndexed { index, tab -> tab.route to index }
    .toMap()

@Composable
fun ObolApp(
    container: AppContainer,
    preferences: UserPreferences
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val haptics = LocalHapticFeedback.current
    val tapCounts = remember { mutableStateMapOf<String, Int>() }

    val startDestination = remember {
        if (preferences.hasCompletedOnboarding) {
            ObolRoutes.OVERVIEW
        } else {
            ObolRoutes.ONBOARDING
        }
    }

    val showBottomBar = currentRoute in tabIndexMap

    val navigateToTab: (String) -> Unit = { route ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        tapCounts[route] = (tapCounts[route] ?: 0) + 1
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
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTab(tab.route) },
                            icon = {
                                AnimatedNavTabIcon(
                                    route = tab.route,
                                    icon = tab.icon,
                                    label = tab.label,
                                    selected = selected,
                                    tapCount = tapCounts[tab.route] ?: 0
                                )
                            },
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
                enterTransition = {
                    val fromIdx = tabIndexMap[initialState.destination.route]
                    val toIdx = tabIndexMap[targetState.destination.route]
                    when {
                        fromIdx != null && toIdx != null && fromIdx != toIdx -> {
                            val dir = if (toIdx > fromIdx) 1 else -1
                            slideInHorizontally(tween(240)) { it / 10 * dir } + fadeIn(tween(220))
                        }
                        toIdx == null -> {
                            slideInHorizontally(tween(260)) { it / 6 } + fadeIn(tween(220))
                        }
                        else -> fadeIn(tween(220))
                    }
                },
                exitTransition = {
                    val fromIdx = tabIndexMap[initialState.destination.route]
                    val toIdx = tabIndexMap[targetState.destination.route]
                    when {
                        fromIdx != null && toIdx != null && fromIdx != toIdx -> {
                            val dir = if (toIdx > fromIdx) -1 else 1
                            slideOutHorizontally(tween(200)) { it / 10 * dir } + fadeOut(tween(180))
                        }
                        toIdx == null -> {
                            slideOutHorizontally(tween(220)) { -it / 12 } + fadeOut(tween(180))
                        }
                        else -> fadeOut(tween(180))
                    }
                },
                popEnterTransition = {
                    slideInHorizontally(tween(240)) { -it / 10 } + fadeIn(tween(220))
                },
                popExitTransition = {
                    slideOutHorizontally(tween(240)) { it / 6 } + fadeOut(tween(180))
                }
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
                                preferencesRepository = container.preferencesRepository,
                                selectedMonthStore = container.selectedMonthStore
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
                                preferencesRepository = container.preferencesRepository,
                                selectedMonthStore = container.selectedMonthStore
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

@Composable
private fun AnimatedNavTabIcon(
    route: String,
    icon: ImageVector,
    label: String,
    selected: Boolean,
    tapCount: Int
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.15f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "NavIconScale"
    )

    val targetRotation = when (route) {
        ObolRoutes.OVERVIEW -> if (selected) 18f else 0f
        ObolRoutes.PERIODIC -> tapCount * 180f
        ObolRoutes.SETTINGS -> tapCount * 60f
        else -> 0f
    }
    val rotation by animateFloatAsState(
        targetValue = targetRotation,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "NavIconRotation"
    )

    val offsetY by animateDpAsState(
        targetValue = if (route == ObolRoutes.LEDGER && selected) (-2.5).dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "NavIconOffsetY"
    )

    Icon(
        imageVector = icon,
        contentDescription = label,
        modifier = Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            rotationZ = rotation
            translationY = offsetY.toPx()
        }
    )
}
