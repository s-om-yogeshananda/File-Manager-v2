package com.filemanagerpro.app.ui.screens

import android.app.Activity
import android.app.WallpaperManager
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AColor
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.media.AudioManager
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.filemanagerpro.app.data.FileKind
import com.filemanagerpro.app.data.FileOps
import com.filemanagerpro.app.ui.ViewerViewModel
import com.filemanagerpro.app.ui.components.GlassChip
import com.filemanagerpro.app.ui.theme.FmColors
import com.filemanagerpro.app.util.FileUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

val TEXT_EXTS = setOf(
    "txt", "md", "json", "xml", "csv", "log", "html", "htm", "ini", "conf", "properties",
    "yml", "yaml", "kt", "java", "py", "js", "css", "sh", "gradle", "kts"
)

private fun viewerKind(path: String): String {
    val name = File(path).name
    val ext = FileOps.extOf(name)
    return when {
        FileOps.kindOf(name) == FileKind.IMAGE -> "image"
        FileOps.kindOf(name) == FileKind.VIDEO -> "video"
        FileOps.kindOf(name) == FileKind.AUDIO -> "audio"
        ext == "pdf" -> "pdf"
        ext in TEXT_EXTS -> "text"
        else -> "none"
    }
}

private fun Context.findActivity(): Activity? {
    var c: Context = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

@Composable
fun ViewerScreen(vm: ViewerViewModel, onBack: () -> Unit) {
    val list = vm.playlist
    if (list.isEmpty()) {
        Column(Modifier.fillMaxSize()) { ViewerHeader("Viewer", onBack, null) }
        return
    }
    val start = vm.index
    when (viewerKind(list[start])) {
        "image" -> ImageViewer(list, start, onBack)
        "video" -> VideoViewer(list[start], onBack)
        "audio" -> AudioViewer(list, start, onBack)
        "pdf" -> PdfViewer(list[start], onBack)
        "text" -> TextViewer(list[start], onBack)
        else -> Column(Modifier.fillMaxSize()) {
            ViewerHeader(File(list[start]).name, onBack, null)
            Text("This file type can't be previewed.", color = FmColors.TextSecondary, modifier = Modifier.padding(20.dp))
        }
    }
}

@Composable
private fun ViewerHeader(title: String, onBack: () -> Unit, share: File?, extra: @Composable () -> Unit = {}) {
    val ctx = LocalContext.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = FmColors.TextPrimary) }
        Text(title, Modifier.weight(1f), color = FmColors.TextPrimary, fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        extra()
        if (share != null) {
            IconButton(onClick = { FileUtils.share(ctx, listOf(share)) }) {
                Icon(Icons.Rounded.Share, "Share", tint = FmColors.TextPrimary)
            }
        }
    }
}

// ---------------------------------------------------------------- images + wallpaper

@Composable
private fun ImageViewer(paths: List<String>, start: Int, onBack: () -> Unit) {
    val pager = rememberPagerState(initialPage = start) { paths.size }
    var zoomed by remember { mutableStateOf(false) }
    var wallpaper by remember { mutableStateOf<String?>(null) }
    val current = paths[pager.currentPage.coerceIn(0, paths.size - 1)]
    Column(Modifier.fillMaxSize()) {
        ViewerHeader(File(current).name, onBack, File(current)) {
            IconButton(onClick = { wallpaper = current }) {
                Icon(Icons.Rounded.Wallpaper, "Set as wallpaper", tint = FmColors.TextPrimary)
            }
        }
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), userScrollEnabled = !zoomed) { page ->
            ZoomableImage(paths[page]) { zoomed = it }
        }
        Text("${pager.currentPage + 1} / ${paths.size}", color = FmColors.TextSecondary,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(10.dp))
    }
    wallpaper?.let { WallpaperDialog(it) { wallpaper = null } }
}

@Composable
private fun ZoomableImage(path: String, onZoom: (Boolean) -> Unit) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    Box(
        Modifier.fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val zoom = event.calculateZoom()
                        val pan = event.calculatePan()
                        // Only take over the gesture when zooming, so swiping between images still works at 1x.
                        if (zoom != 1f || scale > 1f) {
                            scale = (scale * zoom).coerceIn(1f, 6f)
                            val maxX = size.width * (scale - 1f) / 2f
                            val maxY = size.height * (scale - 1f) / 2f
                            offset = if (scale > 1f) {
                                Offset((offset.x + pan.x).coerceIn(-maxX, maxX), (offset.y + pan.y).coerceIn(-maxY, maxY))
                            } else Offset.Zero
                            onZoom(scale > 1f)
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = {
                    scale = if (scale > 1f) 1f else 2.5f
                    offset = Offset.Zero
                    onZoom(scale > 1f)
                })
            }
    ) {
        AsyncImage(
            model = File(path), contentDescription = null, contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().graphicsLayer(
                scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y
            )
        )
    }
}

private fun rotateByExif(path: String, bmp: Bitmap): Bitmap = try {
    val deg = when (ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
    if (deg == 0f) bmp else Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(deg) }, true)
} catch (e: Exception) {
    bmp
}

/** Returns null on success, or an error message. */
private fun applyWallpaper(ctx: Context, path: String, target: String): String? {
    return try {
        val dm = ctx.resources.displayMetrics
        val w = dm.widthPixels
        val h = dm.heightPixels
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        while (bounds.outWidth / sample > w * 2 && bounds.outHeight / sample > h * 2) sample *= 2
        val raw = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return "Could not read this image"
        val src = rotateByExif(path, raw)
        val targetRatio = w.toFloat() / h
        val srcRatio = src.width.toFloat() / src.height
        val cropped = if (srcRatio > targetRatio) {
            val nw = (src.height * targetRatio).toInt().coerceAtLeast(1)
            Bitmap.createBitmap(src, (src.width - nw) / 2, 0, nw, src.height)
        } else {
            val nh = (src.width / targetRatio).toInt().coerceAtLeast(1)
            Bitmap.createBitmap(src, 0, (src.height - nh) / 2, src.width, nh)
        }
        val flags = when (target) {
            "HOME" -> WallpaperManager.FLAG_SYSTEM
            "LOCK" -> WallpaperManager.FLAG_LOCK
            else -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
        }
        WallpaperManager.getInstance(ctx).setBitmap(cropped, null, true, flags)
        null
    } catch (e: OutOfMemoryError) {
        "This image is too large to use as a wallpaper"
    } catch (e: Exception) {
        e.message ?: "Could not set the wallpaper"
    }
}

@Composable
private fun WallpaperDialog(path: String, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val dm = ctx.resources.displayMetrics
    val ratio = dm.widthPixels.toFloat() / dm.heightPixels
    var target by remember { mutableStateOf("BOTH") }
    var busy by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = FmColors.Background) {
            Column(Modifier.fillMaxSize().systemBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Set as wallpaper", color = FmColors.TextPrimary, fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(16.dp))
                Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.fillMaxHeight().aspectRatio(ratio).clip(RoundedCornerShape(28.dp))
                            .border(2.dp, FmColors.GlassBorder, RoundedCornerShape(28.dp))
                    ) {
                        AsyncImage(model = File(path), contentDescription = "Preview", contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize())
                        if (target != "HOME") {
                            Text("12:30", color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Light,
                                modifier = Modifier.align(Alignment.TopCenter).padding(top = 48.dp))
                        } else {
                            Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 28.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                                repeat(4) { Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.35f))) }
                            }
                        }
                    }
                }
                Text("The preview shows how the image will be cropped to your screen.", color = FmColors.TextSecondary,
                    style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassChip("Home screen", target == "HOME") { target = "HOME" }
                    GlassChip("Lock screen", target == "LOCK") { target = "LOCK" }
                    GlassChip("Both", target == "BOTH") { target = "BOTH" }
                }
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") }
                    TextButton(
                        enabled = !busy,
                        onClick = {
                            busy = true
                            scope.launch {
                                val err = withContext(Dispatchers.IO) { applyWallpaper(ctx, path, target) }
                                busy = false
                                if (err == null) {
                                    Toast.makeText(ctx, "Wallpaper set", Toast.LENGTH_SHORT).show()
                                    onDismiss()
                                } else Toast.makeText(ctx, err, Toast.LENGTH_LONG).show()
                            }
                        }
                    ) { Text(if (busy) "Setting..." else "Set wallpaper", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- video with gestures

private fun fmtTime(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
}

@Composable
private fun VideoViewer(path: String, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val activity = remember { ctx.findActivity() }
    val audio = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val player = remember(path) {
        ExoPlayer.Builder(ctx).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.fromFile(File(path))))
            prepare()
            playWhenReady = true
        }
    }
    var playerView by remember { mutableStateOf<PlayerView?>(null) }
    var overlay by remember { mutableStateOf<String?>(null) }
    var enhancer by remember { mutableStateOf<LoudnessEnhancer?>(null) }
    var gain by remember { mutableIntStateOf(0) }
    var volLevel by remember {
        mutableFloatStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() /
            audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1))
    }
    var bright by remember {
        mutableFloatStateOf(
            activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: try {
                Settings.System.getInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS) / 255f
            } catch (e: Exception) { 0.5f }
        )
    }

    fun ensureEnhancer(session: Int) {
        try {
            enhancer?.release()
            enhancer = null
            if (session != C.AUDIO_SESSION_ID_UNSET) {
                enhancer = LoudnessEnhancer(session).also {
                    it.enabled = true
                    it.setTargetGain(gain)
                }
            }
        } catch (_: Exception) {
        }
    }

    fun applyVolume(v: Float) {
        val lv = v.coerceIn(0f, 2f)
        volLevel = lv
        try {
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, ((if (lv <= 1f) lv else 1f) * max).roundToInt(), 0)
        } catch (_: Exception) {
        }
        gain = if (lv > 1f) ((lv - 1f) * 1000f).toInt() else 0
        try { enhancer?.setTargetGain(gain) } catch (_: Exception) {}
        overlay = "Volume ${(lv * 100).roundToInt()}%" + if (lv > 1f) "  (boost)" else ""
    }

    fun applyBrightness(b: Float) {
        val v = b.coerceIn(0.02f, 1f)
        bright = v
        activity?.window?.let { w ->
            val lp = w.attributes
            lp.screenBrightness = v
            w.attributes = lp
        }
        overlay = "Brightness ${(v * 100).roundToInt()}%"
    }

    DisposableEffect(player) {
        val l = object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) { ensureEnhancer(audioSessionId) }
        }
        player.addListener(l)
        ensureEnhancer(player.audioSessionId)
        onDispose {
            player.removeListener(l)
            try { enhancer?.release() } catch (_: Exception) {}
            activity?.window?.let { w ->
                val lp = w.attributes
                lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                w.attributes = lp
            }
            player.release()
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { player.pause() }
    LaunchedEffect(overlay) {
        if (overlay != null) {
            delay(900)
            overlay = null
        }
    }

    Column(Modifier.fillMaxSize()) {
        ViewerHeader(File(path).name, onBack, File(path))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                factory = { c -> PlayerView(c).apply { this.player = player; useController = true; keepScreenOn = true; playerView = this } },
                modifier = Modifier.fillMaxSize()
            )
            // Gesture layer. The bottom strip is left free so the seek bar keeps working.
            Box(
                Modifier.fillMaxSize().padding(bottom = 88.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = {
                                playerView?.let { if (it.isControllerFullyVisible) it.hideController() else it.showController() }
                            },
                            onDoubleTap = { if (player.isPlaying) player.pause() else player.play() }
                        )
                    }
                    .pointerInput(Unit) {
                        var mode = 0 // 1 = seek, 2 = brightness (left), 3 = volume (right)
                        var total = Offset.Zero
                        var startX = 0f
                        var basePos = 0L
                        var seekTarget = 0L
                        var v0 = 0f
                        var b0 = 0f
                        detectDragGestures(
                            onDragStart = { o ->
                                mode = 0; total = Offset.Zero; startX = o.x
                                basePos = player.currentPosition; seekTarget = basePos
                                v0 = volLevel; b0 = bright
                            },
                            onDragEnd = { if (mode == 1) player.seekTo(seekTarget); mode = 0 },
                            onDragCancel = { mode = 0 },
                            onDrag = { change, drag ->
                                change.consume()
                                total += drag
                                if (mode == 0 && (abs(total.x) > 24f || abs(total.y) > 24f)) {
                                    mode = when {
                                        abs(total.x) > abs(total.y) -> 1
                                        startX < size.width / 2f -> 2
                                        else -> 3
                                    }
                                }
                                when (mode) {
                                    1 -> {
                                        val dur = player.duration
                                        val delta = (total.x / size.width * 120_000f).toLong()
                                        seekTarget = if (dur > 0) (basePos + delta).coerceIn(0L, dur) else (basePos + delta).coerceAtLeast(0L)
                                        overlay = fmtTime(seekTarget) + "   (" + (if (delta >= 0) "+" else "-") + abs(delta) / 1000 + "s)"
                                    }
                                    2 -> applyBrightness(b0 - total.y / size.height)
                                    3 -> applyVolume(v0 - total.y / size.height * 1.2f)
                                }
                            }
                        )
                    }
            )
            overlay?.let {
                Text(
                    it, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                    modifier = Modifier.align(Alignment.Center).clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = 0.65f)).padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }
    }
}

// ---------------------------------------------------------------- audio

@Composable
private fun AudioViewer(paths: List<String>, start: Int, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val player = remember(paths) {
        ExoPlayer.Builder(ctx).build().apply {
            setSeekParameters(SeekParameters.EXACT)
            setMediaItems(paths.map { MediaItem.fromUri(Uri.fromFile(File(it))) })
            seekTo(start, 0L)
            prepare()
            playWhenReady = true
        }
    }
    var playing by remember { mutableStateOf(true) }
    var cur by remember { mutableIntStateOf(start) }
    var pos by remember { mutableLongStateOf(0L) }
    var dur by remember { mutableLongStateOf(0L) }
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }

    DisposableEffect(player) {
        val l = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                cur = player.currentMediaItemIndex
                pos = 0L
            }
        }
        player.addListener(l)
        onDispose { player.removeListener(l); player.release() }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { player.pause() }
    LaunchedEffect(player) {
        while (true) {
            try {
                if (!dragging) pos = player.currentPosition
                dur = player.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: 0L
            } catch (_: Exception) {
            }
            delay(300)
        }
    }

    val safeCur = cur.coerceIn(0, paths.size - 1)
    Column(Modifier.fillMaxSize()) {
        ViewerHeader("Audio player", onBack, File(paths[safeCur]))
        Column(Modifier.padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(140.dp).clip(RoundedCornerShape(32.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.MusicNote, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(64.dp)) }
            Spacer(Modifier.height(16.dp))
            Text(File(paths[safeCur]).name, color = FmColors.TextPrimary, fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val shownPos = if (dragging) dragValue.toLong() else pos
            // Seeking is only enabled once the duration is known, and the seek is applied exactly once on release.
            Slider(
                value = shownPos.toFloat().coerceIn(0f, maxOf(dur, 1L).toFloat()),
                onValueChange = { dragging = true; dragValue = it },
                onValueChangeFinished = {
                    val target = dragValue.toLong()
                    player.seekTo(player.currentMediaItemIndex, target)
                    pos = target
                    dragging = false
                },
                valueRange = 0f..maxOf(dur, 1L).toFloat(),
                enabled = dur > 0
            )
            Row(Modifier.fillMaxWidth()) {
                Text(fmtTime(shownPos), color = FmColors.TextSecondary, style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.weight(1f))
                Text(fmtTime(dur), color = FmColors.TextSecondary, style = MaterialTheme.typography.labelMedium)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { player.seekToPreviousMediaItem() }) {
                    Icon(Icons.Rounded.SkipPrevious, "Previous", tint = FmColors.TextPrimary, modifier = Modifier.size(36.dp))
                }
                IconButton(onClick = { if (playing) player.pause() else player.play() }, modifier = Modifier.size(72.dp)) {
                    Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Play or pause",
                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp))
                }
                IconButton(onClick = { player.seekToNextMediaItem() }) {
                    Icon(Icons.Rounded.SkipNext, "Next", tint = FmColors.TextPrimary, modifier = Modifier.size(36.dp))
                }
            }
        }
        if (paths.size > 1) {
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp)) {
                itemsIndexed(paths) { i, p ->
                    Text(
                        File(p).name,
                        color = if (i == safeCur) MaterialTheme.colorScheme.primary else FmColors.TextPrimary,
                        fontWeight = if (i == safeCur) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .clickable { player.seekTo(i, 0L); player.play() }.padding(10.dp)
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- pdf with pinch zoom

private class PdfDoc(file: File) {
    private val pfd: ParcelFileDescriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    private val renderer = PdfRenderer(pfd)
    private val mutex = Mutex()
    private var closed = false
    val pageCount: Int = renderer.pageCount

    suspend fun render(index: Int, width: Int): Bitmap? = mutex.withLock {
        withContext(Dispatchers.IO) {
            if (closed) return@withContext null
            val page = renderer.openPage(index)
            try {
                val h = (width.toFloat() * page.height / page.width).toInt().coerceAtLeast(1)
                val bmp = Bitmap.createBitmap(width, h, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(AColor.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bmp
            } finally {
                page.close()
            }
        }
    }

    fun close() {
        closed = true
        try { renderer.close(); pfd.close() } catch (_: Exception) {}
    }
}

@Composable
private fun PdfViewer(path: String, onBack: () -> Unit) {
    val doc = remember(path) { runCatching { PdfDoc(File(path)) } }
    DisposableEffect(path) { onDispose { doc.getOrNull()?.close() } }
    val state = rememberLazyListState()
    val hScroll = rememberScrollState()
    val d = doc.getOrNull()
    val screenDp = LocalConfiguration.current.screenWidthDp
    val density = LocalDensity.current.density
    var zoom by remember { mutableFloatStateOf(1f) }   // committed zoom (pages are re-rendered at this size)
    var live by remember { mutableFloatStateOf(1f) }   // temporary scale while the fingers are still moving
    val widthPx = (screenDp * density * zoom).toInt().coerceIn(200, 2400)

    Column(Modifier.fillMaxSize()) {
        ViewerHeader(File(path).name, onBack, File(path)) {
            if (d != null) {
                TextButton(onClick = { zoom = (zoom - 0.5f).coerceAtLeast(1f) }) { Text("-", fontWeight = FontWeight.Bold) }
                Text("${state.firstVisibleItemIndex + 1}/${d.pageCount}", color = FmColors.TextSecondary,
                    style = MaterialTheme.typography.labelLarge)
                TextButton(onClick = { zoom = (zoom + 0.5f).coerceAtMost(4f) }) { Text("+", fontWeight = FontWeight.Bold) }
            }
        }
        if (d == null) {
            Text("Couldn't open this PDF (it may be protected or damaged).", color = FmColors.Danger,
                modifier = Modifier.padding(20.dp))
        } else {
            Box(
                Modifier.fillMaxSize()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val ev = awaitPointerEvent()
                                // Two fingers = pinch. One finger keeps scrolling the pages as normal.
                                if (ev.changes.size >= 2) {
                                    live = (live * ev.calculateZoom()).coerceIn(0.4f, 4f)
                                    ev.changes.forEach { it.consume() }
                                }
                            } while (ev.changes.any { it.pressed })
                            if (live != 1f) {
                                zoom = (zoom * live).coerceIn(1f, 4f)
                                live = 1f
                            }
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = { zoom = if (zoom > 1f) 1f else 2f })
                    }
            ) {
                Box(Modifier.fillMaxSize().horizontalScroll(hScroll).graphicsLayer(scaleX = live, scaleY = live)) {
                    LazyColumn(
                        Modifier.width((screenDp * zoom).dp).fillMaxHeight(),
                        state = state, verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(8.dp)
                    ) {
                        items(d.pageCount) { i ->
                            val bmp by produceState<Bitmap?>(null, i, widthPx) {
                                value = try { d.render(i, widthPx) } catch (e: Exception) { null }
                            }
                            val b = bmp
                            if (b != null) {
                                Image(b.asImageBitmap(), "Page ${i + 1}", Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth)
                            } else {
                                Box(Modifier.fillMaxWidth().height(360.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- text viewer + editor

@Composable
private fun TextViewer(path: String, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val file = File(path)
    var fontSize by remember { mutableFloatStateOf(13f) }
    var reload by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf(false) }
    var editText by remember { mutableStateOf("") }
    val canEdit = file.canWrite() && file.length() <= 1_000_000L

    val content by produceState<Pair<List<String>, String?>?>(null, path, reload) {
        value = withContext(Dispatchers.IO) {
            try {
                val head = file.inputStream().use { ins -> ByteArray(4096).let { b -> b.copyOf(maxOf(ins.read(b), 0)) } }
                if (head.any { it.toInt() == 0 }) {
                    emptyList<String>() to "This looks like a binary file, not text."
                } else {
                    val limit = 20000
                    val lines = file.bufferedReader().useLines { seq -> seq.take(limit + 1).toList() }
                    if (lines.size > limit) lines.take(limit) to "Showing the first $limit lines." else lines to null
                }
            } catch (e: Exception) {
                emptyList<String>() to "Couldn't read this file."
            }
        }
    }
    Column(Modifier.fillMaxSize()) {
        ViewerHeader(file.name, onBack, file) {
            if (editing) {
                TextButton(onClick = {
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) { try { file.writeText(editText); true } catch (e: Exception) { false } }
                        Toast.makeText(ctx, if (ok) "Saved" else "Could not save", Toast.LENGTH_SHORT).show()
                        if (ok) { editing = false; reload++ }
                    }
                }) { Text("Save", fontWeight = FontWeight.Bold) }
                TextButton(onClick = { editing = false }) { Text("Cancel") }
            } else {
                if (canEdit) TextButton(onClick = {
                    scope.launch {
                        editText = withContext(Dispatchers.IO) { try { file.readText() } catch (e: Exception) { "" } }
                        editing = true
                    }
                }) { Text("Edit") }
                TextButton(onClick = { fontSize = (fontSize - 1f).coerceAtLeast(9f) }) { Text("A-") }
                TextButton(onClick = { fontSize = (fontSize + 1f).coerceAtMost(28f) }) { Text("A+") }
            }
        }
        if (editing) {
            OutlinedTextField(
                value = editText, onValueChange = { editText = it },
                modifier = Modifier.fillMaxSize().padding(8.dp),
                textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = fontSize.sp, color = FmColors.TextPrimary),
                colors = fieldColors()
            )
        } else {
            val c = content
            if (c == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else {
                c.second?.let {
                    Text(it, color = FmColors.Accent, style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                }
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                    items(c.first.size) { i ->
                        Text(c.first[i].ifEmpty { " " }, color = FmColors.TextPrimary, fontFamily = FontFamily.Monospace,
                            fontSize = fontSize.sp, lineHeight = (fontSize + 5f).sp)
                    }
                }
            }
        }
    }
}
