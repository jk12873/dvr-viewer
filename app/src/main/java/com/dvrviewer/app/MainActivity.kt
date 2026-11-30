package com.dvrviewer.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.dvrviewer.app.data.SettingsRepository
import com.dvrviewer.app.ui.fullscreen.FullscreenScreen
import com.dvrviewer.app.ui.home.HomeScreen
import com.dvrviewer.app.ui.settings.SettingsScreen
import com.dvrviewer.app.ui.setup.SetupScreen
import com.dvrviewer.app.ui.theme.DvrColors
import com.dvrviewer.app.ui.theme.DvrViewerTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val initialConfigured = runBlocking { settingsRepository.settings.first().isConfigured }

        setContent {
            DvrViewerTheme {
                DvrNavHost(startAtHome = initialConfigured)
            }
        }
    }
}

private object Routes {
    const val SETUP = "setup"
    const val HOME = "home"
    const val FULLSCREEN = "fullscreen/{channelNumber}"
    const val SETTINGS = "settings"

    fun fullscreen(channelNumber: Int) = "fullscreen/$channelNumber"
}

@Composable
private fun DvrNavHost(startAtHome: Boolean) {
    val navController = rememberNavController()
    val startDestination = if (startAtHome) Routes.HOME else Routes.SETUP

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DvrColors.Background)
    ) {
        NavHost(
            navController = navController,
            startDestination = startDestination
        ) {
            composable(Routes.SETUP) {
                SetupScreen(
                    onSetupComplete = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.SETUP) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.HOME) {
                HomeScreen(
                    onOpenChannel = { channelNumber ->
                        navController.navigate(Routes.fullscreen(channelNumber))
                    },
                    onOpenSettings = {
                        navController.navigate(Routes.SETTINGS)
                    }
                )
            }

            composable(
                route = Routes.FULLSCREEN,
                arguments = listOf(navArgument("channelNumber") { type = NavType.IntType })
            ) {
                FullscreenScreen(
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onCredentialsCleared = {
                        navController.navigate(Routes.SETUP) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}
