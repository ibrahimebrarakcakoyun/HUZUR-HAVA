package com.example

import com.example.domain.DailyInsights
import com.example.domain.PrayerCalculator
import com.example.model.AirQualityData
import com.example.model.CalculationMethod
import com.example.model.DailyForecast
import com.example.model.DashboardData
import com.example.model.HourlyForecast
import com.example.model.LocationState
import com.example.model.NotificationSettings
import com.example.model.PrayerName
import com.example.model.PrayerTrackerState
import com.example.model.WeatherCondition
import com.example.model.WeatherData
import com.example.model.WidgetSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class VakitHavaUnitTest {

  @Test
  fun `qibla bearing for istanbul is southeast around 151 degrees`() {
    val bearing = PrayerCalculator.computeQiblaBearing(41.0082, 28.9784)
    assertTrue("Expected ~151 deg, got $bearing", bearing in 148.0..155.0)
  }

  @Test
  fun `local prayer calculation returns six ordered prayer times`() {
    val prayers = PrayerCalculator.calculateLocalDayPrayers(
      latitude = 41.0082,
      longitude = 28.9784,
      method = CalculationMethod.DIYANET,
    )
    assertEquals(6, prayers.size)
    assertEquals(PrayerName.IMSAK, prayers[0].name)
    assertEquals(PrayerName.YATSI, prayers[5].name)
    for (i in 0 until prayers.size - 1) {
      assertTrue(prayers[i].epochMillis < prayers[i + 1].epochMillis)
    }
  }

  @Test
  fun `countdown computes next prayer and rolls over to tomorrow imsak after yatsi`() {
    val prayers = PrayerCalculator.calculateLocalDayPrayers(
      latitude = 41.0082,
      longitude = 28.9784,
      method = CalculationMethod.DIYANET,
    )
    val tomorrowImsak = PrayerCalculator.calculateLocalDayPrayers(
      latitude = 41.0082,
      longitude = 28.9784,
      method = CalculationMethod.DIYANET,
      dayOffset = 1,
    ).first()

    val data = DashboardData(
      location = LocationState(41.0082, 28.9784, "İstanbul", "Türkiye", true),
      method = CalculationMethod.DIYANET,
      weather = null,
      prayers = prayers,
      tomorrowImsak = tomorrowImsak,
      hijriDate = "14 Recep 1448",
      qiblaBearingDeg = 151.0,
    )

    val midDay = prayers[2].epochMillis + 60_000L
    val midCountdown = data.computeCountdown(midDay)
    assertNotNull(midCountdown)
    assertEquals(PrayerName.IKINDI, midCountdown!!.nextPrayer.name)

    val afterYatsi = prayers.last().epochMillis + 60_000L
    val rolloverCountdown = data.computeCountdown(afterYatsi)
    assertNotNull(rolloverCountdown)
    assertEquals(PrayerName.IMSAK, rolloverCountdown!!.nextPrayer.name)
  }

  @Test
  fun `wmo weather codes map accurately`() {
    assertEquals(WeatherCondition.CLEAR, WeatherCondition.fromWmoCode(0))
    assertEquals(WeatherCondition.RAIN, WeatherCondition.fromWmoCode(63))
    assertEquals(WeatherCondition.SNOW, WeatherCondition.fromWmoCode(73))
    assertEquals(WeatherCondition.THUNDERSTORM, WeatherCondition.fromWmoCode(95))
  }

  @Test
  fun `kerahat status detects sunrise and pre-maghrib windows accurately`() {
    val prayers = PrayerCalculator.calculateLocalDayPrayers(
      latitude = 41.0082,
      longitude = 28.9784,
      method = CalculationMethod.DIYANET,
    )
    val gunes = prayers.first { it.name == PrayerName.GUNES }
    val ogle = prayers.first { it.name == PrayerName.OGLE }
    val aksam = prayers.first { it.name == PrayerName.AKSAM }

    val duringSunriseKerahat = DailyInsights.computeKerahatStatus(prayers, gunes.epochMillis + 15 * 60_000L)
    assertNotNull(duringSunriseKerahat)
    assertTrue(duringSunriseKerahat!!.isInKerahat)

    val outsideKerahat = DailyInsights.computeKerahatStatus(prayers, ogle.epochMillis + 30 * 60_000L)
    assertNull(outsideKerahat)

    val beforeSunsetKerahat = DailyInsights.computeKerahatStatus(prayers, aksam.epochMillis - 10 * 60_000L)
    assertNotNull(beforeSunsetKerahat)
    assertTrue(beforeSunsetKerahat!!.minutesLeft in 10..11)
  }

  @Test
  fun `special day info detects ramadan and kandil highlights`() {
    val prayers = PrayerCalculator.calculateLocalDayPrayers(
      latitude = 41.0082,
      longitude = 28.9784,
      method = CalculationMethod.DIYANET,
    )
    val ogle = prayers.first { it.name == PrayerName.OGLE }
    val ramadanDay = DailyInsights.computeSpecialDayInfo("15 Ramazan 1448", prayers, ogle.epochMillis)
    assertNotNull(ramadanDay)
    assertTrue(ramadanDay!!.isRamadan)
    assertNotNull(ramadanDay.ramadanHighlight)
    assertTrue(ramadanDay.ramadanHighlight!!.contains("İftara"))

    val kadir = DailyInsights.computeSpecialDayInfo("27 Ramazan 1448", prayers, ogle.epochMillis)
    assertNotNull(kadir)
    assertTrue(kadir!!.badgeTitle.contains("Kadir"))
  }

  @Test
  fun `weather practical advice and daylight summary calculate valid values`() {
    val prayers = PrayerCalculator.calculateLocalDayPrayers(
      latitude = 41.0082,
      longitude = 28.9784,
      method = CalculationMethod.DIYANET,
    )
    val gunes = prayers.first { it.name == PrayerName.GUNES }
    val daylight = DailyInsights.computeDaylightSummary(prayers, gunes.epochMillis + 3_600_000L)
    assertNotNull(daylight)
    assertTrue(daylight!!.isDaylightNow)
    assertTrue(daylight.progress in 0f..1f)

    val nowSec = System.currentTimeMillis() / 1000L
    val weather = WeatherData(
      temperatureC = 19.0,
      apparentTempC = 18.0,
      humidityPercent = 50,
      windSpeedKmh = 12.0,
      pressureHpa = 1016,
      uvIndexMax = 6.5,
      condition = WeatherCondition.CLEAR,
      isDay = true,
      hourly = listOf(
        HourlyForecast("10:00", nowSec - 7200L, 15.0, WeatherCondition.RAIN, 80, true),
        HourlyForecast("11:00", nowSec - 3600L, 16.0, WeatherCondition.RAIN, 70, true),
        HourlyForecast("14:00", nowSec + 3600L, 20.0, WeatherCondition.CLEAR, 10, true),
        HourlyForecast("15:00", nowSec + 7200L, 21.0, WeatherCondition.CLEAR, 5, true),
      ),
      daily = listOf(
        DailyForecast("2026-12-14", "Pzt", WeatherCondition.CLEAR, 12.0, 22.0, 10, 6.5),
        DailyForecast("2026-12-15", "Sal", WeatherCondition.CLEAR, 13.0, 23.0, 5, 6.0),
        DailyForecast("2026-12-16", "Çar", WeatherCondition.PARTLY_CLOUDY, 14.0, 24.0, 15, 5.5),
      ),
      updatedAtMillis = System.currentTimeMillis(),
    )
    val upcoming = weather.upcomingHourly(nowSec)
    assertEquals(2, upcoming.size)
    assertEquals("14:00", upcoming.first().timeLabel)

    val advice = DailyInsights.computeWeatherPracticalAdvice(weather, nowSec)
    assertTrue(advice.uvLabel.contains("Yüksek"))
    assertTrue(advice.carWashTip.contains("ideal"))
    assertFalse(advice.umbrellaTip.isBlank())
    assertTrue(advice.umbrellaTip.contains("beklenmiyor"))

    val dist = DailyInsights.haversineMeters(41.0082, 28.9784, 41.0054, 28.9768)
    assertTrue("Expected ~330m, got $dist", dist in 250..450)
  }

  @Test
  fun `wind compass, air quality, monthly imsakiye, and religious days compute cleanly`() {
    assertEquals("K", DailyInsights.windCompassShortTr(0.0))
    assertEquals("D", DailyInsights.windCompassShortTr(90.0))
    assertEquals("GB", DailyInsights.windCompassShortTr(225.0))
    assertTrue(DailyInsights.windCompassFullTr(45.0).contains("Kuzeydoğu"))

    val aqiGood = AirQualityData(europeanAqi = 18, pm25 = 4.2, pm10 = 8.1)
    assertEquals("Çok İyi", aqiGood.labelTr)
    val aqiBad = AirQualityData(europeanAqi = 85, pm25 = 40.0, pm10 = 60.0)
    assertEquals("Kötü", aqiBad.labelTr)

    val imsakiye = DailyInsights.generateMonthlyImsakiye(41.0082, 28.9784, CalculationMethod.DIYANET, 30)
    assertEquals(30, imsakiye.size)
    assertTrue(imsakiye.first().isToday)
    assertFalse(imsakiye.last().isToday)

    val religiousDays = DailyInsights.upcomingReligiousDays(limit = 6)
    assertEquals(6, religiousDays.size)
    assertTrue(religiousDays.all { it.title.isNotBlank() && it.daysAway >= 0 })

    val tracker = PrayerTrackerState(kazaSabah = 3, kazaOgle = 2, kazaVitir = 1)
    assertEquals(6, tracker.totalKaza)
  }

  @Test
  fun `esma list, short duas, alert styles, and weekly prayer stats work accurately`() {
    assertTrue(DailyInsights.ESMA_LIST.size >= 10)
    val esma = DailyInsights.dailyEsmaForToday(dayOfYear = 15)
    assertTrue(esma.name.isNotBlank() && esma.arabic.isNotBlank() && esma.zikirTarget > 0)

    assertTrue(DailyInsights.SHORT_DUAS.size >= 5)
    assertTrue(DailyInsights.SHORT_DUAS.all { it.spokenText.isNotBlank() && it.arabic.isNotBlank() })

    assertEquals("SILENT", NotificationSettings(soundEnabled = false, alertStyle = "SOUND").effectiveAlertStyle())
    assertEquals("VIBRATE", NotificationSettings(soundEnabled = false, alertStyle = "VIBRATE").effectiveAlertStyle())
    assertEquals("CHIME", NotificationSettings(soundEnabled = true, alertStyle = "CHIME").effectiveAlertStyle())

    val now = System.currentTimeMillis()
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val yesterdayCal = Calendar.getInstance().apply {
      timeInMillis = now
      add(Calendar.DAY_OF_YEAR, -1)
    }
    val yesterdayIso = fmt.format(yesterdayCal.time)
    val tracker = PrayerTrackerState(
      dateIso = fmt.format(Calendar.getInstance().apply { timeInMillis = now }.time),
      completedPrayers = listOf("IMSAK", "OGLE", "IKINDI", "AKSAM"),
      dailyGoal = 4,
      weeklyHistory = mapOf(yesterdayIso to 5),
    )
    val summary = DailyInsights.computeWeeklyPrayerSummary(tracker, days = 7, referenceTimeMillis = now)
    assertEquals(7, summary.days.size)
    assertEquals(9, summary.totalCompleted)
    assertEquals(28, summary.totalTarget)
    assertEquals(2, summary.goalMetDays)
    assertTrue(summary.days.last().isToday)
    assertEquals(4, summary.days.last().count)
  }

  @Test
  fun `performance mode and widget auto refresh defaults and configurations work`() {
    val defaultWidget = WidgetSettings()
    assertEquals(30, defaultWidget.autoRefreshMinutes)
    assertEquals(0, defaultWidget.copy(autoRefreshMinutes = 0).autoRefreshMinutes)
    assertEquals(60, defaultWidget.copy(autoRefreshMinutes = 60).autoRefreshMinutes)

    val dashboard = DashboardData(
      location = LocationState(41.0082, 28.9784, "İstanbul", "Türkiye", true),
      method = CalculationMethod.DIYANET,
      weather = null,
      prayers = emptyList(),
      tomorrowImsak = null,
      hijriDate = "",
      qiblaBearingDeg = 151.0,
    )
    assertFalse(dashboard.performanceMode)
    assertTrue(dashboard.copy(performanceMode = true).performanceMode)
  }
}
