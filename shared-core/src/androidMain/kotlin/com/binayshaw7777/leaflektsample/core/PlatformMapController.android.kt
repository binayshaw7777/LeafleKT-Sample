package com.binayshaw7777.leaflektsample.core

import com.binayshaw7777.leaflekt.LeaflektColor
import com.binayshaw7777.leaflekt.LeaflektController
import com.binayshaw7777.leaflekt.LeaflektLatLng
import com.binayshaw7777.leaflekt.LeaflektMapStyle
import com.binayshaw7777.leaflekt.LeaflektMarkerInfo
import com.binayshaw7777.leaflekt.LeaflektPolylineInfo

// Android actual — uses leaflekt-core from Maven Central.
// Instantiated with no-arg constructor; caller must invoke bind() before use.
actual class PlatformMapController actual constructor() {
    private var inner: LeaflektController? = null

    private val routePoints = mutableListOf<LeaflektLatLng>()
    private var routeId = ""
    private var clusterGroupId = ""
    private val clusterMarkers = mutableListOf<LeaflektMarkerInfo>()
    private var clusterRadius = 80

    // Called from androidApp after LeaflektMap fires onReady
    fun bind(controller: LeaflektController) {
        inner = controller
    }

    actual fun setMapStyle(style: LeaflektMapStyle) {
        inner?.setMapStyle(style)
    }

    actual fun moveCamera(lat: Double, lng: Double, zoom: Double) {
        inner?.moveCamera(lat, lng, zoom)
    }

    actual fun clearAll() {
        inner?.clearMarkers()
    }

    actual fun addMarker(id: String, lat: Double, lng: Double, title: String) {
        inner?.addMarker(LeaflektMarkerInfo(id = id, lat = lat, lng = lng, title = title))
    }

    actual fun startRoute(id: String) {
        routeId = id
        routePoints.clear()
    }

    actual fun addRoutePoint(lat: Double, lng: Double) {
        routePoints.add(LeaflektLatLng(lat, lng))
    }

    actual fun endRoute(width: Float) {
        inner?.addPolyline(
            LeaflektPolylineInfo(
                id = routeId,
                points = routePoints.toList(),
                width = width,
                color = LeaflektColor.fromArgb(0xFF0A84FFL),
            )
        )
    }

    actual fun startCluster(groupId: String, radius: Int) {
        clusterGroupId = groupId
        clusterRadius = radius
        clusterMarkers.clear()
    }

    actual fun addClusterMarker(id: String, lat: Double, lng: Double, title: String) {
        clusterMarkers.add(LeaflektMarkerInfo(id = id, lat = lat, lng = lng, title = title))
    }

    actual fun endCluster() {
        inner?.createClusterGroup(clusterGroupId, clusterRadius)
        inner?.addMarkersToCluster(clusterGroupId, clusterMarkers.toList())
    }

    actual fun centerOnLocation(zoom: Double) {
        inner?.centerOnCurrentLocation(zoom)
    }
}
