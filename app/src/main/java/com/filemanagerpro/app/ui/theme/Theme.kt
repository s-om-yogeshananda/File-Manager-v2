package com.filemanagerpro.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class ThemeMode { LIGHT, DARK, GRADIENT }

data class FmPalette(
    val isLight: Boolean,
    val background: Color,
    val surface: Color,
    val text: Color,
    val textSecondary: Color,
    val glass: Color,
    val glassBorder: Color,
    val gradTop: Color? = null,
    val gradBottom: Color? = null
)

fun paletteFor(mode: ThemeMode, gradA: Color, gradB: Color): FmPalette = when (mode) {
    ThemeMode.LIGHT -> FmPalette(
        true, Color(0xFFF3F6FB), Color.White, Color(0xFF111827), Color(0xFF6B7280),
        Color(0xFFFFFFFF), Color(0x1F000000)
    )
    ThemeMode.DARK -> FmPalette(
        false, Color.Black, Color(0xFF121212), Color.White, Color(0xFFA1A1AA),
        Color(0x14FFFFFF), Color(0x25FFFFFF)
    )
    ThemeMode.GRADIENT -> FmPalette(
        false, gradA, Color(0xFF151C30), Color.White, Color(0xFFB4B4BE),
        Color(0x14FFFFFF), Color(0x30FFFFFF), gradA, gradB
    )
}

val LocalPalette = staticCompositionLocalOf {
    paletteFor(ThemeMode.GRADIENT, Color(0xFF080B16), Color(0xFF11182A))
}

object FmColors {
    val Primary = Color(0xFF8B5CF6)
    val Cyan = Color(0xFF06B6D4)
    val Accent = Color(0xFFA78BFA)
    val Danger = Color(0xFFFF4D6D)
    val Success = Color(0xFF22C55E)

    val Background: Color @Composable get() = LocalPalette.current.background
    val Surface: Color @Composable get() = LocalPalette.current.surface
    val Glass: Color @Composable get() = LocalPalette.current.glass
    val GlassBorder: Color @Composable get() = LocalPalette.current.glassBorder
    val TextPrimary: Color @Composable get() = LocalPalette.current.text
    val TextSecondary: Color @Composable get() = LocalPalette.current.textSecondary
}

@Composable
fun FileManagerProTheme(
    accent: Color,
    mode: ThemeMode,
    gradA: Color,
    gradB: Color,
    content: @Composable () -> Unit
) {
    val palette = remember(mode, gradA, gradB) { paletteFor(mode, gradA, gradB) }
    val scheme = if (palette.isLight) {
        lightColorScheme(
            primary = accent, onPrimary = Color.White, secondary = FmColors.Cyan, tertiary = FmColors.Accent,
            background = palette.background, onBackground = palette.text,
            surface = palette.surface, onSurface = palette.text, onSurfaceVariant = palette.textSecondary,
            surfaceContainer = palette.surface, surfaceContainerHigh = palette.surface, error = FmColors.Danger
        )
    } else {
        darkColorScheme(
            primary = accent, onPrimary = Color.White, secondary = FmColors.Cyan, tertiary = FmColors.Accent,
            background = palette.background, onBackground = palette.text,
            surface = palette.surface, onSurface = palette.text, onSurfaceVariant = palette.textSecondary,
            surfaceContainer = palette.surface, surfaceContainerHigh = palette.surface, error = FmColors.Danger
        )
    }
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(colorScheme = scheme, typography = Typography(), content = content)
    }
}
