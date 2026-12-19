package com.gasolineras.app.ui.components

import com.gasolineras.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.gasolineras.app.domain.model.GasStation
import com.gasolineras.app.domain.model.SortOption
import com.gasolineras.app.ui.home.HomeUiState
import com.gasolineras.app.ui.home.HomeViewModel

@OptIn(ExperimentalLayoutApi::class)
/** One scrolling surface keeps stations reachable in landscape and with large text. */
@Composable
fun StationListContent(
    state: HomeUiState,
    viewModel: HomeViewModel,
    onLocationAction: () -> Unit,
    onNavigate: (GasStation) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item("location") { HomeStatus(state, onLocationAction, { viewModel.onRefresh() }, showPriceInfo = false) }
        item("fuels") { FuelTypeSelector(state.selectedFuels, viewModel::onToggleFuel, state.visibleFuels) }
        item("sorting") {
            // The button drops to its own line when both do not fit, instead of squeezing the count.
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(if (state.isLoading) stringResource(R.string.list_searching) else if (state.stations.size == 1)
                        stringResource(R.string.list_found_one) else stringResource(R.string.list_found_many, state.stations.size),
                    modifier = Modifier.padding(end = 12.dp).semantics { liveRegion = LiveRegionMode.Polite })
                val comparisonFuel = stringResource(state.comparisonFuel.shortNameRes)
                val sortDescription = if (state.selectedSort == SortOption.CHEAPEST)
                    stringResource(R.string.sort_by_price_a11y, comparisonFuel)
                else stringResource(R.string.sort_by_distance_a11y)
                Surface(
                    onClick = viewModel::toggleSort,
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.heightIn(min = 48.dp)
                        .semantics {
                            contentDescription = sortDescription
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).clearAndSetSemantics { }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null, modifier = Modifier.size(17.dp))
                        Text(
                            if (state.selectedSort == SortOption.CHEAPEST) stringResource(R.string.sort_cheapest, comparisonFuel)
                            else stringResource(R.string.sort_nearest),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
        if (state.isLoading) {
            item("loading") { CircularProgressIndicator(Modifier.padding(16.dp)) }
        } else if (state.errorMessage != null) {
            item("error") {
                Column(Modifier.padding(16.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
                    Text(stringResource(state.errorMessage))
                    Button(onClick = { viewModel.onRefresh() }) { Text(stringResource(R.string.action_retry)) }
                }
            }
        } else if (state.stations.isEmpty()) {
            item("empty") {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(if (state.onlyFavorites) R.string.list_no_favourites_match else R.string.list_none_found))
                    Text(stringResource(
                        if (state.nearestStationMetersOutsideSpain != null) R.string.outside_spain_hint else R.string.list_empty_hint))
                    TextButton(onClick = { viewModel.cycleRadius() }) { Text(stringResource(R.string.list_change_radius)) }
                    if (state.onlyFavorites) TextButton(onClick = viewModel::onToggleOnlyFavorites) { Text(stringResource(R.string.list_show_all)) }
                }
            }
        } else {
            itemsIndexed(state.stations, key = { index, station -> "${station.id}_$index" }) { _, station ->
                val cheapest = state.cheapestFuelsFor(station)
                Box(Modifier.padding(horizontal = 16.dp)) {
                    StationCard(station = station, selectedFuels = state.selectedFuels,
                        visibleFuels = state.visibleFuels, isCheapestInArea = cheapest.isNotEmpty(),
                        cheapestForFuels = cheapest, onClick = { viewModel.onSelectStation(station) },
                        onNavigateClick = { onNavigate(station) },
                        onToggleFavorite = { viewModel.onToggleFavorite(station.id) })
                }
            }
        }
        item("ministry") { HomeStatus(state, onLocationAction, { viewModel.onRefresh() }, showLocationInfo = false, showWarning = false) }
    }
}
