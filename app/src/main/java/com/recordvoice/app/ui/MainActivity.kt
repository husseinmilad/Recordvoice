package com.recordvoice.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Home
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.recordvoice.app.R
import com.recordvoice.app.core.di.AppContainer
import com.recordvoice.app.core.di.ProvideAppContainer
import com.recordvoice.app.data.local.ThemeMode
import com.recordvoice.app.ui.theme.AppThemeMode
import com.recordvoice.app.ui.theme.RecordvoiceTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val container = AppContainer(application)
        val settings = container.settings

        setContent {
            ProvideAppContainer(container) {
                val themeMode by settings.themeMode.collectAsState(
                    initial = ThemeMode.SYSTEM
                )

                RecordvoiceTheme(mode = when (themeMode) { ThemeMode.SYSTEM -> AppThemeMode.SYSTEM; ThemeMode.LIGHT -> AppThemeMode.LIGHT; ThemeMode.DARK -> AppThemeMode.DARK }) {
                    Surface(color = MaterialTheme.colorScheme.background) {
                        MainScaffold()
                    }
                }
            }
        }
    }
}

@Composable
private fun MainScaffold() {
    val navController: NavHostController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val bottomItems = listOf(
        BottomItem(Routes.HOME, R.string.nav_home, Icons.AutoMirrored.Filled.Home),
        BottomItem(Routes.STATS, R.string.nav_stats, Icons.Filled.Analytics),
        BottomItem(Routes.BACKUP, R.string.nav_backup, Icons.Filled.Description),
        BottomItem(Routes.SETTINGS, R.string.nav_settings, Icons.Filled.Settings)
    )

    Scaffold(
        bottomBar = {
            NavigationBar {
                bottomItems.forEach { item ->
                    val selected = currentRoute == item.route ||
                        (item.route == Routes.HOME &&
                            (currentRoute?.startsWith(Routes.PLAYER_BASE) == true ||
                                currentRoute?.startsWith(Routes.EDIT_BASE) == true))
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (currentRoute != item.route) {
                                navController.navigate(item.route) {
                                    popUpTo(Routes.HOME) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = { Icon(item.icon, contentDescription = null) },
                        label = { Text(stringResource(item.label)) }
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            AppNavigation(navController = navController)
        }
    }
}

private data class BottomItem(
    val route: String,
    val label: Int,
    val icon: ImageVector
)
