package com.binayshaw7777.leaflektsample.presentation

import com.binayshaw7777.leaflekt.LeaflektMapStyle
import leaflekt_sample.shared.generated.resources.Res
import leaflekt_sample.shared.generated.resources.map_style_cartodark
import leaflekt_sample.shared.generated.resources.map_style_cartolight
import leaflekt_sample.shared.generated.resources.map_style_esriworldimagery
import leaflekt_sample.shared.generated.resources.map_style_openfreemap_bright
import leaflekt_sample.shared.generated.resources.map_style_openfreemap_fiord
import leaflekt_sample.shared.generated.resources.map_style_openfreemap_liberty
import leaflekt_sample.shared.generated.resources.map_style_openstreetmap
import leaflekt_sample.shared.generated.resources.map_style_opentopomap
import org.jetbrains.compose.resources.DrawableResource

enum class SampleTab(val label: String, val shortLabel: String) {
    Explore("Explore", "E"),
    Directions("Directions", "D"),
    Clustering("Clusters", "C"),
}

fun LeaflektMapStyle.displayLabel(): String = when (this) {
    LeaflektMapStyle.OpenStreetMap -> "OSM"
    LeaflektMapStyle.CartoLight -> "Light"
    LeaflektMapStyle.CartoDark -> "Dark"
    LeaflektMapStyle.OpenTopoMap -> "Topo"
    LeaflektMapStyle.EsriWorldImagery -> "Satellite"
    LeaflektMapStyle.OpenFreeMapLiberty -> "Liberty"
    LeaflektMapStyle.OpenFreeMapFiord -> "Fiord"
    LeaflektMapStyle.OpenFreeMapBright -> "Bright"
}

fun LeaflektMapStyle.previewDrawable(): DrawableResource = when (this) {
    LeaflektMapStyle.OpenStreetMap -> Res.drawable.map_style_openstreetmap
    LeaflektMapStyle.CartoLight -> Res.drawable.map_style_cartolight
    LeaflektMapStyle.CartoDark -> Res.drawable.map_style_cartodark
    LeaflektMapStyle.OpenTopoMap -> Res.drawable.map_style_opentopomap
    LeaflektMapStyle.EsriWorldImagery -> Res.drawable.map_style_esriworldimagery
    LeaflektMapStyle.OpenFreeMapLiberty -> Res.drawable.map_style_openfreemap_liberty
    LeaflektMapStyle.OpenFreeMapFiord -> Res.drawable.map_style_openfreemap_fiord
    LeaflektMapStyle.OpenFreeMapBright -> Res.drawable.map_style_openfreemap_bright
}
