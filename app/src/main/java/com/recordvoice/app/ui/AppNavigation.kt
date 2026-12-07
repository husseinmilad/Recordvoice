package com.recordvoice.app.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.NavHostController
import androidx.navigation.navArgument
import com.recordvoice.app.ui.backup.BackupScreen
import com.recordvoice.app.ui.edit.EditScreen
import com.recordvoice.app.ui.home.HomeScreen
import com.recordvoice.app.ui.player.PlayerScreen
import com.recordvoice.app.ui.record.RecordScreen
import com.recordvoice.app.ui.settings.SettingsScreen
import com.recordvoice.app.ui.stats.StatsScreen

/** Routes used across the navigation graph. */
object Routes {
    const val HOME = "home"
    const val RECORD = "record"
    const val STATS = "stats"
    const val BACKUP = "backup"
    const val SETTINGS = "settings"
    const val PLAYER = "player/{id}"
    const val EDIT = "edit/{id}"

    const val PLAYER_BASE = "player"
    const val EDIT_BASE = "edit"

    fun player(id: Long) = "$PLAYER_BASE/$id"
    fun edit(id: Long) = "$EDIT_BASE/$id"
}

@Composable
fun AppNavigation(navController: NavHostController) {
    NavHost(navController = navController, startDestination = Routes.HOME) {

        composable(Routes.HOME) {
            HomeScreen(
                onRecordClick = { navController.navigate(Routes.RECORD) },
                onOpenPlayer = { id -> navController.navigate(Routes.player(id)) },
                onOpenEdit = { id -> navController.navigate(Routes.edit(id)) }
            )
        }

        composable(Routes.RECORD) {
            RecordScreen(
                onBack = { navController.popBackStack() },
                onSaved = { id ->
                    navController.popBackStack(Routes.HOME, false)
                    navController.navigate(Routes.player(id))
                }
            )
        }

        composable(Routes.STATS) {
            StatsScreen(onOpenPlayer = { id -> navController.navigate(Routes.player(id)) })
        }

        composable(Routes.BACKUP) {
            BackupScreen()
        }

        composable(Routes.SETTINGS) {
            SettingsScreen()
        }

        composable(
            route = Routes.PLAYER,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { entry ->
            val id = entry.arguments?.getLong("id") ?: 0L
            PlayerScreen(
                recordingId = id,
                onBack = { navController.popBackStack() },
                onEdit = { navController.navigate(Routes.edit(id)) },
                onDeleted = { navController.popBackStack(Routes.HOME, false) }
            )
        }

        composable(
            route = Routes.EDIT,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { entry ->
            val id = entry.arguments?.getLong("id") ?: 0L
            EditScreen(
                recordingId = id,
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() }
            )
        }
    }
}
