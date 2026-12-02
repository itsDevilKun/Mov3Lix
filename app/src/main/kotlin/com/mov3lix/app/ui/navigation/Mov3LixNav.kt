package com.mov3lix.app.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mov3lix.app.AppContainer
import com.mov3lix.app.ui.screens.DetailsScreen
import com.mov3lix.app.ui.screens.ExtensionsScreen
import com.mov3lix.app.ui.screens.HomeScreen
import com.mov3lix.app.ui.screens.LibraryScreen
import com.mov3lix.app.ui.screens.PlayerScreen
import com.mov3lix.app.ui.screens.SearchScreen
import com.mov3lix.app.ui.screens.SettingsScreen
import com.mov3lix.app.ui.theme.LiquidGlassBackdrop
import com.mov3lix.app.ui.theme.LocalGlassConfig
import com.mov3lix.app.ui.theme.liquidGlass

private sealed class TopLevelTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    data object Home : TopLevelTab("home", "Home", Icons.Rounded.Home)
    data object Search : TopLevelTab("search", "Search", Icons.Rounded.Search)
    data object Library : TopLevelTab("library", "Library", Icons.Rounded.Bookmarks)
    data object Extensions : TopLevelTab("extensions", "Extensions", Icons.Rounded.Extension)
}

private object Routes {
    const val DETAILS = "details/{providerId}/{mediaId}"
    const val PLAYER = "player"
    const val SETTINGS = "settings"

    fun details(providerId: String, mediaId: String): String =
        "details/${Uri.encode(providerId)}/${Uri.encode(mediaId)}"
}

@Composable
fun Mov3LixNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val glass = LocalGlassConfig.current

    val tabs = listOf(
        TopLevelTab.Home,
        TopLevelTab.Search,
        TopLevelTab.Library,
        TopLevelTab.Extensions
    )
    val showBottomBar = tabs.any { it.route == currentRoute }

    LiquidGlassBackdrop {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = Color.Transparent,
            bottomBar = {
                if (showBottomBar) {
                    Box(
                        modifier = if (glass.enabled) {
                            Modifier.liquidGlass(
                                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                                alphaTop = 0.72f,
                                alphaBottom = 0.85f
                            )
                        } else {
                            Modifier
                        }
                    ) {
                        NavigationBar(
                            containerColor = if (glass.enabled) {
                                Color.Transparent
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            }
                        ) {
                            tabs.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentRoute == tab.route,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = TopLevelTab.Home.route,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(TopLevelTab.Home.route) {
                    HomeScreen(
                        container = container,
                        onOpenDetails = { providerId, mediaId ->
                            navController.navigate(Routes.details(providerId, mediaId))
                        },
                        onOpenExtensions = {
                            navController.navigate(TopLevelTab.Extensions.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onOpenSettings = {
                            navController.navigate(Routes.SETTINGS)
                        }
                    )
                }

                composable(TopLevelTab.Search.route) {
                    SearchScreen(
                        container = container,
                        onOpenDetails = { providerId, mediaId ->
                            navController.navigate(Routes.details(providerId, mediaId))
                        }
                    )
                }

                composable(TopLevelTab.Library.route) {
                    LibraryScreen(
                        container = container,
                        onOpenDetails = { providerId, mediaId ->
                            navController.navigate(Routes.details(providerId, mediaId))
                        }
                    )
                }

                composable(TopLevelTab.Extensions.route) {
                    ExtensionsScreen(
                        container = container,
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        container = container,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = Routes.DETAILS,
                    arguments = listOf(
                        navArgument("providerId") { type = NavType.StringType },
                        navArgument("mediaId") { type = NavType.StringType }
                    )
                ) { entry ->
                    val providerId = Uri.decode(entry.arguments?.getString("providerId").orEmpty())
                    val mediaId = Uri.decode(entry.arguments?.getString("mediaId").orEmpty())
                    DetailsScreen(
                        container = container,
                        providerId = providerId,
                        mediaId = mediaId,
                        onBack = { navController.popBackStack() },
                        onPlay = { navController.navigate(Routes.PLAYER) },
                        onOpenDetails = { nextProvider, nextMedia ->
                            navController.navigate(Routes.details(nextProvider, nextMedia))
                        }
                    )
                }

                composable(Routes.PLAYER) {
                    PlayerScreen(
                        container = container,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
