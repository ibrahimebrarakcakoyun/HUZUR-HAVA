package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.VakitHavaApp
import com.example.data.PreferencesStorage
import com.example.domain.PrayerCalculator
import com.example.model.AppLanguage
import com.example.model.CalculationMethod
import com.example.model.DashboardData
import com.example.model.HourlyForecast
import com.example.model.PrayerName
import com.example.model.PrayerTimeEntry
import com.example.model.WeatherCondition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class VakitHavaWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = VakitHavaWidget()
}

class RefreshWidgetAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    withContext(Dispatchers.IO) {
      val app = context.applicationContext as? VakitHavaApp
      if (app != null) {
        withTimeoutOrNull(8_000L) {
          app.container.repository.refresh(forceGps = true)
        }
      }
    }
    VakitHavaWidget().updateAll(context)
    runCatching { VakitHavaCompactWidget().updateAll(context) }
  }
}

class WidgetSyncWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
  override suspend fun doWork(): Result {
    val app = applicationContext as? VakitHavaApp
    if (app != null) {
      app.container.repository.refresh(forceGps = false)
    }
    runCatching { VakitHavaWidget().updateAll(applicationContext) }
    runCatching { VakitHavaCompactWidget().updateAll(applicationContext) }
    return Result.success()
  }

  companion object {
    private const val PERIODIC_NAME = "vakit_hava_widget_periodic_sync"

    fun schedulePeriodic(
      context: Context,
      intervalMinutes: Int = 30,
      replaceExisting: Boolean = false,
    ) {
      val workManager = WorkManager.getInstance(context)
      if (intervalMinutes <= 0) {
        workManager.cancelUniqueWork(PERIODIC_NAME)
        return
      }
      val clampedMinutes = intervalMinutes.coerceAtLeast(15).toLong()
      val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()
      val work = PeriodicWorkRequestBuilder<WidgetSyncWorker>(clampedMinutes, TimeUnit.MINUTES)
        .setConstraints(constraints)
        .build()
      workManager.enqueueUniquePeriodicWork(
        PERIODIC_NAME,
        if (replaceExisting) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP,
        work,
      )
    }
  }
}

data class WidgetUiModel(
  val cityName: String,
  val tempText: String,
  val condition: WeatherCondition,
  val isDay: Boolean,
  val conditionLabel: String,
  val weatherDetailsLine: String,
  val drivingAdviceLine: String,
  val minMaxText: String,
  val sunriseTime: String,
  val sunsetTime: String,
  val aqiLabel: String,
  val nextPrayerLabel: String,
  val nextPrayerTime: String,
  val remainingMillis: Long?,
  val remainingFallbackText: String,
  val hourly: List<HourlyForecast>,
  val prayers: List<PrayerTimeEntry>,
  val transparencyPercent: Int = 15,
  val themeStyle: String = "ATMOSPHERIC",
  val showSunriseAndAqi: Boolean = true,
  val showWeatherAdviceTicker: Boolean = true,
  val performanceMode: Boolean = false,
  val language: AppLanguage = AppLanguage.TURKISH,
  val updatedTimeText: String = "",
)

private data class WidgetColors(
  val card: ColorProvider,
  val cardSoft: ColorProvider,
  val gold: ColorProvider,
  val sky: ColorProvider,
  val primary: ColorProvider,
  val muted: ColorProvider,
)

class VakitHavaWidget : GlanceAppWidget() {

  override val sizeMode: SizeMode = SizeMode.Responsive(RESPONSIVE_SIZES)

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val model = withContext(Dispatchers.IO) {
      loadSharedWidgetModel(context)
    }

    provideContent {
      GlanceTheme {
        val size = LocalSize.current
        WidgetContent(model = model, size = size)
      }
    }
  }

  override fun onCompositionError(
    context: Context,
    glanceId: GlanceId,
    appWidgetId: Int,
    throwable: Throwable,
  ) {
    val fallback = RemoteViews(context.packageName, android.R.layout.simple_list_item_1).apply {
      setTextViewText(android.R.id.text1, "Huzur Hava yükleniyor...")
    }
    AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
  }

  internal suspend fun loadSharedWidgetModel(context: Context): WidgetUiModel {
    val storage = PreferencesStorage(context)
    val snapshot = storage.getCachedSnapshot()
    val widgetSettings = storage.getWidgetSettings()
    val performanceMode = storage.getPerformanceMode()
    val language = storage.getAppLanguage()
    val location = snapshot?.location ?: storage.getLocation()
    val method = CalculationMethod.fromApiId(snapshot?.methodId ?: storage.getMethod().apiId)
    val prayers = snapshot?.prayers?.takeIf { it.isNotEmpty() }
      ?: PrayerCalculator.calculateLocalDayPrayers(location.latitude, location.longitude, method)
    val tomorrowImsak = snapshot?.tomorrowImsak
      ?: PrayerCalculator.calculateLocalDayPrayers(
        location.latitude,
        location.longitude,
        method,
        dayOffset = 1,
      ).firstOrNull()

    val dashboard = DashboardData(
      location = location,
      method = method,
      weather = snapshot?.weather,
      prayers = prayers,
      tomorrowImsak = tomorrowImsak,
      hijriDate = snapshot?.hijriDate.orEmpty(),
      qiblaBearingDeg = snapshot?.qiblaBearingDeg ?: 151.0,
      language = language,
    )
    val countdown = dashboard.computeCountdown()
    val weather = snapshot?.weather
    val nowSec = System.currentTimeMillis() / 1000L
    val upcomingHourly = weather?.upcomingHourly(nowSec)
      ?.take(5)
      .orEmpty()

    val todayDaily = weather?.daily?.firstOrNull()
    val minMax = if (todayDaily != null) {
      "${todayDaily.minTempC.roundToInt()}° / ${todayDaily.maxTempC.roundToInt()}°"
    } else ""

    val detailsLine = if (weather != null) {
      language.pick(
        "Hissedilen ${weather.apparentTempC.roundToInt()}° • Nem %${weather.humidityPercent} • ${weather.windSpeedKmh.roundToInt()} km/s",
        "Feels like ${weather.apparentTempC.roundToInt()}° • Humidity ${weather.humidityPercent}% • ${weather.windSpeedKmh.roundToInt()} km/h",
      )
    } else {
      language.pick("Hava verisi güncelleniyor...", "Updating weather data...")
    }

    val condition = weather?.condition ?: WeatherCondition.PARTLY_CLOUDY
    val isDay = weather?.isDay ?: true
    val sunrise = prayers.firstOrNull { it.name == PrayerName.GUNES }?.timeFormatted ?: "--:--"
    val sunset = prayers.firstOrNull { it.name == PrayerName.AKSAM }?.timeFormatted ?: "--:--"
    val aqiLabel = weather?.airQuality?.let { "AQI ${it.europeanAqi} (${it.label(language)})" }.orEmpty()
    val updatedTimeText = weather?.updatedAtMillis?.takeIf { it > 0L }?.let { millis ->
      SimpleDateFormat("HH:mm", language.locale).format(Date(millis))
    }.orEmpty()

    return WidgetUiModel(
      cityName = location.cityName,
      tempText = weather?.let { "${it.temperatureC.roundToInt()}°" } ?: "--°",
      condition = condition,
      isDay = isDay,
      conditionLabel = weather?.condition?.label(language) ?: language.pick("Güncelleniyor", "Updating"),
      weatherDetailsLine = detailsLine,
      drivingAdviceLine = condition.drivingAdvice(language),
      minMaxText = minMax,
      sunriseTime = sunrise,
      sunsetTime = sunset,
      aqiLabel = aqiLabel,
      nextPrayerLabel = countdown?.nextPrayer?.name?.label(language) ?: language.pick("Vakit", "Prayer"),
      nextPrayerTime = countdown?.nextPrayer?.timeFormatted ?: "--:--",
      remainingMillis = countdown?.remainingMillis,
      remainingFallbackText = countdown?.let {
        PrayerCalculator.formatCountdownShort(it.remainingMillis, language)
      } ?: "--",
      hourly = upcomingHourly,
      prayers = prayers,
      transparencyPercent = widgetSettings.transparencyPercent,
      themeStyle = widgetSettings.themeStyle,
      showSunriseAndAqi = widgetSettings.showSunriseAndAqi,
      showWeatherAdviceTicker = widgetSettings.showWeatherAdviceTicker,
      performanceMode = performanceMode,
      language = language,
      updatedTimeText = updatedTimeText,
    )
  }

  internal fun weatherAnimLayoutRes(condition: WeatherCondition, isDay: Boolean): Int =
    when (condition) {
      WeatherCondition.CLEAR -> if (isDay) R.layout.widget_weather_sun else R.layout.widget_weather_night
      WeatherCondition.THUNDERSTORM -> R.layout.widget_weather_storm
      WeatherCondition.RAIN, WeatherCondition.DRIZZLE -> R.layout.widget_weather_rain
      WeatherCondition.SNOW -> R.layout.widget_weather_snow
      WeatherCondition.FOG -> R.layout.widget_weather_fog
      else -> R.layout.widget_weather_cloud
    }

  internal fun weatherBgDrawableRes(condition: WeatherCondition, isDay: Boolean): Int =
    when (condition) {
      WeatherCondition.CLEAR -> if (isDay) R.drawable.bg_widget_sun else R.drawable.bg_widget_night
      WeatherCondition.THUNDERSTORM -> R.drawable.bg_widget_storm
      WeatherCondition.RAIN, WeatherCondition.DRIZZLE -> R.drawable.bg_widget_rain
      WeatherCondition.SNOW -> R.drawable.bg_widget_snow
      WeatherCondition.FOG -> R.drawable.bg_widget_fog
      WeatherCondition.CLOUDY, WeatherCondition.PARTLY_CLOUDY ->
        if (isDay) R.drawable.bg_widget_cloudy else R.drawable.bg_widget_night
    }

  internal fun weatherBgBaseColor(condition: WeatherCondition, isDay: Boolean): Color =
    when (condition) {
      WeatherCondition.CLEAR -> if (isDay) Color(0xFF15579B) else Color(0xFF0D1E3F)
      WeatherCondition.THUNDERSTORM -> Color(0xFF141B33)
      WeatherCondition.RAIN, WeatherCondition.DRIZZLE -> Color(0xFF153252)
      WeatherCondition.SNOW -> Color(0xFF2A507D)
      WeatherCondition.FOG -> Color(0xFF32475E)
      WeatherCondition.CLOUDY, WeatherCondition.PARTLY_CLOUDY ->
        if (isDay) Color(0xFF223E63) else Color(0xFF0D1E3F)
    }

  internal fun weatherBgAnimLayoutRes(condition: WeatherCondition, isDay: Boolean): Int =
    when (condition) {
      WeatherCondition.CLEAR -> if (isDay) R.layout.widget_bg_anim_sun else R.layout.widget_bg_anim_night
      WeatherCondition.THUNDERSTORM -> R.layout.widget_bg_anim_storm
      WeatherCondition.RAIN, WeatherCondition.DRIZZLE -> R.layout.widget_bg_anim_rain
      WeatherCondition.SNOW -> R.layout.widget_bg_anim_snow
      WeatherCondition.FOG -> R.layout.widget_bg_anim_fog
      WeatherCondition.CLOUDY, WeatherCondition.PARTLY_CLOUDY -> R.layout.widget_bg_anim_cloudy
    }

  @Composable
  private fun WidgetContent(model: WidgetUiModel, size: DpSize) {
    val context = LocalContext.current
    val pkg = context.packageName

    val isLightGlass = model.themeStyle == "GLASS_LIGHT"
    val isDarkGlass = model.themeStyle == "GLASS_DARK"
    val opacityScale = (1f - (model.transparencyPercent.coerceIn(0, 45) / 100f)).coerceIn(0.50f, 1f)

    val palette = when {
      isLightGlass -> WidgetColors(
        card = ColorProvider(Color(0xFFFFFFFF).copy(alpha = (0.76f * opacityScale).coerceIn(0.45f, 0.88f))),
        cardSoft = ColorProvider(Color(0xFFE2E8F0).copy(alpha = (0.72f * opacityScale).coerceIn(0.40f, 0.82f))),
        gold = ColorProvider(Color(0xFFB45309)),
        sky = ColorProvider(Color(0xFF0284C7)),
        primary = ColorProvider(Color(0xFF0F172A)),
        muted = ColorProvider(Color(0xFF475569)),
      )
      isDarkGlass -> WidgetColors(
        card = ColorProvider(Color(0xFF1E293B).copy(alpha = (0.82f * opacityScale).coerceIn(0.40f, 0.86f))),
        cardSoft = ColorProvider(Color(0xFF0F172A).copy(alpha = (0.74f * opacityScale).coerceIn(0.32f, 0.80f))),
        gold = ColorProvider(Color(0xFFF6B94E)),
        sky = ColorProvider(Color(0xFF7DD3FC)),
        primary = ColorProvider(Color(0xFFF8FAFC)),
        muted = ColorProvider(Color(0xFFCBD5E1)),
      )
      else -> {
        val (cardColorHex, cardSoftHex, accentHex) = when (model.condition) {
          WeatherCondition.CLEAR -> if (model.isDay) {
            Triple(0x9E194C85L, 0x82143B6BL, 0xFFFBBF24L)
          } else {
            Triple(0xA613264AL, 0x8A0E1D3AL, 0xFF7DD3FCL)
          }
          WeatherCondition.THUNDERSTORM -> Triple(0xAB1C2240L, 0x8C151A33L, 0xFFFDE047L)
          WeatherCondition.RAIN, WeatherCondition.DRIZZLE -> Triple(0xA6123359L, 0x880E2745L, 0xFF7DD3FCL)
          WeatherCondition.SNOW -> Triple(0x9E264B75L, 0x821D3A5CL, 0xFFE0F2FEL)
          WeatherCondition.FOG -> Triple(0xA62B3E54L, 0x8A213144L, 0xFFE2E8F0L)
          WeatherCondition.CLOUDY, WeatherCondition.PARTLY_CLOUDY ->
            Triple(0xA41B355CL, 0x88142947L, 0xFF7DD3FCL)
        }
        WidgetColors(
          card = ColorProvider(Color(cardColorHex).let { it.copy(alpha = (it.alpha * opacityScale).coerceIn(0.35f, 0.85f)) }),
          cardSoft = ColorProvider(Color(cardSoftHex).let { it.copy(alpha = (it.alpha * opacityScale).coerceIn(0.28f, 0.78f)) }),
          gold = ColorProvider(Color(0xFFF6B94E)),
          sky = ColorProvider(Color(accentHex)),
          primary = ColorProvider(Color(0xFFF8FAFC)),
          muted = ColorProvider(Color(0xFFCBD5E1)),
        )
      }
    }
    val (cardColor, cardSoftColor, goldColor, skyColor, textPrimary, textMuted) = palette

    val isWide = size.width >= 200.dp
    val showHourly = size.height >= 145.dp && model.hourly.isNotEmpty()
    val showFullPrayers = size.height >= 195.dp && model.prayers.isNotEmpty()

    val rootBgModifier = when {
      isLightGlass -> GlanceModifier.background(
        ColorProvider(Color(0xFFF1F5F9).copy(alpha = (0.94f * opacityScale).coerceIn(0.52f, 0.94f)))
      )
      isDarkGlass -> GlanceModifier.background(
        ColorProvider(Color(0xFF090F1D).copy(alpha = (0.90f * opacityScale).coerceIn(0.48f, 0.92f)))
      )
      model.transparencyPercent <= 5 -> GlanceModifier.background(
        ImageProvider(weatherBgDrawableRes(model.condition, model.isDay))
      )
      else -> GlanceModifier.background(
        ColorProvider(weatherBgBaseColor(model.condition, model.isDay).copy(alpha = opacityScale))
      )
    }

    val clockTextColorInt = if (isLightGlass) 0xFF0284C7.toInt() else 0xFF7DD3FC.toInt()
    val tickerLine1ColorInt = if (isLightGlass) 0xFF334155.toInt() else 0xFFCBD5E1.toInt()
    val tickerLine2ColorInt = if (isLightGlass) 0xFF0284C7.toInt() else 0xFF7DD3FC.toInt()
    val chronoColorInt = if (isLightGlass) 0xFFB45309.toInt() else 0xFFF6B94E.toInt()

    Box(
      modifier = GlanceModifier
        .fillMaxSize()
        .cornerRadius(22.dp)
        .then(rootBgModifier),
    ) {
      if (!isLightGlass && !model.performanceMode) {
        // Full-widget animated weather background layer
        Box(
          modifier = GlanceModifier.fillMaxSize(),
          contentAlignment = Alignment.Center,
        ) {
          AndroidRemoteViews(
            remoteViews = RemoteViews(pkg, weatherBgAnimLayoutRes(model.condition, model.isDay)),
          )
        }
      }

      Column(
        modifier = GlanceModifier
          .fillMaxSize()
          .clickable(actionStartActivity<MainActivity>())
          .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
      ) {
      // Top row: Weather Icon + City + Live Ticking Clock + Temp + Refresh
      Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = GlanceModifier.size(28.dp),
          contentAlignment = Alignment.Center,
        ) {
          if (model.performanceMode) {
            Image(
              provider = ImageProvider(model.condition.carIconRes),
              contentDescription = model.conditionLabel,
              colorFilter = ColorFilter.tint(skyColor),
              modifier = GlanceModifier.size(22.dp),
            )
          } else {
            AndroidRemoteViews(
              remoteViews = RemoteViews(pkg, weatherAnimLayoutRes(model.condition, model.isDay)),
            )
          }
        }
        Spacer(modifier = GlanceModifier.width(8.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = model.cityName,
              style = TextStyle(
                color = textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
              ),
              maxLines = 1,
            )
            if (isWide && model.minMaxText.isNotBlank()) {
              Spacer(modifier = GlanceModifier.width(6.dp))
              Text(
                text = model.minMaxText,
                style = TextStyle(
                  color = skyColor,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
              )
            }
          }
          if (isWide) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              val clockRv = RemoteViews(pkg, R.layout.widget_live_clock).apply {
                setTextColor(R.id.widget_live_clock, clockTextColorInt)
              }
              AndroidRemoteViews(remoteViews = clockRv)
              Spacer(modifier = GlanceModifier.width(6.dp))
              Text(
                text = if (model.updatedTimeText.isNotBlank()) {
                  "• ${model.conditionLabel} (${model.updatedTimeText})"
                } else {
                  "• ${model.conditionLabel}"
                },
                style = TextStyle(color = textMuted, fontSize = 11.sp),
                maxLines = 1,
              )
            }
          }
        }
        Text(
          text = model.tempText,
          style = TextStyle(
            color = textPrimary,
            fontSize = if (isWide) 22.sp else 19.sp,
            fontWeight = FontWeight.Bold,
          ),
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        Box(
          modifier = GlanceModifier
            .size(28.dp)
            .cornerRadius(14.dp)
            .background(cardColor)
            .clickable(actionRunCallback<RefreshWidgetAction>()),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            provider = ImageProvider(R.drawable.ic_car_refresh),
            contentDescription = model.language.pick("Yenile", "Refresh"),
            colorFilter = ColorFilter.tint(skyColor),
            modifier = GlanceModifier.size(14.dp),
          )
        }
      }

      // ViewFlipper ticker or static text in Performance Mode
      if (isWide && model.showWeatherAdviceTicker) {
        Spacer(modifier = GlanceModifier.height(4.dp))
        if (model.performanceMode) {
          Text(
            text = model.weatherDetailsLine,
            style = TextStyle(color = textMuted, fontSize = 10.sp),
            maxLines = 1,
          )
        } else {
          val tickerRv = RemoteViews(pkg, R.layout.widget_weather_ticker).apply {
            setTextViewText(R.id.widget_ticker_line1, model.weatherDetailsLine)
            setTextViewText(R.id.widget_ticker_line2, model.drivingAdviceLine)
            setTextColor(R.id.widget_ticker_line1, tickerLine1ColorInt)
            setTextColor(R.id.widget_ticker_line2, tickerLine2ColorInt)
          }
          Box(
            modifier = GlanceModifier.fillMaxWidth().height(16.dp),
            contentAlignment = Alignment.CenterStart,
          ) {
            AndroidRemoteViews(remoteViews = tickerRv)
          }
        }
      }

      if (isWide && model.showSunriseAndAqi) {
        Spacer(modifier = GlanceModifier.height(3.dp))
        val sunAqiText = buildString {
          append(
            model.language.pick(
              "Doğuş ${model.sunriseTime} • Batış ${model.sunsetTime}",
              "Sunrise ${model.sunriseTime} • Sunset ${model.sunsetTime}",
            )
          )
          if (model.aqiLabel.isNotBlank()) append(" • ${model.aqiLabel}")
        }
        Text(
          text = sunAqiText,
          style = TextStyle(color = skyColor, fontSize = 10.sp, fontWeight = FontWeight.Medium),
          maxLines = 1,
        )
      }

      Spacer(modifier = GlanceModifier.height(6.dp))

      // Hourly Weather Forecast strip
      if (showHourly) {
        val hourlyItems = if (size.width >= 250.dp) model.hourly.take(5) else model.hourly.take(4)
        Row(
          modifier = GlanceModifier
            .fillMaxWidth()
            .cornerRadius(14.dp)
            .background(cardSoftColor)
            .padding(horizontal = 6.dp, vertical = 6.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          hourlyItems.forEach { hour ->
            Column(
              modifier = GlanceModifier
                .defaultWeight()
                .padding(horizontal = 2.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = hour.timeLabel,
                style = TextStyle(
                  color = textMuted,
                  fontSize = 10.sp,
                ),
                maxLines = 1,
              )
              Spacer(modifier = GlanceModifier.height(2.dp))
              Image(
                provider = ImageProvider(hour.condition.carIconRes),
                contentDescription = hour.condition.label(model.language),
                colorFilter = ColorFilter.tint(skyColor),
                modifier = GlanceModifier.size(15.dp),
              )
              Spacer(modifier = GlanceModifier.height(2.dp))
              Text(
                text = if (hour.precipProb > 0) {
                  val probStr = model.language.pick("%${hour.precipProb}", "${hour.precipProb}%")
                  "${hour.tempC.roundToInt()}° $probStr"
                } else {
                  "${hour.tempC.roundToInt()}°"
                },
                style = TextStyle(
                  color = textPrimary,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
              )
            }
          }
        }
        Spacer(modifier = GlanceModifier.height(6.dp))
      }

      // Highlighted Next Prayer Banner with Animated Moon & Live Ticking Countdown Chronometer
      Row(
        modifier = GlanceModifier
          .fillMaxWidth()
          .cornerRadius(14.dp)
          .background(cardColor)
          .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = GlanceModifier.size(20.dp),
          contentAlignment = Alignment.Center,
        ) {
          if (model.performanceMode) {
            Image(
              provider = ImageProvider(R.drawable.ic_car_moon),
              contentDescription = model.nextPrayerLabel,
              colorFilter = ColorFilter.tint(goldColor),
              modifier = GlanceModifier.size(16.dp),
            )
          } else {
            AndroidRemoteViews(
              remoteViews = RemoteViews(pkg, R.layout.widget_prayer_moon),
            )
          }
        }
        Spacer(modifier = GlanceModifier.width(8.dp))
        Text(
          text = "${model.nextPrayerLabel} • ${model.nextPrayerTime}",
          style = TextStyle(
            color = textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
          ),
          maxLines = 1,
          modifier = GlanceModifier.defaultWeight(),
        )
        val rem = model.remainingMillis
        if (rem != null && rem in 1_000L..86_400_000L) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            val countdownRv = RemoteViews(pkg, R.layout.widget_prayer_countdown).apply {
              setTextColor(R.id.widget_prayer_chronometer, chronoColorInt)
              setChronometerCountDown(R.id.widget_prayer_chronometer, true)
              setChronometer(
                R.id.widget_prayer_chronometer,
                SystemClock.elapsedRealtime() + rem,
                null,
                true,
              )
            }
            AndroidRemoteViews(remoteViews = countdownRv)
            Text(
              text = model.language.pick(" kaldı", " left"),
              style = TextStyle(
                color = goldColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
              ),
              maxLines = 1,
            )
          }
        } else {
          Text(
            text = "${model.remainingFallbackText} ${model.language.pick("kaldı", "left")}",
            style = TextStyle(
              color = goldColor,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
          )
        }
      }

      // Expanded prayer strip when widget is tall
      if (showFullPrayers) {
        Spacer(modifier = GlanceModifier.height(6.dp))
        Row(
          modifier = GlanceModifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          model.prayers.forEach { entry ->
            val localizedLabel = entry.name.label(model.language)
            val isNext = localizedLabel == model.nextPrayerLabel
            Column(
              modifier = GlanceModifier
                .defaultWeight()
                .padding(horizontal = 2.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = localizedLabel,
                style = TextStyle(
                  color = if (isNext) goldColor else textMuted,
                  fontSize = 10.sp,
                  fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
                ),
                maxLines = 1,
              )
              Text(
                text = entry.timeFormatted,
                style = TextStyle(
                  color = if (isNext) goldColor else textPrimary,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
              )
            }
          }
        }
      }
    }
    }
  }

  companion object {
    private val RESPONSIVE_SIZES = setOf(
      DpSize(130.dp, 100.dp),
      DpSize(240.dp, 110.dp),
      DpSize(260.dp, 155.dp),
      DpSize(280.dp, 205.dp),
    )
  }
}
