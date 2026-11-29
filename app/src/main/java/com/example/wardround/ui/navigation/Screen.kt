package com.example.wardround.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Recording : Screen("recording")
    data object RoundReview : Screen("round_review/{roundRecordId}") {
        fun createRoute(roundRecordId: Long) = "round_review/$roundRecordId"
    }
    data object PatientTimeline : Screen("patient/{patientId}") {
        fun createRoute(patientId: Long) = "patient/$patientId"
    }
    data object RecordEdit : Screen("record_edit/{medicalRecordId}") {
        fun createRoute(medicalRecordId: Long) = "record_edit/$medicalRecordId"
    }
    data object Calendar : Screen("calendar")
    data object ConflictList : Screen("conflict_list")
    data object ConflictDetail : Screen("conflict_detail/{eventId}") {
        fun createRoute(eventId: Long) = "conflict_detail/$eventId"
    }
    data object Settings : Screen("settings")
    data object TemplateManager : Screen("template_manager")
}

data class BottomNavItem(
    val screen: Screen,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

val bottomNavItems = listOf(
    BottomNavItem(Screen.Home, "今日查房", Icons.Filled.Home, Icons.Outlined.Home),
    BottomNavItem(Screen.Calendar, "按日期", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    BottomNavItem(Screen.ConflictList, "冲突事件", Icons.Filled.Warning, Icons.Outlined.Warning),
    BottomNavItem(Screen.Settings, "设置", Icons.Filled.Settings, Icons.Outlined.Settings)
)