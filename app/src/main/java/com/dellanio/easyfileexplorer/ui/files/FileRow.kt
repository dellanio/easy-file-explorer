package com.dellanio.easyfileexplorer.ui.files

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.dellanio.easyfileexplorer.R
import com.dellanio.easyfileexplorer.data.fs.Category
import com.dellanio.easyfileexplorer.data.fs.FileItem
import com.dellanio.easyfileexplorer.util.formatSize
import java.io.File
import java.text.DateFormat
import java.util.Date
import androidx.compose.ui.res.pluralStringResource

fun Category.icon(): ImageVector = when (this) {
    Category.FOLDER -> Icons.Rounded.Folder
    Category.IMAGE -> Icons.Rounded.Image
    Category.VIDEO -> Icons.Rounded.Movie
    Category.AUDIO -> Icons.Rounded.AudioFile
    Category.DOCUMENT -> Icons.Rounded.Description
    Category.APK -> Icons.Rounded.Android
    Category.ARCHIVE -> Icons.Rounded.FolderZip
    Category.OTHER -> Icons.AutoMirrored.Rounded.InsertDriveFile
}

/** Thumbnail for images and videos, else the category icon on a track-colored rounded square. */
@Composable
fun FileThumb(item: FileItem, size: Dp, modifier: Modifier = Modifier, corner: Dp = 12.dp) {
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(corner)
    Box(
        modifier.size(size).clip(shape).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        Icon(item.category.icon(), null, Modifier.size(size * 0.45f), tint = MaterialTheme.colorScheme.onSurface)
        if (item.category == Category.IMAGE || item.category == Category.VIDEO) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current).data(File(item.path)).crossfade(true).build(),
                contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun itemSubtitle(item: FileItem): String {
    val date = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(item.modified))
    return if (item.isDir) {
        val n = item.childCount
        if (n == null) date else pluralStringResource(R.plurals.items_count, n, n) + " · " + date
    } else formatSize(item.size) + " · " + date
}

@Composable
private fun SelectMark(selected: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier.size(24.dp).clip(CircleShape)
            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
            .border(1.5.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape),
        contentAlignment = Alignment.Center,
    ) { if (selected) Icon(Icons.Rounded.Check, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimary) }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileRow(item: FileItem, selected: Boolean, selecting: Boolean, onClick: () -> Unit, onLongClick: () -> Unit, subtitle: String? = null) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp)
            .background(if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        FileThumb(item, 44.dp)
        Column(Modifier.weight(1f)) {
            Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
            Text(
                subtitle ?: itemSubtitle(item), style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (selecting) SelectMark(selected)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileTile(item: FileItem, selected: Boolean, selecting: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    Column(
        Modifier.clip(MaterialTheme.shapes.medium)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .semantics { this.selected = selected }
            .padding(4.dp),
    ) {
        Box {
            FileThumb(item, 200.dp, Modifier.fillMaxWidth().aspectRatio(1f), corner = 20.dp)
            if (selecting) SelectMark(selected, Modifier.align(Alignment.TopEnd).padding(8.dp))
        }
        Text(
            item.name, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp),
        )
    }
}
