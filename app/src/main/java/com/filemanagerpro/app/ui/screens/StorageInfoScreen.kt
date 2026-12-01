package com.filemanagerpro.app.ui.screens

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.StatFs
import android.os.storage.StorageManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.filemanagerpro.app.ui.components.GlassCard
import com.filemanagerpro.app.ui.components.ScreenHeader
import com.filemanagerpro.app.ui.components.SectionLabel
import com.filemanagerpro.app.ui.theme.FmColors
import com.filemanagerpro.app.util.Access
import com.filemanagerpro.app.util.formatBytes

@Composable
fun StorageInfoScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val internal = remember { Access.readStorage() }
    val ram = remember {
        val mi = ActivityManager.MemoryInfo()
        (ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi)
        mi.totalMem
    }
    val volumes = remember {
        val sm = ctx.getSystemService(Context.STORAGE_SERVICE) as StorageManager
        sm.storageVolumes.map { v ->
            val sizes = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    v.directory?.let { StatFs(it.path).let { s -> s.totalBytes to s.availableBytes } }
                } else null
            } catch (e: Exception) { null }
            Triple(v.getDescription(ctx) + if (v.isPrimary) " (primary)" else if (v.isRemovable) " (removable)" else "",
                v.state, sizes)
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenHeader("Storage Information", onBack)
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            GlassCard(Modifier.fillMaxWidth()) {
                SectionLabel("Internal storage")
                Line("Total", formatBytes(ctx, internal.total))
                Line("Used", formatBytes(ctx, internal.used))
                Line("Free", formatBytes(ctx, internal.free))
            }
            GlassCard(Modifier.fillMaxWidth()) {
                SectionLabel("Storage volumes")
                volumes.forEach { (name, state, sizes) ->
                    Text(name, color = FmColors.TextPrimary)
                    Text(
                        "State: $state" + (sizes?.let { "  •  ${formatBytes(ctx, it.first)} total, ${formatBytes(ctx, it.second)} free" } ?: ""),
                        color = FmColors.TextSecondary, style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            }
            GlassCard(Modifier.fillMaxWidth()) {
                SectionLabel("Device")
                Line("Model", "${Build.MANUFACTURER} ${Build.MODEL}")
                Line("Android", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                Line("RAM", formatBytes(ctx, ram))
            }
        }
    }
}

@Composable
private fun Line(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, color = FmColors.TextSecondary, modifier = Modifier.width(90.dp))
        Text(value, color = FmColors.TextPrimary)
    }
}
