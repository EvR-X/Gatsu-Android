package com.evrx.gatsu.ui

import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.evrx.gatsu.data.PreferencesRepository
import com.evrx.gatsu.ui.theme.GatsuTheme
import com.evrx.gatsu.ui.screens.*

@Composable
fun GatsuApp(incomingUri: Uri? = null) {
    val context = LocalContext.current
    val preferencesRepository = remember { PreferencesRepository(context) }
    val preferences by preferencesRepository.preferences.collectAsState(initial = null)
    val navController = rememberNavController()

    LaunchedEffect(incomingUri) {
        incomingUri?.let {
            navController.navigate("reader/${Uri.encode(it.toString())}")
        }
    }

    GatsuTheme(theme = preferences?.theme ?: "system") {
        Scaffold(
            bottomBar = {
                val route = navController.currentBackStackEntryAsState().value?.destination?.route
                if (route?.startsWith("reader") != true) {
                    NavigationBar {
                        val items = listOf(
                            Triple("home", "Inicio", Icons.Filled.Home),
                            Triple("explore", "Explorar", Icons.Filled.FolderOpen),
                            Triple("settings", "Ajustes", Icons.Filled.Settings)
                        )
                        items.forEach { item ->
                            NavigationBarItem(
                                selected = route == item.first,
                                onClick = {
                                    navController.navigate(item.first) {
                                        popUpTo("home") { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(item.third, contentDescription = item.second) },
                                label = { Text(item.second) }
                            )
                        }
                    }
                }
            }
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = "home",
                modifier = Modifier.padding(padding)
            ) {
                composable("home") { HomeScreen(navController) }
                composable("explore") { ExploreScreen(navController) }
                composable("settings") { SettingsScreen(preferencesRepository) }
                composable("recent") { RecentScreen(navController) }
                composable(
                    "reader/{uri}",
                    arguments = listOf(navArgument("uri") { type = NavType.StringType })
                ) { entry ->
                    val uri = Uri.parse(entry.arguments?.getString("uri").orEmpty())
                    DocumentReaderScreen(uri = uri, onClose = { navController.popBackStack() })
                }
            }
        }
    }
}
