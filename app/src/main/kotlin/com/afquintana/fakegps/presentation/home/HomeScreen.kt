package com.afquintana.fakegps.presentation.home

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.afquintana.fakegps.R
import com.afquintana.fakegps.domain.model.FakeLocation
import com.afquintana.fakegps.domain.model.MockLocationError
import com.afquintana.fakegps.domain.model.MockLocationStatus
import com.afquintana.fakegps.presentation.map.LocationMap
import com.afquintana.fakegps.presentation.theme.Blue
import com.afquintana.fakegps.presentation.theme.Ink
import com.afquintana.fakegps.presentation.theme.Muted
import com.afquintana.fakegps.presentation.theme.Panel
import com.afquintana.fakegps.presentation.theme.Screen
import com.afquintana.fakegps.presentation.theme.Stroke
import com.afquintana.fakegps.presentation.theme.Success
import com.afquintana.fakegps.presentation.theme.Warning

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onMapLocationSelected: (Double, Double) -> Unit,
    onLatitudeChanged: (String) -> Unit,
    onLongitudeChanged: (String) -> Unit,
    onApplyManualCoordinates: () -> Unit,
    onStartMocking: () -> Unit,
    onStopMocking: () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Screen)
            .safeDrawingPadding()
            .padding(16.dp),
    ) {
        val expanded = maxWidth >= 840.dp

        if (expanded) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                MapPanel(
                    selectedLocation = uiState.selectedLocation,
                    onMapLocationSelected = onMapLocationSelected,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
                ControlPanel(
                    uiState = uiState,
                    onLatitudeChanged = onLatitudeChanged,
                    onLongitudeChanged = onLongitudeChanged,
                    onApplyManualCoordinates = onApplyManualCoordinates,
                    onStartMocking = onStartMocking,
                    onStopMocking = onStopMocking,
                    modifier = Modifier
                        .width(380.dp)
                        .fillMaxHeight(),
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                MapPanel(
                    selectedLocation = uiState.selectedLocation,
                    onMapLocationSelected = onMapLocationSelected,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 320.dp)
                        .weight(1f),
                )
                ControlPanel(
                    uiState = uiState,
                    onLatitudeChanged = onLatitudeChanged,
                    onLongitudeChanged = onLongitudeChanged,
                    onApplyManualCoordinates = onApplyManualCoordinates,
                    onStartMocking = onStartMocking,
                    onStopMocking = onStopMocking,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun MapPanel(
    selectedLocation: FakeLocation,
    onMapLocationSelected: (Double, Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = Panel,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, Stroke),
    ) {
        LocationMap(
            selectedLocation = selectedLocation,
            onLocationSelected = onMapLocationSelected,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun ControlPanel(
    uiState: HomeUiState,
    onLatitudeChanged: (String) -> Unit,
    onLongitudeChanged: (String) -> Unit,
    onApplyManualCoordinates: () -> Unit,
    onStartMocking: () -> Unit,
    onStopMocking: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = Panel,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, Stroke),
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .widthIn(min = 0.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Header()
            StatusLine(status = uiState.status)

            OutlinedTextField(
                value = uiState.latitudeText,
                onValueChange = onLatitudeChanged,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = stringResource(R.string.latitude)) },
                singleLine = true,
                isError = uiState.hasCoordinateError,
                keyboardOptions = coordinateKeyboardOptions(),
            )

            OutlinedTextField(
                value = uiState.longitudeText,
                onValueChange = onLongitudeChanged,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = stringResource(R.string.longitude)) },
                singleLine = true,
                isError = uiState.hasCoordinateError,
                keyboardOptions = coordinateKeyboardOptions(),
            )

            if (uiState.hasCoordinateError) {
                Text(
                    text = stringResource(R.string.error_invalid_coordinates),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            if (uiState.status is MockLocationStatus.Failed) {
                Text(
                    text = stringResource(uiState.status.error.toMessageRes()),
                    color = Warning,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Button(
                onClick = onApplyManualCoordinates,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(45.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Blue),
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(text = stringResource(R.string.apply_coordinates))
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Button(
                    onClick = onStartMocking,
                    enabled = !uiState.isRunning,
                    modifier = Modifier
                        .weight(1f)
                        .height(45.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Blue),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(text = stringResource(R.string.start))
                }

                OutlinedButton(
                    onClick = onStopMocking,
                    enabled = uiState.isRunning,
                    modifier = Modifier
                        .weight(1f)
                        .height(45.dp),
                    border = BorderStroke(1.dp, Blue),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(text = stringResource(R.string.stop), color = Blue)
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = stringResource(R.string.developer_options_hint),
                color = Muted,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun Header() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.app_name),
            color = Ink,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = stringResource(R.string.screen_subtitle),
            color = Muted,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun StatusLine(status: MockLocationStatus) {
    val (labelRes, color) = when (status) {
        is MockLocationStatus.Running -> R.string.status_running to Success
        is MockLocationStatus.Failed -> R.string.status_failed to Warning
        MockLocationStatus.Stopped -> R.string.status_stopped to Muted
    }

    Surface(
        color = color.copy(alpha = 0.10f),
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(
            text = stringResource(labelRes),
            color = color,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

private fun coordinateKeyboardOptions() = KeyboardOptions(
    keyboardType = KeyboardType.Decimal,
    imeAction = ImeAction.Done,
)

@StringRes
private fun MockLocationError.toMessageRes(): Int = when (this) {
    MockLocationError.InvalidCoordinates -> R.string.error_invalid_coordinates
    MockLocationError.MockLocationNotEnabled -> R.string.error_mock_not_enabled
    MockLocationError.ProviderUnavailable -> R.string.error_provider_unavailable
    MockLocationError.Unknown -> R.string.error_unknown
}
