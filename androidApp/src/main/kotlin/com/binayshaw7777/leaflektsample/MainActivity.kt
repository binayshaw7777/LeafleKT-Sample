package com.binayshaw7777.leaflektsample

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {

    private val locationPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* map handles location once permission is granted */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        locationPermissionRequest.launch(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
        setContent {
            MaterialTheme {
                var screen by rememberSaveable { mutableStateOf(Screen.Home) }
                val apiKey = BuildConfig.OLA_MAPS_KEY

                when (screen) {
                    Screen.Home -> HomeScreen(
                        onOpenCmpSample = { screen = Screen.CmpSample },
                        onOpenCoreSample = { screen = Screen.CoreSample },
                    )
                    Screen.CmpSample -> App(onBack = { screen = Screen.Home }, olaMapsKey = apiKey)
                    Screen.CoreSample -> CoreSampleScreen(onBack = { screen = Screen.Home }, olaMapsKey = apiKey)
                }
            }
        }
    }
}

private enum class Screen { Home, CmpSample, CoreSample }
