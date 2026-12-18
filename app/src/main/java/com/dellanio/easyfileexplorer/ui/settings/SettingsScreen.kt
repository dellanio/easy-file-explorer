package com.dellanio.easyfileexplorer.ui.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.unit.dp
import com.dellanio.easyfileexplorer.BuildConfig
import com.dellanio.easyfileexplorer.EasyApp
import com.dellanio.easyfileexplorer.R
import com.dellanio.easyfileexplorer.data.settings.Settings
import com.dellanio.easyfileexplorer.data.storage.Volume
import com.dellanio.easyfileexplorer.ui.components.SectionCard
import com.dellanio.easyfileexplorer.ui.components.SegmentedPill
import com.dellanio.easyfileexplorer.ui.files.NameDialog
import com.dellanio.easyfileexplorer.ui.theme.EasyTheme
import com.dellanio.easyfileexplorer.ui.theme.ThemeMode
import kotlinx.coroutines.launch

private val RETENTION = listOf(7, 30, 90)

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as EasyApp
    val store = app.settingsStore
    val s by store.settings.collectAsState(initial = Settings())
    val volumes by app.volumes.volumes.collectAsState()
    val scope = rememberCoroutineScope()
    var renaming by remember { mutableStateOf<Volume?>(null) }

    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text(stringResource(R.string.nav_settings), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(bottom = 4.dp)) }
        item {
            SectionCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                SegmentedPill(
                    listOf(ThemeMode.SYSTEM to stringResource(R.string.theme_system), ThemeMode.LIGHT to stringResource(R.string.theme_light), ThemeMode.DARK to stringResource(R.string.theme_dark)),
                    s.themeMode, { m -> scope.launch { store.setThemeMode(m) } },
                )
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable {
                        runCatching {
                            context.startActivity(Intent(AndroidSettings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", context.packageName, null)))
                        }
                    },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.settings_language_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null)
                }
                }
            }
        }
        item {
            SectionCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.settings_browsing), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.settings_default_view), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                SegmentedPill(listOf(false to stringResource(R.string.view_list), true to stringResource(R.string.view_grid)), s.gridView, { v -> scope.launch { store.setGridView(v) } })
                Spacer(Modifier.height(8.dp))
                SwitchRow(stringResource(R.string.action_show_hidden), s.showHidden) { v -> scope.launch { store.setShowHidden(v) } }
            }
        }
        item {
            SectionCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.settings_trash), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.settings_retention), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                val current = RETENTION.firstOrNull { it == s.trashRetentionDays } ?: s.trashRetentionDays
                SegmentedPill((RETENTION + listOfNotNull(current.takeIf { it !in RETENTION })).map { it to pluralStringResource(R.plurals.days_count, it, it) },
                    current, { d -> scope.launch { store.setTrashRetentionDays(d) } })
                Spacer(Modifier.height(8.dp))
                SwitchRow(stringResource(R.string.settings_confirm_delete), s.confirmPermanentDelete) { v -> scope.launch { store.setConfirmPermanentDelete(v) } }
            }
        }
        if (volumes.isNotEmpty()) item {
            SectionCard(Modifier.fillMaxWidth(), padding = 0.dp) {
                Text(stringResource(R.string.settings_volumes), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 8.dp))
                volumes.forEach { v ->
                    Row(
                        Modifier.fillMaxWidth().clickable { renaming = v }.heightIn(min = 56.dp).padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(v.label, style = MaterialTheme.typography.bodyLarge)
                            Text(v.root.path, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Rounded.Edit, stringResource(R.string.vol_rename))
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        item {
            SectionCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.settings_about), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.about_privacy), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable {
                        // Opens the policy in the browser; the app itself has no internet permission.
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_URL))) }
                    },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.about_privacy_policy), style = MaterialTheme.typography.bodyLarge, color = EasyTheme.colors.accentText, modifier = Modifier.weight(1f))
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = EasyTheme.colors.accentText)
                }
                Text(stringResource(R.string.about_license), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    renaming?.let { v ->
        NameDialog(stringResource(R.string.vol_rename), v.label, stringResource(R.string.action_save), allowBlank = true,
            supporting = stringResource(R.string.vol_rename_hint), onDismiss = { renaming = null }) { name ->
            scope.launch { app.volumeLabels.setLabel(v.id, name) }; renaming = null
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked, onCheckedChange = null, colors = SwitchDefaults.colors(
            checkedTrackColor = EasyTheme.colors.accent, checkedThumbColor = MaterialTheme.colorScheme.surface,
            uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant, uncheckedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ))
    }
}

private const val PRIVACY_URL = "https://github.com/dellanio/easy-file-explorer/blob/main/docs/PRIVACY.md"
