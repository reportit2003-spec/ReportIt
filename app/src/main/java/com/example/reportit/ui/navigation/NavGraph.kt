package com.example.reportit.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.reportit.ReportItApplication
import com.example.reportit.ui.components.OfflineBanner
import com.example.reportit.ui.screens.*

@Composable
fun ReportItNavGraph(navController: NavHostController) {
    val app = LocalContext.current.applicationContext as ReportItApplication
    val isOnline by app.networkMonitor.isOnline.collectAsState(initial = true)

    Column(Modifier.fillMaxSize()) {
        OfflineBanner(isOnline = isOnline)

        NavHost(
            navController = navController,
            startDestination = Screen.Splash.route,
            modifier = Modifier.weight(1f)
        ) {
            composable(Screen.Splash.route) {
                SplashScreen(
                    onNavigateToAuth = {
                        navController.navigate(Screen.Auth.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    },
                    onNavigateToHome = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(Screen.Auth.route) {
                AuthScreen(
                    onNavigateToHome = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Auth.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(Screen.Home.route) {
                HomeScreen(
                    onNavigateToSubmit = { complaintId ->
                        navController.navigate(Screen.SubmitComplaint.createRoute(complaintId))
                    },
                    onNavigateToSettings = {
                        navController.navigate(Screen.Settings.route)
                    }
                )
            }

            composable(
                route = Screen.SubmitComplaint.route,
                arguments = listOf(
                    navArgument("complaintId") {
                        type = NavType.StringType
                        defaultValue = "new"
                    }
                )
            ) { backStackEntry ->
                val complaintId = backStackEntry.arguments?.getString("complaintId") ?: "new"
                SubmitComplaintScreen(
                    complaintId = complaintId,
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable(Screen.Settings.route) {
                SettingsScreen(
                    onNavigateToAuth = {
                        navController.navigate(Screen.Auth.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}