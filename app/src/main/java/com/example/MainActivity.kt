package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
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
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.loading.LoadingScreen
import com.example.ui.server.ConnectedServerScreen
import com.example.ui.server.ServerConfigScreen
import com.example.ui.theme.OnerErpTheme

const val ROUTE_LOADING = "loading"
const val ROUTE_SERVER_CONFIG = "server_config"
const val ROUTE_CONNECTED_SERVER = "connected_server"
const val ROUTE_DASHBOARD = "dashboard"

private const val ARG_SERVER_URL = "url"
private const val ARG_COMPANY = "company"
private const val ARG_LOCATION = "location"
private const val ARG_USERNAME = "username"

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
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None },
        ) { backStackEntry ->
            val rawUrl = backStackEntry.arguments?.getString(ARG_SERVER_URL) ?: DEFAULT_SERVER_URL
            val decodedUrl = Uri.decode(rawUrl)
            ConnectedServerScreen(
                serverUrl = decodedUrl,
                onChangeIp = {
                    navController.popBackStack()
                },
                onNativeAuthenticated = { auth ->
                    val encodedUrl = Uri.encode(auth.webBaseUrl)
                    val encodedCompany = Uri.encode(auth.companyName)
                    val encodedLocation = Uri.encode(auth.locationName)
                    val encodedUser = Uri.encode(auth.username)
                    navController.navigate(
                        "$ROUTE_DASHBOARD?$ARG_SERVER_URL=$encodedUrl" +
                            "&$ARG_COMPANY=$encodedCompany" +
                            "&$ARG_LOCATION=$encodedLocation" +
                            "&$ARG_USERNAME=$encodedUser",
                    ) {
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(
            route = "$ROUTE_DASHBOARD?$ARG_SERVER_URL={$ARG_SERVER_URL}" +
                "&$ARG_COMPANY={$ARG_COMPANY}" +
                "&$ARG_LOCATION={$ARG_LOCATION}" +
                "&$ARG_USERNAME={$ARG_USERNAME}",
            arguments = listOf(
                navArgument(ARG_SERVER_URL) {
                    type = NavType.StringType
                    defaultValue = DEFAULT_SERVER_URL
                },
                navArgument(ARG_COMPANY) {
                    type = NavType.StringType
                    defaultValue = "Oner ERP Suite"
                },
                navArgument(ARG_LOCATION) {
                    type = NavType.StringType
                    defaultValue = "Head Office"
                },
                navArgument(ARG_USERNAME) {
                    type = NavType.StringType
                    defaultValue = "User"
                },
            ),
        ) { backStackEntry ->
            val serverUrl = Uri.decode(
                backStackEntry.arguments?.getString(ARG_SERVER_URL) ?: DEFAULT_SERVER_URL,
            )
            val company = Uri.decode(
                backStackEntry.arguments?.getString(ARG_COMPANY) ?: "Oner ERP Suite",
            )
            val location = Uri.decode(
                backStackEntry.arguments?.getString(ARG_LOCATION) ?: "Head Office",
            )
            val username = Uri.decode(
                backStackEntry.arguments?.getString(ARG_USERNAME) ?: "User",
            )

            DashboardScreen(
                companyName = company,
                locationName = location,
                username = username,
                onOpenWebPortal = {
                    navController.popBackStack()
                },
                onLogout = {
                    val encoded = Uri.encode(serverUrl)
                    navController.navigate("$ROUTE_CONNECTED_SERVER?$ARG_SERVER_URL=$encoded") {
                        popUpTo(ROUTE_DASHBOARD) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }
    }
}
