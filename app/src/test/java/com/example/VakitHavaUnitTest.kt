package com.example

import com.example.domain.CityCatalog
import com.example.domain.DailyInsights
import com.example.domain.PrayerCalculator
import com.example.domain.QuranCatalog
import com.example.domain.QuranPaginator
import com.example.model.AirQualityData
import com.example.model.AppLanguage
import com.example.model.CalculationMethod
import com.example.model.CompassState
import com.example.model.DailyForecast
import com.example.model.DashboardData
import com.example.model.HourlyForecast
import com.example.model.LocationState
import com.example.model.NotificationSettings
import com.example.model.PrayerName
import com.example.model.PrayerTrackerState
import com.example.model.QuranAyah
import com.example.model.QuranBookmark
import com.example.model.QuranReadingProgress
import com.example.model.RevelationType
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

  @Test
  fun `city catalog normalization, fallback search, nearest city, and compass state defaults work`() {
    assertEquals("istanbul", CityCatalog.normalizeTurkishAscii("İstanbul"))
    assertEquals("sanliurfa", CityCatalog.normalizeTurkishAscii("Şanlıurfa"))
    assertEquals("canakkale", CityCatalog.normalizeTurkishAscii("ÇANAKKALE"))

    val izmirResults = CityCatalog.searchFallback("izmir")
    assertTrue(izmirResults.any { it.name == "İzmir" })
    val sanliResults = CityCatalog.searchFallback("Sanli")
    assertTrue(sanliResults.any { it.name == "Şanlıurfa" })
    assertTrue(CityCatalog.searchFallback("a").isEmpty())

    val nearIstanbul = CityCatalog.nearestCity(41.02, 28.99, maxDistanceKm = 45.0)
    assertNotNull(nearIstanbul)
    assertEquals("İstanbul", nearIstanbul!!.name)

    val remoteOcean = CityCatalog.nearestCity(0.0, 0.0, maxDistanceKm = 45.0)
    assertNull(remoteOcean)

    val distIstAnk = CityCatalog.distanceKm(41.0082, 28.9784, 39.9334, 32.8597)
    assertTrue("Expected ~350km between Istanbul and Ankara, got $distIstAnk", distIstAnk in 330.0..380.0)

    val compass = CompassState()
    assertNull(compass.azimuthDeg)
    assertEquals(0, compass.accuracy)
    assertTrue(compass.hasSensor)
    assertEquals(0f, compass.magneticDeclinationDeg, 0.001f)
    assertFalse(compass.needsCalibration)
  }

  @Test
  fun `english localization covers models, prayer times, weather advice, and insights`() {
    assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en"))
    assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("EN"))
    assertEquals(AppLanguage.TURKISH, AppLanguage.fromCode("tr"))
    assertEquals(AppLanguage.TURKISH, AppLanguage.fromCode("fr"))

    assertEquals("Clear & Sunny", WeatherCondition.CLEAR.label(AppLanguage.ENGLISH))
    assertTrue(WeatherCondition.RAIN.drivingAdvice(AppLanguage.ENGLISH).contains("braking distance"))
    assertEquals("Fajr", PrayerName.IMSAK.label(AppLanguage.ENGLISH))
    assertEquals("Maghrib", PrayerName.AKSAM.spoken(AppLanguage.ENGLISH))
    assertEquals("Diyanet (Turkey)", CalculationMethod.DIYANET.displayName(AppLanguage.ENGLISH))

    val aqiGood = AirQualityData(europeanAqi = 18, pm25 = 4.2, pm10 = 8.1)
    assertEquals("Very Good", aqiGood.label(AppLanguage.ENGLISH))
    assertTrue(aqiGood.advice(AppLanguage.ENGLISH).contains("Clean air"))

    assertEquals("1h 1m", PrayerCalculator.formatCountdownShort(3_660_000L, AppLanguage.ENGLISH))
    assertEquals("Ramadan", PrayerCalculator.hijriMonthName(9, AppLanguage.ENGLISH))

    assertEquals("NE", DailyInsights.windCompassShort(45.0, AppLanguage.ENGLISH))
    assertTrue(DailyInsights.windCompassFull(225.0, AppLanguage.ENGLISH).contains("Southwest"))

    val prayers = PrayerCalculator.calculateLocalDayPrayers(
      latitude = 41.0082,
      longitude = 28.9784,
      method = CalculationMethod.DIYANET,
    )
    val gunes = prayers.first { it.name == PrayerName.GUNES }
    val ogle = prayers.first { it.name == PrayerName.OGLE }

    val kerahatEn = DailyInsights.computeKerahatStatus(
      prayers,
      gunes.epochMillis + 15 * 60_000L,
      AppLanguage.ENGLISH,
    )
    assertNotNull(kerahatEn)
    assertTrue(kerahatEn!!.title.contains("Sunrise"))
    assertTrue(kerahatEn.detail.contains("makruh"))

    val ramadanEn = DailyInsights.computeSpecialDayInfo(
      "15 Ramadan 1448",
      prayers,
      ogle.epochMillis,
      AppLanguage.ENGLISH,
    )
    assertNotNull(ramadanEn)
    assertTrue(ramadanEn!!.isRamadan)
    assertTrue(ramadanEn.ramadanHighlight!!.contains("until Iftar"))

    val nowSec = System.currentTimeMillis() / 1000L
    val weather = WeatherData(
      temperatureC = 20.0,
      apparentTempC = 19.0,
      humidityPercent = 45,
      windSpeedKmh = 10.0,
      pressureHpa = 1015,
      uvIndexMax = 6.2,
      condition = WeatherCondition.CLEAR,
      isDay = true,
      hourly = listOf(
        HourlyForecast("15:00", nowSec + 3600L, 21.0, WeatherCondition.CLEAR, 5, true),
      ),
      daily = listOf(
        DailyForecast("2026-12-14", "Mon", WeatherCondition.CLEAR, 12.0, 22.0, 10, 6.2),
        DailyForecast("2026-12-15", "Tue", WeatherCondition.CLEAR, 13.0, 23.0, 5, 6.0),
        DailyForecast("2026-12-16", "Wed", WeatherCondition.CLEAR, 14.0, 24.0, 10, 5.5),
      ),
      updatedAtMillis = System.currentTimeMillis(),
    )
    val adviceEn = DailyInsights.computeWeatherPracticalAdvice(weather, nowSec, AppLanguage.ENGLISH)
    assertTrue(adviceEn.uvLabel.contains("High"))
    assertTrue(adviceEn.carWashTip.contains("ideal"))
    assertTrue(adviceEn.umbrellaTip.contains("No rain"))

    val esmaEn = DailyInsights.dailyEsmaForToday(dayOfYear = 15, language = AppLanguage.ENGLISH)
    assertTrue(esmaEn.meaning.isNotBlank())
    val duasEn = DailyInsights.shortDuas(AppLanguage.ENGLISH)
    assertTrue(duasEn.isNotEmpty())
    assertTrue(duasEn.first().spokenText.isNotBlank())

    val religiousEn = DailyInsights.upcomingReligiousDays(limit = 4, language = AppLanguage.ENGLISH)
    assertEquals(4, religiousEn.size)

    val summaryEn = DailyInsights.computeWeeklyPrayerSummary(
      PrayerTrackerState(),
      days = 7,
      referenceTimeMillis = System.currentTimeMillis(),
      language = AppLanguage.ENGLISH,
    )
    assertEquals("Today", summaryEn.days.last().dayLabel)
  }

  @Test
  fun `quran catalog has 114 surahs, 6236 ayahs, 30 juz, search filters, and offline fallbacks`() {
    assertEquals(114, QuranCatalog.SURAHS.size)
    assertEquals((1..114).toList(), QuranCatalog.SURAHS.map { it.number })
    assertEquals(6236, QuranCatalog.SURAHS.sumOf { it.ayahCount })
    assertEquals(30, QuranCatalog.JUZ_LIST.size)
    assertEquals((1..30).toList(), QuranCatalog.JUZ_LIST.map { it.juzNumber })
    assertTrue(QuranCatalog.JUZ_LIST.all { it.startSurah in 1..114 && it.startAyah >= 1 })

    val yasinByTr = QuranCatalog.searchSurahs("yasin")
    assertEquals(36, yasinByTr.first().number)
    val yasinByNum = QuranCatalog.searchSurahs("36")
    assertEquals(36, yasinByNum.first().number)
    val meccanShort = QuranCatalog.searchSurahs("", revelationFilter = RevelationType.MECCAN, shortOnly = true)
    assertTrue(meccanShort.isNotEmpty())
    assertTrue(meccanShort.all { it.revelationType == RevelationType.MECCAN && it.ayahCount <= 25 })

    val fatiha = QuranCatalog.offlineSurahOrNull(1)
    assertNotNull(fatiha)
    assertEquals(7, fatiha!!.ayahs.size)
    assertTrue(fatiha.ayahs.all { it.arabicText.isNotBlank() && it.translationTr.isNotBlank() && it.translationEn.isNotBlank() })

    val ihlas = QuranCatalog.offlineSurahOrNull(112)
    assertNotNull(ihlas)
    assertEquals(4, ihlas!!.ayahs.size)

    val progress = QuranReadingProgress()
    assertEquals(1, progress.lastSurahNumber)
    assertEquals(1, progress.lastAyahNumber)
    val bookmark = QuranBookmark(36, 1, "Yâsîn", "Ya-Sin", "Yâ-Sîn.", 1000L)
    assertEquals("Yâsîn", bookmark.surahName(AppLanguage.TURKISH))
    assertEquals("Ya-Sin", bookmark.surahName(AppLanguage.ENGLISH))
  }

  @Test
  fun `quran paginator dynamically reflows pages when text height changes and preserves ayah anchor`() {
    val sampleAyahs = (1..12).map { num ->
      QuranAyah(
        numberInSurah = num,
        arabicText = "آية $num",
        translationTr = "Ayet $num",
        translationEn = "Ayah $num",
      )
    }

    val smallFontPages = QuranPaginator.paginate(
      ayahs = sampleAyahs,
      viewportHeightPx = 1000,
      firstPageHeaderHeightPx = 200,
      itemSpacingPx = 10,
    ) { 180 }

    val largeFontPages = QuranPaginator.paginate(
      ayahs = sampleAyahs,
      viewportHeightPx = 1000,
      firstPageHeaderHeightPx = 200,
      itemSpacingPx = 10,
    ) { 360 }

    assertTrue(largeFontPages.size > smallFontPages.size)
    assertEquals(12, smallFontPages.sumOf { it.ayahs.size })
    assertEquals(12, largeFontPages.sumOf { it.ayahs.size })
    assertTrue(smallFontPages.first().isFirstPageOfSurah)
    assertFalse(largeFontPages.last().isFirstPageOfSurah)

    val pageForAyah7 = QuranPaginator.findPageForAyah(largeFontPages, 7)
    assertTrue(largeFontPages[pageForAyah7].ayahs.any { it.numberInSurah == 7 })
  }

  @Test
  fun `update checker parses repository links, compares versions, and maps release metadata`() {
    val fromFullUrl = com.example.domain.GitHubUpdateChecker.parseRepoRef("https://github.com/ornek/huzur-hava")
    assertNotNull(fromFullUrl)
    assertEquals("ornek", fromFullUrl!!.owner)
    assertEquals("huzur-hava", fromFullUrl.repo)

    val fromGitUrl = com.example.domain.GitHubUpdateChecker.parseRepoRef("https://github.com/ornek/huzur-hava.git")
    assertEquals("ornek/huzur-hava", fromGitUrl?.slug)

    val fromSlug = com.example.domain.GitHubUpdateChecker.parseRepoRef("ornek/huzur-hava")
    assertEquals("https://github.com/ornek/huzur-hava", fromSlug?.webUrl)

    assertNull(com.example.domain.GitHubUpdateChecker.parseRepoRef("invalid"))
    assertNull(com.example.domain.GitHubUpdateChecker.parseRepoRef(""))

    assertTrue(com.example.domain.GitHubUpdateChecker.isNewerVersion("v7.1", "7.0"))
    assertTrue(com.example.domain.GitHubUpdateChecker.isNewerVersion("7.0.1", "7.0"))
    assertTrue(com.example.domain.GitHubUpdateChecker.isNewerVersion("v10.0", "9.9.9"))
    assertFalse(com.example.domain.GitHubUpdateChecker.isNewerVersion("v7.0", "7.0"))
    assertFalse(com.example.domain.GitHubUpdateChecker.isNewerVersion("6.9", "7.0"))

    val dto = com.example.data.GitHubReleaseDto(
      tagName = "v7.2",
      name = "Huzur Hava 7.2",
      htmlUrl = "https://github.com/ornek/huzur-hava/releases/tag/v7.2",
      body = "Hata düzeltmeleri ve iyileştirmeler",
      publishedAt = "2026-12-28T10:00:00Z",
      assets = listOf(
        com.example.data.GitHubReleaseAssetDto(
          name = "app-debug.apk",
          browserDownloadUrl = "https://github.com/ornek/huzur-hava/releases/download/v7.2/app-debug.apk",
        )
      ),
    )
    val mapped = com.example.domain.GitHubUpdateChecker.mapReleaseDto(dto, fromFullUrl, "7.0")
    assertTrue(mapped.isNewerThanCurrent)
    assertEquals("app-debug.apk", mapped.apkAssetName)

    val settings = com.example.model.AppUpdateSettings(latestKnownTag = "v7.2")
    assertTrue(settings.hasAvailableUpdate("7.0"))
    assertFalse(settings.hasAvailableUpdate("7.2"))

    val defaultRef = com.example.domain.GitHubUpdateChecker.parseRepoRef(
      com.example.domain.GitHubUpdateChecker.DEFAULT_REPO_URL
    )
    assertEquals("ibrahimebrarakcakoyun/HUZUR-HAVA", defaultRef?.slug)
  }

  @Test
  fun `ramadan iftar repeating alerts trigger only in ramadan at expected intervals`() {
    val baseDay = Calendar.getInstance().apply {
      set(2027, Calendar.FEBRUARY, 15, 0, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }
    fun timeAt(hour: Int, minute: Int): Long = (baseDay.clone() as Calendar).apply {
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, minute)
    }.timeInMillis

    val prayers = listOf(
      com.example.model.PrayerTimeEntry(PrayerName.IMSAK, "İmsak", "06:20", timeAt(6, 20)),
      com.example.model.PrayerTimeEntry(PrayerName.GUNES, "Güneş", "07:50", timeAt(7, 50)),
      com.example.model.PrayerTimeEntry(PrayerName.OGLE, "Öğle", "13:15", timeAt(13, 15)),
      com.example.model.PrayerTimeEntry(PrayerName.IKINDI, "İkindi", "16:10", timeAt(16, 10)),
      com.example.model.PrayerTimeEntry(PrayerName.AKSAM, "Akşam", "18:40", timeAt(18, 40)),
      com.example.model.PrayerTimeEntry(PrayerName.YATSI, "Yatsı", "20:05", timeAt(20, 5)),
    )

    assertTrue(DailyInsights.isRamadanDate(timeAt(12, 0), hijriDateHint = "8 Ramazan 1448"))
    assertTrue(DailyInsights.isRamadanDate(timeAt(12, 0), hijriDateHint = "8 Ramadan 1448"))
    assertFalse(DailyInsights.isRamadanDate(timeAt(12, 0), hijriDateHint = "14 Recep 1448"))

    // Outside Ramadan: never schedules any alert
    assertNull(
      DailyInsights.computeNextRamadanIftarSlot(
        nowMillis = timeAt(12, 0),
        prayers = prayers,
        intervalMinutes = 120,
        isTodayRamadan = false,
      )
    )

    // Every 2 hours during Ramadan (Iftar at 18:40 -> ticks at 08:40, 10:40, 12:40, 14:40, 16:40, 18:40)
    val slotFromNoon = DailyInsights.computeNextRamadanIftarSlot(
      nowMillis = timeAt(12, 0),
      prayers = prayers,
      intervalMinutes = 120,
      isTodayRamadan = true,
    )
    assertNotNull(slotFromNoon)
    assertEquals(timeAt(12, 40), slotFromNoon!!.triggerAtMillis)
    assertEquals(360, slotFromNoon.remainingMinutes)

    val slotAfter1640 = DailyInsights.computeNextRamadanIftarSlot(
      nowMillis = timeAt(16, 45),
      prayers = prayers,
      intervalMinutes = 120,
      isTodayRamadan = true,
    )
    assertNotNull(slotAfter1640)
    assertEquals(timeAt(18, 40), slotAfter1640!!.triggerAtMillis)
    assertEquals(0, slotAfter1640.remainingMinutes)

    // After Iftar: no more slots for today
    assertNull(
      DailyInsights.computeNextRamadanIftarSlot(
        nowMillis = timeAt(18, 45),
        prayers = prayers,
        intervalMinutes = 120,
        isTodayRamadan = true,
      )
    )

    // Iftar-only mode (interval = 0)
    val iftarOnly = DailyInsights.computeNextRamadanIftarSlot(
      nowMillis = timeAt(9, 0),
      prayers = prayers,
      intervalMinutes = 0,
      isTodayRamadan = true,
    )
    assertNotNull(iftarOnly)
    assertEquals(timeAt(18, 40), iftarOnly!!.triggerAtMillis)
    assertEquals(0, iftarOnly.remainingMinutes)

    // Formatting check
    assertEquals("2 saat", DailyInsights.formatIftarRemainingLabel(120, AppLanguage.TURKISH))
    assertEquals("1 hr 30 min", DailyInsights.formatIftarRemainingLabel(90, AppLanguage.ENGLISH))
  }
}
