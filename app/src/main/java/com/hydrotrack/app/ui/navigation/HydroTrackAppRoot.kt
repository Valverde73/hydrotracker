package com.hydrotrack.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hydrotrack.app.AppContainer
import com.hydrotrack.app.ui.history.HistoryScreen
import com.hydrotrack.app.ui.history.HistoryViewModel
import com.hydrotrack.app.ui.home.HomeScreen
import com.hydrotrack.app.ui.home.HomeViewModel
import com.hydrotrack.app.ui.onboarding.OnboardingScreen
import com.hydrotrack.app.ui.onboarding.OnboardingViewModel
import com.hydrotrack.app.ui.settings.SettingsScreen
import com.hydrotrack.app.ui.settings.SettingsViewModel
import com.hydrotrack.app.ui.settings.WidgetCustomizationScreen
import com.hydrotrack.app.ui.settings.WidgetCustomizationViewModel

private enum class TopLevelDestination(
    val label: String,
    val icon: ImageVector
) {
    HOME("Hoy", Icons.Rounded.WaterDrop),
    HISTORY("Histórico", Icons.Rounded.BarChart),
    SETTINGS("Ajustes", Icons.Rounded.Settings)
}

@Composable
fun HydroTrackAppRoot(
    appContainer: AppContainer,
    modifier: Modifier = Modifier
) {
    val onboardingStatus by remember(appContainer) {
        appContainer.repository.userPreferencesFlow
    }.collectAsStateWithLifecycle(initialValue = null)

    val currentPrefs = onboardingStatus
    if (currentPrefs == null) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    if (!currentPrefs.isOnboardingCompleted) {
        val onboardingViewModel: OnboardingViewModel = viewModel(
            factory = OnboardingViewModel.factory(
                repository = appContainer.repository,
                calculateDailyGoal = appContainer.calculateDailyGoalUseCase
            )
        )
        OnboardingScreen(
            viewModel = onboardingViewModel,
            modifier = modifier
        )
        return
    }

    var selectedDestination by rememberSaveable { mutableStateOf(TopLevelDestination.HOME) }
    var showWidgetCustomization by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.factory(appContainer.repository)
    )
    val historyViewModel: HistoryViewModel = viewModel(
        factory = HistoryViewModel.factory(appContainer.repository)
    )
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.factory(
            repository = appContainer.repository,
            calculateDailyGoal = appContainer.calculateDailyGoalUseCase,
            onSyncReminderSchedule = appContainer::syncReminderSchedule,
            onSendTestNotification = appContainer::sendTestNotification,
            gitHubReleaseClient = appContainer.gitHubReleaseClient,
            resolveApkDestinationFile = appContainer::updateApkDestinationFile
        )
    )
    val widgetCustomizationViewModel: WidgetCustomizationViewModel = viewModel(
        factory = WidgetCustomizationViewModel.factory(
            repository = appContainer.repository,
            onForceWidgetRefresh = appContainer::refreshAllWidgets
        )
    )

    if (selectedDestination == TopLevelDestination.SETTINGS && showWidgetCustomization) {
        WidgetCustomizationScreen(
            viewModel = widgetCustomizationViewModel,
            onNavigateBack = { showWidgetCustomization = false },
            modifier = modifier
        )
        return
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight(),
                    windowInsets = WindowInsets.safeDrawing
                ) {
                    TopLevelDestination.entries.forEach { destination ->
                        NavigationRailItem(
                            selected = selectedDestination == destination,
                            onClick = {
                                selectedDestination = destination
                                if (destination != TopLevelDestination.SETTINGS) {
                                    showWidgetCustomization = false
                                }
                            },
                            icon = { Icon(destination.icon, contentDescription = destination.label) },
                            label = { Text(destination.label) }
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar {
                            TopLevelDestination.entries.forEach { destination ->
                                NavigationBarItem(
                                    selected = selectedDestination == destination,
                                    onClick = {
                                        selectedDestination = destination
                                        if (destination != TopLevelDestination.SETTINGS) {
                                            showWidgetCustomization = false
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = destination.icon,
                                            contentDescription = destination.label
                                        )
                                    },
                                    label = { Text(destination.label) }
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                when (selectedDestination) {
                    TopLevelDestination.HOME -> HomeScreen(
                        viewModel = homeViewModel,
                        snackbarHostState = snackbarHostState,
                        contentPadding = innerPadding
                    )

                    TopLevelDestination.HISTORY -> HistoryScreen(
                        viewModel = historyViewModel,
                        contentPadding = innerPadding
                    )

                    TopLevelDestination.SETTINGS -> SettingsScreen(
                        viewModel = settingsViewModel,
                        snackbarHostState = snackbarHostState,
                        contentPadding = innerPadding,
                        onOpenWidgetCustomization = { showWidgetCustomization = true }
                    )
                }
            }
        }
    }
}
