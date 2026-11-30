package io.github.philips148.wellnesscoach.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.philips148.wellnesscoach.ui.components.TrackerHeader
import io.github.philips148.wellnesscoach.ui.theme.HealthAndWellnessCoachTheme

// Displays the user's profile during registration and account management.
@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    uiState: ProfileUiState = ProfileUiState(),
    onUsernameChange: (String) -> Unit = {},
    onHeightChange: (String) -> Unit = {},
    onWeightChange: (String) -> Unit = {},
    onSaveClick: () -> Unit = {},
    onRetryClick: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    val showSetup = uiState.isSetupFlow || uiState.isNewProfile

    val title = if (showSetup) {
        "Complete Your Profile"
    } else {
        "Profile"
    }

    // Units only affect how measurements are displayed.
    var units by rememberSaveable {
        mutableStateOf(ProfileUnits.IMPERIAL)
    }

    var activeMeasurement by rememberSaveable {
        mutableStateOf<ProfileMeasurement?>(null)
    }

    val locale = LocalConfiguration.current.locales[0]

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // Registration setup does not allow navigating back.
        if (uiState.isSetupFlow) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        } else {
            TrackerHeader(
                title = title,
                onBackClick = onBackClick,
                enabled = !uiState.isSaving
            )
        }

        when {
            uiState.isLoading -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator()

                    Text(
                        text = "Loading your profile...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            uiState.loadFailed -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement =
                                Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = uiState.errorMessage
                                    ?: "Couldn't load your profile. Please try again.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )

                            Button(
                                onClick = onRetryClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("Retry")
                            }
                        }
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ProfileAvatar(
                        username = uiState.username
                    )

                    Text(
                        text = "Personal Information",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )

                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.outlinedCardColors(
                            containerColor =
                                MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement =
                                Arrangement.spacedBy(16.dp)
                        ) {
                            OutlinedTextField(
                                value = uiState.username,
                                onValueChange = onUsernameChange,
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !uiState.isSaving,
                                label = { Text("Username") },
                                placeholder = {
                                    Text("Enter a username")
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp)
                            )

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant
                            )

                            Text(
                                text = "Measurement Units",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )

                            ProfileUnitSelector(
                                selectedUnits = units,
                                onUnitsChange = { units = it },
                                enabled = !uiState.isSaving
                            )

                            // Display the saved metric values in the
                            // user's selected measurement system.
                            ProfileMeasurementField(
                                title = "Height",
                                value = ProfileMeasurements.display(
                                    storedValue = uiState.heightCm,
                                    measurement =
                                        ProfileMeasurement.HEIGHT,
                                    units = units,
                                    locale = locale
                                ),
                                icon = Icons.Default.Straighten,
                                enabled = !uiState.isSaving,
                                onClick = {
                                    activeMeasurement =
                                        ProfileMeasurement.HEIGHT
                                }
                            )

                            ProfileMeasurementField(
                                title = "Weight",
                                value = ProfileMeasurements.display(
                                    storedValue = uiState.weightKg,
                                    measurement =
                                        ProfileMeasurement.WEIGHT,
                                    units = units,
                                    locale = locale
                                ),
                                icon = Icons.Default.MonitorWeight,
                                enabled = !uiState.isSaving,
                                onClick = {
                                    activeMeasurement =
                                        ProfileMeasurement.WEIGHT
                                }
                            )
                        }
                    }

                    // Display validation and save errors.
                    uiState.errorMessage?.let { message ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = message,
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color =
                                    MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }

                    // Confirm that the profile was saved.
                    uiState.successMessage?.let { message ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color =
                                MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = message,
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color =
                                    MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Button(
                        onClick = onSaveClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        enabled = !uiState.isSaving,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )

                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        Text(
                            text = when {
                                uiState.isSaving -> "Saving..."
                                showSetup -> "Continue"
                                else -> "Save changes"
                            }
                        )
                    }
                }
            }
        }
    }

    // Only update the profile when a measurement is confirmed.
    activeMeasurement?.let { measurement ->
        ProfileMeasurementPicker(
            measurement = measurement,
            units = units,
            storedValue = when (measurement) {
                ProfileMeasurement.HEIGHT -> uiState.heightCm
                ProfileMeasurement.WEIGHT -> uiState.weightKg
            },
            onConfirm = { value ->
                when (measurement) {
                    ProfileMeasurement.HEIGHT -> onHeightChange(value)
                    ProfileMeasurement.WEIGHT -> onWeightChange(value)
                }
            },
            onDismiss = {
                activeMeasurement = null
            }
        )
    }
}

// Displays a default avatar and the user's current username.
@Composable
private fun ProfileAvatar(
    username: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .background(
                    color = MaterialTheme.colorScheme.primary.copy(
                        alpha = 0.12f
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
        }

        Text(
            text = username.ifBlank { "Your Profile" },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

// Switch between Imperial and Metric display units.
@Composable
private fun ProfileUnitSelector(
    selectedUnits: ProfileUnits,
    onUnitsChange: (ProfileUnits) -> Unit,
    enabled: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ProfileUnitButton(
            title = "Imperial",
            selected = selectedUnits == ProfileUnits.IMPERIAL,
            enabled = enabled,
            onClick = {
                onUnitsChange(ProfileUnits.IMPERIAL)
            },
            modifier = Modifier.weight(1f)
        )

        ProfileUnitButton(
            title = "Metric",
            selected = selectedUnits == ProfileUnits.METRIC,
            enabled = enabled,
            onClick = {
                onUnitsChange(ProfileUnits.METRIC)
            },
            modifier = Modifier.weight(1f)
        )
    }
}

// Highlight the currently selected measurement system.
@Composable
private fun ProfileUnitButton(
    title: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (selected) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.heightIn(min = 44.dp),
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(
                horizontal = 12.dp,
                vertical = 8.dp
            )
        ) {
            Text(title)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.heightIn(min = 44.dp),
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(
                horizontal = 12.dp,
                vertical = 8.dp
            )
        ) {
            Text(title)
        }
    }
}

// Displays a measurement and opens its selector when tapped.
@Composable
private fun ProfileMeasurementField(
    title: String,
    value: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = "Optional",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        OutlinedCard(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = value,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (value == "Not set") {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )

                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Preview(
    name = "New profile",
    showBackground = true,
    widthDp = 360,
    heightDp = 720
)
@Composable
private fun NewProfileScreenPreview() {
    HealthAndWellnessCoachTheme {
        ProfileScreen()
    }
}

@Preview(
    name = "Setup existing registration profile",
    showBackground = true,
    widthDp = 360,
    heightDp = 720
)
@Composable
private fun SetupProfileScreenPreview() {
    HealthAndWellnessCoachTheme {
        ProfileScreen(
            uiState = ProfileUiState(
                username = "Adam",
                isNewProfile = false,
                isSetupFlow = true
            )
        )
    }
}

@Preview(
    name = "Edit profile",
    showBackground = true,
    widthDp = 360,
    heightDp = 720
)
@Composable
private fun EditProfileScreenPreview() {
    HealthAndWellnessCoachTheme {
        ProfileScreen(
            uiState = ProfileUiState(
                username = "Adam",
                heightCm = "175",
                weightKg = "75",
                isNewProfile = false
            )
        )
    }
}

@Preview(
    name = "Loading profile",
    showBackground = true,
    widthDp = 360,
    heightDp = 720
)
@Composable
private fun LoadingProfileScreenPreview() {
    HealthAndWellnessCoachTheme {
        ProfileScreen(
            uiState = ProfileUiState(
                isLoading = true
            )
        )
    }
}

@Preview(
    name = "Profile load failed",
    showBackground = true,
    widthDp = 360,
    heightDp = 720
)
@Composable
private fun ProfileLoadFailedScreenPreview() {
    HealthAndWellnessCoachTheme {
        ProfileScreen(
            uiState = ProfileUiState(
                loadFailed = true,
                errorMessage =
                    "Couldn't load your profile. Please try again."
            )
        )
    }
}

@Preview(
    name = "Profile error",
    showBackground = true,
    widthDp = 360,
    heightDp = 720
)
@Composable
private fun ProfileErrorScreenPreview() {
    HealthAndWellnessCoachTheme {
        ProfileScreen(
            uiState = ProfileUiState(
                username = "Adam",
                heightCm = "-5",
                errorMessage = "Height must be a positive number."
            )
        )
    }
}

@Preview(
    name = "Profile saved",
    showBackground = true,
    widthDp = 360,
    heightDp = 720
)
@Composable
private fun ProfileSavedScreenPreview() {
    HealthAndWellnessCoachTheme {
        ProfileScreen(
            uiState = ProfileUiState(
                username = "Adam",
                heightCm = "175",
                weightKg = "75",
                isNewProfile = false,
                successMessage = "Your changes were saved."
            )
        )
    }
}
