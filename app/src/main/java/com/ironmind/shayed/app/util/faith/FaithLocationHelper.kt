package com.ironmind.shayed.app.util.faith

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.time.ZoneId
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToInt

sealed class LocationFixResult {
    data class Success(
        val roundedLat: Double,
        val roundedLng: Double,
        val nearestPlace: GeoPlace,
        val timeZoneId: String
    ) : LocationFixResult()

    object PermissionDenied : LocationFixResult()
    object LocationDisabled : LocationFixResult()
    object TimeoutOrNoSignal : LocationFixResult()
    data class Error(val message: String) : LocationFixResult()
}

object FaithLocationHelper {

    private const val TIMEOUT_MILLIS = 15_000L

    /**
     * Checks if approximate location permission (ACCESS_COARSE_LOCATION) is granted.
     */
    fun hasCoarseLocationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Checks if location services (GPS or Network) are enabled on the device.
     */
    fun isLocationEnabled(context: Context): Boolean {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return false
        return LocationManagerCompat.isLocationEnabled(locationManager)
    }

    /**
     * Requests ONE approximate foreground location fix using FusedLocationProviderClient.
     * Uses PRIORITY_BALANCED_POWER_ACCURACY.
     * Falls back to lastLocation if getCurrentLocation times out or returns null.
     * Coordinates are rounded to 2 decimals (~1 km) before returning.
     * Zero Geocoder or network lookup; resolves nearest place offline from bundled list.
     */
    @SuppressLint("MissingPermission")
    suspend fun getOneTimeApproximateFix(context: Context): LocationFixResult {
        if (!hasCoarseLocationPermission(context)) {
            return LocationFixResult.PermissionDenied
        }

        if (!isLocationEnabled(context)) {
            return LocationFixResult.LocationDisabled
        }

        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        val cancellationTokenSource = CancellationTokenSource()

        val location: Location? = try {
            withTimeoutOrNull(TIMEOUT_MILLIS) {
                // Try getCurrentLocation first with balanced power accuracy
                try {
                    val current = fusedClient.getCurrentLocation(
                        Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                        cancellationTokenSource.token
                    ).awaitTask()
                    current ?: fusedClient.lastLocation.awaitTask()
                } catch (e: Exception) {
                    // Fallback to lastLocation if getCurrentLocation fails
                    try {
                        fusedClient.lastLocation.awaitTask()
                    } catch (lastEx: Exception) {
                        null
                    }
                }
            }
        } catch (e: Exception) {
            null
        } finally {
            cancellationTokenSource.cancel()
        }

        if (location == null) {
            return LocationFixResult.TimeoutOrNoSignal
        }

        // Round coordinates to 2 decimals (~1 km) for privacy
        val roundedLat = (location.latitude * 100.0).roundToInt() / 100.0
        val roundedLng = (location.longitude * 100.0).roundToInt() / 100.0

        // Determine device system time zone
        val timeZoneId = try {
            ZoneId.systemDefault().id
        } catch (e: Exception) {
            "Asia/Dhaka"
        }

        // Offline resolution to the nearest bundled place
        val nearest = BundledPlaces.findNearestPlace(roundedLat, roundedLng)

        return LocationFixResult.Success(
            roundedLat = roundedLat,
            roundedLng = roundedLng,
            nearestPlace = nearest,
            timeZoneId = timeZoneId
        )
    }
}

/**
 * Extension to await Google Tasks in standard Kotlin coroutines with cancellation support.
 */
private suspend fun <T> Task<T>.awaitTask(): T? = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { result ->
        continuation.resume(result)
    }
    addOnFailureListener { exception ->
        continuation.resumeWithException(exception)
    }
    addOnCanceledListener {
        continuation.cancel()
    }
}
