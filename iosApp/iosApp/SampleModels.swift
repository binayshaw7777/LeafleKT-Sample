import Foundation
import LeaflektMap

// MARK: - OLA Maps API Models

struct AutocompleteResponse: Codable {
    let predictions: [Prediction]
    let status: String?
    let errorMessage: String?
}

struct Prediction: Codable, Identifiable {
    var id: String { placeId }
    let description: String
    let placeId: String
    let structuredFormatting: StructuredFormatting?
    let types: [String]?

    enum CodingKeys: String, CodingKey {
        case description
        case placeId = "place_id"
        case structuredFormatting = "structured_formatting"
        case types
    }
}

struct StructuredFormatting: Codable {
    let mainText: String
    let secondaryText: String?

    enum CodingKeys: String, CodingKey {
        case mainText = "main_text"
        case secondaryText = "secondary_text"
    }
}

struct PlaceDetailsResponse: Codable {
    let result: PlaceDetails?
    let status: String?
}

struct PlaceDetails: Codable {
    let geometry: Geometry?
    let name: String?
    let formattedAddress: String?

    enum CodingKeys: String, CodingKey {
        case geometry, name
        case formattedAddress = "formatted_address"
    }

    func headline() -> String {
        (name?.isEmpty == false ? name : formattedAddress?.isEmpty == false ? formattedAddress : "Selected place") ?? "Selected place"
    }
}

struct Geometry: Codable {
    let location: Location?
}

struct Location: Codable {
    let lat: Double
    let lng: Double
}

// MARK: - Directions Route

struct DirectionsRoute {
    let points: [LeaflektLatLng]
    let distanceMeters: Double?
    let durationSeconds: Double?
    let summary: String?

    func cameraTarget() -> LeaflektLatLng {
        guard let first = points.first, let last = points.last else {
            return LeaflektLatLng(latitude: 22.5726, longitude: 88.3639)
        }
        return LeaflektLatLng(
            latitude: (first.latitude + last.latitude) / 2,
            longitude: (first.longitude + last.longitude) / 2
        )
    }

    func recommendedZoom() -> Double {
        guard let first = points.first, let last = points.last else { return 12 }
        let latSpan = abs(first.latitude - last.latitude)
        let lngSpan = abs(first.longitude - last.longitude)
        let dominant = max(latSpan, lngSpan)
        switch dominant {
        case ...0.05: return 13.5
        case ...0.1: return 12.5
        case ...0.2: return 11.5
        case ...0.5: return 10.5
        case ...1.0: return 9.0
        case ...2.0: return 7.5
        case ...4.0: return 6.5
        case ...8.0: return 5.5
        default: return 4.5
        }
    }

    func distanceLabel() -> String? {
        guard let d = distanceMeters else { return nil }
        if d >= 1000 { return String(format: "%.1f km", d / 1000) }
        return "\(Int(d)) m"
    }

    func durationLabel() -> String? {
        guard let d = durationSeconds else { return nil }
        let totalMinutes = Int(d / 60)
        let hours = totalMinutes / 60
        let minutes = totalMinutes % 60
        if hours > 0 && minutes > 0 { return "\(hours)h \(minutes)m" }
        if hours > 0 { return "\(hours)h" }
        return "\(minutes)m"
    }
}

// MARK: - Polyline Parser

func parseDirectionsRoute(_ route: [String: Any]) -> DirectionsRoute? {
    let points = routePoints(from: route)
    guard !points.isEmpty else { return nil }
    return DirectionsRoute(
        points: points,
        distanceMeters: routeDistanceMeters(route),
        durationSeconds: routeDurationSeconds(route),
        summary: route["summary"] as? String
    )
}

private func routePoints(from route: [String: Any]) -> [LeaflektLatLng] {
    return decodePolylineSource(route["overview_polyline"])
        ?? decodePolylineSource(route["overviewPolyline"])
        ?? decodePolylineSource(route["geometry"])
        ?? decodePolylineSource(route["polyline"])
        ?? decodePolylineSource(route["route"])
        ?? routeStepPoints(route)
        ?? []
}

private func routeDistanceMeters(_ route: [String: Any]) -> Double? {
    return doubleValue(route, "distance")
        ?? doubleValue(route, "distance_meters")
        ?? sumLegValue(route, "distance")
        ?? sumLegValue(route, "distance_meters")
}

private func routeDurationSeconds(_ route: [String: Any]) -> Double? {
    return doubleValue(route, "duration")
        ?? doubleValue(route, "duration_seconds")
        ?? sumLegValue(route, "duration")
        ?? sumLegValue(route, "duration_seconds")
}

private func routeStepPoints(_ route: [String: Any]) -> [LeaflektLatLng]? {
    guard let legs = route["legs"] as? [[String: Any]] else { return nil }
    var allPoints: [LeaflektLatLng] = []
    for leg in legs {
        guard let steps = leg["steps"] as? [[String: Any]] else { continue }
        for step in steps {
            if let pts = decodePolylineSource(step["polyline"])
                ?? decodePolylineSource(step["geometry"]) {
                allPoints.append(contentsOf: pts)
            }
        }
    }
    return allPoints.isEmpty ? nil : removeAdjacentDuplicates(allPoints)
}

func decodePolylineSource(_ source: Any?) -> [LeaflektLatLng]? {
    guard let source = source else { return nil }
    if let str = source as? String {
        let decoded = decodePolyline(str)
        return decoded.isEmpty ? nil : decoded
    }
    if let dict = source as? [String: Any] {
        if let encoded = (dict["points"] as? String)
            ?? (dict["polyline"] as? String)
            ?? (dict["encodedPolyline"] as? String)
            ?? (dict["encoded_polyline"] as? String) {
            let decoded = decodePolyline(encoded)
            return decoded.isEmpty ? nil : decoded
        }
        if let coords = (dict["coordinates"] as? [[Double]]) ?? (dict["path"] as? [[Double]]) {
            return coords.map { LeaflektLatLng(latitude: $0[1], longitude: $0[0]) }
        }
    }
    if let arr = source as? [[Double]] {
        return arr.map { LeaflektLatLng(latitude: $0[1], longitude: $0[0]) }
    }
    return nil
}

private func doubleValue(_ dict: [String: Any], _ key: String) -> Double? {
    if let d = dict[key] as? Double { return d }
    if let i = dict[key] as? Int { return Double(i) }
    // OlaMaps wraps distance/duration as {"text": "...", "value": 1234}
    if let obj = dict[key] as? [String: Any] {
        if let d = obj["value"] as? Double { return d }
        if let i = obj["value"] as? Int { return Double(i) }
    }
    return nil
}

private func sumLegValue(_ route: [String: Any], _ key: String) -> Double? {
    guard let legs = route["legs"] as? [[String: Any]] else { return nil }
    let sum = legs.reduce(0.0) { $0 + (doubleValue($1, key) ?? 0) }
    return sum > 0 ? sum : nil
}

private func removeAdjacentDuplicates(_ points: [LeaflektLatLng]) -> [LeaflektLatLng] {
    guard !points.isEmpty else { return points }
    var result: [LeaflektLatLng] = [points[0]]
    for point in points.dropFirst() {
        if point.latitude != result.last!.latitude || point.longitude != result.last!.longitude {
            result.append(point)
        }
    }
    return result
}

func decodePolyline(_ encoded: String) -> [LeaflektLatLng] {
    guard !encoded.isEmpty else { return [] }
    var points: [LeaflektLatLng] = []
    var index = encoded.startIndex
    var lat = 0, lng = 0

    while index < encoded.endIndex {
        lat += decodeValue(encoded, index: &index)
        lng += decodeValue(encoded, index: &index)
        points.append(LeaflektLatLng(latitude: Double(lat) / 1E5, longitude: Double(lng) / 1E5))
    }
    return points
}

private func decodeValue(_ encoded: String, index: inout String.Index) -> Int {
    var shift = 0
    var result = 0
    var chunk: Int

    repeat {
        let c = encoded[index]
        index = encoded.index(after: index)
        chunk = Int(c.asciiValue! - 63)
        result |= (chunk & 0x1F) << shift
        shift += 5
    } while chunk >= 0x20

    if result & 1 != 0 {
        return ~(result >> 1)
    }
    return result >> 1
}
