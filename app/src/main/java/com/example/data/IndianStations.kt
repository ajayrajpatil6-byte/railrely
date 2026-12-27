package com.example.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.math.roundToInt

data class IndianStation(
    val code: String,
    val name: String,
    val latitude: Double,
    val longitude: Double
)

data class NearestStationResult(
    val station: IndianStation,
    val distanceKm: Int
)

sealed interface LocationLookupResult {
    data class Success(val result: NearestStationResult) : LocationLookupResult
    data object PermissionDenied : LocationLookupResult
    data object LocationDisabled : LocationLookupResult
    data object Unavailable : LocationLookupResult
}

object IndianStations {
    val all: List<IndianStation> = listOf(
        // Karnataka major stations
        IndianStation("SBC", "KSR Bengaluru", 12.9781, 77.5697),
        IndianStation("YPR", "Yesvantpur Jn", 13.0238, 77.5504),
        IndianStation("SMVB", "SMVT Bengaluru", 13.0012, 77.6388),
        IndianStation("MYS", "Mysuru Jn", 12.3168, 76.6458),
        IndianStation("MYA", "Mandya", 12.5218, 76.8951),
        IndianStation("TK", "Tumakuru", 13.3409, 77.1010),
        IndianStation("HAS", "Hassan", 13.0072, 76.1028),
        IndianStation("DVG", "Davangere", 14.4644, 75.9218),
        IndianStation("UBL", "SSS Hubballi", 15.3452, 75.1460),
        IndianStation("DWR", "Dharwad", 15.4589, 75.0078),
        IndianStation("BGM", "Belagavi", 15.8497, 74.4977),
        IndianStation("BGK", "Bagalkot", 16.1691, 75.6615),
        IndianStation("BJP", "Vijayapura", 16.8302, 75.7100),
        IndianStation("KLBG", "Kalaburagi", 17.3193, 76.8170),
        IndianStation("RC", "Raichur", 16.2076, 77.3463),
        IndianStation("BAY", "Ballari", 15.1394, 76.9214),
        IndianStation("HPT", "Hosapete", 15.2689, 76.3909),
        IndianStation("GDG", "Gadag", 15.4319, 75.6355),
        IndianStation("SMET", "Shivamogga Town", 13.9299, 75.5681),
        IndianStation("MAJN", "Mangaluru Jn", 12.8673, 74.8832),
        IndianStation("UD", "Udupi", 13.3340, 74.7634),
        IndianStation("KAWR", "Karwar", 14.8135, 74.1297),
        // Connected major Indian stations
        IndianStation("PVR", "Pandharpur", 17.6745, 75.3248),
        IndianStation("SUR", "Solapur", 17.6599, 75.9064),
        IndianStation("PUNE", "Pune Jn", 18.5289, 73.8744),
        IndianStation("CSMT", "Mumbai CSMT", 18.9398, 72.8355),
        IndianStation("DR", "Mumbai Dadar", 19.0178, 72.8432),
        IndianStation("MMCT", "Mumbai Central", 18.9712, 72.8194),
        IndianStation("MAS", "Chennai Central", 13.0827, 80.2755),
        IndianStation("NDLS", "New Delhi", 28.6429, 77.2191),
        IndianStation("NZM", "H Nizamuddin", 28.5877, 77.2508),
        IndianStation("HWH", "Howrah Jn", 22.5839, 88.3426)
    )

    fun hasCoarseLocationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun findNearest(latitude: Double, longitude: Double): NearestStationResult {
        val distanceBuffer = FloatArray(1)
        var bestStation = all.first()
        var bestMeters = Float.MAX_VALUE
        for (station in all) {
            Location.distanceBetween(
                latitude,
                longitude,
                station.latitude,
                station.longitude,
                distanceBuffer
            )
            if (distanceBuffer[0] < bestMeters) {
                bestMeters = distanceBuffer[0]
                bestStation = station
            }
        }
        return NearestStationResult(
            station = bestStation,
            distanceKm = (bestMeters / 1000f).roundToInt().coerceAtLeast(1)
        )
    }

    suspend fun findNearestStation(context: Context): LocationLookupResult {
        if (!hasCoarseLocationPermission(context)) {
            return LocationLookupResult.PermissionDenied
        }
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return LocationLookupResult.Unavailable

        if (!LocationManagerCompat.isLocationEnabled(locationManager)) {
            return LocationLookupResult.LocationDisabled
        }

        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }

        val lastKnown = providers.mapNotNull { provider ->
            runCatching {
                if (locationManager.isProviderEnabled(provider)) {
                    locationManager.getLastKnownLocation(provider)
                } else {
                    null
                }
            }.getOrNull()
        }.maxByOrNull { it.time }

        if (lastKnown != null) {
            return LocationLookupResult.Success(findNearest(lastKnown.latitude, lastKnown.longitude))
        }

        val activeProvider = providers.firstOrNull { provider ->
            runCatching { locationManager.isProviderEnabled(provider) }.getOrDefault(false)
        } ?: return LocationLookupResult.Unavailable

        val freshLocation = withTimeoutOrNull(8_000L) {
            suspendCancellableCoroutine<Location?> { continuation ->
                val cancellationSignal = CancellationSignal()
                continuation.invokeOnCancellation { cancellationSignal.cancel() }
                try {
                    LocationManagerCompat.getCurrentLocation(
                        locationManager,
                        activeProvider,
                        cancellationSignal,
                        ContextCompat.getMainExecutor(context)
                    ) { location ->
                        if (continuation.isActive) {
                            continuation.resume(location)
                        }
                    }
                } catch (_: SecurityException) {
                    if (continuation.isActive) continuation.resume(null)
                } catch (_: IllegalArgumentException) {
                    if (continuation.isActive) continuation.resume(null)
                }
            }
        } ?: return LocationLookupResult.Unavailable

        return LocationLookupResult.Success(
            findNearest(freshLocation.latitude, freshLocation.longitude)
        )
    }
}
