package com.filemanagerpro.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.filemanagerpro.app.data.Cat
import com.filemanagerpro.app.ui.theme.FmColors

private data class CatTile(val cat: Cat, val label: String, val icon: ImageVector, val color: Color)

private val tiles = listOf(
    CatTile(Cat.IMAGES, "Photo", Icons.Rounded.Image, Color(0xFF14B8A6)),
    CatTile(Cat.VIDEOS, "Video", Icons.Rounded.Movie, Color(0xFF3B82F6)),
    CatTile(Cat.AUDIO, "Audio", Icons.Rounded.MusicNote, Color(0xFFF97316)),
    CatTile(Cat.DOCUMENTS, "Document", Icons.Rounded.Description, Color(0xFFFACC15)),
    CatTile(Cat.ZIP, "Archive", Icons.Rounded.FolderZip, Color(0xFF8B5CF6)),
    CatTile(Cat.APK, "APK", Icons.Rounded.Android, Color(0xFFEC4899))
)

/** Round shortcut buttons like Photo / Video / Audio / Document / Archive / APK. */
@Composable
fun CategoryGrid(onCat: (Cat) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        tiles.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { t ->
                    Column(
                        Modifier.clip(CircleShape.let { androidx.compose.foundation.shape.RoundedCornerShape(16.dp) })
                            .clickable { onCat(t.cat) }.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            Modifier.size(58.dp).clip(CircleShape).background(t.color),
                            contentAlignment = Alignment.Center
                        ) { Icon(t.icon, t.label, tint = Color.White, modifier = Modifier.size(28.dp)) }
                        Spacer(Modifier.height(6.dp))
                        Text(t.label, color = FmColors.TextPrimary, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
