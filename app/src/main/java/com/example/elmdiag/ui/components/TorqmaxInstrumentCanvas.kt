package com.example.elmdiag.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/** TORQMAX native Canvas gauge. Thresholds are supplied by the caller, never inferred as OEM specs. */
@Composable
fun OptitronGauge(
    title: String,
    value: Float,
    minValue: Float,
    maxValue: Float,
    unit: String,
    normalRange: ClosedFloatingPointRange<Float>? = null,
    warningAbove: Float? = null,
    criticalAbove: Float? = null,
    modifier: Modifier = Modifier,
    accent: Color = Color(0xFFE7C98A),
) {
    val safeRange = (maxValue - minValue).takeIf { it > 0f } ?: 1f
    val target = ((value - minValue) / safeRange).coerceIn(0f, 1f)
    val animated by animateFloatAsState(target, spring(dampingRatio = 0.72f, stiffness = 180f), label = "torqmax-gauge")
    var peak by remember { mutableFloatStateOf(target) }
    val peakAnimated by animateFloatAsState(peak, spring(dampingRatio = 0.82f, stiffness = 240f), label = "torqmax-peak")

    LaunchedEffect(target) {
        if (target >= peak) peak = target
        delay(1_800)
        peak = target
    }

    val criticalFraction = criticalAbove?.let { ((it - minValue) / safeRange).coerceIn(0f, 1f) }
    val warningFraction = warningAbove?.let { ((it - minValue) / safeRange).coerceIn(0f, 1f) }
    val normalStart = normalRange?.let { ((it.start - minValue) / safeRange).coerceIn(0f, 1f) }
    val normalEnd = normalRange?.let { ((it.endInclusive - minValue) / safeRange).coerceIn(0f, 1f) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = Color(0xFFB7B8C0))
        Canvas(Modifier.fillMaxWidth().height(142.dp).padding(horizontal = 8.dp)) {
            val stroke = 9.dp.toPx()
            val diameter = size.width.coerceAtMost(size.height * 1.8f)
            val radius = diameter * 0.42f
            val center = Offset(size.width / 2f, size.height * 0.78f)
            val topLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f)
            val start = 135f
            val sweep = 270f
            drawArc(Color(0xFF30343E), start, sweep, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            val warning = warningFraction ?: 1f
            val critical = criticalFraction ?: 1f
            if (warning < 1f) drawArc(Color(0xFFFFB74D), start + sweep * warning, sweep * (critical - warning).coerceAtLeast(0f), false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            if (critical < 1f) drawArc(Color(0xFFFF5252), start + sweep * critical, sweep * (1f - critical), false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            if (normalStart != null && normalEnd != null) {
                drawArc(Color(0xFF55D6A0).copy(alpha = 0.65f), start + sweep * normalStart, sweep * (normalEnd - normalStart).coerceAtLeast(0f), false, topLeft, arcSize, style = Stroke(stroke * 0.42f))
            }
            drawArc(Brush.sweepGradient(listOf(accent.copy(alpha = 0.3f), accent, Color(0xFF65D8FF))), start, sweep * animated, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            val peakAngle = Math.toRadians((start + sweep * peakAnimated).toDouble())
            val peakPoint = Offset(center.x + cos(peakAngle).toFloat() * radius, center.y + sin(peakAngle).toFloat() * radius)
            drawCircle(Color.White.copy(alpha = 0.9f), stroke * 0.62f, peakPoint)
            val angle = Math.toRadians((start + sweep * animated).toDouble())
            val needleEnd = Offset(center.x + cos(angle).toFloat() * radius * 0.78f, center.y + sin(angle).toFloat() * radius * 0.78f)
            drawLine(Color(0xFFF4F0E8), center, needleEnd, strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(accent, 5.dp.toPx(), center)
        }
        Text("%.1f %s".format(value, unit), style = MaterialTheme.typography.titleLarge, color = Color(0xFFF4F0E8))
        Text("PEAK  %.1f %s".format(minValue + peakAnimated * safeRange, unit), style = MaterialTheme.typography.labelSmall, color = accent)
    }
}

/** Smooth history chart. The reference line is shown only when a caller supplies a verified range. */
@Composable
fun TelemetryChartCanvas(
    values: List<Float>,
    modifier: Modifier = Modifier,
    referenceValue: Float? = null,
    accent: Color = Color(0xFF65D8FF),
) {
    Canvas(modifier.fillMaxWidth().height(164.dp)) {
        if (values.size < 2) return@Canvas
        val low = minOf(values.minOrNull() ?: 0f, referenceValue ?: Float.POSITIVE_INFINITY)
        val high = maxOf(values.maxOrNull() ?: 1f, referenceValue ?: Float.NEGATIVE_INFINITY)
        val span = (high - low).takeIf { it > 0f } ?: 1f
        val points = values.mapIndexed { index, sample ->
            Offset(
                x = size.width * index / (values.size - 1).toFloat(),
                y = size.height - ((sample - low) / span).coerceIn(0f, 1f) * size.height * 0.82f - size.height * 0.08f
            )
        }
        val line = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
                val previous = points[i - 1]
                val current = points[i]
                val midX = (previous.x + current.x) / 2f
                cubicTo(midX, previous.y, midX, current.y, current.x, current.y)
            }
        }
        val fill = Path().apply {
            addPath(line)
            lineTo(points.last().x, size.height)
            lineTo(points.first().x, size.height)
            close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(accent.copy(alpha = 0.34f), accent.copy(alpha = 0.015f))))
        drawPath(line, accent, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
        referenceValue?.let { reference ->
            val y = size.height - ((reference - low) / span).coerceIn(0f, 1f) * size.height * 0.82f - size.height * 0.08f
            drawLine(Color(0xFFE7C98A), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx())))
        }
    }
}
