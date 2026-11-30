package io.github.philips148.wellnesscoach.ui.progress

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat

// Ratings belonging to one check-in category.
data class ProgressChartSeries(
    val label: String,
    val color: Color,
    val values: List<Double?>
)

// Display multiple check-in rating trends on the same chart.
@Composable
fun ProgressLineChart(
    labels: List<String>,
    series: List<ProgressChartSeries>,
    modifier: Modifier = Modifier
) {
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    val locale = LocalConfiguration.current.locales[0]

    val numberFormat = NumberFormat.getNumberInstance(locale).apply {
        maximumFractionDigits = 1
    }

    // Describe the chart for accessibility services.
    val chartDescription = series.joinToString(". ") { item ->
        val values = labels.mapIndexed { index, label ->
            val value = item.values.getOrNull(index)

            val formattedValue = if (
                value != null && value in 1.0..10.0
            ) {
                numberFormat.format(value)
            } else {
                "No data"
            }

            "$label: $formattedValue"
        }

        "${item.label}: ${values.joinToString(", ")}"
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
            .semantics {
                contentDescription = chartDescription
            }
    ) {
        if (labels.isEmpty() || series.isEmpty()) {
            return@Canvas
        }

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelColor.toArgb()
            textSize = 10.sp.toPx()
        }

        // Reserve space for the chart labels.
        val left = labelPaint.measureText("10") +
                12.dp.toPx()

        val right = size.width - 8.dp.toPx()
        val top = 10.dp.toPx()
        val bottom = size.height - 26.dp.toPx()

        val chartWidth = right - left
        val chartHeight = bottom - top

        if (chartWidth <= 0f || chartHeight <= 0f) {
            return@Canvas
        }

        val slotWidth = chartWidth / labels.size

        // Each rating uses the same fixed scale of 1 through 10.
        fun valueToY(value: Double): Float {
            val ratio = (value - 1.0) / 9.0

            return bottom - (ratio * chartHeight).toFloat()
        }

        fun indexToX(index: Int): Float {
            return left + slotWidth * (index + 0.5f)
        }

        val nativeCanvas = drawContext.canvas.nativeCanvas

        // Draw the horizontal grid and rating labels.
        labelPaint.textAlign = Paint.Align.RIGHT

        listOf(1, 4, 7, 10).forEach { rating ->
            val y = valueToY(rating.toDouble())

            drawLine(
                color = gridColor,
                start = Offset(left, y),
                end = Offset(right, y),
                strokeWidth = 1.dp.toPx()
            )

            nativeCanvas.drawText(
                rating.toString(),
                left - 6.dp.toPx(),
                y - (labelPaint.ascent() + labelPaint.descent()) / 2,
                labelPaint
            )
        }

        // Draw a separate line for each enabled category.
        series.forEach { item ->
            var previousPoint: Offset? = null

            labels.indices.forEach { index ->
                val value = item.values.getOrNull(index)

                if (value != null && value in 1.0..10.0) {
                    val point = Offset(
                        x = indexToX(index),
                        y = valueToY(value)
                    )

                    // Connect consecutive dates with valid ratings.
                    previousPoint?.let { previous ->
                        drawLine(
                            color = item.color,
                            start = previous,
                            end = point,
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Keep individual ratings visible.
                    drawCircle(
                        color = item.color,
                        radius = 3.dp.toPx(),
                        center = point
                    )

                    previousPoint = point
                } else {
                    // Leave a gap when a rating is missing.
                    previousPoint = null
                }
            }
        }

        // Show every weekly label and fewer monthly labels.
        val labelIndices = if (labels.size <= 7) {
            labels.indices.toSet()
        } else {
            (0..4).map { index ->
                index * (labels.size - 1) / 4
            }.toSet()
        }

        labelPaint.textAlign = Paint.Align.CENTER

        labels.forEachIndexed { index, label ->
            if (index in labelIndices) {
                nativeCanvas.drawText(
                    label,
                    indexToX(index),
                    bottom + 18.dp.toPx(),
                    labelPaint
                )
            }
        }
    }
}
