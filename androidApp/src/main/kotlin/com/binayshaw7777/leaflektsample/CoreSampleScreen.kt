package com.binayshaw7777.leaflektsample

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationSearching
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.binayshaw7777.leaflekt.LeaflektCameraPosition
import com.binayshaw7777.leaflekt.LeaflektLatLng
import com.binayshaw7777.leaflekt.LeaflektMapProperties
import com.binayshaw7777.leaflekt.LeaflektMapStyle
import com.binayshaw7777.leaflekt.LeaflektMapUiSettings
import com.binayshaw7777.leaflekt.compose.LeaflektMap
import com.binayshaw7777.leaflekt.compose.LeaflektMarker
import com.binayshaw7777.leaflekt.compose.LeaflektPolyline
import com.binayshaw7777.leaflekt.compose.rememberLeaflektCameraPositionState
import com.binayshaw7777.leaflektsample.core.Kolkata
import com.binayshaw7777.leaflektsample.core.api.DirectionsEndpoint
import com.binayshaw7777.leaflektsample.presentation.CoreTab
import com.binayshaw7777.leaflektsample.presentation.CoreViewModel

/**
 * Android-only Compose screen with OLA Maps search + directions.
 */
@Composable
fun CoreSampleScreen(
    onBack: () -> Unit = {},
    olaMapsKey: String = "",
    viewModel: CoreViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val explorePredictions by viewModel.explorePredictions.collectAsState()
    val directionsPredictions by viewModel.directionsPredictions.collectAsState()

    LaunchedEffect(olaMapsKey) {
        viewModel.configure(olaMapsKey)
    }

    val cameraPositionState = rememberLeaflektCameraPositionState {
        position = LeaflektCameraPosition(Kolkata, 11.0)
    }

    LaunchedEffect(state.selectedTab, state.mapReady) {
        if (!state.mapReady) return@LaunchedEffect
        viewModel.loadTabContent(state.selectedTab)
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                CoreTab.entries.forEach { tab ->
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
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            LeaflektMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = LeaflektMapProperties(mapStyle = state.selectedMapStyle),
                uiSettings = LeaflektMapUiSettings(zoomControlsEnabled = false, showCurrentLocation = true),
                onReady = { viewModel.onMapReady(it) },
            ) {
                state.selectedExplorePlace?.geometry?.location?.let { loc ->
                    LeaflektMarker(position = LeaflektLatLng(loc.lat, loc.lng), title = state.selectedExplorePlace?.headline(), id = "explore-pin")
                }
                state.selectedOriginPlace?.geometry?.location?.let { loc ->
                    LeaflektMarker(position = LeaflektLatLng(loc.lat, loc.lng), title = "Origin", id = "dir-origin")
                }
                state.selectedDestinationPlace?.geometry?.location?.let { loc ->
                    LeaflektMarker(position = LeaflektLatLng(loc.lat, loc.lng), title = "Destination", id = "dir-dest")
                }
                state.activeRoute?.let { route ->
                    LeaflektPolyline(points = route.points, color = Color(0xFF1565C0), width = 7f, id = "dir-route")
                }
            }

            when (state.selectedTab) {
                CoreTab.Explore -> CoreExploreOverlay(viewModel = viewModel, state = state, predictions = explorePredictions)
                CoreTab.Directions -> CoreDirectionsOverlay(viewModel = viewModel, state = state, predictions = directionsPredictions)
                CoreTab.Clustering -> CoreFabOverlay(showStyleSheet = false)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CoreExploreOverlay(
    viewModel: CoreViewModel,
    state: com.binayshaw7777.leaflektsample.presentation.CoreUiState,
    predictions: List<com.binayshaw7777.leaflektsample.core.api.Prediction>,
) {
    var searchExpanded by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        SearchBar(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp),
            inputField = {
                SearchBarDefaults.InputField(
                    query = state.exploreSearchQuery,
                    onQueryChange = viewModel::onExploreSearchQueryChange,
                    onSearch = { searchExpanded = false },
                    expanded = searchExpanded,
                    onExpandedChange = { searchExpanded = it },
                    placeholder = { Text("Search places\u2026") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.isExploreSearchLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        }
                        if (state.exploreSearchQuery.isNotEmpty()) {
                            IconButton(onClick = viewModel::clearExploreSearch) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                    },
                )
            },
            expanded = searchExpanded,
            onExpandedChange = { searchExpanded = it },
        ) {
            LazyColumn {
                items(predictions.size) { i ->
                    val pred = predictions[i]
                    ListItem(
                        headlineContent = { Text(pred.structuredFormatting?.mainText ?: pred.description, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        supportingContent = { pred.structuredFormatting?.secondaryText?.let { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
                        leadingContent = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                    )
                    if (i < predictions.lastIndex) HorizontalDivider()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CoreDirectionsOverlay(
    viewModel: CoreViewModel,
    state: com.binayshaw7777.leaflektsample.presentation.CoreUiState,
    predictions: List<com.binayshaw7777.leaflektsample.core.api.Prediction>,
) {
    var showStyleSheet by rememberSaveable { mutableStateOf(false) }
    var showDirectionsCard by rememberSaveable { mutableStateOf(true) }
    var showPicker by rememberSaveable { mutableStateOf(false) }

    if (showPicker) {
        CorePlacePicker(
            title = if (state.activeDirectionsEndpoint == DirectionsEndpoint.Origin) "From" else "To",
            query = state.directionsSearchQuery,
            onQueryChange = viewModel::onDirectionsSearchQueryChange,
            predictions = predictions,
            isLoading = state.isDirectionsSearchLoading,
            onPredictionSelected = { viewModel.selectDirectionsPrediction(it); showPicker = false },
            onDismissRequest = { viewModel.clearDirectionsSearch(); showPicker = false },
        )
    }

    Column(Modifier.fillMaxSize()) {
        if (showDirectionsCard) {
            Card(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Directions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                    CorePlaceButton("From", state.selectedOriginPlace,
                        onTap = { viewModel.beginDirectionsSearch(DirectionsEndpoint.Origin); showPicker = true },
                        onClear = { viewModel.clearDirectionsPlace(DirectionsEndpoint.Origin) })
                    CorePlaceButton("To", state.selectedDestinationPlace,
                        onTap = { viewModel.beginDirectionsSearch(DirectionsEndpoint.Destination); showPicker = true },
                        onClear = { viewModel.clearDirectionsPlace(DirectionsEndpoint.Destination) })

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = viewModel::swapDirectionsPlaces, modifier = Modifier.weight(1f),
                            enabled = state.selectedOriginPlace != null || state.selectedDestinationPlace != null) {
                            Icon(Icons.Default.SwapVert, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Swap")
                        }
                        Button(onClick = viewModel::refreshRouteIfPossible, modifier = Modifier.weight(1f),
                            enabled = state.selectedOriginPlace != null && state.selectedDestinationPlace != null && !state.isRouteLoading) {
                            Text(if (state.isRouteLoading) "Loading\u2026" else "Get Route")
                        }
                    }

                    state.activeRoute?.let { route ->
                        val info = listOfNotNull(route.distanceLabel(), route.durationLabel()).joinToString(" | ")
                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.small) {
                            Column(Modifier.fillMaxWidth().padding(10.dp)) {
                                Text(route.summary ?: "Route ready", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                if (info.isNotEmpty()) Text(info, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }
                    state.routeErrorMessage?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(end = 16.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.End) {
            FloatingActionButton(onClick = { showStyleSheet = !showStyleSheet }, containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Icon(Icons.Default.Layers, contentDescription = "Map style")
            }
        }
    }
}

@Composable
private fun CorePlaceButton(
    label: String,
    place: com.binayshaw7777.leaflektsample.core.api.PlaceDetails?,
    onTap: () -> Unit,
    onClear: () -> Unit,
) {
    Card(onClick = onTap, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(place?.headline() ?: "Search $label", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (place != null) {
                IconButton(onClick = onClear) { Icon(Icons.Default.Close, contentDescription = "Clear $label") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CorePlacePicker(
    title: String,
    query: String,
    onQueryChange: (String) -> Unit,
    predictions: List<com.binayshaw7777.leaflektsample.core.api.Prediction>,
    isLoading: Boolean,
    onPredictionSelected: (com.binayshaw7777.leaflektsample.core.api.Prediction) -> Unit,
    onDismissRequest: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismissRequest, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).navigationBarsPadding()) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 12.dp))
            SearchBar(
                modifier = Modifier.fillMaxWidth(),
                inputField = {
                    SearchBarDefaults.InputField(
                        query = query, onQueryChange = onQueryChange, onSearch = {},
                        expanded = true, onExpandedChange = {},
                        placeholder = { Text("Search places\u2026") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (isLoading) CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            if (query.isNotEmpty()) { IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Default.Close, contentDescription = "Clear") } }
                        },
                    )
                }, expanded = true, onExpandedChange = {},
            ) {
                LazyColumn {
                    items(predictions.size) { i ->
                        val p = predictions[i]
                        ListItem(
                            headlineContent = { Text(p.structuredFormatting?.mainText ?: p.description, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            supportingContent = { p.structuredFormatting?.secondaryText?.let { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
                            leadingContent = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                        )
                        if (i < predictions.lastIndex) HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun CoreFabOverlay(showStyleSheet: Boolean) {
    /* stub for clustering FAB if needed */
}

private fun LeaflektMapStyle.displayLabel(): String = when (this) {
    LeaflektMapStyle.OpenStreetMap -> "OSM"
    LeaflektMapStyle.CartoLight -> "Light"
    LeaflektMapStyle.CartoDark -> "Dark"
    LeaflektMapStyle.OpenTopoMap -> "Topo"
    LeaflektMapStyle.EsriWorldImagery -> "Satellite"
    LeaflektMapStyle.OpenFreeMapLiberty -> "Liberty"
    LeaflektMapStyle.OpenFreeMapFiord -> "Fiord"
    LeaflektMapStyle.OpenFreeMapBright -> "Bright"
}
