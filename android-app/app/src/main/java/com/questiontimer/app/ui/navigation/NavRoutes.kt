package com.questiontimer.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class NavRoute(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    Dashboard("dashboard", "Dashboard", Icons.Rounded.Dashboard),
    History("history", "History", Icons.Rounded.History),
    Statistics("statistics", "Stats", Icons.Rounded.BarChart),
    Settings("settings", "Settings", Icons.Rounded.Settings)
}
