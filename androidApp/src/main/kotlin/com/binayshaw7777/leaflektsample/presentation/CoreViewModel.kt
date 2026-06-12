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

enum class CoreTab(val label: String, val shortLabel: String) {
    Explore("Explore", "E"),
    Directions("Directions", "D"),
    Clustering("Clusters", "C"),
}

data class CoreUiState(
    val selectedTab: CoreTab = CoreTab.Explore,
    val selectedMapStyle: LeaflektMapStyle = LeaflektMapStyle.OpenStreetMap,
    val mapReady: Boolean = false,
    val exploreSearchQuery: String = "",
    val isExploreSearchLoading: Boolean = false,
    val selectedExplorePlace: PlaceDetails? = null,
    val activeDirectionsEndpoint: DirectionsEndpoint = DirectionsEndpoint.Origin,
    val directionsSearchQuery: String = "",
    val isDirectionsSearchLoading: Boolean = false,
    val selectedOriginPlace: PlaceDetails? = null,
    val selectedDestinationPlace: PlaceDetails? = null,
    val activeRoute: DirectionsRoute? = null,
    val isRouteLoading: Boolean = false,
    val routeErrorMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class CoreViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(CoreUiState())
    val uiState: StateFlow<CoreUiState> = _uiState.asStateFlow()

    private var service: OlaMapsService? = null

    val platformController = PlatformMapController()
    val session = CoreMapSession(platformController)

    val explorePredictions: StateFlow<List<Prediction>> = _uiState
        .map { it.exploreSearchQuery }
        .debounce(450)
        .distinctUntilChanged()
        .flatMapLatest { query ->
            flow {
                if (query.length <= 2) emit(emptyList())
                else {
                    _uiState.update { it.copy(isExploreSearchLoading = true) }
                    emit(service?.autocomplete(query) ?: emptyList())
                    _uiState.update { it.copy(isExploreSearchLoading = false) }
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
        if (service == null && apiKey.isNotBlank()) {
            service = OlaMapsService(apiKey)
        }
    }

    fun selectTab(tab: CoreTab) { _uiState.update { it.copy(selectedTab = tab) } }
    fun selectMapStyle(style: LeaflektMapStyle) { _uiState.update { it.copy(selectedMapStyle = style) } }

    fun onMapReady(controller: LeaflektController) {
        platformController.bind(controller)
        _uiState.update { it.copy(mapReady = true) }
    }

    fun loadTabContent(tab: CoreTab) {
        when (tab) {
            CoreTab.Explore -> session.loadExplore()
            CoreTab.Directions -> session.loadDirections()
            CoreTab.Clustering -> session.loadClustering()
        }
    }

    fun centerOnLocation() = session.centerOnLocation()

    fun onExploreSearchQueryChange(query: String) { _uiState.update { it.copy(exploreSearchQuery = query) } }

    fun selectExplorePrediction(prediction: Prediction) {
        _uiState.update { it.copy(exploreSearchQuery = prediction.description) }
        viewModelScope.launch {
            _uiState.update { it.copy(isExploreSearchLoading = true) }
            val details = service?.getPlaceDetails(prediction.placeId)
            _uiState.update { it.copy(isExploreSearchLoading = false, selectedExplorePlace = details) }
        }
    }

    fun clearExploreSearch() { _uiState.update { it.copy(exploreSearchQuery = "", selectedExplorePlace = null) } }

    fun beginDirectionsSearch(endpoint: DirectionsEndpoint) {
        _uiState.update { it.copy(activeDirectionsEndpoint = endpoint, directionsSearchQuery = "") }
    }

    fun onDirectionsSearchQueryChange(query: String) { _uiState.update { it.copy(directionsSearchQuery = query) } }

    fun selectDirectionsPrediction(prediction: Prediction) {
        viewModelScope.launch {
            _uiState.update { it.copy(isDirectionsSearchLoading = true, directionsSearchQuery = prediction.description) }
            val place = service?.getPlaceDetails(prediction.placeId)
            assignDirectionsPlace(place)
            _uiState.update { it.copy(directionsSearchQuery = "", isDirectionsSearchLoading = false) }
            refreshRouteIfPossible()
        }
    }

    fun clearDirectionsSearch() { _uiState.update { it.copy(directionsSearchQuery = "") } }

    fun clearDirectionsPlace(endpoint: DirectionsEndpoint) {
        _uiState.update {
            it.copy(
                selectedOriginPlace = if (endpoint == DirectionsEndpoint.Origin) null else it.selectedOriginPlace,
                selectedDestinationPlace = if (endpoint == DirectionsEndpoint.Destination) null else it.selectedDestinationPlace,
                activeRoute = null, routeErrorMessage = null,
            )
        }
    }

    fun swapDirectionsPlaces() {
        val prevOrigin = _uiState.value.selectedOriginPlace
        val prevDest = _uiState.value.selectedDestinationPlace
        _uiState.update { it.copy(selectedOriginPlace = prevDest, selectedDestinationPlace = prevOrigin) }
        refreshRouteIfPossible()
    }

    fun refreshRouteIfPossible() {
        val state = _uiState.value
        val origin = state.selectedOriginPlace?.geometry?.location
        val dest = state.selectedDestinationPlace?.geometry?.location
        if (origin == null || dest == null) {
            _uiState.update { it.copy(activeRoute = null, routeErrorMessage = null, isRouteLoading = false) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isRouteLoading = true, routeErrorMessage = null) }
            val route = service?.getDirections(origin, dest)
            _uiState.update {
                it.copy(
                    activeRoute = route,
                    routeErrorMessage = if (route == null) "Unable to load directions for the selected places." else null,
                    isRouteLoading = false,
                )
            }
        }
    }

    private fun assignDirectionsPlace(place: PlaceDetails?) {
        _uiState.update {
            when (it.activeDirectionsEndpoint) {
                DirectionsEndpoint.Origin -> it.copy(selectedOriginPlace = place)
                DirectionsEndpoint.Destination -> it.copy(selectedDestinationPlace = place)
            }
        }
    }
}
