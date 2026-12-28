package com.example.model

import androidx.annotation.DrawableRes
import com.example.R
import com.squareup.moshi.JsonClass
import java.util.Locale

enum class AppLanguage(
  val code: String,
  val displayNameNative: String,
  val localeTag: String,
) {
  TURKISH("tr", "Türkçe", "tr-TR"),
  ENGLISH("en", "English", "en-US");

  val locale: Locale
    get() = if (this == TURKISH) Locale("tr", "TR") else Locale.US

  fun pick(tr: String, en: String): String =
    if (this == ENGLISH) en else tr

  companion object {
    fun fromCode(code: String?): AppLanguage =
      entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: TURKISH
  }
}

enum class WeatherCondition(
  val labelTr: String,
  val labelEn: String,
  val drivingAdviceTr: String,
  val drivingAdviceEn: String,
  @DrawableRes val carIconRes: Int,
) {
  CLEAR(
    labelTr = "Açık ve Güneşli",
    labelEn = "Clear & Sunny",
    drivingAdviceTr = "Görüş mesafesi açık, yol koşulları elverişli.",
    drivingAdviceEn = "Clear visibility and favorable road conditions.",
    carIconRes = R.drawable.ic_car_sun,
  ),
  PARTLY_CLOUDY(
    labelTr = "Parçalı Bulutlu",
    labelEn = "Partly Cloudy",
    drivingAdviceTr = "Görüş açık, sürüş için ideal hava.",
    drivingAdviceEn = "Good visibility, ideal weather for driving.",
    carIconRes = R.drawable.ic_car_cloud,
  ),
  CLOUDY(
    labelTr = "Çok Bulutlu",
    labelEn = "Overcast",
    drivingAdviceTr = "Bulutlu hava, görüş normal seviyede.",
    drivingAdviceEn = "Cloudy skies, normal visibility.",
    carIconRes = R.drawable.ic_car_cloud,
  ),
  FOG(
    labelTr = "Sisli / Puslu",
    labelEn = "Foggy / Misty",
    drivingAdviceTr = "Dikkat: Görüş mesafesi azalabilir, takip mesafesini koruyun.",
    drivingAdviceEn = "Caution: Reduced visibility, keep a safe following distance.",
    carIconRes = R.drawable.ic_car_cloud,
  ),
  DRIZZLE(
    labelTr = "Hafif Çisenti",
    labelEn = "Light Drizzle",
    drivingAdviceTr = "Yol yüzeyi nemli olabilir, dikkatli sürün.",
    drivingAdviceEn = "Roads may be damp, drive with caution.",
    carIconRes = R.drawable.ic_car_rain,
  ),
  RAIN(
    labelTr = "Yağmurlu",
    labelEn = "Rainy",
    drivingAdviceTr = "Dikkat: Islak zemin nedeniyle fren mesafesi uzayabilir.",
    drivingAdviceEn = "Caution: Wet roads can increase braking distance.",
    carIconRes = R.drawable.ic_car_rain,
  ),
  SNOW(
    labelTr = "Kar Yağışlı",
    labelEn = "Snowy",
    drivingAdviceTr = "Uyarı: Kaygan zemin ve kar yağışı, hızınızı düşürün.",
    drivingAdviceEn = "Warning: Slippery roads and snow, reduce your speed.",
    carIconRes = R.drawable.ic_car_rain,
  ),
  THUNDERSTORM(
    labelTr = "Sağanak ve Fırtına",
    labelEn = "Thunderstorm",
    drivingAdviceTr = "Uyarı: Şiddetli yağış ve rüzgar, güvenli sürüşe dikkat edin.",
    drivingAdviceEn = "Warning: Heavy rain and wind, prioritize safe driving.",
    carIconRes = R.drawable.ic_car_rain,
  );

  fun label(language: AppLanguage): String =
    if (language == AppLanguage.ENGLISH) labelEn else labelTr

  fun drivingAdvice(language: AppLanguage): String =
    if (language == AppLanguage.ENGLISH) drivingAdviceEn else drivingAdviceTr

  companion object {
    fun fromWmoCode(code: Int): WeatherCondition =
      when (code) {
        0 -> CLEAR
        1, 2 -> PARTLY_CLOUDY
        3 -> CLOUDY
        45, 48 -> FOG
        51, 53, 55, 56, 57 -> DRIZZLE
        61, 63, 65, 66, 67, 80, 81, 82 -> RAIN
        71, 73, 75, 77, 85, 86 -> SNOW
        95, 96, 99 -> THUNDERSTORM
        else -> PARTLY_CLOUDY
      }
  }
}

enum class PrayerName(
  val labelTr: String,
  val labelEn: String,
  val spokenTr: String,
  val spokenEn: String,
) {
  IMSAK("İmsak", "Fajr", "İmsak", "Fajr"),
  GUNES("Güneş", "Sunrise", "Güneş doğuşu", "Sunrise"),
  OGLE("Öğle", "Dhuhr", "Öğle", "Dhuhr"),
  IKINDI("İkindi", "Asr", "İkindi", "Asr"),
  AKSAM("Akşam", "Maghrib", "Akşam", "Maghrib"),
  YATSI("Yatsı", "Isha", "Yatsı", "Isha");

  fun label(language: AppLanguage): String =
    if (language == AppLanguage.ENGLISH) labelEn else labelTr

  fun spoken(language: AppLanguage): String =
    if (language == AppLanguage.ENGLISH) spokenEn else spokenTr
}

enum class CalculationMethod(
  val apiId: Int,
  val displayNameTr: String,
  val displayNameEn: String,
) {
  DIYANET(13, "Diyanet İşleri Başkanlığı", "Diyanet (Turkey)"),
  MWL(3, "Müslüman Dünya Ligi (MWL)", "Muslim World League (MWL)"),
  UMM_AL_QURA(4, "Ümmü'l-Kurâ (Mekke)", "Umm al-Qura (Makkah)"),
  ISNA(2, "ISNA (Kuzey Amerika)", "ISNA (North America)"),
  EGYPT(5, "Mısır Genel Kurumu", "Egyptian General Authority");

  fun displayName(language: AppLanguage): String =
    if (language == AppLanguage.ENGLISH) displayNameEn else displayNameTr

  companion object {
    fun fromApiId(id: Int): CalculationMethod =
      entries.firstOrNull { it.apiId == id } ?: DIYANET
  }
}

@JsonClass(generateAdapter = true)
data class PrayerTimeEntry(
  val name: PrayerName,
  val labelTr: String,
  val timeFormatted: String,
  val epochMillis: Long,
)

@JsonClass(generateAdapter = true)
data class HourlyForecast(
  val timeLabel: String,
  val epochSeconds: Long,
  val tempC: Double,
  val condition: WeatherCondition,
  val precipProb: Int,
  val isDay: Boolean,
)

@JsonClass(generateAdapter = true)
data class DailyForecast(
  val dateIso: String,
  val dayLabel: String,
  val condition: WeatherCondition,
  val minTempC: Double,
  val maxTempC: Double,
  val precipProbMax: Int,
  val uvIndexMax: Double,
)

@JsonClass(generateAdapter = true)
data class AirQualityData(
  val europeanAqi: Int,
  val pm25: Double,
  val pm10: Double,
) {
  val labelTr: String
    get() = label(AppLanguage.TURKISH)

  val adviceTr: String
    get() = advice(AppLanguage.TURKISH)

  fun label(language: AppLanguage): String = when {
    europeanAqi <= 20 -> language.pick("Çok İyi", "Very Good")
    europeanAqi <= 40 -> language.pick("İyi", "Good")
    europeanAqi <= 60 -> language.pick("Orta", "Moderate")
    europeanAqi <= 80 -> language.pick("Hassas", "Sensitive")
    europeanAqi <= 100 -> language.pick("Kötü", "Poor")
    else -> language.pick("Çok Kötü", "Very Poor")
  }

  fun advice(language: AppLanguage): String = when {
    europeanAqi <= 40 -> language.pick(
      "Temiz hava • Açık hava yürüyüşü ve spor için ideal.",
      "Clean air • Ideal for outdoor walks and exercise.",
    )
    europeanAqi <= 60 -> language.pick(
      "Orta kalite • Hassas bünyeler uzun dış mekan eforunu sınırlayabilir.",
      "Moderate quality • Sensitive groups should limit prolonged outdoor exertion.",
    )
    else -> language.pick(
      "Hava kalitesi düşük • Dış mekanda uzun süre kalmamanız önerilir.",
      "Low air quality • Limit prolonged time outdoors.",
    )
  }
}

@JsonClass(generateAdapter = true)
data class WeatherData(
  val temperatureC: Double,
  val apparentTempC: Double,
  val humidityPercent: Int,
  val windSpeedKmh: Double,
  val windDirectionDeg: Double = 0.0,
  val pressureHpa: Int,
  val uvIndexMax: Double,
  val condition: WeatherCondition,
  val isDay: Boolean,
  val hourly: List<HourlyForecast>,
  val daily: List<DailyForecast>,
  val airQuality: AirQualityData? = null,
  val updatedAtMillis: Long,
) {
  fun upcomingHourly(nowEpochSeconds: Long = System.currentTimeMillis() / 1000L): List<HourlyForecast> =
    hourly.filter { it.epochSeconds >= nowEpochSeconds }
}

@JsonClass(generateAdapter = true)
data class LocationState(
  val latitude: Double,
  val longitude: Double,
  val cityName: String,
  val countryName: String,
  val isAutoGps: Boolean,
)

data class CitySearchResult(
  val name: String,
  val country: String,
  val admin1: String?,
  val latitude: Double,
  val longitude: Double,
) {
  val displaySubtitle: String
    get() = listOfNotNull(admin1?.takeIf { it.isNotBlank() }, country.takeIf { it.isNotBlank() }).joinToString(", ")
}

@JsonClass(generateAdapter = true)
data class NotificationSettings(
  val prayerAlertsEnabled: Boolean = false,
  val minutesBeforePrayer: Int = 15,
  val morningBriefingEnabled: Boolean = false,
  val weatherWarningsEnabled: Boolean = true,
  val soundEnabled: Boolean = true,
  val alertStyle: String = "SOUND",
  val autoVoiceAnnouncementsEnabled: Boolean = false,
  val ramadanIftarAlertEnabled: Boolean = true,
  val ramadanIftarIntervalMinutes: Int = 120,
) {
  fun effectiveAlertStyle(): String =
    if (!soundEnabled && alertStyle == "SOUND") "SILENT" else alertStyle
}

@JsonClass(generateAdapter = true)
data class WidgetSettings(
  val transparencyPercent: Int = 15,
  val showWeatherAdviceTicker: Boolean = true,
  val themeStyle: String = "ATMOSPHERIC",
  val showSunriseAndAqi: Boolean = true,
  val autoRefreshMinutes: Int = 30,
)

@JsonClass(generateAdapter = true)
data class AppUpdateSettings(
  val repoUrl: String = com.example.domain.GitHubUpdateChecker.DEFAULT_REPO_URL,
  val autoCheckEnabled: Boolean = true,
  val checkIntervalHours: Int = 12,
  val lastCheckedAtMillis: Long = 0L,
  val latestKnownTag: String = "",
  val latestKnownTitle: String = "",
  val latestKnownReleaseUrl: String = "",
  val latestKnownNotes: String = "",
  val latestKnownPublishedAt: String = "",
  val latestKnownApkName: String = "",
  val latestKnownApkUrl: String = "",
  val notifiedTag: String = "",
) {
  fun hasAvailableUpdate(currentVersion: String): Boolean =
    latestKnownTag.isNotBlank() &&
      com.example.domain.GitHubUpdateChecker.isNewerVersion(latestKnownTag, currentVersion)
}

@JsonClass(generateAdapter = true)
data class ZikirState(
  val phrase: String = "Sübhanallah",
  val count: Int = 0,
  val target: Int = 33,
)

@JsonClass(generateAdapter = true)
data class PrayerTrackerState(
  val dateIso: String = "",
  val completedPrayers: List<String> = emptyList(),
  val streakDays: Int = 0,
  val lastFullDayIso: String = "",
  val weeklyHistory: Map<String, Int> = emptyMap(),
  val dailyGoal: Int = 5,
  val kazaSabah: Int = 0,
  val kazaOgle: Int = 0,
  val kazaIkindi: Int = 0,
  val kazaAksam: Int = 0,
  val kazaYatsi: Int = 0,
  val kazaVitir: Int = 0,
) {
  val totalKaza: Int
    get() = kazaSabah + kazaOgle + kazaIkindi + kazaAksam + kazaYatsi + kazaVitir
}

@JsonClass(generateAdapter = true)
data class NearbyMosque(
  val name: String,
  val latitude: Double,
  val longitude: Double,
  val distanceMeters: Int,
  val address: String? = null,
)

@JsonClass(generateAdapter = true)
data class CachedSnapshot(
  val location: LocationState,
  val methodId: Int,
  val weather: WeatherData,
  val prayers: List<PrayerTimeEntry>,
  val tomorrowImsak: PrayerTimeEntry?,
  val hijriDate: String,
  val qiblaBearingDeg: Double,
)

enum class RevelationType(val labelTr: String, val labelEn: String) {
  MECCAN("Mekkî", "Meccan"),
  MEDINAN("Medenî", "Medinan");

  fun label(language: AppLanguage): String = language.pick(labelTr, labelEn)
}

data class QuranSurahMeta(
  val number: Int,
  val arabicName: String,
  val nameTr: String,
  val meaningTr: String,
  val nameEn: String,
  val meaningEn: String,
  val ayahCount: Int,
  val revelationType: RevelationType,
  val startJuz: Int,
) {
  fun name(language: AppLanguage): String = language.pick(nameTr, nameEn)
  fun meaning(language: AppLanguage): String = language.pick(meaningTr, meaningEn)
}

data class QuranJuzMeta(
  val juzNumber: Int,
  val startSurah: Int,
  val startAyah: Int,
  val titleTr: String,
  val titleEn: String,
) {
  fun title(language: AppLanguage): String = language.pick(titleTr, titleEn)
}

@JsonClass(generateAdapter = true)
data class QuranAyah(
  val numberInSurah: Int,
  val arabicText: String,
  val translationTr: String,
  val translationEn: String,
  val juz: Int = 1,
  val page: Int = 1,
) {
  fun translation(language: AppLanguage): String =
    language.pick(translationTr, translationEn)
}

@JsonClass(generateAdapter = true)
data class QuranSurahContent(
  val surahNumber: Int,
  val ayahs: List<QuranAyah>,
  val isFromCache: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class QuranBookmark(
  val surahNumber: Int,
  val ayahNumber: Int,
  val surahNameTr: String,
  val surahNameEn: String,
  val excerpt: String,
  val savedAtMillis: Long,
) {
  fun surahName(language: AppLanguage): String = language.pick(surahNameTr, surahNameEn)
}

@JsonClass(generateAdapter = true)
data class QuranReadingProgress(
  val lastSurahNumber: Int = 1,
  val lastAyahNumber: Int = 1,
  val lastSurahNameTr: String = "Fâtiha",
  val lastSurahNameEn: String = "Al-Fatiha",
  val lastJuz: Int = 1,
  val lastPage: Int = 1,
  val updatedAtMillis: Long = 0L,
  val arabicFontSizeSp: Int = 26,
  val mealFontSizeSp: Int = 15,
  val pageMode: Boolean = true,
  val showArabic: Boolean = true,
  val showTranslation: Boolean = true,
  val recentSurahs: List<Int> = emptyList(),
  val bookmarks: List<QuranBookmark> = emptyList(),
) {
  fun lastSurahName(language: AppLanguage): String = language.pick(lastSurahNameTr, lastSurahNameEn)
}

data class PrayerCountdown(
  val currentPrayer: PrayerTimeEntry,
  val nextPrayer: PrayerTimeEntry,
  val remainingMillis: Long,
  val progressFraction: Float,
)

data class CompassState(
  val azimuthDeg: Float? = null,
  val accuracy: Int = 0,
  val hasSensor: Boolean = true,
  val magneticDeclinationDeg: Float = 0f,
  val needsCalibration: Boolean = false,
)

data class DashboardData(
  val location: LocationState,
  val savedLocations: List<LocationState> = emptyList(),
  val method: CalculationMethod,
  val weather: WeatherData?,
  val prayers: List<PrayerTimeEntry>,
  val tomorrowImsak: PrayerTimeEntry?,
  val hijriDate: String,
  val qiblaBearingDeg: Double,
  val notificationSettings: NotificationSettings = NotificationSettings(),
  val widgetSettings: WidgetSettings = WidgetSettings(),
  val appUpdateSettings: AppUpdateSettings = AppUpdateSettings(),
  val performanceMode: Boolean = false,
  val language: AppLanguage = AppLanguage.TURKISH,
  val zikirState: ZikirState = ZikirState(),
  val prayerTracker: PrayerTrackerState = PrayerTrackerState(),
  val quranProgress: QuranReadingProgress = QuranReadingProgress(),
  val nearbyMosques: List<NearbyMosque> = emptyList(),
  val isLoadingMosques: Boolean = false,
  val isLoading: Boolean = false,
  val errorMessage: String? = null,
  val hasLocationPermission: Boolean = false,
) {
  fun computeCountdown(nowMillis: Long = System.currentTimeMillis()): PrayerCountdown? {
    if (prayers.isEmpty()) return null
    val nextToday = prayers.firstOrNull { it.epochMillis > nowMillis }
    return if (nextToday != null) {
      val idx = prayers.indexOf(nextToday)
      val prev = if (idx > 0) prayers[idx - 1] else prayers.last().copy(
        epochMillis = prayers.last().epochMillis - 86_400_000L
      )
      val total = (nextToday.epochMillis - prev.epochMillis).coerceAtLeast(1L)
      val elapsed = (nowMillis - prev.epochMillis).coerceIn(0L, total)
      PrayerCountdown(
        currentPrayer = prev,
        nextPrayer = nextToday,
        remainingMillis = (nextToday.epochMillis - nowMillis).coerceAtLeast(0L),
        progressFraction = (elapsed.toFloat() / total.toFloat()).coerceIn(0f, 1f),
      )
    } else {
      val imsakTomorrow = tomorrowImsak ?: prayers.first().let {
        it.copy(epochMillis = it.epochMillis + 86_400_000L)
      }
      val yatsiToday = prayers.last()
      val total = (imsakTomorrow.epochMillis - yatsiToday.epochMillis).coerceAtLeast(1L)
      val elapsed = (nowMillis - yatsiToday.epochMillis).coerceIn(0L, total)
      PrayerCountdown(
        currentPrayer = yatsiToday,
        nextPrayer = imsakTomorrow,
        remainingMillis = (imsakTomorrow.epochMillis - nowMillis).coerceAtLeast(0L),
        progressFraction = (elapsed.toFloat() / total.toFloat()).coerceIn(0f, 1f),
      )
    }
  }
}
