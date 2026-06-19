package com.binayshaw7777.leaflektsample.core.api

import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.statement.bodyAsText
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

class OlaMapsService(private val apiKey: String) {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    private val client = HttpClient {
        install(ContentNegotiation) {
            json(json)
        }
    }

    suspend fun autocomplete(input: String): List<Prediction> {
        if (input.isBlank() || apiKey.isBlank()) return emptyList()

        return runCatching {
            val response = client.get("https://api.olamaps.io/places/v1/autocomplete") {
                parameter("input", input)
                parameter("api_key", apiKey)
            }
            val body = response.bodyAsText()
            json.decodeFromString<AutocompleteResponse>(body).predictions
        }.onFailure { println("OlaMaps autocomplete error: $it") }.getOrDefault(emptyList())
    }

    suspend fun getPlaceDetails(placeId: String): PlaceDetails? {
        if (apiKey.isBlank()) return null

        return runCatching {
            client.get("https://api.olamaps.io/places/v1/details") {
                parameter("place_id", placeId)
                parameter("api_key", apiKey)
            }.bodyAsText().let { body ->
                json.decodeFromString<PlaceDetailsResponse>(body).result
            }
        }.onFailure { println("OlaMaps placeDetails error: $it") }.getOrNull()
    }

    suspend fun getDirections(
        origin: Location,
        destination: Location,
    ): DirectionsRoute? {
        if (apiKey.isBlank()) return null

        val directionsResponse = requestDirectionsResponse(origin, destination) ?: return null
        return runCatching {
            json.parseToJsonElement(directionsResponse).toDirectionsRoute()
        }.getOrNull()
    }

    private suspend fun requestDirectionsResponse(
        origin: Location,
        destination: Location,
    ): String? {
        val originValue = "${origin.lat},${origin.lng}"
        val destinationValue = "${destination.lat},${destination.lng}"

        return runCatching {
            client.post("https://api.olamaps.io/routing/v1/directions") {
                parameter("origin", originValue)
                parameter("destination", destinationValue)
                parameter("overview", "full")
                parameter("alternatives", false)
                parameter("steps", false)
                parameter("api_key", apiKey)
            }.bodyAsText()
        }.getOrElse {
            client.get("https://api.olamaps.io/routing/v1/directions") {
                parameter("origin", originValue)
                parameter("destination", destinationValue)
                parameter("overview", "full")
                parameter("alternatives", false)
                parameter("steps", false)
                parameter("api_key", apiKey)
            }.bodyAsText()
        }.takeIf { it.isNotBlank() }
    }
}
