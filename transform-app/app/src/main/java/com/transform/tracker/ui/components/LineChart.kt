package com.transform.tracker.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

data class Series(val name: String, val color: Color, val points: List<Pair<LocalDate, Double>>)

/** Line chart that draws itself in when data changes. X is scaled by date. */
@Composable
fun LineChart(series: List<Series>, modifier: Modifier = Modifier, unit: String = "") {
    val all = series.flatMap { it.points }
    if (series.none { it.points.size >= 2 }) {
        EmptyNote("Add at least two check-ins to see the trend.", modifier)
        return
    }
    val anim = remember { Animatable(0f) }
    LaunchedEffect(series) {
        anim.snapTo(0f)
        anim.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
    }
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val grid = MaterialTheme.colorScheme.outlineVariant
    val surface = MaterialTheme.colorScheme.surfaceContainerLow
    val fmt = DateTimeFormatter.ofPattern("d MMM")

    val minD = all.minOf { it.first }
    val maxD = all.maxOf { it.first }
    val span = ChronoUnit.DAYS.between(minD, maxD).coerceAtLeast(1).toFloat()
    var minY = all.minOf { it.second }
    var maxY = all.maxOf { it.second }
    val pad = ((maxY - minY) * 0.15).coerceAtLeast(0.5)
    minY -= pad; maxY += pad

    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(200.dp)) {
            val left = 44.dp.toPx()
            val bottom = size.height - 22.dp.toPx()
            val top = 8.dp.toPx()
            val right = size.width - 8.dp.toPx()
            fun x(d: LocalDate) = left + (right - left) * ChronoUnit.DAYS.between(minD, d) / span
            fun y(v: Double) = (bottom - (bottom - top) * ((v - minY) / (maxY - minY))).toFloat()

            for (i in 0..3) {
                val v = minY + (maxY - minY) * i / 3
                val yy = y(v)
                drawLine(grid, Offset(left, yy), Offset(right, yy), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
                val t = measurer.measure(trim1(v), labelStyle)
                drawText(t, topLeft = Offset(left - t.size.width - 6.dp.toPx(), yy - t.size.height / 2))
            }
            val t1 = measurer.measure(minD.format(fmt), labelStyle)
            drawText(t1, topLeft = Offset(left, bottom + 4.dp.toPx()))
            val t2 = measurer.measure(maxD.format(fmt), labelStyle)
            drawText(t2, topLeft = Offset(right - t2.size.width, bottom + 4.dp.toPx()))

            series.forEach { s ->
                if (s.points.isEmpty()) return@forEach
                val pts = s.points.sortedBy { it.first }.map { Offset(x(it.first), y(it.second)) }
                val path = Path().apply {
                    moveTo(pts[0].x, pts[0].y)
                    for (i in 1 until pts.size) {
                        val p0 = pts[i - 1]; val p1 = pts[i]
                        val cx = (p0.x + p1.x) / 2
                        cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                    }
                }
                val pm = PathMeasure().apply { setPath(path, false) }
                val seg = Path()
                pm.getSegment(0f, pm.length * anim.value, seg, true)
                // soft fill under single-series charts
                if (series.size == 1 && pts.size >= 2) {
                    val fill = Path().apply {
                        addPath(seg)
                        val endX = pts.first().x + (pts.last().x - pts.first().x) * anim.value
                        lineTo(endX, bottom); lineTo(pts.first().x, bottom); close()
                    }
                    drawPath(fill, Brush.verticalGradient(listOf(s.color.copy(alpha = 0.25f), Color.Transparent), top, bottom))
                }
                drawPath(seg, s.color, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                val reveal = (right - left) * anim.value + left
                pts.forEach { p ->
                    if (p.x <= reveal + 1f) {
                        drawCircle(surface, 5.dp.toPx(), p)
                        drawCircle(s.color, 3.5.dp.toPx(), p)
                    }
                }
            }
        }
        if (series.size > 1) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                series.forEach { s ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(s.color))
                        Spacer(Modifier.width(6.dp))
                        Text(s.name, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }
        }
    }
}

private fun trim1(v: Double) = com.transform.tracker.data.trim1(v)
