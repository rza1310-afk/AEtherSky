package com.example.sensors

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.example.astronomy.ObserverLocation
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.math.abs

data class PositioningTelemetry(
    val hasFineLocation: Boolean = false,
    val hasCoarseLocation: Boolean = false,
    val activeProviderLabel: String = "Awaiting location permission",
    val accuracyMeters: Float? = null,
    val gnssSatellitesUsed: Int = 0,
    val gnssSatellitesVisible: Int = 0,
    val cellTowerCount: Int = 0,
    val wifiEnabled: Boolean = false,
    val wifiApCount: Int = 0,
    val wifiRttSupported: Boolean = false,
    val bluetoothEnabled: Boolean = false,
    val uwbSupported: Boolean = false,
    val deadReckoningAvailable: Boolean = false,
    val deadReckoningSteps: Int = 0,
    val deadReckoningOffsetMeters: Double = 0.0
)

/**
 * Multi-source hybrid positioning repository fusing:
 * - GPS / GNSS satellites (LocationManager + GnssStatus + FusedLocationProviderClient)
 * - Cell Tower Triangulation (NETWORK_PROVIDER + TelephonyManager cell info)
 * - Wi-Fi Positioning (NETWORK_PROVIDER + WifiManager / Wi-Fi RTT capability)
 * - Bluetooth & Ultra-Wideband (Fused BLE beacons + BluetoothAdapter / FEATURE_UWB check)
 */
class LocationRepository(private val context: Context) {

    private val fusedClient: FusedLocationProviderClient? by lazy {
        runCatching { LocationServices.getFusedLocationProviderClient(context) }.getOrNull()
    }
    private val locationManager: LocationManager? by lazy {
        runCatching {
            context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        }.getOrNull()
    }

    private val _anchorLocation = MutableStateFlow<ObserverLocation?>(null)
    val anchorLocation: StateFlow<ObserverLocation?> = _anchorLocation.asStateFlow()

    private val _telemetry = MutableStateFlow(PositioningTelemetry())
    val telemetry: StateFlow<PositioningTelemetry> = _telemetry.asStateFlow()

    private var isTracking = false

    private val fusedCallback: LocationCallback by lazy {
        object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { handleNewLocation(it, "Hybrid Fusion (GPS/Wi-Fi/Cell/BLE)") }
            }
        }
    }

    private val networkListener: LocationListener by lazy {
        object : LocationListener {
            override fun onLocationChanged(location: Location) {
                handleNewLocation(location, "Wi-Fi & Cell Triangulation")
            }

            @Deprecated("Deprecated in Android API")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
            override fun onProviderEnabled(provider: String) = Unit
            override fun onProviderDisabled(provider: String) = Unit
        }
    }

    private val gpsListener: LocationListener by lazy {
        object : LocationListener {
            override fun onLocationChanged(location: Location) {
                handleNewLocation(location, "GPS / GNSS Satellite")
            }

            @Deprecated("Deprecated in Android API")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
            override fun onProviderEnabled(provider: String) = Unit
            override fun onProviderDisabled(provider: String) = Unit
        }
    }

    private val gnssCallback: GnssStatus.Callback by lazy {
        object : GnssStatus.Callback() {
            override fun onSatelliteStatusChanged(status: GnssStatus) {
                var used = 0
                val total = status.satelliteCount
                for (i in 0 until total) {
                    if (status.usedInFix(i)) used++
                }
                _telemetry.value = _telemetry.value.copy(
                    gnssSatellitesUsed = used,
                    gnssSatellitesVisible = total
                )
            }
        }
    }

    fun hasFineLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasCoarseLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasAnyLocationPermission(): Boolean = hasFineLocationPermission() || hasCoarseLocationPermission()

    @SuppressLint("MissingPermission")
    fun startHybridUpdates() {
        refreshEnvironmentSignals()
        if (!hasAnyLocationPermission()) {
            _telemetry.value = _telemetry.value.copy(
                activeProviderLabel = "Location permission needed"
            )
            return
        }
        if (isTracking) return
        isTracking = true

        // 1. Seed with last known location immediately (Fused, GPS, or Network)
        try {
            fusedClient?.lastLocation?.addOnSuccessListener { loc ->
                if (loc != null && _anchorLocation.value == null) {
                    handleNewLocation(loc, "Hybrid Cached Fix")
                }
            }
        } catch (_: Throwable) {
        }

        val lm = locationManager
        try {
            if (lm?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true) {
                lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)?.let { loc ->
                    if (_anchorLocation.value == null) {
                        handleNewLocation(loc, "Wi-Fi & Cell Triangulation")
                    }
                }
                lm.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    6_000L,
                    5f,
                    networkListener,
                    Looper.getMainLooper()
                )
            }
        } catch (_: Throwable) {
        }

        try {
            if (hasFineLocationPermission() && lm?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true) {
                lm.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    4_000L,
                    3f,
                    gpsListener,
                    Looper.getMainLooper()
                )
                lm.registerGnssStatusCallback(gnssCallback, android.os.Handler(Looper.getMainLooper()))
            }
        } catch (_: Throwable) {
        }

        // 2. High-accuracy Google Play Services FusedLocationProvider (GPS + Wi-Fi + Cell + BLE)
        try {
            val priority = if (hasFineLocationPermission()) {
                Priority.PRIORITY_HIGH_ACCURACY
            } else {
                Priority.PRIORITY_BALANCED_POWER_ACCURACY
            }
            val request = LocationRequest.Builder(priority, 5_000L)
                .setMinUpdateIntervalMillis(2_500L)
                .build()
            fusedClient?.requestLocationUpdates(request, fusedCallback, Looper.getMainLooper())
        } catch (_: Throwable) {
        }
    }

    fun stopHybridUpdates() {
        if (!isTracking) return
        isTracking = false
        try {
            fusedClient?.removeLocationUpdates(fusedCallback)
        } catch (_: Throwable) {
        }
        try {
            locationManager?.removeUpdates(networkListener)
            locationManager?.removeUpdates(gpsListener)
            locationManager?.unregisterGnssStatusCallback(gnssCallback)
        } catch (_: Throwable) {
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchImmediateStandingLocation(): ObserverLocation? {
        refreshEnvironmentSignals()
        if (!hasAnyLocationPermission()) return null
        val client = fusedClient ?: return _anchorLocation.value
        val priority = if (hasFineLocationPermission()) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }
        return suspendCancellableCoroutine { cont ->
            try {
                client.getCurrentLocation(priority, null)
                    .addOnSuccessListener { location ->
                        if (location != null) {
                            val label = if (hasFineLocationPermission()) {
                                "Standing Site (Hybrid Fix)"
                            } else {
                                "Standing Site (Network/Cell)"
                            }
                            handleNewLocation(location, label)
                            cont.resume(_anchorLocation.value)
                        } else {
                            cont.resume(_anchorLocation.value)
                        }
                    }
                    .addOnFailureListener {
                        cont.resume(_anchorLocation.value)
                    }
            } catch (_: Throwable) {
                cont.resume(null)
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshEnvironmentSignals() {
        try {
            val fine = hasFineLocationPermission()
            val coarse = hasCoarseLocationPermission()
            val pm = context.packageManager

            // Cell Tower Triangulation signal check
            val cellCount = if (fine) {
                try {
                    val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
                    tm?.allCellInfo?.size ?: 0
                } catch (_: Throwable) {
                    0
                }
            } else {
                0
            }

            // Wi-Fi Positioning & Wi-Fi RTT check
            var wifiOn = false
            var wifiAps = 0
            try {
                val appCtx = context.applicationContext ?: context
                val wm = appCtx.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                wifiOn = wm?.isWifiEnabled == true
                if (fine && wifiOn) {
                    @Suppress("DEPRECATION")
                    wifiAps = wm?.scanResults?.size ?: 0
                }
            } catch (_: Throwable) {
            }
            val wifiRtt = try {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                    pm.hasSystemFeature(PackageManager.FEATURE_WIFI_RTT)
            } catch (_: Throwable) {
                false
            }

            // Bluetooth & UWB hardware check
            val btEnabled = try {
                val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
                bm?.adapter?.isEnabled == true
            } catch (_: Throwable) {
                false
            }
            val uwbSupported = try {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    pm.hasSystemFeature("android.hardware.uwb")
            } catch (_: Throwable) {
                false
            }

            _telemetry.value = _telemetry.value.copy(
                hasFineLocation = fine,
                hasCoarseLocation = coarse,
                cellTowerCount = cellCount,
                wifiEnabled = wifiOn,
                wifiApCount = wifiAps,
                wifiRttSupported = wifiRtt,
                bluetoothEnabled = btEnabled,
                uwbSupported = uwbSupported
            )
        } catch (_: Throwable) {
        }
    }

    private fun handleNewLocation(location: Location, sourceLabel: String) {
        refreshEnvironmentSignals()
        val observer = formatObserverLocation(
            latDeg = location.latitude,
            lonDeg = location.longitude,
            prefix = "Standing Here"
        )
        _anchorLocation.value = observer
        _telemetry.value = _telemetry.value.copy(
            activeProviderLabel = sourceLabel,
            accuracyMeters = if (location.hasAccuracy()) location.accuracy else null
        )
    }

    companion object {
        fun formatObserverLocation(latDeg: Double, lonDeg: Double, prefix: String): ObserverLocation {
            val latLabel = "%.3f°%s".format(abs(latDeg), if (latDeg >= 0) "N" else "S")
            val lonLabel = "%.3f°%s".format(abs(lonDeg), if (lonDeg >= 0) "E" else "W")
            return ObserverLocation(
                id = "standing",
                name = "$prefix • $latLabel, $lonLabel",
                latitudeDeg = latDeg,
                longitudeDeg = lonDeg,
                isGps = true
            )
        }
    }
}
