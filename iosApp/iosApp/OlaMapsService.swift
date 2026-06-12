import Foundation

class OlaMapsService {
    private let apiKey: String
    private let session = URLSession.shared
    private let jsonDecoder: JSONDecoder = {
        let d = JSONDecoder()
        return d
    }()

    init(apiKey: String) {
        self.apiKey = apiKey
    }

    func autocomplete(input: String) async -> [Prediction] {
        guard !input.isEmpty, !apiKey.isEmpty else { return [] }
        var components = URLComponents(string: "https://api.olamaps.io/places/v1/autocomplete")!
        components.queryItems = [
            URLQueryItem(name: "input", value: input),
            URLQueryItem(name: "api_key", value: apiKey),
        ]
        guard let url = components.url else { return [] }

        return await withCheckedContinuation { continuation in
            session.dataTask(with: url) { data, _, _ in
                guard let data = data,
                      let response = try? self.jsonDecoder.decode(AutocompleteResponse.self, from: data)
                else {
                    continuation.resume(returning: [])
                    return
                }
                continuation.resume(returning: response.predictions)
            }.resume()
        }
    }

    func getPlaceDetails(placeId: String) async -> PlaceDetails? {
        guard !apiKey.isEmpty else { return nil }
        var components = URLComponents(string: "https://api.olamaps.io/places/v1/details")!
        components.queryItems = [
            URLQueryItem(name: "place_id", value: placeId),
            URLQueryItem(name: "api_key", value: apiKey),
        ]
        guard let url = components.url else { return nil }

        return await withCheckedContinuation { continuation in
            session.dataTask(with: url) { data, _, _ in
                guard let data = data,
                      let response = try? self.jsonDecoder.decode(PlaceDetailsResponse.self, from: data)
                else {
                    continuation.resume(returning: nil)
                    return
                }
                continuation.resume(returning: response.result)
            }.resume()
        }
    }

    func getDirections(origin: Location, destination: Location) async -> DirectionsRoute? {
        guard !apiKey.isEmpty else { return nil }
        let originStr = "\(origin.lat),\(origin.lng)"
        let destStr = "\(destination.lat),\(destination.lng)"

        // Try POST first, fall back to GET
        var request = URLRequest(url: URL(string: "https://api.olamaps.io/routing/v1/directions")!)
        request.httpMethod = "POST"
        request.setValue("application/x-www-form-urlencoded", forHTTPHeaderField: "Content-Type")

        let body = "origin=\(originStr)&destination=\(destStr)&overview=full&alternatives=false&steps=false&api_key=\(apiKey)"
        request.httpBody = body.data(using: .utf8)

        return await withCheckedContinuation { continuation in
            session.dataTask(with: request) { data, response, error in
                let httpResp = response as? HTTPURLResponse
                if httpResp?.statusCode == 405 {
                    // Fall back to GET
                    var components = URLComponents(string: "https://api.olamaps.io/routing/v1/directions")!
                    components.queryItems = [
                        URLQueryItem(name: "origin", value: originStr),
                        URLQueryItem(name: "destination", value: destStr),
                        URLQueryItem(name: "overview", value: "full"),
                        URLQueryItem(name: "alternatives", value: "false"),
                        URLQueryItem(name: "steps", value: "false"),
                        URLQueryItem(name: "api_key", value: self.apiKey),
                    ]
                    guard let getURL = components.url else { continuation.resume(returning: nil); return }
                    self.session.dataTask(with: getURL) { data, _, _ in
                        guard let data = data else { continuation.resume(returning: nil); return }
                        let route = self.parseDirectionsResponse(data)
                        continuation.resume(returning: route)
                    }.resume()
                } else {
                    guard let data = data else { continuation.resume(returning: nil); return }
                    let route = self.parseDirectionsResponse(data)
                    continuation.resume(returning: route)
                }
            }.resume()
        }
    }

    private func parseDirectionsResponse(_ data: Data) -> DirectionsRoute? {
        guard let json = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
              let routes = json["routes"] as? [[String: Any]],
              let first = routes.first
        else { return nil }
        return parseDirectionsRoute(first)
    }
}
