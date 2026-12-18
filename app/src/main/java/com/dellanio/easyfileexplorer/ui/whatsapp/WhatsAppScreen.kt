package com.dellanio.easyfileexplorer.ui.whatsapp

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Gif
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dellanio.easyfileexplorer.R
import com.dellanio.easyfileexplorer.data.clean.WaAge
import com.dellanio.easyfileexplorer.data.clean.WaType
import com.dellanio.easyfileexplorer.data.clean.WhatsAppMedia
import com.dellanio.easyfileexplorer.data.fs.FileItem
import com.dellanio.easyfileexplorer.ui.components.SectionCard
import com.dellanio.easyfileexplorer.ui.components.SegmentedPill
import com.dellanio.easyfileexplorer.ui.components.itemsLabel
import com.dellanio.easyfileexplorer.ui.components.rememberHumanPath
import com.dellanio.easyfileexplorer.ui.files.FileThumb
import com.dellanio.easyfileexplorer.ui.theme.EasyTheme
import com.dellanio.easyfileexplorer.util.categoryOf
import com.dellanio.easyfileexplorer.util.formatSize
import java.io.File

fun WaType.title(): Int = when (this) {
    WaType.IMAGES -> R.string.wa_images; WaType.VIDEOS -> R.string.wa_videos; WaType.AUDIO -> R.string.wa_audio
    WaType.VOICE_NOTES -> R.string.wa_voice; WaType.DOCUMENTS -> R.string.wa_documents; WaType.STICKERS -> R.string.wa_stickers
    WaType.GIFS -> R.string.wa_gifs
}

private fun WaType.icon(): ImageVector = when (this) {
    WaType.IMAGES -> Icons.Rounded.Image; WaType.VIDEOS -> Icons.Rounded.Videocam; WaType.AUDIO -> Icons.Rounded.Audiotrack
    WaType.VOICE_NOTES -> Icons.Rounded.Mic; WaType.DOCUMENTS -> Icons.Rounded.Description; WaType.STICKERS -> Icons.Rounded.EmojiEmotions
    WaType.GIFS -> Icons.Rounded.Gif
}

@Composable
private fun AgePill(age: WaAge, onSelect: (WaAge) -> Unit) = SegmentedPill(
    listOf(
        WaAge.ALL to stringResource(R.string.wa_age_all), WaAge.OVER_3_MONTHS to stringResource(R.string.wa_age_3m),
        WaAge.OVER_6_MONTHS to stringResource(R.string.wa_age_6m), WaAge.OVER_1_YEAR to stringResource(R.string.wa_age_1y),
    ), age, onSelect,
)

/** WhatsApp media by kind with its size; the age pill keeps only files older than the chosen time. */
@Composable
fun WhatsAppScreen(onOpenType: (WaType) -> Unit, onClose: () -> Unit, vm: WhatsAppViewModel) {
    val s by vm.state.collectAsState()
    val summary = remember(s) { WhatsAppMedia.summarize(s.files, s.age, System.currentTimeMillis()) }
    LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back)) }
                Text(stringResource(R.string.wa_title), style = MaterialTheme.typography.headlineSmall)
            }
            Text(stringResource(R.string.wa_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item { AgePill(s.age, vm::setAge) }
        if (s.loading) item {
            Text(stringResource(R.string.wa_scanning), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(Modifier.fillMaxWidth(), color = EasyTheme.colors.accent, trackColor = EasyTheme.colors.track)
        } else if (s.files.isEmpty()) item {
            Text(stringResource(R.string.wa_none), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
        } else {
            item {
                SectionCard(Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.wa_total), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatSize(summary.values.sumOf { it.bytes }), style = MaterialTheme.typography.displaySmall)
                }
            }
            items(WaType.entries.toList(), key = { it.name }) { t ->
                val sum = summary[t]
                SectionCard(Modifier.fillMaxWidth(), onClick = if (sum != null) ({ vm.clearPicked(); onOpenType(t) }) else null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(t.icon(), null, Modifier.size(24.dp))
                        Spacer(Modifier.width(14.dp))
                        Text(stringResource(t.title()), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(formatSize(sum?.bytes ?: 0), style = MaterialTheme.typography.titleMedium)
                            Text(itemsLabel(sum?.count ?: 0), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

/** Review the files of one kind; nothing starts selected and the only action is the trash. */
@Composable
fun WhatsAppReviewScreen(type: WaType, onClose: () -> Unit, vm: WhatsAppViewModel) {
    val s by vm.state.collectAsState()
    val picked by vm.picked.collectAsState()
    val progress by vm.progress.collectAsState()
    val context = LocalContext.current
    val res = LocalResources.current
    val list = remember(s, type) { vm.filesOf(type) }
    val pickedSize = list.filter { it.path in picked }.sumOf { it.size }
    val humanPath = rememberHumanPath()

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(start = 4.dp, end = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back)) }
            Text(stringResource(type.title()), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            val all = list.isNotEmpty() && list.all { it.path in picked }
            TextButton(onClick = { vm.selectAll(list, !all) }) { Text(stringResource(R.string.action_select_all), color = MaterialTheme.colorScheme.onSurface) }
        }
        Box(Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) { AgePill(s.age, vm::setAge) }
        Box(Modifier.weight(1f)) {
            LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
                items(list, key = { it.path }) { w ->
                    val f = File(w.path)
                    val item = FileItem(w.path, f.name, false, w.size, w.modified, null, false, true, categoryOf(f.name))
                    val checked = w.path in picked
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable { vm.toggle(w.path) }.padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        FileThumb(item, 44.dp)
                        Column(Modifier.weight(1f)) {
                            Text(f.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
                            Text(android.text.format.DateUtils.getRelativeTimeSpanString(w.modified).toString() + " · " + humanPath(f.parent.orEmpty()),
                                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(formatSize(w.size), style = MaterialTheme.typography.labelLarge)
                        Checkbox(checked, onCheckedChange = { vm.toggle(w.path) }, colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary))
                    }
                }
            }
        }
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 6.dp) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                val p = progress
                if (p != null) {
                    Text(stringResource(R.string.wa_moving, p.first, p.second), style = MaterialTheme.typography.titleSmall)
                    LinearProgressIndicator(
                        progress = { if (p.second == 0) 0f else p.first.toFloat() / p.second },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp), color = EasyTheme.colors.accent, trackColor = EasyTheme.colors.track,
                    )
                } else Text(stringResource(R.string.review_selected, formatSize(pickedSize)), style = MaterialTheme.typography.titleSmall)
                Button(
                    onClick = {
                        vm.trash(type) { n -> Toast.makeText(context, res.getQuantityString(R.plurals.wa_trashed, n, n), Toast.LENGTH_SHORT).show() }
                    },
                    enabled = picked.isNotEmpty() && progress == null, modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                ) { Text(stringResource(R.string.review_move_trash)) }
            }
        }
    }
}
