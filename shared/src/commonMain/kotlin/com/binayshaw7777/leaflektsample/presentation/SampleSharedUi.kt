package com.binayshaw7777.leaflektsample.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.binayshaw7777.leaflekt.LeaflektMapStyle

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

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MapStyleSheet(
    selectedMapStyle: LeaflektMapStyle,
    onMapStyleSelected: (LeaflektMapStyle) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismissRequest, sheetState = sheetState) {
        HorizontalDivider()
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 20.dp).navigationBarsPadding(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            LeaflektMapStyle.entries.forEach { style ->
                FilterChip(
                    shape = RoundedCornerShape(20.dp),
                    selected = style == selectedMapStyle,
                    onClick = { onMapStyleSelected(style) },
                    label = { Text(style.displayLabel()) },
                )
            }
        }
    }
}
