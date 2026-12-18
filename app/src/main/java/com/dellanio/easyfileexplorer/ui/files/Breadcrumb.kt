package com.dellanio.easyfileexplorer.ui.files

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dellanio.easyfileexplorer.data.storage.Volume
import java.io.File

/** Volume label, then each folder down to [dir]; every segment opens its folder. Scrolls to the end. */
@Composable
fun Breadcrumb(dir: File, volume: Volume?, onOpen: (File) -> Unit, modifier: Modifier = Modifier) {
    val root = volume?.root
    val segments = buildList {
        var f: File? = dir
        while (f != null) {
            add(f)
            if (root != null && f.absolutePath == root.absolutePath) break
            f = f.parentFile
        }
    }.reversed()
    val scroll = rememberScrollState()
    LaunchedEffect(dir) { scroll.scrollTo(scroll.maxValue) }
    Row(modifier.horizontalScroll(scroll), verticalAlignment = Alignment.CenterVertically) {
        segments.forEachIndexed { i, f ->
            val last = i == segments.lastIndex
            val label = if (i == 0 && volume != null) volume.label else f.name
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (last) FontWeight.SemiBold else FontWeight.Medium,
                color = if (last) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clip(CircleShape).clickable { onOpen(f) }.heightIn(min = 48.dp).padding(horizontal = 10.dp, vertical = 10.dp),
            )
            if (!last) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
