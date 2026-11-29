package com.beoskop.player.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.beoskop.player.ui.detail.DetailScreen
import com.beoskop.player.ui.drive.DriveBrowserScreen
import com.beoskop.player.ui.home.HomeScreen
import com.beoskop.player.ui.koleksi.KoleksiDetailScreen
import com.beoskop.player.ui.lists.FavoritesScreen
import com.beoskop.player.ui.lists.HistoryScreen
import com.beoskop.player.ui.lists.WatchlistScreen
import com.beoskop.player.ui.player.PlayerScreen
import com.beoskop.player.ui.search.SearchScreen
import com.beoskop.player.ui.serial.SerialDetailScreen
import com.beoskop.player.ui.settings.SettingsScreen

object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val FAVORITES = "favorites"
    const val WATCHLIST = "watchlist"
    const val HISTORY = "history"
    const val DRIVE_BROWSER = "drive_browser"
    const val DETAIL = "detail/{videoId}"
    const val SERIAL = "serial/{serialId}"
    const val KOLEKSI = "koleksi/{koleksiId}"
    const val PLAYER = "player/{videoId}"
    const val SETTINGS = "settings"

    fun detail(videoId: Long) = "detail/$videoId"
    fun serial(serialId: Long) = "serial/$serialId"
    fun koleksi(koleksiId: Long) = "koleksi/$koleksiId"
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
                onOpenSerial = { serialId -> navController.navigate(Routes.serial(serialId)) },
                onOpenKoleksi = { koleksiId -> navController.navigate(Routes.koleksi(koleksiId)) },
                onPlayVideo = { videoId -> navController.navigate(Routes.player(videoId)) },
                onOpenSearch = { navController.navigate(Routes.SEARCH) },
                onOpenFavorites = { navController.navigate(Routes.FAVORITES) },
                onOpenWatchlist = { navController.navigate(Routes.WATCHLIST) },
                onOpenHistory = { navController.navigate(Routes.HISTORY) },
                onOpenDriveBrowser = { navController.navigate(Routes.DRIVE_BROWSER) }
            )
        }

        composable(Routes.DRIVE_BROWSER) {
            DriveBrowserScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.SEARCH) {
            SearchScreen(
                onBack = { navController.popBackStack() },
                onOpenDetail = { videoId -> navController.navigate(Routes.detail(videoId)) },
                onOpenSerial = { serialId -> navController.navigate(Routes.serial(serialId)) },
                onOpenKoleksi = { koleksiId -> navController.navigate(Routes.koleksi(koleksiId)) },
                onPlayVideo = { videoId -> navController.navigate(Routes.player(videoId)) }
            )
        }

        composable(Routes.FAVORITES) {
            FavoritesScreen(
                onBack = { navController.popBackStack() },
                onOpenDetail = { videoId -> navController.navigate(Routes.detail(videoId)) }
            )
        }

        composable(Routes.WATCHLIST) {
            WatchlistScreen(
                onBack = { navController.popBackStack() },
                onOpenDetail = { videoId -> navController.navigate(Routes.detail(videoId)) }
            )
        }

        composable(Routes.HISTORY) {
            HistoryScreen(
                onBack = { navController.popBackStack() },
                onOpenDetail = { videoId -> navController.navigate(Routes.detail(videoId)) },
                onPlayVideo = { videoId -> navController.navigate(Routes.player(videoId)) }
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
            route = Routes.SERIAL,
            arguments = listOf(navArgument("serialId") { type = NavType.LongType })
        ) {
            SerialDetailScreen(
                onBack = { navController.popBackStack() },
                onPlayVideo = { videoId -> navController.navigate(Routes.player(videoId)) },
                onOpenVideoDetail = { videoId -> navController.navigate(Routes.detail(videoId)) }
            )
        }

        composable(
            route = Routes.KOLEKSI,
            arguments = listOf(navArgument("koleksiId") { type = NavType.LongType })
        ) {
            KoleksiDetailScreen(
                onBack = { navController.popBackStack() },
                onOpenDetail = { videoId -> navController.navigate(Routes.detail(videoId)) },
                onPlayVideo = { videoId -> navController.navigate(Routes.player(videoId)) }
            )
        }

        composable(
            route = Routes.PLAYER,
            arguments = listOf(navArgument("videoId") { type = NavType.LongType })
        ) {
            PlayerScreen(
                onBack = { navController.popBackStack() },
                onPlayNextEpisode = { nextId ->
                    navController.navigate(Routes.player(nextId)) {
                        popUpTo(Routes.PLAYER) { inclusive = true }
                    }
                },
                onSeriesCompleted = { serialId ->
                    navController.navigate(Routes.serial(serialId)) {
                        popUpTo(Routes.PLAYER) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenDriveBrowser = { navController.navigate(Routes.DRIVE_BROWSER) }
            )
        }
    }
}
