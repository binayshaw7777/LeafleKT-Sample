package com.binayshaw7777.leaflektsample.core.api

import com.binayshaw7777.leaflekt.LeaflektLatLng
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.abs

data class DirectionsRoute(
    val points: List<LeaflektLatLng>,
    val distanceMeters: Double?,
    val durationSeconds: Double?,
    val summary: String? = null,
) {
    fun cameraTarget(): LeaflektLatLng {
        val first = points.firstOrNull() ?: LeaflektLatLng(22.5726, 88.3639)
        val last = points.lastOrNull() ?: first
        return LeaflektLatLng(
            latitude = (first.latitude + last.latitude) / 2,
            longitude = (first.longitude + last.longitude) / 2,
        )
    }

    fun recommendedZoom(): Double {
        val first = points.firstOrNull() ?: return 12.0
        val last = points.lastOrNull() ?: return 12.0
        val latSpan = abs(first.latitude - last.latitude)
        val lngSpan = abs(first.longitude - last.longitude)
        val dominant = maxOf(latSpan, lngSpan)

        return when {
            dominant > 8.0 -> 4.5
            dominant > 4.0 -> 5.5
            dominant > 2.0 -> 6.5
            dominant > 1.0 -> 7.5
            dominant > 0.5 -> 9.0
            dominant > 0.2 -> 10.5
            dominant > 0.1 -> 11.5
            dominant > 0.05 -> 12.5
            else -> 13.5
        }
    }

    fun distanceLabel(): String? {
        val d = distanceMeters ?: return null
        val km = d / 1000.0
        val rounded = (km * 10).toLong() / 10.0
        return if (d >= 1000) "${rounded} km" else "${d.toInt()} m"
    }

    fun durationLabel(): String? {
        val d = durationSeconds ?: return null
        val totalMinutes = (d / 60.0).toInt()
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60

        return when {
            hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
            hours > 0 -> "${hours}h"
            else -> "${minutes}m"
        }
    }
}

internal fun JsonElement.toDirectionsRoute(): DirectionsRoute? {
    val root = this as? JsonObject ?: return null
    val routes = root["routes"]?.jsonArray ?: return null
    val firstRoute = routes.firstOrNull()?.jsonObject ?: return null
    val routePoints = firstRoute.routePoints()
    if (routePoints.isEmpty()) return null

    return DirectionsRoute(
        points = routePoints,
        distanceMeters = firstRoute.routeDistanceMeters(),
        durationSeconds = firstRoute.routeDurationSeconds(),
        summary = firstRoute.stringValue("summary"),
    )
}

private fun JsonObject.routePoints(): List<LeaflektLatLng> {
    return decodePolylineSource(this["overview_polyline"])
        ?: decodePolylineSource(this["overviewPolyline"])
        ?: decodePolylineSource(this["geometry"])
        ?: decodePolylineSource(this["polyline"])
        ?: decodePolylineSource(this["route"])
        ?: routeStepPoints()
        ?: emptyList()
}

private fun JsonObject.routeDistanceMeters(): Double? {
    return numberValue("distance")
        ?: numberValue("distance_meters")
        ?: sumLegValue("distance")
        ?: sumLegValue("distance_meters")
}

private fun JsonObject.routeDurationSeconds(): Double? {
    return numberValue("duration")
        ?: numberValue("duration_seconds")
        ?: sumLegValue("duration")
        ?: sumLegValue("duration_seconds")
}

private fun JsonObject.routeStepPoints(): List<LeaflektLatLng>? {
    val legs = this["legs"]?.jsonArray ?: return null
    val points = buildList {
        legs.forEach { legElement ->
            val steps = legElement.jsonObject["steps"]?.jsonArray.orEmpty()
            steps.forEach { stepElement ->
                val stepPoints = decodePolylineSource(stepElement.jsonObject["polyline"])
                    ?: decodePolylineSource(stepElement.jsonObject["geometry"])
                addAll(stepPoints.orEmpty())
            }
        }
    }
    return points.removeAdjacentDuplicates().takeIf { it.isNotEmpty() }
}

private fun decodePolylineSource(source: JsonElement?): List<LeaflektLatLng>? {
    if (source == null) return null

    return when (source) {
        is JsonPrimitive -> {
            val encoded = source.contentOrNull ?: return null
            decodePolyline(encoded)
        }
        is JsonObject -> {
            val encoded = source["points"]?.jsonPrimitive?.contentOrNull
                ?: source["polyline"]?.jsonPrimitive?.contentOrNull
                ?: source["encodedPolyline"]?.jsonPrimitive?.contentOrNull
                ?: source["encoded_polyline"]?.jsonPrimitive?.contentOrNull
            if (encoded != null) return decodePolyline(encoded)

            val coords = source["coordinates"]?.jsonArray ?: source["path"]?.jsonArray
            coords?.toRoutePoints()
        }
        is JsonArray -> source.toRoutePoints()
    }
}

private fun JsonArray.toRoutePoints(): List<LeaflektLatLng>? {
    val points = mapNotNull { coordinate ->
        val items = coordinate.jsonArrayOrNull() ?: return@mapNotNull null
        if (items.size < 2) return@mapNotNull null
        val first = items[0].jsonPrimitive.doubleOrNull ?: return@mapNotNull null
        val second = items[1].jsonPrimitive.doubleOrNull ?: return@mapNotNull null
        LeaflektLatLng(latitude = second, longitude = first)
    }
    return points.takeIf { it.isNotEmpty() }
}

private fun JsonObject.sumLegValue(key: String): Double? {
    val legs = this["legs"]?.jsonArray ?: return null
    val sum = legs.sumOf { leg -> leg.jsonObject.numberValue(key) ?: 0.0 }
    return sum.takeIf { it > 0.0 }
}

private fun JsonObject.numberValue(key: String): Double? =
    this[key]?.jsonPrimitive?.doubleOrNull

private fun JsonObject.stringValue(key: String): String? =
    this[key]?.jsonPrimitive?.contentOrNull

private fun JsonElement.jsonArrayOrNull(): JsonArray? = this as? JsonArray

private fun List<LeaflektLatLng>.removeAdjacentDuplicates(): List<LeaflektLatLng> {
    if (isEmpty()) return this
    return buildList {
        add(first())
        drop(1).forEach { point ->
            val last = last()
            if (last.latitude != point.latitude || last.longitude != point.longitude) {
                add(point)
            }
        }
    }
}

internal fun decodePolyline(encoded: String): List<LeaflektLatLng> {
    if (encoded.isBlank()) return emptyList()

    val points = mutableListOf<LeaflektLatLng>()
    var index = 0
    var lat = 0
    var lng = 0

    while (index < encoded.length) {
        lat += decodeValue(encoded) { index++ }
        lng += decodeValue(encoded) { index++ }
        points += LeaflektLatLng(latitude = lat / 1E5, longitude = lng / 1E5)
    }
    return points
}

private fun decodeValue(encoded: String, advance: () -> Int): Int {
    var shift = 0
    var result = 0
    var chunk: Int

    do {
        chunk = encoded[advance()].code - 63
        result = result or ((chunk and 0x1F) shl shift)
        shift += 5
    } while (chunk >= 0x20)

    return if (result and 1 != 0) (result shr 1).inv() else result shr 1
}
