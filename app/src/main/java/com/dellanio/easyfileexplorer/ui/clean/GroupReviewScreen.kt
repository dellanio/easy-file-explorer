package com.dellanio.easyfileexplorer.ui.clean

import com.dellanio.easyfileexplorer.ui.components.rememberHumanPath
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dellanio.easyfileexplorer.R
import com.dellanio.easyfileexplorer.data.clean.Candidate
import com.dellanio.easyfileexplorer.data.clean.CleanGroup
import com.dellanio.easyfileexplorer.data.fs.Category
import com.dellanio.easyfileexplorer.data.fs.FileItem
import com.dellanio.easyfileexplorer.ui.files.FileThumb
import com.dellanio.easyfileexplorer.ui.theme.EasyTheme
import com.dellanio.easyfileexplorer.util.categoryOf
import com.dellanio.easyfileexplorer.util.formatSize
import java.io.File

/** Review one group before anything is removed; trash is the default action. */
@Composable
fun GroupReviewScreen(group: CleanGroup, onClose: () -> Unit, vm: CleanViewModel = viewModel()) {
    val s by vm.state.collectAsState()
    val picked by vm.picked.collectAsState()
    var confirm by remember { mutableStateOf(false) }
    LaunchedEffect(group) { vm.startReview(group) }
    val list = s.groups[group].orEmpty()
    val selectable = list.filterNot { it.keep }
    val pickedSize = list.filter { it.path in picked }.sumOf { it.size }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(start = 4.dp, end = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back)) }
            Text(stringResource(group.title()), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            val all = selectable.isNotEmpty() && selectable.all { it.path in picked }
            TextButton(onClick = { vm.selectAll(group, !all) }) { Text(stringResource(R.string.action_select_all), color = MaterialTheme.colorScheme.onSurface) }
        }
        Text(stringResource(group.body()), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))

        Box(Modifier.weight(1f)) {
            LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
                if (group == CleanGroup.DUPLICATES) {
                    list.groupBy { it.duplicateSetId }.values.forEach { set ->
                        items(set, key = { it.path }) { c -> CandidateRow(c, c.path in picked, onToggle = { vm.toggle(c) }) }
                        item { HorizontalDivider(Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) }
                    }
                } else items(list, key = { it.path }) { c -> CandidateRow(c, c.path in picked, onToggle = { vm.toggle(c) }) }
            }
        }

        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 6.dp) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text(stringResource(R.string.review_selected, formatSize(pickedSize)), style = MaterialTheme.typography.titleSmall)
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { confirm = true }, enabled = picked.isNotEmpty(), modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.review_delete_forever), color = if (picked.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f))
                    }
                    Button(onClick = { vm.remove(group, permanent = false) { if (vm.state.value.groups[group].orEmpty().none { !it.keep }) onClose() } }, enabled = picked.isNotEmpty(), modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.review_move_trash))
                    }
                }
            }
        }
    }

    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text(stringResource(R.string.review_confirm_title)) },
        text = { Text(stringResource(R.string.review_confirm_body)) },
        confirmButton = {
            Button(onClick = { confirm = false; vm.remove(group, permanent = true) {} },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text(stringResource(R.string.review_delete_forever)) }
        },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun CandidateRow(c: Candidate, checked: Boolean, onToggle: () -> Unit) {
    val f = File(c.path)
    val isDir = c.group == CleanGroup.EMPTY_FOLDERS || c.group == CleanGroup.THUMBNAILS
    val item = FileItem(c.path, f.name, isDir, c.size, c.modified, null, f.name.startsWith("."), true, if (isDir) Category.FOLDER else categoryOf(f.name))
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(enabled = !c.keep, onClick = onToggle).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        FileThumb(item, 44.dp)
        Column(Modifier.weight(1f)) {
            Text(f.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
            Text(rememberHumanPath()(f.parent.orEmpty()), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
            if (c.group == CleanGroup.LARGE_FILES && c.reason != null)
                Text(stringResource(R.string.review_chat_backup, c.reason), style = MaterialTheme.typography.labelMedium, color = EasyTheme.colors.accentText)
        }
        Column(horizontalAlignment = Alignment.End) {
            if (c.size > 0) Text(formatSize(c.size), style = MaterialTheme.typography.labelLarge)
            if (c.keep) Text(stringResource(if (c.group == CleanGroup.LARGE_FILES) R.string.review_kept_newest else R.string.review_kept), style = MaterialTheme.typography.labelMedium, color = EasyTheme.colors.accentText)
        }
        if (!c.keep) Checkbox(checked, onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary))
    }
}
