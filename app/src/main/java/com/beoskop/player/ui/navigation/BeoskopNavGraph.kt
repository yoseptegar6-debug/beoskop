package com.beoskop.player.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.beoskop.player.ui.detail.DetailScreen
import com.beoskop.player.ui.home.HomeScreen
import com.beoskop.player.ui.player.PlayerScreen
import com.beoskop.player.ui.settings.SettingsScreen

object Routes {
    const val HOME = "home"
    const val DETAIL = "detail/{videoId}"
    const val PLAYER = "player/{videoId}"
    const val SETTINGS = "settings"

    fun detail(videoId: Long) = "detail/$videoId"
    fun player(videoId: Long) = "player/$videoId"
}

@Composable
fun BeoskopNavGraph() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.HOME
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                onOpenDetail = { videoId -> navController.navigate(Routes.detail(videoId)) },
                onPlayVideo = { videoId -> navController.navigate(Routes.player(videoId)) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) }
            )
        }

        composable(
            route = Routes.DETAIL,
            arguments = listOf(navArgument("videoId") { type = NavType.LongType })
        ) {
            DetailScreen(
                onBack = { navController.popBackStack() },
                onPlayVideo = { videoId -> navController.navigate(Routes.player(videoId)) }
            )
        }

        composable(
            route = Routes.PLAYER,
            arguments = listOf(navArgument("videoId") { type = NavType.LongType })
        ) {
            PlayerScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
