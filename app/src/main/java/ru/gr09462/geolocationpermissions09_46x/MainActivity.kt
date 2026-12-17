package ru.gr09462.geolocationpermissions09_46x

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import ru.gr09462.geolocationpermissions09_46x.ui.WalksApp
import ru.gr09462.geolocationpermissions09_46x.ui.theme.GeolocationPermissions0946xTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GeolocationPermissions0946xTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    WalksApp()
                }
            }
        }
    }
}
