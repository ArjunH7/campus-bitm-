package com.example.data.campus

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class GpsStatus {
    IDLE,
    REQUESTING_FIX,
    TRACKING,
    PAUSED,
    PERMISSION_DENIED,
    LOCATION_DISABLED,
    ERROR
}

data class LiveGpsState(
    val status: GpsStatus = GpsStatus.IDLE,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracyMeters: Float? = null,
    val lastFixMillis: Long? = null,
    val errorMessage: String? = null
)

/**
 * Real device GPS location tracker using FusedLocationProviderClient with LocationManager fallback.
 * Strictly uses live device location sensors — NEVER simulates fake GPS movement.
 */
class LiveLocationTracker(private val context: Context) {

    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)
    private val locationManager: LocationManager? =
        context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    private val _state = MutableStateFlow(LiveGpsState())
    val state: StateFlow<LiveGpsState> = _state.asStateFlow()

    private var activeFusedCallback: LocationCallback? = null
    private var activeLegacyListener: LocationListener? = null

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isLocationServiceEnabled(): Boolean {
        val lm = locationManager ?: return false
        return runCatching {
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }.getOrDefault(false)
    }

    fun markPermissionDenied() {
        stopUpdatesInternal()
        _state.update {
            it.copy(
                status = GpsStatus.PERMISSION_DENIED,
                errorMessage = "Location permission was denied. Grant location access in system settings to enable live outdoor GPS navigation."
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun startTracking() {
        if (!hasLocationPermission()) {
            markPermissionDenied()
            return
        }
        if (!isLocationServiceEnabled()) {
            stopUpdatesInternal()
            _state.update {
                it.copy(
                    status = GpsStatus.LOCATION_DISABLED,
                    errorMessage = "Device GPS / Location services are turned off. Please enable Location in Android settings."
                )
            }
            return
        }

        stopUpdatesInternal()
        _state.update {
            it.copy(status = GpsStatus.REQUESTING_FIX, errorMessage = null)
        }

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3_000L)
            .setMinUpdateIntervalMillis(1_500L)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { onRealLocationFix(it) }
            }
        }
        activeFusedCallback = callback

        try {
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
                .addOnFailureListener {
                    startLegacyLocationFallback()
                }
            fusedClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null) onRealLocationFix(loc)
            }
        } catch (e: SecurityException) {
            markPermissionDenied()
        } catch (e: Exception) {
            startLegacyLocationFallback()
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLegacyLocationFallback() {
        val lm = locationManager ?: run {
            _state.update {
                it.copy(status = GpsStatus.ERROR, errorMessage = "Location hardware unavailable on this device.")
            }
            return
        }
        val listener = LocationListener { location -> onRealLocationFix(location) }
        activeLegacyListener = listener
        try {
            val provider = when {
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                else -> null
            }
            if (provider == null) {
                _state.update {
                    it.copy(
                        status = GpsStatus.LOCATION_DISABLED,
                        errorMessage = "Enable GPS or Network Location to use live outdoor tracking."
                    )
                }
                return
            }
            lm.requestLocationUpdates(provider, 3_000L, 2f, listener, Looper.getMainLooper())
            lm.getLastKnownLocation(provider)?.let { onRealLocationFix(it) }
        } catch (e: SecurityException) {
            markPermissionDenied()
        } catch (e: Exception) {
            _state.update {
                it.copy(
                    status = GpsStatus.ERROR,
                    errorMessage = e.localizedMessage ?: "Unable to read GPS signal."
                )
            }
        }
    }

    fun pauseTracking() {
        stopUpdatesInternal()
        _state.update {
            if (it.status == GpsStatus.TRACKING || it.status == GpsStatus.REQUESTING_FIX) {
                it.copy(status = GpsStatus.PAUSED, errorMessage = null)
            } else it
        }
    }

    fun stopTracking() {
        stopUpdatesInternal()
        _state.value = LiveGpsState(status = GpsStatus.IDLE)
    }

    private fun onRealLocationFix(location: Location) {
        _state.update {
            it.copy(
                status = GpsStatus.TRACKING,
                latitude = location.latitude,
                longitude = location.longitude,
                accuracyMeters = if (location.hasAccuracy()) location.accuracy else null,
                lastFixMillis = System.currentTimeMillis(),
                errorMessage = null
            )
        }
    }

    private fun stopUpdatesInternal() {
        activeFusedCallback?.let { cb ->
            runCatching { fusedClient.removeLocationUpdates(cb) }
        }
        activeFusedCallback = null
        activeLegacyListener?.let { listener ->
            runCatching { locationManager?.removeUpdates(listener) }
        }
        activeLegacyListener = null
    }
}
