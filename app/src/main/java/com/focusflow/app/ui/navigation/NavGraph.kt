package com.focusflow.app.ui.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.navigation.*
import androidx.navigation.compose.*
import com.focusflow.app.ui.screens.analytics.AnalyticsScreen
import com.focusflow.app.ui.screens.dashboard.DashboardScreen
import com.focusflow.app.ui.screens.focus.FocusScreen
import com.focusflow.app.ui.screens.goals.GoalsScreen
import com.focusflow.app.ui.screens.onboarding.OnboardingScreen
import com.focusflow.app.ui.screens.rewards.RewardsScreen
import com.focusflow.app.ui.screens.settings.SettingsScreen
import com.focusflow.app.ui.screens.focus.AppSelectorScreen

@Composable
fun NavGraph(navController: NavHostController, start: String) {
    NavHost(
        navController = navController,
        startDestination = start,
        enterTransition  = { slideInHorizontally(tween(300), { it }) + fadeIn(tween(300)) },
        exitTransition   = { slideOutHorizontally(tween(300), { -it }) + fadeOut(tween(300)) },
        popEnterTransition  = { slideInHorizontally(tween(300), { -it }) + fadeIn(tween(300)) },
        popExitTransition   = { slideOutHorizontally(tween(300), { it }) + fadeOut(tween(300)) }
    ) {
        composable(Screen.Onboarding.route) {
            OnboardingScreen {
                navController.navigate(Screen.Dashboard.route) {
                    popUpTo(Screen.Onboarding.route) { inclusive = true }
                }
            }
        }
        composable(Screen.Dashboard.route) {
            DashboardScreen(
                onFocus     = { navController.navigate(Screen.Focus.route) },
                onAnalytics = { navController.navigate(Screen.Analytics.route) },
                onGoals     = { navController.navigate(Screen.Goals.route) },
                onRewards   = { navController.navigate(Screen.Rewards.route) },
                onSettings  = { navController.navigate(Screen.Settings.route) }
            )
        }
        composable(Screen.Focus.route) {
            FocusScreen(
                onBack        = { navController.popBackStack() },
                onAppSelector = { navController.navigate(Screen.AppSelector.route) }
            )
        }
        composable(Screen.AppSelector.route) {
            AppSelectorScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Analytics.route) { AnalyticsScreen { navController.popBackStack() } }
        composable(Screen.Goals.route)     { GoalsScreen     { navController.popBackStack() } }
        composable(Screen.Rewards.route)   { RewardsScreen   { navController.popBackStack() } }
        composable(Screen.Settings.route)  { SettingsScreen  { navController.popBackStack() } }
    }
}
