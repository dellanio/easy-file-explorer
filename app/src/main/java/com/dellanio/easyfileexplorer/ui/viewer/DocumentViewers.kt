package com.dellanio.easyfileexplorer.ui.viewer

import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.math.roundToInt
import android.widget.Toast
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
    val openWith = stringResource(R.string.action_open_with)
    val noApp = stringResource(R.string.no_app)
    // Survives rotation, so playback resumes where it was instead of from the start.
    var position by rememberSaveable(path) { mutableLongStateOf(0L) }
    val player = remember(path) {
        ExoPlayer.Builder(context).build().apply {
            setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(), true)
            setMediaItem(MediaItem.fromUri(FileIntents.uri(context, file)))
            seekTo(position)
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                if (!FileIntents.open(context, file, openWith)) Toast.makeText(context, noApp, Toast.LENGTH_SHORT).show()
                onClose()
            }
        }
        player.addListener(listener)
        onDispose { position = player.currentPosition; player.removeListener(listener); player.release() }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { position = player.currentPosition; player.pause() }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { PlayerView(it).apply { this.player = player; setShowNextButton(false); setShowPreviousButton(false); controllerShowTimeoutMs = 2500 } },
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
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
    val noApp = stringResource(R.string.no_app)
    val doc by produceState<Result<PdfDoc>?>(null, path) {
        // Not cancellable, so a document opened while the user leaves is still closed below.
        val r = withContext(NonCancellable + Dispatchers.IO) { runCatching { PdfDoc(file) } }
        if (!isActive) { r.getOrNull()?.close(); return@produceState }
        value = r
        awaitDispose { r.getOrNull()?.close() }
    }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).navigationBarsPadding()) {
        ViewerBar(file, onClose, dark = false)
        val result = doc
        val d = result?.getOrNull()
        if (d == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            if (result != null) LaunchedEffect(path) {
                if (!FileIntents.open(context, file, openWith)) Toast.makeText(context, noApp, Toast.LENGTH_SHORT).show()
                onClose()
            }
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
    private var closed = false
    val pageCount: Int = renderer.pageCount
    // Read once, on the thread that opens the document: PdfRenderer allows one open page at a time.
    val sizes: List<Pair<Int, Int>> = (0 until pageCount).map { i -> renderer.openPage(i).use { it.width to it.height } }

    fun ratio(i: Int): Float = sizes[i].let { (w, h) -> w.toFloat() / h.coerceAtLeast(1) }

    suspend fun render(i: Int, width: Int, maxPixels: Long = PdfSizing.MAX_PIXELS): Bitmap? = lock.withLock {
        if (closed) return@withLock null
        renderer.openPage(i).use { p ->
            val (bw, bh) = PdfSizing.bitmapSize(width, p.width, p.height, maxPixels)
            Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888).also {
                it.eraseColor(AColor.WHITE)
                p.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            }
        }
    }

    /** Waits for a page being drawn, then closes; runs on its own scope because the screen is already gone. */
    fun close() {
        CoroutineScope(Dispatchers.IO).launch {
            lock.withLock { closed = true; runCatching { renderer.close() }; runCatching { fd.close() } }
        }
    }
}

@OptIn(kotlinx.coroutines.FlowPreview::class)
@Composable
private fun PdfPage(doc: PdfDoc, index: Int) {
    val ratio = remember(doc, index) { doc.ratio(index) }
    val width = LocalResources.current.displayMetrics.widthPixels
    val zoom = rememberZoomableState()
    // Pinch-zoom only enlarges the screen-width bitmap; once the zoom settles, the page is drawn again at
    // that scale (up to 3x, within the zoomed-page memory budget) so text stays sharp.
    val scale by produceState(1f, zoom) {
        snapshotFlow { zoom.contentTransformation.scale.scaleX }
            .map { s -> if (s < 1.2f) 1f else minOf(3f, (s * 2).roundToInt() / 2f) }
            .distinctUntilChanged().debounce(250).collect { value = it }
    }
    val base by produceState<ImageBitmap?>(null, doc, index) {
        value = withContext(Dispatchers.IO) { runCatching { doc.render(index, width)?.asImageBitmap() }.getOrNull() }
    }
    val sharp by produceState<ImageBitmap?>(null, doc, index, scale) {
        value = if (scale <= 1f) null else withContext(Dispatchers.IO) {
            runCatching { doc.render(index, (width * scale).toInt(), PdfSizing.MAX_PIXELS_ZOOMED)?.asImageBitmap() }.getOrNull()
        }
    }
    Box(Modifier.fillMaxWidth().aspectRatio(ratio).background(Color.White).zoomable(zoom)) {
        (sharp ?: base)?.let { Image(it, stringResource(R.string.viewer_pdf_page, index + 1, doc.pageCount), Modifier.fillMaxSize()) }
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
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).navigationBarsPadding()) {
        ViewerBar(file, onClose, dark = false)
        val p = preview ?: return@Column Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        val chunks = remember(p) { TextPreview.chunks(p.text) }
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
