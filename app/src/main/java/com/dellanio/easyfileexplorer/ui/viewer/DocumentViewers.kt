package com.dellanio.easyfileexplorer.ui.viewer

import android.graphics.Bitmap
import android.graphics.Color as AColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.annotation.OptIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.dellanio.easyfileexplorer.R
import com.dellanio.easyfileexplorer.util.FileIntents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import me.saket.telephoto.zoomable.rememberZoomableState
import me.saket.telephoto.zoomable.zoomable
import java.io.File

/** Name, back and "open with" on top of every built-in viewer. */
@Composable
private fun ViewerBar(file: File, onClose: () -> Unit, dark: Boolean) {
    val context = LocalContext.current
    val openWith = stringResource(R.string.action_open_with)
    val tint = if (dark) Color.White else MaterialTheme.colorScheme.onSurface
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back), tint = tint) }
        Text(file.name, color = tint, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.MiddleEllipsis, modifier = Modifier.weight(1f))
        IconButton(onClick = { FileIntents.open(context, file, openWith) }) { Icon(Icons.AutoMirrored.Rounded.OpenInNew, openWith, tint = tint) }
    }
}

/** Video and audio with Media3's own controls: play, pause, seek bar and time. */
@OptIn(UnstableApi::class)
@Composable
fun MediaViewerScreen(path: String, onClose: () -> Unit) {
    val context = LocalContext.current
    val file = remember(path) { File(path) }
    val player = remember(path) {
        ExoPlayer.Builder(context).build().apply { setMediaItem(MediaItem.fromUri(FileIntents.uri(context, file))); prepare(); playWhenReady = true }
    }
    DisposableEffect(player) { onDispose { player.release() } }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { PlayerView(it).apply { this.player = player; setShowNextButton(false); setShowPreviousButton(false); controllerShowTimeoutMs = 2500 } },
            modifier = Modifier.fillMaxSize(),
        )
        ViewerBar(file, onClose, dark = true)
    }
}

/** PDF pages rendered by Android's PdfRenderer; a page zooms with two fingers. Protected PDFs go to "open with". */
@Composable
fun PdfViewerScreen(path: String, onClose: () -> Unit) {
    val context = LocalContext.current
    val file = remember(path) { File(path) }
    val openWith = stringResource(R.string.action_open_with)
    // null while loading; failure (a password or a damaged file) hands the PDF to another app.
    val doc by produceState<Result<PdfDoc>?>(null, path) {
        value = withContext(Dispatchers.IO) { runCatching { PdfDoc(file) } }
        awaitDispose { value?.getOrNull()?.close() }
    }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        ViewerBar(file, onClose, dark = false)
        val result = doc
        val d = result?.getOrNull()
        if (d == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            if (result != null) LaunchedEffect(path) { FileIntents.open(context, file, openWith); onClose() }
            return@Column
        }
        LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(d.pageCount) { i -> PdfPage(d, i) }
        }
    }
}

private class PdfDoc(file: File) {
    private val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    private val renderer = try { PdfRenderer(fd) } catch (e: Exception) { fd.close(); throw e }
    private val lock = Mutex()
    val pageCount: Int get() = renderer.pageCount

    fun ratio(i: Int): Float = renderer.openPage(i).use { it.width.toFloat() / it.height }

    suspend fun render(i: Int, width: Int): Bitmap = lock.withLock {
        renderer.openPage(i).use { p ->
            val h = (width.toFloat() * p.height / p.width).toInt().coerceAtLeast(1)
            Bitmap.createBitmap(width, h, Bitmap.Config.ARGB_8888).also {
                it.eraseColor(AColor.WHITE)
                p.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            }
        }
    }

    fun close() { runCatching { renderer.close() }; runCatching { fd.close() } }
}

@Composable
private fun PdfPage(doc: PdfDoc, index: Int) {
    val ratio = remember(doc, index) { runCatching { doc.ratio(index) }.getOrDefault(0.707f) }
    val width = LocalResources.current.displayMetrics.widthPixels
    val bmp by produceState<ImageBitmap?>(null, doc, index) {
        value = withContext(Dispatchers.IO) { runCatching { doc.render(index, width).asImageBitmap() }.getOrNull() }
    }
    Box(Modifier.fillMaxWidth().aspectRatio(ratio).background(Color.White).zoomable(rememberZoomableState())) {
        bmp?.let { Image(it, stringResource(R.string.viewer_pdf_page, index + 1, doc.pageCount), Modifier.fillMaxSize()) }
    }
}

/** Read-only text up to 1 MB, with a note when the file was cut. */
@Composable
fun TextViewerScreen(path: String, onClose: () -> Unit) {
    val file = remember(path) { File(path) }
    val preview by produceState<TextPreview?>(null, path) {
        value = withContext(Dispatchers.IO) { runCatching { TextPreview.read(file) }.getOrDefault(TextPreview("", false)) }
    }
    val mono = file.extension.lowercase() in setOf("json", "log", "csv", "xml")
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        ViewerBar(file, onClose, dark = false)
        val p = preview ?: return@Column Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        val chunks = remember(p) { p.text.lines().chunked(200).map { it.joinToString("\n") } }
        SelectionContainer {
            LazyColumn(contentPadding = PaddingValues(16.dp)) {
                if (p.truncated) item {
                    Text(stringResource(R.string.viewer_text_cut), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 12.dp))
                }
                items(chunks) { c ->
                    Text(c, style = MaterialTheme.typography.bodyMedium, fontFamily = if (mono) FontFamily.Monospace else null)
                }
            }
        }
    }
}
