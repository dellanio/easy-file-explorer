package com.dellanio.easyfileexplorer.ui.apps

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dellanio.easyfileexplorer.R
import com.dellanio.easyfileexplorer.data.apps.AppInfo
import com.dellanio.easyfileexplorer.ui.components.SectionCard
import com.dellanio.easyfileexplorer.ui.theme.EasyTheme
import com.dellanio.easyfileexplorer.util.formatSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Installed apps, largest first, with app info, uninstall and "save APK". */
@Composable
fun AppsScreen(onClose: () -> Unit, vm: AppsViewModel = viewModel()) {
    val s by vm.state.collectAsState()
    val context = LocalContext.current
    val res = LocalResources.current
    var splitWarn by remember { mutableStateOf<AppInfo?>(null) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refresh() }

    fun save(app: AppInfo) = vm.saveApk(app) { f ->
        Toast.makeText(context, if (f != null) res.getString(R.string.apps_saved, f.name) else res.getString(R.string.apps_save_failed), Toast.LENGTH_LONG).show()
    }

    LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back)) }
                Text(stringResource(R.string.apps_title), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            }
        }
        if (!s.usageAccess) item {
            SectionCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.apps_sizes_title), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.apps_sizes_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Button(onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) } }) {
                    Text(stringResource(R.string.apps_sizes_grant))
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(s.showSystem, role = Role.Switch, onValueChange = vm::setShowSystem), verticalAlignment = Alignment.CenterVertically) {
                Text(if (s.all.isEmpty()) stringResource(R.string.apps_loading) else pluralStringResource(R.plurals.apps_count, s.shown.size, s.shown.size), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(stringResource(R.string.apps_show_system), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.size(8.dp))
                Switch(checked = s.showSystem, onCheckedChange = null, colors = SwitchDefaults.colors(
                    checkedTrackColor = EasyTheme.colors.accent, checkedThumbColor = MaterialTheme.colorScheme.surface,
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant, uncheckedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ))
            }
            if (s.loading) LinearProgressIndicator(Modifier.fillMaxWidth(), color = EasyTheme.colors.accent, trackColor = EasyTheme.colors.track)
        }
        items(s.shown, key = { it.packageName }) { app ->
            AppRow(app, vm,
                onInfo = { runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${app.packageName}".toUri())) } },
                onUninstall = { runCatching { context.startActivity(Intent(Intent.ACTION_DELETE, "package:${app.packageName}".toUri())) } },
                onSave = { if (app.splitCount > 0) splitWarn = app else save(app) },
            )
        }
    }

    splitWarn?.let { app ->
        AlertDialog(
            onDismissRequest = { splitWarn = null },
            title = { Text(stringResource(R.string.apps_split_title)) },
            text = { Text(stringResource(R.string.apps_split_body)) },
            confirmButton = { TextButton(onClick = { splitWarn = null; save(app) }) { Text(stringResource(R.string.apps_save_apk)) } },
            dismissButton = { TextButton(onClick = { splitWarn = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun AppRow(app: AppInfo, vm: AppsViewModel, onInfo: () -> Unit, onUninstall: () -> Unit, onSave: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val icon by produceState<ImageBitmap?>(null, app.packageName) {
        value = withContext(Dispatchers.IO) { runCatching { vm.repo.icon(app.packageName)?.toBitmap(96, 96)?.asImageBitmap() }.getOrNull() }
    }
    Box {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).clip(RoundedCornerShape(16.dp)).clickable { menu = true }.padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val bmp = icon
            if (bmp != null) Image(bmp, null, Modifier.size(44.dp)) else Icon(Icons.Rounded.Android, null, Modifier.size(44.dp))
            Column(Modifier.weight(1f)) {
                Text(app.label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val sz = app.sizes
                Text(
                    listOfNotNull(app.versionName,
                        sz?.let { stringResource(R.string.apps_size_parts, formatSize(it.app), formatSize(it.data), formatSize(it.cache)) }).joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            app.sizes?.let { Text(formatSize(it.total), style = MaterialTheme.typography.labelLarge) }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(text = { Text(stringResource(R.string.apps_info)) }, leadingIcon = { Icon(Icons.Rounded.Info, null) }, onClick = { menu = false; onInfo() })
            if (!app.system) DropdownMenuItem(text = { Text(stringResource(R.string.apps_uninstall)) }, leadingIcon = { Icon(Icons.Rounded.Delete, null) }, onClick = { menu = false; onUninstall() })
            DropdownMenuItem(text = { Text(stringResource(R.string.apps_save_apk)) }, leadingIcon = { Icon(Icons.Rounded.Download, null) }, onClick = { menu = false; onSave() })
        }
    }
}
