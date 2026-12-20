package com.eyecare.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.InsertChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String) {
    data object Dashboard : Screen("dashboard")
    data object Agenda : Screen("agenda")
    data object Calendar : Screen("calendar")
    data object Statistics : Screen("statistics")
    data object Settings : Screen("settings")
    data object History : Screen("history")
    data object AddMedication : Screen("medication/add")
    data object EditMedication : Screen("medication/edit/{medicationId}") {
        fun createRoute(medicationId: String): String = "medication/edit/$medicationId"
    }
    data object MedicationDetails : Screen("medication/details/{medicationId}") {
        fun createRoute(medicationId: String): String = "medication/details/$medicationId"
    }
}

data class BottomNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

val bottomNavItems: List<BottomNavItem> = listOf(
    BottomNavItem(Screen.Dashboard.route, "Home", Icons.Rounded.Dashboard),
    BottomNavItem(Screen.Agenda.route, "Agenda", Icons.Rounded.EventNote),
    BottomNavItem(Screen.Calendar.route, "Calendar", Icons.Rounded.CalendarMonth),
    BottomNavItem(Screen.Statistics.route, "Stats", Icons.Rounded.InsertChart),
    BottomNavItem(Screen.Settings.route, "Settings", Icons.Rounded.Settings)
)
