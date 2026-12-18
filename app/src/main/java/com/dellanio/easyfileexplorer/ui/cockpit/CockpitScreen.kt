package com.dellanio.easyfileexplorer.ui.cockpit

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dellanio.easyfileexplorer.R
import com.dellanio.easyfileexplorer.data.fs.Category
import com.dellanio.easyfileexplorer.data.storage.Volume
import com.dellanio.easyfileexplorer.ui.components.DotGrid
import com.dellanio.easyfileexplorer.ui.components.PrimaryRoundButton
import com.dellanio.easyfileexplorer.ui.components.SectionCard
import com.dellanio.easyfileexplorer.ui.components.SegmentedPill
import com.dellanio.easyfileexplorer.ui.components.StorageDial
import com.dellanio.easyfileexplorer.ui.components.BrandHeader
import com.dellanio.easyfileexplorer.ui.components.TickBar
import com.dellanio.easyfileexplorer.ui.theme.EasyTheme
import com.dellanio.easyfileexplorer.util.formatSize
import com.dellanio.easyfileexplorer.util.splitSize

fun Category.label(): Int = when (this) {
    Category.IMAGE -> R.string.cat_image
    Category.VIDEO -> R.string.cat_video
    Category.AUDIO -> R.string.cat_audio
    Category.DOCUMENT -> R.string.cat_document
    Category.APK -> R.string.cat_apk
    Category.ARCHIVE -> R.string.cat_archive
    Category.OTHER, Category.FOLDER -> R.string.cat_other
}

@Composable
fun CockpitScreen(onOpenUsage: (Volume) -> Unit, onOpenClean: () -> Unit, onOpenApps: () -> Unit, vm: CockpitViewModel = viewModel()) {
    val volumes by vm.volumes.collectAsState()
    val selectedId by vm.selected.collectAsState()
    val device by vm.device.collectAsState()
    val categories by vm.categories.collectAsState()
    val scan by vm.scan.collectAsState()
    val freeable by vm.freeable.collectAsState()
    val volume = volumes.firstOrNull { it.id == selectedId }

    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { BrandHeader(Modifier.padding(bottom = 4.dp)) }

        if (volume != null) item {
            SectionCard(Modifier.fillMaxWidth()) {
                if (volumes.size > 1) {
                    SegmentedPill(volumes.map { it.id to it.label }, selectedId ?: "", vm::select, Modifier.align(Alignment.CenterHorizontally))
                    Spacer(Modifier.height(16.dp))
                } else {
                    Text(volume.label, style = MaterialTheme.typography.titleMedium)
                }
                val (num, unit) = splitSize(volume.usedBytes)
                StorageDial(
                    usedFraction = volume.usedFraction, bigNumber = num, unit = unit,
                    caption = stringResource(R.string.cockpit_of_total, formatSize(volume.totalBytes)),
                    accessibilityLabel = stringResource(R.string.cockpit_dial_a11y, formatSize(volume.usedBytes), formatSize(volume.totalBytes)),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                )
                Text(
                    stringResource(R.string.vol_free, formatSize(volume.freeBytes)), style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }

        device?.let { d ->
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionCard(Modifier.weight(1f)) {
                        Text(stringResource(R.string.cockpit_ram), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        val (n, u) = splitSize(d.ramUsed)
                        BigValue(n, u)
                        Text(stringResource(R.string.cockpit_of_total, formatSize(d.ramTotal)), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(12.dp))
                        TickBar(if (d.ramTotal > 0) d.ramUsed.toFloat() / d.ramTotal else 0f, Modifier.fillMaxWidth(), ticks = 24, height = 14.dp)
                    }
                }
            }
        }

        if (volume != null) item {
            val cats = categories[volume.id].orEmpty().filterValues { it > 0 }
            SectionCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.cockpit_categories), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                val used = volume.usedBytes.coerceAtLeast(1)
                val rows = cats.entries.sortedByDescending { it.value }.map { stringResource(it.key.label()) to it.value } +
                    listOfNotNull((volume.usedBytes - cats.values.sum()).takeIf { it > 0 }?.let { stringResource(R.string.cat_rest) to it })
                rows.forEach { (label, bytes) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(formatSize(bytes), style = MaterialTheme.typography.labelLarge)
                    }
                    TickBar(bytes.toFloat() / used, Modifier.fillMaxWidth(), ticks = 40, height = 10.dp, marker = false)
                }
            }
        }

        device?.let { d ->
            item {
                SectionCard(Modifier.fillMaxWidth(), onClick = onOpenApps) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.cockpit_apps), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(stringResource(R.string.cockpit_apps_user, d.userAppsCount), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(d.appsCount.toString(), style = MaterialTheme.typography.displayMedium)
                    }
                }
            }
        }

        if (volume != null) item {
            SectionCard(Modifier.fillMaxWidth(), onClick = if (scan.result != null) ({ onOpenUsage(volume) }) else null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.cockpit_scan_title), style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        val r = scan.result
                        Text(
                            when {
                                scan.running -> stringResource(R.string.cockpit_scanning, scan.filesSeen)
                                r == null -> stringResource(R.string.cockpit_scan_never)
                                else -> stringResource(R.string.cockpit_scan_ago, DateUtils.getRelativeTimeSpanString(r.scannedAt).toString())
                            },
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    if (scan.result != null && !scan.running) Icon(Icons.AutoMirrored.Rounded.ArrowForward, null)
                    else if (!scan.running) PrimaryRoundButton(Icons.Rounded.Refresh, stringResource(R.string.cockpit_scan_now), vm::scanNow)
                }
                if (scan.running) {
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(Modifier.fillMaxWidth(), color = EasyTheme.colors.accent, trackColor = EasyTheme.colors.track)
                }
                if (scan.result != null && !scan.running) {
                    Spacer(Modifier.height(8.dp))
                    androidx.compose.material3.TextButton(onClick = vm::scanNow, contentPadding = PaddingValues(0.dp)) {
                        Text(stringResource(R.string.cockpit_scan_now), color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        item {
            SectionCard(Modifier.fillMaxWidth(), onClick = onOpenClean) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.cockpit_free_up), style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            freeable?.let { stringResource(R.string.cockpit_free_up_value, formatSize(it)) } ?: stringResource(R.string.cockpit_free_up_body),
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null)
                }
            }
        }
    }
}

@Composable
private fun BigValue(number: String, unit: String) {
    Row {
        Text(number, style = MaterialTheme.typography.displaySmall, modifier = Modifier.alignByBaseline())
        Text(" $unit", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.alignByBaseline())
    }
}
