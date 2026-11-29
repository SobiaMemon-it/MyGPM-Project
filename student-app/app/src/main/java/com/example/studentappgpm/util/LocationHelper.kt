package com.example.studentappgpm.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.function.Consumer
import kotlin.coroutines.resume

data class UserLocation(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Double? = null
)

sealed class LocationFetchResult {
    data class Success(val location: UserLocation) : LocationFetchResult()
    object PermissionDenied : LocationFetchResult()
    object LocationDisabled : LocationFetchResult()
    data class Error(val message: String) : LocationFetchResult()
}

object LocationHelper {

    fun hasLocationPermission(context: Context): Boolean {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fineGranted || coarseGranted
    }

    fun isLocationEnabled(context: Context): Boolean {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return false
        return locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }

    suspend fun getCurrentLocation(context: Context, timeoutMs: Long = 4000L): LocationFetchResult =
        withContext(Dispatchers.IO) {
            if (!hasLocationPermission(context)) {
                return@withContext LocationFetchResult.PermissionDenied
            }

            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                ?: return@withContext LocationFetchResult.Error("Location service unavailable")

            if (!isLocationEnabled(context)) {
                return@withContext LocationFetchResult.LocationDisabled
            }

            // 1. Try to obtain fastest last known location
            var bestLocation: Location? = null
            val providers = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )

            for (provider in providers) {
                try {
                    if (locationManager.isProviderEnabled(provider)) {
                        val loc = locationManager.getLastKnownLocation(provider)
                        if (loc != null) {
                            if (bestLocation == null || loc.time > bestLocation.time || loc.accuracy < bestLocation.accuracy) {
                                bestLocation = loc
                            }
                        }
                    }
                } catch (_: SecurityException) {
                    return@withContext LocationFetchResult.PermissionDenied
                } catch (_: Exception) {}
            }

            val twoMinutesAgo = System.currentTimeMillis() - 120_000
            if (bestLocation != null && bestLocation.time > twoMinutesAgo && bestLocation.isUsable()) {
                return@withContext LocationFetchResult.Success(bestLocation.toUserLocation())
            }

            var chosen: Location? = withTimeoutOrNull(timeoutMs) {
                requestFreshLocationFix(context, locationManager)
            } ?: bestLocation

            if (chosen != null && !chosen.isUsable()) {
                val retry = withTimeoutOrNull(RETRY_TIMEOUT_MS) {
                    requestFreshLocationFix(context, locationManager)
                }
                chosen = listOfNotNull(retry, chosen)
                    .minByOrNull { it.accuracyOrWorst() } ?: chosen
            }

            chosen?.let { LocationFetchResult.Success(it.toUserLocation()) }
                ?: LocationFetchResult.Error("Could not determine current location. Ensure GPS is enabled.")
        }

    private fun Location.toUserLocation() = UserLocation(
        latitude = latitude,
        longitude = longitude,
        accuracyMeters = if (hasAccuracy()) accuracy.toDouble() else null
    )

    private fun Location.isUsable(): Boolean = hasAccuracy() && accuracy <= PREFERRED_ACCURACY_METERS

    private fun Location.accuracyOrWorst(): Float = if (hasAccuracy()) accuracy else Float.MAX_VALUE

    private suspend fun requestFreshLocationFix(
        context: Context,
        locationManager: LocationManager
    ): Location? = suspendCancellableCoroutine { continuation ->
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val cancellationSignal = CancellationSignal()
                continuation.invokeOnCancellation {
                    cancellationSignal.cancel()
                }

                val provider = if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    LocationManager.GPS_PROVIDER
                } else {
                    LocationManager.NETWORK_PROVIDER
                }

                val executor = ContextCompat.getMainExecutor(context)
                val consumer = Consumer<Location?> { location ->
                    if (continuation.isActive) {
                        continuation.resume(location)
                    }
                }

                locationManager.getCurrentLocation(provider, cancellationSignal, executor, consumer)
            } else {
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        locationManager.removeUpdates(this)
                        if (continuation.isActive) {
                            continuation.resume(location)
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                    override fun onProviderEnabled(provider: String) {}
                    override fun onProviderDisabled(provider: String) {}
                }

                continuation.invokeOnCancellation {
                    try {
                        locationManager.removeUpdates(listener)
                    } catch (_: Exception) {}
                }

                val provider = if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    LocationManager.GPS_PROVIDER
                } else {
                    LocationManager.NETWORK_PROVIDER
                }

                val mainLooper = context.mainLooper
                locationManager.requestSingleUpdate(provider, listener, mainLooper)
            }
        } catch (se: SecurityException) {
            if (continuation.isActive) {
                continuation.resume(null)
            }
        } catch (e: Exception) {
            if (continuation.isActive) {
                continuation.resume(null)
            }
        }
    }

    private const val RETRY_TIMEOUT_MS = 2_000L
    private const val PREFERRED_ACCURACY_METERS = 50.0f
}