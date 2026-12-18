package com.dellanio.easyfileexplorer.ui.files

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.SdCard
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import com.dellanio.easyfileexplorer.ui.theme.EasyTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dellanio.easyfileexplorer.R
import com.dellanio.easyfileexplorer.data.storage.Volume
import com.dellanio.easyfileexplorer.ui.components.SectionCard
import com.dellanio.easyfileexplorer.ui.components.TickBar
import com.dellanio.easyfileexplorer.util.formatSize
import com.dellanio.easyfileexplorer.util.splitSize
import android.os.Environment
import java.io.File

private val QUICK = listOf(
    Triple(Environment.DIRECTORY_DOWNLOADS, R.string.qa_download, Icons.Rounded.Download),
    Triple(Environment.DIRECTORY_DCIM, R.string.qa_dcim, Icons.Rounded.CameraAlt),
    Triple(Environment.DIRECTORY_PICTURES, R.string.qa_pictures, Icons.Rounded.Image),
    Triple(Environment.DIRECTORY_DOCUMENTS, R.string.qa_documents, Icons.Rounded.Description),
    Triple(Environment.DIRECTORY_MUSIC, R.string.qa_music, Icons.Rounded.MusicNote),
    Triple(Environment.DIRECTORY_MOVIES, R.string.qa_movies, Icons.Rounded.Movie),
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun VolumeHome(
    volumes: List<Volume>,
    favorites: List<String>,
    onOpen: (File) -> Unit,
    onRenameVolume: (Volume) -> Unit,
    onOpenLive: () -> Unit = {},
) {
    val blocks = VolumeBlocks.of(volumes)
    val primary = blocks.internal
    var pickExternal by remember { mutableStateOf(false) }
    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text(stringResource(R.string.home_storage), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(bottom = 4.dp)) }
        item {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                VolumeBlock(
                    title = stringResource(R.string.block_internal), volume = primary, icon = Icons.Rounded.PhoneAndroid,
                    emptyText = null, modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = { primary?.let { onOpen(it.root) } }, onLongClick = { primary?.let(onRenameVolume) },
                )
                val ext = blocks.external
                VolumeBlock(
                    title = stringResource(R.string.block_external), volume = ext.firstOrNull(), icon = Icons.Rounded.SdCard,
                    emptyText = stringResource(R.string.block_external_none), extraCount = (ext.size - 1).coerceAtLeast(0),
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = { when (ext.size) { 0 -> Unit; 1 -> onOpen(ext[0].root); else -> pickExternal = true } },
                    onLongClick = { if (ext.size == 1) onRenameVolume(ext[0]) },
                )
            }
            DropdownMenu(pickExternal, onDismissRequest = { pickExternal = false }) {
                blocks.external.forEach { v ->
                    DropdownMenuItem(
                        text = { Text("${v.label} · ${stringResource(R.string.vol_free, formatSize(v.freeBytes))}") },
                        leadingIcon = { Icon(Icons.Rounded.SdCard, null) },
                        onClick = { pickExternal = false; onOpen(v.root) },
                    )
                }
            }
        }
        item {
            SectionCard(Modifier.fillMaxWidth(), onClick = onOpenLive) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Icon(Icons.Rounded.BubbleChart, null, tint = EasyTheme.colors.accent)
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.live_title), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.live_subtitle), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (primary != null) item {
            Text(stringResource(R.string.home_quick), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp), maxItemsInEachRow = 3) {
                QUICK.forEach { (dir, label, icon) ->
                    SectionCard(Modifier.weight(1f), padding = 16.dp, onClick = { onOpen(File(primary.root, dir)) }) {
                        Icon(icon, null)
                        Spacer(Modifier.height(12.dp))
                        Text(stringResource(label), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        if (favorites.isNotEmpty()) {
            item { Text(stringResource(R.string.home_favorites), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)) }
            item {
                SectionCard(padding = 0.dp) {
                    favorites.forEach { path ->
                        val f = File(path)
                        Row(
                            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large)
                                .combinedClickable(onClick = { onOpen(if (f.isDirectory) f else f.parentFile ?: f) })
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Icon(Icons.Rounded.Star, null, tint = MaterialTheme.colorScheme.tertiary)
                            Column(Modifier.weight(1f)) {
                                Text(f.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(f.parent.orEmpty(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One of the two big blocks: a volume's usage, or a disabled card when nothing is connected. */
@Composable
private fun VolumeBlock(
    title: String, volume: Volume?, icon: androidx.compose.ui.graphics.vector.ImageVector, emptyText: String?,
    modifier: Modifier, onClick: () -> Unit, onLongClick: () -> Unit, extraCount: Int = 0,
) {
    val enabled = volume != null
    SectionCard(
        modifier.then(if (enabled) Modifier.combinedClickableCard(onClick, onLongClick) else Modifier)
            .semantics { if (!enabled) disabled() },
    ) {
        Icon(icon, null, Modifier.size(28.dp), tint = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleLarge)
        if (volume == null) {
            Spacer(Modifier.height(6.dp))
            Text(emptyText.orEmpty(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@SectionCard
        }
        Text(volume.label + if (extraCount > 0) " +$extraCount" else "", style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(18.dp))
        val (num, unit) = splitSize(volume.usedBytes)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(num, style = MaterialTheme.typography.displaySmall, modifier = Modifier.alignByBaseline())
            Text(" $unit", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.alignByBaseline())
        }
        Text(stringResource(R.string.cockpit_of_total, formatSize(volume.totalBytes)), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        TickBar(volume.usedFraction, Modifier.fillMaxWidth(), ticks = 16, height = 14.dp)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.vol_free, formatSize(volume.freeBytes)), style = MaterialTheme.typography.labelMedium)
    }
}

@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.combinedClickableCard(onClick: () -> Unit, onLongClick: () -> Unit): Modifier =
    this.clip(androidx.compose.foundation.shape.RoundedCornerShape(28.dp)).combinedClickable(onClick = onClick, onLongClick = onLongClick)
