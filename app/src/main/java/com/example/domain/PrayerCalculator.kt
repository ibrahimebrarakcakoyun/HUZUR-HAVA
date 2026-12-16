package com.example.domain

import com.example.model.AppLanguage
import com.example.model.CalculationMethod
import com.example.model.PrayerName
import com.example.model.PrayerTimeEntry
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

object PrayerCalculator {
  private const val KAABA_LAT = 21.422487
  private const val KAABA_LON = 39.826206

  fun computeQiblaBearing(latitude: Double, longitude: Double): Double {
    val latRad = Math.toRadians(latitude)
    val lonRad = Math.toRadians(longitude)
    val kLatRad = Math.toRadians(KAABA_LAT)
    val kLonRad = Math.toRadians(KAABA_LON)
    val dLon = kLonRad - lonRad
    val y = sin(dLon) * cos(kLatRad)
    val x = cos(latRad) * sin(kLatRad) - sin(latRad) * cos(kLatRad) * cos(dLon)
    val deg = Math.toDegrees(atan2(y, x))
    return (deg + 360.0) % 360.0
  }

  fun calculateLocalDayPrayers(
    latitude: Double,
    longitude: Double,
    method: CalculationMethod,
    dayOffset: Int = 0,
    displayTimeZone: TimeZone? = null,
  ): List<PrayerTimeEntry> {
    val tz = displayTimeZone ?: run {
      val localOffsetHours = TimeZone.getDefault().rawOffset / 3_600_000.0
      val solarOffsetHours = (longitude / 15.0).roundToInt()
      if (kotlin.math.abs(localOffsetHours - solarOffsetHours) <= 2.5) {
        TimeZone.getDefault()
      } else {
        val sign = if (solarOffsetHours >= 0) "+" else "-"
        TimeZone.getTimeZone("GMT$sign${kotlin.math.abs(solarOffsetHours)}")
      }
    }

    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
      add(Calendar.DAY_OF_YEAR, dayOffset)
    }
    val year = utcCal.get(Calendar.YEAR)
    val month = utcCal.get(Calendar.MONTH) + 1
    val day = utcCal.get(Calendar.DAY_OF_MONTH)

    val jd = julianDate(year, month, day) - longitude / (15.0 * 24.0)
    val (declination, eqTime) = sunPosition(jd)

    val fajrAngle = when (method) {
      CalculationMethod.DIYANET -> 18.0
      CalculationMethod.MWL -> 18.0
      CalculationMethod.UMM_AL_QURA -> 18.5
      CalculationMethod.ISNA -> 15.0
      CalculationMethod.EGYPT -> 19.5
    }
    val ishaAngle = when (method) {
      CalculationMethod.DIYANET -> 17.0
      CalculationMethod.MWL -> 17.0
      CalculationMethod.UMM_AL_QURA -> 0.0
      CalculationMethod.ISNA -> 15.0
      CalculationMethod.EGYPT -> 17.5
    }

    // Compute exact solar times in UTC hours so ordering is strictly preserved worldwide
    val dhuhrUtc = 12.0 - longitude / 15.0 - eqTime
    val sunriseUtc = dhuhrUtc - sunAngleTime(latitude, declination, 0.833)
    val sunsetUtc = dhuhrUtc + sunAngleTime(latitude, declination, 0.833)
    val fajrUtc = dhuhrUtc - sunAngleTime(latitude, declination, fajrAngle)
    val asrUtc = dhuhrUtc + asrTime(latitude, declination)
    val ishaUtc = if (method == CalculationMethod.UMM_AL_QURA) {
      sunsetUtc + 1.5
    } else {
      dhuhrUtc + sunAngleTime(latitude, declination, ishaAngle)
    }

    val dayStartUtcMillis = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
      set(year, month - 1, day, 0, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    return listOf(
      buildUtcEntry(PrayerName.IMSAK, fajrUtc, dayStartUtcMillis, tz),
      buildUtcEntry(PrayerName.GUNES, sunriseUtc, dayStartUtcMillis, tz),
      buildUtcEntry(PrayerName.OGLE, dhuhrUtc + (2.0 / 60.0), dayStartUtcMillis, tz),
      buildUtcEntry(PrayerName.IKINDI, asrUtc, dayStartUtcMillis, tz),
      buildUtcEntry(PrayerName.AKSAM, sunsetUtc + (3.0 / 60.0), dayStartUtcMillis, tz),
      buildUtcEntry(PrayerName.YATSI, ishaUtc, dayStartUtcMillis, tz),
    )
  }

  private fun buildUtcEntry(
    name: PrayerName,
    utcHours: Double,
    dayStartUtcMillis: Long,
    displayTz: TimeZone,
  ): PrayerTimeEntry {
    val epochMillis = dayStartUtcMillis + (utcHours * 3_600_000.0).toLong()
    val fmt = SimpleDateFormat("HH:mm", Locale.US).apply {
      timeZone = displayTz
    }
    return PrayerTimeEntry(
      name = name,
      labelTr = name.labelTr,
      timeFormatted = fmt.format(Date(epochMillis)),
      epochMillis = epochMillis,
    )
  }

  private fun julianDate(year: Int, month: Int, day: Int): Double {
    var y = year
    var m = month
    if (m <= 2) {
      y -= 1
      m += 12
    }
    val a = floor(y / 100.0)
    val b = 2 - a + floor(a / 4.0)
    return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
  }

  private fun sunPosition(jd: Double): Pair<Double, Double> {
    val d = jd - 2451545.0
    val g = fixAngle(357.529 + 0.98560028 * d)
    val q = fixAngle(280.459 + 0.98564736 * d)
    val l = fixAngle(q + 1.915 * sin(Math.toRadians(g)) + 0.020 * sin(Math.toRadians(2 * g)))
    val e = 23.439 - 0.00000036 * d
    val ra = Math.toDegrees(
      atan2(cos(Math.toRadians(e)) * sin(Math.toRadians(l)), cos(Math.toRadians(l)))
    ) / 15.0
    var eqt = q / 15.0 - fixHour(ra)
    if (eqt > 12.0) eqt -= 24.0
    if (eqt < -12.0) eqt += 24.0
    val decl = Math.toDegrees(asin(sin(Math.toRadians(e)) * sin(Math.toRadians(l))))
    return decl to eqt
  }

  private fun sunAngleTime(lat: Double, decl: Double, angle: Double): Double {
    val latRad = Math.toRadians(lat)
    val declRad = Math.toRadians(decl)
    val angleRad = Math.toRadians(-angle)
    val cosVal = ((sin(angleRad) - sin(latRad) * sin(declRad)) / (cos(latRad) * cos(declRad)))
      .coerceIn(-0.999, 0.999)
    return Math.toDegrees(acos(cosVal)) / 15.0
  }

  private fun asrTime(lat: Double, decl: Double): Double {
    val sunAltitudeRad = atan(1.0 / (1.0 + tan(Math.toRadians(kotlin.math.abs(lat - decl)))))
    val latRad = Math.toRadians(lat)
    val declRad = Math.toRadians(decl)
    val cosVal = ((sin(sunAltitudeRad) - sin(latRad) * sin(declRad)) /
      (cos(latRad) * cos(declRad))).coerceIn(-0.999, 0.999)
    return Math.toDegrees(acos(cosVal)) / 15.0
  }

  private fun fixAngle(a: Double): Double = ((a % 360.0) + 360.0) % 360.0
  private fun fixHour(a: Double): Double = ((a % 24.0) + 24.0) % 24.0

  fun hijriMonthNameTr(monthNumber: Int): String =
    hijriMonthName(monthNumber, AppLanguage.TURKISH)

  fun hijriMonthName(monthNumber: Int, language: AppLanguage = AppLanguage.TURKISH): String =
    if (language == AppLanguage.ENGLISH) {
      when (monthNumber) {
        1 -> "Muharram"
        2 -> "Safar"
        3 -> "Rabi' al-Awwal"
        4 -> "Rabi' al-Thani"
        5 -> "Jumada al-Awwal"
        6 -> "Jumada al-Thani"
        7 -> "Rajab"
        8 -> "Sha'ban"
        9 -> "Ramadan"
        10 -> "Shawwal"
        11 -> "Dhu al-Qi'dah"
        12 -> "Dhu al-Hijjah"
        else -> ""
      }
    } else {
      when (monthNumber) {
        1 -> "Muharrem"
        2 -> "Safer"
        3 -> "Rebiülevvel"
        4 -> "Rebiülahir"
        5 -> "Cemaziyelevvel"
        6 -> "Cemaziyelahir"
        7 -> "Recep"
        8 -> "Şaban"
        9 -> "Ramazan"
        10 -> "Şevval"
        11 -> "Zilkade"
        12 -> "Zilhicce"
        else -> ""
      }
    }

  fun formatCountdownShort(
    remainingMillis: Long,
    language: AppLanguage = AppLanguage.TURKISH,
  ): String {
    val totalMinutes = (remainingMillis / 60_000L).coerceAtLeast(0L)
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (language == AppLanguage.ENGLISH) {
      when {
        hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
        hours > 0 -> "${hours}h"
        minutes > 0 -> "${minutes}m"
        else -> "under 1m"
      }
    } else {
      when {
        hours > 0 && minutes > 0 -> "${hours} sa ${minutes} dk"
        hours > 0 -> "${hours} sa"
        minutes > 0 -> "${minutes} dk"
        else -> "1 dk'dan az"
      }
    }
  }

  fun formatCountdownHms(remainingMillis: Long): String {
    val totalSeconds = (remainingMillis / 1000L).coerceAtLeast(0L)
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
  }
}
