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
import androidx.core.location.LocationManagerCompat
import com.example.domain.CityCatalog
import com.example.model.AppLanguage
import com.example.model.LocationState
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

sealed interface LocationFetchResult {
  data class Success(val location: LocationState) : LocationFetchResult
  data object PermissionDenied : LocationFetchResult
  data object LocationDisabled : LocationFetchResult
  data object Unavailable : LocationFetchResult
}

class LocationProvider(private val context: Context) {

  private val geoHttpClient = OkHttpClient.Builder()
    .connectTimeout(4, TimeUnit.SECONDS)
    .readTimeout(4, TimeUnit.SECONDS)
    .build()

  fun hasLocationPermission(): Boolean {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
      PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
      PackageManager.PERMISSION_GRANTED
    return fine || coarse
  }

  fun isLocationEnabled(): Boolean {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
    return runCatching { LocationManagerCompat.isLocationEnabled(lm) }.getOrDefault(false)
  }

  @SuppressLint("MissingPermission")
  suspend fun fetchCurrentLocationResult(
    fallbackExisting: LocationState? = null,
    language: AppLanguage = AppLanguage.TURKISH,
  ): LocationFetchResult {
    if (!hasLocationPermission()) return LocationFetchResult.PermissionDenied
    if (!isLocationEnabled()) return LocationFetchResult.LocationDisabled

    val fusedBalanced = withTimeoutOrNull(5000L) {
      fetchFusedLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY)
    }
    val location = fusedBalanced
      ?: withTimeoutOrNull(4500L) {
        fetchFusedLocation(Priority.PRIORITY_HIGH_ACCURACY)
      }
      ?: fetchBestLastKnownFallback()
      ?: return LocationFetchResult.Unavailable

    val (city, country) = reverseGeocode(location.latitude, location.longitude, fallbackExisting, language)
    return LocationFetchResult.Success(
      LocationState(
        latitude = location.latitude,
        longitude = location.longitude,
        cityName = city,
        countryName = country,
        isAutoGps = true,
      )
    )
  }

  suspend fun getCurrentLocationState(): LocationState? =
    (fetchCurrentLocationResult() as? LocationFetchResult.Success)?.location

  @SuppressLint("MissingPermission")
  private suspend fun fetchFusedLocation(priority: Int): Location? =
    suspendCancellableCoroutine { cont ->
      try {
        val client = LocationServices.getFusedLocationProviderClient(context)
        val tokenSource = CancellationTokenSource()
        cont.invokeOnCancellation { tokenSource.cancel() }

        client.getCurrentLocation(priority, tokenSource.token)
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
  private fun fetchBestLastKnownFallback(): Location? {
    return try {
      val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
      val providers = listOf(
        LocationManager.GPS_PROVIDER,
        LocationManager.NETWORK_PROVIDER,
        LocationManager.PASSIVE_PROVIDER,
      )
      val candidates = providers.mapNotNull { provider ->
        runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
      }
      if (candidates.isEmpty()) return null
      // Prefer the newest valid fix; among fixes within 2 minutes of each other, prefer better accuracy
      candidates.maxWithOrNull { a, b ->
        val timeDelta = a.time - b.time
        when {
          kotlin.math.abs(timeDelta) > 120_000L -> timeDelta.compareTo(0L)
          else -> b.accuracy.compareTo(a.accuracy)
        }
      }
    } catch (_: Exception) {
      null
    }
  }

  private suspend fun reverseGeocode(
    lat: Double,
    lon: Double,
    fallbackExisting: LocationState? = null,
    language: AppLanguage = AppLanguage.TURKISH,
  ): Pair<String, String> = withContext(Dispatchers.IO) {
    // 1. Try Android platform Geocoder first
    if (Geocoder.isPresent()) {
      val geocoder = Geocoder(context, language.locale)
      val androidResult = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          withTimeoutOrNull(3500L) {
            suspendCancellableCoroutine<Pair<String, String>?> { cont ->
              geocoder.getFromLocation(lat, lon, 1, object : Geocoder.GeocodeListener {
                override fun onGeocode(addresses: MutableList<Address>) {
                  if (cont.isActive) cont.resume(extractCityAndCountry(addresses.firstOrNull()))
                }

                override fun onError(errorMessage: String?) {
                  if (cont.isActive) cont.resume(null)
                }
              })
            }
          }
        } else {
          @Suppress("DEPRECATION")
          val addresses = geocoder.getFromLocation(lat, lon, 1)
          extractCityAndCountry(addresses?.firstOrNull())
        }
      } catch (_: Exception) {
        null
      }
      if (androidResult != null) return@withContext androidResult
    }

    // 2. Fallback to HTTPS BigDataCloud reverse-geocode (reliable on emulators & non-GMS devices)
    val networkResult = reverseGeocodeViaHttps(lat, lon, language)
    if (networkResult != null) return@withContext networkResult

    // 3. Reuse previous city name if coordinates are within 15 km and name wasn't raw coordinates
    if (fallbackExisting != null &&
      !fallbackExisting.cityName.contains("°") &&
      CityCatalog.distanceKm(lat, lon, fallbackExisting.latitude, fallbackExisting.longitude) <= 15.0
    ) {
      return@withContext fallbackExisting.cityName to fallbackExisting.countryName
    }

    // 4. Nearest known city fallback within 45 km
    CityCatalog.nearestCity(lat, lon, maxDistanceKm = 45.0)?.let { nearest ->
      return@withContext nearest.name to nearest.country
    }

    // 5. Clean coordinate label only as absolute last resort
    String.format(Locale.US, "%.2f°, %.2f°", lat, lon) to language.pick("Konum", "Location")
  }

  private fun reverseGeocodeViaHttps(
    lat: Double,
    lon: Double,
    language: AppLanguage = AppLanguage.TURKISH,
  ): Pair<String, String>? {
    return runCatching {
      val url = String.format(
        Locale.US,
        "https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=%.5f&longitude=%.5f&localityLanguage=%s",
        lat,
        lon,
        language.code,
      )
      val req = Request.Builder().url(url).build()
      geoHttpClient.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return@use null
        val body = resp.body?.string() ?: return@use null
        val json = JSONObject(body)
        val city = listOf(
          json.optString("city"),
          json.optString("locality"),
          json.optString("principalSubdivision"),
        ).firstOrNull { it.isNotBlank() } ?: return@use null
        val country = json.optString("countryName").ifBlank { "" }
        city to country
      }
    }.getOrNull()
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
