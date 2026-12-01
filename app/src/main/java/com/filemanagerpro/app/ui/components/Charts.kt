package com.filemanagerpro.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.filemanagerpro.app.ui.theme.FmColors

data class Segment(val label: String, val value: Long, val color: Color)

@Composable
fun StackedBar(segments: List<Segment>, modifier: Modifier = Modifier) {
    val live = segments.filter { it.value > 0 }
    Row(
        modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(8.dp))
            .background(FmColors.TextPrimary.copy(alpha = 0.08f))
    ) {
        live.forEach { Box(Modifier.weight(it.value.toFloat()).fillMaxHeight().background(it.color)) }
    }
}

@Composable
fun DonutChart(
    segments: List<Segment>,
    centerTop: String,
    centerBottom: String,
    modifier: Modifier = Modifier
) {
    val total = segments.sumOf { it.value }.coerceAtLeast(1L)
    val track = FmColors.TextPrimary.copy(alpha = 0.06f)
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 26.dp.toPx()
            val tl = Offset(stroke / 2, stroke / 2)
            val sz = Size(size.width - stroke, size.height - stroke)
            drawArc(track, 0f, 360f, false, topLeft = tl, size = sz, style = Stroke(stroke))
            var start = -90f
            segments.filter { it.value > 0 }.forEach { s ->
                val sweep = 360f * s.value / total
                drawArc(s.color, start, (sweep - 1.5f).coerceAtLeast(0.5f), false,
                    topLeft = tl, size = sz, style = Stroke(stroke))
                start += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(centerTop, color = FmColors.TextPrimary, fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge)
            Text(centerBottom, color = FmColors.TextSecondary, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
fun LegendRow(color: Color, label: String, value: String, sub: String? = null) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = FmColors.TextPrimary, style = MaterialTheme.typography.bodyMedium)
            if (sub != null) Text(sub, color = FmColors.TextSecondary, style = MaterialTheme.typography.labelSmall)
        }
        Text(value, color = FmColors.TextPrimary, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
    }
}
