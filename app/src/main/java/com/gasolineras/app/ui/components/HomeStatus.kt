package com.gasolineras.app.ui.components

import com.gasolineras.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gasolineras.app.ui.home.HomeUiState
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Date

@Composable
fun HomeStatus(
    state: HomeUiState,
    onLocationAction: () -> Unit,
    onRetry: () -> Unit,
    showLocationInfo: Boolean = true,
    showPriceInfo: Boolean = true,
    showWarning: Boolean = true
) {
    val position = if (state.manualLocationName != null) {
        stringResource(R.string.status_manual_reference, state.manualLocationName)
    } else if (state.userLocation.isDefaultLocation) {
        stringResource(R.string.status_madrid_reference)
    } else {
        stringResource(R.string.status_last_location,
            SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "ES")).format(Date(state.userLocation.obtainedAtMillis)))
    }
    val locationText = when {
        state.manualLocationName != null -> position
        !state.hasLocationPermission -> stringResource(R.string.status_permission_pending, position)
        !state.isLocationEnabled -> stringResource(R.string.status_location_off, position)
        state.isLocating -> stringResource(R.string.status_locating, position)
        state.locationMessage != null ->
            stringResource(R.string.status_message_retry, stringResource(state.locationMessage), position)
        state.userLocation.isDefaultLocation -> stringResource(R.string.status_tap_for_position, position)
        else -> position
    }
    Surface(color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
            if (showLocationInfo) {
                Text(
                    text = locationText,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.clickable(enabled = !state.isLocating, onClick = onLocationAction)
                        .padding(vertical = 4.dp)
                )
            }
            state.nearestStationMetersOutsideSpain?.takeIf { showLocationInfo }?.let { meters ->
                Text(
                    stringResource(R.string.outside_spain,
                        com.gasolineras.app.domain.util.DistanceCalculator.formatDistance(meters)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(vertical = 2.dp).semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
            if (showPriceInfo && state.isLoading) {
                Text(stringResource(R.string.status_loading_prices), style = MaterialTheme.typography.bodySmall)
            }
            if (showPriceInfo && state.savedAtMillis > 0L) {
                val savedDate = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "ES"))
                    .format(Date(state.savedAtMillis))
                Text(
                    text = stringResource(R.string.status_prices_dates,
                        state.officialDate?.takeIf { it.isNotBlank() } ?: stringResource(R.string.status_date_not_given), savedDate),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (showPriceInfo && com.gasolineras.app.domain.util.DataFreshness.isPublicationOld(state.officialDate)) {
                Text(stringResource(R.string.status_publication_old), style = MaterialTheme.typography.bodySmall)
            }
            state.dataWarning?.takeIf { showWarning }?.let { warning ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(warning), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite })
                    // An icon, so that large text does not leave the message half the width.
                    IconButton(onClick = onRetry, enabled = !state.isRefreshing) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.action_retry))
                    }
                }
            }
        }
    }
}
