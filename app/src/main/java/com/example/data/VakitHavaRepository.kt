package com.example.data

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.example.BuildConfig
import com.example.domain.CityCatalog
import com.example.domain.DailyInsights
import com.example.domain.GitHubReleaseInfo
import com.example.domain.GitHubUpdateChecker
import com.example.domain.PrayerCalculator
import com.example.domain.QuranCatalog
import com.example.model.AirQualityData
import com.example.model.AppLanguage
import com.example.model.AppUpdateSettings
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
import com.example.model.QuranAyah
import com.example.model.QuranBookmark
import com.example.model.QuranSurahContent
import com.example.model.WeatherCondition
import com.example.model.WeatherData
import com.example.model.WidgetSettings
import com.example.notifications.VakitNotificationHelper
import com.example.update.AppUpdateCheckWorker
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
import retrofit2.HttpException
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

  private val alQuranApi: AlQuranApi = Retrofit.Builder()
    .baseUrl("https://api.alquran.cloud/")
    .client(okHttp)
    .addConverterFactory(MoshiConverterFactory.create(moshi))
    .build()
    .create(AlQuranApi::class.java)

  private val githubReleaseApi: GitHubReleaseApi = Retrofit.Builder()
    .baseUrl("https://api.github.com/")
    .client(okHttp)
    .addConverterFactory(MoshiConverterFactory.create(moshi))
    .build()
    .create(GitHubReleaseApi::class.java)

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
    val appUpdateSettings = storage.getAppUpdateSettings()
    val performanceMode = storage.getPerformanceMode()
    val appLanguage = storage.getAppLanguage()
    val zikirState = storage.getZikirState()
    val prayerTracker = normalizeTrackerForToday(storage.getPrayerTracker())
    val quranProgress = storage.getQuranProgress()
    val perm = locationProvider.hasLocationPermission()

    val cacheMatchesActive = cached != null &&
      cached.location.cityName.equals(savedLocation.cityName, ignoreCase = true)

    if (cacheMatchesActive && cached != null) {
      _dashboard.update {
        it.copy(
          location = savedLocation,
          savedLocations = savedLocations,
          method = CalculationMethod.fromApiId(cached.methodId),
          weather = cached.weather,
          prayers = cached.prayers,
          tomorrowImsak = cached.tomorrowImsak,
          hijriDate = cached.hijriDate,
          qiblaBearingDeg = cached.qiblaBearingDeg,
          notificationSettings = notifSettings,
          widgetSettings = widgetSettings,
          appUpdateSettings = appUpdateSettings,
          performanceMode = performanceMode,
          language = appLanguage,
          zikirState = zikirState,
          prayerTracker = prayerTracker,
          quranProgress = quranProgress,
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
          appUpdateSettings = appUpdateSettings,
          performanceMode = performanceMode,
          language = appLanguage,
          zikirState = zikirState,
          prayerTracker = prayerTracker,
          quranProgress = quranProgress,
          hasLocationPermission = perm,
        )
      }
    }

    refresh(forceGps = savedLocation.isAutoGps && perm)
    if (appUpdateSettings.autoCheckEnabled) {
      val minIntervalMs = appUpdateSettings.checkIntervalHours.coerceIn(6, 72) * 3_600_000L
      val elapsed = System.currentTimeMillis() - appUpdateSettings.lastCheckedAtMillis
      if (elapsed >= minIntervalMs) {
        scope.launch { checkForAppUpdate(manual = false) }
      }
    }
  }

  suspend fun refresh(forceGps: Boolean = _dashboard.value.location.isAutoGps): Boolean {
    val hasPerm = locationProvider.hasLocationPermission()
    _dashboard.update { it.copy(isLoading = true, errorMessage = null, hasLocationPermission = hasPerm) }

    val lang = storage.getAppLanguage()
    val storedLocation = storage.getLocation()
    var locationWarning: String? = null
    val activeLocation = if (forceGps) {
      when (val gpsResult = locationProvider.fetchCurrentLocationResult(fallbackExisting = storedLocation, language = lang)) {
        is LocationFetchResult.Success -> {
          val gpsLoc = gpsResult.location
          storage.saveLocation(gpsLoc)
          val currentSaved = _dashboard.value.savedLocations
          val updatedSaved = (listOf(gpsLoc) + currentSaved.filterNot {
            it.isAutoGps || it.cityName.equals(gpsLoc.cityName, ignoreCase = true)
          }).take(8)
          storage.saveSavedLocations(updatedSaved)
          _dashboard.update { it.copy(savedLocations = updatedSaved) }
          gpsLoc
        }
        LocationFetchResult.LocationDisabled -> {
          locationWarning = lang.pick(
            "Cihaz konum servisi (GPS) kapalı. Konumu açın veya şehir arayın.",
            "Device location service (GPS) is off. Turn on location or search for a city.",
          )
          storedLocation
        }
        LocationFetchResult.Unavailable -> {
          locationWarning = lang.pick(
            "GPS sinyali alınamadı. Mevcut konum korunuyor; açık alanda tekrar deneyebilirsiniz.",
            "Could not obtain a GPS signal. Keeping current location; try again outdoors.",
          )
          storedLocation
        }
        LocationFetchResult.PermissionDenied -> storedLocation
      }
    } else {
      storedLocation
    }

    val method = storage.getMethod()
    val qibla = PrayerCalculator.computeQiblaBearing(activeLocation.latitude, activeLocation.longitude)

    return try {
      coroutineScope {
        val weatherDeferred = async {
          runCatching { fetchWeather(activeLocation.latitude, activeLocation.longitude, lang) }.getOrNull()
        }
        val prayerDeferred = async {
          runCatching { fetchPrayers(activeLocation.latitude, activeLocation.longitude, method, lang) }.getOrNull()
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

        val errorMsg = locationWarning ?: if (fetchedWeather == null) {
          lang.pick(
            "Hava durumu güncellenemedi. Çevrimdışı veriler gösteriliyor.",
            "Could not update weather. Showing offline data.",
          )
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
            language = lang,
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
            language = lang,
            latitude = activeLocation.latitude,
            longitude = activeLocation.longitude,
            method = method,
            hijriDate = hijri,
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
          errorMessage = lang.pick(
            "Bağlantı hatası: ${e.localizedMessage ?: "Bilinmeyen hata"}",
            "Connection error: ${e.localizedMessage ?: "Unknown error"}",
          ),
          hasLocationPermission = hasPerm,
        )
      }
      false
    }
  }

  suspend fun useGpsLocation() {
    val hasPerm = locationProvider.hasLocationPermission()
    if (!hasPerm) return
    refresh(forceGps = true)
  }

  fun clearError() {
    _dashboard.update { it.copy(errorMessage = null) }
  }

  suspend fun selectCity(city: CitySearchResult, addToFavorites: Boolean = true) {
    val newLocation = LocationState(
      latitude = city.latitude,
      longitude = city.longitude,
      cityName = city.name,
      countryName = city.country,
      isAutoGps = false,
    )
    val method = _dashboard.value.method
    val localPrayers = PrayerCalculator.calculateLocalDayPrayers(newLocation.latitude, newLocation.longitude, method)
    val qibla = PrayerCalculator.computeQiblaBearing(newLocation.latitude, newLocation.longitude)
    storage.saveLocation(newLocation)
    if (addToFavorites) {
      val existing = _dashboard.value.savedLocations
        .filterNot { it.cityName.equals(newLocation.cityName, ignoreCase = true) && !it.isAutoGps }
      val updated = (existing + newLocation)
        .distinctBy { "${it.cityName.lowercase()}_${it.isAutoGps}" }
        .take(8)
      storage.saveSavedLocations(updated)
      _dashboard.update {
        it.copy(
          location = newLocation,
          savedLocations = updated,
          prayers = localPrayers,
          qiblaBearingDeg = qibla,
          nearbyMosques = emptyList(),
          errorMessage = null,
        )
      }
    } else {
      _dashboard.update {
        it.copy(
          location = newLocation,
          prayers = localPrayers,
          qiblaBearingDeg = qibla,
          nearbyMosques = emptyList(),
          errorMessage = null,
        )
      }
    }
    refresh(forceGps = false)
  }

  suspend fun switchToSavedLocation(location: LocationState) {
    val method = _dashboard.value.method
    val localPrayers = PrayerCalculator.calculateLocalDayPrayers(location.latitude, location.longitude, method)
    val qibla = PrayerCalculator.computeQiblaBearing(location.latitude, location.longitude)
    storage.saveLocation(location)
    _dashboard.update {
      it.copy(
        location = location,
        prayers = localPrayers,
        qiblaBearingDeg = qibla,
        nearbyMosques = emptyList(),
        errorMessage = null,
      )
    }
    refresh(forceGps = location.isAutoGps)
  }

  suspend fun toggleCurrentLocationFavorite() {
    val cur = _dashboard.value.location
    val currentList = _dashboard.value.savedLocations
    val exists = currentList.any {
      it.cityName.equals(cur.cityName, ignoreCase = true) && it.isAutoGps == cur.isAutoGps
    }
    val updated = if (exists && currentList.size > 1) {
      currentList.filterNot {
        it.cityName.equals(cur.cityName, ignoreCase = true) && it.isAutoGps == cur.isAutoGps
      }
    } else if (!exists) {
      (currentList + cur).distinctBy { "${it.cityName.lowercase()}_${it.isAutoGps}" }.take(8)
    } else {
      currentList
    }
    storage.saveSavedLocations(updated)
    _dashboard.update { it.copy(savedLocations = updated) }
  }

  suspend fun removeSavedLocation(location: LocationState) {
    val currentActive = _dashboard.value.location
    val updated = _dashboard.value.savedLocations.filterNot {
      it.cityName.equals(location.cityName, ignoreCase = true) && it.isAutoGps == location.isAutoGps
    }
    storage.saveSavedLocations(updated)

    val deletedActive = currentActive.cityName.equals(location.cityName, ignoreCase = true) &&
      currentActive.isAutoGps == location.isAutoGps

    if (deletedActive) {
      val fallback = updated.firstOrNull() ?: initialLoc.copy(isAutoGps = locationProvider.hasLocationPermission())
      storage.saveLocation(fallback)
      val method = _dashboard.value.method
      val localPrayers = PrayerCalculator.calculateLocalDayPrayers(fallback.latitude, fallback.longitude, method)
      val qibla = PrayerCalculator.computeQiblaBearing(fallback.latitude, fallback.longitude)
      _dashboard.update {
        it.copy(
          location = fallback,
          savedLocations = updated,
          prayers = localPrayers,
          qiblaBearingDeg = qibla,
          nearbyMosques = emptyList(),
        )
      }
      refresh(forceGps = fallback.isAutoGps && locationProvider.hasLocationPermission())
    } else {
      _dashboard.update { it.copy(savedLocations = updated) }
    }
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
      language = d.language,
    )
    VakitNotificationHelper.scheduleNextRamadanIftarAlert(
      context = context,
      latitude = d.location.latitude,
      longitude = d.location.longitude,
      method = d.method,
      todayPrayers = d.prayers,
      todayHijriDate = d.hijriDate,
      settings = settings,
      cityName = d.location.cityName,
      language = d.language,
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

  suspend fun updateAppLanguage(language: AppLanguage) {
    storage.saveAppLanguage(language)
    _dashboard.update { it.copy(language = language) }
    runCatching { VakitNotificationHelper.ensureChannels(context, language) }
    refresh(forceGps = false)
  }

  suspend fun updateAppUpdateSettings(settings: AppUpdateSettings) {
    val normalizedUrl = if (settings.repoUrl.isBlank()) {
      ""
    } else {
      GitHubUpdateChecker.normalizeRepoUrl(settings.repoUrl)
    }
    val previous = storage.getAppUpdateSettings()
    val urlChanged = !previous.repoUrl.equals(normalizedUrl, ignoreCase = true)
    val sanitized = if (urlChanged) {
      settings.copy(
        repoUrl = normalizedUrl,
        lastCheckedAtMillis = 0L,
        latestKnownTag = "",
        latestKnownTitle = "",
        latestKnownReleaseUrl = "",
        latestKnownNotes = "",
        latestKnownPublishedAt = "",
        latestKnownApkName = "",
        latestKnownApkUrl = "",
        notifiedTag = "",
      )
    } else {
      settings.copy(repoUrl = normalizedUrl)
    }
    storage.saveAppUpdateSettings(sanitized)
    _dashboard.update { it.copy(appUpdateSettings = sanitized) }
    runCatching {
      AppUpdateCheckWorker.schedulePeriodic(
        context = context,
        enabled = sanitized.autoCheckEnabled,
        repoConfigured = GitHubUpdateChecker.parseRepoRef(sanitized.repoUrl) != null,
        intervalHours = sanitized.checkIntervalHours,
        replaceExisting = true,
      )
    }
  }

  suspend fun checkForAppUpdate(
    manual: Boolean,
    overrideRepoUrl: String? = null,
  ): Result<GitHubReleaseInfo> {
    val lang = storage.getAppLanguage()
    val currentSettings = storage.getAppUpdateSettings()
    val rawUrl = overrideRepoUrl?.trim()?.takeIf { it.isNotBlank() }
      ?: currentSettings.repoUrl.trim().ifBlank { GitHubUpdateChecker.DEFAULT_REPO_URL }
    val repoRef = GitHubUpdateChecker.parseRepoRef(rawUrl)
      ?: return Result.failure(
        IllegalArgumentException(
          lang.pick(
            "Güncelleme kaynağı şu anda yapılandırılamadı.",
            "Update source could not be configured right now.",
          )
        )
      )

    if (overrideRepoUrl != null && !currentSettings.repoUrl.equals(repoRef.webUrl, ignoreCase = true)) {
      updateAppUpdateSettings(currentSettings.copy(repoUrl = repoRef.webUrl))
    }

    val latestSettings = storage.getAppUpdateSettings()
    return runCatching {
      val dto = githubReleaseApi.getLatestRelease(
        owner = repoRef.owner,
        repo = repoRef.repo,
      )
      if (dto.draft) {
        throw IllegalStateException(
          lang.pick(
            "Bu depoda henüz yayınlanmış kararlı sürüm (Release) yok.",
            "No published stable release found in this repository yet.",
          )
        )
      }
      val release = GitHubUpdateChecker.mapReleaseDto(
        dto = dto,
        repoRef = repoRef,
        currentVersion = BuildConfig.VERSION_NAME,
      )
      val now = System.currentTimeMillis()
      val shouldNotify = release.isNewerThanCurrent && release.tagName != latestSettings.notifiedTag

      val updated = latestSettings.copy(
        repoUrl = repoRef.webUrl,
        lastCheckedAtMillis = now,
        latestKnownTag = release.tagName,
        latestKnownTitle = release.title,
        latestKnownReleaseUrl = release.releaseUrl,
        latestKnownNotes = release.notes,
        latestKnownPublishedAt = release.publishedAt,
        latestKnownApkName = release.apkAssetName,
        latestKnownApkUrl = release.apkDownloadUrl,
        notifiedTag = if (shouldNotify) release.tagName else latestSettings.notifiedTag,
      )
      storage.saveAppUpdateSettings(updated)
      _dashboard.update { it.copy(appUpdateSettings = updated) }

      if (shouldNotify && !manual) {
        VakitNotificationHelper.showAppUpdateNotification(
          context = context,
          tagName = release.tagName,
          notes = release.notes,
          language = lang,
        )
      }
      release
    }.recoverCatching { err ->
      val message = when (err) {
        is HttpException -> when (err.code()) {
          404 -> lang.pick(
            "Şu an yayınlanmış yeni bir sürüm bulunamadı.",
            "No published release is available yet.",
          )
          403 -> lang.pick(
            "İstek sınırına ulaşıldı. Daha sonra tekrar deneyin.",
            "Request limit reached. Please try again later.",
          )
          else -> lang.pick(
            "Güncelleme sunucusu bağlantı hatası (HTTP ${err.code()}).",
            "Update server connection error (HTTP ${err.code()}).",
          )
        }
        is IllegalArgumentException, is IllegalStateException -> err.message ?: lang.pick(
          "Güncelleme kontrolü başarısız oldu.",
          "Update check failed.",
        )
        else -> lang.pick(
          "Güncelleme kontrol edilemedi. İnternet bağlantınızı kontrol edin.",
          "Could not check for updates. Check your internet connection.",
        )
      }
      throw IllegalStateException(message, err)
    }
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

  suspend fun loadQuranSurah(surahNumber: Int): Result<QuranSurahContent> {
    val safeNumber = surahNumber.coerceIn(1, 114)
    storage.getCachedQuranSurah(safeNumber)?.let { cached ->
      return Result.success(cached)
    }

    return try {
      val resp = alQuranApi.getSurahWithTranslations(safeNumber)
      val arabicDto = resp.data.firstOrNull { it.edition?.identifier == "quran-uthmani" }
        ?: resp.data.getOrNull(0)
        ?: throw IllegalStateException("Missing Arabic edition")
      val trDto = resp.data.firstOrNull { it.edition?.identifier == "tr.diyanet" }
        ?: resp.data.getOrNull(1)
      val enDto = resp.data.firstOrNull { it.edition?.identifier == "en.sahih" }
        ?: resp.data.getOrNull(2)

      val trByNumber = trDto?.ayahs?.associateBy { it.numberInSurah }.orEmpty()
      val enByNumber = enDto?.ayahs?.associateBy { it.numberInSurah }.orEmpty()

      val bismillahPrefix = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
      val ayahs = arabicDto.ayahs.map { ar ->
        val rawArabic = ar.text.trim()
        val cleanArabic = if (safeNumber != 1 && safeNumber != 9 && ar.numberInSurah == 1 && rawArabic.startsWith(bismillahPrefix)) {
          rawArabic.removePrefix(bismillahPrefix).trim().ifBlank { rawArabic }
        } else {
          rawArabic
        }
        QuranAyah(
          numberInSurah = ar.numberInSurah,
          arabicText = cleanArabic,
          translationTr = trByNumber[ar.numberInSurah]?.text?.trim().orEmpty(),
          translationEn = enByNumber[ar.numberInSurah]?.text?.trim().orEmpty(),
          juz = ar.juz,
          page = ar.page,
        )
      }
      if (ayahs.isEmpty()) throw IllegalStateException("Empty surah ayahs")
      val content = QuranSurahContent(
        surahNumber = safeNumber,
        ayahs = ayahs,
        isFromCache = false,
      )
      storage.saveCachedQuranSurah(content)
      Result.success(content)
    } catch (e: Exception) {
      val fallback = QuranCatalog.offlineSurahOrNull(safeNumber)
      if (fallback != null) {
        Result.success(fallback)
      } else {
        Result.failure(e)
      }
    }
  }

  suspend fun recordQuranSurahVisited(surahNumber: Int) {
    val cur = _dashboard.value.quranProgress
    val updatedRecent = (listOf(surahNumber) + cur.recentSurahs.filterNot { it == surahNumber }).take(8)
    if (updatedRecent == cur.recentSurahs) return
    val updated = cur.copy(recentSurahs = updatedRecent)
    storage.saveQuranProgress(updated)
    _dashboard.update { it.copy(quranProgress = updated) }
  }

  suspend fun markQuranLastRead(
    surahNumber: Int,
    ayahNumber: Int,
    juz: Int = QuranCatalog.findSurah(surahNumber)?.startJuz ?: 1,
    page: Int = 1,
  ) {
    val meta = QuranCatalog.findSurah(surahNumber)
    val cur = _dashboard.value.quranProgress
    val updatedRecent = (listOf(surahNumber) + cur.recentSurahs.filterNot { it == surahNumber }).take(8)
    val updated = cur.copy(
      lastSurahNumber = surahNumber,
      lastAyahNumber = ayahNumber,
      lastSurahNameTr = meta?.nameTr ?: cur.lastSurahNameTr,
      lastSurahNameEn = meta?.nameEn ?: cur.lastSurahNameEn,
      lastJuz = juz,
      lastPage = page,
      updatedAtMillis = System.currentTimeMillis(),
      recentSurahs = updatedRecent,
    )
    storage.saveQuranProgress(updated)
    _dashboard.update { it.copy(quranProgress = updated) }
  }

  suspend fun toggleQuranBookmark(
    surahNumber: Int,
    ayahNumber: Int,
    excerpt: String,
  ): Boolean {
    val meta = QuranCatalog.findSurah(surahNumber)
    val cur = _dashboard.value.quranProgress
    val exists = cur.bookmarks.any { it.surahNumber == surahNumber && it.ayahNumber == ayahNumber }
    val updatedBookmarks = if (exists) {
      cur.bookmarks.filterNot { it.surahNumber == surahNumber && it.ayahNumber == ayahNumber }
    } else {
      val newItem = QuranBookmark(
        surahNumber = surahNumber,
        ayahNumber = ayahNumber,
        surahNameTr = meta?.nameTr ?: "Sure $surahNumber",
        surahNameEn = meta?.nameEn ?: "Surah $surahNumber",
        excerpt = excerpt.take(120),
        savedAtMillis = System.currentTimeMillis(),
      )
      (listOf(newItem) + cur.bookmarks).take(40)
    }
    val updated = cur.copy(bookmarks = updatedBookmarks)
    storage.saveQuranProgress(updated)
    _dashboard.update { it.copy(quranProgress = updated) }
    return !exists
  }

  suspend fun removeQuranBookmark(surahNumber: Int, ayahNumber: Int) {
    val cur = _dashboard.value.quranProgress
    val updatedBookmarks = cur.bookmarks.filterNot {
      it.surahNumber == surahNumber && it.ayahNumber == ayahNumber
    }
    val updated = cur.copy(bookmarks = updatedBookmarks)
    storage.saveQuranProgress(updated)
    _dashboard.update { it.copy(quranProgress = updated) }
  }

  suspend fun updateQuranReaderSettings(
    arabicFontSizeSp: Int? = null,
    mealFontSizeSp: Int? = null,
    pageMode: Boolean? = null,
    showArabic: Boolean? = null,
    showTranslation: Boolean? = null,
  ) {
    val cur = _dashboard.value.quranProgress
    val updated = cur.copy(
      arabicFontSizeSp = (arabicFontSizeSp ?: cur.arabicFontSizeSp).coerceIn(18, 40),
      mealFontSizeSp = (mealFontSizeSp ?: cur.mealFontSizeSp).coerceIn(12, 24),
      pageMode = pageMode ?: cur.pageMode,
      showArabic = showArabic ?: cur.showArabic,
      showTranslation = showTranslation ?: cur.showTranslation,
    )
    storage.saveQuranProgress(updated)
    _dashboard.update { it.copy(quranProgress = updated) }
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
        val fallbackMosque = _dashboard.value.language.pick("Cami / Mescid", "Mosque / Masjid")
        val name = el.tags?.get("name")?.takeIf { it.isNotBlank() } ?: fallbackMosque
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
    val trimmed = query.trim()
    if (trimmed.length < 2) return emptyList()
    val langCode = _dashboard.value.language.code
    val apiResults = runCatching {
      val first = geocodingApi.searchCities(trimmed, language = langCode).results.orEmpty()
      val resolved = if (first.isNotEmpty()) {
        first
      } else {
        val ascii = CityCatalog.normalizeTurkishAscii(trimmed)
        if (ascii != trimmed.lowercase(Locale("tr", "TR"))) {
          geocodingApi.searchCities(ascii, language = langCode).results.orEmpty()
        } else {
          emptyList()
        }
      }
      resolved.map { dto ->
        CitySearchResult(
          name = dto.name,
          country = dto.country,
          admin1 = dto.admin1,
          latitude = dto.latitude,
          longitude = dto.longitude,
        )
      }
    }.getOrDefault(emptyList())

    return if (apiResults.isNotEmpty()) {
      apiResults
    } else {
      CityCatalog.searchFallback(trimmed)
    }
  }

  private suspend fun fetchWeather(
    lat: Double,
    lon: Double,
    language: AppLanguage = AppLanguage.TURKISH,
  ): WeatherData = coroutineScope {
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
    val hourFmt = SimpleDateFormat("HH:mm", language.locale).apply {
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
    val dayNameFmt = SimpleDateFormat("EEE", language.locale).apply {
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
          0 -> language.pick("Bugün", "Today")
          1 -> language.pick("Yarın", "Tomorrow")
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
    language: AppLanguage = AppLanguage.TURKISH,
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
      val monthName = PrayerCalculator.hijriMonthName(hijri.month?.number ?: 0, language)
        .ifBlank { hijri.month?.en.orEmpty() }
      "${hijri.day} $monthName ${hijri.year}".trim()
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
