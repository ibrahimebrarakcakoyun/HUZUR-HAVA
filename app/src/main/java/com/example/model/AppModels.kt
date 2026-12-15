package com.example.model

import androidx.annotation.DrawableRes
import com.example.R
import com.squareup.moshi.JsonClass

enum class WeatherCondition(
  val labelTr: String,
  val drivingAdviceTr: String,
  @DrawableRes val carIconRes: Int,
) {
  CLEAR(
    labelTr = "Açık ve Güneşli",
    drivingAdviceTr = "Görüş mesafesi açık, yol koşulları elverişli.",
    carIconRes = R.drawable.ic_car_sun,
  ),
  PARTLY_CLOUDY(
    labelTr = "Parçalı Bulutlu",
    drivingAdviceTr = "Görüş açık, sürüş için ideal hava.",
    carIconRes = R.drawable.ic_car_cloud,
  ),
  CLOUDY(
    labelTr = "Çok Bulutlu",
    drivingAdviceTr = "Bulutlu hava, görüş normal seviyede.",
    carIconRes = R.drawable.ic_car_cloud,
  ),
  FOG(
    labelTr = "Sisli / Puslu",
    drivingAdviceTr = "Dikkat: Görüş mesafesi azalabilir, takip mesafesini koruyun.",
    carIconRes = R.drawable.ic_car_cloud,
  ),
  DRIZZLE(
    labelTr = "Hafif Çisenti",
    drivingAdviceTr = "Yol yüzeyi nemli olabilir, dikkatli sürün.",
    carIconRes = R.drawable.ic_car_rain,
  ),
  RAIN(
    labelTr = "Yağmurlu",
    drivingAdviceTr = "Dikkat: Islak zemin nedeniyle fren mesafesi uzayabilir.",
    carIconRes = R.drawable.ic_car_rain,
  ),
  SNOW(
    labelTr = "Kar Yağışlı",
    drivingAdviceTr = "Uyarı: Kaygan zemin ve kar yağışı, hızınızı düşürün.",
    carIconRes = R.drawable.ic_car_rain,
  ),
  THUNDERSTORM(
    labelTr = "Sağanak ve Fırtına",
    drivingAdviceTr = "Uyarı: Şiddetli yağış ve rüzgar, güvenli sürüşe dikkat edin.",
    carIconRes = R.drawable.ic_car_rain,
  );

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

enum class PrayerName(val labelTr: String, val spokenTr: String) {
  IMSAK("İmsak", "İmsak"),
  GUNES("Güneş", "Güneş doğuşu"),
  OGLE("Öğle", "Öğle"),
  IKINDI("İkindi", "İkindi"),
  AKSAM("Akşam", "Akşam"),
  YATSI("Yatsı", "Yatsı"),
}

enum class CalculationMethod(val apiId: Int, val displayNameTr: String) {
  DIYANET(13, "Diyanet İşleri Başkanlığı"),
  MWL(3, "Müslüman Dünya Ligi (MWL)"),
  UMM_AL_QURA(4, "Ümmü'l-Kurâ (Mekke)"),
  ISNA(2, "ISNA (Kuzey Amerika)"),
  EGYPT(5, "Mısır Genel Kurumu");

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
    get() = when {
      europeanAqi <= 20 -> "Çok İyi"
      europeanAqi <= 40 -> "İyi"
      europeanAqi <= 60 -> "Orta"
      europeanAqi <= 80 -> "Hassas"
      europeanAqi <= 100 -> "Kötü"
      else -> "Çok Kötü"
    }

  val adviceTr: String
    get() = when {
      europeanAqi <= 40 -> "Temiz hava • Açık hava yürüyüşü ve spor için ideal."
      europeanAqi <= 60 -> "Orta kalite • Hassas bünyeler uzun dış mekan eforunu sınırlayabilir."
      else -> "Hava kalitesi düşük • Dış mekanda uzun süre kalmamanız önerilir."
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

data class PrayerCountdown(
  val currentPrayer: PrayerTimeEntry,
  val nextPrayer: PrayerTimeEntry,
  val remainingMillis: Long,
  val progressFraction: Float,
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
  val performanceMode: Boolean = false,
  val zikirState: ZikirState = ZikirState(),
  val prayerTracker: PrayerTrackerState = PrayerTrackerState(),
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
