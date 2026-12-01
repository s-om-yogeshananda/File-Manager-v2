package com.filemanagerpro.app.ui

import android.graphics.Color as AColor
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.filemanagerpro.app.data.AppSettings
import com.filemanagerpro.app.ui.components.AppBackground
import com.filemanagerpro.app.ui.navigation.AppNav
import com.filemanagerpro.app.ui.screens.LocalShowThumbs
import com.filemanagerpro.app.ui.theme.FileManagerProTheme
import com.filemanagerpro.app.ui.theme.ThemeMode

@Composable
fun FileManagerApp(vm: SettingsViewModel = viewModel()) {
    val stored by vm.settings.collectAsState()
    val settings = stored ?: AppSettings()
    val mode = runCatching { ThemeMode.valueOf(settings.themeMode) }.getOrDefault(ThemeMode.GRADIENT)
    val ctx = LocalContext.current

    // Keep status/navigation bar icons readable in the light theme.
    DisposableEffect(mode) {
        (ctx as? ComponentActivity)?.enableEdgeToEdge(
            statusBarStyle = if (mode == ThemeMode.LIGHT) SystemBarStyle.light(AColor.TRANSPARENT, AColor.TRANSPARENT)
            else SystemBarStyle.dark(AColor.TRANSPARENT),
            navigationBarStyle = if (mode == ThemeMode.LIGHT) SystemBarStyle.light(AColor.TRANSPARENT, AColor.TRANSPARENT)
            else SystemBarStyle.dark(AColor.TRANSPARENT)
        )
        onDispose { }
    }

    FileManagerProTheme(
        accent = Color(settings.accent), mode = mode,
        gradA = Color(settings.gradA), gradB = Color(settings.gradB)
    ) {
        CompositionLocalProvider(LocalShowThumbs provides settings.showThumbs) {
            AppBackground { AppNav(settings = settings, vm = vm) }
        }
    }
}
