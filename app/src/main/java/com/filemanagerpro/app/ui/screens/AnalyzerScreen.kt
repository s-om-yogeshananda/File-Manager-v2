package com.filemanagerpro.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.filemanagerpro.app.data.AnalysisResult
import com.filemanagerpro.app.data.FileKind
import com.filemanagerpro.app.ui.AnalyzerViewModel
import com.filemanagerpro.app.ui.components.DonutChart
import com.filemanagerpro.app.ui.components.GhostButton
import com.filemanagerpro.app.ui.components.GlassCard
import com.filemanagerpro.app.ui.components.LegendRow
import com.filemanagerpro.app.ui.components.PrimaryButton
import com.filemanagerpro.app.ui.components.ScreenHeader
import com.filemanagerpro.app.ui.components.Segment
import com.filemanagerpro.app.ui.components.SectionLabel
import com.filemanagerpro.app.ui.theme.FmColors
import com.filemanagerpro.app.util.FileUtils
import com.filemanagerpro.app.util.formatBytes

private val kindOrder = listOf(
    FileKind.IMAGE to "Images", FileKind.VIDEO to "Videos", FileKind.AUDIO to "Audio",
    FileKind.DOCUMENT to "Documents", FileKind.APK to "APK files", FileKind.ARCHIVE to "Archives",
    FileKind.OTHER to "Other"
)

fun categorySegments(r: AnalysisResult): List<Segment> =
    kindOrder.map { (k, label) -> Segment(label, r.catBytes[k] ?: 0L, kindColor(k)) }

/** Progress / start card shown by tools that need a scan result. */
@Composable
fun ScanStatusCard(vm: AnalyzerViewModel) {
    GlassCard(Modifier.fillMaxWidth()) {
        if (vm.scanning) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(vm.phase + "...", color = FmColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                    Text("${vm.progress} files checked", color = FmColors.TextSecondary,
                        style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(Modifier.height(12.dp))
            GhostButton("Cancel", Modifier.fillMaxWidth()) { vm.cancelScan() }
        } else {
            Text("Analyze your storage", color = FmColors.TextPrimary, fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Scans shared storage on this device (nothing leaves your phone) to measure categories and " +
                    "find duplicates, large files and leftovers. Nothing is deleted without your confirmation.",
                color = FmColors.TextSecondary, style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(12.dp))
            PrimaryButton("Start scan", modifier = Modifier.fillMaxWidth()) { vm.scan() }
        }
    }
}

@Composable
fun AnalyzerScreen(vm: AnalyzerViewModel, onBack: () -> Unit, onOpenTool: (String) -> Unit) {
    val ctx = LocalContext.current
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(vm.message) {
        vm.message?.let { snack.showSnackbar(it); vm.consumeMessage() }
    }
    val r = vm.result
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            ScreenHeader("Storage Analyzer", onBack)
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (r == null || vm.scanning) ScanStatusCard(vm)
                if (r != null) {
                    GlassCard(Modifier.fillMaxWidth()) {
                        SectionLabel("Storage breakdown")
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                            DonutChart(categorySegments(r), formatBytes(ctx, r.totalBytes),
                                "${r.fileCount} files", Modifier.size(170.dp))
                        }
                        Spacer(Modifier.height(12.dp))
                        kindOrder.forEach { (k, label) ->
                            val cat = com.filemanagerpro.app.data.Cat.entries.firstOrNull { it.kind == k }
                            Box(if (cat != null) Modifier.clickable { onOpenTool("cat_" + cat.name) } else Modifier) {
                                LegendRow(kindColor(k), label, formatBytes(ctx, r.catBytes[k] ?: 0L),
                                    "${r.catCounts[k] ?: 0} files" + if (cat != null) "  -  tap to see files" else "")
                            }
                        }
                    }

                    GlassCard(Modifier.fillMaxWidth()) {
                        SectionLabel("Smart cleanup")
                        Text("Review each list and tick only what you want removed.",
                            color = FmColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(6.dp))
                        SuggestionRow("Duplicate files",
                            "${r.dupGroups.size} group(s), ${formatBytes(ctx, r.dupGroups.sumOf { it.wasted })} wasted") {
                            onOpenTool("duplicates")
                        }
                        SuggestionRow("Largest files",
                            "Top ${r.largestFiles.size}, ${formatBytes(ctx, r.largestFiles.sumOf { it.size })}") {
                            onOpenTool("large")
                        }
                        SuggestionRow("Large videos",
                            "${r.largeVideos.size} over 50 MB, ${formatBytes(ctx, r.largeVideos.sumOf { it.size })}") {
                            onOpenTool("videos")
                        }
                        SuggestionRow("Old downloads",
                            "${r.oldDownloads.size} untouched for 30+ days, ${formatBytes(ctx, r.oldDownloads.sumOf { it.size })}") {
                            onOpenTool("downloads")
                        }
                        SuggestionRow("Unused APK files",
                            "${r.unusedApks.size} already installed, ${formatBytes(ctx, r.unusedApks.sumOf { it.size })}") {
                            onOpenTool("unusedapk")
                        }
                        SuggestionRow("Junk files",
                            "${r.junk.size} found, ${formatBytes(ctx, r.junk.sumOf { it.size })}") { onOpenTool("junk") }
                        SuggestionRow("Empty folders", "${r.emptyFolders.size} found") { onOpenTool("empty") }
                        SuggestionRow("Largest folders", "Top ${r.largestFolders.size} by size") { onOpenTool("folders") }
                    }

                    Text("Scanned ${FileUtils.formatDate(r.scannedAt)}", color = FmColors.TextSecondary,
                        style = MaterialTheme.typography.bodySmall)
                    if (!vm.scanning) GhostButton("Scan again", Modifier.fillMaxWidth()) { vm.scan() }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).padding(8.dp))
    }
}

@Composable
private fun SuggestionRow(title: String, sub: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickableRow(onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = FmColors.TextPrimary, fontWeight = FontWeight.Medium)
            Text(sub, color = FmColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = FmColors.TextSecondary)
    }
}

private fun Modifier.clickableRow(onClick: () -> Unit): Modifier =
    this.then(Modifier.clickable(onClick = onClick))
