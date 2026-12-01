package com.filemanagerpro.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.filemanagerpro.app.ui.components.GlassCard
import com.filemanagerpro.app.ui.components.ScreenHeader
import com.filemanagerpro.app.ui.theme.FmColors

/** Text only: no photo, avatar, social links or contact details. */
@Composable
fun DeveloperScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Developer Information", onBack)
        Column(Modifier.padding(horizontal = 20.dp)) {
            GlassCard(Modifier.padding(bottom = 16.dp)) {
                Field("Developer Name", "S. Om. Yogeshananda")
                Spacer(Modifier.height(18.dp))
                Field("Study", "Bsc in CSE at Teesta University, Rangpur")
                Spacer(Modifier.height(18.dp))
                Field("Application", "File Manager Pro")
            }
        }
    }
}

@Composable
private fun Field(label: String, value: String) {
    Text(label.uppercase(), color = FmColors.Accent, style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(4.dp))
    Text(value, color = FmColors.TextPrimary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Medium)
}
