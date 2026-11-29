package com.example.wardround.ui.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.wardround.ui.calendar.CalendarScreen
import com.example.wardround.ui.conflict.ConflictDetailScreen
import com.example.wardround.ui.conflict.ConflictListScreen
import com.example.wardround.ui.home.HomeScreen
import com.example.wardround.ui.patient.PatientTimelineScreen
import com.example.wardround.ui.record.RecordEditScreen
import com.example.wardround.ui.recording.RecordingScreen
import com.example.wardround.ui.roundreview.RoundReviewScreen
import com.example.wardround.ui.settings.SettingsScreen
import com.example.wardround.ui.template.TemplateManagerScreen

private const val ANIM_DURATION = 300
private val enterTransition: AnimatedContentTransitionScope<*>.() -> EnterTransition = {
    fadeIn(tween(ANIM_DURATION)) + slideInHorizontally(tween(ANIM_DURATION)) { it / 4 }
}
private val exitTransition: AnimatedContentTransitionScope<*>.() -> ExitTransition = {
    fadeOut(tween(ANIM_DURATION)) + slideOutHorizontally(tween(ANIM_DURATION)) { -it / 4 }
}
private val popEnterTransition: AnimatedContentTransitionScope<*>.() -> EnterTransition = {
    fadeIn(tween(ANIM_DURATION)) + slideInHorizontally(tween(ANIM_DURATION)) { -it / 4 }
}
private val popExitTransition: AnimatedContentTransitionScope<*>.() -> ExitTransition = {
    fadeOut(tween(ANIM_DURATION)) + slideOutHorizontally(tween(ANIM_DURATION)) { it / 4 }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WardRoundNavHost() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val bottomBarScreens = bottomNavItems.map { it.screen.route }
    val showBottomBar = currentDestination?.route in bottomBarScreens

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomNavItems.forEach { item ->
                        val selected = currentDestination?.hierarchy?.any { it.route == item.screen.route } == true
                        NavigationBarItem(
                            icon = {
                                Icon(
                                    if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label
                                )
                            },
                            label = { Text(item.label) },
                            selected = selected,
                            onClick = {
                                val target = item.screen.route
                                if (navController.currentDestination?.route != target) {
                                    if (target == Screen.Home.route) {
                                    // 直接弹回首页，避免 restoreState 把“按日期”状态又带回来
                                    val popped = navController.popBackStack(
                                        Screen.Home.route,
                                        inclusive = false
                                    )
                                    if (!popped) {
                                        navController.navigate(Screen.Home.route) {
                                            launchSingleTop = true
                                        }
                                    }
                                    } else {
                                        navController.navigate(target) {
                                            popUpTo(Screen.Home.route) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(
                Screen.Home.route,
                enterTransition = enterTransition,
                exitTransition = exitTransition,
                popEnterTransition = popEnterTransition,
                popExitTransition = popExitTransition
            ) {
                HomeScreen(
                    onStartRecording = { navController.navigate(Screen.Recording.route) },
                    onPatientClick = { patientId ->
                        navController.navigate(Screen.PatientTimeline.createRoute(patientId))
                    }
                )
            }

            composable(
                Screen.Recording.route,
                enterTransition = enterTransition,
                exitTransition = exitTransition,
                popEnterTransition = popEnterTransition,
                popExitTransition = popExitTransition
            ) {
                RecordingScreen(
                    onRecordingEnded = { roundRecordId ->
                        navController.navigate(Screen.RoundReview.createRoute(roundRecordId)) {
                            popUpTo(Screen.Home.route)
                        }
                    },
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(
                Screen.RoundReview.route,
                enterTransition = enterTransition,
                exitTransition = exitTransition,
                popEnterTransition = popEnterTransition,
                popExitTransition = popExitTransition,
                arguments = listOf(navArgument("roundRecordId") { type = NavType.LongType })
            ) { backStackEntry ->
                val roundRecordId = backStackEntry.arguments?.getLong("roundRecordId") ?: return@composable
                RoundReviewScreen(
                    roundRecordId = roundRecordId,
                    onPatientClick = { patientId ->
                        navController.navigate(Screen.PatientTimeline.createRoute(patientId))
                    },
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToCalendar = {
                        navController.navigate(Screen.Calendar.route) {
                            popUpTo(Screen.Home.route)
                        }
                    },
                    onNavigateToTemplates = {
                        navController.navigate(Screen.TemplateManager.route)
                    }
                )
            }

            composable(
                Screen.PatientTimeline.route,
                enterTransition = enterTransition,
                exitTransition = exitTransition,
                popEnterTransition = popEnterTransition,
                popExitTransition = popExitTransition,
                arguments = listOf(navArgument("patientId") { type = NavType.LongType })
            ) { backStackEntry ->
                val patientId = backStackEntry.arguments?.getLong("patientId") ?: return@composable
                PatientTimelineScreen(
                    patientId = patientId,
                    onRecordClick = { medicalRecordId ->
                        navController.navigate(Screen.RecordEdit.createRoute(medicalRecordId))
                    },
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(
                Screen.RecordEdit.route,
                enterTransition = enterTransition,
                exitTransition = exitTransition,
                popEnterTransition = popEnterTransition,
                popExitTransition = popExitTransition,
                arguments = listOf(navArgument("medicalRecordId") { type = NavType.LongType })
            ) { backStackEntry ->
                val medicalRecordId = backStackEntry.arguments?.getLong("medicalRecordId") ?: return@composable
                RecordEditScreen(
                    medicalRecordId = medicalRecordId,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(
                Screen.Calendar.route,
                enterTransition = enterTransition,
                exitTransition = exitTransition,
                popEnterTransition = popEnterTransition,
                popExitTransition = popExitTransition
            ) {
                CalendarScreen(
                    onPatientClick = { patientId ->
                        navController.navigate(Screen.PatientTimeline.createRoute(patientId))
                    },
                    onRoundClick = { roundRecordId ->
                        navController.navigate(Screen.RoundReview.createRoute(roundRecordId))
                    }
                )
            }

            composable(
                Screen.ConflictList.route,
                enterTransition = enterTransition,
                exitTransition = exitTransition,
                popEnterTransition = popEnterTransition,
                popExitTransition = popExitTransition
            ) {
                ConflictListScreen(
                    onEventClick = { eventId ->
                        navController.navigate(Screen.ConflictDetail.createRoute(eventId))
                    }
                )
            }

            composable(
                Screen.ConflictDetail.route,
                enterTransition = enterTransition,
                exitTransition = exitTransition,
                popEnterTransition = popEnterTransition,
                popExitTransition = popExitTransition,
                arguments = listOf(navArgument("eventId") { type = NavType.LongType })
            ) { backStackEntry ->
                val eventId = backStackEntry.arguments?.getLong("eventId") ?: return@composable
                ConflictDetailScreen(
                    eventId = eventId,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(
                Screen.Settings.route,
                enterTransition = enterTransition,
                exitTransition = exitTransition,
                popEnterTransition = popEnterTransition,
                popExitTransition = popExitTransition
            ) {
                SettingsScreen(
                    onNavigateToTemplates = {
                        navController.navigate(Screen.TemplateManager.route)
                    }
                )
            }

            composable(
                Screen.TemplateManager.route,
                enterTransition = enterTransition,
                exitTransition = exitTransition,
                popEnterTransition = popEnterTransition,
                popExitTransition = popExitTransition
            ) {
                TemplateManagerScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}