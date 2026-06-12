package com.binayshaw7777.leaflektsample.core

import com.binayshaw7777.leaflekt.LeaflektMapStyle

// iOS actual — bridges to LeaflektMapController from LeaflektMap SPM via lambdas.
// Swift code creates this, sets the lambdas to forward calls to the SPM controller,
// then passes it to CoreMapSession.
actual class PlatformMapController actual constructor() {

    // Set by Swift after LeaflektMapView fires onReady
    var onSetMapStyle: ((LeaflektMapStyle) -> Unit)? = null
    var onMoveCamera: ((Double, Double, Double) -> Unit)? = null
    var onClearAll: (() -> Unit)? = null
    var onAddMarker: ((String, Double, Double, String) -> Unit)? = null
    var onStartRoute: ((String) -> Unit)? = null
    var onAddRoutePoint: ((Double, Double) -> Unit)? = null
    var onEndRoute: ((Float) -> Unit)? = null
    var onStartCluster: ((String, Int) -> Unit)? = null
    var onAddClusterMarker: ((String, Double, Double, String) -> Unit)? = null
    var onEndCluster: (() -> Unit)? = null
    var onCenterOnLocation: ((Double) -> Unit)? = null

    actual fun setMapStyle(style: LeaflektMapStyle) {
        onSetMapStyle?.invoke(style)
    }

    actual fun moveCamera(lat: Double, lng: Double, zoom: Double) {
        onMoveCamera?.invoke(lat, lng, zoom)
    }

    actual fun clearAll() {
        onClearAll?.invoke()
    }

    actual fun addMarker(id: String, lat: Double, lng: Double, title: String) {
        onAddMarker?.invoke(id, lat, lng, title)
    }

    actual fun startRoute(id: String) { onStartRoute?.invoke(id) }
    actual fun addRoutePoint(lat: Double, lng: Double) { onAddRoutePoint?.invoke(lat, lng) }
    actual fun endRoute(width: Float) { onEndRoute?.invoke(width) }

    actual fun startCluster(groupId: String, radius: Int) { onStartCluster?.invoke(groupId, radius) }
    actual fun addClusterMarker(id: String, lat: Double, lng: Double, title: String) {
        onAddClusterMarker?.invoke(id, lat, lng, title)
    }
    actual fun endCluster() { onEndCluster?.invoke() }

    actual fun centerOnLocation(zoom: Double) { onCenterOnLocation?.invoke(zoom) }
}
