package com.example.gpic.service

import android.annotation.SuppressLint
import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import android.os.Looper
import com.example.gpic.model.LocationState
import com.example.gpic.utils.PermissionHelper
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Bound service that retrieves the device's current GPS coordinates using
 * [FusedLocationProviderClient] while the camera screen is active and exposes
 * them through [locationState].
 */
class LocationService : Service() {

    inner class LocalBinder : Binder() {
        fun getService(): LocationService = this@LocationService
    }

    private val binder = LocalBinder()

    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private val _locationState = MutableStateFlow<LocationState>(LocationState.Loading)
    val locationState: StateFlow<LocationState> = _locationState.asStateFlow()

    private var isRequestingUpdates = false

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val location = result.lastLocation ?: return
            _locationState.value = LocationState.Available(
                lat = location.latitude,
                lng = location.longitude,
                accuracy = location.accuracy,
                time = location.time
            )
        }
    }

    override fun onCreate() {
        super.onCreate()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
    }

    override fun onBind(intent: Intent?): IBinder {
        startLocationUpdates()
        return binder
    }

    override fun onRebind(intent: Intent?) {
        super.onRebind(intent)
        startLocationUpdates()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        stopLocationUpdates()
        return true
    }

    override fun onDestroy() {
        stopLocationUpdates()
        super.onDestroy()
    }

    @SuppressLint("MissingPermission")
    fun startLocationUpdates() {
        if (!PermissionHelper.hasLocationPermission(this)) {
            _locationState.value = LocationState.Unavailable("Location permission not granted")
            return
        }
        if (isRequestingUpdates) return

        _locationState.value = LocationState.Loading

        fusedLocationClient.lastLocation
            .addOnSuccessListener { location ->
                if (location != null && _locationState.value is LocationState.Loading) {
                    _locationState.value = LocationState.Available(
                        lat = location.latitude,
                        lng = location.longitude,
                        accuracy = location.accuracy,
                        time = location.time
                    )
                }
            }

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, UPDATE_INTERVAL_MS)
            .setMinUpdateIntervalMillis(MIN_UPDATE_INTERVAL_MS)
            .build()

        fusedLocationClient.requestLocationUpdates(
            request,
            locationCallback,
            Looper.getMainLooper()
        )
        isRequestingUpdates = true
    }

    private fun stopLocationUpdates() {
        if (!isRequestingUpdates) return
        fusedLocationClient.removeLocationUpdates(locationCallback)
        isRequestingUpdates = false
    }

    companion object {
        private const val UPDATE_INTERVAL_MS = 5_000L
        private const val MIN_UPDATE_INTERVAL_MS = 2_000L
    }
}
