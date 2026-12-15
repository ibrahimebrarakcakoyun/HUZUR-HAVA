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
          .setTitle("Özet")
          .setIcon(carIcon(R.drawable.ic_car_clock))
          .build()
      )
      .addTab(
        Tab.Builder()
          .setContentId(TAB_PRAYERS)
          .setTitle("İbadet")
          .setIcon(carIcon(R.drawable.ic_car_moon))
          .build()
      )
      .addTab(
        Tab.Builder()
          .setContentId(TAB_WEATHER)
          .setTitle("Hava")
          .setIcon(carIcon(R.drawable.ic_car_weather))
          .build()
      )
      .addTab(
        Tab.Builder()
          .setContentId(TAB_MOSQUES)
          .setTitle("Camiler")
          .setIcon(carIcon(R.drawable.ic_car_mosque))
          .build()
      )
      .setTabContents(TabContents.Builder(embeddedTemplate).build())
      .setActiveTabContentId(activeTabId)
      .build()
  }

  private fun buildSummaryPane(data: DashboardData, includeHeader: Boolean): PaneTemplate {
    val paneBuilder = Pane.Builder()
    val now = System.currentTimeMillis()
    val countdown = data.computeCountdown(now)
    val weather = data.weather
    val kerahat = DailyInsights.computeKerahatStatus(data.prayers, now)
    val specialDay = DailyInsights.computeSpecialDayInfo(data.hijriDate, data.prayers, now)

    if (countdown != null) {
      val remaining = PrayerCalculator.formatCountdownShort(countdown.remainingMillis)
      paneBuilder.addRow(
        Row.Builder()
          .setTitle("${countdown.nextPrayer.labelTr} Vaktine $remaining")
          .addText("Vakit Saati: ${countdown.nextPrayer.timeFormatted} • ${data.location.cityName}")
          .setImage(carIcon(R.drawable.ic_car_moon, CarColor.YELLOW))
          .build()
      )
    } else {
      paneBuilder.addRow(
        Row.Builder()
          .setTitle("Namaz Vakitleri")
          .addText("Vakit verisi hazırlanıyor...")
          .setImage(carIcon(R.drawable.ic_car_moon, CarColor.YELLOW))
          .build()
      )
    }

    if (weather != null) {
      val aqiSuffix = weather.airQuality?.let { " • AQI ${it.europeanAqi} (${it.labelTr})" }.orEmpty()
      val windDir = DailyInsights.windCompassShortTr(weather.windDirectionDeg)
      paneBuilder.addRow(
        Row.Builder()
          .setTitle("${weather.temperatureC.roundToInt()}°C • ${weather.condition.labelTr}")
          .addText(
            "Hissedilen ${weather.apparentTempC.roundToInt()}°C • Rüzgar ${weather.windSpeedKmh.roundToInt()} km/s $windDir$aqiSuffix"
          )
          .setImage(carIcon(weather.condition.carIconRes, CarColor.SECONDARY))
          .build()
      )
      paneBuilder.addRow(
        Row.Builder()
          .setTitle("Sürüş & Görüş Durumu")
          .addText(weather.condition.drivingAdviceTr)
          .build()
      )
    } else {
      paneBuilder.addRow(
        Row.Builder()
          .setTitle("Hava Durumu Yükleniyor")
          .addText("${data.location.cityName} için veriler alınıyor")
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
        .setTitle("Sesli Oku")
        .setIcon(carIcon(R.drawable.ic_car_speaker))
        .setFlags(Action.FLAG_PRIMARY)
        .setOnClickListener {
          val summary = voiceManager.buildDrivingSummary(repository.dashboard.value)
          voiceManager.speak(summary)
          CarToast.makeText(carContext, "Sürüş özeti okunuyor", CarToast.LENGTH_SHORT).show()
        }
        .build()
    )

    paneBuilder.addAction(
      Action.Builder()
        .setTitle("Sesli Komut")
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
    val countdown = data.computeCountdown()
    val now = System.currentTimeMillis()
    val listBuilder = ItemList.Builder()

    data.prayers.forEach { entry ->
      val isNext = countdown?.nextPrayer?.name == entry.name
      val subtitle = when {
        isNext -> {
          val rem = PrayerCalculator.formatCountdownShort(countdown.remainingMillis)
          "Sıradaki vakit • $rem kaldı"
        }
        entry.epochMillis > now -> {
          val rem = PrayerCalculator.formatCountdownShort(entry.epochMillis - now)
          "$rem sonra"
        }
        else -> "Tamamlandı"
      }
      val iconTint = if (isNext) CarColor.YELLOW else CarColor.DEFAULT
      listBuilder.addItem(
        Row.Builder()
          .setTitle("${entry.labelTr} — ${entry.timeFormatted}")
          .addText(subtitle)
          .setImage(carIcon(R.drawable.ic_car_moon, iconTint))
          .setOnClickListener {
            val spoken = voiceManager.handleTextQuery(
              query = entry.labelTr,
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
    val weather = data.weather
    val listBuilder = ItemList.Builder()

    if (weather != null) {
      val aqiText = weather.airQuality?.let { " • AQI ${it.europeanAqi} (${it.labelTr})" }.orEmpty()
      listBuilder.addItem(
        Row.Builder()
          .setTitle("${data.location.cityName}: ${weather.temperatureC.roundToInt()}°C • ${weather.condition.labelTr}$aqiText")
          .addText(weather.condition.drivingAdviceTr)
          .setImage(carIcon(weather.condition.carIconRes, CarColor.SECONDARY))
          .setOnClickListener {
            voiceManager.handleTextQuery(
              query = "hava nasıl",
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
            .addText("${hour.condition.labelTr} • Yağış %${hour.precipProb}")
            .setImage(carIcon(hour.condition.carIconRes))
            .setOnClickListener {
              voiceManager.speak(
                "${hour.timeLabel} itibarıyla sıcaklık ${hour.tempC.roundToInt()} derece, ${hour.condition.labelTr}."
              )
            }
            .build()
        )
      }

      weather.daily.getOrNull(1)?.let { tomorrow ->
        listBuilder.addItem(
          Row.Builder()
            .setTitle("Yarın: ${tomorrow.minTempC.roundToInt()}° / ${tomorrow.maxTempC.roundToInt()}°C")
            .addText("${tomorrow.condition.labelTr} • Yağış olasılığı %${tomorrow.precipProbMax}")
            .setImage(carIcon(tomorrow.condition.carIconRes))
            .setOnClickListener {
              voiceManager.handleTextQuery(
                query = "yarın hava",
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
            .setTitle("Varış / Favori: ${nextDestination.cityName}")
            .addText("Hava ve vakitlere geçip sesli dinlemek için dokunun")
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
          .setTitle("Hava durumu yükleniyor")
          .addText("Konum verisi bekleniyor...")
          .build()
      )
    }

    return ListTemplate.Builder()
      .setSingleList(listBuilder.build())
      .build()
  }

  private fun buildMosqueListTemplate(data: DashboardData): ListTemplate {
    val listBuilder = ItemList.Builder()

    listBuilder.addItem(
      Row.Builder()
        .setTitle("Haritada En Yakın Camileri Ara")
        .addText("${data.location.cityName} çevresinde navigasyon başlat")
        .setImage(carIcon(R.drawable.ic_car_mosque, CarColor.YELLOW))
        .setOnClickListener {
          launchCarNavigation("geo:${data.location.latitude},${data.location.longitude}?q=cami")
        }
        .build()
    )

    if (data.nearbyMosques.isEmpty()) {
      listBuilder.addItem(
        Row.Builder()
          .setTitle(if (data.isLoadingMosques) "Camiler taranıyor..." else "Yakındaki Camileri Tara")
          .addText("Konum çevresindeki camileri listelemek için dokunun")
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
        val dist = DailyInsights.formatDistanceMeters(mosque.distanceMeters)
        listBuilder.addItem(
          Row.Builder()
            .setTitle(mosque.name)
            .addText("$dist • Yol tarifi için dokunun")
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
      CarToast.makeText(carContext, "Araç navigasyon uygulaması bulunamadı.", CarToast.LENGTH_SHORT).show()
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
