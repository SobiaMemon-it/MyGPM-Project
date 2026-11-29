package com.example.mygpmadmin.data.repository

import com.example.mygpmadmin.util.UserLocation

/**
 * Acquires the device's current position for use as an attendance geofence centre.
 *
 * Kept as an interface so the attendance ViewModel can be unit tested without a
 * real [android.location.LocationManager].
 */
interface LocationSource {
    suspend fun currentLocation(): LocationResult
}

sealed interface LocationResult {
    data class Available(val location: UserLocation) : LocationResult
    data object PermissionDenied : LocationResult
    data object ProviderDisabled : LocationResult
    data class Unavailable(val message: String) : LocationResult
}

object AttendanceRepositoryFactory {
    fun create(): AttendanceRepository = SupabaseAttendanceRepository()
}