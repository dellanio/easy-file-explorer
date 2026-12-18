package com.dellanio.easyfileexplorer.ui.live

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.dellanio.easyfileexplorer.R
import com.dellanio.easyfileexplorer.data.find.MediaEntry
import com.dellanio.easyfileexplorer.data.find.VolumeFilter
import com.dellanio.easyfileexplorer.ui.components.SegmentedPill
import com.dellanio.easyfileexplorer.util.FileIntents
import java.io.File
import kotlin.math.sqrt

private const val COLUMNS = 4
private val Backdrop = Color(0xFF0B0B0C)

/**
 * Live mode: photos and videos as round bubbles in a honeycomb, endless vertical scroll, bubbles shrinking
 * toward the screen's edges like a watch's app grid. Tap a photo to open the viewer, a video to play it.
 */
@Composable
fun LiveScreen(onOpenImage: (String) -> Unit, onOpenVideo: (String) -> Unit, onClose: () -> Unit, vm: LiveViewModel = viewModel()) {
    val items by vm.items.collectAsState()
    val filter by vm.filter.collectAsState()
    val loaded by vm.loaded.collectAsState()
    val context = LocalContext.current
    val openWith = stringResource(R.string.action_more)
    val state = rememberLazyListState()
    val rows = Honeycomb.rows(items.size, COLUMNS)

    val nearEnd by remember(rows) { derivedStateOf { (state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= rows - 6 } }
    LaunchedEffect(nearEnd, items.size) { if (nearEnd) vm.loadMore() }

    Box(Modifier.fillMaxSize().background(Backdrop)) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val cell = maxWidth / COLUMNS
            val cellPx = with(LocalDensity.current) { cell.toPx() }
            val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
            LazyColumn(
                state = state, modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 120.dp, bottom = 160.dp),
                verticalArrangement = Arrangement.spacedBy(-(cell * 0.14f)),
            ) {
                items(rows, key = { it }) { r ->
                    Box(Modifier.fillMaxWidth().height(cell)) {
                        for (i in Honeycomb.rangeOfRow(r, COLUMNS)) {
                            val e = items.getOrNull(i) ?: break
                            val c = Honeycomb.cell(i, COLUMNS)
                            val xCells = c.col + if (c.offset) 0.5f else 0f
                            Bubble(
                                e, Modifier.offset(x = cell * xCells).size(cell).padding(3.dp).graphicsLayer {
                                    val info = state.layoutInfo
                                    val row = info.visibleItemsInfo.firstOrNull { it.index == r }
                                    val half = (info.viewportEndOffset - info.viewportStartOffset) / 2f
                                    val dy = if (row == null || half <= 0f) 1f else Honeycomb.distance(info.viewportStartOffset + half, half, row.offset + row.size / 2f)
                                    val dx = Honeycomb.distance(widthPx / 2f, widthPx / 2f, cellPx * (xCells + 0.5f))
                                    val s = Honeycomb.scale(sqrt(dy * dy + 0.35f * dx * dx))
                                    scaleX = s; scaleY = s; alpha = (0.25f + s).coerceAtMost(1f)
                                },
                                onClick = {
                                    if (e.isVideo) onOpenVideo(e.path) else onOpenImage(e.path)
                                },
                            )
                        }
                    }
                }
            }
        }

        Row(
            // A dark fade behind the status bar and title keeps them legible over bright photos.
            Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.75f), Color.Transparent)))
                .windowInsetsPadding(WindowInsets.statusBars).padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back), tint = Color.White) }
            Text(stringResource(R.string.live_title), style = MaterialTheme.typography.titleLarge, color = Color.White, modifier = Modifier.weight(1f))
        }
        SegmentedPill(
            listOf(
                VolumeFilter.ALL to stringResource(R.string.live_all),
                VolumeFilter.INTERNAL to stringResource(R.string.block_internal),
                VolumeFilter.EXTERNAL to stringResource(R.string.block_external),
            ),
            filter, vm::setFilter,
            Modifier.align(Alignment.BottomCenter).padding(bottom = 32.dp),
        )

        if (!loaded) CircularProgressIndicator(Modifier.align(Alignment.Center), color = Color.White)
        else if (items.isEmpty()) Text(stringResource(R.string.live_empty), color = Color.White, modifier = Modifier.align(Alignment.Center).padding(40.dp))
    }
}

@Composable
private fun Bubble(e: MediaEntry, modifier: Modifier, onClick: () -> Unit) {
    val desc = stringResource(if (e.isVideo) R.string.live_video else R.string.live_photo, File(e.path).name)
    Box(
        modifier.clip(CircleShape).background(Color(0xFF26272B)).clickable(onClick = onClick).semantics { contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current).data(File(e.path)).crossfade(true).build(),
            contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
        )
        if (e.isVideo) Box(Modifier.size(26.dp).clip(CircleShape).background(Color(0x99000000)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
    }
}
