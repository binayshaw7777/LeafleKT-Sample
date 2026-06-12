package com.binayshaw7777.leaflektsample.data

import com.binayshaw7777.leaflekt.LeaflektLatLng
import com.binayshaw7777.leaflekt.LeaflektMarkerInfo

object SampleMapData {
    val Kolkata = LeaflektLatLng(22.5726, 88.3639)
    val VictoriaMemorial = LeaflektLatLng(22.5448, 88.3426)
    val Howrah = LeaflektLatLng(22.5958, 88.2636)

    val RoutePoints = listOf(
        Kolkata,
        LeaflektLatLng(22.5840, 88.3300),
        LeaflektLatLng(22.5900, 88.2950),
        Howrah,
    )

    data class MapMarker(
        val id: String,
        val lat: Double,
        val lng: Double,
        val title: String,
        val snippet: String? = null,
    )

    val ExploreMarkers = listOf(
        MapMarker("explore-kolkata", Kolkata.latitude, Kolkata.longitude, "Kolkata", "City of Joy"),
        MapMarker("explore-victoria", VictoriaMemorial.latitude, VictoriaMemorial.longitude, "Victoria Memorial"),
    )

    val ClusterMarkers: List<LeaflektMarkerInfo> = List(100) { index ->
        val row = index / 10
        val column = index % 10
        LeaflektMarkerInfo(
            id = "cluster-$index",
            lat = Kolkata.latitude + (row - 4.5) * 0.008,
            lng = Kolkata.longitude + (column - 4.5) * 0.008,
            title = "Marker #$index",
        )
    }
}
