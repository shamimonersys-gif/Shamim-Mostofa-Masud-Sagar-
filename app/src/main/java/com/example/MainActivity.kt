package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.DEFAULT_SERVER_URL
import com.example.ui.loading.LoadingScreen
import com.example.ui.server.ConnectedServerScreen
import com.example.ui.server.ServerConfigScreen
import com.example.ui.theme.OnerErpTheme

const val ROUTE_LOADING = "loading"
const val ROUTE_SERVER_CONFIG = "server_config"
const val ROUTE_CONNECTED_SERVER = "connected_server"

private const val ARG_SERVER_URL = "url"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OnerErpTheme {
                OnerErpApp()
            }
        }
    }
}

@Composable
fun OnerErpApp(
    modifier: Modifier = Modifier,
    splashDurationMs: Long = 1600L,
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = ROUTE_LOADING,
        modifier = modifier,
        enterTransition = { fadeIn(animationSpec = tween(280)) },
        exitTransition = { fadeOut(animationSpec = tween(240)) },
    ) {
        composable(route = ROUTE_LOADING) {
            LoadingScreen(
                autoTransitionDelayMs = splashDurationMs,
                onLoadingComplete = {
                    navController.navigate(ROUTE_SERVER_CONFIG) {
                        popUpTo(ROUTE_LOADING) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(route = ROUTE_SERVER_CONFIG) {
            ServerConfigScreen(
                onReplayLoading = {
                    navController.navigate(ROUTE_LOADING) {
                        popUpTo(ROUTE_SERVER_CONFIG) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onConnectedToServer = { connectedUrl ->
                    val encodedUrl = Uri.encode(connectedUrl)
                    navController.navigate("$ROUTE_CONNECTED_SERVER?$ARG_SERVER_URL=$encodedUrl") {
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(
            route = "$ROUTE_CONNECTED_SERVER?$ARG_SERVER_URL={$ARG_SERVER_URL}",
            arguments = listOf(
                navArgument(ARG_SERVER_URL) {
                    type = NavType.StringType
                    defaultValue = DEFAULT_SERVER_URL
                },
            ),
        ) { backStackEntry ->
            val rawUrl = backStackEntry.arguments?.getString(ARG_SERVER_URL) ?: DEFAULT_SERVER_URL
            val decodedUrl = Uri.decode(rawUrl)
            ConnectedServerScreen(
                serverUrl = decodedUrl,
                onChangeIp = {
                    navController.popBackStack()
                },
            )
        }
    }
}
