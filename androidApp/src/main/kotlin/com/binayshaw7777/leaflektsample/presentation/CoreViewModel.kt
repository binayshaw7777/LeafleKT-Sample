package com.binayshaw7777.leaflektsample.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.binayshaw7777.leaflekt.LeaflektController
import com.binayshaw7777.leaflekt.LeaflektMapStyle
import com.binayshaw7777.leaflektsample.core.CoreMapSession
import com.binayshaw7777.leaflektsample.core.PlatformMapController
import com.binayshaw7777.leaflektsample.core.api.DirectionsEndpoint
import com.binayshaw7777.leaflektsample.core.api.DirectionsRoute
import com.binayshaw7777.leaflektsample.core.api.OlaMapsService
import com.binayshaw7777.leaflektsample.core.api.PlaceDetails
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

data class CoreUiState(
    val selectedFeature: DemoFeature = DemoFeature.Hero,
    val selectedMapStyle: LeaflektMapStyle = LeaflektMapStyle.CartoDark,
    val showStyleSheet: Boolean = false,
    val mapReady: Boolean = false,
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
    // Vehicle
    val vehicleSpeedMs: Long = 120L,
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class CoreViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(CoreUiState())
    val uiState: StateFlow<CoreUiState> = _uiState.asStateFlow()

    private var service: OlaMapsService? = null

    val platformController = PlatformMapController()
    val session = CoreMapSession(platformController)

    val searchPredictions: StateFlow<List<Prediction>> = _uiState
        .map { it.searchQuery }
        .debounce(450)
        .distinctUntilChanged()
        .flatMapLatest { query ->
            flow {
                if (query.length <= 2) emit(emptyList())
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
                if (query.length <= 2) emit(emptyList())
                else {
                    _uiState.update { it.copy(isDirectionsSearchLoading = true) }
                    emit(service?.autocomplete(query) ?: emptyList())
                    _uiState.update { it.copy(isDirectionsSearchLoading = false) }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun configure(apiKey: String) {
        if (service == null && apiKey.isNotBlank()) service = OlaMapsService(apiKey)
    }

    fun onMapReady(controller: LeaflektController) {
        platformController.bind(controller)
        _uiState.update { it.copy(mapReady = true) }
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

    fun loadFeatureContent(feature: DemoFeature) {
        when (feature) {
            DemoFeature.CurrentLocation -> session.centerOnLocation()
            else -> {}
        }
    }

    // ── Search ──
    fun onSearchQueryChange(query: String) { _uiState.update { it.copy(searchQuery = query, selectedSearchPlace = null) } }

    fun selectSearchPrediction(prediction: Prediction) {
        _uiState.update { it.copy(searchQuery = prediction.description, isSearchLoading = true) }
        viewModelScope.launch {
            val place = service?.getPlaceDetails(prediction.placeId)
            _uiState.update { it.copy(selectedSearchPlace = place, isSearchLoading = false) }
            place?.geometry?.location?.let { loc ->
                platformController.moveCamera(loc.lat, loc.lng, 15.0)
            }
        }
    }

    fun clearSearch() { _uiState.update { it.copy(searchQuery = "", selectedSearchPlace = null) } }

    // ── Directions ──
    fun beginDirectionsSearch(endpoint: DirectionsEndpoint) {
        _uiState.update { it.copy(activeDirectionsEndpoint = endpoint, directionsSearchQuery = "", showDirectionsPicker = true) }
    }

    fun onDirectionsQueryChange(query: String) { _uiState.update { it.copy(directionsSearchQuery = query) } }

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

    fun dismissDirectionsPicker() { _uiState.update { it.copy(showDirectionsPicker = false, directionsSearchQuery = "") } }

    fun swapDirectionsPlaces() {
        val s = _uiState.value
        _uiState.update { it.copy(directionsOrigin = s.directionsDestination, directionsDestination = s.directionsOrigin) }
        refreshRoute()
    }

    fun toggleDirectionsExpanded() { _uiState.update { it.copy(isDirectionsExpanded = !it.isDirectionsExpanded) } }

    fun refreshRoute() {
        val state = _uiState.value
        val origin = state.directionsOrigin?.geometry?.location
        val dest = state.directionsDestination?.geometry?.location
        if (origin == null || dest == null) { _uiState.update { it.copy(activeRoute = null, routeError = null) }; return }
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
            route?.let {
                val midLat = (origin.lat + dest.lat) / 2
                val midLng = (origin.lng + dest.lng) / 2
                platformController.moveCamera(midLat, midLng, 10.0)
            }
        }
    }

    // ── Vehicle ──
    fun setVehicleSpeed(ms: Long) { _uiState.update { it.copy(vehicleSpeedMs = ms) } }
}
