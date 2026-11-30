package io.github.philips148.wellnesscoach.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

enum class ProfileUnits {
    IMPERIAL,
    METRIC
}

enum class ProfileMeasurement {
    HEIGHT,
    WEIGHT
}

// Keep all saved measurements in centimeters and kilograms.
internal object ProfileMeasurements {

    const val CM_PER_INCH = 2.54
    const val KG_PER_POUND = 0.45359237

    fun heightToCm(feet: Int, inches: Int): Double {
        return (feet.toDouble() * 12 + inches) * CM_PER_INCH
    }

    fun weightToKg(pounds: Double): Double {
        return pounds * KG_PER_POUND
    }

    fun heightToFeetAndInches(cm: Double): Pair<Int, Int> {
        val totalInches = (cm / CM_PER_INCH).roundToInt()

        return Pair(
            totalInches / 12,
            totalInches % 12
        )
    }

    // Accept decimal input from different keyboard locales.
    fun parseMeasurement(text: String): Double? {
        return text.trim()
            .replace(',', '.')
            .toDoubleOrNull()
            ?.takeIf { it.isFinite() && it > 0.0 }
    }

    // Format the initial value shown in the selector.
    fun inputText(value: Double): String {
        return BigDecimal.valueOf(value)
            .setScale(2, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
    }

    // Format measurements without modifying the saved value.
    fun display(
        storedValue: String,
        measurement: ProfileMeasurement,
        units: ProfileUnits,
        locale: Locale
    ): String {
        val value = parseMeasurement(storedValue)
            ?: return "Not set"

        val formatter = NumberFormat.getNumberInstance(locale).apply {
            maximumFractionDigits = 1
        }

        return when (measurement) {
            ProfileMeasurement.HEIGHT -> {
                if (units == ProfileUnits.IMPERIAL) {
                    val (feet, inches) = heightToFeetAndInches(value)
                    "$feet ft $inches in"
                } else {
                    "${formatter.format(value)} cm"
                }
            }

            ProfileMeasurement.WEIGHT -> {
                if (units == ProfileUnits.IMPERIAL) {
                    "${formatter.format(value / KG_PER_POUND)} lbs"
                } else {
                    "${formatter.format(value)} kg"
                }
            }
        }
    }
}

// Display a scrollable selector with optional manual entry.
@Composable
fun ProfileMeasurementPicker(
    measurement: ProfileMeasurement,
    units: ProfileUnits,
    storedValue: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val isHeight = measurement == ProfileMeasurement.HEIGHT
    val isImperial = units == ProfileUnits.IMPERIAL
    val useFeetAndInches = isHeight && isImperial

    val existingValue = ProfileMeasurements.parseMeasurement(
        storedValue
    )

    val initialHeight = existingValue?.let {
        ProfileMeasurements.heightToFeetAndInches(it)
    }

    val initialFirst = when {
        existingValue == null -> ""

        useFeetAndInches ->
            initialHeight?.first?.toString().orEmpty()

        !isHeight && isImperial ->
            ProfileMeasurements.inputText(
                existingValue / ProfileMeasurements.KG_PER_POUND
            )

        else ->
            ProfileMeasurements.inputText(existingValue)
    }

    val initialSecond = if (useFeetAndInches) {
        initialHeight?.second?.toString().orEmpty()
    } else {
        ""
    }

    // Changes remain local until the user confirms them.
    var firstValue by rememberSaveable {
        mutableStateOf(initialFirst)
    }

    var secondValue by rememberSaveable {
        mutableStateOf(initialSecond)
    }

    val unitLabel = when {
        useFeetAndInches -> "ft"
        isHeight -> "cm"
        isImperial -> "lbs"
        else -> "kg"
    }

    // These ranges are for convenient scrolling.
    // Manual entry also supports values outside the ranges.
    val values = when {
        useFeetAndInches -> 0..8
        isHeight -> 30..250
        isImperial -> 20..800
        else -> 10..350
    }

    val defaultValue = when {
        useFeetAndInches -> 5
        isHeight -> 170
        isImperial -> 150
        else -> 70
    }

    // Convert the selected measurement into the stored metric unit.
    val convertedValue = if (useFeetAndInches) {
        val feet = firstValue.ifBlank { "0" }.toIntOrNull()
        val inches = secondValue.ifBlank { "0" }.toIntOrNull()

        if (
            feet != null && feet >= 0 &&
            inches != null && inches in 0..11
        ) {
            ProfileMeasurements.heightToCm(feet, inches)
                .takeIf { it > 0.0 }
        } else {
            null
        }
    } else {
        ProfileMeasurements.parseMeasurement(firstValue)?.let {
            if (!isHeight && isImperial) {
                ProfileMeasurements.weightToKg(it)
            } else {
                it
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (isHeight) "Select Height" else "Select Weight"
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Scroll and select a value, or enter it manually.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MeasurementValueList(
                        values = values,
                        selectedValue = firstValue,
                        defaultValue = defaultValue,
                        unit = unitLabel,
                        onSelect = { firstValue = it },
                        modifier = Modifier.weight(1f)
                    )

                    if (useFeetAndInches) {
                        MeasurementValueList(
                            values = 0..11,
                            selectedValue = secondValue,
                            defaultValue = 7,
                            unit = "in",
                            onSelect = { secondValue = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                HorizontalDivider()

                // Allow direct entry instead of scrolling.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = firstValue,
                        onValueChange = { firstValue = it },
                        modifier = Modifier.weight(1f),
                        label = {
                            Text(
                                if (useFeetAndInches) {
                                    "Feet"
                                } else {
                                    unitLabel
                                }
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (useFeetAndInches) {
                                KeyboardType.Number
                            } else {
                                KeyboardType.Decimal
                            }
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )

                    if (useFeetAndInches) {
                        OutlinedTextField(
                            value = secondValue,
                            onValueChange = { secondValue = it },
                            modifier = Modifier.weight(1f),
                            label = { Text("Inches") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }

                TextButton(
                    onClick = {
                        onConfirm("")
                        onDismiss()
                    },
                    modifier = Modifier.align(
                        Alignment.CenterHorizontally
                    )
                ) {
                    Text("Clear measurement")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = convertedValue != null,
                onClick = {
                    convertedValue?.let { value ->

                        // Preserve the original measurement if unchanged.
                        val unchanged =
                            firstValue == initialFirst &&
                                    secondValue == initialSecond &&
                                    existingValue != null

                        onConfirm(
                            if (unchanged) {
                                storedValue
                            } else {
                                value.toString()
                            }
                        )

                        onDismiss()
                    }
                }
            ) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

// Scrollable list of selectable measurement values.
@Composable
private fun MeasurementValueList(
    values: IntRange,
    selectedValue: String,
    defaultValue: Int,
    unit: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val initialValue = selectedValue.toDoubleOrNull()
        ?.roundToInt()
        ?: defaultValue

    val initialIndex = (
            initialValue.coerceIn(values.first, values.last) -
                    values.first - 2
            ).coerceAtLeast(0)

    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = initialIndex
    )

    LazyColumn(
        state = listState,
        modifier = modifier.height(200.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(values.count()) { index ->
            val value = values.first + index

            val selected =
                selectedValue.toDoubleOrNull() == value.toDouble()

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable {
                        onSelect(value.toString())
                    }
                    .height(40.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$value $unit",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (selected) {
                        FontWeight.SemiBold
                    } else {
                        FontWeight.Normal
                    },
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }
        }
    }
}
