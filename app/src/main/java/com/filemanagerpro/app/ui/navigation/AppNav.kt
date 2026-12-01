package com.filemanagerpro.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.filemanagerpro.app.data.AppSettings
import com.filemanagerpro.app.ui.AnalyzerViewModel
import com.filemanagerpro.app.ui.SafViewModel
import com.filemanagerpro.app.ui.SearchViewModel
import com.filemanagerpro.app.ui.screens.SafScreen
import com.filemanagerpro.app.ui.screens.VaultScreen
import com.filemanagerpro.app.ui.screens.BatchRenameScreen
import com.filemanagerpro.app.data.Keys
import com.filemanagerpro.app.ui.ToolsViewModel
import com.filemanagerpro.app.ui.ViewerViewModel
import com.filemanagerpro.app.ui.screens.TEXT_EXTS
import com.filemanagerpro.app.ui.screens.ViewerScreen
import com.filemanagerpro.app.data.FileKind
import com.filemanagerpro.app.data.FileOps
import com.filemanagerpro.app.util.FileUtils
import com.filemanagerpro.app.ui.AppsViewModel
import com.filemanagerpro.app.ui.FilesViewModel
import com.filemanagerpro.app.ui.screens.AppDetailScreen
import com.filemanagerpro.app.ui.screens.AppsScreen
import com.filemanagerpro.app.ui.screens.ToolScreen
import com.filemanagerpro.app.ui.screens.ToolsScreen
import com.filemanagerpro.app.ui.SettingsViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.filemanagerpro.app.ui.screens.RecycleBinScreen
import com.filemanagerpro.app.ui.screens.SearchScreen
import java.io.File
import com.filemanagerpro.app.ui.screens.DeveloperScreen
import com.filemanagerpro.app.ui.screens.FilesScreen
import com.filemanagerpro.app.ui.screens.HomeScreen
import com.filemanagerpro.app.ui.screens.PermissionScreen
import com.filemanagerpro.app.ui.screens.PlaceholderScreen
import com.filemanagerpro.app.ui.screens.SettingsScreen
import com.filemanagerpro.app.ui.theme.FmColors
import com.filemanagerpro.app.util.Access

object Routes {
    const val HOME = "home"
    const val FILES = "files"
    const val APPS = "apps"
    const val TOOLS = "tools"
    const val SETTINGS = "settings"
    const val RECYCLE = "recycle"
    const val DEVELOPER = "developer"
    const val PERMISSIONS = "permissions"
    const val SEARCH = "search"
    const val TOOL = "tool/{id}"
    const val APP = "app/{pkg}"
    const val VIEWER = "viewer"
    const val SAF = "saf"
    const val VAULT = "vault"
    const val RENAME = "batch_rename"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.HOME, "Home", Icons.Rounded.Home),
    Tab(Routes.FILES, "Files", Icons.Rounded.Folder),
    Tab(Routes.APPS, "Apps", Icons.Rounded.Apps),
    Tab(Routes.TOOLS, "Tools", Icons.Rounded.Build),
    Tab(Routes.SETTINGS, "Settings", Icons.Rounded.Settings)
)

private fun NavController.goTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun AppNav(settings: AppSettings, vm: SettingsViewModel) {
    val ctx = LocalContext.current
    val nav = rememberNavController()
    val filesVm: FilesViewModel = viewModel()
    val analyzerVm: AnalyzerViewModel = viewModel()
    val appsVm: AppsViewModel = viewModel()
    val toolsVm: ToolsViewModel = viewModel()
    val viewerVm: ViewerViewModel = viewModel()
    val safVm: SafViewModel = viewModel()
    val searchVm: SearchViewModel = viewModel()

    val openViewer: (List<String>, Int) -> Unit = { list, i ->
        list.getOrNull(i)?.let { filesVm.recordOpened(it) }
        viewerVm.open(list, i)
        nav.navigate(Routes.VIEWER)
    }
    // Opens a favourite / recent entry: folders in Files, files in the best available viewer.
    val openPath: (String) -> Unit = { path ->
        val f = File(path)
        if (f.isDirectory) {
            filesVm.openAt(f)
            nav.goTab(Routes.FILES)
        } else {
            val kind = FileOps.kindOf(f.name)
            val ext = FileOps.extOf(f.name)
            when {
                kind == FileKind.IMAGE || kind == FileKind.VIDEO || kind == FileKind.AUDIO ||
                    ext == "pdf" || ext in TEXT_EXTS -> openViewer(listOf(path), 0)
                ext == "zip" -> {
                    filesVm.openAt(f.parentFile ?: filesVm.root)
                    nav.goTab(Routes.FILES)
                }
                else -> {
                    filesVm.recordOpened(path)
                    if (!FileUtils.open(ctx, f)) android.widget.Toast.makeText(ctx, "No app found to open this file", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val showBar = tabs.any { it.route == route }

    // First launch without file access: explain permissions before anything else.
    LaunchedEffect(Unit) {
        if (!Access.hasStorage(ctx)) nav.navigate(Routes.PERMISSIONS)
    }

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            if (showBar) {
                NavigationBar(containerColor = FmColors.Surface.copy(alpha = 0.95f)) {
                    tabs.forEach { t ->
                        NavigationBarItem(
                            selected = route == t.route,
                            onClick = { nav.goTab(t.route) },
                            icon = { Icon(t.icon, contentDescription = t.label) },
                            label = { Text(t.label) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
                                selectedIconColor = FmColors.TextPrimary,
                                selectedTextColor = FmColors.TextPrimary,
                                unselectedIconColor = FmColors.TextSecondary,
                                unselectedTextColor = FmColors.TextSecondary
                            )
                        )
                    }
                }
            }
        }
    ) { pad ->
        NavHost(navController = nav, startDestination = Routes.HOME, modifier = Modifier.padding(pad)) {
            composable(Routes.HOME) {
                HomeScreen(
                    onOpenTab = { nav.goTab(it) },
                    onOpenRecycle = { nav.navigate(Routes.RECYCLE) },
                    onOpenPermissions = { nav.navigate(Routes.PERMISSIONS) },
                    onOpenSearch = { nav.navigate(Routes.SEARCH) },
                    breakdown = analyzerVm.result,
                    onOpenAnalyzer = { nav.navigate("tool/analyzer") },
                    settings = settings,
                    onOpenPath = openPath,
                    onOpenCategory = { c ->
                        filesVm.enterCategory(c)
                        nav.goTab(Routes.FILES)
                    },
                    onOpenVault = { nav.navigate(Routes.VAULT) },
                    onOpenSaf = { nav.navigate(Routes.SAF) }
                )
            }
            composable(Routes.FILES) {
                FilesScreen(
                    onOpenPermissions = { nav.navigate(Routes.PERMISSIONS) },
                    onView = openViewer,
                    onHash = { p ->
                        toolsVm.hash(p)
                        nav.navigate("tool/hash")
                    },
                    onOpenSaf = { nav.navigate(Routes.SAF) },
                    onOpenVault = { nav.navigate(Routes.VAULT) },
                    onGlobalSearch = { q ->
                        searchVm.onQuery(q)
                        nav.navigate(Routes.SEARCH)
                    },
                    vm = filesVm
                )
            }
            composable(Routes.APPS) {
                AppsScreen(vm = appsVm, onOpenApp = { nav.navigate("app/$it") })
            }
            composable(Routes.TOOLS) {
                ToolsScreen(onOpenTool = { id ->
                    when (id) {
                        "vault" -> nav.navigate(Routes.VAULT)
                        "saf" -> nav.navigate(Routes.SAF)
                        "batch_rename" -> nav.navigate(Routes.RENAME)
                        else -> nav.navigate("tool/$id")
                    }
                })
            }
            composable(Routes.TOOL) { e ->
                ToolScreen(
                    id = e.arguments?.getString("id") ?: "",
                    vm = analyzerVm,
                    settings = settings,
                    onBack = { nav.popBackStack() },
                    onOpenFolder = { path ->
                        filesVm.openAt(File(path))
                        nav.goTab(Routes.FILES)
                    },
                    onOpenTool = { nav.navigate("tool/$it") },
                    toolsVm = toolsVm,
                    onView = openViewer
                )
            }
            composable(Routes.VIEWER) { ViewerScreen(viewerVm, onBack = { nav.popBackStack() }) }
            composable(Routes.APP) { e ->
                AppDetailScreen(appsVm, e.arguments?.getString("pkg") ?: "", onBack = { nav.popBackStack() })
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    settings = settings,
                    vm = vm,
                    onPermissions = { nav.navigate(Routes.PERMISSIONS) },
                    onRecycle = { nav.navigate(Routes.RECYCLE) },
                    onDeveloper = { nav.navigate(Routes.DEVELOPER) },
                    onSaf = { nav.navigate(Routes.SAF) },
                    onVault = { nav.navigate(Routes.VAULT) }
                )
            }
            composable(Routes.RECYCLE) { RecycleBinScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.SEARCH) {
                SearchScreen(
                    vm = searchVm,
                    onBack = { nav.popBackStack() },
                    onOpenFolder = { path ->
                        filesVm.openAt(File(path))
                        nav.goTab(Routes.FILES)
                    }
                )
            }
            composable(Routes.SAF) { SafScreen(safVm, onBack = { nav.popBackStack() }) }
            composable(Routes.VAULT) {
                VaultScreen(
                    settings = settings,
                    onSetHash = { vm.set(Keys.VAULT_HASH, it) },
                    onBack = { nav.popBackStack() },
                    onView = openViewer
                )
            }
            composable(Routes.RENAME) { BatchRenameScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.DEVELOPER) { DeveloperScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.PERMISSIONS) { PermissionScreen(onDone = { nav.popBackStack() }) }
        }
    }
}
