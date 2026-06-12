package com.binayshaw7777.leaflektsample

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
fun App(
    onBack: () -> Unit = {},
    olaMapsKey: String = "",
) {
    MaterialTheme {
        SampleAppScreen(onBack = onBack, olaMapsKey = olaMapsKey)
    }
}
