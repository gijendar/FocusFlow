package com.focusflow.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.focusflow.app.data.datastore.UserPreferencesDataStore
import com.focusflow.app.ui.navigation.NavGraph
import com.focusflow.app.ui.navigation.Screen
import com.focusflow.app.ui.theme.FocusFlowTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var prefs: UserPreferencesDataStore

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        var keepSplash = true
        splash.setKeepOnScreenCondition { keepSplash }

        val initial = runBlocking { prefs.flow.first() }
        val start   = if (!initial.isOnboardingComplete) Screen.Onboarding.route else Screen.Dashboard.route
        keepSplash  = false

        setContent {
            val p by prefs.flow.collectAsStateWithLifecycle(initialValue = initial)
            FocusFlowTheme(darkTheme = p.isDarkMode) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    NavGraph(navController = rememberNavController(), start = start)
                }
            }
        }
    }
}
