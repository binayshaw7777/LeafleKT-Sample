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

        var components = URLComponents(string: "https://api.olamaps.io/routing/v1/directions")!
        components.queryItems = [
            URLQueryItem(name: "origin", value: originStr),
            URLQueryItem(name: "destination", value: destStr),
            URLQueryItem(name: "overview", value: "full"),
            URLQueryItem(name: "alternatives", value: "false"),
            URLQueryItem(name: "steps", value: "false"),
            URLQueryItem(name: "api_key", value: apiKey),
        ]
        guard let url = components.url else { return nil }

        // Try POST first (matches KMP behaviour), fall back to GET
        var postRequest = URLRequest(url: url)
        postRequest.httpMethod = "POST"

        return await withCheckedContinuation { continuation in
            self.session.dataTask(with: postRequest) { data, response, error in
                if let data = data, let route = self.parseDirectionsResponse(data) {
                    continuation.resume(returning: route)
                    return
                }
                // POST failed or returned unparseable response — fall back to GET
                print("[OlaMaps] POST directions failed (error: \(error?.localizedDescription ?? "none"), response: \(String(data: data ?? Data(), encoding: .utf8) ?? "nil")), retrying GET")
                self.session.dataTask(with: url) { data, _, error in
                    if let error = error {
                        print("[OlaMaps] GET directions error: \(error)")
                        continuation.resume(returning: nil)
                        return
                    }
                    guard let data = data else { continuation.resume(returning: nil); return }
                    print("[OlaMaps] GET directions response: \(String(data: data, encoding: .utf8) ?? "nil")")
                    continuation.resume(returning: self.parseDirectionsResponse(data))
                }.resume()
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
