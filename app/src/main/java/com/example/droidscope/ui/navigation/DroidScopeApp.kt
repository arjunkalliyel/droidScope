package com.example.droidscope.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.droidscope.ui.LiveMetricsViewModel
import com.example.droidscope.ui.ReportsViewModel
import com.example.droidscope.ui.AppsViewModel
import com.example.droidscope.ui.screens.*
import com.example.droidscope.ui.theme.*

private data class BottomItem(val route: String, val label: String, val icon: ImageVector)

private val bottomItems = listOf(
    BottomItem(Routes.HOME, "Home", Icons.Filled.Home),
    BottomItem(Routes.REPORTS, "Reports", Icons.Filled.Description),
    BottomItem(Routes.TOOLS, "Tools", Icons.Filled.Build),
    BottomItem(Routes.SETTINGS, "Settings", Icons.Filled.Settings),
)

@Composable
fun DroidScopeApp() {
    val nav = rememberNavController()
    val vm: LiveMetricsViewModel = viewModel()
    val reportsVm: ReportsViewModel = viewModel()
    val metrics by vm.state.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination?.route
    val back: () -> Unit = { nav.popBackStack() }
    val go: (String) -> Unit = { nav.navigate(it) }

    CompositionLocalProvider(LocalSettings provides settings) {
    Scaffold(
        containerColor = DsBackground,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (bottomItems.any { it.route == current }) {
                NavigationBar(containerColor = DsCard, tonalElevation = androidx.compose.ui.unit.Dp(0f)) {
                    bottomItems.forEach { item ->
                        NavigationBarItem(
                            selected = current == item.route,
                            onClick = {
                                nav.navigate(item.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true; restoreState = true
                                }
                            },
                            icon = { Icon(item.icon, item.label) },
                            label = { Text(item.label, fontWeight = FontWeight.Medium) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = DsTextPrimary, selectedTextColor = DsTextPrimary,
                                indicatorColor = DsAccent.current.main.copy(alpha = .35f),
                                unselectedIconColor = DsTextSecondary, unselectedTextColor = DsTextSecondary,
                            ),
                        )
                    }
                }
            }
        },
    ) { pad ->
        NavHost(
            nav, startDestination = Routes.SPLASH,
            // Keep all content above the system navigation bar (3-button or gesture). When the bottom bar is shown,
            // it already covers that inset, so consumeWindowInsets prevents double padding.
            modifier = Modifier.fillMaxSize().background(DsBackground).padding(pad).consumeWindowInsets(pad).navigationBarsPadding(),
            enterTransition = { fadeIn() }, exitTransition = { fadeOut() },
        ) {
            composable(Routes.SPLASH) {
                SplashScreen { nav.navigate(Routes.HOME) { popUpTo(Routes.SPLASH) { inclusive = true } } }
            }
            composable(Routes.HOME) { HomeScreen(metrics, go) }
            composable(Routes.SYSTEM_INFO) { SystemInfoScreen(vm.repo, metrics, back, go) }
            composable(Routes.PERFORMANCE) { PerformanceScreen(metrics, back, go) }
            composable(Routes.CPU) { CpuDetailsScreen(metrics, back) }
            composable(Routes.RAM) { RamDetailsScreen(metrics, back) }
            composable(Routes.BATTERY) { BatteryScreen(metrics, back) }
            composable(Routes.STORAGE) { StorageScreen(metrics, back) }
            composable(Routes.SENSORS) { SensorsHubScreen(vm.sensors, back) { go(Routes.sensorDetail(it)) } }
            composable(Routes.SENSOR_DETAIL, listOf(navArgument("type") { type = NavType.IntType })) {
                SensorDetailScreen(vm.sensors, it.arguments?.getInt("type") ?: 0, back)
            }
            composable(Routes.NETWORK) { NetworkScreen(viewModel(it), back) }
            composable(Routes.REPORTS) {
                ReportsScreen(reportsVm, vm, onOpenReport = { go(Routes.reportDetail(it)) })
            }
            composable(Routes.REPORT_DETAIL, listOf(navArgument("id") { type = NavType.LongType })) {
                ReportDetailScreen(reportsVm, it.arguments?.getLong("id") ?: 0L, back)
            }
            composable(Routes.TOOLS) { ToolsScreen(go) }
            composable(Routes.DISPLAY_TEST) { DisplayTestScreen(vm.repo, back, go) }
            composable(Routes.TOUCH_TEST) { TouchTestScreen(back) }
            composable(Routes.HARDWARE_TEST) {
                HardwareTestScreen(reportsVm, back) { id -> nav.navigate(Routes.reportDetail(id)) }
            }
            composable(Routes.SETTINGS) { SettingsScreen(vm, reportsVm, onAbout = { go(Routes.ABOUT) }) }
            composable(Routes.APPS) {
                val appsVm: AppsViewModel = viewModel(it)
                InstalledAppsScreen(appsVm, back) { pkg -> go(Routes.appDetail(pkg)) }
            }
            composable(Routes.APP_DETAIL) {
                val parent = remember(it) { nav.getBackStackEntry(Routes.APPS) }
                AppDetailsScreen(viewModel(parent), it.arguments?.getString("pkg") ?: "", back)
            }
            composable(Routes.ABOUT) { AboutScreen(back, go) }
            composable(Routes.LICENSES) { LicensesScreen(back) }
            composable(Routes.PRIVACY) { PrivacyScreen(back) }
            composable(Routes.COMING_SOON) { ComingSoonScreen(it.arguments?.getString("title") ?: "", back) }
        }
    }
}
}
