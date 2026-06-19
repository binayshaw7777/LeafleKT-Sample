package com.binayshaw7777.leaflektsample.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.binayshaw7777.leaflekt.LeaflektMapStyle
import com.binayshaw7777.leaflektsample.core.api.DirectionsEndpoint
import com.binayshaw7777.leaflektsample.core.api.OlaMapsService
import com.binayshaw7777.leaflektsample.core.api.Prediction
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class MapViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(MapUiState())
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    private var service: OlaMapsService? = null

    val searchPredictions: StateFlow<List<Prediction>> = _uiState
        .map { it.searchQuery }
        .debounce(450)
        .distinctUntilChanged()
        .flatMapLatest { query ->
            flow {
                if (query.length <= 2) { emit(emptyList()) }
                else {
                    _uiState.update { it.copy(isSearchLoading = true) }
                    emit(service?.autocomplete(query) ?: emptyList())
                    _uiState.update { it.copy(isSearchLoading = false) }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val directionsPredictions: StateFlow<List<Prediction>> = _uiState
        .map { it.directionsSearchQuery }
        .debounce(450)
        .distinctUntilChanged()
        .flatMapLatest { query ->
            flow {
                if (query.length <= 2) { emit(emptyList()) }
                else {
                    _uiState.update { it.copy(isDirectionsSearchLoading = true) }
                    emit(service?.autocomplete(query) ?: emptyList())
                    _uiState.update { it.copy(isDirectionsSearchLoading = false) }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun configure(apiKey: String) {
        if (service == null && apiKey.isNotBlank()) {
            service = OlaMapsService(apiKey)
        }
    }

    fun selectFeature(feature: DemoFeature) {
        _uiState.update { it.copy(selectedFeature = feature, showStyleSheet = false) }
    }

    fun selectMapStyle(style: LeaflektMapStyle) {
        _uiState.update { it.copy(selectedMapStyle = style) }
    }

    fun showStyleSheet(show: Boolean) {
        _uiState.update { it.copy(showStyleSheet = show) }
    }

    // ── Search ──

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query, selectedSearchPlace = null) }
    }

    fun selectSearchPrediction(prediction: Prediction) {
        _uiState.update { it.copy(searchQuery = prediction.description, isSearchLoading = true) }
        viewModelScope.launch {
            val place = service?.getPlaceDetails(prediction.placeId)
            _uiState.update { it.copy(selectedSearchPlace = place, isSearchLoading = false) }
        }
    }

    fun clearSearch() {
        _uiState.update { it.copy(searchQuery = "", selectedSearchPlace = null) }
    }

    // ── Directions ──

    fun beginDirectionsSearch(endpoint: DirectionsEndpoint) {
        _uiState.update { it.copy(activeDirectionsEndpoint = endpoint, directionsSearchQuery = "", showDirectionsPicker = true) }
    }

    fun onDirectionsQueryChange(query: String) {
        _uiState.update { it.copy(directionsSearchQuery = query) }
    }

    fun selectDirectionsPrediction(prediction: Prediction) {
        viewModelScope.launch {
            _uiState.update { it.copy(isDirectionsSearchLoading = true, directionsSearchQuery = prediction.description) }
            val place = service?.getPlaceDetails(prediction.placeId)
            _uiState.update { state ->
                when (state.activeDirectionsEndpoint) {
                    DirectionsEndpoint.Origin -> state.copy(directionsOrigin = place)
                    DirectionsEndpoint.Destination -> state.copy(directionsDestination = place)
                }.copy(isDirectionsSearchLoading = false, directionsSearchQuery = "", showDirectionsPicker = false)
            }
            refreshRoute()
        }
    }

    fun clearDirectionsPlace(endpoint: DirectionsEndpoint) {
        _uiState.update {
            it.copy(
                directionsOrigin = if (endpoint == DirectionsEndpoint.Origin) null else it.directionsOrigin,
                directionsDestination = if (endpoint == DirectionsEndpoint.Destination) null else it.directionsDestination,
                activeRoute = null, routeError = null,
            )
        }
    }

    fun dismissDirectionsPicker() {
        _uiState.update { it.copy(showDirectionsPicker = false, directionsSearchQuery = "") }
    }

    fun swapDirectionsPlaces() {
        val s = _uiState.value
        _uiState.update { it.copy(directionsOrigin = s.directionsDestination, directionsDestination = s.directionsOrigin) }
        refreshRoute()
    }

    fun toggleDirectionsExpanded() {
        _uiState.update { it.copy(isDirectionsExpanded = !it.isDirectionsExpanded) }
    }

    fun refreshRoute() {
        val state = _uiState.value
        val origin = state.directionsOrigin?.geometry?.location
        val dest = state.directionsDestination?.geometry?.location
        if (origin == null || dest == null) {
            _uiState.update { it.copy(activeRoute = null, routeError = null) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isRouteLoading = true, routeError = null) }
            val route = service?.getDirections(origin, dest)
            _uiState.update {
                it.copy(
                    activeRoute = route,
                    routeError = if (route == null) "Could not load route." else null,
                    isRouteLoading = false,
                )
            }
        }
    }

    // ── Vehicle speed ──

    fun setVehicleSpeed(ms: Long) {
        _uiState.update { it.copy(vehicleSpeedMs = ms) }
    }
}
