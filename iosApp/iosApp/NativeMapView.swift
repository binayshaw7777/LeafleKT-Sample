import SwiftUI
import LeaflektMap
import Shared

struct NativeMapView: View {
    @Binding var isShowing: Bool
    let olaMapsKey: String

    @State private var position = LeaflektCameraPosition(
        target: LeaflektLatLng(latitude: 22.5726, longitude: 88.3639), zoom: 11
    )
    @State private var selectedTab: NativeTab = .explore
    @State private var selectedStyle: LeaflektMapStyle = .cartoDark
    @State private var mapController: LeaflektMapController?

    // Explore search
    @State private var exploreQuery = ""
    @State private var explorePredictions: [Prediction] = []
    @State private var selectedExplorePlace: PlaceDetails?
    @State private var isExploreLoading = false

    // Directions
    @State private var activeEndpoint: DirectionsEndpoint = .origin
    @State private var directionsQuery = ""
    @State private var directionsPredictions: [Prediction] = []
    @State private var originPlace: PlaceDetails?
    @State private var destPlace: PlaceDetails?
    @State private var activeRoute: DirectionsRoute?
    @State private var isRouteLoading = false
    @State private var isDirectionsLoading = false
    @State private var showPicker = false

    private let platformController = PlatformMapController()
    private let session: CoreMapSession
    private let olaService: OlaMapsService

    init(isShowing: Binding<Bool>, olaMapsKey: String) {
        self._isShowing = isShowing
        self.olaMapsKey = olaMapsKey
        session = CoreMapSession(controller: platformController)
        olaService = OlaMapsService(apiKey: olaMapsKey)
    }

    // Debounce timer for search
    @State private var searchTask: Task<Void, Never>?

    var body: some View {
        ZStack(alignment: .top) {
            LeaflektMapView(position: $position)
                .mapProperties(LeaflektMapProperties(
                    mapStyle: selectedStyle, geoJsonOverlay: .none
                ))
                .uiSettings(LeaflektMapUiSettings(
                    zoomControlsEnabled: false, scrollGesturesEnabled: true, zoomGesturesEnabled: true
                ))
                .onReady { ctrl in
                    mapController = ctrl
                    bindPlatformController(ctrl: ctrl)
                    if selectedTab == .explore { session.loadExplore() }
                }
                .ignoresSafeArea()

            // Top bar + search or directions card
            VStack(spacing: 8) {
                HStack(spacing: 12) {
                    Button(action: { isShowing = false }) {
                        Image(systemName: "arrow.left")
                            .padding(10)
                            .background(.ultraThinMaterial, in: Circle())
                    }
                    VStack(alignment: .leading, spacing: 2) {
                        Text("KMP Core Sample")
                            .font(.headline)
                        Text("iOS: LeaflektMap SPM \u{00B7} Android: leaflekt-core Maven")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    Spacer()
                }
                .padding(.horizontal, 12)
                .padding(.top, 8)

                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        ForEach(NativeStyleOption.allCases, id: \.self) { option in
                            Button(action: {
                                selectedStyle = option.style
                                mapController?.setMapStyle(option.style)
                            }) {
                                Text(option.label)
                                    .font(.caption)
                                    .padding(.horizontal, 12)
                                    .padding(.vertical, 6)
                                    .background(
                                        selectedStyle == option.style ? Color.accentColor : Color(.systemGray5),
                                        in: Capsule()
                                    )
                                    .foregroundStyle(selectedStyle == option.style ? .white : Color.primary)
                            }
                        }
                    }
                    .padding(.horizontal, 12)
                }
            }
            .safeAreaInset(edge: .top) { Color.clear.frame(height: 0) }

            // Map overlays
            if selectedTab == .explore {
                exploreOverlay
            } else if selectedTab == .directions {
                directionsOverlay
            }

            // My location FAB
            VStack {
                Spacer()
                HStack {
                    Spacer()
                    Button(action: { session.centerOnLocation() }) {
                        Image(systemName: "location.fill")
                            .padding(16)
                            .background(Color(.systemBackground), in: Circle())
                            .shadow(radius: 4)
                    }
                    .padding(16)
                }
            }
        }
        .safeAreaInset(edge: .bottom) {
            HStack {
                ForEach(NativeTab.allCases, id: \.self) { tab in
                    Spacer()
                    Button(action: { switchTab(tab) }) {
                        VStack(spacing: 4) {
                            Text(tab.icon).font(.title2)
                            Text(tab.label).font(.caption2)
                        }
                        .foregroundStyle(selectedTab == tab ? Color.accentColor : Color.secondary)
                    }
                    Spacer()
                }
            }
            .padding(.vertical, 8)
            .background(.ultraThinMaterial)
        }
        .sheet(isPresented: $showPicker) {
            placePickerSheet
        }
        .onChange(of: exploreQuery) { _, newValue in
            searchTask?.cancel()
            guard newValue.count > 2 else { explorePredictions = []; return }
            searchTask = Task {
                try? await Task.sleep(nanoseconds: 450_000_000)
                guard !Task.isCancelled else { return }
                isExploreLoading = true
                let results = await olaService.autocomplete(input: newValue)
                explorePredictions = results
                isExploreLoading = false
            }
        }
    }

    // MARK: - Explore Overlay

    @ViewBuilder
    private var exploreOverlay: some View {
        VStack(spacing: 0) {
            SearchBarView(
                text: $exploreQuery,
                placeholder: "Search places...",
                isLoading: isExploreLoading,
                predictions: explorePredictions,
                onSelect: { pred in
                    Task {
                        isExploreLoading = true
                        let details = await olaService.getPlaceDetails(placeId: pred.placeId)
                        selectedExplorePlace = details
                        exploreQuery = pred.description
                        explorePredictions = []
                        isExploreLoading = false
                        if let loc = details?.geometry?.location {
                            mapController?.moveCamera(
                                lat: loc.lat, lng: loc.lng, zoom: 15
                            )
                        }
                    }
                },
                onClear: {
                    exploreQuery = ""
                    selectedExplorePlace = nil
                    explorePredictions = []
                }
            )
            .padding(.horizontal, 12)
            .padding(.top, 120)

            Spacer()
        }
    }

    // MARK: - Directions Overlay

    @ViewBuilder
    private var directionsOverlay: some View {
        VStack(spacing: 0) {
            DirectionsCardView(
                origin: originPlace,
                destination: destPlace,
                route: activeRoute,
                isRouteLoading: isRouteLoading,
                onTapOrigin: {
                    activeEndpoint = .origin
                    directionsQuery = ""
                    showPicker = true
                },
                onTapDest: {
                    activeEndpoint = .destination
                    directionsQuery = ""
                    showPicker = true
                },
                onClearOrigin: {
                    originPlace = nil
                    activeRoute = nil
                },
                onClearDest: {
                    destPlace = nil
                    activeRoute = nil
                },
                onSwap: {
                    swapPlaces()
                },
                onGetRoute: {
                    refreshRoute()
                }
            )
            .padding(.horizontal, 12)
            .padding(.top, 120)

            Spacer()
        }
    }

    // MARK: - Place Picker Sheet

    @ViewBuilder
    private var placePickerSheet: some View {
        NavigationStack {
            VStack(spacing: 0) {
                HStack {
                    Text(activeEndpoint == .origin ? "From" : "To")
                        .font(.title2).bold()
                    Spacer()
                    Button("Cancel") { showPicker = false }
                }
                .padding()

                SearchBarView(
                    text: $directionsQuery,
                    placeholder: "Search places...",
                    isLoading: isDirectionsLoading,
                    predictions: directionsPredictions,
                    onSelect: { pred in
                        Task {
                            isDirectionsLoading = true
                            let details = await olaService.getPlaceDetails(placeId: pred.placeId)
                            if activeEndpoint == .origin { originPlace = details }
                            else { destPlace = details }
                            directionsPredictions = []
                            isDirectionsLoading = false
                            showPicker = false
                            refreshRoute()
                        }
                    },
                    onClear: { directionsQuery = ""; directionsPredictions = [] }
                )
                .padding(.horizontal)
            }
            .presentationDetents([.medium, .large])
            .onChange(of: directionsQuery) { _, newValue in
                searchTask?.cancel()
                guard newValue.count > 2 else { directionsPredictions = []; return }
                searchTask = Task {
                    try? await Task.sleep(nanoseconds: 450_000_000)
                    guard !Task.isCancelled else { return }
                    isDirectionsLoading = true
                    let results = await olaService.autocomplete(input: newValue)
                    directionsPredictions = results
                    isDirectionsLoading = false
                }
            }
        }
    }

    // MARK: - Helpers

    private func swapPlaces() {
        let temp = originPlace
        originPlace = destPlace
        destPlace = temp
        refreshRoute()
    }

    private func refreshRoute() {
        guard let origin = originPlace?.geometry?.location,
              let dest = destPlace?.geometry?.location else {
            activeRoute = nil; return
        }
        isRouteLoading = true
        Task {
            let route = await olaService.getDirections(origin: origin, destination: dest)
            activeRoute = route
            isRouteLoading = false
            if let route = route {
                mapController?.clearMarkers()
                let originMarker = LeaflektMarker(
                    id: "origin", position: LeaflektLatLng(latitude: origin.lat, longitude: origin.lng), title: "Origin"
                )
                let destMarker = LeaflektMarker(
                    id: "dest", position: LeaflektLatLng(latitude: dest.lat, longitude: dest.lng), title: "Destination"
                )
                mapController?.addMarker(originMarker)
                mapController?.addMarker(destMarker)
                mapController?.addPolyline(LeaflektPolyline(
                    id: "route", points: route.points, color: .systemBlue, width: 7
                ))
                mapController?.moveCamera(
                    lat: route.cameraTarget().latitude,
                    lng: route.cameraTarget().longitude,
                    zoom: route.recommendedZoom()
                )
            }
        }
    }

    private func bindPlatformController(ctrl: LeaflektMapController) {
        platformController.onSetMapStyle = { style in
            if let spmStyle = LeaflektMapStyle(rawValue: style.id) { ctrl.setMapStyle(spmStyle) }
        }
        platformController.onMoveCamera = { lat, lng, zoom in
            ctrl.moveCamera(lat: lat.doubleValue, lng: lng.doubleValue, zoom: zoom.doubleValue)
        }
        var activePolylineIds = [String]()
        var activeClusterGroupIds = [String]()

        platformController.onClearAll = {
            ctrl.clearMarkers()
            activePolylineIds.forEach { ctrl.removePolyline(id: $0) }
            activePolylineIds = []
            activeClusterGroupIds.forEach { ctrl.removeClusterGroup(groupId: $0) }
            activeClusterGroupIds = []
        }
        platformController.onAddMarker = { id, lat, lng, title in
            ctrl.addMarker(LeaflektMarker(
                id: id, position: LeaflektLatLng(latitude: lat.doubleValue, longitude: lng.doubleValue), title: title
            ))
        }
        var routeId = ""
        var routePoints = [LeaflektLatLng]()
        platformController.onStartRoute = { id in routeId = id; routePoints = [] }
        platformController.onAddRoutePoint = { lat, lng in
            routePoints.append(LeaflektLatLng(latitude: lat.doubleValue, longitude: lng.doubleValue))
        }
        platformController.onEndRoute = { width in
            ctrl.addPolyline(LeaflektPolyline(
                id: routeId, points: routePoints, color: .systemBlue, width: Double(width.floatValue)
            ))
            activePolylineIds.append(routeId)
        }
        var clusterGroupId = ""
        var clusterRadius: Int = 80
        var clusterMarkers = [LeaflektMarker]()
        platformController.onStartCluster = { groupId, radius in
            clusterGroupId = groupId; clusterRadius = Int(radius.int32Value); clusterMarkers = []
        }
        platformController.onAddClusterMarker = { id, lat, lng, title in
            clusterMarkers.append(LeaflektMarker(
                id: id, position: LeaflektLatLng(latitude: lat.doubleValue, longitude: lng.doubleValue), title: title
            ))
        }
        platformController.onEndCluster = {
            ctrl.createClusterGroup(groupId: clusterGroupId, maxClusterRadius: clusterRadius)
            ctrl.addMarkersToCluster(groupId: clusterGroupId, markers: clusterMarkers)
            activeClusterGroupIds.append(clusterGroupId)
        }
        platformController.onCenterOnLocation = { zoom in
            ctrl.moveCamera(lat: 22.5726, lng: 88.3639, zoom: zoom.doubleValue)
        }
    }

    private func switchTab(_ tab: NativeTab) {
        selectedTab = tab
        switch tab {
        case .explore: session.loadExplore()
        case .directions: session.loadDirections()
        case .clustering: session.loadClustering()
        }
    }
}

// MARK: - Supporting Views

struct SearchBarView: View {
    @Binding var text: String
    let placeholder: String
    let isLoading: Bool
    let predictions: [Prediction]
    let onSelect: (Prediction) -> Void
    let onClear: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            HStack {
                Image(systemName: "magnifyingglass")
                    .foregroundStyle(.secondary)
                TextField(placeholder, text: $text)
                    .textFieldStyle(.plain)
                if isLoading {
                    ProgressView()
                        .scaleEffect(0.7)
                }
                if !text.isEmpty {
                    Button(action: onClear) {
                        Image(systemName: "xmark.circle.fill")
                            .foregroundStyle(.secondary)
                    }
                }
            }
            .padding(12)
            .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 12))

            if !predictions.isEmpty {
                ScrollView {
                    LazyVStack(spacing: 0) {
                        ForEach(predictions) { pred in
                            Button(action: { onSelect(pred) }) {
                                HStack {
                                    Image(systemName: "mappin.circle")
                                    VStack(alignment: .leading, spacing: 2) {
                                        Text(pred.structuredFormatting?.mainText ?? pred.description)
                                            .font(.body)
                                            .lineLimit(1)
                                        if let sec = pred.structuredFormatting?.secondaryText {
                                            Text(sec)
                                                .font(.caption)
                                                .foregroundStyle(.secondary)
                                                .lineLimit(1)
                                        }
                                    }
                                    Spacer()
                                }
                                .padding(.horizontal, 12)
                                .padding(.vertical, 8)
                            }
                            .foregroundStyle(.primary)
                            Divider()
                        }
                    }
                }
                .frame(maxHeight: 200)
                .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 12))
            }
        }
    }
}

struct DirectionsCardView: View {
    let origin: PlaceDetails?
    let destination: PlaceDetails?
    let route: DirectionsRoute?
    let isRouteLoading: Bool
    let onTapOrigin: () -> Void
    let onTapDest: () -> Void
    let onClearOrigin: () -> Void
    let onClearDest: () -> Void
    let onSwap: () -> Void
    let onGetRoute: () -> Void

    var body: some View {
        VStack(spacing: 10) {
            Text("Directions").font(.headline).frame(maxWidth: .infinity, alignment: .leading)

            PlaceButtonView(label: "From", place: origin, onTap: onTapOrigin, onClear: onClearOrigin)
            PlaceButtonView(label: "To", place: destination, onTap: onTapDest, onClear: onClearDest)

            HStack(spacing: 8) {
                Button(action: onSwap) {
                    HStack {
                        Image(systemName: "arrow.up.arrow.down")
                        Text("Swap")
                    }
                    .frame(maxWidth: .infinity)
                }
                .buttonStyle(.bordered)
                .disabled(origin == nil && destination == nil)

                Button(action: onGetRoute) {
                    Text(isRouteLoading ? "Loading..." : "Get Route")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .disabled(origin == nil || destination == nil)
            }

            if let route = route {
                let info = [route.distanceLabel(), route.durationLabel()]
                    .compactMap { $0 }
                    .joined(separator: " | ")
                VStack(spacing: 4) {
                    Text(route.summary ?? "Route ready")
                        .font(.caption).bold()
                    if !info.isEmpty {
                        Text(info).font(.caption2)
                    }
                }
                .padding(10)
                .frame(maxWidth: .infinity)
                .background(Color(.systemGray6), in: RoundedRectangle(cornerRadius: 8))
            }
        }
        .padding(16)
        .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 16))
    }
}

struct PlaceButtonView: View {
    let label: String
    let place: PlaceDetails?
    let onTap: () -> Void
    let onClear: () -> Void

    var body: some View {
        Button(action: onTap) {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text(label).font(.caption).foregroundStyle(Color.accentColor)
                    Text(place?.headline() ?? "Search \(label)")
                        .font(.body).lineLimit(1)
                }
                Spacer()
                if place != nil {
                    Button(action: onClear) {
                        Image(systemName: "xmark.circle.fill")
                            .foregroundStyle(.secondary)
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(12)
            .background(Color(.systemGray6), in: RoundedRectangle(cornerRadius: 8))
        }
        .buttonStyle(.plain)
        .foregroundStyle(.primary)
    }
}

enum DirectionsEndpoint {
    case origin, destination
}

private enum NativeTab: CaseIterable {
    case explore, directions, clustering
    var label: String {
        switch self { case .explore: "Explore"; case .directions: "Directions"; case .clustering: "Clusters" }
    }
    var icon: String {
        switch self { case .explore: "\u{1F5FA}\u{FE0F}"; case .directions: "\u{1F6E3}\u{FE0F}"; case .clustering: "\u{1F4CD}" }
    }
}

private enum NativeStyleOption: CaseIterable {
    case osm, light, dark, topo, satellite, liberty, fiord, bright
    var label: String {
        switch self {
        case .osm: "OSM"; case .light: "Light"; case .dark: "Dark"; case .topo: "Topo"
        case .satellite: "Satellite"; case .liberty: "Liberty"; case .fiord: "Fiord"; case .bright: "Bright"
        }
    }
    var style: LeaflektMapStyle {
        switch self {
        case .osm: .openStreetMap; case .light: .cartoLight; case .dark: .cartoDark; case .topo: .openTopoMap
        case .satellite: .esriWorldImagery; case .liberty: .openFreeMapLiberty
        case .fiord: .openFreeMapFiord; case .bright: .openFreeMapBright
        }
    }
}
