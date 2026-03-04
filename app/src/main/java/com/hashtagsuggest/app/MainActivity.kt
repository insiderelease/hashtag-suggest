package com.hashtagsuggest.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.hashtagsuggest.app.viewmodel.MainViewModel
import com.hashtagsuggest.ui.screens.HomeScreen
import com.hashtagsuggest.ui.screens.OnboardingScreen
import com.hashtagsuggest.ui.screens.ResultsScreen
import com.hashtagsuggest.ui.screens.ScanScreen
import com.hashtagsuggest.ui.screens.SettingsScreen
import com.hashtagsuggest.ui.screens.SplashScreen
import com.hashtagsuggest.ui.theme.HashtagSuggestTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * MainActivity dell'applicazione.
 * 
 * Entry point che configura:
 * - Edge-to-edge display
 * - Navigation Compose
 * - Hilt per dependency injection
 * - Tema Material 3
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Abilita edge-to-edge
        enableEdgeToEdge()
        
        setContent {
            HashtagSuggestTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    HashtagSuggestApp()
                }
            }
        }
    }
}

/**
 * Composable principale che gestisce la navigazione dell'app.
 */
@Composable
fun HashtagSuggestApp(
    viewModel: MainViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val appState by viewModel.appState.collectAsState()

    // Determina la schermata iniziale in base allo stato
    val startDestination = when (appState) {
        is MainViewModel.AppState.Loading -> "splash"
        is MainViewModel.AppState.NeedsOnboarding,
        is MainViewModel.AppState.SessionExpired -> "onboarding"
        is MainViewModel.AppState.Ready -> "home"
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        // Splash Screen
        composable("splash") {
            SplashScreen(
                onSessionChecked = { hasValidSession ->
                    if (hasValidSession) {
                        navController.navigate("home") {
                            popUpTo("splash") { inclusive = true }
                        }
                    } else {
                        navController.navigate("onboarding") {
                            popUpTo("splash") { inclusive = true }
                        }
                    }
                },
                hasValidSession = appState is MainViewModel.AppState.Ready
            )
        }

        // Onboarding Screen
        composable("onboarding") {
            OnboardingScreen(
                viewModel = hiltViewModel(),
                onOnboardingCompleted = {
                    viewModel.onOnboardingCompleted()
                    navController.navigate("home") {
                        popUpTo("onboarding") { inclusive = true }
                    }
                }
            )
        }

        // Home Screen
        composable("home") {
            HomeScreen(
                viewModel = hiltViewModel(),
                onNavigateToScan = { hashtagId, hashtagName ->
                    navController.navigate("scan/$hashtagId/$hashtagName")
                },
                onNavigateToSettings = {
                    navController.navigate("settings")
                },
                onNavigateToResults = { hashtagId ->
                    // navController.navigate("results/$hashtagId")
                }
            )
        }

        // Scan Screen
        composable("scan/{hashtagId}/{hashtagName}") { backStackEntry ->
            val hashtagId = backStackEntry.arguments?.getString("hashtagId") ?: ""
            val hashtagName = backStackEntry.arguments?.getString("hashtagName") ?: ""
            
            ScanScreen(
                viewModel = hiltViewModel(),
                onNavigateBack = {
                    navController.popBackStack()
                },
                onScanComplete = { scanId ->
                    navController.navigate("results/$scanId")
                }
            )
        }

        // Results Screen
        composable("results/{scanId}") { backStackEntry ->
            val scanId = backStackEntry.arguments?.getString("scanId") ?: ""
            
            ResultsScreen(
                viewModel = hiltViewModel(),
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // Settings Screen
        composable("settings") {
            SettingsScreen(
                viewModel = hiltViewModel(),
                onNavigateBack = {
                    navController.popBackStack()
                },
                onSessionCleared = {
                    viewModel.onSessionCleared()
                    navController.navigate("onboarding") {
                        popUpTo("home") { inclusive = true }
                    }
                }
            )
        }
    }
}
