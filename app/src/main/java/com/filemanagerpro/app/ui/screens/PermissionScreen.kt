package com.filemanagerpro.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.filemanagerpro.app.ui.components.GhostButton
import com.filemanagerpro.app.ui.components.GlassCard
import com.filemanagerpro.app.ui.components.PrimaryButton
import com.filemanagerpro.app.ui.components.ScreenHeader
import com.filemanagerpro.app.ui.theme.FmColors
import com.filemanagerpro.app.util.Access

@Composable
fun PermissionScreen(onDone: () -> Unit) {
    val ctx = LocalContext.current
    var storageOk by remember { mutableStateOf(Access.hasStorage(ctx)) }
    var usageOk by remember { mutableStateOf(Access.hasUsage(ctx)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        storageOk = Access.hasStorage(ctx)
        usageOk = Access.hasUsage(ctx)
    }
    val legacyLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { storageOk = Access.hasStorage(ctx) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader("Permissions", onBack = onDone)
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                "File Manager Pro works fully on your device. It has no internet permission, so nothing you " +
                    "browse or scan ever leaves your phone.",
                color = FmColors.TextSecondary, style = MaterialTheme.typography.bodyMedium
            )

            PermissionCard(
                title = "File access",
                why = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
                    "Needed to browse, copy, move, rename and delete files in shared storage. On Android 11+ " +
                        "this is the \"All files access\" special permission, which only you can switch on in system settings."
                else
                    "Needed to browse, copy, move, rename and delete files in shared storage.",
                granted = storageOk,
                buttonText = "Grant file access"
            ) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Access.openAllFilesAccess(ctx)
                } else {
                    legacyLauncher.launch(
                        arrayOf(
                            Manifest.permission.READ_EXTERNAL_STORAGE,
                            Manifest.permission.WRITE_EXTERNAL_STORAGE
                        )
                    )
                }
            }

            PermissionCard(
                title = "Usage access (optional)",
                why = "Lets the App Manager show each app's size, data and cache. Without it the app list still " +
                    "works, but storage sizes are unavailable.",
                granted = usageOk,
                buttonText = "Open usage access settings"
            ) { Access.openUsageAccess(ctx) }

            PrimaryButton("Continue", enabled = storageOk, modifier = Modifier.fillMaxWidth(), onClick = onDone)
            GhostButton("Not now", modifier = Modifier.fillMaxWidth(), onClick = onDone)
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    why: String,
    granted: Boolean,
    buttonText: String,
    onGrant: () -> Unit
) {
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = FmColors.TextPrimary, fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(
                if (granted) "Granted" else "Not granted",
                color = if (granted) FmColors.Success else FmColors.Danger,
                style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(why, color = FmColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
        if (!granted) {
            Spacer(Modifier.height(12.dp))
            PrimaryButton(buttonText, modifier = Modifier.fillMaxWidth(), onClick = onGrant)
        }
    }
}
