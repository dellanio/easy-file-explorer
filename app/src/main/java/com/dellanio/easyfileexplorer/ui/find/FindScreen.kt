package com.dellanio.easyfileexplorer.ui.find

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.dellanio.easyfileexplorer.data.find.AgeFilter
import com.dellanio.easyfileexplorer.data.find.SearchFilter
import com.dellanio.easyfileexplorer.data.find.SizeFilter
import com.dellanio.easyfileexplorer.data.fs.Category
import com.dellanio.easyfileexplorer.ui.components.rememberHumanPath
import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.SdCard
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dellanio.easyfileexplorer.R
import com.dellanio.easyfileexplorer.ui.components.itemsLabel
import com.dellanio.easyfileexplorer.data.find.IndexedFile
import com.dellanio.easyfileexplorer.data.find.PlaceInfo
import com.dellanio.easyfileexplorer.data.find.PlaceKind
import com.dellanio.easyfileexplorer.data.fs.FileItem
import com.dellanio.easyfileexplorer.ui.components.SectionCard
import com.dellanio.easyfileexplorer.ui.files.FileThumb
import com.dellanio.easyfileexplorer.util.categoryOf
import com.dellanio.easyfileexplorer.util.formatSize
import java.io.File

private fun PlaceKind.label(): Int = when (this) {
    PlaceKind.DOWNLOADS -> R.string.place_downloads
    PlaceKind.WHATSAPP -> R.string.place_whatsapp
    PlaceKind.WHATSAPP_BUSINESS -> R.string.place_whatsapp_business
    PlaceKind.TELEGRAM -> R.string.place_telegram
    PlaceKind.BLUETOOTH -> R.string.place_bluetooth
    PlaceKind.SCREENSHOTS -> R.string.place_screenshots
    PlaceKind.SCREEN_RECORDINGS -> R.string.place_screen_recordings
    PlaceKind.INSTAGRAM -> R.string.place_instagram
    PlaceKind.DOCUMENTS -> R.string.place_documents
    PlaceKind.CARD_DOWNLOADS -> R.string.place_card_downloads
}

private fun PlaceKind.icon(): ImageVector = when (this) {
    PlaceKind.DOWNLOADS -> Icons.Rounded.Download
    PlaceKind.WHATSAPP, PlaceKind.WHATSAPP_BUSINESS -> Icons.Rounded.Chat
    PlaceKind.TELEGRAM -> Icons.Rounded.Send
    PlaceKind.BLUETOOTH -> Icons.Rounded.Bluetooth
    PlaceKind.SCREENSHOTS -> Icons.Rounded.Screenshot
    PlaceKind.SCREEN_RECORDINGS -> Icons.Rounded.Videocam
    PlaceKind.INSTAGRAM -> Icons.Rounded.Image
    PlaceKind.DOCUMENTS -> Icons.Rounded.Description
    PlaceKind.CARD_DOWNLOADS -> Icons.Rounded.SdCard
}

@Composable
fun FindScreen(onOpenFolder: (String) -> Unit, onOpenWhatsApp: () -> Unit, onOpenFile: (String) -> Boolean, vm: FindViewModel = viewModel()) {
    val places by vm.places.collectAsState()
    val recent by vm.recent.collectAsState()
    val query by vm.query.collectAsState()
    val results by vm.results.collectAsState()
    val searching by vm.searching.collectAsState()
    val filter by vm.filter.collectAsState()
    val total by vm.total.collectAsState()

    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text(stringResource(R.string.nav_find), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(bottom = 4.dp)) }
        item {
            OutlinedTextField(
                value = query, onValueChange = vm::setQuery, singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.find_hint)) },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { vm.setQuery("") }) { Icon(Icons.Rounded.Close, stringResource(R.string.action_clear)) } },
                shape = RoundedCornerShape(28.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface, focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.surface,
                ),
            )
            FilterChips(filter, vm::setFilter)
            if (searching) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp), color = MaterialTheme.colorScheme.tertiary)
        }

        val found = results
        if (found != null) {
            item {
                Text(
                    if (found.isEmpty() && !searching) stringResource(R.string.search_none) else pluralStringResource(R.plurals.find_results, total, total),
                    style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp),
                )
                if (total > found.size) Text(
                    stringResource(R.string.find_results_capped, found.size),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(found, key = { "r" + it.path }) { f -> FoundRow(f, onClick = { if (!onOpenFile(f.path)) onOpenFolder(File(f.path).parent ?: f.path) }) }
            return@LazyColumn
        }

        item { Text(stringResource(R.string.find_places), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
        val ps = places
        if (ps != null && ps.isEmpty()) item { Text(stringResource(R.string.find_places_none), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (ps != null) items(ps, key = { "p" + it.place.folder.path }) { p -> PlaceRow(p, onClick = { if (p.place.kind == PlaceKind.WHATSAPP || p.place.kind == PlaceKind.WHATSAPP_BUSINESS) onOpenWhatsApp() else onOpenFolder(p.place.folder.path) }) }

        if (recent.isNotEmpty()) {
            item { Text(stringResource(R.string.find_recent), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp)) }
            items(recent, key = { "n" + it.path }) { f -> FoundRow(f, onClick = { if (!onOpenFile(f.path)) onOpenFolder(File(f.path).parent ?: f.path) }) }
        }
    }
}

@Composable
private fun PlaceRow(p: PlaceInfo, onClick: () -> Unit) {
    SectionCard(Modifier.fillMaxWidth(), padding = 16.dp, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Icon(p.place.kind.icon(), null, Modifier.size(24.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(p.place.kind.label()), style = MaterialTheme.typography.titleSmall)
                Text(rememberHumanPath()(p.place.folder.path), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
            }
            Column(horizontalAlignment = Alignment.End) {
                val n = p.files
                if (n == null) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text(itemsLabel(n), style = MaterialTheme.typography.labelLarge)
                if (p.newest > 0) Text(DateUtils.getRelativeTimeSpanString(p.newest).toString(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun FoundRow(f: IndexedFile, onClick: () -> Unit) {
    val item = FileItem(f.path, f.name, false, f.size, f.modified, null, f.name.startsWith("."), true, categoryOf(f.name))
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(onClickLabel = stringResource(R.string.find_open_folder), onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        FileThumb(item, 48.dp)
        Column(Modifier.weight(1f)) {
            Text(f.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(rememberHumanPath()(File(f.path).parent.orEmpty()), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
            Text(formatSize(f.size) + " · " + DateUtils.getRelativeTimeSpanString(f.modified), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private val FILTER_TYPES = listOf(
    Category.IMAGE to R.string.cat_image, Category.VIDEO to R.string.cat_video, Category.AUDIO to R.string.cat_audio,
    Category.DOCUMENT to R.string.cat_document, Category.APK to R.string.cat_apk, Category.ARCHIVE to R.string.cat_archive,
)
private val FILTER_SIZES = listOf(SizeFilter.OVER_10MB to R.string.filter_over_10mb, SizeFilter.OVER_100MB to R.string.filter_over_100mb, SizeFilter.OVER_1GB to R.string.filter_over_1gb)
private val FILTER_AGES = listOf(AgeFilter.DAY to R.string.filter_day, AgeFilter.WEEK to R.string.filter_week, AgeFilter.MONTH to R.string.filter_month, AgeFilter.YEAR to R.string.filter_year)

/** Type, size and age filters as chips that each open a short menu; a selected chip shows its value. */
@Composable
private fun FilterChips(filter: SearchFilter, onChange: (SearchFilter) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MenuChip(stringResource(R.string.filter_type), FILTER_TYPES, filter.category) { onChange(filter.copy(category = it)) }
        MenuChip(stringResource(R.string.filter_size), FILTER_SIZES, filter.size.takeIf { it != SizeFilter.ANY }) { onChange(filter.copy(size = it ?: SizeFilter.ANY)) }
        MenuChip(stringResource(R.string.filter_date), FILTER_AGES, filter.age.takeIf { it != AgeFilter.ANY }) { onChange(filter.copy(age = it ?: AgeFilter.ANY)) }
        if (filter.isActive) AssistChip(onClick = { onChange(SearchFilter()) }, label = { Text(stringResource(R.string.filter_clear)) },
            leadingIcon = { Icon(Icons.Rounded.Close, null, Modifier.size(18.dp)) })
    }
}

@Composable
private fun <T> MenuChip(title: String, options: List<Pair<T, Int>>, selected: T?, onPick: (T?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = selected != null, onClick = { open = true },
            label = { Text(options.firstOrNull { it.first == selected }?.let { stringResource(it.second) } ?: title) },
            trailingIcon = { Icon(Icons.Rounded.ArrowDropDown, null, Modifier.size(18.dp)) },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text(stringResource(R.string.filter_any)) }, onClick = { onPick(null); open = false })
            options.forEach { (value, label) ->
                DropdownMenuItem(text = { Text(stringResource(label)) }, onClick = { onPick(value); open = false },
                    trailingIcon = { if (value == selected) Icon(Icons.Rounded.Check, null) })
            }
        }
    }
}

