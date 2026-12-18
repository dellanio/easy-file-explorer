package com.dellanio.easyfileexplorer.data.trash

import java.io.File

/** Restores each entry, going on after a failure; returns how many could not be restored. */
fun restoreAll(entries: List<Pair<File, TrashEntry>>, restore: (File, TrashEntry) -> Result<File> = { root, e -> TrashStore(root).restore(e) }): Int =
    entries.count { (root, e) -> runCatching { restore(root, e) }.getOrElse { Result.failure(it) }.isFailure }
