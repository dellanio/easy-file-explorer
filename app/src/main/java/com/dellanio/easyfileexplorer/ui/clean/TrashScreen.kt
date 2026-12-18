package com.dellanio.easyfileexplorer.ui.clean

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.dellanio.easyfileexplorer.data.fs.Category
import com.dellanio.easyfileexplorer.data.fs.FileItem
import com.dellanio.easyfileexplorer.data.settings.Settings
import com.dellanio.easyfileexplorer.ui.files.FileThumb
import com.dellanio.easyfileexplorer.util.categoryOf
import com.dellanio.easyfileexplorer.util.formatSize
import java.io.File

@Composable
fun TrashScreen(onClose: () -> Unit, vm: CleanViewModel = viewModel()) {
    val trash by vm.trash.collectAsState()
    val settings by vm.settings.collectAsState(initial = Settings())
    val restoreFailed by vm.restoreFailed.collectAsState()
    var confirmEmpty by remember { mutableStateOf(false) }
    var confirmOne by remember { mutableStateOf<Pair<File, com.dellanio.easyfileexplorer.data.trash.TrashEntry>?>(null) }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(start = 4.dp, end = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back)) }
            Text(stringResource(R.string.trash_title), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            if (trash.isNotEmpty()) TextButton(onClick = { confirmEmpty = true }) { Text(stringResource(R.string.trash_empty_action), color = MaterialTheme.colorScheme.error) }
        }
        Text(stringResource(R.string.trash_retention, settings.trashRetentionDays), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
        if (restoreFailed) Text(stringResource(R.string.trash_restore_failed), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
        if (trash.isEmpty()) {
            Text(stringResource(R.string.trash_none), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(24.dp))
            return@Column
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            items(trash, key = { it.second.id }) { (root, e) ->
                val item = FileItem(File(root, ".EasyTrash/${e.id}").path, e.name, e.isDir, e.size, e.deletedAt, null, false, true,
                    if (e.isDir) Category.FOLDER else categoryOf(e.name))
                Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 20.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    FileThumb(item, 44.dp)
                    Column(Modifier.weight(1f)) {
                        Text(e.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
                        Text(formatSize(e.size) + " · " + stringResource(R.string.trash_deleted_ago, DateUtils.getRelativeTimeSpanString(e.deletedAt).toString()),
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        Text(File(e.originalPath).parent.orEmpty(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
                    }
                    IconButton(onClick = { vm.restore(root, e) }) { Icon(Icons.Rounded.RestoreFromTrash, stringResource(R.string.trash_restore)) }
                    IconButton(onClick = { if (settings.confirmPermanentDelete) confirmOne = root to e else vm.deleteForever(root, e) }) { Icon(Icons.Rounded.DeleteForever, stringResource(R.string.review_delete_forever)) }
                }
            }
        }
    }

    confirmOne?.let { (root, e) ->
        AlertDialog(
            onDismissRequest = { confirmOne = null },
            title = { Text(stringResource(R.string.review_confirm_title)) },
            text = { Text(stringResource(R.string.review_confirm_body)) },
            confirmButton = { Button(onClick = { confirmOne = null; vm.deleteForever(root, e) }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text(stringResource(R.string.review_delete_forever)) } },
            dismissButton = { TextButton(onClick = { confirmOne = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
    if (confirmEmpty) AlertDialog(
        onDismissRequest = { confirmEmpty = false },
        title = { Text(stringResource(R.string.trash_empty_confirm)) },
        text = { Text(stringResource(R.string.trash_empty_confirm_body)) },
        confirmButton = { Button(onClick = { confirmEmpty = false; vm.emptyTrash() }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text(stringResource(R.string.trash_empty_action)) } },
        dismissButton = { TextButton(onClick = { confirmEmpty = false }) { Text(stringResource(R.string.action_cancel)) } },
    )
}
