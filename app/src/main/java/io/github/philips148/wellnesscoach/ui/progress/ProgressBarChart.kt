package io.github.philips148.wellnesscoach.ui.progress

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

// A single date and its recorded measurement.
data class ProgressChartPoint(
    val label: String,
    val value: Double?
)

// Reusable bar chart for weekly and monthly statistics.
@Composable
fun ProgressBarChart(
    points: List<ProgressChartPoint>,
    barColor: Color,
    goal: Double? = null,
    modifier: Modifier = Modifier
) {
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val goalColor = Color(0xFF323E71)

    val locale = LocalConfiguration.current.locales[0]

    val numberFormat = NumberFormat.getNumberInstance(locale).apply {
        maximumFractionDigits = 2
    }

    // Ignore invalid measurements and goals.
    val validValues = points.mapNotNull { point ->
        point.value?.takeIf {
            it.isFinite() && it >= 0.0
        }
    }

    val validGoal = goal?.takeIf {
        it.isFinite() && it > 0.0
    }

    // Include the goal when determining the chart scale.
    val largestValue = maxOf(
        validValues.maxOrNull() ?: 0.0,
        validGoal ?: 0.0,
        1.0
    )

    val tickStep = calculateTickStep(largestValue)
    val axisMaximum = tickStep * 4

    val chartDescription = points.joinToString(", ") { point ->
        val value = point.value

        val label = if (value != null && value.isFinite() && value >= 0.0) {
            numberFormat.format(value)
        } else {
            "No data"
        }

        "${point.label}: $label"
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
            .semantics {
                contentDescription = chartDescription
            }
    ) {
        if (points.isEmpty()) {
            return@Canvas
        }

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelColor.toArgb()
            textSize = 10.sp.toPx()
        }

        // Reserve space for the vertical and horizontal labels.
        val widestLabel = (0..4).maxOf { index ->
            labelPaint.measureText(
                numberFormat.format(index * tickStep)
            )
        }

        val left = widestLabel + 12.dp.toPx()
        val right = size.width - 8.dp.toPx()
        val top = 10.dp.toPx()
        val bottom = size.height - 26.dp.toPx()

        val chartWidth = right - left
        val chartHeight = bottom - top

        if (chartWidth <= 0f || chartHeight <= 0f) {
            return@Canvas
        }

        // Convert a measurement into its vertical chart position.
        fun valueToY(value: Double): Float {
            val ratio = (value / axisMaximum)
                .coerceIn(0.0, 1.0)

            return bottom - (ratio * chartHeight).toFloat()
        }

        val nativeCanvas = drawContext.canvas.nativeCanvas

        // Draw the horizontal grid and vertical scale labels.
        labelPaint.textAlign = Paint.Align.RIGHT

        for (index in 0..4) {
            val value = index * tickStep
            val y = valueToY(value)

            drawLine(
                color = gridColor,
                start = Offset(left, y),
                end = Offset(right, y),
                strokeWidth = 1.dp.toPx()
            )

            nativeCanvas.drawText(
                numberFormat.format(value),
                left - 6.dp.toPx(),
                y - (labelPaint.ascent() + labelPaint.descent()) / 2,
                labelPaint
            )
        }

        val slotWidth = chartWidth / points.size

        val barWidth = minOf(
            slotWidth * 0.65f,
            32.dp.toPx()
        )

        // Draw each recorded measurement in its own date position.
        points.forEachIndexed { index, point ->
            val value = point.value

            val centerX = left +
                    slotWidth * (index + 0.5f)

            if (value != null && value.isFinite() && value >= 0.0) {
                if (value == 0.0) {
                    // A dot distinguishes recorded zero from missing data.
                    drawCircle(
                        color = barColor,
                        radius = minOf(
                            2.dp.toPx(),
                            barWidth / 2
                        ),
                        center = Offset(centerX, bottom)
                    )
                } else {
                    val y = valueToY(value)
                    val barHeight = bottom - y

                    val radius = minOf(
                        3.dp.toPx(),
                        barWidth / 2,
                        barHeight / 2
                    )

                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(
                            centerX - barWidth / 2,
                            y
                        ),
                        size = Size(
                            width = barWidth,
                            height = barHeight
                        ),
                        cornerRadius = CornerRadius(
                            radius,
                            radius
                        )
                    )
                }
            }
        }

        // Draw the optional daily goal above the bars.
        if (validGoal != null) {
            val goalY = valueToY(validGoal)

            drawLine(
                color = goalColor,
                start = Offset(left, goalY),
                end = Offset(right, goalY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(
                    floatArrayOf(
                        5.dp.toPx(),
                        4.dp.toPx()
                    )
                )
            )
        }

        // Weekly charts show every date label.
        // Monthly charts use fewer labels to prevent crowding.
        val labelIndices = if (points.size <= 7) {
            points.indices.toSet()
        } else {
            (0..4).map { index ->
                index * (points.size - 1) / 4
            }.toSet()
        }

        labelPaint.textAlign = Paint.Align.CENTER

        points.forEachIndexed { index, point ->
            if (index in labelIndices) {
                val centerX = left +
                        slotWidth * (index + 0.5f)

                nativeCanvas.drawText(
                    point.label,
                    centerX,
                    bottom + 18.dp.toPx(),
                    labelPaint
                )
            }
        }
    }
}

// Choose readable scale intervals based on the largest measurement.
private fun calculateTickStep(
    maximum: Double
): Double {
    val approximateStep = maximum / 4.0

    val magnitude = 10.0.pow(
        floor(log10(approximateStep))
    )

    val normalizedStep = approximateStep / magnitude

    val roundedStep = when {
        normalizedStep <= 1.0 -> 1.0
        normalizedStep <= 2.0 -> 2.0
        normalizedStep <= 2.5 -> 2.5
        normalizedStep <= 5.0 -> 5.0
        else -> 10.0
    }

    return roundedStep * magnitude
}