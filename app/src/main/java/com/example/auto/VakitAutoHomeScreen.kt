package com.example.auto

import android.content.Intent
import android.net.Uri
import androidx.car.app.CarContext
import androidx.car.app.CarToast
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.CarColor
import androidx.car.app.model.CarIcon
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Tab
import androidx.car.app.model.TabContents
import androidx.car.app.model.TabTemplate
import androidx.car.app.model.Template
import androidx.car.app.versioning.CarAppApiLevels
import androidx.core.graphics.drawable.IconCompat
import com.example.R
import com.example.data.VakitHavaRepository
import com.example.domain.DailyInsights
import com.example.domain.PrayerCalculator
import com.example.model.AppLanguage
import com.example.model.DashboardData
import com.example.voice.VoiceCommandManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class VakitAutoHomeScreen(
  carContext: CarContext,
  private val repository: VakitHavaRepository,
  private val voiceManager: VoiceCommandManager,
) : Screen(carContext) {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
  private var activeTabId: String = TAB_SUMMARY

  private val tabCallback = object : TabTemplate.TabCallback {
    override fun onTabSelected(tabContentId: String) {
      activeTabId = tabContentId
      if (tabContentId == TAB_MOSQUES && repository.dashboard.value.nearbyMosques.isEmpty()) {
        scope.launch {
          repository.fetchNearbyMosques()
          invalidate()
        }
      }
      invalidate()
    }
  }

  override fun onGetTemplate(): Template {
    val data = repository.dashboard.value
    val lang = data.language

    if (carContext.carAppApiLevel < CarAppApiLevels.LEVEL_6) {
      return buildSummaryPane(data, includeHeader = true)
    }

    val embeddedTemplate: Template = when (activeTabId) {
      TAB_PRAYERS -> buildPrayerListTemplate(data)
      TAB_WEATHER -> buildWeatherListTemplate(data)
      TAB_MOSQUES -> buildMosqueListTemplate(data)
      else -> buildSummaryPane(data, includeHeader = false)
    }

    return TabTemplate.Builder(tabCallback)
      .setHeaderAction(Action.APP_ICON)
      .addTab(
        Tab.Builder()
          .setContentId(TAB_SUMMARY)
          .setTitle(lang.pick("Özet", "Summary"))
          .setIcon(carIcon(R.drawable.ic_car_clock))
          .build()
      )
      .addTab(
        Tab.Builder()
          .setContentId(TAB_PRAYERS)
          .setTitle(lang.pick("İbadet", "Worship"))
          .setIcon(carIcon(R.drawable.ic_car_moon))
          .build()
      )
      .addTab(
        Tab.Builder()
          .setContentId(TAB_WEATHER)
          .setTitle(lang.pick("Hava", "Weather"))
          .setIcon(carIcon(R.drawable.ic_car_weather))
          .build()
      )
      .addTab(
        Tab.Builder()
          .setContentId(TAB_MOSQUES)
          .setTitle(lang.pick("Camiler", "Mosques"))
          .setIcon(carIcon(R.drawable.ic_car_mosque))
          .build()
      )
      .setTabContents(TabContents.Builder(embeddedTemplate).build())
      .setActiveTabContentId(activeTabId)
      .build()
  }

  private fun buildSummaryPane(data: DashboardData, includeHeader: Boolean): PaneTemplate {
    val lang = data.language
    val paneBuilder = Pane.Builder()
    val now = System.currentTimeMillis()
    val countdown = data.computeCountdown(now)
    val weather = data.weather
    val kerahat = DailyInsights.computeKerahatStatus(data.prayers, now, lang)
    val specialDay = DailyInsights.computeSpecialDayInfo(data.hijriDate, data.prayers, now, lang)

    if (countdown != null) {
      val remaining = PrayerCalculator.formatCountdownShort(countdown.remainingMillis, lang)
      val nextLabel = countdown.nextPrayer.name.label(lang)
      paneBuilder.addRow(
        Row.Builder()
          .setTitle(
            if (lang == AppLanguage.ENGLISH) {
              "$nextLabel in $remaining"
            } else {
              "$nextLabel Vaktine $remaining"
            }
          )
          .addText(
            if (lang == AppLanguage.ENGLISH) {
              "Prayer Time: ${countdown.nextPrayer.timeFormatted} • ${data.location.cityName}"
            } else {
              "Vakit Saati: ${countdown.nextPrayer.timeFormatted} • ${data.location.cityName}"
            }
          )
          .setImage(carIcon(R.drawable.ic_car_moon, CarColor.YELLOW))
          .build()
      )
    } else {
      paneBuilder.addRow(
        Row.Builder()
          .setTitle(lang.pick("Namaz Vakitleri", "Prayer Times"))
          .addText(lang.pick("Vakit verisi hazırlanıyor...", "Preparing prayer times..."))
          .setImage(carIcon(R.drawable.ic_car_moon, CarColor.YELLOW))
          .build()
      )
    }

    if (weather != null) {
      val aqiSuffix = weather.airQuality?.let { " • AQI ${it.europeanAqi} (${it.label(lang)})" }.orEmpty()
      val windDir = DailyInsights.windCompassShort(weather.windDirectionDeg, lang)
      paneBuilder.addRow(
        Row.Builder()
          .setTitle("${weather.temperatureC.roundToInt()}°C • ${weather.condition.label(lang)}")
          .addText(
            if (lang == AppLanguage.ENGLISH) {
              "Feels like ${weather.apparentTempC.roundToInt()}°C • Wind ${weather.windSpeedKmh.roundToInt()} km/h $windDir$aqiSuffix"
            } else {
              "Hissedilen ${weather.apparentTempC.roundToInt()}°C • Rüzgar ${weather.windSpeedKmh.roundToInt()} km/s $windDir$aqiSuffix"
            }
          )
          .setImage(carIcon(weather.condition.carIconRes, CarColor.SECONDARY))
          .build()
      )
      paneBuilder.addRow(
        Row.Builder()
          .setTitle(lang.pick("Sürüş & Görüş Durumu", "Driving & Visibility"))
          .addText(weather.condition.drivingAdvice(lang))
          .build()
      )
    } else {
      paneBuilder.addRow(
        Row.Builder()
          .setTitle(lang.pick("Hava Durumu Yükleniyor", "Loading Weather"))
          .addText(
            if (lang == AppLanguage.ENGLISH) {
              "Fetching data for ${data.location.cityName}"
            } else {
              "${data.location.cityName} için veriler alınıyor"
            }
          )
          .setImage(carIcon(R.drawable.ic_car_cloud, CarColor.SECONDARY))
          .build()
      )
    }

    if (kerahat != null) {
      paneBuilder.addRow(
        Row.Builder()
          .setTitle(kerahat.title)
          .addText(kerahat.detail)
          .build()
      )
    } else if (specialDay != null) {
      paneBuilder.addRow(
        Row.Builder()
          .setTitle(specialDay.badgeTitle)
          .addText(specialDay.ramadanHighlight ?: specialDay.subtitle)
          .build()
      )
    }

    paneBuilder.addAction(
      Action.Builder()
        .setTitle(lang.pick("Sesli Oku", "Read Aloud"))
        .setIcon(carIcon(R.drawable.ic_car_speaker))
        .setFlags(Action.FLAG_PRIMARY)
        .setOnClickListener {
          val currentData = repository.dashboard.value
          val summary = voiceManager.buildDrivingSummary(currentData)
          voiceManager.speak(summary)
          CarToast.makeText(
            carContext,
            currentData.language.pick("Sürüş özeti okunuyor", "Reading driving summary"),
            CarToast.LENGTH_SHORT,
          ).show()
        }
        .build()
    )

    paneBuilder.addAction(
      Action.Builder()
        .setTitle(lang.pick("Sesli Komut", "Voice Command"))
        .setIcon(carIcon(R.drawable.ic_car_mic))
        .setOnClickListener {
          screenManager.push(
            VoiceCommandCarScreen(carContext, repository, voiceManager)
          )
        }
        .build()
    )

    val builder = PaneTemplate.Builder(paneBuilder.build())
    if (includeHeader) {
      builder.setTitle("Huzur Hava • ${data.location.cityName}")
        .setHeaderAction(Action.APP_ICON)
    }
    return builder.build()
  }

  private fun buildPrayerListTemplate(data: DashboardData): ListTemplate {
    val lang = data.language
    val countdown = data.computeCountdown()
    val now = System.currentTimeMillis()
    val listBuilder = ItemList.Builder()

    data.prayers.forEach { entry ->
      val isNext = countdown?.nextPrayer?.name == entry.name
      val entryLabel = entry.name.label(lang)
      val subtitle = when {
        isNext -> {
          val rem = PrayerCalculator.formatCountdownShort(countdown.remainingMillis, lang)
          if (lang == AppLanguage.ENGLISH) {
            "Next prayer • $rem left"
          } else {
            "Sıradaki vakit • $rem kaldı"
          }
        }
        entry.epochMillis > now -> {
          val rem = PrayerCalculator.formatCountdownShort(entry.epochMillis - now, lang)
          if (lang == AppLanguage.ENGLISH) "In $rem" else "$rem sonra"
        }
        else -> lang.pick("Tamamlandı", "Passed")
      }
      val iconTint = if (isNext) CarColor.YELLOW else CarColor.DEFAULT
      listBuilder.addItem(
        Row.Builder()
          .setTitle("$entryLabel — ${entry.timeFormatted}")
          .addText(subtitle)
          .setImage(carIcon(R.drawable.ic_car_moon, iconTint))
          .setOnClickListener {
            val spoken = voiceManager.handleTextQuery(
              query = entryLabel,
              data = repository.dashboard.value,
              onRefreshRequested = { scope.launch { repository.refresh() } },
            )
            CarToast.makeText(carContext, spoken, CarToast.LENGTH_SHORT).show()
          }
          .build()
      )
    }

    return ListTemplate.Builder()
      .setSingleList(listBuilder.build())
      .build()
  }

  private fun buildWeatherListTemplate(data: DashboardData): ListTemplate {
    val lang = data.language
    val weather = data.weather
    val listBuilder = ItemList.Builder()

    if (weather != null) {
      val aqiText = weather.airQuality?.let { " • AQI ${it.europeanAqi} (${it.label(lang)})" }.orEmpty()
      listBuilder.addItem(
        Row.Builder()
          .setTitle("${data.location.cityName}: ${weather.temperatureC.roundToInt()}°C • ${weather.condition.label(lang)}$aqiText")
          .addText(weather.condition.drivingAdvice(lang))
          .setImage(carIcon(weather.condition.carIconRes, CarColor.SECONDARY))
          .setOnClickListener {
            voiceManager.handleTextQuery(
              query = lang.pick("hava nasıl", "weather"),
              data = repository.dashboard.value,
              onRefreshRequested = { scope.launch { repository.refresh() } },
            )
          }
          .build()
      )

      val nextDestination = data.savedLocations.firstOrNull {
        !it.cityName.equals(data.location.cityName, ignoreCase = true)
      }
      val hourlyCount = if (nextDestination != null) 3 else 4
      weather.upcomingHourly().take(hourlyCount).forEach { hour ->
        listBuilder.addItem(
          Row.Builder()
            .setTitle("${hour.timeLabel} — ${hour.tempC.roundToInt()}°C")
            .addText(
              if (lang == AppLanguage.ENGLISH) {
                "${hour.condition.label(lang)} • Precip ${hour.precipProb}%"
              } else {
                "${hour.condition.label(lang)} • Yağış %${hour.precipProb}"
              }
            )
            .setImage(carIcon(hour.condition.carIconRes))
            .setOnClickListener {
              voiceManager.speak(
                if (lang == AppLanguage.ENGLISH) {
                  "At ${hour.timeLabel}, temperature ${hour.tempC.roundToInt()} degrees, ${hour.condition.label(lang)}."
                } else {
                  "${hour.timeLabel} itibarıyla sıcaklık ${hour.tempC.roundToInt()} derece, ${hour.condition.label(lang)}."
                }
              )
            }
            .build()
        )
      }

      weather.daily.getOrNull(1)?.let { tomorrow ->
        listBuilder.addItem(
          Row.Builder()
            .setTitle(
              if (lang == AppLanguage.ENGLISH) {
                "Tomorrow: ${tomorrow.minTempC.roundToInt()}° / ${tomorrow.maxTempC.roundToInt()}°C"
              } else {
                "Yarın: ${tomorrow.minTempC.roundToInt()}° / ${tomorrow.maxTempC.roundToInt()}°C"
              }
            )
            .addText(
              if (lang == AppLanguage.ENGLISH) {
                "${tomorrow.condition.label(lang)} • Rain chance ${tomorrow.precipProbMax}%"
              } else {
                "${tomorrow.condition.label(lang)} • Yağış olasılığı %${tomorrow.precipProbMax}"
              }
            )
            .setImage(carIcon(tomorrow.condition.carIconRes))
            .setOnClickListener {
              voiceManager.handleTextQuery(
                query = lang.pick("yarın hava", "tomorrow weather"),
                data = repository.dashboard.value,
                onRefreshRequested = { scope.launch { repository.refresh() } },
              )
            }
            .build()
        )
      }

      if (nextDestination != null) {
        listBuilder.addItem(
          Row.Builder()
            .setTitle(
              if (lang == AppLanguage.ENGLISH) {
                "Destination / Favorite: ${nextDestination.cityName}"
              } else {
                "Varış / Favori: ${nextDestination.cityName}"
              }
            )
            .addText(
              lang.pick(
                "Hava ve vakitlere geçip sesli dinlemek için dokunun",
                "Tap to switch and hear weather & prayer summary",
              )
            )
            .setImage(carIcon(R.drawable.ic_car_refresh, CarColor.YELLOW))
            .setOnClickListener {
              scope.launch {
                repository.switchToSavedLocation(nextDestination)
                voiceManager.speak(voiceManager.buildDrivingSummary(repository.dashboard.value))
                invalidate()
              }
            }
            .build()
        )
      }
    } else {
      listBuilder.addItem(
        Row.Builder()
          .setTitle(lang.pick("Hava durumu yükleniyor", "Loading weather"))
          .addText(lang.pick("Konum verisi bekleniyor...", "Waiting for location data..."))
          .build()
      )
    }

    return ListTemplate.Builder()
      .setSingleList(listBuilder.build())
      .build()
  }

  private fun buildMosqueListTemplate(data: DashboardData): ListTemplate {
    val lang = data.language
    val listBuilder = ItemList.Builder()

    listBuilder.addItem(
      Row.Builder()
        .setTitle(lang.pick("Haritada En Yakın Camileri Ara", "Find Nearest Mosques on Map"))
        .addText(
          if (lang == AppLanguage.ENGLISH) {
            "Start navigation around ${data.location.cityName}"
          } else {
            "${data.location.cityName} çevresinde navigasyon başlat"
          }
        )
        .setImage(carIcon(R.drawable.ic_car_mosque, CarColor.YELLOW))
        .setOnClickListener {
          launchCarNavigation("geo:${data.location.latitude},${data.location.longitude}?q=${lang.pick("cami", "mosque")}")
        }
        .build()
    )

    if (data.nearbyMosques.isEmpty()) {
      listBuilder.addItem(
        Row.Builder()
          .setTitle(
            if (data.isLoadingMosques) {
              lang.pick("Camiler taranıyor...", "Scanning mosques...")
            } else {
              lang.pick("Yakındaki Camileri Tara", "Scan Nearby Mosques")
            }
          )
          .addText(
            lang.pick(
              "Konum çevresindeki camileri listelemek için dokunun",
              "Tap to list mosques near your location",
            )
          )
          .setImage(carIcon(R.drawable.ic_car_refresh))
          .setOnClickListener {
            scope.launch {
              repository.fetchNearbyMosques()
              invalidate()
            }
          }
          .build()
      )
    } else {
      data.nearbyMosques.take(4).forEach { mosque ->
        val dist = DailyInsights.formatDistanceMeters(mosque.distanceMeters, lang)
        listBuilder.addItem(
          Row.Builder()
            .setTitle(mosque.name)
            .addText(
              if (lang == AppLanguage.ENGLISH) {
                "$dist • Tap for directions"
              } else {
                "$dist • Yol tarifi için dokunun"
              }
            )
            .setImage(carIcon(R.drawable.ic_car_mosque))
            .setOnClickListener {
              launchCarNavigation("geo:${mosque.latitude},${mosque.longitude}")
            }
            .build()
        )
      }
    }

    return ListTemplate.Builder()
      .setSingleList(listBuilder.build())
      .build()
  }

  private fun launchCarNavigation(geoUri: String) {
    try {
      val navIntent = Intent(CarContext.ACTION_NAVIGATE, Uri.parse(geoUri))
      carContext.startCarApp(navIntent)
    } catch (_: Exception) {
      val lang = repository.dashboard.value.language
      CarToast.makeText(
        carContext,
        lang.pick("Araç navigasyon uygulaması bulunamadı.", "Car navigation app not found."),
        CarToast.LENGTH_SHORT,
      ).show()
    }
  }

  private fun carIcon(resId: Int, tint: CarColor? = null): CarIcon {
    val builder = CarIcon.Builder(IconCompat.createWithResource(carContext, resId))
    if (tint != null) {
      builder.setTint(tint)
    }
    return builder.build()
  }

  companion object {
    private const val TAB_SUMMARY = "ozet"
    private const val TAB_PRAYERS = "vakitler"
    private const val TAB_WEATHER = "hava"
    private const val TAB_MOSQUES = "camiler"
  }
}
