package com.dellanio.easyfileexplorer.ui.files

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dellanio.easyfileexplorer.R

data class MenuAction(val label: String, val onClick: () -> Unit)

/** Black floating bar shown while items are selected: the main actions as icons, the rest in a menu. */
@Composable
fun SelectionBar(
    onCopy: () -> Unit, onMove: () -> Unit, onShare: (() -> Unit)?, onDelete: () -> Unit,
    more: List<MenuAction>, modifier: Modifier = Modifier,
) {
    Surface(modifier, shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary, shadowElevation = 6.dp) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            BarButton(Icons.Rounded.ContentCopy, stringResource(R.string.action_copy), onCopy)
            BarButton(Icons.AutoMirrored.Rounded.DriveFileMove, stringResource(R.string.action_move), onMove)
            if (onShare != null) BarButton(Icons.Rounded.Share, stringResource(R.string.action_share), onShare)
            BarButton(Icons.Rounded.DeleteOutline, stringResource(R.string.action_delete), onDelete)
            var open by remember { mutableStateOf(false) }
            Box {
                BarButton(Icons.Rounded.MoreVert, stringResource(R.string.action_more)) { open = true }
                DropdownMenu(open, onDismissRequest = { open = false }) {
                    more.forEach { a -> DropdownMenuItem(text = { Text(a.label) }, onClick = { open = false; a.onClick() }) }
                }
            }
        }
    }
}

@Composable
private fun BarButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(min = 64.dp)) {
        IconButton(onClick = onClick) { Icon(icon, label) }
    }
}

/** Bar shown while copied/moved items wait for a destination. */
@Composable
fun PasteBar(move: Boolean, count: Int, canPaste: Boolean, onPaste: () -> Unit, onCancel: () -> Unit, modifier: Modifier = Modifier) {
    Surface(modifier, shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary, shadowElevation = 6.dp) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(androidx.compose.ui.res.pluralStringResource(R.plurals.op_items, count, count), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.paste_pick), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f))
            }
            androidx.compose.material3.TextButton(onClick = onCancel) { Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onPrimary) }
            androidx.compose.material3.Button(
                onClick = onPaste, enabled = canPaste,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary, contentColor = MaterialTheme.colorScheme.onTertiary),
            ) { Text(stringResource(if (move) R.string.action_move_here else R.string.action_paste_here)) }
        }
    }
}
