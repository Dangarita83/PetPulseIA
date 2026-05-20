package com.proyecto.petpulseia.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

data class GeoCoordinates(
    val latitude: Float,
    val longitude: Float,
    val city: String?,
)

object LocationHelper {

    fun hasLocationPermission(context: Context): Boolean {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return fineGranted || coarseGranted
    }

    suspend fun getCurrentLocation(context: Context): GeoCoordinates? = withContext(Dispatchers.IO) {
        if (!hasLocationPermission(context)) return@withContext null
        try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val location = suspendCancellableCoroutine<Location?> { cont ->
                val cancellation = CancellationTokenSource()
                client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancellation.token)
                    .addOnSuccessListener { loc -> cont.resume(loc) }
                    .addOnFailureListener { cont.resume(null) }
                cont.invokeOnCancellation { cancellation.cancel() }
            } ?: return@withContext null

            val lat = location.latitude.toFloat()
            val lon = location.longitude.toFloat()
            GeoCoordinates(
                latitude = lat,
                longitude = lon,
                city = resolveCityName(context, lat, lon),
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun resolveCityName(context: Context, lat: Float, lon: Float): String? {
        if (!Geocoder.isPresent()) return null
        return try {
            val geocoder = Geocoder(context, Locale.getDefault())
            @Suppress("DEPRECATION")
            val addresses = geocoder.getFromLocation(lat.toDouble(), lon.toDouble(), 1)
            addresses?.firstOrNull()?.let { address ->
                address.locality
                    ?: address.subAdminArea
                    ?: address.adminArea
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
