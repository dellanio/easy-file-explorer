package com.dellanio.easyfileexplorer.ui.usage

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dellanio.easyfileexplorer.R
import com.dellanio.easyfileexplorer.data.scan.UsageTree
import com.dellanio.easyfileexplorer.ui.components.SegmentedPill
import com.dellanio.easyfileexplorer.ui.components.TickBar
import com.dellanio.easyfileexplorer.util.formatSize
import com.dellanio.easyfileexplorer.util.splitSize
import java.io.File
import java.text.NumberFormat

@Composable
fun DiskUsageScreen(volumeId: String, path: String?, onOpenInFiles: (String) -> Unit, onClose: () -> Unit, vm: DiskUsageViewModel = viewModel()) {
    LaunchedEffect(volumeId, path) { vm.load(volumeId, path) }
    val ui by vm.ui.collectAsState()
    val volumes by vm.volumes.collectAsState()
    val volume = volumes.firstOrNull { it.id == volumeId }
    BackHandler { if (!vm.back()) onClose() }
    val pct = remember0()

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(start = 4.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (!vm.back()) onClose() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back)) }
            Text(stringResource(R.string.usage_title), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            ui.current?.let { c ->
                IconButton(onClick = { onOpenInFiles(c.path) }) { Icon(Icons.Rounded.FolderOpen, stringResource(R.string.usage_open_in_files)) }
            }
        }
        val result = ui.result
        val current = ui.current
        if (ui.loaded && (result == null || current == null)) {
            Text(stringResource(R.string.usage_not_scanned), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(24.dp))
            return@Column
        }
        if (result == null || current == null) return@Column

        Row(Modifier.horizontalScroll(rememberScrollState()).padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            ui.trail.forEachIndexed { i, n ->
                val last = i == ui.trail.lastIndex
                Text(
                    if (i == 0) volume?.label ?: File(n.path).name else File(n.path).name,
                    style = MaterialTheme.typography.labelLarge, fontWeight = if (last) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (last) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clip(CircleShape).clickable { vm.openAt(i) }.heightIn(min = 48.dp).padding(10.dp),
                )
                if (!last) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.Bottom) {
            val (n, u) = splitSize(current.size)
            Text(n, style = MaterialTheme.typography.displayMedium, modifier = Modifier.alignByBaseline())
            Text(" $u", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.alignByBaseline().weight(1f))
            if (ui.trail.size == 1) SegmentedPill(
                listOf(false to stringResource(R.string.usage_folders), true to stringResource(R.string.usage_largest)),
                ui.showLargest, vm::setLargest,
            )
        }
        if (result.lockedDirs.isNotEmpty() && ui.trail.size == 1) Text(
            stringResource(R.string.usage_locked, result.lockedDirs.size), style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(Modifier.height(8.dp))

        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            if (ui.showLargest && ui.trail.size == 1) {
                items(result.largestFiles, key = { it.path }) { f ->
                    UsageRow(File(f.path).name, f.size, current.size, pct, File(f.path).parent.orEmpty(), onClick = { onOpenInFiles(File(f.path).parent ?: f.path) })
                }
            } else {
                items(current.children, key = { it.path }) { child ->
                    UsageRow(File(child.path).name, child.size, current.size, pct, null, onClick = { vm.open(child) }, chevron = true)
                }
                val rest = UsageTree.rest(current)
                if (rest > 0) item { UsageRow(stringResource(R.string.usage_rest), rest, current.size, pct, null, onClick = { onOpenInFiles(current.path) }) }
            }
        }
    }
}

@Composable private fun remember0(): NumberFormat = androidx.compose.runtime.remember { NumberFormat.getPercentInstance().apply { maximumFractionDigits = 0 } }

@Composable
private fun UsageRow(name: String, size: Long, parent: Long, pct: NumberFormat, subtitle: String?, onClick: () -> Unit, chevron: Boolean = false) {
    val f = if (parent > 0) size.toFloat() / parent else 0f
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
            }
            Text(pct.format(f.toDouble()), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(formatSize(size), style = MaterialTheme.typography.labelLarge)
            if (chevron) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))
        TickBar(f, Modifier.fillMaxWidth(), ticks = 40, height = 10.dp, marker = false)
    }
}
