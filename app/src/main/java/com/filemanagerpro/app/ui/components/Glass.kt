package com.filemanagerpro.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import com.filemanagerpro.app.ui.theme.LocalPalette
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.filemanagerpro.app.ui.theme.FmColors

@Composable
fun AppBackground(content: @Composable BoxScope.() -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    val p = LocalPalette.current
    val brush = if (p.gradTop != null && p.gradBottom != null)
        Brush.verticalGradient(listOf(p.gradTop, p.gradBottom)) else SolidColor(p.background)
    val glow = p.gradTop != null
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(brush)
            .drawBehind {
                if (glow) {
                    val r = size.width * 0.9f
                    val c1 = Offset(size.width, 0f)
                    drawCircle(
                        Brush.radialGradient(listOf(accent.copy(alpha = 0.30f), Color.Transparent), center = c1, radius = r),
                        radius = r, center = c1
                    )
                    val c2 = Offset(0f, size.height * 0.85f)
                    drawCircle(
                        Brush.radialGradient(listOf(FmColors.Cyan.copy(alpha = 0.16f), Color.Transparent), center = c2, radius = r),
                        radius = r, center = c2
                    )
                }
            },
        content = content
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    val glow = Brush.linearGradient(
        listOf(FmColors.GlassBorder, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), FmColors.GlassBorder)
    )
    var m = modifier
        .clip(shape)
        .background(FmColors.Glass)
        .border(1.dp, glow, shape)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Column(modifier = m.padding(16.dp), content = content)
}

@Composable
fun ScreenHeader(title: String, onBack: (() -> Unit)? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = FmColors.TextPrimary)
            }
        } else {
            Spacer(Modifier.width(8.dp))
        }
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = FmColors.TextPrimary)
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = FmColors.Accent,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

@Composable
fun GlassChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = Color.Transparent,
            labelColor = FmColors.TextPrimary,
            selectedContainerColor = accent.copy(alpha = 0.35f),
            selectedLabelColor = FmColors.TextPrimary
        )
    )
}

@Composable
fun SwitchRow(title: String, subtitle: String? = null, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = FmColors.TextPrimary, fontWeight = FontWeight.Medium)
            if (subtitle != null) {
                Text(subtitle, color = FmColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
            }
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun PrimaryButton(text: String, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            disabledContainerColor = FmColors.Glass,
            disabledContentColor = FmColors.TextSecondary
        )
    ) { Text(text, fontWeight = FontWeight.SemiBold) }
}

@Composable
fun GhostButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, FmColors.GlassBorder),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = FmColors.TextPrimary)
    ) { Text(text) }
}

@Composable
fun FmDialog(
    title: String,
    onDismiss: () -> Unit,
    confirmText: String?,
    onConfirm: () -> Unit = {},
    dismissText: String = "Cancel",
    danger: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FmColors.Surface,
        shape = RoundedCornerShape(24.dp),
        title = { Text(title, color = FmColors.TextPrimary, fontWeight = FontWeight.Bold) },
        text = { Column(content = content) },
        confirmButton = {
            if (confirmText != null) {
                TextButton(onClick = onConfirm) {
                    Text(
                        confirmText,
                        color = if (danger) FmColors.Danger else MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(dismissText, color = FmColors.TextSecondary) } }
    )
}
