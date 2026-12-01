package com.filemanagerpro.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.filemanagerpro.app.ui.components.GlassCard
import com.filemanagerpro.app.ui.components.ScreenHeader
import com.filemanagerpro.app.ui.theme.FmColors

/** Honest stand-in for sections that are built in a later part of the project. */
@Composable
fun PlaceholderScreen(
    title: String,
    icon: ImageVector,
    part: String,
    items: List<String>,
    onBack: (() -> Unit)? = null
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenHeader(title, onBack)
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            GlassCard(Modifier.fillMaxWidth()) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                Spacer(Modifier.height(10.dp))
                Text("Arrives in $part", color = FmColors.TextPrimary, fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge)
                Text(
                    "This section is built in a later part so every part stays complete and buildable.",
                    color = FmColors.TextSecondary, style = MaterialTheme.typography.bodyMedium
                )
            }
            GlassCard {
                Text("Planned here", color = FmColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                items.forEach {
                    Text("•  $it", color = Color(0xCCFFFFFF), style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 3.dp))
                }
            }
        }
    }
}
