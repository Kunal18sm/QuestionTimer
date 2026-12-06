package com.questiontimer.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.questiontimer.app.model.ChartBucket
import com.questiontimer.app.model.TrendPoint

@Composable
fun CleanBarChart(
    buckets: List<ChartBucket>,
    valueSelector: (ChartBucket) -> Float,
    valueFormatter: (ChartBucket) -> String,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    if (buckets.isEmpty() || buckets.all { valueSelector(it) <= 0f }) {
        EmptyChartPlaceholder(modifier = modifier)
        return
    }

    val maxVal = buckets.maxOf { valueSelector(it) }.coerceAtLeast(1f)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            buckets.forEach { bucket ->
                val v = valueSelector(bucket)
                Text(
                    text = if (v > 0f) valueFormatter(bucket) else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = labelColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            val count = buckets.size
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.48f).coerceAtMost(36.dp.toPx())
            val corner = CornerRadius(8.dp.toPx(), 8.dp.toPx())

            buckets.forEachIndexed { index, bucket ->
                val ratio = (valueSelector(bucket) / maxVal).coerceIn(0f, 1f)
                val barHeight = (size.height * ratio).coerceAtLeast(if (ratio > 0f) 6.dp.toPx() else 0f)
                val left = index * slotWidth + (slotWidth - barWidth) / 2f

                // Background subtle track
                drawRoundRect(
                    color = trackColor.copy(alpha = 0.5f),
                    topLeft = Offset(left, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = corner
                )

                if (barHeight > 0f) {
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(left, size.height - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = corner
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            buckets.forEach { bucket ->
                Text(
                    text = bucket.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = labelColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun CleanTrendLineChart(
    points: List<TrendPoint>,
    averageMs: Long,
    lineColor: Color,
    avgLineColor: Color,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) {
        EmptyChartPlaceholder(
            message = "Solve at least 2 questions to view your speed trend.",
            modifier = modifier
        )
        return
    }

    val maxMs = points.maxOf { it.durationMs }.coerceAtLeast(averageMs).coerceAtLeast(1000L)
    val minMs = 0L
    val range = (maxMs - minMs).toFloat().coerceAtLeast(1f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .padding(vertical = 8.dp)
        ) {
            val stepX = size.width / (points.size - 1).coerceAtLeast(1)

            // Average dashed baseline
            val avgY = size.height - ((averageMs - minMs) / range) * size.height
            drawLine(
                color = avgLineColor.copy(alpha = 0.65f),
                start = Offset(0f, avgY),
                end = Offset(size.width, avgY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
            )

            val coords = points.mapIndexed { idx, pt ->
                val x = idx * stepX
                val y = size.height - ((pt.durationMs - minMs) / range) * size.height
                Offset(x, y)
            }

            val linePath = Path().apply {
                coords.forEachIndexed { idx, offset ->
                    if (idx == 0) moveTo(offset.x, offset.y)
                    else lineTo(offset.x, offset.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(coords.last().x, size.height)
                lineTo(coords.first().x, size.height)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        lineColor.copy(alpha = 0.24f),
                        lineColor.copy(alpha = 0.0f)
                    )
                )
            )

            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )

            coords.forEach { offset ->
                drawCircle(
                    color = lineColor,
                    radius = 3.5.dp.toPx(),
                    center = offset
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = points.first().label,
                style = MaterialTheme.typography.bodySmall,
                color = labelColor
            )
            Text(
                text = "Dashed line = overall avg",
                style = MaterialTheme.typography.bodySmall,
                color = labelColor
            )
            Text(
                text = points.last().label,
                style = MaterialTheme.typography.bodySmall,
                color = labelColor
            )
        }
    }
}

@Composable
private fun EmptyChartPlaceholder(
    modifier: Modifier = Modifier,
    message: String = "No session data for this period yet."
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
