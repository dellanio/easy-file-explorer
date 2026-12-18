package com.dellanio.easyfileexplorer.ui.files

import com.dellanio.easyfileexplorer.ui.viewer.ViewerKind
import com.dellanio.easyfileexplorer.ui.components.rememberHumanPath
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dellanio.easyfileexplorer.R
import com.dellanio.easyfileexplorer.data.fs.Category
import com.dellanio.easyfileexplorer.data.fs.FileItem
import com.dellanio.easyfileexplorer.data.fs.ListResult
import com.dellanio.easyfileexplorer.data.fs.OpResult
import com.dellanio.easyfileexplorer.data.fs.SortKey
import com.dellanio.easyfileexplorer.data.settings.Settings
import com.dellanio.easyfileexplorer.data.storage.Volume
import com.dellanio.easyfileexplorer.ops.OpKind
import com.dellanio.easyfileexplorer.ops.OpState
import com.dellanio.easyfileexplorer.ui.components.TickBar
import com.dellanio.easyfileexplorer.util.FileIntents
import com.dellanio.easyfileexplorer.util.formatSize
import kotlinx.coroutines.launch
import java.io.File

private sealed interface DialogState {
    data class Rename(val item: FileItem) : DialogState
    data object NewFolder : DialogState
    data class Props(val item: FileItem) : DialogState
    data class RenameVolume(val volume: Volume) : DialogState
    data class ConfirmExtract(val zip: File) : DialogState
}

@Composable
fun FilesScreen(startPath: String?, onOpenLive: () -> Unit = {}, onOpenImage: ((FileItem, com.dellanio.easyfileexplorer.data.fs.SortOrder) -> Unit)? = null, onOpenViewer: ((String) -> Unit)? = null, vm: FilesViewModel = viewModel()) {
    val ui by vm.ui.collectAsState()
    val volumes by vm.volumes.collectAsState()
    val settings by vm.settings.collectAsState(initial = Settings())
    val favorites by vm.favorites.collectAsState(initial = emptyList())
    val op by vm.operations.state.collectAsState()
    val conflict by vm.operations.conflict.collectAsState()
    val context = LocalContext.current
    val humanPathOf = rememberHumanPath()
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var dialog by remember { mutableStateOf<DialogState?>(null) }

    LaunchedEffect(startPath) { if (startPath != null) vm.openPath(startPath) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.reload() }
    BackHandler(enabled = ui.dir != null || ui.selection.isNotEmpty() || ui.searchOpen) { vm.back() }

    val trashedMsg = stringResource(R.string.trashed)
    val undo = stringResource(R.string.action_undo)
    val busyMsg = stringResource(R.string.busy)
    val res = context.resources
    LaunchedEffect(Unit) {
        vm.events.collect { e ->
            when (e) {
                is FilesEvent.Trashed -> scope.launch {
                    if (snack.showSnackbar(trashedMsg, undo, duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) vm.undoTrash(e.entries)
                }
                is FilesEvent.Failed -> scope.launch { snack.showSnackbar(res.getString(e.reason.message())) }
                FilesEvent.Busy -> scope.launch { snack.showSnackbar(busyMsg) }
            }
        }
    }

    val items = (ui.result as? ListResult.Ok)?.items.orEmpty()
    val selecting = ui.selection.isNotEmpty()
    val noApp = stringResource(R.string.no_app)
    val openWith = stringResource(R.string.action_open_with)
    val shareTitle = stringResource(R.string.action_share)
    fun openItem(item: FileItem, list: List<FileItem>) {
        when {
            selecting -> vm.toggle(item)
            item.isDir -> vm.open(File(item.path))
            item.category == Category.IMAGE && onOpenImage != null -> onOpenImage(item, ui.sort)
            item.category == Category.ARCHIVE && item.name.endsWith(".zip", true) -> dialog = DialogState.ConfirmExtract(File(item.path))
            onOpenViewer != null && ViewerKind.of(item.name).let { it == ViewerKind.MEDIA || it == ViewerKind.PDF || it == ViewerKind.TEXT } -> onOpenViewer(item.path)
            else -> if (!FileIntents.open(context, File(item.path), openWith)) scope.launch { snack.showSnackbar(noApp) }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            val dir = ui.dir
            if (dir == null) {
                VolumeHome(volumes, favorites, onOpen = vm::open, onRenameVolume = { dialog = DialogState.RenameVolume(it) }, onOpenLive = onOpenLive)
            } else {
                TopBar(ui.searchOpen, ui.query, dir, vm.volumeOf(dir), selecting, ui.selection.size, settings, ui.sort.key, ui.sort.ascending, vm,
                    onNewFolder = { dialog = DialogState.NewFolder })
                if (ui.searchOpen && ui.query.isNotBlank()) {
                    if (ui.searchRunning) LinearProgressIndicator(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.tertiary)
                    if (!ui.searchRunning && ui.searchResults.isEmpty()) EmptyState(Icons.Rounded.SearchOff, stringResource(R.string.search_none), null)
                    else LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
                        items(ui.searchResults, key = { it.path }) { item ->
                            FileRow(item, false, false, onClick = { openItem(item, ui.searchResults) }, onLongClick = {}, subtitle = humanPathOf(File(item.path).parent.orEmpty()))
                        }
                    }
                } else when (val r = ui.result) {
                    null -> Unit
                    ListResult.Locked -> EmptyState(Icons.Rounded.Lock, stringResource(R.string.locked_title), stringResource(R.string.locked_body))
                    ListResult.Missing -> EmptyState(Icons.Rounded.FolderOpen,
                        stringResource(if (vm.volumeOf(dir) == null) R.string.vol_removed else R.string.missing_folder), null)
                    is ListResult.Ok -> if (r.items.isEmpty()) EmptyState(Icons.Rounded.FolderOpen, stringResource(R.string.empty_folder), null)
                    else if (settings.gridView) LazyVerticalGrid(
                        GridCells.Adaptive(104.dp), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 120.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(items, key = { it.path }) { item ->
                            FileTile(item, item.path in ui.selection, selecting, onClick = { openItem(item, items) }, onLongClick = { vm.toggle(item) })
                        }
                    } else LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
                        items(items, key = { it.path }) { item ->
                            FileRow(item, item.path in ui.selection, selecting, onClick = { openItem(item, items) }, onLongClick = { vm.toggle(item) })
                        }
                    }
                }
            }
        }

        Column(Modifier.align(Alignment.BottomCenter).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SnackbarHost(snack)
            op?.let { OperationCard(it, onCancel = vm.operations::cancel, onDismiss = vm.operations::dismissResult) }
            val pending = ui.pending
            if (selecting) {
                val selected = items.filter { it.path in ui.selection }
                val single = selected.singleOrNull()
                val isFav = single != null && single.path in favorites
                SelectionBar(
                    onCopy = { vm.startTransfer(move = false) },
                    onMove = { vm.startTransfer(move = true) },
                    onShare = if (selected.isNotEmpty() && selected.none { it.isDir }) {
                        { FileIntents.share(context, selected.map { File(it.path) }, shareTitle); vm.clearSelection() }
                    } else null,
                    onDelete = vm::trashSelection,
                    more = buildList {
                        add(MenuAction(stringResource(R.string.action_select_all), vm::selectAll))
                        if (single != null && !single.isDir) add(MenuAction(openWith) {
                            vm.clearSelection()
                            if (!FileIntents.open(context, File(single.path), openWith)) scope.launch { snack.showSnackbar(noApp) }
                        })
                        if (single != null) add(MenuAction(stringResource(R.string.action_rename)) { dialog = DialogState.Rename(single) })
                        add(MenuAction(stringResource(R.string.action_zip), vm::zipSelection))
                        if (single != null && single.name.endsWith(".zip", true)) add(MenuAction(stringResource(R.string.action_extract)) { vm.extract(File(single.path)) })
                        if (single != null) add(MenuAction(stringResource(if (isFav) R.string.action_unfavorite else R.string.action_favorite)) { vm.toggleFavorite(single.path, isFav) })
                        if (single != null) add(MenuAction(stringResource(R.string.action_properties)) { dialog = DialogState.Props(single) })
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            } else if (pending != null) {
                PasteBar(pending.move, pending.sources.size, canPaste = ui.dir != null && ui.result is ListResult.Ok && op?.running != true,
                    onPaste = vm::pasteHere, onCancel = vm::cancelTransfer, modifier = Modifier.fillMaxWidth())
            }
        }
    }

    conflict?.let { ConflictDialog(it) }
    when (val d = dialog) {
        null -> Unit
        is DialogState.Rename -> NameDialog(stringResource(R.string.action_rename), d.item.name, stringResource(R.string.action_save),
            onDismiss = { dialog = null }) { name -> vm.rename(d.item, name) { dialog = null } }
        DialogState.NewFolder -> NameDialog(stringResource(R.string.action_new_folder), "", stringResource(R.string.action_create),
            onDismiss = { dialog = null }) { name -> vm.createFolder(name) { dialog = null } }
        is DialogState.Props -> PropertiesDialog(d.item, vm::countTree) { dialog = null }
        is DialogState.ConfirmExtract -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text(stringResource(R.string.extract_confirm_title, d.zip.name)) },
            text = { Text(stringResource(R.string.extract_confirm_body)) },
            confirmButton = { TextButton(onClick = { vm.extract(d.zip); dialog = null }) { Text(stringResource(R.string.action_extract)) } },
            dismissButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
        is DialogState.RenameVolume -> NameDialog(stringResource(R.string.vol_rename), d.volume.label, stringResource(R.string.action_save),
            allowBlank = true, supporting = stringResource(R.string.vol_rename_hint), onDismiss = { dialog = null }) { name -> vm.renameVolume(d.volume, name); dialog = null }
    }
}

@Composable
private fun TopBar(
    searchOpen: Boolean, query: String, dir: File, volume: Volume?, selecting: Boolean, selectedCount: Int,
    settings: Settings, sortKey: SortKey, ascending: Boolean, vm: FilesViewModel, onNewFolder: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                when {
                    selecting -> {
                        IconButton(onClick = vm::clearSelection) { Icon(Icons.Rounded.Close, stringResource(R.string.action_cancel)) }
                        Text(pluralStringResource(R.plurals.selected_count, selectedCount, selectedCount), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    }
                    searchOpen -> {
                        IconButton(onClick = vm::closeSearch) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back)) }
                        TextField(
                            value = query, onValueChange = vm::setQuery, singleLine = true, modifier = Modifier.weight(1f),
                            placeholder = { Text(stringResource(R.string.search_hint, dir.name.ifBlank { volume?.label.orEmpty() })) },
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                            ),
                        )
                    }
                    else -> {
                        IconButton(onClick = { vm.back() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back)) }
                        Text(
                            if (volume != null && dir.absolutePath == volume.root.absolutePath) volume.label else dir.name,
                            style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = vm::openSearch) { Icon(Icons.Rounded.Search, stringResource(R.string.action_search)) }
                        IconButton(onClick = { vm.setGrid(!settings.gridView) }) {
                            if (settings.gridView) Icon(Icons.AutoMirrored.Rounded.ViewList, stringResource(R.string.action_view_list))
                            else Icon(Icons.Rounded.GridView, stringResource(R.string.action_view_grid))
                        }
                        var menu by remember { mutableStateOf(false) }
                        Box {
                            IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.action_more)) }
                            DropdownMenu(menu, onDismissRequest = { menu = false }) {
                                DropdownMenuItem(text = { Text(stringResource(R.string.action_new_folder)) }, leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, null) },
                                    onClick = { menu = false; onNewFolder() })
                                HorizontalDivider()
                                listOf(SortKey.NAME to R.string.sort_name, SortKey.SIZE to R.string.sort_size, SortKey.DATE to R.string.sort_date, SortKey.TYPE to R.string.sort_type).forEach { (k, l) ->
                                    DropdownMenuItem(text = { Text(stringResource(l)) }, leadingIcon = { RadioButton(k == sortKey, onClick = null) },
                                        onClick = { vm.setSort(com.dellanio.easyfileexplorer.data.fs.SortOrder(k, if (k == SortKey.NAME || k == SortKey.TYPE) true else false)) })
                                }
                                DropdownMenuItem(text = { Text(stringResource(R.string.sort_ascending)) }, leadingIcon = { Checkbox(ascending, onCheckedChange = null) },
                                    onClick = { vm.setSort(com.dellanio.easyfileexplorer.data.fs.SortOrder(sortKey, !ascending)) })
                                HorizontalDivider()
                                DropdownMenuItem(text = { Text(stringResource(R.string.action_show_hidden)) }, leadingIcon = { Checkbox(settings.showHidden, onCheckedChange = null) },
                                    onClick = { vm.setShowHidden(!settings.showHidden) })
                            }
                        }
                    }
                }
            }
            if (!searchOpen) Breadcrumb(dir, volume, onOpen = vm::open, modifier = Modifier.padding(start = 6.dp, bottom = 4.dp))
        }
    }
}

@Composable
private fun EmptyState(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, body: String?) {
    Column(Modifier.fillMaxSize().padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(icon, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (body != null) {
            Spacer(Modifier.height(8.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

/** Progress of the running operation as a ruler; turns into a short result line when done. */
@Composable
private fun OperationCard(s: OpState, onCancel: () -> Unit, onDismiss: () -> Unit) {
    val title = stringResource(when (s.kind) {
        OpKind.COPY -> R.string.op_copying; OpKind.MOVE -> R.string.op_moving
        OpKind.ZIP -> R.string.op_compressing; OpKind.UNZIP -> R.string.op_extracting
    })
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
        Column(Modifier.padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    val result = s.result
                    Text(
                        when (result) {
                            null -> title
                            is OpResult.Done -> stringResource(R.string.op_done)
                            OpResult.Cancelled -> stringResource(R.string.op_cancelled)
                            is OpResult.Failed -> stringResource(result.reason.message())
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = if (result is OpResult.Failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    )
                    val p = s.progress
                    if (result == null && p != null) Text(
                        "${formatSize(p.bytesDone)} / ${formatSize(p.bytesTotal)} · ${p.currentName}",
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                    )
                }
                if (s.running) TextButton(onClick = onCancel) { Text(stringResource(R.string.action_cancel)) }
                else TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_ok)) }
            }
            if (s.running) {
                val p = s.progress
                TickBar(if (p != null && p.bytesTotal > 0) p.bytesDone.toFloat() / p.bytesTotal else 0f, Modifier.fillMaxWidth().padding(end = 12.dp, top = 8.dp), height = 14.dp)
            }
        }
    }
}
