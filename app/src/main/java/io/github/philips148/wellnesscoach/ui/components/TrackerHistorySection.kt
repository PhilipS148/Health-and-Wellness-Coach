package io.github.philips148.wellnesscoach.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private const val DEFAULT_VISIBLE_RECORDS = 5

// Shared history section that can display different types of records.
fun <T> LazyListScope.trackerHistorySection(
    title: String,
    records: List<T>,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    recordKey: (T) -> Any,
    isLoading: Boolean = false,
    refreshEnabled: Boolean = true,
    emptyContent: @Composable () -> Unit,
    recordContent: @Composable (T) -> Unit
) {
    item {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )

            IconButton(
                onClick = onRefresh,
                enabled = refreshEnabled && !isLoading
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh records",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }

    // Show an empty state only when records are not loading.
    if (records.isEmpty() && !isLoading) {
        item {
            emptyContent()
        }
    }

    // Initially display only the first five records.
    val visibleRecords = if (expanded) {
        records
    } else {
        records.take(DEFAULT_VISIBLE_RECORDS)
    }

    items(
        items = visibleRecords,
        key = recordKey
    ) { record ->
        recordContent(record)
    }

    // Allow users to expand or collapse longer histories.
    if (records.size > DEFAULT_VISIBLE_RECORDS) {
        item {
            OutlinedButton(
                onClick = {
                    onExpandedChange(!expanded)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (expanded) {
                        "Show less"
                    } else {
                        "View all ${records.size} entries"
                    }
                )

                Icon(
                    imageVector = if (expanded) {
                        Icons.Default.KeyboardArrowUp
                    } else {
                        Icons.Default.KeyboardArrowDown
                    },
                    contentDescription = null,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .size(20.dp)
                )
            }
        }
    }
}