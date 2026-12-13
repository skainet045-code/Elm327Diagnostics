package com.example.elmdiag.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.lineModel
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.example.elmdiag.domain.TelemetryEventMarker

/** A telemetry series backed exclusively by timestamped ECU samples. */
internal data class TorqmaxChartSeries(
    val key: String,
    val samples: List<Pair<Long, Double>>,
)

/** Material 3 Vico chart; X values are elapsed seconds from the first real sample. */
@Composable
internal fun TorqmaxTelemetryChart(
    chartSeries: List<TorqmaxChartSeries>,
    modifier: Modifier = Modifier,
    chartHeight: androidx.compose.ui.unit.Dp = 190.dp,
    eventMarkers: List<TelemetryEventMarker> = emptyList(),
) {
    val producer = remember { CartesianChartModelProducer() }
    val validSeries = remember(chartSeries) {
        chartSeries.mapNotNull { item ->
            item.samples.takeIf { it.size >= 2 }?.let { item.copy(samples = it) }
        }
    }
    LaunchedEffect(validSeries) {
        if (validSeries.isNotEmpty()) {
            producer.runTransaction {
                lineModel {
                    validSeries.forEach { item ->
                        val firstTimestamp = validSeries.flatMap { series -> series.samples }.minOf { it.first }
                        val xValues = item.samples.mapIndexed { index, sample ->
                            maxOf((sample.first - firstTimestamp).coerceAtLeast(0L) / 1_000.0, index * 0.001)
                        }
                        series(xValues, item.samples.map { it.second }, key = item.key)
                    }
                }
            }
        }
    }
    val timeFormatter = remember {
        CartesianValueFormatter { _, value, _ -> "${value.toInt()} с" }
    }
    if (validSeries.isEmpty()) {
        Text(
            "График появится после накопления двух реальных отсчётов.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    } else {
        val markerColor = MaterialTheme.colorScheme.tertiary
        val firstTimestamp = validSeries.flatMap { it.samples }.minOf { it.first }
        val lastTimestamp = validSeries.flatMap { it.samples }.maxOf { it.first }
        Box(modifier = modifier.fillMaxWidth().height(chartHeight)) {
            CartesianChartHost(
                chart = rememberCartesianChart(
                    rememberLineCartesianLayer(),
                    startAxis = VerticalAxis.rememberStart(),
                    bottomAxis = HorizontalAxis.rememberBottom(valueFormatter = timeFormatter),
                ),
                modelProducer = producer,
                modifier = Modifier.matchParentSize(),
            )
            if (eventMarkers.isNotEmpty() && lastTimestamp > firstTimestamp) {
                Canvas(Modifier.matchParentSize()) {
                    val leftInset = 42.dp.toPx()
                    val rightInset = 8.dp.toPx()
                    val plotWidth = (size.width - leftInset - rightInset).coerceAtLeast(0f)
                    eventMarkers.forEach { marker ->
                        val fraction = ((marker.timestampMillis - firstTimestamp).toDouble() /
                            (lastTimestamp - firstTimestamp).toDouble()).toFloat().coerceIn(0f, 1f)
                        val x = leftInset + plotWidth * fraction
                        drawLine(
                            color = markerColor.copy(alpha = 0.9f),
                            start = Offset(x, 8.dp.toPx()),
                            end = Offset(x, size.height - 26.dp.toPx()),
                            strokeWidth = 1.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}
