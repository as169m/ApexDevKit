package com.example.devkit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.devkit.core.registry.ToolRegistry
import com.example.devkit.ui.components.CommandPaletteDialog
import com.example.devkit.ui.screens.ConsoleScreen
import com.example.devkit.ui.screens.DashboardScreen
import com.example.devkit.ui.screens.OnboardingScreen
import com.example.devkit.ui.screens.ProjectsEditorScreen
import com.example.devkit.ui.screens.SettingsScreen
import com.example.devkit.ui.screens.ToolsHubScreen
import com.example.devkit.ui.tools.ColorCssStudioScreen
import com.example.devkit.ui.tools.CryptoHashScreen
import com.example.devkit.ui.tools.EncodingStudioScreen
import com.example.devkit.ui.tools.JsonStudioScreen
import com.example.devkit.ui.tools.JwtDebuggerScreen
import com.example.devkit.ui.tools.NetworkSslScreen
import com.example.devkit.ui.tools.RegexLabScreen
import com.example.devkit.ui.tools.RestApiClientScreen
import com.example.devkit.ui.tools.SecureVaultScreen
import com.example.devkit.ui.tools.SnippetManagerScreen
import com.example.devkit.ui.tools.TextDiffStudioScreen
import com.example.devkit.ui.tools.TimestampNumberScreen
import com.example.devkit.ui.tools.WebPlaygroundScreen
import com.example.ui.theme.LocalDevKitTheme
import com.example.ui.theme.MyApplicationTheme

private data class NavTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val mainTabs = listOf(
    NavTabItem("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    NavTabItem("projects", "Projects", Icons.Filled.Folder, Icons.Outlined.Folder),
    NavTabItem("tools", "Tools", Icons.Filled.Build, Icons.Outlined.Build),
    NavTabItem("terminal", "Console", Icons.Filled.Terminal, Icons.Outlined.Terminal),
    NavTabItem("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
)

@Composable
fun ApexDevKitApp(vm: DevKitViewModel = viewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val history by vm.recentHistory.collectAsStateWithLifecycle()
    val snippets by vm.snippets.collectAsStateWithLifecycle()
    val projects by vm.projects.collectAsStateWithLifecycle()
    val savedApiRequests by vm.savedApiRequests.collectAsStateWithLifecycle()
    val scratchpads by vm.scratchpads.collectAsStateWithLifecycle()
    val vaultSecrets by vm.vaultSecrets.collectAsStateWithLifecycle()

    MyApplicationTheme(themeId = settings.themeId) {
        if (!settings.onboardingCompleted) {
            OnboardingScreen(
                currentThemeId = settings.themeId,
                onPreviewTheme = { vm.setTheme(it) },
                onComplete = { profile, themeId, favs ->
                    vm.completeOnboarding(profile, themeId, favs)
                }
            )
            return@MyApplicationTheme
        }

        val theme = LocalDevKitTheme.current
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route ?: "home"
        val isTopLevelTab = mainTabs.any { it.route == currentRoute }
        var showCommandPalette by remember { mutableStateOf(false) }

        val favIdSet = remember(favorites) { favorites.map { it.toolId }.toSet() }

        fun navigateToTab(route: String) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(theme.background)
        ) {
            val useNavigationRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavigationRail && isTopLevelTab) {
                    NavigationRail(
                        containerColor = theme.surface,
                        header = {
                            IconButton(
                                onClick = { showCommandPalette = true },
                                modifier = Modifier
                                    .statusBarsPadding()
                                    .testTag("rail_command_palette_button")
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = "Command palette", tint = theme.primaryAccent)
                            }
                        },
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_rail_${tab.route}")
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = theme.background,
                    bottomBar = {
                        if (!useNavigationRail && isTopLevelTab) {
                            NavigationBar(containerColor = theme.surface) {
                                mainTabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab.route) },
                                        icon = {
                                            Icon(
                                                if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag("nav_bar_${tab.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .then(if (isTopLevelTab) Modifier.statusBarsPadding() else Modifier)
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = "home"
                        ) {
                            composable("home") {
                                DashboardScreen(
                                    settings = settings,
                                    favorites = favorites,
                                    history = history,
                                    projects = projects,
                                    vaultCount = vaultSecrets.size,
                                    snippetCount = snippets.size,
                                    deviceInfo = vm.deviceInfo,
                                    onOpenCommandPalette = { showCommandPalette = true },
                                    onOpenTool = { navController.navigate(it.route) },
                                    onOpenTab = { navigateToTab(it) },
                                    onUpdateVisibility = { q, f, h, d -> vm.updateDashboardVisibility(q, f, h, d) }
                                )
                            }
                            composable("projects") {
                                ProjectsEditorScreen(
                                    projects = projects,
                                    scratchpads = scratchpads,
                                    settings = settings,
                                    onCreateProject = { n, d, s -> vm.createProjectWorkspace(n, d, s) },
                                    onImportSafUri = { vm.importSafProject(it) },
                                    onDeleteProject = { vm.deleteProject(it) },
                                    onSaveScratchpad = { vm.saveScratchpad(it) },
                                    onDeleteScratchpad = { vm.deleteScratchpad(it) }
                                )
                            }
                            composable("tools") {
                                ToolsHubScreen(
                                    favorites = favorites,
                                    onOpenTool = { navController.navigate(it.route) },
                                    onToggleFavorite = { vm.toggleFavorite(it) }
                                )
                            }
                            composable("terminal") {
                                ConsoleScreen(
                                    onLogAction = { vm.logToolUsage("console", "Native Console", it) }
                                )
                            }
                            composable("settings") {
                                SettingsScreen(
                                    settings = settings,
                                    isHardwareKeystoreAvailable = vm.repository.vault.isHardwareKeystoreAvailable,
                                    onSelectTheme = { vm.setTheme(it) },
                                    onSelectProfile = { vm.setDeveloperProfile(it) },
                                    onUpdateEditorPrefs = { f, t, w -> vm.updateEditorPrefs(f, t, w) },
                                    onOpenVault = { navController.navigate(ToolRegistry.ROUTE_VAULT) },
                                    onClearHistory = { vm.clearHistory() },
                                    onResetOnboarding = { vm.resetOnboarding() }
                                )
                            }

                            // Tool Destinations
                            composable(ToolRegistry.ROUTE_JSON) {
                                JsonStudioScreen(
                                    isFavorite = "json_studio" in favIdSet,
                                    onBack = { navController.popBackStack() },
                                    onToggleFavorite = { vm.toggleFavorite("json_studio") },
                                    onLogAction = { vm.logToolUsage("json_studio", "JSON Studio", it) }
                                )
                            }
                            composable(ToolRegistry.ROUTE_ENCODING) {
                                EncodingStudioScreen(
                                    isFavorite = "encoding_studio" in favIdSet,
                                    onBack = { navController.popBackStack() },
                                    onToggleFavorite = { vm.toggleFavorite("encoding_studio") },
                                    onLogAction = { vm.logToolUsage("encoding_studio", "Encoding Studio", it) }
                                )
                            }
                            composable(ToolRegistry.ROUTE_REGEX) {
                                RegexLabScreen(
                                    isFavorite = "regex_lab" in favIdSet,
                                    onBack = { navController.popBackStack() },
                                    onToggleFavorite = { vm.toggleFavorite("regex_lab") },
                                    onLogAction = { vm.logToolUsage("regex_lab", "Regex Lab", it) }
                                )
                            }
                            composable(ToolRegistry.ROUTE_JWT) {
                                JwtDebuggerScreen(
                                    isFavorite = "jwt_debugger" in favIdSet,
                                    onBack = { navController.popBackStack() },
                                    onToggleFavorite = { vm.toggleFavorite("jwt_debugger") },
                                    onLogAction = { vm.logToolUsage("jwt_debugger", "JWT Debugger", it) }
                                )
                            }
                            composable(ToolRegistry.ROUTE_CRYPTO) {
                                CryptoHashScreen(
                                    isFavorite = "crypto_hash" in favIdSet,
                                    onBack = { navController.popBackStack() },
                                    onToggleFavorite = { vm.toggleFavorite("crypto_hash") },
                                    onLogAction = { vm.logToolUsage("crypto_hash", "Crypto & Hash", it) }
                                )
                            }
                            composable(ToolRegistry.ROUTE_VAULT) {
                                SecureVaultScreen(
                                    secrets = vaultSecrets,
                                    isHardwareKeystore = vm.repository.vault.isHardwareKeystoreAvailable,
                                    isFavorite = "credential_vault" in favIdSet,
                                    onBack = { navController.popBackStack() },
                                    onToggleFavorite = { vm.toggleFavorite("credential_vault") },
                                    onAddSecret = { l, c, r, v, cb -> vm.addVaultSecret(l, c, r, v, cb) },
                                    onReadSecret = { vm.readVaultSecret(it) },
                                    onDeleteSecret = { vm.deleteVaultSecret(it) }
                                )
                            }
                            composable(ToolRegistry.ROUTE_TIME_NUMBER) {
                                TimestampNumberScreen(
                                    isFavorite = "time_cron_number" in favIdSet,
                                    onBack = { navController.popBackStack() },
                                    onToggleFavorite = { vm.toggleFavorite("time_cron_number") },
                                    onLogAction = { vm.logToolUsage("time_cron_number", "Time & Cron", it) }
                                )
                            }
                            composable(ToolRegistry.ROUTE_TEXT_DIFF) {
                                TextDiffStudioScreen(
                                    isFavorite = "text_diff_studio" in favIdSet,
                                    onBack = { navController.popBackStack() },
                                    onToggleFavorite = { vm.toggleFavorite("text_diff_studio") },
                                    onLogAction = { vm.logToolUsage("text_diff_studio", "Text & Diff", it) }
                                )
                            }
                            composable(ToolRegistry.ROUTE_COLOR_CSS) {
                                ColorCssStudioScreen(
                                    isFavorite = "color_css_studio" in favIdSet,
                                    onBack = { navController.popBackStack() },
                                    onToggleFavorite = { vm.toggleFavorite("color_css_studio") }
                                )
                            }
                            composable(ToolRegistry.ROUTE_SNIPPETS) {
                                SnippetManagerScreen(
                                    snippets = snippets,
                                    isFavorite = "snippet_manager" in favIdSet,
                                    onBack = { navController.popBackStack() },
                                    onToggleFavorite = { vm.toggleFavorite("snippet_manager") },
                                    onSaveSnippet = { vm.saveSnippet(it) },
                                    onDeleteSnippet = { vm.deleteSnippet(it) }
                                )
                            }
                            composable(ToolRegistry.ROUTE_API_CLIENT) {
                                RestApiClientScreen(
                                    savedRequests = savedApiRequests,
                                    isFavorite = "rest_api_client" in favIdSet,
                                    onBack = { navController.popBackStack() },
                                    onToggleFavorite = { vm.toggleFavorite("rest_api_client") },
                                    onSaveRequest = { vm.saveApiRequest(it) },
                                    onLogAction = { vm.logToolUsage("rest_api_client", "REST API Client", it) }
                                )
                            }
                            composable(ToolRegistry.ROUTE_NETWORK_SSL) {
                                NetworkSslScreen(
                                    isFavorite = "network_ssl_diag" in favIdSet,
                                    onBack = { navController.popBackStack() },
                                    onToggleFavorite = { vm.toggleFavorite("network_ssl_diag") },
                                    onLogAction = { vm.logToolUsage("network_ssl_diag", "Network & TLS", it) }
                                )
                            }
                            composable(ToolRegistry.ROUTE_PLAYGROUND) {
                                WebPlaygroundScreen(
                                    isFavorite = "web_playground" in favIdSet,
                                    onBack = { navController.popBackStack() },
                                    onToggleFavorite = { vm.toggleFavorite("web_playground") }
                                )
                            }
                        }
                    }
                }
            }

            if (showCommandPalette) {
                CommandPaletteDialog(
                    onDismiss = { showCommandPalette = false },
                    onNavigateTool = { navController.navigate(it.route) },
                    onNavigateTab = { navigateToTab(it) },
                    onSelectTheme = { vm.setTheme(it) }
                )
            }
        }
    }
}
