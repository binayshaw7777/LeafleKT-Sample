package com.binayshaw7777.leaflektsample.core

import com.binayshaw7777.leaflekt.LeaflektMapStyle

// Shared map logic — same on Android and iOS, no UI dependency.
class CoreMapSession(private val controller: PlatformMapController) {

    fun setMapStyle(style: LeaflektMapStyle) = controller.setMapStyle(style)

    fun loadExplore() {
        controller.clearAll()
        controller.addMarker("kolkata", Kolkata.latitude, Kolkata.longitude, "Kolkata")
        controller.addMarker("victoria", VictoriaMemorial.latitude, VictoriaMemorial.longitude, "Victoria Memorial")
    }

    fun loadDirections() {
        controller.clearAll()
        controller.addMarker("origin", Kolkata.latitude, Kolkata.longitude, "Origin")
        controller.addMarker("dest", Howrah.latitude, Howrah.longitude, "Destination")
        controller.startRoute("route")
        SampleRoutePoints.forEach { p -> controller.addRoutePoint(p.latitude, p.longitude) }
        controller.endRoute(8f)
    }

    fun loadClustering() {
        controller.clearAll()
        controller.startCluster("cluster", 80)
        SampleClusterMarkers.forEach { m ->
            controller.addClusterMarker(m.id ?: "m", m.lat, m.lng, m.title ?: "")
        }
        controller.endCluster()
    }

    fun centerOnLocation() = controller.centerOnLocation(16.0)

    fun clearAndReset() = controller.clearAll()
}
