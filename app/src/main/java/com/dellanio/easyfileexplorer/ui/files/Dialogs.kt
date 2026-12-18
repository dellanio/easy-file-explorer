package com.dellanio.easyfileexplorer.ui.files

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.dellanio.easyfileexplorer.R
import com.dellanio.easyfileexplorer.data.fs.FailReason
import com.dellanio.easyfileexplorer.data.fs.FileItem
import com.dellanio.easyfileexplorer.data.fs.Resolution
import com.dellanio.easyfileexplorer.ops.ConflictRequest
import com.dellanio.easyfileexplorer.util.formatSize
import java.io.File
import java.text.DateFormat
import java.util.Date

fun FailReason.message(): Int = when (this) {
    FailReason.SOURCE_MISSING -> R.string.fail_missing
    FailReason.INTO_ITSELF -> R.string.fail_into_itself
    FailReason.NAME_EXISTS -> R.string.fail_exists
    FailReason.INVALID_NAME -> R.string.fail_invalid
    FailReason.IO_ERROR -> R.string.fail_io
    FailReason.UNSAFE_ARCHIVE -> R.string.fail_unsafe
}

/** One text field dialog, used for rename, new folder and volume names. Selects the stem of a file name. */
@Composable
fun NameDialog(title: String, initial: String, confirm: String, allowBlank: Boolean = false, supporting: String? = null, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    val stemEnd = initial.lastIndexOf('.').takeIf { it > 0 } ?: initial.length
    var value by remember { mutableStateOf(TextFieldValue(initial, TextRange(0, stemEnd))) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val ok = allowBlank || (value.text.isNotBlank() && '/' !in value.text)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value, onValueChange = { value = it }, singleLine = true,
                label = { Text(stringResource(R.string.name_label)) },
                supportingText = supporting?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (ok) onConfirm(value.text) }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        },
        confirmButton = { Button(onClick = { onConfirm(value.text) }, enabled = ok) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
fun ConflictDialog(req: ConflictRequest) {
    var all by remember(req) { mutableStateOf(false) }
    fun answer(r: Resolution) { req.answer.complete(r to all) }
    AlertDialog(
        onDismissRequest = { answer(Resolution.SKIP) },
        title = { Text(stringResource(R.string.conflict_title, req.file.name)) },
        text = {
            Column {
                Text(req.file.parent.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth().clickable { all = !all }, verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(all, onCheckedChange = { all = it })
                    Text(stringResource(R.string.conflict_all))
                }
            }
        },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Button(onClick = { answer(Resolution.KEEP_BOTH) }) { Text(stringResource(R.string.conflict_keep)) }
                TextButton(onClick = { answer(Resolution.REPLACE) }) { Text(stringResource(R.string.conflict_replace), color = MaterialTheme.colorScheme.error) }
                TextButton(onClick = { answer(Resolution.SKIP) }) { Text(stringResource(R.string.conflict_skip)) }
            }
        },
    )
}

@Composable
fun DeleteDialog(count: Int, retentionDays: Int, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_title)) },
        text = { Text(stringResource(R.string.delete_body, retentionDays)) },
        confirmButton = {
            Button(onClick = onConfirm, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) {
                Text(stringResource(R.string.action_delete))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
fun PropertiesDialog(item: FileItem, count: suspend (File) -> Triple<Long, Int, Int>, onDismiss: () -> Unit) {
    var tree by remember(item.path) { mutableStateOf<Triple<Long, Int, Int>?>(null) }
    LaunchedEffect(item.path) { if (item.isDir) tree = count(File(item.path)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(item.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Prop(stringResource(R.string.props_location), File(item.path).parent.orEmpty())
                val size = if (item.isDir) tree?.first?.let { formatSize(it) } ?: stringResource(R.string.props_counting) else formatSize(item.size)
                Prop(stringResource(R.string.props_size), size)
                if (item.isDir) tree?.let { Prop(stringResource(R.string.props_contents), stringResource(R.string.props_files_folders, it.second, it.third)) }
                Prop(stringResource(R.string.props_modified), DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(item.modified)))
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
    )
}

@Composable
private fun Prop(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 2.dp))
    }
}
