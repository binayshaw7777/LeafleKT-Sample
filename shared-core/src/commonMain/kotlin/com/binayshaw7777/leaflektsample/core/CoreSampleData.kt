package com.binayshaw7777.leaflektsample.core

import com.binayshaw7777.leaflekt.LeaflektLatLng
import com.binayshaw7777.leaflekt.LeaflektMarkerInfo

// Shared data — available on both Android and iOS without Compose dependency

val Kolkata = LeaflektLatLng(22.5726, 88.3639)
val VictoriaMemorial = LeaflektLatLng(22.5448, 88.3426)
val Howrah = LeaflektLatLng(22.5958, 88.2636)

val SampleRoutePoints = listOf(
    Kolkata,
    LeaflektLatLng(22.5840, 88.3300),
    LeaflektLatLng(22.5900, 88.2950),
    Howrah,
)

val SampleClusterMarkers: List<LeaflektMarkerInfo> = List(100) { index ->
    val row = index / 10
    val column = index % 10
    LeaflektMarkerInfo(
        id = "cluster-$index",
        lat = Kolkata.latitude + (row - 4.5) * 0.008,
        lng = Kolkata.longitude + (column - 4.5) * 0.008,
        title = "Marker #$index",
    )
}

val SampleExploreMarkers = listOf(
    LeaflektMarkerInfo(id = "kolkata", lat = Kolkata.latitude, lng = Kolkata.longitude, title = "Kolkata", snippet = "City of Joy"),
    LeaflektMarkerInfo(id = "victoria", lat = VictoriaMemorial.latitude, lng = VictoriaMemorial.longitude, title = "Victoria Memorial"),
)
