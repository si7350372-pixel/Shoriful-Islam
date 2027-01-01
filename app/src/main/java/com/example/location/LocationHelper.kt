package com.example.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.os.Build
import com.example.data.BangladeshGeoData
import com.example.model.GeoPointBd
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

data class DetectedLocationResult(
    val point: GeoPointBd,
    val division: String,
    val district: String,
    val upazila: String,
    val label: String
)

class LocationHelper(context: Context) {
    private val appContext = context.applicationContext
    private val fusedClient = LocationServices.getFusedLocationProviderClient(appContext)

    @SuppressLint("MissingPermission")
    suspend fun detectCurrentLocation(): Result<DetectedLocationResult> = withContext(Dispatchers.IO) {
        try {
            val tokenSource = CancellationTokenSource()
            val location = fusedClient.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                tokenSource.token
            ).await() ?: fusedClient.lastLocation.await()
                ?: return@withContext Result.failure(
                    IllegalStateException("GPS location is currently unavailable. Please choose your area manually.")
                )

            val lat = location.latitude
            val lng = location.longitude
            val nearest = BangladeshGeoData.resolveNearestArea(lat, lng)
            val geoLabel = reverseGeocodeLabel(lat, lng)

            Result.success(
                DetectedLocationResult(
                    point = GeoPointBd(lat, lng),
                    division = nearest.first.nameEn,
                    district = nearest.second.nameEn,
                    upazila = nearest.third.nameEn,
                    label = geoLabel ?: "${nearest.third.nameEn}, ${nearest.second.nameEn}"
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun reverseGeocodeLabel(lat: Double, lng: Double): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(appContext, Locale.getDefault())
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(lat, lng, 1) { list ->
                        val addr = list.firstOrNull()
                        val text = listOfNotNull(addr?.subLocality, addr?.locality, addr?.subAdminArea)
                            .distinct().take(2).joinToString(", ")
                        cont.resume(text.ifBlank { null })
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                val addr = geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()
                listOfNotNull(addr?.subLocality, addr?.locality, addr?.subAdminArea)
                    .distinct().take(2).joinToString(", ").ifBlank { null }
            }
        } catch (_: Exception) {
            null
        }
    }
}
