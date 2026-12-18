package com.dellanio.easyfileexplorer.ops

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.dellanio.easyfileexplorer.data.fs.FileOps
import com.dellanio.easyfileexplorer.data.fs.OpResult
import com.dellanio.easyfileexplorer.data.fs.Progress
import com.dellanio.easyfileexplorer.data.fs.Resolution
import com.dellanio.easyfileexplorer.data.fs.ZipOps
import com.dellanio.easyfileexplorer.data.fs.uniqueName
import com.dellanio.easyfileexplorer.service.OperationService
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.File

enum class OpKind { COPY, MOVE, ZIP, UNZIP }

data class OpState(val kind: OpKind, val progress: Progress?, val result: OpResult?, val destDir: String) {
    val running: Boolean get() = result == null
}

/** A conflict waiting for the user's answer; the worker thread blocks on [answer]. */
class ConflictRequest(val file: File, val answer: CompletableDeferred<Pair<Resolution, Boolean>>)

/**
 * Runs one long file operation at a time, off the main thread, inside a foreground service so it
 * survives the app going to the background. The UI observes [state] and answers [conflict].
 */
class OperationManager(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val fileOps = FileOps()
    private val zipOps = ZipOps()

    private val _state = MutableStateFlow<OpState?>(null)
    val state: StateFlow<OpState?> = _state.asStateFlow()
    private val _conflict = MutableStateFlow<ConflictRequest?>(null)
    val conflict: StateFlow<ConflictRequest?> = _conflict.asStateFlow()

    @Volatile private var cancelled = false

    fun copy(sources: List<File>, dest: File) = run(OpKind.COPY, dest) { c, p, x -> fileOps.copy(sources, dest, c, p, x) }
    fun move(sources: List<File>, dest: File) = run(OpKind.MOVE, dest) { c, p, x -> fileOps.move(sources, dest, c, p, x) }
    fun zip(sources: List<File>, dest: File, baseName: String) = run(OpKind.ZIP, dest) { _, p, x ->
        zipOps.zip(sources, File(dest, uniqueName(dest, "$baseName.zip")), p, x)
    }
    fun unzip(zip: File, dest: File) = run(OpKind.UNZIP, dest) { c, p, x ->
        val out = File(dest, uniqueName(dest, zip.nameWithoutExtension)).apply { mkdirs() }
        zipOps.unzip(zip, out, c, p, x)
    }

    fun cancel() { cancelled = true; _conflict.value?.answer?.complete(Resolution.SKIP to true) }
    fun dismissResult() { if (_state.value?.running == false) _state.value = null }

    private fun run(
        kind: OpKind, dest: File,
        work: (onConflict: (File) -> Resolution, progress: (Progress) -> Unit, isCancelled: () -> Boolean) -> OpResult,
    ): Boolean {
        if (_state.value?.running == true) return false
        cancelled = false
        _state.value = OpState(kind, null, null, dest.path)
        ContextCompat.startForegroundService(context, Intent(context, OperationService::class.java))
        scope.launch {
            var applyAll: Resolution? = null
            var lastEmit = 0L
            val onConflict: (File) -> Resolution = { f ->
                applyAll ?: runBlocking {
                    val req = ConflictRequest(f, CompletableDeferred())
                    _conflict.value = req
                    val (res, all) = req.answer.await()
                    _conflict.value = null
                    if (all) applyAll = res
                    res
                }
            }
            val progress: (Progress) -> Unit = { p ->
                val now = System.currentTimeMillis()
                if (now - lastEmit > 120 || p.bytesDone == p.bytesTotal) {
                    lastEmit = now
                    _state.value = OpState(kind, p, null, dest.path)
                }
            }
            val result = runCatching { work(onConflict, progress) { cancelled } }
                .getOrElse { OpResult.Failed(com.dellanio.easyfileexplorer.data.fs.FailReason.IO_ERROR, it.message) }
            _state.value = OpState(kind, _state.value?.progress, result, dest.path)
        }
        return true
    }
}
