package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.AppUpdateSettings
import com.example.model.CachedSnapshot
import com.example.model.CalculationMethod
import com.example.model.LocationState
import com.example.model.NotificationSettings
import com.example.model.PrayerTrackerState
import com.example.model.QuranReadingProgress
import com.example.model.QuranSurahContent
import com.example.model.WidgetSettings
import com.example.model.ZikirState
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.File

private val Context.vakitDataStore: DataStore<Preferences> by preferencesDataStore(name = "vakit_hava_prefs")

class PreferencesStorage(private val context: Context) {

  private val moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val snapshotAdapter = moshi.adapter(CachedSnapshot::class.java)
  private val locationListType = Types.newParameterizedType(List::class.java, LocationState::class.java)
  private val locationListAdapter = moshi.adapter<List<LocationState>>(locationListType)
  private val notificationAdapter = moshi.adapter(NotificationSettings::class.java)
  private val widgetAdapter = moshi.adapter(WidgetSettings::class.java)
  private val appUpdateAdapter = moshi.adapter(AppUpdateSettings::class.java)
  private val zikirAdapter = moshi.adapter(ZikirState::class.java)
  private val prayerTrackerAdapter = moshi.adapter(PrayerTrackerState::class.java)
  private val quranProgressAdapter = moshi.adapter(QuranReadingProgress::class.java)
  private val quranSurahAdapter = moshi.adapter(QuranSurahContent::class.java)

  val locationFlow: Flow<LocationState> = context.vakitDataStore.data.map { prefs ->
    LocationState(
      latitude = prefs[KEY_LAT] ?: DEFAULT_LAT,
      longitude = prefs[KEY_LON] ?: DEFAULT_LON,
      cityName = prefs[KEY_CITY] ?: DEFAULT_CITY,
      countryName = prefs[KEY_COUNTRY] ?: DEFAULT_COUNTRY,
      isAutoGps = prefs[KEY_AUTO_GPS] ?: true,
    )
  }

  val savedLocationsFlow: Flow<List<LocationState>> = context.vakitDataStore.data.map { prefs ->
    val raw = prefs[KEY_SAVED_CITIES_JSON]
    if (raw.isNullOrBlank()) emptyList()
    else runCatching { locationListAdapter.fromJson(raw) }.getOrNull().orEmpty()
  }

  val methodFlow: Flow<CalculationMethod> = context.vakitDataStore.data.map { prefs ->
    CalculationMethod.fromApiId(prefs[KEY_METHOD_ID] ?: CalculationMethod.DIYANET.apiId)
  }

  val notificationSettingsFlow: Flow<NotificationSettings> = context.vakitDataStore.data.map { prefs ->
    val raw = prefs[KEY_NOTIFICATION_JSON]
    if (raw.isNullOrBlank()) NotificationSettings()
    else runCatching { notificationAdapter.fromJson(raw) }.getOrNull() ?: NotificationSettings()
  }

  val widgetSettingsFlow: Flow<WidgetSettings> = context.vakitDataStore.data.map { prefs ->
    val raw = prefs[KEY_WIDGET_JSON]
    if (raw.isNullOrBlank()) WidgetSettings()
    else runCatching { widgetAdapter.fromJson(raw) }.getOrNull() ?: WidgetSettings()
  }

  val appUpdateSettingsFlow: Flow<AppUpdateSettings> = context.vakitDataStore.data.map { prefs ->
    val raw = prefs[KEY_APP_UPDATE_JSON]
    val decoded = if (raw.isNullOrBlank()) {
      AppUpdateSettings()
    } else {
      runCatching { appUpdateAdapter.fromJson(raw) }.getOrNull() ?: AppUpdateSettings()
    }
    if (decoded.repoUrl.isBlank()) {
      decoded.copy(repoUrl = com.example.domain.GitHubUpdateChecker.DEFAULT_REPO_URL)
    } else {
      decoded
    }
  }

  val performanceModeFlow: Flow<Boolean> = context.vakitDataStore.data.map { prefs ->
    prefs[KEY_PERFORMANCE_MODE] ?: false
  }

  val appLanguageFlow: Flow<AppLanguage> = context.vakitDataStore.data.map { prefs ->
    AppLanguage.fromCode(prefs[KEY_APP_LANGUAGE])
  }

  val zikirStateFlow: Flow<ZikirState> = context.vakitDataStore.data.map { prefs ->
    val raw = prefs[KEY_ZIKIR_JSON]
    if (raw.isNullOrBlank()) ZikirState()
    else runCatching { zikirAdapter.fromJson(raw) }.getOrNull() ?: ZikirState()
  }

  val prayerTrackerFlow: Flow<PrayerTrackerState> = context.vakitDataStore.data.map { prefs ->
    val raw = prefs[KEY_PRAYER_TRACKER_JSON]
    if (raw.isNullOrBlank()) PrayerTrackerState()
    else runCatching { prayerTrackerAdapter.fromJson(raw) }.getOrNull() ?: PrayerTrackerState()
  }

  val quranProgressFlow: Flow<QuranReadingProgress> = context.vakitDataStore.data.map { prefs ->
    val raw = prefs[KEY_QURAN_PROGRESS_JSON]
    if (raw.isNullOrBlank()) QuranReadingProgress()
    else runCatching { quranProgressAdapter.fromJson(raw) }.getOrNull() ?: QuranReadingProgress()
  }

  val cachedSnapshotFlow: Flow<CachedSnapshot?> = context.vakitDataStore.data.map { prefs ->
    val raw = prefs[KEY_SNAPSHOT_JSON] ?: return@map null
    runCatching { snapshotAdapter.fromJson(raw) }.getOrNull()
  }

  suspend fun getLocation(): LocationState = locationFlow.first()

  suspend fun getSavedLocations(): List<LocationState> = savedLocationsFlow.first()

  suspend fun getMethod(): CalculationMethod = methodFlow.first()

  suspend fun getNotificationSettings(): NotificationSettings = notificationSettingsFlow.first()

  suspend fun getWidgetSettings(): WidgetSettings = widgetSettingsFlow.first()

  suspend fun getAppUpdateSettings(): AppUpdateSettings = appUpdateSettingsFlow.first()

  suspend fun getPerformanceMode(): Boolean = performanceModeFlow.first()

  suspend fun getAppLanguage(): AppLanguage = appLanguageFlow.first()

  suspend fun getZikirState(): ZikirState = zikirStateFlow.first()

  suspend fun getPrayerTracker(): PrayerTrackerState = prayerTrackerFlow.first()

  suspend fun getQuranProgress(): QuranReadingProgress = quranProgressFlow.first()

  suspend fun getCachedSnapshot(): CachedSnapshot? = cachedSnapshotFlow.first()

  suspend fun getLastNotifiedKeys(): Set<String> {
    val raw = context.vakitDataStore.data.first()[KEY_LAST_NOTIFIED_KEYS].orEmpty()
    return raw.split("|").filter { it.isNotBlank() }.toSet()
  }

  suspend fun markNotifiedKey(key: String) {
    val existing = getLastNotifiedKeys().toMutableList()
    if (!existing.contains(key)) {
      existing.add(key)
      val trimmed = existing.takeLast(24)
      context.vakitDataStore.edit { prefs ->
        prefs[KEY_LAST_NOTIFIED_KEYS] = trimmed.joinToString("|")
      }
    }
  }

  suspend fun saveLocation(location: LocationState) {
    context.vakitDataStore.edit { prefs ->
      prefs[KEY_LAT] = location.latitude
      prefs[KEY_LON] = location.longitude
      prefs[KEY_CITY] = location.cityName
      prefs[KEY_COUNTRY] = location.countryName
      prefs[KEY_AUTO_GPS] = location.isAutoGps
    }
  }

  suspend fun saveSavedLocations(locations: List<LocationState>) {
    val json = runCatching { locationListAdapter.toJson(locations.distinctBy { it.cityName.lowercase() }.take(8)) }
      .getOrNull() ?: return
    context.vakitDataStore.edit { prefs ->
      prefs[KEY_SAVED_CITIES_JSON] = json
    }
  }

  suspend fun saveMethod(method: CalculationMethod) {
    context.vakitDataStore.edit { prefs ->
      prefs[KEY_METHOD_ID] = method.apiId
    }
  }

  suspend fun saveNotificationSettings(settings: NotificationSettings) {
    val json = runCatching { notificationAdapter.toJson(settings) }.getOrNull() ?: return
    context.vakitDataStore.edit { prefs ->
      prefs[KEY_NOTIFICATION_JSON] = json
    }
  }

  suspend fun saveWidgetSettings(settings: WidgetSettings) {
    val json = runCatching { widgetAdapter.toJson(settings) }.getOrNull() ?: return
    context.vakitDataStore.edit { prefs ->
      prefs[KEY_WIDGET_JSON] = json
    }
  }

  suspend fun saveAppUpdateSettings(settings: AppUpdateSettings) {
    val json = runCatching { appUpdateAdapter.toJson(settings) }.getOrNull() ?: return
    context.vakitDataStore.edit { prefs ->
      prefs[KEY_APP_UPDATE_JSON] = json
    }
  }

  suspend fun savePerformanceMode(enabled: Boolean) {
    context.vakitDataStore.edit { prefs ->
      prefs[KEY_PERFORMANCE_MODE] = enabled
    }
  }

  suspend fun saveAppLanguage(language: AppLanguage) {
    context.vakitDataStore.edit { prefs ->
      prefs[KEY_APP_LANGUAGE] = language.code
    }
  }

  suspend fun saveZikirState(state: ZikirState) {
    val json = runCatching { zikirAdapter.toJson(state) }.getOrNull() ?: return
    context.vakitDataStore.edit { prefs ->
      prefs[KEY_ZIKIR_JSON] = json
    }
  }

  suspend fun savePrayerTracker(state: PrayerTrackerState) {
    val json = runCatching { prayerTrackerAdapter.toJson(state) }.getOrNull() ?: return
    context.vakitDataStore.edit { prefs ->
      prefs[KEY_PRAYER_TRACKER_JSON] = json
    }
  }

  suspend fun saveQuranProgress(progress: QuranReadingProgress) {
    val json = runCatching { quranProgressAdapter.toJson(progress) }.getOrNull() ?: return
    context.vakitDataStore.edit { prefs ->
      prefs[KEY_QURAN_PROGRESS_JSON] = json
    }
  }

  fun getCachedQuranSurah(surahNumber: Int): QuranSurahContent? {
    val file = File(File(context.filesDir, "quran_cache"), "surah_$surahNumber.json")
    if (!file.exists()) return null
    return runCatching {
      quranSurahAdapter.fromJson(file.readText())?.copy(isFromCache = true)
    }.getOrNull()
  }

  fun saveCachedQuranSurah(content: QuranSurahContent) {
    runCatching {
      val dir = File(context.filesDir, "quran_cache").apply { if (!exists()) mkdirs() }
      val file = File(dir, "surah_${content.surahNumber}.json")
      val json = quranSurahAdapter.toJson(content.copy(isFromCache = false))
      file.writeText(json)
    }
  }

  suspend fun saveSnapshot(snapshot: CachedSnapshot) {
    val json = runCatching { snapshotAdapter.toJson(snapshot) }.getOrNull() ?: return
    context.vakitDataStore.edit { prefs ->
      prefs[KEY_SNAPSHOT_JSON] = json
    }
  }

  companion object {
    const val DEFAULT_LAT = 41.0082
    const val DEFAULT_LON = 28.9784
    const val DEFAULT_CITY = "İstanbul"
    const val DEFAULT_COUNTRY = "Türkiye"

    private val KEY_LAT = doublePreferencesKey("lat")
    private val KEY_LON = doublePreferencesKey("lon")
    private val KEY_CITY = stringPreferencesKey("city")
    private val KEY_COUNTRY = stringPreferencesKey("country")
    private val KEY_AUTO_GPS = booleanPreferencesKey("auto_gps")
    private val KEY_METHOD_ID = intPreferencesKey("method_id")
    private val KEY_SNAPSHOT_JSON = stringPreferencesKey("snapshot_json")
    private val KEY_SAVED_CITIES_JSON = stringPreferencesKey("saved_cities_json")
    private val KEY_NOTIFICATION_JSON = stringPreferencesKey("notification_json")
    private val KEY_WIDGET_JSON = stringPreferencesKey("widget_json")
    private val KEY_APP_UPDATE_JSON = stringPreferencesKey("app_update_json")
    private val KEY_PERFORMANCE_MODE = booleanPreferencesKey("performance_mode")
    private val KEY_APP_LANGUAGE = stringPreferencesKey("app_language")
    private val KEY_ZIKIR_JSON = stringPreferencesKey("zikir_json")
    private val KEY_PRAYER_TRACKER_JSON = stringPreferencesKey("prayer_tracker_json")
    private val KEY_QURAN_PROGRESS_JSON = stringPreferencesKey("quran_progress_json")
    private val KEY_LAST_NOTIFIED_KEYS = stringPreferencesKey("last_notified_keys")
  }
}
