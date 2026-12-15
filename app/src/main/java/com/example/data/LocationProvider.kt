package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.model.LocationState
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

class LocationProvider(private val context: Context) {

  fun hasLocationPermission(): Boolean {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
      PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
      PackageManager.PERMISSION_GRANTED
    return fine || coarse
  }

  @SuppressLint("MissingPermission")
  suspend fun getCurrentLocationState(): LocationState? {
    if (!hasLocationPermission()) return null

    val location = withTimeoutOrNull(5000L) {
      fetchFusedLocation()
    } ?: fetchLastKnownFallback() ?: return null

    val (city, country) = reverseGeocode(location.latitude, location.longitude)
    return LocationState(
      latitude = location.latitude,
      longitude = location.longitude,
      cityName = city,
      countryName = country,
      isAutoGps = true,
    )
  }

  @SuppressLint("MissingPermission")
  private suspend fun fetchFusedLocation(): Location? =
    suspendCancellableCoroutine { cont ->
      try {
        val client = LocationServices.getFusedLocationProviderClient(context)
        val tokenSource = CancellationTokenSource()
        cont.invokeOnCancellation { tokenSource.cancel() }

        client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, tokenSource.token)
          .addOnSuccessListener { loc ->
            if (loc != null) {
              if (cont.isActive) cont.resume(loc)
            } else {
              client.lastLocation
                .addOnSuccessListener { last -> if (cont.isActive) cont.resume(last) }
                .addOnFailureListener { if (cont.isActive) cont.resume(null) }
            }
          }
          .addOnFailureListener {
            client.lastLocation
              .addOnSuccessListener { last -> if (cont.isActive) cont.resume(last) }
              .addOnFailureListener { if (cont.isActive) cont.resume(null) }
          }
      } catch (_: Exception) {
        if (cont.isActive) cont.resume(null)
      }
    }

  @SuppressLint("MissingPermission")
  private fun fetchLastKnownFallback(): Location? {
    return try {
      val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
      val providers = listOf(
        LocationManager.GPS_PROVIDER,
        LocationManager.NETWORK_PROVIDER,
        LocationManager.PASSIVE_PROVIDER,
      )
      providers.firstNotNullOfOrNull { provider ->
        runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
      }
    } catch (_: Exception) {
      null
    }
  }

  private suspend fun reverseGeocode(lat: Double, lon: Double): Pair<String, String> =
    withContext(Dispatchers.IO) {
      val fallback = String.format(Locale.US, "%.2f°, %.2f°", lat, lon) to "Konum"
      if (!Geocoder.isPresent()) return@withContext fallback
      val geocoder = Geocoder(context, Locale("tr", "TR"))
      try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          suspendCancellableCoroutine { cont ->
            geocoder.getFromLocation(lat, lon, 1, object : Geocoder.GeocodeListener {
              override fun onGeocode(addresses: MutableList<Address>) {
                val addr = addresses.firstOrNull()
                val result = extractCityAndCountry(addr) ?: fallback
                if (cont.isActive) cont.resume(result)
              }

              override fun onError(errorMessage: String?) {
                if (cont.isActive) cont.resume(fallback)
              }
            })
          }
        } else {
          @Suppress("DEPRECATION")
          val addresses = geocoder.getFromLocation(lat, lon, 1)
          extractCityAndCountry(addresses?.firstOrNull()) ?: fallback
        }
      } catch (_: Exception) {
        fallback
      }
    }

  private fun extractCityAndCountry(addr: Address?): Pair<String, String>? {
    if (addr == null) return null
    val city = listOfNotNull(
      addr.subAdminArea,
      addr.locality,
      addr.adminArea,
    ).firstOrNull { it.isNotBlank() } ?: return null
    val country = addr.countryName?.takeIf { it.isNotBlank() } ?: ""
    return city to country
  }
}
