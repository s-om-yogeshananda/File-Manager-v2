package com.filemanagerpro.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.filemanagerpro.app.data.AnalysisResult
import com.filemanagerpro.app.data.AppSettings
import com.filemanagerpro.app.data.Cat
import com.filemanagerpro.app.data.FileKind
import com.filemanagerpro.app.data.FileOps
import com.filemanagerpro.app.ui.components.CategoryGrid
import com.filemanagerpro.app.ui.components.GlassCard
import com.filemanagerpro.app.ui.components.LegendRow
import com.filemanagerpro.app.ui.components.PrimaryButton
import com.filemanagerpro.app.ui.components.SectionLabel
import com.filemanagerpro.app.ui.components.StackedBar
import com.filemanagerpro.app.ui.navigation.Routes
import com.filemanagerpro.app.ui.theme.FmColors
import com.filemanagerpro.app.util.Access
import com.filemanagerpro.app.util.formatBytes
import com.filemanagerpro.app.util.shortPath
import java.io.File
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    onOpenTab: (String) -> Unit,
    onOpenRecycle: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenSearch: () -> Unit,
    breakdown: AnalysisResult?,
    onOpenAnalyzer: () -> Unit,
    settings: AppSettings,
    onOpenPath: (String) -> Unit,
    onOpenCategory: (Cat) -> Unit,
    onOpenVault: () -> Unit,
    onOpenSaf: () -> Unit
) {
    val ctx = LocalContext.current
    var storage by remember { mutableStateOf(Access.readStorage()) }
    var hasAccess by remember { mutableStateOf(Access.hasStorage(ctx)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        storage = Access.readStorage()
        hasAccess = Access.hasStorage(ctx)
    }
    val accent = MaterialTheme.colorScheme.primary

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // Colourful header panel with the storage ring, like the reference design.
        Column(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                .background(Brush.linearGradient(listOf(accent, lerp(accent, Color.Black, 0.45f))))
                .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.Folder, null, tint = Color.White) }
                Spacer(Modifier.width(12.dp))
                Text("File Manager Pro", Modifier.weight(1f), color = Color.White, fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onOpenSearch) { Icon(Icons.Rounded.Search, "Search", tint = Color.White) }
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                StorageRing(storage.usedFraction, Modifier.size(120.dp))
                Spacer(Modifier.width(20.dp))
                Column {
                    Text("Internal Storage", color = Color.White, fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium)
                    Text("${formatBytes(ctx, storage.used)} / ${formatBytes(ctx, storage.total)}",
                        color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodyMedium)
                    Text("${formatBytes(ctx, storage.free)} free", color = Color.White.copy(alpha = 0.75f),
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            GlassCard(Modifier.fillMaxWidth()) { CategoryGrid(onOpenCategory) }

            GlassCard(onClick = onOpenSearch) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Search, null, tint = FmColors.TextSecondary)
                    Spacer(Modifier.width(12.dp))
                    Text("Search files, folders, apps", color = FmColors.TextSecondary)
                }
            }

            if (!hasAccess) {
                GlassCard(onClick = onOpenPermissions) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lock, null, tint = FmColors.Danger)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("File access is off", color = FmColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                            Text("Tap to see why it's needed and enable it.", color = FmColors.TextSecondary,
                                style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            GlassCard {
                SectionLabel("Storage breakdown")
                if (breakdown == null) {
                    Text("Run the Storage Analyzer to see how much space images, videos, audio, documents and other files use.",
                        color = FmColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.size(12.dp))
                    PrimaryButton("Analyze storage", modifier = Modifier.fillMaxWidth(), onClick = onOpenAnalyzer)
                } else {
                    val segs = categorySegments(breakdown)
                    StackedBar(segs)
                    Spacer(Modifier.size(8.dp))
                    segs.forEach { LegendRow(it.color, it.label, formatBytes(ctx, it.value)) }
                    Spacer(Modifier.size(6.dp))
                    Text("Open analyzer for details and cleanup", color = accent, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable(onClick = onOpenAnalyzer))
                }
            }

            val favs = settings.favorites.map { File(it) }.filter { it.exists() }.take(6)
            val recentOpened = settings.recent.map { File(it) }.filter { it.exists() }.take(5)
            val recentDownloads = remember(storage, hasAccess) {
                if (!hasAccess) emptyList() else {
                    val dl = File(Access.readRoot(), "Download")
                    (dl.listFiles() ?: emptyArray()).filter { it.isFile && !it.name.startsWith(".") }
                        .sortedByDescending { it.lastModified() }.take(5)
                }
            }
            if (favs.isNotEmpty()) PathCard("Favourites", favs, onOpenPath)
            if (recentOpened.isNotEmpty()) PathCard("Recently opened", recentOpened, onOpenPath)
            if (recentDownloads.isNotEmpty()) PathCard("Recent downloads", recentDownloads, onOpenPath)

            SectionLabel("Quick access")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Shortcut(Icons.Rounded.Delete, "Recycle Bin", Modifier.weight(1f), onOpenRecycle)
                Shortcut(Icons.Rounded.Lock, "Vault", Modifier.weight(1f), onOpenVault)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Shortcut(Icons.Rounded.Android, "Android folders", Modifier.weight(1f), onOpenSaf)
                Shortcut(Icons.Rounded.PieChart, "Analyzer", Modifier.weight(1f), onOpenAnalyzer)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun Shortcut(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    GlassCard(modifier = modifier, onClick = onClick) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
        Spacer(Modifier.size(10.dp))
        Text(label, color = FmColors.TextPrimary, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun StorageRing(fraction: Float, modifier: Modifier = Modifier) {
    val anim by animateFloatAsState(fraction, tween(900), label = "storageRing")
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 13.dp.toPx()
            val topLeft = Offset(stroke / 2, stroke / 2)
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = Color.White.copy(alpha = 0.25f), startAngle = -90f, sweepAngle = 360f,
                useCenter = false, topLeft = topLeft, size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = Color.White, startAngle = -90f, sweepAngle = 360f * anim,
                useCenter = false, topLeft = topLeft, size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
        }
        Text("${(anim * 100).roundToInt()}%", color = Color.White,
            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PathCard(title: String, files: List<File>, onOpen: (String) -> Unit) {
    GlassCard {
        SectionLabel(title)
        files.forEach { f ->
            val kind = if (f.isDirectory) FileKind.FOLDER else FileOps.kindOf(f.name)
            Row(
                Modifier.fillMaxWidth().clickable { onOpen(f.path) }.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(kindIcon(kind), null, tint = kindColor(kind))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(f.name, color = FmColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(shortPath(f.parent ?: ""), color = FmColors.TextSecondary,
                        style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
