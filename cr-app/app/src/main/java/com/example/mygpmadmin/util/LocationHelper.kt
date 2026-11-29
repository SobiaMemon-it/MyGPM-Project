package com.example.mygpmadmin.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import com.example.mygpmadmin.data.repository.LocationResult
import com.example.mygpmadmin.data.repository.LocationSource
import kotlinx.coroutines.CancellableContinuation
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

/** LocationManager-based position lookup, without pulling in Play Services. */
object LocationHelper {

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fine || coarse
    }

    fun isLocationEnabled(context: Context): Boolean {
        val manager = locationManager(context) ?: return false
        return manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }

    suspend fun fetch(context: Context, timeoutMs: Long = 8_000L): LocationResult =
        withContext(Dispatchers.IO) {
            if (!hasLocationPermission(context)) {
                return@withContext LocationResult.PermissionDenied
            }

            val manager = locationManager(context)
                ?: return@withContext LocationResult.Unavailable("Location service unavailable")

            if (!isLocationEnabled(context)) {
                return@withContext LocationResult.ProviderDisabled
            }

        val best = freshestLastKnown(manager)

        val recent = System.currentTimeMillis() - MAX_LAST_KNOWN_AGE_MS
        if (best != null && best.time > recent && best.isUsable()) {
            return@withContext LocationResult.Available(best.toUserLocation())
        }

        var chosen = withTimeoutOrNull(timeoutMs) { requestFreshFix(manager, context) } ?: best

        if (chosen != null && !chosen.isUsable()) {
            val retry = withTimeoutOrNull(RETRY_TIMEOUT_MS) { requestFreshFix(manager, context) }
            chosen = listOfNotNull(retry, chosen).minByOrNull { it.accuracyOrWorst() } ?: chosen
        }

        if (chosen != null) {
            LocationResult.Available(chosen.toUserLocation())
        } else {
            LocationResult.Unavailable(
                "Could not determine your location. Turn on GPS and try again."
            )
        }
    }

    private fun locationManager(context: Context): LocationManager? =
        context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    private fun freshestLastKnown(manager: LocationManager): Location? {
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )

        var best: Location? = null
        for (provider in providers) {
            val candidate = try {
                if (!manager.isProviderEnabled(provider)) continue
                manager.getLastKnownLocation(provider)
            } catch (se: SecurityException) {
                throw se
            } catch (_: Exception) {
                null
            } ?: continue

            val incumbent = best
            if (incumbent == null ||
                candidate.time > incumbent.time ||
                (candidate.hasAccuracy() && candidate.accuracy < incumbent.accuracy)
            ) {
                best = candidate
            }
        }
        return best
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestFreshFix(
        manager: LocationManager,
        context: Context
    ): Location? = suspendCancellableCoroutine { continuation ->
        try {
            val provider = primaryProvider(manager)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val signal = CancellationSignal()
                continuation.invokeOnCancellation { signal.cancel() }
                manager.getCurrentLocation(
                    provider,
                    signal,
                    ContextCompat.getMainExecutor(context),
                    Consumer { location -> continuation.resumeIfActive(location) }
                )
            } else {
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        manager.removeUpdates(this)
                        continuation.resumeIfActive(location)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                    override fun onProviderEnabled(provider: String) {}
                    override fun onProviderDisabled(provider: String) {}
                }
                continuation.invokeOnCancellation {
                    runCatching { manager.removeUpdates(listener) }
                }
                manager.requestSingleUpdate(provider, listener, context.mainLooper)
            }
        } catch (se: SecurityException) {
            continuation.resumeIfActive(null)
        } catch (_: Exception) {
            continuation.resumeIfActive(null)
        }
    }

    private fun primaryProvider(manager: LocationManager): String = when {
        manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
        manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
        else -> LocationManager.PASSIVE_PROVIDER
    }

    private fun Location.toUserLocation() = UserLocation(
        latitude = latitude,
        longitude = longitude,
        accuracyMeters = if (hasAccuracy()) accuracy.toDouble() else null
    )

    private fun Location.isUsable(): Boolean = hasAccuracy() && accuracy <= PREFERRED_ACCURACY_METERS

    private fun Location.accuracyOrWorst(): Float = if (hasAccuracy()) accuracy else Float.MAX_VALUE

    private fun CancellableContinuation<Location?>.resumeIfActive(value: Location?) {
        if (isActive) resume(value)
    }

    private const val MAX_LAST_KNOWN_AGE_MS = 120_000L
    private const val RETRY_TIMEOUT_MS = 4_000L
    private const val PREFERRED_ACCURACY_METERS = 50.0f
}

/** Binds a [Context] to [LocationHelper] so the ViewModel can stay platform-free. */
class AndroidLocationSource(
    private val context: Context
) : LocationSource {
    override suspend fun currentLocation(): LocationResult = LocationHelper.fetch(context)
}