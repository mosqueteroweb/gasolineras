package com.gasolineras.app.ui.home

import com.gasolineras.app.ui.findActivity
import androidx.compose.material.icons.filled.Translate
import com.gasolineras.app.ui.AppLanguage
import com.gasolineras.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.material.icons.filled.LocationCity
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.activity.compose.BackHandler
import com.gasolineras.app.ui.components.MapInformationControl
import com.gasolineras.app.ui.components.StationListContent
import com.gasolineras.app.ui.components.LocalityDialog
import com.gasolineras.app.ui.components.HomeStatus
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import com.gasolineras.app.ui.components.SettingsBottomSheet
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gasolineras.app.domain.model.FuelType
import com.gasolineras.app.domain.model.SortOption
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.filled.Info
import com.gasolineras.app.ui.components.FuelTypeSelector
import com.gasolineras.app.ui.components.MapLegendCard
import com.gasolineras.app.ui.components.NavigationHelper
import com.gasolineras.app.ui.components.RadiusFilterBar
import com.gasolineras.app.ui.components.StationCard
import com.gasolineras.app.ui.components.StationDetailDialog
import com.gasolineras.app.ui.map.StationMapView

internal data class MapEmptyBannerState(
    val dismissed: Boolean = false
) {
    fun shouldShow(visibleCount: Int, isLoading: Boolean): Boolean =
        visibleCount == 0 && !isLoading && !dismissed

    fun dismiss(): MapEmptyBannerState =
        if (dismissed) this else copy(dismissed = true)

    fun onVisibleCountChanged(visibleCount: Int): MapEmptyBannerState =
        if (visibleCount > 0 && dismissed) copy(dismissed = false) else this

    fun onContextChanged(): MapEmptyBannerState =
        if (dismissed) copy(dismissed = false) else this
}

/** The list needs about a phone's width, more with large text, but leaves the map almost half. */
internal fun listPaneShare(screenWidthDp: Int, fontScale: Float): Float =
    (360f * fontScale.coerceAtLeast(1f) / screenWidthDp).coerceIn(0.42f, 0.54f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onRequestLocationPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // Inner screen of a foldable, tablets and landscape: list and map at once.
    val configuration = LocalConfiguration.current
    val isTwoPane = configuration.screenWidthDp >= 600
    // Taller than wide, two columns are too narrow: the map goes above the list.
    val isStacked = isTwoPane && configuration.screenHeightDp > configuration.screenWidthDp
    val showsMap = state.isMapView || isTwoPane
    var isSearchExpanded by remember { mutableStateOf(false) }
    var mapCenterTrigger by remember { mutableIntStateOf(0) }
    var mapVisibleCount by remember { mutableIntStateOf(0) }
    var mapEmptyBannerDismissed by rememberSaveable { mutableStateOf(false) }
    val mapEmptyBannerContext = listOf(
        state.selectedFuels,
        state.selectedRadiusKm,
        state.onlyFavorites,
        state.searchQuery,
        state.errorMessage,
        state.manualLocationName
    )
    var lastMapEmptyBannerContext by remember { mutableStateOf(mapEmptyBannerContext) }
    if (lastMapEmptyBannerContext != mapEmptyBannerContext) {
        lastMapEmptyBannerContext = mapEmptyBannerContext
        mapEmptyBannerDismissed = MapEmptyBannerState(mapEmptyBannerDismissed).onContextChanged().dismissed
    }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showMapLegend by remember { mutableStateOf(false) }
    var mapCenter by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var showLocalities by remember { mutableStateOf(false) }
    var showMapInfo by remember { mutableStateOf(false) }
    var showAuthorship by remember { mutableStateOf(false) }
    val requestGpsCenter = {
        mapEmptyBannerDismissed = MapEmptyBannerState(mapEmptyBannerDismissed).onContextChanged().dismissed
        mapCenterTrigger++
        viewModel.recenterLocation()
        if (!state.hasLocationPermission || !state.isLocationEnabled) onRequestLocationPermission()
    }

    // Back from the map returns to the list unless the map is the start view.
    // Declared first so the overlay handler below takes priority while open.
    BackHandler(enabled = state.isMapView && !isTwoPane && viewModel.getDefaultViewPreference() != "MAP") {
        viewModel.setMapView(false)
    }

    BackHandler(enabled = !showSettingsSheet && state.selectedStationForDetail == null &&
        (showMapInfo || showMapLegend || isSearchExpanded || showOverflowMenu)) {
        when {
            showMapInfo -> showMapInfo = false
            showOverflowMenu -> showOverflowMenu = false
            showMapLegend -> showMapLegend = false
            isSearchExpanded -> {
                isSearchExpanded = false
                viewModel.onSearchQueryChanged("")
            }
        }
    }


    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        if (isSearchExpanded) {
                            TextField(
                                value = state.searchQuery,
                                onValueChange = { viewModel.onSearchQueryChanged(it) },
                                placeholder = {
                                    Text(
                                        stringResource(R.string.search_placeholder),
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f),
                                        fontSize = 15.sp
                                    )
                                },
                                singleLine = true,
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedTextColor = MaterialTheme.colorScheme.onPrimary,
                                    unfocusedTextColor = MaterialTheme.colorScheme.onPrimary,
                                    cursorColor = MaterialTheme.colorScheme.onPrimary,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.LocalGasStation,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Gass",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        if (isSearchExpanded) {
                            IconButton(onClick = {
                                isSearchExpanded = false
                                viewModel.onSearchQueryChanged("")
                            }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.search_close),
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    },
                    actions = {
                        if (isSearchExpanded) {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = stringResource(R.string.search_clear),
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // 1. Toggle Lista / Mapa (Accesible 48dp touch target, 24dp icon); not needed with both panes visible
                                if (!isTwoPane) IconButton(
                                    onClick = {
                                        showMapInfo = false
                                        val willBeMap = !state.isMapView
                                        if (willBeMap) mapCenterTrigger++
                                        viewModel.setMapView(willBeMap)
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (state.isMapView) Icons.AutoMirrored.Filled.ViewList else Icons.Default.Map,
                                        contentDescription = stringResource(if (state.isMapView) R.string.view_list else R.string.view_map),
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                // 2. Selector de Radio (Botón cápsula con icono y texto claro "10km")
                                val radiusDescription = stringResource(R.string.radius_a11y, state.selectedRadiusKm.toInt())
                                Surface(
                                    onClick = {
                                        val nextRadius = viewModel.cycleRadius()
                                        Toast.makeText(context, context.getString(R.string.radius_toast, nextRadius.toInt()), Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .padding(horizontal = 2.dp)
                                        .defaultMinSize(minHeight = 36.dp)
                                        // One announcement instead of the icon label followed by "10 km".
                                        .semantics { contentDescription = radiusDescription }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp).clearAndSetSemantics { }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.NearMe,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${state.selectedRadiusKm.toInt()} km",
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                // 3. Favoritos (Accesible 48dp touch target, 24dp icon)
                                IconButton(
                                    onClick = {
                                        viewModel.onToggleOnlyFavorites {
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.favourites_none),
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (state.onlyFavorites) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                        contentDescription = stringResource(if (state.onlyFavorites) R.string.favourites_show_all else R.string.favourites_only),
                                        tint = if (state.onlyFavorites) Color(0xFFFF5252) else MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                // 4. Menú de 3 puntos (Overflow Menu) (Accesible 48dp touch target, 24dp icon)
                                Box {
                                    IconButton(onClick = { showOverflowMenu = true }) {
                                        Icon(
                                            imageVector = Icons.Default.MoreVert,
                                            contentDescription = stringResource(R.string.menu_more),
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showOverflowMenu,
                                        onDismissRequest = { showOverflowMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.menu_refresh)) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Refresh,
                                                    contentDescription = null,
                                                    modifier = Modifier
                                                )
                                            },
                                            onClick = {
                                                showOverflowMenu = false
                                                viewModel.onRefresh()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.menu_search)) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Search,
                                                    contentDescription = null
                                                )
                                            },
                                            onClick = {
                                                showOverflowMenu = false
                                                isSearchExpanded = true
                                            }
                                        )
                                        DropdownMenuItem(
                                        text = { Text(stringResource(R.string.menu_choose_town)) },
                                        leadingIcon = { Icon(Icons.Default.LocationCity, contentDescription = null) },
                                        onClick = { showOverflowMenu = false; showLocalities = true; viewModel.loadLocalities() }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.menu_use_gps)) },
                                        leadingIcon = { Icon(Icons.Default.MyLocation, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            requestGpsCenter()
                                        }
                                    )
                                    DropdownMenuItem(
                                            text = { Text(stringResource(R.string.menu_settings)) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Settings,
                                                    contentDescription = null
                                                )
                                            },
                                            onClick = {
                                                showOverflowMenu = false
                                                showSettingsSheet = true
                                            }
                                        )
                                        // Named in the other language, so it can be found by someone who cannot read this one.
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.menu_language)) },
                                            leadingIcon = { Icon(Icons.Default.Translate, contentDescription = null) },
                                            onClick = {
                                                showOverflowMenu = false
                                                context.findActivity()?.let(AppLanguage::toggle)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.menu_authorship)) },
                                            leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                                            onClick = { showOverflowMenu = false; showAuthorship = true }
                                        )
                                        if (showsMap) {
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.menu_legend)) },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Default.Info,
                                                        contentDescription = null
                                                    )
                                                },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    showMapInfo = false
                                                    showMapLegend = true
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                )
                if (state.isLoading || state.isRefreshing || state.isLocating) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.primaryContainer
                    )
                }
            }
        },
        modifier = modifier
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Map with its floating controls. Beside the list, the list already shows the fuel row.
            val mapPane: @Composable (Modifier, Boolean) -> Unit = { paneModifier, showFuelSelector ->
                Box(modifier = paneModifier) {
                    StationMapView(
                        userLocation = state.userLocation,
                        stations = state.stations,
                        selectedFuels = state.selectedFuels,
                        minPricePerFuel = state.minPricePerFuel,
                        selectedRadiusKm = state.selectedRadiusKm,
                        onSelectStation = { viewModel.onSelectStation(it) },
                        onVisibleCountChanged = { count ->
                            mapVisibleCount = count
                            mapEmptyBannerDismissed = MapEmptyBannerState(mapEmptyBannerDismissed)
                                .onVisibleCountChanged(count).dismissed
                        },
                        centerTrigger = mapCenterTrigger,
                        referenceName = state.manualLocationName,
                        comparisonFuel = state.comparisonFuel,
                        onMapCenterChanged = { lat, lon -> mapCenter = lat to lon },
                        modifier = Modifier.fillMaxSize()
                    )

                    Surface(modifier = Modifier.align(Alignment.BottomStart)
                        // Clear of the two round buttons at the other end.
                        .padding(start = 8.dp, end = 148.dp, bottom = 8.dp), color = MaterialTheme.colorScheme.surface) {
                        TextButton(onClick = { NavigationHelper.openLink(context, "https://www.openstreetmap.org/copyright") }) {
                            Text("© OpenStreetMap contributors", fontSize = 10.sp)
                        }
                    }

                    // Keep the zone action below the fuel row, aligned with GLP.
                    val searchHereLabel = stringResource(R.string.map_search_here)
                    Column(
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (showFuelSelector) {
                            FuelTypeSelector(
                                selectedFuels = state.selectedFuels,
                                visibleFuels = state.visibleFuels,
                                onToggleFuel = { viewModel.onToggleFuel(it) }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.primary,
                                shadowElevation = 4.dp
                            ) {
                                IconButton(
                                    onClick = {
                                        mapCenter?.let { (lat, lon) ->
                                            mapEmptyBannerDismissed = MapEmptyBannerState(mapEmptyBannerDismissed)
                                                .onContextChanged().dismissed
                                            viewModel.useManualLocation(lat, lon, context.getString(R.string.map_zone))
                                        }
                                    },
                                    enabled = mapCenter != null,
                                    modifier = Modifier.size(48.dp).semantics {
                                        contentDescription = searchHereLabel
                                    }
                                ) {
                                    Box(modifier = Modifier.size(32.dp)) {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = null,
                                            modifier = Modifier.align(Alignment.TopStart).size(28.dp)
                                        )
                                        Icon(
                                            imageVector = Icons.Default.MyLocation,
                                            contentDescription = null,
                                            modifier = Modifier.align(Alignment.BottomEnd)
                                                .background(MaterialTheme.colorScheme.surface, CircleShape)
                                                .size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Floating Legend Card when expanded
                    if (showMapLegend) {
                        MapLegendCard(
                            radiusKm = state.selectedRadiusKm,
                            onDismiss = { showMapLegend = false },
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 14.dp, end = 14.dp, bottom = 72.dp)
                                .widthIn(max = 340.dp)
                        )
                    }

                    // Floating GPS recenter button at bottom-end (ergonomic 52dp)
                    FloatingActionButton(
                        onClick = {
                            requestGpsCenter()
                        },
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                        shape = CircleShape,
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 16.dp)
                            .size(52.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = stringResource(R.string.map_center_me),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    // Floating empty state banner in map mode (when current map viewport has no stations)
                    if (MapEmptyBannerState(mapEmptyBannerDismissed).shouldShow(mapVisibleCount, state.isLoading)) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 24.dp)
                                .widthIn(max = 340.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 20.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = when {
                                            state.errorMessage != null -> stringResource(state.errorMessage!!)
                                            state.onlyFavorites -> stringResource(R.string.map_empty_favourites)
                                            state.nearestStationMetersOutsideSpain != null -> stringResource(R.string.outside_spain_hint)
                                            state.stations.isEmpty() -> stringResource(R.string.map_empty_radius, state.selectedRadiusKm.toInt())
                                            else -> stringResource(R.string.map_empty_view)
                                        },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Start,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(top = 12.dp, end = 4.dp)
                                    )
                                    IconButton(
                                        onClick = {
                                            mapEmptyBannerDismissed = MapEmptyBannerState(mapEmptyBannerDismissed)
                                                .dismiss().dismissed
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = stringResource(R.string.map_close_notice),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        when {
                                            state.errorMessage != null -> viewModel.onRefresh()
                                            state.stations.isEmpty() -> viewModel.cycleRadius()
                                            !state.hasLocationPermission || !state.isLocationEnabled -> onRequestLocationPermission()
                                            else -> viewModel.recenterLocation { mapCenterTrigger++ }
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.padding(end = 12.dp)
                                ) {
                                    Text(
                                        text = when {
                                            state.errorMessage != null -> stringResource(R.string.action_retry)
                                            state.stations.isEmpty() -> stringResource(R.string.map_change_radius)
                                            else -> stringResource(R.string.map_center_location)
                                        },
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                    MapInformationControl(
                        state = state,
                        expanded = showMapInfo,
                        onExpandedChange = { expanded ->
                            showMapInfo = expanded
                            if (expanded) showMapLegend = false
                        },
                        onLocationAction = onRequestLocationPermission,
                        onRetry = { viewModel.onRefresh() },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            when {
                isStacked -> Column(modifier = Modifier.fillMaxSize()) {
                    mapPane(Modifier.weight(0.42f).fillMaxWidth(), false)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    StationListContent(state, viewModel, onRequestLocationPermission,
                        onNavigate = { NavigationHelper.navigateToStation(context, it) },
                        modifier = Modifier.weight(0.58f))
                }
                isTwoPane -> Row(modifier = Modifier.fillMaxSize()) {
                    val listShare = listPaneShare(configuration.screenWidthDp, configuration.fontScale)
                    StationListContent(state, viewModel, onRequestLocationPermission,
                        onNavigate = { NavigationHelper.navigateToStation(context, it) },
                        modifier = Modifier.weight(listShare))
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    mapPane(Modifier.weight(1f - listShare).fillMaxHeight(), false)
                }
                state.isMapView -> mapPane(Modifier.fillMaxSize(), true)
                else -> StationListContent(state, viewModel, onRequestLocationPermission,
                    onNavigate = { NavigationHelper.navigateToStation(context, it) })
            }
        }
    }

    if (showAuthorship) com.gasolineras.app.ui.components.AuthorshipDialog { showAuthorship = false }

    if (showLocalities) LocalityDialog(state, viewModel) { showLocalities = false }

    // Detail dialog popup (works for both Map and List modes)
    state.selectedStationForDetail?.let { station ->
        StationDetailDialog(
            station = station,
            onDismiss = { viewModel.onSelectStation(null) },
            onNavigate = {
                viewModel.onSelectStation(null)
                NavigationHelper.navigateToStation(context, station)
            },
            onToggleFavorite = {
                viewModel.onToggleFavorite(station.id)
            },
            distanceOrigin = when {
                state.manualLocationName != null -> state.manualLocationName!!
                state.userLocation.isDefaultLocation -> stringResource(R.string.detail_from_madrid)
                else -> stringResource(R.string.detail_from_you)
            },
            preferredFuels = state.visibleFuels
        )
    }

    // Settings & Preferences BottomSheet
    if (showSettingsSheet) {
        SettingsBottomSheet(
            visibleFuels = state.visibleFuels,
            defaultSelectedFuels = viewModel.getDefaultSelectedFuelsPreference(),
            defaultView = viewModel.getDefaultViewPreference(),
            defaultRadiusKm = viewModel.getDefaultRadiusPreference(),
            defaultSort = viewModel.getDefaultSortPreference(),
            themeMode = state.themeMode,
            onSavePreferences = { vis, sel, view, rad, sort, theme ->
                viewModel.updatePreferences(vis, sel, view, rad, sort, theme)
            },
            onRefreshPrices = {
                viewModel.onRefresh()
            },
            onClearData = viewModel::clearPrivateData,
            rememberLocation = state.rememberLocation,
            onDismissRequest = { showSettingsSheet = false }
        )
    }
}
