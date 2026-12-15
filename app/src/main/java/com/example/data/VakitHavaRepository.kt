package com.example.data

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.example.domain.DailyInsights
import com.example.domain.PrayerCalculator
import com.example.model.AirQualityData
import com.example.model.CachedSnapshot
import com.example.model.CalculationMethod
import com.example.model.CitySearchResult
import com.example.model.DailyForecast
import com.example.model.DashboardData
import com.example.model.HourlyForecast
import com.example.model.LocationState
import com.example.model.NearbyMosque
import com.example.model.NotificationSettings
import com.example.model.PrayerName
import com.example.model.PrayerTimeEntry
import com.example.model.PrayerTrackerState
import com.example.model.WeatherCondition
import com.example.model.WeatherData
import com.example.model.WidgetSettings
import com.example.notifications.VakitNotificationHelper
import com.example.widget.VakitHavaCompactWidget
import com.example.widget.VakitHavaWidget
import com.example.widget.WidgetSyncWorker
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.SimpleTimeZone
import java.util.TimeZone
import java.util.concurrent.TimeUnit

class VakitHavaRepository(
  private val context: Context,
  private val storage: PreferencesStorage,
  private val locationProvider: LocationProvider,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val okHttp = OkHttpClient.Builder()
    .connectTimeout(12, TimeUnit.SECONDS)
    .readTimeout(12, TimeUnit.SECONDS)
    .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
    .build()

  private val forecastApi: OpenMeteoForecastApi = Retrofit.Builder()
    .baseUrl("https://api.open-meteo.com/")
    .client(okHttp)
    .addConverterFactory(MoshiConverterFactory.create(moshi))
    .build()
    .create(OpenMeteoForecastApi::class.java)

  private val airQualityApi: OpenMeteoAirQualityApi = Retrofit.Builder()
    .baseUrl("https://air-quality-api.open-meteo.com/")
    .client(okHttp)
    .addConverterFactory(MoshiConverterFactory.create(moshi))
    .build()
    .create(OpenMeteoAirQualityApi::class.java)

  private val geocodingApi: OpenMeteoGeocodingApi = Retrofit.Builder()
    .baseUrl("https://geocoding-api.open-meteo.com/")
    .client(okHttp)
    .addConverterFactory(MoshiConverterFactory.create(moshi))
    .build()
    .create(OpenMeteoGeocodingApi::class.java)

  private val alAdhanApi: AlAdhanApi = Retrofit.Builder()
    .baseUrl("https://api.aladhan.com/")
    .client(okHttp)
    .addConverterFactory(MoshiConverterFactory.create(moshi))
    .build()
    .create(AlAdhanApi::class.java)

  private val overpassApi: OverpassMosqueApi = Retrofit.Builder()
    .baseUrl("https://overpass-api.de/")
    .client(okHttp)
    .addConverterFactory(MoshiConverterFactory.create(moshi))
    .build()
    .create(OverpassMosqueApi::class.java)

  private val initialLoc = LocationState(
    latitude = PreferencesStorage.DEFAULT_LAT,
    longitude = PreferencesStorage.DEFAULT_LON,
    cityName = PreferencesStorage.DEFAULT_CITY,
    countryName = PreferencesStorage.DEFAULT_COUNTRY,
    isAutoGps = true,
  )

  private val _dashboard = MutableStateFlow(
    DashboardData(
      location = initialLoc,
      method = CalculationMethod.DIYANET,
      weather = null,
      prayers = PrayerCalculator.calculateLocalDayPrayers(
        initialLoc.latitude,
        initialLoc.longitude,
        CalculationMethod.DIYANET,
      ),
      tomorrowImsak = PrayerCalculator.calculateLocalDayPrayers(
        initialLoc.latitude,
        initialLoc.longitude,
        CalculationMethod.DIYANET,
        dayOffset = 1,
      ).firstOrNull(),
      hijriDate = "",
      qiblaBearingDeg = PrayerCalculator.computeQiblaBearing(initialLoc.latitude, initialLoc.longitude),
      isLoading = true,
      hasLocationPermission = locationProvider.hasLocationPermission(),
    )
  )
  val dashboard: StateFlow<DashboardData> = _dashboard.asStateFlow()

  init {
    scope.launch {
      loadInitialFromCacheAndRefresh()
    }
  }

  private suspend fun loadInitialFromCacheAndRefresh() {
    val cached = storage.getCachedSnapshot()
    val savedLocation = storage.getLocation()
    val savedLocations = storage.getSavedLocations().ifEmpty { listOf(savedLocation) }
    val savedMethod = storage.getMethod()
    val notifSettings = storage.getNotificationSettings()
    val widgetSettings = storage.getWidgetSettings()
    val performanceMode = storage.getPerformanceMode()
    val zikirState = storage.getZikirState()
    val prayerTracker = normalizeTrackerForToday(storage.getPrayerTracker())
    val perm = locationProvider.hasLocationPermission()

    if (cached != null) {
      _dashboard.update {
        it.copy(
          location = cached.location,
          savedLocations = savedLocations,
          method = CalculationMethod.fromApiId(cached.methodId),
          weather = cached.weather,
          prayers = cached.prayers,
          tomorrowImsak = cached.tomorrowImsak,
          hijriDate = cached.hijriDate,
          qiblaBearingDeg = cached.qiblaBearingDeg,
          notificationSettings = notifSettings,
          widgetSettings = widgetSettings,
          performanceMode = performanceMode,
          zikirState = zikirState,
          prayerTracker = prayerTracker,
          hasLocationPermission = perm,
        )
      }
    } else {
      val localPrayers = PrayerCalculator.calculateLocalDayPrayers(
        savedLocation.latitude,
        savedLocation.longitude,
        savedMethod,
      )
      val tomorrow = PrayerCalculator.calculateLocalDayPrayers(
        savedLocation.latitude,
        savedLocation.longitude,
        savedMethod,
        dayOffset = 1,
      ).firstOrNull()
      _dashboard.update {
        it.copy(
          location = savedLocation,
          savedLocations = savedLocations,
          method = savedMethod,
          prayers = localPrayers,
          tomorrowImsak = tomorrow,
          qiblaBearingDeg = PrayerCalculator.computeQiblaBearing(savedLocation.latitude, savedLocation.longitude),
          notificationSettings = notifSettings,
          widgetSettings = widgetSettings,
          performanceMode = performanceMode,
          zikirState = zikirState,
          prayerTracker = prayerTracker,
          hasLocationPermission = perm,
        )
      }
    }

    refresh(forceGps = savedLocation.isAutoGps && perm)
  }

  suspend fun refresh(forceGps: Boolean = _dashboard.value.location.isAutoGps): Boolean {
    val hasPerm = locationProvider.hasLocationPermission()
    _dashboard.update { it.copy(isLoading = true, errorMessage = null, hasLocationPermission = hasPerm) }

    val activeLocation = if (forceGps && hasPerm) {
      locationProvider.getCurrentLocationState()?.also { gpsLoc ->
        storage.saveLocation(gpsLoc)
      } ?: storage.getLocation()
    } else {
      storage.getLocation()
    }

    val method = storage.getMethod()
    val qibla = PrayerCalculator.computeQiblaBearing(activeLocation.latitude, activeLocation.longitude)

    return try {
      coroutineScope {
        val weatherDeferred = async {
          runCatching { fetchWeather(activeLocation.latitude, activeLocation.longitude) }.getOrNull()
        }
        val prayerDeferred = async {
          runCatching { fetchPrayers(activeLocation.latitude, activeLocation.longitude, method) }.getOrNull()
        }

        val fetchedWeather = weatherDeferred.await()
        val fetchedPrayer = prayerDeferred.await()

        val finalPrayers = fetchedPrayer?.first ?: PrayerCalculator.calculateLocalDayPrayers(
          activeLocation.latitude,
          activeLocation.longitude,
          method,
        )
        val tomorrowImsak = PrayerCalculator.calculateLocalDayPrayers(
          activeLocation.latitude,
          activeLocation.longitude,
          method,
          dayOffset = 1,
        ).firstOrNull()
        val hijri = fetchedPrayer?.second ?: _dashboard.value.hijriDate
        val finalWeather = fetchedWeather ?: _dashboard.value.weather

        val errorMsg = if (fetchedWeather == null) {
          "Hava durumu güncellenemedi. Çevrimdışı veriler gösteriliyor."
        } else null

        _dashboard.update {
          it.copy(
            location = activeLocation,
            method = method,
            weather = finalWeather,
            prayers = finalPrayers,
            tomorrowImsak = tomorrowImsak,
            hijriDate = hijri,
            qiblaBearingDeg = qibla,
            isLoading = false,
            errorMessage = errorMsg,
            hasLocationPermission = hasPerm,
          )
        }

        if (finalWeather != null) {
          storage.saveSnapshot(
            CachedSnapshot(
              location = activeLocation,
              methodId = method.apiId,
              weather = finalWeather,
              prayers = finalPrayers,
              tomorrowImsak = tomorrowImsak,
              hijriDate = hijri,
              qiblaBearingDeg = qibla,
            )
          )
        }
        runCatching {
          VakitNotificationHelper.checkAndDispatchPeriodicNotifications(
            context = context,
            storage = storage,
            weather = finalWeather,
            prayers = finalPrayers,
            tomorrowImsak = tomorrowImsak,
            cityName = activeLocation.cityName,
          )
        }
        runCatching { VakitHavaWidget().updateAll(context) }
        runCatching { VakitHavaCompactWidget().updateAll(context) }
        fetchedWeather != null
      }
    } catch (e: Exception) {
      val fallbackPrayers = PrayerCalculator.calculateLocalDayPrayers(
        activeLocation.latitude,
        activeLocation.longitude,
        method,
      )
      _dashboard.update {
        it.copy(
          location = activeLocation,
          prayers = fallbackPrayers,
          qiblaBearingDeg = qibla,
          isLoading = false,
          errorMessage = "Bağlantı hatası: ${e.localizedMessage ?: "Bilinmeyen hata"}",
          hasLocationPermission = hasPerm,
        )
      }
      false
    }
  }

  suspend fun useGpsLocation() {
    val hasPerm = locationProvider.hasLocationPermission()
    if (!hasPerm) return
    val current = _dashboard.value.location.copy(isAutoGps = true)
    storage.saveLocation(current)
    refresh(forceGps = true)
  }

  suspend fun selectCity(city: CitySearchResult, addToFavorites: Boolean = true) {
    val newLocation = LocationState(
      latitude = city.latitude,
      longitude = city.longitude,
      cityName = city.name,
      countryName = city.country,
      isAutoGps = false,
    )
    storage.saveLocation(newLocation)
    if (addToFavorites) {
      val updated = (_dashboard.value.savedLocations + newLocation)
        .distinctBy { it.cityName.lowercase() }
        .take(8)
      storage.saveSavedLocations(updated)
      _dashboard.update { it.copy(savedLocations = updated, nearbyMosques = emptyList()) }
    } else {
      _dashboard.update { it.copy(nearbyMosques = emptyList()) }
    }
    refresh(forceGps = false)
  }

  suspend fun switchToSavedLocation(location: LocationState) {
    storage.saveLocation(location)
    _dashboard.update { it.copy(nearbyMosques = emptyList()) }
    refresh(forceGps = location.isAutoGps)
  }

  suspend fun toggleCurrentLocationFavorite() {
    val cur = _dashboard.value.location
    val currentList = _dashboard.value.savedLocations
    val exists = currentList.any { it.cityName.equals(cur.cityName, ignoreCase = true) }
    val updated = if (exists && currentList.size > 1) {
      currentList.filterNot { it.cityName.equals(cur.cityName, ignoreCase = true) }
    } else if (!exists) {
      (currentList + cur).distinctBy { it.cityName.lowercase() }.take(8)
    } else {
      currentList
    }
    storage.saveSavedLocations(updated)
    _dashboard.update { it.copy(savedLocations = updated) }
  }

  suspend fun removeSavedLocation(location: LocationState) {
    val updated = _dashboard.value.savedLocations
      .filterNot { it.cityName.equals(location.cityName, ignoreCase = true) }
    storage.saveSavedLocations(updated)
    _dashboard.update { it.copy(savedLocations = updated) }
  }

  suspend fun setCalculationMethod(method: CalculationMethod) {
    storage.saveMethod(method)
    refresh(forceGps = false)
  }

  suspend fun updateNotificationSettings(settings: NotificationSettings) {
    storage.saveNotificationSettings(settings)
    _dashboard.update { it.copy(notificationSettings = settings) }
    val d = _dashboard.value
    VakitNotificationHelper.scheduleNextPrayerAlert(
      context = context,
      prayers = d.prayers,
      tomorrowImsak = d.tomorrowImsak,
      settings = settings,
      cityName = d.location.cityName,
    )
  }

  suspend fun updateWidgetSettings(settings: WidgetSettings) {
    val previousInterval = _dashboard.value.widgetSettings.autoRefreshMinutes
    storage.saveWidgetSettings(settings)
    _dashboard.update { it.copy(widgetSettings = settings) }
    if (settings.autoRefreshMinutes != previousInterval) {
      runCatching {
        WidgetSyncWorker.schedulePeriodic(
          context = context,
          intervalMinutes = settings.autoRefreshMinutes,
          replaceExisting = true,
        )
      }
    }
    runCatching { VakitHavaWidget().updateAll(context) }
    runCatching { VakitHavaCompactWidget().updateAll(context) }
  }

  suspend fun updatePerformanceMode(enabled: Boolean) {
    storage.savePerformanceMode(enabled)
    _dashboard.update { it.copy(performanceMode = enabled) }
    runCatching { VakitHavaWidget().updateAll(context) }
    runCatching { VakitHavaCompactWidget().updateAll(context) }
  }

  suspend fun incrementZikir() {
    val cur = _dashboard.value.zikirState
    val nextCount = if (cur.count >= cur.target) 1 else cur.count + 1
    val updated = cur.copy(count = nextCount)
    storage.saveZikirState(updated)
    _dashboard.update { it.copy(zikirState = updated) }
  }

  suspend fun resetZikir() {
    val updated = _dashboard.value.zikirState.copy(count = 0)
    storage.saveZikirState(updated)
    _dashboard.update { it.copy(zikirState = updated) }
  }

  suspend fun selectZikirPhrase(phrase: String, target: Int) {
    val updated = _dashboard.value.zikirState.copy(phrase = phrase, target = target, count = 0)
    storage.saveZikirState(updated)
    _dashboard.update { it.copy(zikirState = updated) }
  }

  private fun todayIsoString(): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return fmt.format(Calendar.getInstance().time)
  }

  private fun normalizeTrackerForToday(state: PrayerTrackerState): PrayerTrackerState {
    val today = todayIsoString()
    if (state.dateIso == today) return state
    val mergedHistory = state.weeklyHistory.toMutableMap()
    if (state.dateIso.isNotBlank()) {
      mergedHistory[state.dateIso] = state.completedPrayers.size
    }
    val trimmed = mergedHistory.entries
      .sortedBy { it.key }
      .takeLast(14)
      .associate { it.key to it.value }
    return state.copy(
      dateIso = today,
      completedPrayers = emptyList(),
      weeklyHistory = trimmed,
    )
  }

  suspend fun togglePrayerCompleted(prayerName: PrayerName) {
    if (prayerName == PrayerName.GUNES) return
    val today = todayIsoString()
    val current = normalizeTrackerForToday(_dashboard.value.prayerTracker)
    val key = prayerName.name
    val updatedList = if (current.completedPrayers.contains(key)) {
      current.completedPrayers - key
    } else {
      current.completedPrayers + key
    }
    val goalTarget = current.dailyGoal.coerceIn(1, 5)
    val allDone = updatedList.size >= goalTarget
    val newStreak = if (allDone && current.lastFullDayIso != today) current.streakDays + 1 else current.streakDays
    val newLastFull = if (allDone) today else current.lastFullDayIso
    val updatedHistory = current.weeklyHistory.toMutableMap().apply {
      put(today, updatedList.size)
    }.entries.sortedBy { it.key }.takeLast(14).associate { it.key to it.value }

    val updated = current.copy(
      dateIso = today,
      completedPrayers = updatedList,
      streakDays = newStreak,
      lastFullDayIso = newLastFull,
      weeklyHistory = updatedHistory,
    )
    storage.savePrayerTracker(updated)
    _dashboard.update { it.copy(prayerTracker = updated) }
  }

  suspend fun updateDailyGoal(goal: Int) {
    val clamped = goal.coerceIn(1, 5)
    val cur = normalizeTrackerForToday(_dashboard.value.prayerTracker)
    val updated = cur.copy(dailyGoal = clamped)
    storage.savePrayerTracker(updated)
    _dashboard.update { it.copy(prayerTracker = updated) }
  }

  suspend fun adjustKaza(prayerKey: String, delta: Int) {
    val cur = normalizeTrackerForToday(_dashboard.value.prayerTracker)
    val updated = when (prayerKey) {
      "SABAH" -> cur.copy(kazaSabah = (cur.kazaSabah + delta).coerceAtLeast(0))
      "OGLE" -> cur.copy(kazaOgle = (cur.kazaOgle + delta).coerceAtLeast(0))
      "IKINDI" -> cur.copy(kazaIkindi = (cur.kazaIkindi + delta).coerceAtLeast(0))
      "AKSAM" -> cur.copy(kazaAksam = (cur.kazaAksam + delta).coerceAtLeast(0))
      "YATSI" -> cur.copy(kazaYatsi = (cur.kazaYatsi + delta).coerceAtLeast(0))
      "VITIR" -> cur.copy(kazaVitir = (cur.kazaVitir + delta).coerceAtLeast(0))
      else -> cur
    }
    storage.savePrayerTracker(updated)
    _dashboard.update { it.copy(prayerTracker = updated) }
  }

  suspend fun fetchNearbyMosques(): List<NearbyMosque> {
    val loc = _dashboard.value.location
    _dashboard.update { it.copy(isLoadingMosques = true) }
    val query = """
      [out:json][timeout:10];
      (
        node["amenity"="place_of_worship"]["religion"="muslim"](around:4500,${loc.latitude},${loc.longitude});
        way["amenity"="place_of_worship"]["religion"="muslim"](around:4500,${loc.latitude},${loc.longitude});
      );
      out center 25;
    """.trimIndent()
    return try {
      val resp = overpassApi.findNearbyMosques(query)
      val mosques = resp.elements.orEmpty().mapNotNull { el ->
        val mLat = el.lat ?: el.center?.lat ?: return@mapNotNull null
        val mLon = el.lon ?: el.center?.lon ?: return@mapNotNull null
        val name = el.tags?.get("name")?.takeIf { it.isNotBlank() } ?: "Cami / Mescid"
        val street = el.tags?.get("addr:street")
        val dist = DailyInsights.haversineMeters(loc.latitude, loc.longitude, mLat, mLon)
        NearbyMosque(
          name = name,
          latitude = mLat,
          longitude = mLon,
          distanceMeters = dist,
          address = street,
        )
      }.sortedBy { it.distanceMeters }.distinctBy { it.name.lowercase() }.take(8)
      _dashboard.update { it.copy(nearbyMosques = mosques, isLoadingMosques = false) }
      mosques
    } catch (_: Exception) {
      _dashboard.update { it.copy(isLoadingMosques = false) }
      _dashboard.value.nearbyMosques
    }
  }

  suspend fun searchCities(query: String): List<CitySearchResult> {
    if (query.trim().length < 2) return emptyList()
    return try {
      val response = geocodingApi.searchCities(query.trim())
      response.results.orEmpty().map { dto ->
        CitySearchResult(
          name = dto.name,
          country = dto.country,
          admin1 = dto.admin1,
          latitude = dto.latitude,
          longitude = dto.longitude,
        )
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  private suspend fun fetchWeather(lat: Double, lon: Double): WeatherData = coroutineScope {
    val forecastDeferred = async { forecastApi.getForecast(latitude = lat, longitude = lon) }
    val aqiDeferred = async {
      runCatching { airQualityApi.getAirQuality(latitude = lat, longitude = lon) }.getOrNull()
    }
    val resp = forecastDeferred.await()
    val aqiResp = aqiDeferred.await()?.current
    val cur = resp.current ?: throw IllegalStateException("Missing current weather")
    val airQuality = aqiResp?.let {
      AirQualityData(
        europeanAqi = it.europeanAqi,
        pm25 = it.pm25,
        pm10 = it.pm10,
      )
    }

    val nowSeconds = System.currentTimeMillis() / 1000L
    val cityTimeZone: TimeZone = resp.utcOffsetSeconds?.let { offsetSec ->
      SimpleTimeZone(offsetSec * 1000, "OpenMeteoCity")
    } ?: TimeZone.getDefault()
    val isoParser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US).apply {
      timeZone = cityTimeZone
    }
    val hourFmt = SimpleDateFormat("HH:mm", Locale("tr", "TR")).apply {
      timeZone = cityTimeZone
    }

    val hourlyDto = resp.hourly
    val hourlyList = mutableListOf<HourlyForecast>()
    if (hourlyDto != null) {
      val count = minOf(hourlyDto.time.size, hourlyDto.temperature2m.size, hourlyDto.weatherCode.size)
      for (i in 0 until count) {
        val date = runCatching { isoParser.parse(hourlyDto.time[i]) }.getOrNull() ?: continue
        val epochSec = date.time / 1000L
        if (epochSec >= nowSeconds && hourlyList.size < 48) {
          hourlyList.add(
            HourlyForecast(
              timeLabel = hourFmt.format(date),
              epochSeconds = epochSec,
              tempC = hourlyDto.temperature2m[i],
              condition = WeatherCondition.fromWmoCode(hourlyDto.weatherCode[i]),
              precipProb = hourlyDto.precipitationProbability.getOrElse(i) { 0 },
              isDay = hourlyDto.isDay.getOrElse(i) { 1 } == 1,
            )
          )
        }
      }
    }

    val dailyDto = resp.daily
    val dailyList = mutableListOf<DailyForecast>()
    val dayParser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
      timeZone = cityTimeZone
    }
    val dayNameFmt = SimpleDateFormat("EEE", Locale("tr", "TR")).apply {
      timeZone = cityTimeZone
    }
    if (dailyDto != null) {
      val count = minOf(
        dailyDto.time.size,
        dailyDto.weatherCode.size,
        dailyDto.temperature2mMax.size,
        dailyDto.temperature2mMin.size,
      )
      for (i in 0 until count) {
        val dateStr = dailyDto.time[i]
        val parsed = runCatching { dayParser.parse(dateStr) }.getOrNull()
        val label = when (i) {
          0 -> "Bugün"
          1 -> "Yarın"
          else -> parsed?.let { dayNameFmt.format(it).replaceFirstChar { ch -> ch.uppercase() } } ?: dateStr
        }
        dailyList.add(
          DailyForecast(
            dateIso = dateStr,
            dayLabel = label,
            condition = WeatherCondition.fromWmoCode(dailyDto.weatherCode[i]),
            minTempC = dailyDto.temperature2mMin[i],
            maxTempC = dailyDto.temperature2mMax[i],
            precipProbMax = dailyDto.precipitationProbabilityMax.getOrElse(i) { 0 },
            uvIndexMax = dailyDto.uvIndexMax.getOrElse(i) { 0.0 },
          )
        )
      }
    }

    WeatherData(
      temperatureC = cur.temperature2m,
      apparentTempC = cur.apparentTemperature,
      humidityPercent = cur.relativeHumidity2m,
      windSpeedKmh = cur.windSpeed10m,
      windDirectionDeg = cur.windDirection10m,
      pressureHpa = cur.surfacePressure.toInt(),
      uvIndexMax = dailyList.firstOrNull()?.uvIndexMax ?: 0.0,
      condition = WeatherCondition.fromWmoCode(cur.weatherCode),
      isDay = cur.isDay == 1,
      hourly = hourlyList,
      daily = dailyList,
      airQuality = airQuality,
      updatedAtMillis = System.currentTimeMillis(),
    )
  }

  private suspend fun fetchPrayers(
    lat: Double,
    lon: Double,
    method: CalculationMethod,
  ): Pair<List<PrayerTimeEntry>, String> {
    val nowSec = System.currentTimeMillis() / 1000L
    val resp = alAdhanApi.getTimings(
      timestampSeconds = nowSec,
      latitude = lat,
      longitude = lon,
      method = method.apiId,
    )
    val timings = resp.data?.timings ?: throw IllegalStateException("Missing timings")
    val tzId = resp.data.meta?.timezone
    val tz = if (!tzId.isNullOrBlank()) TimeZone.getTimeZone(tzId) else TimeZone.getDefault()
    val entries = listOf(
      parsePrayerEntry(PrayerName.IMSAK, timings.fajr, tz),
      parsePrayerEntry(PrayerName.GUNES, timings.sunrise, tz),
      parsePrayerEntry(PrayerName.OGLE, timings.dhuhr, tz),
      parsePrayerEntry(PrayerName.IKINDI, timings.asr, tz),
      parsePrayerEntry(PrayerName.AKSAM, timings.maghrib, tz),
      parsePrayerEntry(PrayerName.YATSI, timings.isha, tz),
    )
    val hijri = resp.data.date?.hijri
    val hijriLabel = if (hijri != null && hijri.day.isNotBlank()) {
      val monthTr = PrayerCalculator.hijriMonthNameTr(hijri.month?.number ?: 0)
        .ifBlank { hijri.month?.en.orEmpty() }
      "${hijri.day} $monthTr ${hijri.year}".trim()
    } else ""
    return entries to hijriLabel
  }

  private fun parsePrayerEntry(
    name: PrayerName,
    rawTime: String,
    tz: TimeZone,
  ): PrayerTimeEntry {
    val clean = rawTime.substringBefore(" ").trim()
    val parts = clean.split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 0
    val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
    val cal = Calendar.getInstance(tz).apply {
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, minute)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    return PrayerTimeEntry(
      name = name,
      labelTr = name.labelTr,
      timeFormatted = String.format(Locale.US, "%02d:%02d", hour, minute),
      epochMillis = cal.timeInMillis,
    )
  }
}
