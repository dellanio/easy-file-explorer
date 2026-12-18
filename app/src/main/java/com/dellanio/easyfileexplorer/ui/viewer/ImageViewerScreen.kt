package com.dellanio.easyfileexplorer.ui.viewer

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.dellanio.easyfileexplorer.EasyApp
import com.dellanio.easyfileexplorer.R
import com.dellanio.easyfileexplorer.data.fs.Category
import com.dellanio.easyfileexplorer.data.fs.FileItem
import com.dellanio.easyfileexplorer.data.fs.FileLister
import com.dellanio.easyfileexplorer.data.fs.ListResult
import com.dellanio.easyfileexplorer.data.fs.SortOrder
import com.dellanio.easyfileexplorer.data.trash.TrashStore
import com.dellanio.easyfileexplorer.ui.files.DeleteDialog
import com.dellanio.easyfileexplorer.ui.files.PropertiesDialog
import com.dellanio.easyfileexplorer.util.FileIntents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.saket.telephoto.zoomable.coil3.ZoomableAsyncImage
import me.saket.telephoto.zoomable.rememberZoomableImageState
import java.io.File

/** Full-screen photo viewer: swipe through the folder's images in the folder's order, pinch or double-tap to zoom. */
@Composable
fun ImageViewerScreen(path: String, sort: SortOrder, onClose: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as EasyApp
    val scope = rememberCoroutineScope()
    var images by remember { mutableStateOf<List<FileItem>?>(null) }
    var chrome by remember { mutableStateOf(true) }
    var dialog by remember { mutableStateOf(0) } // 0 none, 1 delete, 2 info
    val settings = app.settingsStore.settings

    LaunchedEffect(path) {
        images = withContext(Dispatchers.IO) {
            val dir = File(path).parentFile ?: return@withContext emptyList()
            (FileLister().list(dir, sort, showHidden = true) as? ListResult.Ok)?.items.orEmpty().filter { it.category == Category.IMAGE }
        }
    }

    // Immersive while the chrome is hidden; restore the bars when leaving.
    val window = (context as? Activity)?.window
    LaunchedEffect(chrome) {
        window ?: return@LaunchedEffect
        val c = WindowCompat.getInsetsController(window, window.decorView)
        c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        c.isAppearanceLightStatusBars = false
        if (chrome) c.show(WindowInsetsCompat.Type.systemBars()) else c.hide(WindowInsetsCompat.Type.systemBars())
    }
    DisposableEffect(Unit) {
        onDispose {
            window?.let {
                val c = WindowCompat.getInsetsController(it, it.decorView)
                c.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    val list = images ?: return Box(Modifier.fillMaxSize().background(Color.Black))
    if (list.isEmpty()) { LaunchedEffect(Unit) { onClose() }; return }
    val start = list.indexOfFirst { it.path == path }.coerceAtLeast(0)
    val pager = rememberPagerState(initialPage = start) { list.size }
    val current = list.getOrNull(pager.currentPage) ?: list.last()
    val shareTitle = stringResource(R.string.action_share)

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(pager, key = { list[it].path }, beyondViewportPageCount = 1) { page ->
            ZoomableAsyncImage(
                model = File(list[page].path),
                contentDescription = list[page].name,
                state = rememberZoomableImageState(),
                modifier = Modifier.fillMaxSize(),
                onClick = { chrome = !chrome },
            )
        }
        AnimatedVisibility(chrome, enter = fadeIn(), exit = fadeOut()) {
            Column(
                Modifier.fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.6f), Color.Transparent)))
                    .statusBarsPadding().padding(horizontal = 4.dp, vertical = 4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back), tint = Color.White) }
                    Column(Modifier.weight(1f)) {
                        Text(current.name, color = Color.White, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
                        Text("${pager.currentPage + 1} / ${list.size}", color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.labelMedium)
                    }
                    IconButton(onClick = { FileIntents.share(context, listOf(File(current.path)), shareTitle) }) {
                        Icon(Icons.Rounded.Share, stringResource(R.string.action_share), tint = Color.White)
                    }
                    IconButton(onClick = { dialog = 2 }) { Icon(Icons.Rounded.Info, stringResource(R.string.action_properties), tint = Color.White) }
                    IconButton(onClick = { dialog = 1 }) { Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.action_delete), tint = Color.White) }
                }
            }
        }
    }

    when (dialog) {
        1 -> {
            var days by remember { mutableStateOf(30) }
            LaunchedEffect(Unit) { settings.collect { days = it.trashRetentionDays } }
            DeleteDialog(1, days, onDismiss = { dialog = 0 }) {
                dialog = 0
                scope.launch {
                    val f = File(current.path)
                    val root = app.volumes.volumes.value.filter { f.absolutePath.startsWith(it.root.absolutePath + "/") }.maxByOrNull { it.root.absolutePath.length }?.root
                    if (root != null) withContext(Dispatchers.IO) { TrashStore(root).trash(listOf(f)) }
                    val rest = list.filterNot { it.path == current.path }
                    if (rest.isEmpty()) onClose() else images = rest
                }
            }
        }
        2 -> PropertiesDialog(current, { Triple(0L, 0, 0) }) { dialog = 0 }
    }
}
