package com.binayshaw7777.leaflektsample.presentation

import com.binayshaw7777.leaflekt.LeaflektMapStyle
import com.binayshaw7777.leaflektsample.core.api.DirectionsEndpoint
import com.binayshaw7777.leaflektsample.core.api.DirectionsRoute
import com.binayshaw7777.leaflektsample.core.api.PlaceDetails

data class MapUiState(
    val selectedFeature: DemoFeature = DemoFeature.Hero,
    val selectedMapStyle: LeaflektMapStyle = LeaflektMapStyle.CartoDark,
    val showStyleSheet: Boolean = false,
    // Search
    val searchQuery: String = "",
    val isSearchLoading: Boolean = false,
    val selectedSearchPlace: PlaceDetails? = null,
    // Directions
    val directionsOrigin: PlaceDetails? = null,
    val directionsDestination: PlaceDetails? = null,
    val activeDirectionsEndpoint: DirectionsEndpoint = DirectionsEndpoint.Origin,
    val directionsSearchQuery: String = "",
    val isDirectionsSearchLoading: Boolean = false,
    val activeRoute: DirectionsRoute? = null,
    val isRouteLoading: Boolean = false,
    val routeError: String? = null,
    val isDirectionsExpanded: Boolean = true,
    val showDirectionsPicker: Boolean = false,
    // Vehicle tracking
    val vehicleSpeedMs: Long = 120L,
)
