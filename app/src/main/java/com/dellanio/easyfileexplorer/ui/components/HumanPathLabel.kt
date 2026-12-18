package com.dellanio.easyfileexplorer.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.dellanio.easyfileexplorer.EasyApp
import com.dellanio.easyfileexplorer.R
import com.dellanio.easyfileexplorer.util.humanPath

/** Turns a path into "Internal › Download" using the mounted volumes' names. */
@Composable
fun rememberHumanPath(): (String) -> String {
    val app = LocalContext.current.applicationContext as EasyApp
    val volumes by app.volumes.volumes.collectAsState()
    val internal = stringResource(R.string.block_internal)
    return remember(volumes, internal) {
        val roots = volumes.map { it.root.path to if (it.removable) it.label else internal }
        val label: (String) -> String = { path -> humanPath(path, roots) }
        label
    }
}
