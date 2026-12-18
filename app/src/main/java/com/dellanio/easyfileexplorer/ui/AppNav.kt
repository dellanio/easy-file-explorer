package com.dellanio.easyfileexplorer.ui

import com.dellanio.easyfileexplorer.ui.viewer.ViewerKind
import com.dellanio.easyfileexplorer.ui.viewer.PdfViewerScreen
import com.dellanio.easyfileexplorer.ui.viewer.TextViewerScreen
import com.dellanio.easyfileexplorer.ui.viewer.MediaViewerScreen
import java.io.File
import com.dellanio.easyfileexplorer.ui.apps.AppsScreen
import com.dellanio.easyfileexplorer.data.clean.WaType
import com.dellanio.easyfileexplorer.ui.whatsapp.WhatsAppReviewScreen
import com.dellanio.easyfileexplorer.ui.whatsapp.WhatsAppScreen
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.dellanio.easyfileexplorer.ui.files.FilesScreen
import com.dellanio.easyfileexplorer.ui.settings.SettingsScreen
import com.dellanio.easyfileexplorer.ui.find.FindScreen
import com.dellanio.easyfileexplorer.ui.live.LiveScreen
import com.dellanio.easyfileexplorer.ui.clean.CleanScreen
import com.dellanio.easyfileexplorer.ui.clean.GroupReviewScreen
import com.dellanio.easyfileexplorer.ui.clean.TrashScreen
import com.dellanio.easyfileexplorer.data.clean.CleanGroup
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dellanio.easyfileexplorer.ui.cockpit.CockpitScreen
import com.dellanio.easyfileexplorer.ui.usage.DiskUsageScreen
import com.dellanio.easyfileexplorer.ui.viewer.ImageViewerScreen
import com.dellanio.easyfileexplorer.data.fs.SortKey
import com.dellanio.easyfileexplorer.data.fs.SortOrder
import android.net.Uri
import com.dellanio.easyfileexplorer.R

enum class TopDestination(val route: String, @StringRes val label: Int, val icon: ImageVector) {
    COCKPIT("cockpit", R.string.nav_cockpit, Icons.Rounded.Speed),
    FILES("files", R.string.nav_files, Icons.Rounded.Folder),
    FIND("find", R.string.nav_find, Icons.Rounded.Search),
    CLEAN("clean", R.string.nav_clean, Icons.Rounded.CleaningServices),
    SETTINGS("settings", R.string.nav_settings, Icons.Rounded.Settings),
}

@Composable
fun AppNav(nav: NavHostController = rememberNavController()) {
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination
    val inViewer = current?.route?.let { it.startsWith("viewer") || it.startsWith("open") || it == "live" } == true
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = if (inViewer) WindowInsets(0) else ScaffoldDefaults.contentWindowInsets,
        bottomBar = {
            if (!inViewer) NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                TopDestination.entries.forEach { d ->
                    NavigationBarItem(
                        selected = current?.hierarchy?.any { it.route?.substringBefore('?') == d.route } == true,
                        onClick = { nav.navigateTop(d.route) },
                        icon = { Icon(d.icon, null) },
                        label = { Text(stringResource(d.label)) },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = MaterialTheme.colorScheme.primary,
                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    )
                }
            }
        },
    ) { inner ->
        NavHost(nav, startDestination = TopDestination.COCKPIT.route, modifier = Modifier.padding(inner)) {
            composable(TopDestination.COCKPIT.route) {
                CockpitScreen(
                    onOpenUsage = { v -> nav.navigate("usage?volume=${Uri.encode(v.id)}") },
                    onOpenClean = { nav.navigateTop(TopDestination.CLEAN.route) },
                    onOpenApps = { nav.navigate("apps") },
                )
            }
            composable("apps") { AppsScreen(onClose = { nav.popBackStack() }) }
            composable("open?path={path}", arguments = listOf(navArgument("path") { type = NavType.StringType })) { entry ->
                val path = entry.arguments!!.getString("path")!!
                when (ViewerKind.of(File(path).name)) {
                    ViewerKind.PDF -> PdfViewerScreen(path, onClose = { nav.popBackStack() })
                    ViewerKind.TEXT -> TextViewerScreen(path, onClose = { nav.popBackStack() })
                    else -> MediaViewerScreen(path, onClose = { nav.popBackStack() })
                }
            }
            composable(
                "usage?volume={volume}&path={path}",
                arguments = listOf(
                    navArgument("volume") { type = NavType.StringType },
                    navArgument("path") { type = NavType.StringType; nullable = true; defaultValue = null },
                ),
            ) { entry ->
                val a = entry.arguments!!
                DiskUsageScreen(a.getString("volume")!!, a.getString("path"),
                    onOpenInFiles = { path -> nav.navigateTop("files?path=${Uri.encode(path)}") },
                    onClose = { nav.popBackStack() })
            }
            composable(TopDestination.CLEAN.route) {
                CleanScreen(onOpenGroup = { g -> nav.navigate("clean/${g.name}") }, onOpenTrash = { nav.navigate("trash") }, onOpenWhatsApp = { nav.navigate("whatsapp") })
            }
            composable("clean/{group}") { entry ->
                val parent = remember(entry) { nav.getBackStackEntry(TopDestination.CLEAN.route) }
                GroupReviewScreen(CleanGroup.valueOf(entry.arguments!!.getString("group")!!), onClose = { nav.popBackStack() }, vm = viewModel(parent))
            }
            composable("trash") { TrashScreen(onClose = { nav.popBackStack() }) }
            composable("whatsapp") { entry ->
                WhatsAppScreen(onOpenType = { t -> nav.navigate("whatsapp/${t.name}") }, onClose = { nav.popBackStack() }, vm = viewModel(entry))
            }
            composable("whatsapp/{type}") { entry ->
                val parent = remember(entry) { nav.getBackStackEntry("whatsapp") }
                WhatsAppReviewScreen(WaType.valueOf(entry.arguments!!.getString("type")!!), onClose = { nav.popBackStack() }, vm = viewModel(parent))
            }
            composable(TopDestination.SETTINGS.route) { SettingsScreen() }
            composable(TopDestination.FIND.route) {
                FindScreen(
                    onOpenFolder = { path -> nav.navigateTop("files?path=${Uri.encode(path)}") },
                    onOpenWhatsApp = { nav.navigate("whatsapp") },
                    onOpenFile = { path ->
                        when (ViewerKind.of(File(path).name)) {
                            ViewerKind.IMAGE -> { nav.navigate("viewer?path=${Uri.encode(path)}&sort=${SortKey.DATE.name}&asc=false"); true }
                            null -> false
                            else -> { nav.navigate("open?path=${Uri.encode(path)}"); true }
                        }
                    },
                )
            }
            composable("live") {
                LiveScreen(
                    onOpenImage = { path -> nav.navigate("viewer?path=${Uri.encode(path)}&sort=${SortKey.DATE.name}&asc=false") },
                    onOpenVideo = { path -> nav.navigate("open?path=${Uri.encode(path)}") },
                    onClose = { nav.popBackStack() },
                )
            }
            composable(
                "files?path={path}",
                arguments = listOf(navArgument("path") { type = NavType.StringType; nullable = true; defaultValue = null }),
            ) { entry ->
                FilesScreen(entry.arguments?.getString("path"), onOpenLive = { nav.navigate("live") }, onOpenViewer = { path -> nav.navigate("open?path=${Uri.encode(path)}") }, onOpenImage = { item, sort ->
                    nav.navigate("viewer?path=${Uri.encode(item.path)}&sort=${sort.key.name}&asc=${sort.ascending}")
                })
            }
            composable(
                "viewer?path={path}&sort={sort}&asc={asc}",
                arguments = listOf(
                    navArgument("path") { type = NavType.StringType },
                    navArgument("sort") { type = NavType.StringType; defaultValue = SortKey.NAME.name },
                    navArgument("asc") { type = NavType.BoolType; defaultValue = true },
                ),
            ) { entry ->
                val a = entry.arguments!!
                val sort = SortOrder(runCatching { SortKey.valueOf(a.getString("sort")!!) }.getOrDefault(SortKey.NAME), a.getBoolean("asc"))
                ImageViewerScreen(a.getString("path")!!, sort, onClose = { nav.popBackStack() })
            }
        }
    }
}

/** Bottom-bar style navigation: one copy of each tab, state saved and restored. */
fun NavHostController.navigateTop(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = !route.contains('?')
}
