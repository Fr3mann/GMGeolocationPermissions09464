package ru.gr09462.geolocationpermissions09_46x.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

private const val LOCATION_TIMEOUT_MS = 10_000L

enum class LocationError {
    PERMISSION_DENIED,
    PROVIDERS_DISABLED,
    TIMEOUT,
    UNAVAILABLE,
}

sealed interface DeviceLocationResult {
    data class Success(val lat: Double, val lon: Double) : DeviceLocationResult
    data class Failure(val error: LocationError) : DeviceLocationResult
}

class LocationTracker(context: Context) {
    private val appContext = context.applicationContext
    private val locationManager = appContext.getSystemService(LocationManager::class.java)

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): DeviceLocationResult {
        if (!hasLocationPermission()) {
            return DeviceLocationResult.Failure(LocationError.PERMISSION_DENIED)
        }

        val enabledProviders = enabledProviders()
        if (enabledProviders.isEmpty()) {
            return DeviceLocationResult.Failure(LocationError.PROVIDERS_DISABLED)
        }

        val lastKnown = enabledProviders.mapNotNull { provider ->
            try {
                locationManager.getLastKnownLocation(provider)
            } catch (_: SecurityException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
        }.maxByOrNull { location -> location.time }

        if (lastKnown != null) {
            return DeviceLocationResult.Success(lastKnown.latitude, lastKnown.longitude)
        }

        return requestSingleFreshLocation(enabledProviders.first())
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleFreshLocation(provider: String): DeviceLocationResult =
        try {
            val location = withTimeoutOrNull(LOCATION_TIMEOUT_MS.milliseconds) {
                callbackFlow {
                    val listener = LocationListener { location -> trySend(location) }
                    locationManager.requestLocationUpdates(
                        provider,
                        0L,
                        0f,
                        listener,
                        Looper.getMainLooper(),
                    )
                    awaitClose {
                        locationManager.removeUpdates(listener)
                    }
                }.first()
            }

            if (location == null) {
                DeviceLocationResult.Failure(LocationError.TIMEOUT)
            } else {
                DeviceLocationResult.Success(location.latitude, location.longitude)
            }
        } catch (_: SecurityException) {
            DeviceLocationResult.Failure(LocationError.PERMISSION_DENIED)
        } catch (_: IllegalArgumentException) {
            DeviceLocationResult.Failure(LocationError.UNAVAILABLE)
        } catch (_: NoSuchElementException) {
            DeviceLocationResult.Failure(LocationError.UNAVAILABLE)
        }

    private fun hasLocationPermission(): Boolean =
        listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ).any { permission ->
            ContextCompat.checkSelfPermission(appContext, permission) ==
                PackageManager.PERMISSION_GRANTED
        }

    private fun enabledProviders(): List<String> {
        val preferred = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
        )
        val available = try {
            locationManager.getProviders(true)
        } catch (_: SecurityException) {
            emptyList()
        }

        return (preferred + available).distinct().filter { provider ->
            try {
                locationManager.isProviderEnabled(provider)
            } catch (_: IllegalArgumentException) {
                false
            } catch (_: SecurityException) {
                false
            }
        }
    }
}
