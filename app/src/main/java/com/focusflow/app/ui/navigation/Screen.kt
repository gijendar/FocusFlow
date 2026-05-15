package com.focusflow.app.ui.navigation

sealed class Screen(val route: String) {
    object Onboarding  : Screen("onboarding")
    object Dashboard   : Screen("dashboard")
    object Focus       : Screen("focus")
    object Analytics   : Screen("analytics")
    object Goals       : Screen("goals")
    object Rewards     : Screen("rewards")
    object Settings    : Screen("settings")
    object AppSelector : Screen("app_selector")
}
