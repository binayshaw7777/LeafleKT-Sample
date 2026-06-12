package com.binayshaw7777.leaflektsample

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationSearching
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.binayshaw7777.leaflekt.LeaflektCameraPosition
import com.binayshaw7777.leaflekt.LeaflektLatLng
import com.binayshaw7777.leaflekt.LeaflektMapProperties
import com.binayshaw7777.leaflekt.LeaflektMapStyle
import com.binayshaw7777.leaflekt.LeaflektMapUiSettings
import com.binayshaw7777.leaflekt.compose.LeaflektMap
import com.binayshaw7777.leaflekt.compose.LeaflektMarker
import com.binayshaw7777.leaflekt.compose.LeaflektMarkerCluster
import com.binayshaw7777.leaflekt.compose.LeaflektPolyline
import com.binayshaw7777.leaflekt.compose.rememberLeaflektCameraPositionState
import com.binayshaw7777.leaflektsample.core.api.DirectionsEndpoint
import com.binayshaw7777.leaflektsample.data.SampleMapData
import com.binayshaw7777.leaflektsample.presentation.ExploreSearchBar
import com.binayshaw7777.leaflektsample.presentation.MapStyleSheet
import com.binayshaw7777.leaflektsample.presentation.MapViewModel
import com.binayshaw7777.leaflektsample.presentation.PlacePickerSheet
import com.binayshaw7777.leaflektsample.presentation.SampleTab
import com.binayshaw7777.leaflektsample.presentation.displayLabel

@Composable
fun SampleAppScreen(
    onBack: () -> Unit = {},
    olaMapsKey: String = "",
    viewModel: MapViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val explorePredictions by viewModel.explorePredictions.collectAsState()
    val directionsPredictions by viewModel.directionsPredictions.collectAsState()

    LaunchedEffect(olaMapsKey) {
        viewModel.configure(olaMapsKey)
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                SampleTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = state.selectedTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        icon = { Text(tab.shortLabel) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        when (state.selectedTab) {
            SampleTab.Explore -> ExploreContent(
                modifier = Modifier.padding(innerPadding),
                viewModel = viewModel,
                state = state,
                predictions = explorePredictions,
            )
            SampleTab.Directions -> DirectionsContent(
                modifier = Modifier.padding(innerPadding),
                viewModel = viewModel,
                state = state,
                predictions = directionsPredictions,
            )
            SampleTab.Clustering -> ClusteringContent(
                modifier = Modifier.padding(innerPadding),
                state = state,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExploreContent(
    modifier: Modifier,
    viewModel: MapViewModel,
    state: com.binayshaw7777.leaflektsample.presentation.MapUiState,
    predictions: List<com.binayshaw7777.leaflektsample.core.api.Prediction>,
) {
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var showStyleSheet by rememberSaveable { mutableStateOf(false) }

    val cameraState = rememberLeaflektCameraPositionState {
        position = LeaflektCameraPosition(SampleMapData.Kolkata, 11.0)
    }

    val selectedLoc = state.selectedExplorePlace?.geometry?.location
    LaunchedEffect(selectedLoc) {
        val loc = selectedLoc ?: return@LaunchedEffect
        cameraState.move(target = LeaflektLatLng(loc.lat, loc.lng), zoom = 15.0)
    }

    if (showStyleSheet) {
        MapStyleSheet(
            selectedMapStyle = state.selectedMapStyle,
            onMapStyleSelected = { viewModel.selectMapStyle(it); showStyleSheet = false },
            onDismissRequest = { showStyleSheet = false },
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        LeaflektMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraState,
            properties = LeaflektMapProperties(mapStyle = state.selectedMapStyle),
            uiSettings = LeaflektMapUiSettings(
                zoomControlsEnabled = false,
                showCurrentLocation = true,
            ),
            onReady = { viewModel.onMapReady(it) },
        ) {
            if (selectedLoc != null) {
                LeaflektMarker(
                    position = LeaflektLatLng(selectedLoc.lat, selectedLoc.lng),
                    title = state.selectedExplorePlace.headline(),
                    id = "explore-pin",
                )
            }
        }

        ExploreSearchBar(
            expanded = searchExpanded,
            searchQuery = state.exploreSearchQuery,
            onSearchQueryChange = viewModel::onExploreSearchQueryChange,
            onExpandedChange = { searchExpanded = it },
            isLoading = state.isExploreSearchLoading,
            onClear = viewModel::clearExploreSearch,
            predictions = predictions,
            onSearchPrediction = { pred ->
                viewModel.selectExplorePrediction(pred)
                searchExpanded = false
            },
        )

        if (!searchExpanded) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FloatingActionButton(
                    onClick = { showStyleSheet = true },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Icon(Icons.Default.Layers, contentDescription = "Map style")
                }
                FloatingActionButton(
                    onClick = { viewModel.centerOnCurrentLocation() },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Icon(Icons.Default.LocationSearching, contentDescription = "My location")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DirectionsContent(
    modifier: Modifier,
    viewModel: MapViewModel,
    state: com.binayshaw7777.leaflektsample.presentation.MapUiState,
    predictions: List<com.binayshaw7777.leaflektsample.core.api.Prediction>,
) {
    var showPicker by rememberSaveable { mutableStateOf(false) }
    var showStyleSheet by rememberSaveable { mutableStateOf(false) }
    var showDirectionsCard by rememberSaveable { mutableStateOf(true) }

    val cameraState = rememberLeaflektCameraPositionState {
        position = LeaflektCameraPosition(SampleMapData.Kolkata, 6.0)
    }

    LaunchedEffect(state.activeRoute) {
        val route = state.activeRoute ?: return@LaunchedEffect
        cameraState.move(target = route.cameraTarget(), zoom = route.recommendedZoom())
    }

    if (showPicker) {
        PlacePickerSheet(
            title = if (state.activeDirectionsEndpoint == DirectionsEndpoint.Origin) "From" else "To",
            query = state.directionsSearchQuery,
            onQueryChange = viewModel::onDirectionsSearchQueryChange,
            predictions = predictions,
            isLoading = state.isDirectionsSearchLoading,
            onPredictionSelected = { pred ->
                viewModel.selectDirectionsPrediction(pred)
                showPicker = false
            },
            onDismissRequest = {
                viewModel.clearDirectionsSearch()
                showPicker = false
            },
            onClear = { viewModel.onDirectionsSearchQueryChange("") },
        )
    }

    if (showStyleSheet) {
        MapStyleSheet(
            selectedMapStyle = state.selectedMapStyle,
            onMapStyleSelected = { viewModel.selectMapStyle(it); showStyleSheet = false },
            onDismissRequest = { showStyleSheet = false },
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        LeaflektMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraState,
            properties = LeaflektMapProperties(mapStyle = state.selectedMapStyle),
            uiSettings = LeaflektMapUiSettings(zoomControlsEnabled = false),
            onReady = { viewModel.onMapReady(it) },
        ) {
            state.selectedOriginPlace?.geometry?.location?.let { loc ->
                LeaflektMarker(
                    position = LeaflektLatLng(loc.lat, loc.lng),
                    title = "Origin",
                    id = "dir-origin",
                )
            }
            state.selectedDestinationPlace?.geometry?.location?.let { loc ->
                LeaflektMarker(
                    position = LeaflektLatLng(loc.lat, loc.lng),
                    title = "Destination",
                    id = "dir-dest",
                )
            }
            state.activeRoute?.let { route ->
                LeaflektPolyline(
                    points = route.points,
                    color = Color(0xFF1565C0),
                    width = 7f,
                    id = "dir-route",
                )
            }
        }

        Column(Modifier.fillMaxSize()) {
            if (showDirectionsCard) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                ) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            "Directions",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )

                        DirectionsPlaceButton(
                            label = "From",
                            place = state.selectedOriginPlace,
                            onTap = {
                                viewModel.beginDirectionsSearch(DirectionsEndpoint.Origin)
                                showPicker = true
                            },
                            onClear = { viewModel.clearDirectionsPlace(DirectionsEndpoint.Origin) },
                        )
                        DirectionsPlaceButton(
                            label = "To",
                            place = state.selectedDestinationPlace,
                            onTap = {
                                viewModel.beginDirectionsSearch(DirectionsEndpoint.Destination)
                                showPicker = true
                            },
                            onClear = { viewModel.clearDirectionsPlace(DirectionsEndpoint.Destination) },
                        )

                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = viewModel::swapDirectionsPlaces,
                                modifier = Modifier.weight(1f),
                                enabled = state.selectedOriginPlace != null || state.selectedDestinationPlace != null,
                            ) {
                                Icon(Icons.Default.SwapVert, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Swap")
                            }
                            Button(
                                onClick = viewModel::refreshRouteIfPossible,
                                modifier = Modifier.weight(1f),
                                enabled = state.selectedOriginPlace != null && state.selectedDestinationPlace != null && !state.isRouteLoading,
                            ) {
                                Text(if (state.isRouteLoading) "Loading\u2026" else "Get Route")
                            }
                        }

                        state.activeRoute?.let { route ->
                            val info = listOfNotNull(route.distanceLabel(), route.durationLabel())
                                .joinToString(" | ")
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = MaterialTheme.shapes.small,
                            ) {
                                Column(Modifier.fillMaxWidth().padding(10.dp)) {
                                    Text(
                                        route.summary ?: "Route ready",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    if (info.isNotEmpty()) {
                                        Text(
                                            info,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                }
                            }
                        }

                        state.routeErrorMessage?.let { error ->
                            Text(
                                error,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(end = 16.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FloatingActionButton(
                        onClick = { showDirectionsCard = !showDirectionsCard },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Icon(
                            imageVector = if (showDirectionsCard) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (showDirectionsCard) "Hide directions" else "Show directions",
                        )
                    }
                    FloatingActionButton(
                        onClick = { showStyleSheet = true },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Icon(Icons.Default.Layers, contentDescription = "Map style")
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectionsPlaceButton(
    label: String,
    place: com.binayshaw7777.leaflektsample.core.api.PlaceDetails?,
    onTap: () -> Unit,
    onClear: () -> Unit,
) {
    Card(
        onClick = onTap,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    place?.headline() ?: "Search $label",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (place != null) {
                IconButton(onClick = onClear) {
                    Icon(Icons.Default.Close, contentDescription = "Clear $label")
                }
            }
        }
    }
}

@Composable
private fun ClusteringContent(
    modifier: Modifier,
    state: com.binayshaw7777.leaflektsample.presentation.MapUiState,
) {
    var showStyleSheet by rememberSaveable { mutableStateOf(false) }

    val cameraState = rememberLeaflektCameraPositionState {
        position = LeaflektCameraPosition(SampleMapData.Kolkata, 11.0)
    }

    if (showStyleSheet) {
        MapStyleSheet(
            selectedMapStyle = state.selectedMapStyle,
            onMapStyleSelected = { /* style is handled by parent */ },
            onDismissRequest = { showStyleSheet = false },
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        LeaflektMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraState,
            properties = LeaflektMapProperties(mapStyle = state.selectedMapStyle),
            uiSettings = LeaflektMapUiSettings(zoomControlsEnabled = false),
            onReady = {},
        ) {
            LeaflektMarkerCluster(
                id = "sample-cluster",
                markers = SampleMapData.ClusterMarkers,
                maxClusterRadius = 80,
            )
        }

        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp)) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = MaterialTheme.shapes.small,
            ) {
                Text(
                    "100 markers \u2014 tap clusters to expand",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }

        FloatingActionButton(
            onClick = { showStyleSheet = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(16.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Icon(Icons.Default.Layers, contentDescription = "Map style")
        }
    }
}

@Composable
private fun SampleTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(onClick = onBack) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    modifier = Modifier.padding(10.dp),
                )
            }
        }
        Text(
            text = "LeafleKT Sample",
            style = MaterialTheme.typography.titleLarge,
        )
    }
}
