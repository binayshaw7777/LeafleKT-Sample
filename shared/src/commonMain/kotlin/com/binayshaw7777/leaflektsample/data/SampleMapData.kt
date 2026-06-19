package com.binayshaw7777.leaflektsample.data

import com.binayshaw7777.leaflekt.LeaflektLatLng
import com.binayshaw7777.leaflekt.LeaflektMarkerIconInfo
import com.binayshaw7777.leaflekt.LeaflektMarkerInfo
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

object SampleMapData {
    val Kolkata = LeaflektLatLng(22.5726, 88.3639)
    val VictoriaMemorial = LeaflektLatLng(22.5448, 88.3426)
    val Howrah = LeaflektLatLng(22.5958, 88.2636)
    val ParkStreet = LeaflektLatLng(22.5541, 88.3555)
    val SaltLakeSectorV = LeaflektLatLng(22.5800, 88.4200)
    val DumDum = LeaflektLatLng(22.6200, 88.4300)
    val NewTown = LeaflektLatLng(22.5900, 88.4700)
    val Airport = LeaflektLatLng(22.6500, 88.4500)
    val ScienceCity = LeaflektLatLng(22.5400, 88.3700)
    val Alipore = LeaflektLatLng(22.5300, 88.3300)

    val HeroRoutePoints = listOf(
        Kolkata,
        LeaflektLatLng(22.5720, 88.3600),
        LeaflektLatLng(22.5690, 88.3560),
        LeaflektLatLng(22.5650, 88.3520),
        LeaflektLatLng(22.5600, 88.3480),
        LeaflektLatLng(22.5550, 88.3460),
        VictoriaMemorial,
    )

    val HeroPolygonPoints = listOf(
        LeaflektLatLng(22.5650, 88.3550),
        LeaflektLatLng(22.5680, 88.3500),
        LeaflektLatLng(22.5730, 88.3520),
        LeaflektLatLng(22.5740, 88.3580),
        LeaflektLatLng(22.5700, 88.3600),
    )

    val GeofenceCenter = VictoriaMemorial
    const val GeofenceRadiusMeters = 400.0

    val DeliveryZonePoints = listOf(
        LeaflektLatLng(22.5750, 88.3550),
        LeaflektLatLng(22.5780, 88.3500),
        LeaflektLatLng(22.5820, 88.3520),
        LeaflektLatLng(22.5840, 88.3580),
        LeaflektLatLng(22.5810, 88.3620),
        LeaflektLatLng(22.5770, 88.3600),
    )

    val DirectionsOrigin = ParkStreet
    val DirectionsDestination = Howrah
    val DirectionsRoutePoints = listOf(
        ParkStreet,
        LeaflektLatLng(22.5540, 88.3530),
        LeaflektLatLng(22.5550, 88.3500),
        LeaflektLatLng(22.5560, 88.3470),
        LeaflektLatLng(22.5580, 88.3430),
        LeaflektLatLng(22.5600, 88.3400),
        LeaflektLatLng(22.5630, 88.3370),
        LeaflektLatLng(22.5660, 88.3340),
        LeaflektLatLng(22.5690, 88.3310),
        LeaflektLatLng(22.5720, 88.3280),
        LeaflektLatLng(22.5750, 88.3250),
        LeaflektLatLng(22.5780, 88.3200),
        LeaflektLatLng(22.5810, 88.3150),
        LeaflektLatLng(22.5840, 88.3100),
        LeaflektLatLng(22.5870, 88.3050),
        LeaflektLatLng(22.5900, 88.2980),
        LeaflektLatLng(22.5920, 88.2900),
        LeaflektLatLng(22.5940, 88.2800),
        LeaflektLatLng(22.5958, 88.2636),
    )

    val VehicleRoutePoints = listOf(
        LeaflektLatLng(22.5726, 88.3639),
        LeaflektLatLng(22.5730, 88.3620),
        LeaflektLatLng(22.5735, 88.3600),
        LeaflektLatLng(22.5740, 88.3580),
        LeaflektLatLng(22.5745, 88.3560),
        LeaflektLatLng(22.5750, 88.3540),
        LeaflektLatLng(22.5755, 88.3520),
        LeaflektLatLng(22.5760, 88.3500),
        LeaflektLatLng(22.5770, 88.3480),
        LeaflektLatLng(22.5780, 88.3460),
        LeaflektLatLng(22.5790, 88.3440),
        LeaflektLatLng(22.5800, 88.3420),
        LeaflektLatLng(22.5810, 88.3400),
        LeaflektLatLng(22.5820, 88.3380),
        LeaflektLatLng(22.5830, 88.3360),
        LeaflektLatLng(22.5840, 88.3340),
        LeaflektLatLng(22.5850, 88.3320),
        LeaflektLatLng(22.5860, 88.3300),
        LeaflektLatLng(22.5870, 88.3280),
        LeaflektLatLng(22.5880, 88.3260),
        LeaflektLatLng(22.5890, 88.3240),
        LeaflektLatLng(22.5900, 88.3220),
        LeaflektLatLng(22.5905, 88.3200),
        LeaflektLatLng(22.5910, 88.3180),
        LeaflektLatLng(22.5915, 88.3160),
        LeaflektLatLng(22.5920, 88.3140),
        LeaflektLatLng(22.5925, 88.3120),
        LeaflektLatLng(22.5930, 88.3100),
        LeaflektLatLng(22.5935, 88.3080),
        LeaflektLatLng(22.5940, 88.3060),
        LeaflektLatLng(22.5945, 88.3040),
        LeaflektLatLng(22.5950, 88.3020),
        LeaflektLatLng(22.5953, 88.3000),
        LeaflektLatLng(22.5956, 88.2980),
        LeaflektLatLng(22.5960, 88.2950),
        LeaflektLatLng(22.5965, 88.2900),
        LeaflektLatLng(22.5970, 88.2850),
        LeaflektLatLng(22.5975, 88.2800),
        LeaflektLatLng(22.5980, 88.2750),
        LeaflektLatLng(22.5985, 88.2700),
        LeaflektLatLng(22.5990, 88.2650),
    )

    data class MockSearchResult(
        val title: String,
        val subtitle: String,
        val lat: Double,
        val lng: Double,
    )

    val MockSearchResults = listOf(
        MockSearchResult("Park Street", "Kolkata, West Bengal 700016", 22.5541, 88.3555),
        MockSearchResult("South City Mall", "Prince Anwar Shah Road, Kolkata 700068", 22.5100, 88.3600),
        MockSearchResult("Quest Mall", "33 Syed Amir Ali Avenue, Kolkata 700017", 22.5400, 88.3580),
        MockSearchResult("Acropolis Mall", "1858 Rajdanga Main Road, Kolkata 700107", 22.5200, 88.3900),
        MockSearchResult("City Centre Salt Lake", "Sector 1, Salt Lake City, Kolkata 700064", 22.5800, 88.4100),
        MockSearchResult("New Town Eco Park", "New Town, Kolkata 700156", 22.6000, 88.4700),
        MockSearchResult("Alipore Zoo", "Alipore, Kolkata 700027", 22.5350, 88.3350),
        MockSearchResult("Science City", "JBS Haldane Avenue, Kolkata 700046", 22.5400, 88.3700),
    )

    val ClusterMarkers1000: List<LeaflektMarkerInfo> = List(1000) { index ->
        val row = index / 40
        val col = index % 40
        LeaflektMarkerInfo(
            id = "cluster-$index",
            lat = Kolkata.latitude + (row - 12) * 0.006,
            lng = Kolkata.longitude + (col - 20) * 0.006,
            title = "Marker #$index",
        )
    }

    val HeroMarkers = listOf(
        LeaflektMarkerInfo(id = "hero-kolkata", lat = Kolkata.latitude, lng = Kolkata.longitude, title = "Kolkata", snippet = "City of Joy"),
        LeaflektMarkerInfo(id = "hero-victoria", lat = VictoriaMemorial.latitude, lng = VictoriaMemorial.longitude, title = "Victoria Memorial"),
        LeaflektMarkerInfo(id = "hero-howrah", lat = Howrah.latitude, lng = Howrah.longitude, title = "Howrah"),
    )

    fun bearingBetween(from: LeaflektLatLng, to: LeaflektLatLng): Float {
        val lat1 = from.latitude * PI / 180.0
        val lat2 = to.latitude * PI / 180.0
        val dLng = (to.longitude - from.longitude) * PI / 180.0
        val y = sin(dLng) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLng)
        return ((atan2(y, x) * 180.0 / PI).toFloat() + 360f) % 360f
    }

    fun routeBearingAt(index: Int, points: List<LeaflektLatLng>): Float {
        val from = if (index > 0) points[index - 1] else points[index]
        val to = if (index < points.size - 1) points[index + 1] else points[index]
        return bearingBetween(from, to)
    }

    fun carMarkerIcon(dataUrl: String): LeaflektMarkerIconInfo = LeaflektMarkerIconInfo(
        dataUrl = dataUrl,
        widthPx = 60,
        heightPx = 126,
        anchorFractionX = 0.5f,
        anchorFractionY = 1.0f,
    )

    fun markerIcon(hexColor: String): LeaflektMarkerIconInfo {
        val svg = "<svg xmlns='http://www.w3.org/2000/svg' width='36' height='36'>" +
            "<circle cx='18' cy='18' r='14' fill='$hexColor' stroke='white' stroke-width='2'/>" +
            "</svg>"
        return LeaflektMarkerIconInfo(
            dataUrl = "data:image/svg+xml," + svg.replace("#", "%23"),
            widthPx = 36, heightPx = 36,
            anchorFractionX = 0.5f, anchorFractionY = 0.5f,
        )
    }

    val CustomMarkers = listOf(
        LeaflektMarkerInfo(id = "custom-red", lat = 22.5726, lng = 88.3639, title = "Red Marker", icon = markerIcon("#E53935")),
        LeaflektMarkerInfo(id = "custom-blue", lat = 22.5670, lng = 88.3550, title = "Blue Marker", icon = markerIcon("#1E88E5")),
        LeaflektMarkerInfo(id = "custom-green", lat = 22.5600, lng = 88.3480, title = "Green Marker", icon = markerIcon("#43A047")),
        LeaflektMarkerInfo(id = "custom-orange", lat = 22.5530, lng = 88.3420, title = "Orange Marker", icon = markerIcon("#FB8C00")),
        LeaflektMarkerInfo(id = "custom-purple", lat = 22.5460, lng = 88.3360, title = "Purple Marker", icon = markerIcon("#8E24AA")),
    )

    const val DirectionsDistanceText = "8.2 km"
    const val DirectionsDurationText = "25 mins"

    const val CurrentLocationLat = 22.5700
    const val CurrentLocationLng = 88.3600
}
