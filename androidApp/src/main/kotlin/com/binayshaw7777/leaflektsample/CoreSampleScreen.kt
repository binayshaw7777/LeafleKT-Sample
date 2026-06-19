package com.binayshaw7777.leaflektsample

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.binayshaw7777.leaflekt.LeaflektCameraPosition
import com.binayshaw7777.leaflekt.LeaflektGeoJsonOverlay
import com.binayshaw7777.leaflekt.LeaflektLatLng
import com.binayshaw7777.leaflekt.LeaflektMapProperties
import com.binayshaw7777.leaflekt.LeaflektMapUiSettings
import com.binayshaw7777.leaflekt.LeaflektMarkerInfo
import com.binayshaw7777.leaflekt.compose.LeaflektCircle
import com.binayshaw7777.leaflekt.compose.LeaflektMap
import com.binayshaw7777.leaflekt.compose.LeaflektMapComposable
import com.binayshaw7777.leaflekt.compose.LeaflektMarker
import com.binayshaw7777.leaflekt.compose.LeaflektMarkerCluster
import com.binayshaw7777.leaflekt.compose.LeaflektPolygon
import com.binayshaw7777.leaflekt.compose.LeaflektPolyline
import com.binayshaw7777.leaflekt.compose.rememberLeaflektCameraPositionState
import com.binayshaw7777.leaflektsample.core.api.DirectionsEndpoint
import com.binayshaw7777.leaflektsample.core.api.Prediction
import com.binayshaw7777.leaflektsample.data.SampleMapData
import com.binayshaw7777.leaflektsample.presentation.CoreViewModel
import com.binayshaw7777.leaflektsample.presentation.DemoFeature
import com.binayshaw7777.leaflektsample.presentation.MapStyleSheet
import com.binayshaw7777.leaflektsample.presentation.displayLabel
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.ui.platform.LocalContext
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoreSampleScreen(
    onBack: () -> Unit = {},
    olaMapsKey: String = "",
    viewModel: CoreViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val searchPredictions by viewModel.searchPredictions.collectAsState()
    val directionsPredictions by viewModel.directionsPredictions.collectAsState()
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    LaunchedEffect(olaMapsKey) { viewModel.configure(olaMapsKey) }

    val cameraPositionState = rememberLeaflektCameraPositionState {
        position = LeaflektCameraPosition(SampleMapData.Kolkata, 11.0)
    }

    val context = LocalContext.current
    var trackIndex by remember { mutableStateOf(0) }
    var isTracking by remember { mutableStateOf(false) }
    var searchExpanded by remember { mutableStateOf(false) }
    var carIconDataUrl by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        carIconDataUrl = withContext(Dispatchers.IO) {
            val bm = BitmapFactory.decodeResource(context.resources, R.drawable.car_top_view_marker)
            val out = ByteArrayOutputStream()
            bm.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
            "data:image/png;base64,${Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)}"
        }
    }

    LaunchedEffect(state.selectedFeature) {
        if (state.selectedFeature == DemoFeature.VehicleTracking) { trackIndex = 0; isTracking = false }
        if (state.selectedFeature != DemoFeature.Search) { searchExpanded = false; viewModel.clearSearch() }
        if (state.mapReady) viewModel.loadFeatureContent(state.selectedFeature)
        if (state.selectedFeature == DemoFeature.Styles) viewModel.showStyleSheet(true)
    }

    LaunchedEffect(isTracking, state.selectedFeature, state.vehicleSpeedMs) {
        if (!isTracking || state.selectedFeature != DemoFeature.VehicleTracking) return@LaunchedEffect
        while (true) {
            delay(state.vehicleSpeedMs)
            trackIndex = (trackIndex + 1) % SampleMapData.VehicleRoutePoints.size
        }
    }

    if (state.showStyleSheet) {
        MapStyleSheet(
            selectedMapStyle = state.selectedMapStyle,
            onMapStyleSelected = { viewModel.selectMapStyle(it) },
            onDismissRequest = { viewModel.showStyleSheet(false) },
        )
    }

    if (state.showDirectionsPicker) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.dismissDirectionsPicker() },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            CoreDirectionsPickerSheet(
                title = if (state.activeDirectionsEndpoint == DirectionsEndpoint.Origin) "From" else "To",
                query = state.directionsSearchQuery,
                onQueryChange = viewModel::onDirectionsQueryChange,
                predictions = directionsPredictions,
                isLoading = state.isDirectionsSearchLoading,
                onSelect = { viewModel.selectDirectionsPrediction(it) },
                onDismiss = { viewModel.dismissDirectionsPicker() },
            )
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = drawerState.currentValue == DrawerValue.Open,
        drawerContent = {
            ModalDrawerSheet {
                Spacer(Modifier.height(24.dp))
                Text(
                    "LeafleKT Core",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )
                Text(
                    "Android · KMP Core API",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Column(Modifier.verticalScroll(rememberScrollState()).padding(top = 4.dp)) {
                    DemoFeature.entries.forEach { feature ->
                        NavigationDrawerItem(
                            selected = feature == state.selectedFeature,
                            onClick = {
                                viewModel.selectFeature(feature)
                                scope.launch { drawerState.close() }
                            },
                            icon = { Text(feature.icon, style = MaterialTheme.typography.titleMedium) },
                            label = {
                                Text(
                                    feature.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (feature == state.selectedFeature) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                    }
                }
            }
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val geoJsonOverlay = if (state.selectedFeature == DemoFeature.GeoJson) LeaflektGeoJsonOverlay.India else LeaflektGeoJsonOverlay.None
            val showLocation = state.selectedFeature == DemoFeature.CurrentLocation || state.selectedFeature == DemoFeature.Hero

            LeaflektMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = LeaflektMapProperties(mapStyle = state.selectedMapStyle, geoJsonOverlay = geoJsonOverlay),
                uiSettings = LeaflektMapUiSettings(zoomControlsEnabled = false, showCurrentLocation = showLocation),
                onReady = { viewModel.onMapReady(it) },
            ) {
                key(state.selectedFeature) {
                    when (state.selectedFeature) {
                        DemoFeature.Hero -> CoreHeroContent()
                        DemoFeature.Markers -> CoreMarkersContent()
                        DemoFeature.Clusters -> CoreClusterContent()
                        DemoFeature.Directions -> CoreDirectionsMapContent(state)
                        DemoFeature.VehicleTracking -> CoreVehicleMapContent(trackIndex, carIconDataUrl)
                        DemoFeature.Polygon -> CorePolygonContent()
                        DemoFeature.Circle -> CoreCircleContent()
                        DemoFeature.Search -> {
                            state.selectedSearchPlace?.geometry?.location?.let { loc ->
                                LeaflektMarker(position = LeaflektLatLng(loc.lat, loc.lng), title = state.selectedSearchPlace?.headline() ?: "Result", id = "search-result")
                            }
                        }
                        else -> {}
                    }
                }
            }

            // Top bar
            CoreTopBar(
                feature = state.selectedFeature,
                onMenuClick = { scope.launch { drawerState.open() } },
                onBack = onBack,
            )

            // Feature overlays
            when (state.selectedFeature) {
                DemoFeature.Hero -> CoreInfoBadge("All overlay types: markers, cluster, polyline, polygon, circle, location")
                DemoFeature.Markers -> CoreInfoBadge("Tap a colored marker to identify it")
                DemoFeature.Clusters -> CoreInfoBadge("1000 markers — zoom to cluster")
                DemoFeature.Directions -> CoreDirectionsOverlay(state, viewModel)
                DemoFeature.VehicleTracking -> CoreVehicleOverlay(
                    trackIndex = trackIndex,
                    isTracking = isTracking,
                    speedMs = state.vehicleSpeedMs,
                    onStart = { isTracking = true },
                    onPause = { isTracking = false },
                    onReset = { trackIndex = 0; isTracking = false },
                    onSpeedChange = { viewModel.setVehicleSpeed(it) },
                )
                DemoFeature.Polygon -> CoreInfoBadge("Delivery Zone — polygon area")
                DemoFeature.Circle -> CoreInfoBadge("Geofence — 400m radius")
                DemoFeature.GeoJson -> CoreInfoBadge("India state boundaries — GeoJSON overlay")
                DemoFeature.CurrentLocation -> CoreInfoBadge("Current location — GPS tracking")
                DemoFeature.Search -> CoreSearchOverlay(
                    query = state.searchQuery,
                    onQueryChange = viewModel::onSearchQueryChange,
                    expanded = searchExpanded,
                    onExpandedChange = { searchExpanded = it },
                    predictions = searchPredictions,
                    isLoading = state.isSearchLoading,
                    onSelect = { viewModel.selectSearchPrediction(it); searchExpanded = false },
                    onClear = { viewModel.clearSearch() },
                )
                DemoFeature.OfflineCache -> CoreInfoBadge("Offline tile cache — 4.2 MB stored")
                DemoFeature.Provider -> CoreInfoBadge("Style: ${state.selectedMapStyle.displayLabel()} · ${if (state.selectedMapStyle.isVectorStyle) "Vector" else "Raster"}")
                DemoFeature.Styles -> CoreInfoBadge("Select a style from the bottom sheet")
            }

            // Style FAB
            Box(
                modifier = Modifier.fillMaxSize().navigationBarsPadding().padding(end = 16.dp, bottom = 16.dp),
                contentAlignment = Alignment.BottomEnd,
            ) {
                FloatingActionButton(
                    onClick = { viewModel.showStyleSheet(true) },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(Icons.Default.Layers, contentDescription = "Map style")
                }
            }
        }
    }
}

// ── Top Bar ──

@Composable
private fun CoreTopBar(feature: DemoFeature, onMenuClick: () -> Unit, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 4.dp, end = 12.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onMenuClick) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Icon(Icons.Default.Menu, contentDescription = "Menu", modifier = Modifier.padding(10.dp))
            }
        }
        Spacer(Modifier.width(8.dp))
        Text("${feature.icon}  ${feature.label}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onBack) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.padding(10.dp))
            }
        }
    }
}

@Composable
private fun CoreInfoBadge(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 12.dp, end = 12.dp, top = 68.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
        shadowElevation = 2.dp,
    ) {
        Text(text = text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
    }
}

// ── Map content composables ──

@Composable
@LeaflektMapComposable
private fun CoreHeroContent() {
    SampleMapData.HeroMarkers.forEach { m ->
        LeaflektMarker(position = LeaflektLatLng(m.lat, m.lng), title = m.title, snippet = m.snippet, id = m.id ?: "")
    }
    LeaflektMarkerCluster(
        id = "hero-cluster",
        markers = List(20) { i ->
            LeaflektMarkerInfo(id = "hc-$i", lat = SampleMapData.Kolkata.latitude + (i % 5 - 2) * 0.008, lng = SampleMapData.Kolkata.longitude + (i / 5 - 2) * 0.008, title = "P$i")
        },
        maxClusterRadius = 60,
    )
    LeaflektPolyline(points = SampleMapData.HeroRoutePoints, color = Color(0xFF1565C0), width = 5f, id = "hero-route")
    LeaflektPolygon(points = SampleMapData.HeroPolygonPoints, fillColor = Color(0x304CAF50), strokeColor = Color(0xFF4CAF50), strokeWidth = 3f, id = "hero-poly")
    LeaflektCircle(center = SampleMapData.GeofenceCenter, radiusMeters = SampleMapData.GeofenceRadiusMeters, fillColor = Color(0x30FF5722), strokeColor = Color(0xFFFF5722), strokeWidth = 3f, id = "hero-circle")
}

@Composable
@LeaflektMapComposable
private fun CoreMarkersContent() {
    SampleMapData.CustomMarkers.forEach { m ->
        LeaflektMarker(position = LeaflektLatLng(m.lat, m.lng), title = m.title, icon = m.icon, id = m.id ?: "")
    }
}

@Composable
@LeaflektMapComposable
private fun CoreClusterContent() {
    LeaflektMarkerCluster(id = "core-cluster-1000", markers = SampleMapData.ClusterMarkers1000, maxClusterRadius = 80)
}

@Composable
@LeaflektMapComposable
private fun CoreDirectionsMapContent(state: com.binayshaw7777.leaflektsample.presentation.CoreUiState) {
    val originLat = state.directionsOrigin?.geometry?.location?.lat ?: SampleMapData.DirectionsOrigin.latitude
    val originLng = state.directionsOrigin?.geometry?.location?.lng ?: SampleMapData.DirectionsOrigin.longitude
    val destLat = state.directionsDestination?.geometry?.location?.lat ?: SampleMapData.DirectionsDestination.latitude
    val destLng = state.directionsDestination?.geometry?.location?.lng ?: SampleMapData.DirectionsDestination.longitude
    val routePoints = state.activeRoute?.points ?: SampleMapData.DirectionsRoutePoints
    key("dir-origin", originLat, originLng) {
        LeaflektMarker(position = LeaflektLatLng(originLat, originLng), title = state.directionsOrigin?.headline() ?: "Park Street", id = "dir-origin")
    }
    key("dir-dest", destLat, destLng) {
        LeaflektMarker(position = LeaflektLatLng(destLat, destLng), title = state.directionsDestination?.headline() ?: "Howrah", id = "dir-dest")
    }
    LeaflektPolyline(points = routePoints, color = Color(0xFF1565C0), width = 6f, id = "dir-route")
}

@Composable
@LeaflektMapComposable
private fun CoreVehicleMapContent(trackIndex: Int, carIconDataUrl: String?) {
    LeaflektPolyline(points = SampleMapData.VehicleRoutePoints, color = Color(0xFF1565C0), width = 5f, id = "v-route")
    val bearing = SampleMapData.routeBearingAt(trackIndex, SampleMapData.VehicleRoutePoints)
    key(trackIndex) {
        LeaflektMarker(
            position = SampleMapData.VehicleRoutePoints[trackIndex],
            title = "Vehicle",
            icon = carIconDataUrl?.let { SampleMapData.carMarkerIcon(it) } ?: SampleMapData.markerIcon("#1E88E5"),
            rotationDegrees = bearing,
            id = "v-marker",
        )
    }
}

@Composable
@LeaflektMapComposable
private fun CorePolygonContent() {
    LeaflektPolygon(points = SampleMapData.DeliveryZonePoints, fillColor = Color(0x304CAF50), strokeColor = Color(0xFF4CAF50), strokeWidth = 4f, id = "delivery-zone")
    LeaflektMarker(
        position = LeaflektLatLng(SampleMapData.DeliveryZonePoints.map { it.latitude }.average(), SampleMapData.DeliveryZonePoints.map { it.longitude }.average()),
        title = "Delivery Center", id = "delivery-center",
    )
}

@Composable
@LeaflektMapComposable
private fun CoreCircleContent() {
    LeaflektCircle(center = SampleMapData.GeofenceCenter, radiusMeters = SampleMapData.GeofenceRadiusMeters, fillColor = Color(0x301E88E5), strokeColor = Color(0xFF1E88E5), strokeWidth = 4f, id = "geofence")
    LeaflektMarker(position = SampleMapData.GeofenceCenter, title = "Geofence Center", id = "geofence-center")
}

// ── Directions overlay ──

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CoreDirectionsOverlay(
    state: com.binayshaw7777.leaflektsample.presentation.CoreUiState,
    viewModel: CoreViewModel,
) {
    val hasPlaces = state.directionsOrigin != null || state.directionsDestination != null

    Card(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 12.dp, end = 12.dp, top = 68.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Directions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!state.isDirectionsExpanded && state.activeRoute != null) {
                        val info = listOfNotNull(state.activeRoute?.distanceLabel(), state.activeRoute?.durationLabel()).joinToString(" • ")
                        Text(info, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                    }
                    IconButton(onClick = { viewModel.toggleDirectionsExpanded() }, modifier = Modifier.size(32.dp)) {
                        Icon(if (state.isDirectionsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                    }
                }
            }

            AnimatedVisibility(visible = state.isDirectionsExpanded, enter = expandVertically(), exit = shrinkVertically()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Spacer(Modifier.height(4.dp))
                    CorePlaceButton("From", state.directionsOrigin?.headline() ?: "Search origin…", state.directionsOrigin != null,
                        onTap = { viewModel.beginDirectionsSearch(DirectionsEndpoint.Origin) },
                        onClear = { viewModel.clearDirectionsPlace(DirectionsEndpoint.Origin) })
                    CorePlaceButton("To", state.directionsDestination?.headline() ?: "Search destination…", state.directionsDestination != null,
                        onTap = { viewModel.beginDirectionsSearch(DirectionsEndpoint.Destination) },
                        onClear = { viewModel.clearDirectionsPlace(DirectionsEndpoint.Destination) })
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.swapDirectionsPlaces() }, modifier = Modifier.weight(1f), enabled = hasPlaces) {
                            Icon(Icons.Default.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp)); Text("Swap")
                        }
                        Button(onClick = { viewModel.refreshRoute() }, modifier = Modifier.weight(1f),
                            enabled = state.directionsOrigin != null && state.directionsDestination != null && !state.isRouteLoading) {
                            if (state.isRouteLoading) { CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary); Spacer(Modifier.width(6.dp)) }
                            Text(if (state.isRouteLoading) "Loading…" else "Get Route")
                        }
                    }
                    state.activeRoute?.let { route ->
                        val info = listOfNotNull(route.distanceLabel(), route.durationLabel()).joinToString(" • ")
                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.small) {
                            Column(Modifier.fillMaxWidth().padding(10.dp)) {
                                if (!route.summary.isNullOrBlank()) Text(route.summary!!, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                if (info.isNotEmpty()) Text(info, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }
                    if (state.directionsOrigin == null && state.directionsDestination == null) {
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.small) {
                            Column(Modifier.fillMaxWidth().padding(10.dp)) {
                                Text("Demo: Park Street → Howrah", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
                                Text("${SampleMapData.DirectionsDistanceText} — ${SampleMapData.DirectionsDurationText}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    state.routeError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
}

@Composable
private fun CorePlaceButton(label: String, text: String, hasPlace: Boolean, onTap: () -> Unit, onClear: () -> Unit) {
    Card(onClick = onTap, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(text, style = MaterialTheme.typography.bodySmall, fontWeight = if (hasPlace) FontWeight.Medium else FontWeight.Normal,
                    color = if (hasPlace) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (hasPlace) {
                IconButton(onClick = onClear, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

// ── Vehicle overlay ──

@Composable
private fun CoreVehicleOverlay(
    trackIndex: Int,
    isTracking: Boolean,
    speedMs: Long,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onSpeedChange: (Long) -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 72.dp, bottom = 16.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f), shadowElevation = 4.dp) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Vehicle Tracking", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                val current = SampleMapData.VehicleRoutePoints[trackIndex]
                Text("(${current.latitude}, ${current.longitude})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(Triple("Slow", 400L, speedMs == 400L), Triple("Normal", 120L, speedMs == 120L), Triple("Fast", 40L, speedMs == 40L)).forEach { (label, ms, sel) ->
                        FilterChip(selected = sel, onClick = { onSpeedChange(ms) }, label = { Text(label, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FloatingActionButton(onClick = if (isTracking) onPause else onStart, modifier = Modifier.size(48.dp), containerColor = MaterialTheme.colorScheme.primary) {
                        Icon(if (isTracking) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                    }
                    FloatingActionButton(onClick = onReset, modifier = Modifier.size(48.dp), containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset")
                    }
                }
            }
        }
    }
}

// ── Search overlay ──

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CoreSearchOverlay(
    query: String,
    onQueryChange: (String) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    predictions: List<Prediction>,
    isLoading: Boolean,
    onSelect: (Prediction) -> Unit,
    onClear: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(top = 64.dp).padding(horizontal = 12.dp)) {
        SearchBar(
            modifier = Modifier.fillMaxWidth(),
            inputField = {
                SearchBarDefaults.InputField(
                    query = query, onQueryChange = onQueryChange, onSearch = { onExpandedChange(false) },
                    expanded = expanded, onExpandedChange = onExpandedChange,
                    placeholder = { Text("Search places…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (isLoading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        if (query.isNotEmpty()) IconButton(onClick = onClear) { Icon(Icons.Default.Close, contentDescription = "Clear") }
                    },
                )
            },
            expanded = expanded,
            onExpandedChange = onExpandedChange,
        ) {
            LazyColumn {
                items(predictions) { pred ->
                    ListItem(
                        headlineContent = { Text(pred.structuredFormatting?.mainText ?: pred.description, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        supportingContent = { pred.structuredFormatting?.secondaryText?.let { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
                        modifier = Modifier.clickable { onSelect(pred) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CoreDirectionsPickerSheet(
    title: String,
    query: String,
    onQueryChange: (String) -> Unit,
    predictions: List<Prediction>,
    isLoading: Boolean,
    onSelect: (Prediction) -> Unit,
    onDismiss: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
        }
        Spacer(Modifier.height(8.dp))
        SearchBar(
            modifier = Modifier.fillMaxWidth(),
            inputField = {
                SearchBarDefaults.InputField(
                    query = query, onQueryChange = onQueryChange, onSearch = {}, expanded = true, onExpandedChange = {},
                    placeholder = { Text("Search places…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (isLoading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        if (query.isNotEmpty()) IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Default.Close, contentDescription = "Clear") }
                    },
                )
            },
            expanded = true, onExpandedChange = {},
        ) {
            LazyColumn {
                items(predictions) { pred ->
                    ListItem(
                        headlineContent = { Text(pred.structuredFormatting?.mainText ?: pred.description, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        supportingContent = { pred.structuredFormatting?.secondaryText?.let { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
                        modifier = Modifier.clickable { onSelect(pred) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}
