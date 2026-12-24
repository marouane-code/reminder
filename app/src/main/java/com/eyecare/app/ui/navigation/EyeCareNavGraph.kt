package com.eyecare.app.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.eyecare.app.di.AppContainer
import com.eyecare.app.ui.screens.agenda.AgendaScreen
import com.eyecare.app.ui.screens.agenda.AgendaViewModel
import com.eyecare.app.ui.screens.calendar.CalendarScreen
import com.eyecare.app.ui.screens.calendar.CalendarViewModel
import com.eyecare.app.ui.screens.dashboard.DashboardScreen
import com.eyecare.app.ui.screens.dashboard.DashboardViewModel
import com.eyecare.app.ui.screens.details.MedicationDetailsScreen
import com.eyecare.app.ui.screens.details.MedicationDetailsViewModel
import com.eyecare.app.ui.screens.history.HistoryScreen
import com.eyecare.app.ui.screens.history.HistoryViewModel
import com.eyecare.app.ui.screens.medicationform.MedicationFormScreen
import com.eyecare.app.ui.screens.medicationform.MedicationFormViewModel
import com.eyecare.app.ui.screens.settings.SettingsScreen
import com.eyecare.app.ui.screens.settings.SettingsViewModel
import com.eyecare.app.ui.screens.statistics.StatisticsScreen
import com.eyecare.app.ui.screens.statistics.StatisticsViewModel

import com.eyecare.app.ui.localization.strings

@Composable
fun EyeCareNavGraph(
    container: AppContainer,
    initialMedicationId: String? = null,
    onConsumeInitialMedication: () -> Unit = {},
    navController: NavHostController = rememberNavController()
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute in bottomNavItems.map { it.route }
    val appStrings = strings

    LaunchedEffect(initialMedicationId) {
        if (!initialMedicationId.isNullOrBlank()) {
            navController.navigate(Screen.MedicationDetails.createRoute(initialMedicationId))
            onConsumeInitialMedication()
        }
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                Column {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        bottomNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            val labelText = when (item.route) {
                                Screen.Dashboard.route -> appStrings.navHome
                                Screen.Agenda.route -> appStrings.navAgenda
                                Screen.Calendar.route -> appStrings.navCalendar
                                Screen.Statistics.route -> appStrings.navStats
                                Screen.Settings.route -> appStrings.navSettings
                                else -> item.label
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = { Icon(item.icon, contentDescription = labelText) },
                                label = { Text(labelText) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = if (showBottomBar) innerPadding.calculateBottomPadding() else 0.dp)
        ) {
            NavHost(
                navController = navController,
                startDestination = Screen.Dashboard.route,
                enterTransition = { fadeIn(tween(180)) },
                exitTransition = { fadeOut(tween(180)) }
            ) {
                composable(Screen.Dashboard.route) {
                    val vm: DashboardViewModel = viewModel(
                        factory = DashboardViewModel.Factory(
                            container.medicationRepository,
                            container.settingsRepository
                        )
                    )
                    DashboardScreen(
                        viewModel = vm,
                        onAddMedication = { navController.navigate(Screen.AddMedication.route) },
                        onOpenMedication = { id ->
                            navController.navigate(Screen.MedicationDetails.createRoute(id))
                        },
                        onOpenAgenda = { navigateTopLevel(Screen.Calendar.route) },
                        onOpenHistory = { navController.navigate(Screen.History.route) }
                    )
                }

                composable(Screen.Agenda.route) {
                    val vm: AgendaViewModel = viewModel(
                        factory = AgendaViewModel.Factory(
                            container.medicationRepository,
                            container.settingsRepository
                        )
                    )
                    AgendaScreen(
                        viewModel = vm,
                        onAddMedication = { navController.navigate(Screen.AddMedication.route) },
                        onOpenMedication = { id ->
                            navController.navigate(Screen.MedicationDetails.createRoute(id))
                        }
                    )
                }

                composable(Screen.Calendar.route) {
                    val vm: CalendarViewModel = viewModel(
                        factory = CalendarViewModel.Factory(
                            container.medicationRepository,
                            container.settingsRepository
                        )
                    )
                    CalendarScreen(
                        viewModel = vm,
                        onOpenMedication = { id ->
                            navController.navigate(Screen.MedicationDetails.createRoute(id))
                        }
                    )
                }

                composable(Screen.Statistics.route) {
                    val vm: StatisticsViewModel = viewModel(
                        factory = StatisticsViewModel.Factory(container.medicationRepository)
                    )
                    StatisticsScreen(
                        viewModel = vm,
                        onOpenHistory = { navController.navigate(Screen.History.route) },
                        onOpenMedication = { id ->
                            navController.navigate(Screen.MedicationDetails.createRoute(id))
                        }
                    )
                }

                composable(Screen.Settings.route) {
                    val vm: SettingsViewModel = viewModel(
                        factory = SettingsViewModel.Factory(container)
                    )
                    SettingsScreen(
                        viewModel = vm,
                        onOpenHistory = { navController.navigate(Screen.History.route) }
                    )
                }

                composable(Screen.History.route) {
                    val vm: HistoryViewModel = viewModel(
                        factory = HistoryViewModel.Factory(
                            container.medicationRepository,
                            container.settingsRepository
                        )
                    )
                    HistoryScreen(
                        viewModel = vm,
                        onBack = { navController.popBackStack() },
                        onOpenMedication = { id ->
                            navController.navigate(Screen.MedicationDetails.createRoute(id))
                        }
                    )
                }

                composable(Screen.AddMedication.route) {
                    val vm: MedicationFormViewModel = viewModel(
                        factory = MedicationFormViewModel.Factory(
                            editingMedicationId = null,
                            medicationRepository = container.medicationRepository,
                            settingsRepository = container.settingsRepository,
                            imageStorageManager = container.imageStorageManager
                        )
                    )
                    MedicationFormScreen(
                        viewModel = vm,
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }

                composable(
                    route = Screen.EditMedication.route,
                    arguments = listOf(navArgument("medicationId") { type = NavType.StringType })
                ) { entry ->
                    val medId = entry.arguments?.getString("medicationId")
                    val vm: MedicationFormViewModel = viewModel(
                        factory = MedicationFormViewModel.Factory(
                            editingMedicationId = medId,
                            medicationRepository = container.medicationRepository,
                            settingsRepository = container.settingsRepository,
                            imageStorageManager = container.imageStorageManager
                        )
                    )
                    MedicationFormScreen(
                        viewModel = vm,
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }

                composable(
                    route = Screen.MedicationDetails.route,
                    arguments = listOf(navArgument("medicationId") { type = NavType.StringType })
                ) { entry ->
                    val medId = entry.arguments?.getString("medicationId").orEmpty()
                    val vm: MedicationDetailsViewModel = viewModel(
                        factory = MedicationDetailsViewModel.Factory(
                            medicationId = medId,
                            medicationRepository = container.medicationRepository,
                            settingsRepository = container.settingsRepository
                        )
                    )
                    MedicationDetailsScreen(
                        viewModel = vm,
                        onBack = { navController.popBackStack() },
                        onEdit = { id ->
                            navController.navigate(Screen.EditMedication.createRoute(id))
                        }
                    )
                }
            }
        }
    }
}
