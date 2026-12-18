package com.dellanio.easyfileexplorer.ui.clean

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dellanio.easyfileexplorer.R
import com.dellanio.easyfileexplorer.data.clean.CleanGroup
import com.dellanio.easyfileexplorer.ui.components.PrimaryRoundButton
import com.dellanio.easyfileexplorer.ui.components.SectionCard
import com.dellanio.easyfileexplorer.ui.theme.EasyTheme
import com.dellanio.easyfileexplorer.util.formatSize
import com.dellanio.easyfileexplorer.util.splitSize

fun CleanGroup.title(): Int = when (this) {
    CleanGroup.LARGE_FILES -> R.string.group_large
    CleanGroup.DUPLICATES -> R.string.group_dups
    CleanGroup.INSTALLED_APKS -> R.string.group_apks
    CleanGroup.OLD_DOWNLOADS -> R.string.group_old_dl
    CleanGroup.EMPTY_FOLDERS -> R.string.group_empty
    CleanGroup.THUMBNAILS -> R.string.group_thumbs
    CleanGroup.TEMP_FILES -> R.string.group_temp
}

fun CleanGroup.body(): Int = when (this) {
    CleanGroup.LARGE_FILES -> R.string.group_large_body
    CleanGroup.DUPLICATES -> R.string.group_dups_body
    CleanGroup.INSTALLED_APKS -> R.string.group_apks_body
    CleanGroup.OLD_DOWNLOADS -> R.string.group_old_dl_body
    CleanGroup.EMPTY_FOLDERS -> R.string.group_empty_body
    CleanGroup.THUMBNAILS -> R.string.group_thumbs_body
    CleanGroup.TEMP_FILES -> R.string.group_temp_body
}

@Composable
fun CleanScreen(onOpenGroup: (CleanGroup) -> Unit, onOpenTrash: () -> Unit, onOpenWhatsApp: () -> Unit, vm: CleanViewModel = viewModel()) {
    val s by vm.state.collectAsState()
    val trash by vm.trash.collectAsState()
    val context = LocalContext.current
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refreshTrash() }
    LaunchedEffect(Unit) { if (!s.analyzed && !s.analyzing) vm.analyze() }

    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text(stringResource(R.string.nav_clean), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(bottom = 4.dp)) }
        item {
            SectionCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.clean_total), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f)) {
                        val (n, u) = splitSize(s.estimate)
                        Text(if (s.analyzed) n else "–", style = MaterialTheme.typography.displayLarge, modifier = Modifier.alignByBaseline())
                        Text(" $u", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.alignByBaseline())
                    }
                    if (!s.analyzing) PrimaryRoundButton(Icons.Rounded.Refresh, stringResource(R.string.clean_analyze), vm::analyze)
                }
                if (s.analyzing) {
                    Text(stringResource(R.string.clean_analyzing), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(Modifier.fillMaxWidth(), color = EasyTheme.colors.accent, trackColor = EasyTheme.colors.track)
                } else if (!s.analyzed) {
                    Text(stringResource(R.string.clean_not_analyzed), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (s.analyzed) items(CleanGroup.entries.toList()) { g ->
            val list = s.groups[g].orEmpty()
            val selectable = list.filterNot { it.keep }
            SectionCard(Modifier.fillMaxWidth(), onClick = if (list.isNotEmpty()) ({ onOpenGroup(g) }) else null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(g.title()), style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            if (list.isEmpty()) stringResource(R.string.clean_nothing) else stringResource(g.body()),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    if (list.isNotEmpty()) Column(horizontalAlignment = Alignment.End) {
                        Text(formatSize(selectable.sumOf { it.size }), style = MaterialTheme.typography.titleMedium)
                        Text(pluralStringResource(R.plurals.items_count, selectable.size, selectable.size), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item {
            SectionCard(Modifier.fillMaxWidth(), onClick = onOpenWhatsApp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.wa_title), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.wa_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null)
                }
            }
        }
        item {
            SectionCard(Modifier.fillMaxWidth(), onClick = {
                runCatching { context.startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)) }
            }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.clean_app_caches), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.clean_app_caches_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null)
                }
            }
        }
        item {
            SectionCard(Modifier.fillMaxWidth(), onClick = onOpenTrash) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.trash_title), style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (trash.isEmpty()) stringResource(R.string.trash_none)
                            else formatSize(trash.sumOf { it.second.size }) + " · " + pluralStringResource(R.plurals.items_count, trash.size, trash.size),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null)
                }
            }
        }
    }
}
