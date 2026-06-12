package com.binayshaw7777.leaflektsample.core

import com.binayshaw7777.leaflekt.LeaflektMapStyle

// Platform-agnostic map controller.
// Android actual wraps LeaflektController from leaflekt-core (Maven).
// iOS actual bridges to LeaflektMapController from LeaflektMap SPM via lambdas.
expect class PlatformMapController() {
    fun setMapStyle(style: LeaflektMapStyle)
    fun moveCamera(lat: Double, lng: Double, zoom: Double)
    fun clearAll()
    fun addMarker(id: String, lat: Double, lng: Double, title: String)

    // Route — point-by-point to avoid List<> crossing KMP boundary
    fun startRoute(id: String)
    fun addRoutePoint(lat: Double, lng: Double)
    fun endRoute(width: Float)

    // Cluster — marker-by-marker for same reason
    fun startCluster(groupId: String, radius: Int)
    fun addClusterMarker(id: String, lat: Double, lng: Double, title: String)
    fun endCluster()

    fun centerOnLocation(zoom: Double)
}
