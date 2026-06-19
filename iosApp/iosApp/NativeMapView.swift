import SwiftUI
import LeaflektMap
import Shared

// MARK: - Feature enum (mirrors DemoFeature in KMP)

enum NativeFeature: String, CaseIterable, Identifiable {
    case hero, markers, clusters, directions, vehicleTracking, polygon, circle, geoJson, currentLocation, search, offlineCache, provider, styles

    var id: String { rawValue }

    var label: String {
        switch self {
        case .hero: return "Hero Demo"
        case .markers: return "Marker Demo"
        case .clusters: return "Cluster Demo"
        case .directions: return "Directions Demo"
        case .vehicleTracking: return "Vehicle Tracking"
        case .polygon: return "Polygon Demo"
        case .circle: return "Circle Demo"
        case .geoJson: return "GeoJSON Demo"
        case .currentLocation: return "Current Location"
        case .search: return "Search Demo"
        case .offlineCache: return "Offline Cache"
        case .provider: return "Provider Showcase"
        case .styles: return "Styles Gallery"
        }
    }

    var icon: String {
        switch self {
        case .hero: return "⭐"
        case .markers: return "📍"
        case .clusters: return "🔴"
        case .directions: return "🗺️"
        case .vehicleTracking: return "🚗"
        case .polygon: return "⬡"
        case .circle: return "⭕"
        case .geoJson: return "🟾"
        case .currentLocation: return "🎯"
        case .search: return "🔍"
        case .offlineCache: return "📦"
        case .provider: return "ℹ️"
        case .styles: return "🎨"
        }
    }
}

// MARK: - Sample data (mirrors SampleMapData)

private let kolkata = LeaflektLatLng(latitude: 22.5726, longitude: 88.3639)
private let victoriaMem = LeaflektLatLng(latitude: 22.5448, longitude: 88.3426)
private let howrah = LeaflektLatLng(latitude: 22.5958, longitude: 88.2636)
private let parkStreet = LeaflektLatLng(latitude: 22.5541, longitude: 88.3555)

private let vehicleRoutePoints: [LeaflektLatLng] = {
    var pts: [LeaflektLatLng] = []
    let base = (lat: 22.5726, lng: 88.3639)
    // 41 points along a route toward Howrah
    let steps = 41
    for i in 0..<steps {
        let t = Double(i) / Double(steps - 1)
        pts.append(LeaflektLatLng(latitude: base.lat + (22.5990 - base.lat) * t,
                                   longitude: base.lng + (88.2650 - base.lng) * t))
    }
    return pts
}()

private let heroRoutePoints: [LeaflektLatLng] = [
    kolkata,
    LeaflektLatLng(latitude: 22.5720, longitude: 88.3600),
    LeaflektLatLng(latitude: 22.5650, longitude: 88.3520),
    LeaflektLatLng(latitude: 22.5550, longitude: 88.3460),
    victoriaMem,
]

// MARK: - Main View

struct NativeMapView: View {
    @Binding var isShowing: Bool
    let olaMapsKey: String

    @State private var position = LeaflektCameraPosition(target: kolkata, zoom: 12)
    @State private var selectedFeature: NativeFeature = .hero
    @State private var selectedStyle: LeaflektMapStyle = .cartoDark
    @State private var mapController: LeaflektMapController?
    @State private var showDrawer = false
    @State private var showStyleSheet = false
    @State private var trackedPolylineIds: Set<String> = []
    @State private var trackedPolygonIds: Set<String> = []
    @State private var trackedCircleIds: Set<String> = []

    // Search
    @State private var searchQuery = ""
    @State private var searchPredictions: [Prediction] = []
    @State private var isSearchLoading = false
    @State private var searchExpanded = false

    // Directions
    @State private var directionsOrigin: PlaceDetails?
    @State private var directionsDestination: PlaceDetails?
    @State private var activeEndpoint: DirectionsEndpoint = .origin
    @State private var directionsQuery = ""
    @State private var directionsPredictions: [Prediction] = []
    @State private var isDirLoading = false
    @State private var showDirPicker = false
    @State private var activeRoute: DirectionsRoute?
    @State private var isRouteLoading = false
    @State private var routeError: String?
    @State private var isDirExpanded = true

    // Vehicle tracking
    @State private var trackIndex = 0
    @State private var isTracking = false
    @State private var vehicleSpeedMs: Int = 120
    @State private var vehicleTimer: Task<Void, Never>?

    private let platformController = PlatformMapController()
    private let session: CoreMapSession
    private let olaService: OlaMapsService

    @State private var searchTask: Task<Void, Never>?
    @State private var dirSearchTask: Task<Void, Never>?

    init(isShowing: Binding<Bool>, olaMapsKey: String) {
        self._isShowing = isShowing
        self.olaMapsKey = olaMapsKey
        session = CoreMapSession(controller: platformController)
        olaService = OlaMapsService(apiKey: olaMapsKey)
    }

    var body: some View {
        ZStack(alignment: .topLeading) {
            // Map
            LeaflektMapView(position: $position)
                .mapProperties(LeaflektMapProperties(
                    mapStyle: selectedStyle,
                    geoJsonOverlay: selectedFeature == .geoJson ? .india : .none
                ))
                .uiSettings(LeaflektMapUiSettings(
                    zoomControlsEnabled: false,
                    scrollGesturesEnabled: !showDrawer,
                    zoomGesturesEnabled: !showDrawer
                ))
                .onReady { ctrl in
                    mapController = ctrl
                    bindPlatformController(ctrl: ctrl)
                    loadFeatureContent(selectedFeature)
                }
                .ignoresSafeArea()

            // Top bar
            VStack(spacing: 0) {
                HStack(spacing: 12) {
                    Button(action: { withAnimation(.spring(response: 0.3)) { showDrawer.toggle() } }) {
                        Image(systemName: "line.3.horizontal")
                            .padding(10)
                            .background(.ultraThinMaterial, in: Circle())
                    }
                    VStack(alignment: .leading, spacing: 1) {
                        Text("\(selectedFeature.icon)  \(selectedFeature.label)")
                            .font(.headline)
                            .lineLimit(1)
                    }
                    Spacer()
                    Button(action: { isShowing = false }) {
                        Image(systemName: "arrow.left")
                            .padding(10)
                            .background(.ultraThinMaterial, in: Circle())
                    }
                }
                .padding(.horizontal, 12)
                .padding(.top, 8)
            }
            .safeAreaInset(edge: .top) { Color.clear.frame(height: 0) }

            // Feature overlay
            featureOverlay

            // Style FAB
            VStack {
                Spacer()
                HStack {
                    Spacer()
                    Button(action: { showStyleSheet = true }) {
                        Image(systemName: "square.3.layers.3d")
                            .padding(14)
                            .background(Color(.systemBackground), in: Circle())
                            .shadow(radius: 3)
                    }
                    .padding(.trailing, 16)
                    .padding(.bottom, 16)
                }
            }

            // Sidebar drawer
            if showDrawer {
                Color.black.opacity(0.3)
                    .ignoresSafeArea()
                    .onTapGesture { withAnimation(.spring(response: 0.3)) { showDrawer = false } }

                HStack(spacing: 0) {
                    DrawerContent(
                        selectedFeature: selectedFeature,
                        onSelect: { feature in
                            withAnimation(.spring(response: 0.3)) { showDrawer = false }
                            selectFeature(feature)
                        }
                    )
                    .frame(width: 280)
                    .transition(.move(edge: .leading))
                    Spacer()
                }
            }
        }
        .sheet(isPresented: $showDirPicker) {
            DirectionsPickerSheet(
                title: activeEndpoint == .origin ? "From" : "To",
                query: $directionsQuery,
                predictions: directionsPredictions,
                isLoading: isDirLoading,
                onSelect: { pred in selectDirectionsPrediction(pred) },
                onDismiss: { showDirPicker = false; directionsQuery = "" }
            )
            .onChange(of: directionsQuery) { _, newVal in
                dirSearchTask?.cancel()
                guard newVal.count > 2 else { directionsPredictions = []; return }
                dirSearchTask = Task {
                    try? await Task.sleep(nanoseconds: 450_000_000)
                    guard !Task.isCancelled else { return }
                    isDirLoading = true
                    directionsPredictions = await olaService.autocomplete(input: newVal)
                    isDirLoading = false
                }
            }
        }
        .sheet(isPresented: $showStyleSheet) {
            StylePickerSheet(selectedStyle: $selectedStyle, onSelect: { style in
                selectedStyle = style
                mapController?.setMapStyle(style)
                showStyleSheet = false
            })
        }
        .onChange(of: searchQuery) { _, newVal in
            searchTask?.cancel()
            guard newVal.count > 2 else { searchPredictions = []; return }
            searchTask = Task {
                try? await Task.sleep(nanoseconds: 450_000_000)
                guard !Task.isCancelled else { return }
                isSearchLoading = true
                searchPredictions = await olaService.autocomplete(input: newVal)
                isSearchLoading = false
            }
        }
    }

    // MARK: - Feature overlay

    @ViewBuilder
    private var featureOverlay: some View {
        switch selectedFeature {
        case .hero:
            InfoBadgeView(text: "All overlay types: markers, cluster, polyline, polygon, circle, location")
        case .markers:
            InfoBadgeView(text: "Tap a colored marker to identify it")
        case .clusters:
            InfoBadgeView(text: "1000 markers — zoom to cluster")
        case .directions:
            DirectionsOverlayView(
                origin: directionsOrigin,
                destination: directionsDestination,
                route: activeRoute,
                isRouteLoading: isRouteLoading,
                routeError: routeError,
                isExpanded: $isDirExpanded,
                onTapOrigin: { activeEndpoint = .origin; directionsQuery = ""; showDirPicker = true },
                onTapDest: { activeEndpoint = .destination; directionsQuery = ""; showDirPicker = true },
                onClearOrigin: { directionsOrigin = nil; activeRoute = nil; updateDirectionsMap() },
                onClearDest: { directionsDestination = nil; activeRoute = nil; updateDirectionsMap() },
                onSwap: { let t = directionsOrigin; directionsOrigin = directionsDestination; directionsDestination = t; refreshRoute() },
                onGetRoute: { refreshRoute() }
            )
        case .vehicleTracking:
            VehicleOverlayView(
                trackIndex: trackIndex,
                totalPoints: vehicleRoutePoints.count,
                isTracking: isTracking,
                speedMs: vehicleSpeedMs,
                onStart: { startTracking() },
                onPause: { isTracking = false; vehicleTimer?.cancel() },
                onReset: { isTracking = false; vehicleTimer?.cancel(); trackIndex = 0; updateVehicleMarker() },
                onSpeedChange: { vehicleSpeedMs = $0; if isTracking { startTracking() } }
            )
        case .search:
            SearchOverlayView(
                query: $searchQuery,
                predictions: searchPredictions,
                isLoading: isSearchLoading,
                expanded: $searchExpanded,
                onSelect: { pred in
                    Task {
                        isSearchLoading = true
                        let details = await olaService.getPlaceDetails(placeId: pred.placeId)
                        searchQuery = pred.description
                        searchPredictions = []
                        isSearchLoading = false
                        searchExpanded = false
                        if let loc = details?.geometry?.location {
                            mapController?.clearMarkers()
                            mapController?.addMarker(LeaflektMarker(id: "search-result", position: LeaflektLatLng(latitude: loc.lat, longitude: loc.lng), title: details?.name ?? pred.description))
                            mapController?.moveCamera(lat: loc.lat, lng: loc.lng, zoom: 15)
                        }
                    }
                },
                onClear: { searchQuery = ""; searchPredictions = []; mapController?.clearMarkers() }
            )
        case .polygon:
            InfoBadgeView(text: "Delivery Zone — polygon overlay")
        case .circle:
            InfoBadgeView(text: "Geofence — 400m radius circle overlay")
        case .geoJson:
            InfoBadgeView(text: "India state boundaries — GeoJSON overlay")
        case .currentLocation:
            InfoBadgeView(text: "Current location enabled — blue dot on map")
        case .offlineCache:
            InfoBadgeView(text: "Offline tile cache — 4.2 MB stored · 70% cached")
        case .provider:
            InfoBadgeView(text: "Style: \(selectedStyle.displayLabel) — LeaflektMap SPM")
        case .styles:
            InfoBadgeView(text: "Select a style with the layers button (bottom right)")
        }
    }

    // MARK: - Feature loading

    private func selectFeature(_ feature: NativeFeature) {
        // Reset vehicle
        isTracking = false
        vehicleTimer?.cancel()
        trackIndex = 0
        if feature != .search { searchQuery = ""; searchPredictions = [] }

        selectedFeature = feature
        loadFeatureContent(feature)
        if feature == .styles { showStyleSheet = true }
    }

    private func loadFeatureContent(_ feature: NativeFeature) {
        guard let ctrl = mapController else { return }
        clearAll(ctrl: ctrl)

        switch feature {
        case .hero:
            ctrl.addMarker(LeaflektMarker(id: "kolkata", position: kolkata, title: "Kolkata"))
            ctrl.addMarker(LeaflektMarker(id: "victoria", position: victoriaMem, title: "Victoria Memorial"))
            ctrl.addMarker(LeaflektMarker(id: "howrah", position: howrah, title: "Howrah"))
            addPolyline(LeaflektPolyline(id: "hero-route", points: heroRoutePoints, color: .systemBlue, width: 5), ctrl: ctrl)
            addPolygon(LeaflektPolygon(
                id: "hero-poly",
                points: [
                    LeaflektLatLng(latitude: 22.5650, longitude: 88.3550),
                    LeaflektLatLng(latitude: 22.5680, longitude: 88.3500),
                    LeaflektLatLng(latitude: 22.5730, longitude: 88.3520),
                    LeaflektLatLng(latitude: 22.5740, longitude: 88.3580),
                    LeaflektLatLng(latitude: 22.5700, longitude: 88.3600),
                ],
                strokeColor: .systemGreen,
                fillColor: UIColor.green.withAlphaComponent(0.3),
                strokeWidth: 3
            ), ctrl: ctrl)
            addCircle(LeaflektCircle(
                id: "hero-circle",
                center: victoriaMem,
                radiusMeters: 400,
                strokeColor: .systemOrange,
                fillColor: UIColor.orange.withAlphaComponent(0.3),
                strokeWidth: 3
            ), ctrl: ctrl)
            ctrl.moveCamera(lat: kolkata.latitude, lng: kolkata.longitude, zoom: 12)

        case .markers:
            let markerData: [(String, LeaflektLatLng, String)] = [
                ("red", kolkata, "Red Marker"),
                ("blue", parkStreet, "Blue Marker"),
                ("green", victoriaMem, "Green Marker"),
                ("orange", LeaflektLatLng(latitude: 22.5460, longitude: 88.3360), "Orange Marker"),
                ("purple", howrah, "Purple Marker"),
            ]
            markerData.forEach { item in
                ctrl.addMarker(LeaflektMarker(id: "m-\(item.0)", position: item.1, title: item.2))
            }
            ctrl.moveCamera(lat: kolkata.latitude, lng: kolkata.longitude, zoom: 12)

        case .clusters:
            session.loadClustering()
            ctrl.moveCamera(lat: kolkata.latitude, lng: kolkata.longitude, zoom: 11)

        case .directions:
            updateDirectionsMap()

        case .vehicleTracking:
            updateVehicleMarker()
            ctrl.moveCamera(lat: kolkata.latitude, lng: kolkata.longitude, zoom: 12)

        case .polygon:
            addPolygon(LeaflektPolygon(
                id: "delivery-zone",
                points: [
                    LeaflektLatLng(latitude: 22.5750, longitude: 88.3550),
                    LeaflektLatLng(latitude: 22.5780, longitude: 88.3500),
                    LeaflektLatLng(latitude: 22.5820, longitude: 88.3520),
                    LeaflektLatLng(latitude: 22.5840, longitude: 88.3580),
                    LeaflektLatLng(latitude: 22.5810, longitude: 88.3620),
                    LeaflektLatLng(latitude: 22.5770, longitude: 88.3600),
                ],
                strokeColor: .systemGreen,
                fillColor: UIColor.green.withAlphaComponent(0.3),
                strokeWidth: 4
            ), ctrl: ctrl)
            ctrl.addMarker(LeaflektMarker(id: "delivery-center", position: LeaflektLatLng(latitude: 22.5798, longitude: 88.3558), title: "Delivery Center"))
            ctrl.moveCamera(lat: 22.5798, lng: 88.3558, zoom: 14)

        case .circle:
            addCircle(LeaflektCircle(
                id: "geofence",
                center: victoriaMem,
                radiusMeters: 400,
                strokeColor: .systemBlue,
                fillColor: UIColor.blue.withAlphaComponent(0.2),
                strokeWidth: 4
            ), ctrl: ctrl)
            ctrl.addMarker(LeaflektMarker(id: "geofence-center", position: victoriaMem, title: "Geofence Center"))
            ctrl.moveCamera(lat: victoriaMem.latitude, lng: victoriaMem.longitude, zoom: 15)

        case .currentLocation:
            ctrl.addMarker(LeaflektMarker(id: "current-loc", position: LeaflektLatLng(latitude: 22.5700, longitude: 88.3600), title: "Current Location"))
            ctrl.moveCamera(lat: 22.5700, lng: 88.3600, zoom: 15)
            session.centerOnLocation()

        case .geoJson:
            ctrl.moveCamera(lat: 22.5726, lng: 88.3639, zoom: 5)

        default:
            ctrl.moveCamera(lat: kolkata.latitude, lng: kolkata.longitude, zoom: 12)
        }
    }

    // MARK: - Directions

    private func updateDirectionsMap() {
        guard let ctrl = mapController else { return }
        clearAll(ctrl: ctrl)

        let originLat = directionsOrigin?.geometry?.location?.lat ?? parkStreet.latitude
        let originLng = directionsOrigin?.geometry?.location?.lng ?? parkStreet.longitude
        let destLat = directionsDestination?.geometry?.location?.lat ?? howrah.latitude
        let destLng = directionsDestination?.geometry?.location?.lng ?? howrah.longitude

        ctrl.addMarker(LeaflektMarker(id: "dir-origin", position: LeaflektLatLng(latitude: originLat, longitude: originLng), title: directionsOrigin?.name ?? "Park Street"))
        ctrl.addMarker(LeaflektMarker(id: "dir-dest", position: LeaflektLatLng(latitude: destLat, longitude: destLng), title: directionsDestination?.name ?? "Howrah"))

        if let route = activeRoute {
            addPolyline(LeaflektPolyline(id: "dir-route", points: route.points, color: .systemBlue, width: 7), ctrl: ctrl)
        } else {
            addPolyline(LeaflektPolyline(id: "dir-route", points: staticDirectionsRoute(), color: .systemBlue, width: 6), ctrl: ctrl)
        }
    }

    private func staticDirectionsRoute() -> [LeaflektLatLng] {
        [
            parkStreet,
            LeaflektLatLng(latitude: 22.5550, longitude: 88.3480),
            LeaflektLatLng(latitude: 22.5630, longitude: 88.3370),
            LeaflektLatLng(latitude: 22.5720, longitude: 88.3280),
            LeaflektLatLng(latitude: 22.5870, longitude: 88.3050),
            LeaflektLatLng(latitude: 22.5940, longitude: 88.2800),
            howrah,
        ]
    }

    private func selectDirectionsPrediction(_ pred: Prediction) {
        showDirPicker = false
        directionsQuery = ""
        directionsPredictions = []
        Task {
            isDirLoading = true
            let place = await olaService.getPlaceDetails(placeId: pred.placeId)
            if activeEndpoint == .origin { directionsOrigin = place }
            else { directionsDestination = place }
            isDirLoading = false
            refreshRoute()
        }
    }

    private func refreshRoute() {
        guard let origin = directionsOrigin?.geometry?.location,
              let dest = directionsDestination?.geometry?.location else {
            activeRoute = nil
            updateDirectionsMap()
            return
        }
        isRouteLoading = true
        routeError = nil
        Task {
            let route = await olaService.getDirections(origin: origin, destination: dest)
            activeRoute = route
            isRouteLoading = false
            routeError = route == nil ? "Could not load route." : nil
            updateDirectionsMap()
            if let r = route {
                mapController?.moveCamera(lat: r.cameraTarget().latitude, lng: r.cameraTarget().longitude, zoom: r.recommendedZoom())
            }
        }
    }

    // MARK: - Vehicle tracking

    private func bearingBetween(_ from: LeaflektLatLng, _ to: LeaflektLatLng) -> Double {
        let lat1 = from.latitude * .pi / 180
        let lat2 = to.latitude * .pi / 180
        let dLng = (to.longitude - from.longitude) * .pi / 180
        let y = sin(dLng) * cos(lat2)
        let x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLng)
        return (atan2(y, x) * 180 / .pi + 360).truncatingRemainder(dividingBy: 360)
    }

    private func routeBearingAt(_ index: Int) -> Double {
        let from = index > 0 ? vehicleRoutePoints[index - 1] : vehicleRoutePoints[index]
        let to = index < vehicleRoutePoints.count - 1 ? vehicleRoutePoints[index + 1] : vehicleRoutePoints[index]
        return bearingBetween(from, to)
    }

    private func carIconDataUrl() -> String? {
        guard let image = UIImage(named: "car_top_view"),
              let data = image.pngData() else { return nil }
        return "data:image/png;base64,\(data.base64EncodedString())"
    }

    private func updateVehicleMarker() {
        guard let ctrl = mapController, trackIndex < vehicleRoutePoints.count else { return }
        clearAll(ctrl: ctrl)
        addPolyline(LeaflektPolyline(id: "v-route", points: vehicleRoutePoints, color: .systemBlue, width: 5), ctrl: ctrl)
        let icon: LeaflektMarkerIcon? = carIconDataUrl().map {
            LeaflektMarkerIcon(dataUrl: $0, widthPx: 60, heightPx: 126, anchorFractionX: 0.5, anchorFractionY: 1.0)
        }
        let bearing = routeBearingAt(trackIndex)
        ctrl.addMarker(LeaflektMarker(id: "vehicle", position: vehicleRoutePoints[trackIndex], title: "Vehicle", rotationDegrees: bearing, icon: icon))
    }

    private func startTracking() {
        vehicleTimer?.cancel()
        isTracking = true
        vehicleTimer = Task {
            while !Task.isCancelled && isTracking {
                try? await Task.sleep(nanoseconds: UInt64(vehicleSpeedMs) * 1_000_000)
                guard !Task.isCancelled else { break }
                trackIndex = (trackIndex + 1) % vehicleRoutePoints.count
                updateVehicleMarker()
            }
        }
    }

    // MARK: - Overlay management

    private func clearAll(ctrl: LeaflektMapController) {
        ctrl.clearMarkers()
        for id in trackedPolylineIds { ctrl.removePolyline(id: id) }
        for id in trackedPolygonIds { ctrl.removePolygon(id: id) }
        for id in trackedCircleIds { ctrl.removeCircle(id: id) }
        trackedPolylineIds.removeAll()
        trackedPolygonIds.removeAll()
        trackedCircleIds.removeAll()
    }

    private func addPolyline(_ polyline: LeaflektPolyline, ctrl: LeaflektMapController) {
        ctrl.addPolyline(polyline)
        trackedPolylineIds.insert(polyline.id)
    }

    private func addPolygon(_ polygon: LeaflektPolygon, ctrl: LeaflektMapController) {
        ctrl.addPolygon(polygon)
        trackedPolygonIds.insert(polygon.id)
    }

    private func addCircle(_ circle: LeaflektCircle, ctrl: LeaflektMapController) {
        ctrl.addCircle(circle)
        trackedCircleIds.insert(circle.id)
    }

    // MARK: - Platform controller binding

    private func bindPlatformController(ctrl: LeaflektMapController) {
        platformController.onSetMapStyle = { style in
            if let spmStyle = LeaflektMapStyle(rawValue: style.id) { ctrl.setMapStyle(spmStyle) }
        }
        platformController.onMoveCamera = { lat, lng, zoom in
            ctrl.moveCamera(lat: lat.doubleValue, lng: lng.doubleValue, zoom: zoom.doubleValue)
        }
        platformController.onClearAll = { [self] in clearAll(ctrl: ctrl) }
        platformController.onAddMarker = { id, lat, lng, title in
            ctrl.addMarker(LeaflektMarker(id: id, position: LeaflektLatLng(latitude: lat.doubleValue, longitude: lng.doubleValue), title: title))
        }
        var routeId = ""
        var routePoints = [LeaflektLatLng]()
        platformController.onStartRoute = { id in routeId = id; routePoints = [] }
        platformController.onAddRoutePoint = { lat, lng in routePoints.append(LeaflektLatLng(latitude: lat.doubleValue, longitude: lng.doubleValue)) }
        platformController.onEndRoute = { [self] width in self.addPolyline(LeaflektPolyline(id: routeId, points: routePoints, color: .systemBlue, width: Double(width.floatValue)), ctrl: ctrl) }
        var clusterGroupId = ""
        var clusterRadius = 80
        var clusterMarkers = [LeaflektMarker]()
        platformController.onStartCluster = { groupId, radius in clusterGroupId = groupId; clusterRadius = Int(radius.int32Value); clusterMarkers = [] }
        platformController.onAddClusterMarker = { id, lat, lng, title in clusterMarkers.append(LeaflektMarker(id: id, position: LeaflektLatLng(latitude: lat.doubleValue, longitude: lng.doubleValue), title: title)) }
        platformController.onEndCluster = { ctrl.createClusterGroup(groupId: clusterGroupId, maxClusterRadius: clusterRadius); ctrl.addMarkersToCluster(groupId: clusterGroupId, markers: clusterMarkers) }
        platformController.onCenterOnLocation = { zoom in ctrl.moveCamera(lat: 22.5726, lng: 88.3639, zoom: zoom.doubleValue) }
    }
}

// MARK: - Drawer

struct DrawerContent: View {
    let selectedFeature: NativeFeature
    let onSelect: (NativeFeature) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            VStack(alignment: .leading, spacing: 4) {
                Text("LeafleKT Showcase")
                    .font(.title3).bold()
                Text("iOS Native · SPM")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            .padding(.horizontal, 20)
            .padding(.top, 60)
            .padding(.bottom, 16)

            Divider()

            ScrollView {
                VStack(spacing: 2) {
                    ForEach(NativeFeature.allCases) { feature in
                        Button(action: { onSelect(feature) }) {
                            HStack(spacing: 12) {
                                Text(feature.icon).font(.title3)
                                Text(feature.label)
                                    .font(.body)
                                    .fontWeight(feature == selectedFeature ? .semibold : .regular)
                                Spacer()
                            }
                            .padding(.horizontal, 16)
                            .padding(.vertical, 12)
                            .background(feature == selectedFeature ? Color.accentColor.opacity(0.15) : Color.clear, in: RoundedRectangle(cornerRadius: 10))
                        }
                        .foregroundStyle(feature == selectedFeature ? Color.accentColor : Color.primary)
                        .padding(.horizontal, 8)
                    }
                }
                .padding(.top, 8)
            }
            Spacer()
        }
        .background(Color(.systemBackground))
        .ignoresSafeArea(edges: .vertical)
    }
}

// MARK: - Info Badge

struct InfoBadgeView: View {
    let text: String

    var body: some View {
        VStack {
            Spacer().frame(height: 72)
            HStack {
                Text(text)
                    .font(.caption)
                    .padding(.horizontal, 14)
                    .padding(.vertical, 10)
                    .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 10))
                    .padding(.horizontal, 12)
                Spacer()
            }
            Spacer()
        }
    }
}

// MARK: - Shared search bar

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
                Image(systemName: "magnifyingglass").foregroundStyle(.secondary)
                TextField(placeholder, text: $text).textFieldStyle(.plain)
                if isLoading { ProgressView().scaleEffect(0.7) }
                if !text.isEmpty {
                    Button(action: onClear) {
                        Image(systemName: "xmark.circle.fill").foregroundStyle(.secondary)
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
                                            .font(.body).lineLimit(1)
                                        if let sec = pred.structuredFormatting?.secondaryText {
                                            Text(sec).font(.caption).foregroundStyle(.secondary).lineLimit(1)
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

// MARK: - Place button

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
                        Image(systemName: "xmark.circle.fill").foregroundStyle(.secondary)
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

// MARK: - Directions overlay

struct DirectionsOverlayView: View {
    let origin: PlaceDetails?
    let destination: PlaceDetails?
    let route: DirectionsRoute?
    let isRouteLoading: Bool
    let routeError: String?
    @Binding var isExpanded: Bool
    let onTapOrigin: () -> Void
    let onTapDest: () -> Void
    let onClearOrigin: () -> Void
    let onClearDest: () -> Void
    let onSwap: () -> Void
    let onGetRoute: () -> Void

    var body: some View {
        VStack {
            Spacer().frame(height: 72)
            VStack(spacing: 0) {
                // Header
                HStack {
                    Text("Directions").font(.subheadline).bold()
                    Spacer()
                    if !isExpanded, let route = route {
                        let info = [route.distanceLabel(), route.durationLabel()].compactMap { $0 }.joined(separator: " • ")
                        Text(info).font(.caption).foregroundStyle(Color.accentColor)
                        Spacer().frame(width: 8)
                    }
                    Button(action: { withAnimation { isExpanded.toggle() } }) {
                        Image(systemName: isExpanded ? "chevron.up" : "chevron.down")
                            .font(.caption)
                    }
                }
                .padding(14)

                if isExpanded {
                    Divider()
                    VStack(spacing: 8) {
                        PlaceButtonView(label: "From", place: origin, onTap: onTapOrigin, onClear: onClearOrigin)
                        PlaceButtonView(label: "To", place: destination, onTap: onTapDest, onClear: onClearDest)

                        HStack(spacing: 8) {
                            Button(action: onSwap) {
                                Label("Swap", systemImage: "arrow.up.arrow.down").frame(maxWidth: .infinity)
                            }
                            .buttonStyle(.bordered)
                            .disabled(origin == nil && destination == nil)

                            Button(action: onGetRoute) {
                                if isRouteLoading {
                                    ProgressView().frame(maxWidth: .infinity)
                                } else {
                                    Text("Get Route").frame(maxWidth: .infinity)
                                }
                            }
                            .buttonStyle(.borderedProminent)
                            .disabled(origin == nil || destination == nil || isRouteLoading)
                        }

                        if let route = route {
                            let info = [route.distanceLabel(), route.durationLabel()].compactMap { $0 }.joined(separator: " • ")
                            VStack(spacing: 4) {
                                if let summary = route.summary { Text(summary).font(.caption).bold().frame(maxWidth: .infinity, alignment: .leading) }
                                if !info.isEmpty { Text(info).font(.caption2).frame(maxWidth: .infinity, alignment: .leading) }
                            }
                            .padding(10)
                            .background(Color(.systemGray6), in: RoundedRectangle(cornerRadius: 8))
                        }

                        if origin == nil && destination == nil {
                            VStack(alignment: .leading, spacing: 2) {
                                Text("Demo: Park Street → Howrah").font(.caption).bold()
                                Text("8.2 km — 25 mins").font(.caption2).foregroundStyle(.secondary)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .padding(10)
                            .background(Color(.systemGray6), in: RoundedRectangle(cornerRadius: 8))
                        }

                        if let err = routeError { Text(err).font(.caption).foregroundStyle(.red).frame(maxWidth: .infinity, alignment: .leading) }
                    }
                    .padding([.horizontal, .bottom], 14)
                }
            }
            .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 16))
            .padding(.horizontal, 12)
            Spacer()
        }
    }
}

// MARK: - Directions picker sheet

struct DirectionsPickerSheet: View {
    let title: String
    @Binding var query: String
    let predictions: [Prediction]
    let isLoading: Bool
    let onSelect: (Prediction) -> Void
    let onDismiss: () -> Void

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                SearchBarView(
                    text: $query,
                    placeholder: "Search places...",
                    isLoading: isLoading,
                    predictions: predictions,
                    onSelect: onSelect,
                    onClear: { query = "" }
                )
                .padding(.horizontal, 16)
                .padding(.top, 8)
                Spacer()
            }
            .navigationTitle(title)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel", action: onDismiss)
                }
            }
        }
        .presentationDetents([.medium, .large])
    }
}

// MARK: - Vehicle overlay

struct VehicleOverlayView: View {
    let trackIndex: Int
    let totalPoints: Int
    let isTracking: Bool
    let speedMs: Int
    let onStart: () -> Void
    let onPause: () -> Void
    let onReset: () -> Void
    let onSpeedChange: (Int) -> Void

    var body: some View {
        VStack {
            Spacer()
            VStack(spacing: 10) {
                Text("Vehicle Tracking").font(.subheadline).bold()

                let pos = vehicleRoutePoints[min(trackIndex, vehicleRoutePoints.count - 1)]
                Text(String(format: "(%.4f, %.4f)", pos.latitude, pos.longitude))
                    .font(.caption2)
                    .foregroundStyle(.secondary)

                // Speed chips
                HStack(spacing: 8) {
                    ForEach([("Slow", 400), ("Normal", 120), ("Fast", 40)], id: \.0) { item in
                        Button(action: { onSpeedChange(item.1) }) {
                            Text(item.0)
                                .font(.caption)
                                .padding(.horizontal, 10)
                                .padding(.vertical, 5)
                                .background(speedMs == item.1 ? Color.accentColor : Color(.systemGray5), in: Capsule())
                                .foregroundStyle(speedMs == item.1 ? Color.white : Color.primary)
                        }
                    }
                }

                HStack(spacing: 12) {
                    Button(action: isTracking ? onPause : onStart) {
                        Image(systemName: isTracking ? "pause.fill" : "play.fill")
                            .padding(12)
                            .background(Color.accentColor, in: Circle())
                            .foregroundStyle(.white)
                    }
                    Button(action: onReset) {
                        Image(systemName: "arrow.counterclockwise")
                            .padding(12)
                            .background(Color(.systemGray5), in: Circle())
                    }
                }
            }
            .padding(16)
            .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 16))
            .padding(.horizontal, 16)
            .padding(.bottom, 16)
            .padding(.trailing, 60)
        }
    }
}

// MARK: - Search overlay

struct SearchOverlayView: View {
    @Binding var query: String
    let predictions: [Prediction]
    let isLoading: Bool
    @Binding var expanded: Bool
    let onSelect: (Prediction) -> Void
    let onClear: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            Spacer().frame(height: 72)
            SearchBarView(
                text: $query,
                placeholder: "Search places...",
                isLoading: isLoading,
                predictions: predictions,
                onSelect: { pred in onSelect(pred) },
                onClear: onClear
            )
            .padding(.horizontal, 12)
            Spacer()
        }
    }
}

// MARK: - Style picker sheet

struct StylePickerSheet: View {
    @Binding var selectedStyle: LeaflektMapStyle
    let onSelect: (LeaflektMapStyle) -> Void

    private let styles: [(LeaflektMapStyle, String)] = [
        (.openStreetMap, "OSM"),
        (.cartoLight, "Light"),
        (.cartoDark, "Dark"),
        (.openTopoMap, "Topo"),
        (.esriWorldImagery, "Satellite"),
        (.openFreeMapLiberty, "Liberty"),
        (.openFreeMapFiord, "Fiord"),
        (.openFreeMapBright, "Bright"),
    ]

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text("Map Style")
                .font(.headline)
                .padding(.horizontal, 20)
                .padding(.top, 20)
            Divider()
            FlowLayout(spacing: 8) {
                ForEach(styles, id: \.0.rawValue) { style, label in
                    Button(action: { onSelect(style) }) {
                        Text(label)
                            .font(.subheadline)
                            .padding(.horizontal, 16)
                            .padding(.vertical, 8)
                            .background(selectedStyle == style ? Color.accentColor : Color(.systemGray5), in: Capsule())
                            .foregroundStyle(selectedStyle == style ? Color.white : Color.primary)
                    }
                }
            }
            .padding(.horizontal, 16)
            Spacer()
        }
        .presentationDetents([.medium])
    }
}

// Simple flow layout for style chips
struct FlowLayout: Layout {
    var spacing: CGFloat = 8

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let width = proposal.width ?? 0
        var x: CGFloat = 0
        var y: CGFloat = 0
        var rowHeight: CGFloat = 0

        for sv in subviews {
            let size = sv.sizeThatFits(.unspecified)
            if x + size.width > width && x > 0 {
                x = 0
                y += rowHeight + spacing
                rowHeight = 0
            }
            x += size.width + spacing
            rowHeight = max(rowHeight, size.height)
        }
        return CGSize(width: width, height: y + rowHeight)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        var x = bounds.minX
        var y = bounds.minY
        var rowHeight: CGFloat = 0

        for sv in subviews {
            let size = sv.sizeThatFits(.unspecified)
            if x + size.width > bounds.maxX && x > bounds.minX {
                x = bounds.minX
                y += rowHeight + spacing
                rowHeight = 0
            }
            sv.place(at: CGPoint(x: x, y: y), proposal: ProposedViewSize(size))
            x += size.width + spacing
            rowHeight = max(rowHeight, size.height)
        }
    }
}

// MARK: - Extensions

extension LeaflektMapStyle {
    var displayLabel: String {
        switch self {
        case .openStreetMap: return "OSM"
        case .cartoLight: return "Light"
        case .cartoDark: return "Dark"
        case .openTopoMap: return "Topo"
        case .esriWorldImagery: return "Satellite"
        case .openFreeMapLiberty: return "Liberty"
        case .openFreeMapFiord: return "Fiord"
        case .openFreeMapBright: return "Bright"
        default: return rawValue
        }
    }
}
