package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.PreferencesStorage
import com.example.domain.DailyInsights
import com.example.domain.PrayerCalculator
import com.example.model.AppLanguage
import com.example.model.CalculationMethod
import com.example.model.NotificationSettings
import com.example.model.PrayerTimeEntry
import com.example.model.WeatherCondition
import com.example.model.WeatherData
import java.util.Calendar
import kotlin.math.roundToInt

object VakitNotificationHelper {
  const val CHANNEL_PRAYER_SOUND = "vakit_alerts_sound"
  const val CHANNEL_PRAYER_CHIME = "vakit_alerts_chime"
  const val CHANNEL_PRAYER_VIBRATE = "vakit_alerts_vibrate"
  const val CHANNEL_PRAYER_SILENT = "vakit_alerts_silent"
  const val CHANNEL_WEATHER = "weather_briefings"
  const val CHANNEL_APP_UPDATES = "app_updates"
  const val EXTRA_OPEN_UPDATE_SETTINGS = "extra_open_update_settings"
  const val ACTION_RAMADAN_IFTAR = "com.example.action.RAMADAN_IFTAR_ALERT"

  private const val REQ_NEXT_PRAYER = 2101
  private const val REQ_RAMADAN_IFTAR = 2102
  private const val NOTIF_ID_PRAYER = 4101
  private const val NOTIF_ID_BRIEFING = 4102
  private const val NOTIF_ID_WEATHER_WARN = 4103
  private const val NOTIF_ID_APP_UPDATE = 4104
  private const val NOTIF_ID_RAMADAN_IFTAR = 4105

  fun ensureChannels(context: Context, language: AppLanguage = AppLanguage.TURKISH) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

    val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    val chimeUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) ?: soundUri
    val notifAttrs = AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_NOTIFICATION)
      .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
      .build()

    val prayerSound = NotificationChannel(
      CHANNEL_PRAYER_SOUND,
      language.pick("İbadet Hatırlatıcıları (Sesli)", "Prayer Reminders (Sound)"),
      NotificationManager.IMPORTANCE_HIGH,
    ).apply {
      description = language.pick(
        "Vakit girmeden önce veya tam vakitte bildirim sesiyle hatırlatma",
        "Remind before or at prayer time with notification sound",
      )
      setSound(soundUri, notifAttrs)
      enableVibration(true)
    }

    val prayerChime = NotificationChannel(
      CHANNEL_PRAYER_CHIME,
      language.pick("İbadet Hatırlatıcıları (Zil / Melodi)", "Prayer Reminders (Chime / Melody)"),
      NotificationManager.IMPORTANCE_HIGH,
    ).apply {
      description = language.pick(
        "Vakit girdiğinde daha belirgin melodi/zil uyarısı",
        "Distinct chime/melody alert when prayer time arrives",
      )
      setSound(chimeUri, notifAttrs)
      enableVibration(true)
      vibrationPattern = longArrayOf(0L, 260L, 140L, 260L)
    }

    val prayerVibrate = NotificationChannel(
      CHANNEL_PRAYER_VIBRATE,
      language.pick("İbadet Hatırlatıcıları (Yalnızca Titreşim)", "Prayer Reminders (Vibrate Only)"),
      NotificationManager.IMPORTANCE_HIGH,
    ).apply {
      description = language.pick(
        "Sessiz ama titreşimli vakit hatırlatması",
        "Silent prayer reminder with vibration only",
      )
      setSound(null, null)
      enableVibration(true)
      vibrationPattern = longArrayOf(0L, 240L, 120L, 240L)
    }

    val prayerSilent = NotificationChannel(
      CHANNEL_PRAYER_SILENT,
      language.pick("İbadet Hatırlatıcıları (Sessiz)", "Prayer Reminders (Silent)"),
      NotificationManager.IMPORTANCE_DEFAULT,
    ).apply {
      description = language.pick(
        "Ses ve titreşim olmadan sessiz vakit bildirimi",
        "Silent prayer notification without sound or vibration",
      )
      setSound(null, null)
      enableVibration(false)
    }

    val weatherChannel = NotificationChannel(
      CHANNEL_WEATHER,
      language.pick("Hava Uyarıları & Sabah Özeti", "Weather Alerts & Morning Briefing"),
      NotificationManager.IMPORTANCE_DEFAULT,
    ).apply {
      description = language.pick(
        "Yağış, don/fırtına uyarıları ve günlük hava özeti",
        "Rain, frost/storm warnings and daily weather summary",
      )
    }

    val updatesChannel = NotificationChannel(
      CHANNEL_APP_UPDATES,
      language.pick("Uygulama Güncellemeleri", "App Updates"),
      NotificationManager.IMPORTANCE_DEFAULT,
    ).apply {
      description = language.pick(
        "Yeni Huzur Hava sürümü yayınlandığında bilgilendir",
        "Notify when a new Huzur Hava release is published",
      )
    }

    manager.createNotificationChannels(
      listOf(prayerSound, prayerChime, prayerVibrate, prayerSilent, weatherChannel, updatesChannel)
    )
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
  }

  fun scheduleNextPrayerAlert(
    context: Context,
    prayers: List<PrayerTimeEntry>,
    tomorrowImsak: PrayerTimeEntry?,
    settings: NotificationSettings,
    cityName: String,
    language: AppLanguage = AppLanguage.TURKISH,
  ) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val cancelIntent = Intent(context, PrayerAlarmReceiver::class.java)
    val cancelPending = PendingIntent.getBroadcast(
      context,
      REQ_NEXT_PRAYER,
      cancelIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    alarmManager.cancel(cancelPending)

    if (!settings.prayerAlertsEnabled || prayers.isEmpty()) return

    val now = System.currentTimeMillis()
    val leadMillis = settings.minutesBeforePrayer.coerceAtLeast(0) * 60_000L
    val candidates = buildList {
      addAll(prayers)
      if (tomorrowImsak != null) add(tomorrowImsak)
    }

    val nextTarget = candidates.firstOrNull { entry ->
      (entry.epochMillis - leadMillis) > now + 5_000L
    } ?: return

    val triggerAt = nextTarget.epochMillis - leadMillis
    val fireIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
      putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_NAME, nextTarget.name.name)
      putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_LABEL, nextTarget.name.label(language))
      putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TIME, nextTarget.timeFormatted)
      putExtra(PrayerAlarmReceiver.EXTRA_MINUTES_BEFORE, settings.minutesBeforePrayer)
      putExtra(PrayerAlarmReceiver.EXTRA_CITY_NAME, cityName)
      putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_EPOCH, nextTarget.epochMillis)
    }
    val pending = PendingIntent.getBroadcast(
      context,
      REQ_NEXT_PRAYER,
      fireIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    runCatching {
      alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
    }
  }

  fun showPrayerReminderNotification(
    context: Context,
    prayerLabel: String,
    prayerTime: String,
    minutesBefore: Int,
    cityName: String,
    alertStyle: String = "SOUND",
    language: AppLanguage = AppLanguage.TURKISH,
  ) {
    if (!hasNotificationPermission(context)) return
    ensureChannels(context, language)
    val channelId = when (alertStyle) {
      "CHIME" -> CHANNEL_PRAYER_CHIME
      "VIBRATE" -> CHANNEL_PRAYER_VIBRATE
      "SILENT" -> CHANNEL_PRAYER_SILENT
      else -> CHANNEL_PRAYER_SOUND
    }
    val priority = if (alertStyle == "SILENT") NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH
    val title = if (minutesBefore <= 0) {
      language.pick("$prayerLabel Vakti Girdi ($prayerTime)", "$prayerLabel Time ($prayerTime)")
    } else {
      language.pick("$prayerLabel Vaktine $minutesBefore dk Kaldı", "$minutesBefore min until $prayerLabel")
    }
    val body = language.pick(
      "$cityName • $prayerLabel vakti saat $prayerTime",
      "$cityName • $prayerLabel at $prayerTime",
    )

    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val contentIntent = PendingIntent.getActivity(
      context,
      NOTIF_ID_PRAYER,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val builder = NotificationCompat.Builder(context, channelId)
      .setSmallIcon(R.drawable.ic_car_moon)
      .setContentTitle(title)
      .setContentText(body)
      .setPriority(priority)
      .setAutoCancel(true)
      .setContentIntent(contentIntent)

    if (alertStyle == "SILENT") {
      builder.setSilent(true)
    }

    runCatching {
      NotificationManagerCompat.from(context).notify(NOTIF_ID_PRAYER, builder.build())
    }
  }

  fun scheduleNextRamadanIftarAlert(
    context: Context,
    latitude: Double,
    longitude: Double,
    method: CalculationMethod,
    todayPrayers: List<PrayerTimeEntry>,
    todayHijriDate: String,
    settings: NotificationSettings,
    cityName: String,
    language: AppLanguage = AppLanguage.TURKISH,
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val cancelIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
      action = ACTION_RAMADAN_IFTAR
    }
    val cancelPending = PendingIntent.getBroadcast(
      context,
      REQ_RAMADAN_IFTAR,
      cancelIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    alarmManager.cancel(cancelPending)

    if (!settings.ramadanIftarAlertEnabled) return

    var nextSlot = DailyInsights.computeNextRamadanIftarSlot(
      nowMillis = nowMillis,
      prayers = todayPrayers,
      intervalMinutes = settings.ramadanIftarIntervalMinutes,
      isTodayRamadan = DailyInsights.isRamadanDate(nowMillis, todayHijriDate),
    )

    if (nextSlot == null) {
      val scanCal = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
      for (offset in 1..370) {
        scanCal.add(Calendar.DAY_OF_YEAR, 1)
        if (!DailyInsights.isRamadanDate(scanCal.timeInMillis)) continue
        val dayPrayers = PrayerCalculator.calculateLocalDayPrayers(
          latitude = latitude,
          longitude = longitude,
          method = method,
          dayOffset = offset,
        )
        val candidate = DailyInsights.computeNextRamadanIftarSlot(
          nowMillis = scanCal.timeInMillis,
          prayers = dayPrayers,
          intervalMinutes = settings.ramadanIftarIntervalMinutes,
          isTodayRamadan = true,
        )
        if (candidate != null && candidate.triggerAtMillis > nowMillis + 5_000L) {
          nextSlot = candidate
          break
        }
      }
    }

    val target = nextSlot ?: return
    val fireIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
      action = ACTION_RAMADAN_IFTAR
      putExtra(PrayerAlarmReceiver.EXTRA_IFTAR_TIME, target.iftarTimeFormatted)
      putExtra(PrayerAlarmReceiver.EXTRA_IFTAR_EPOCH, target.iftarEpochMillis)
      putExtra(PrayerAlarmReceiver.EXTRA_IFTAR_REMAINING_MINUTES, target.remainingMinutes)
      putExtra(PrayerAlarmReceiver.EXTRA_CITY_NAME, cityName)
    }
    val pending = PendingIntent.getBroadcast(
      context,
      REQ_RAMADAN_IFTAR,
      fireIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    runCatching {
      alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, target.triggerAtMillis, pending)
    }
  }

  fun showRamadanIftarNotification(
    context: Context,
    iftarTime: String,
    remainingMinutes: Int,
    cityName: String,
    alertStyle: String = "SOUND",
    language: AppLanguage = AppLanguage.TURKISH,
  ) {
    if (!hasNotificationPermission(context)) return
    ensureChannels(context, language)
    val channelId = when (alertStyle) {
      "CHIME" -> CHANNEL_PRAYER_CHIME
      "VIBRATE" -> CHANNEL_PRAYER_VIBRATE
      "SILENT" -> CHANNEL_PRAYER_SILENT
      else -> CHANNEL_PRAYER_SOUND
    }
    val priority = if (alertStyle == "SILENT") NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH
    val title = if (remainingMinutes <= 0) {
      language.pick("İftar Vakti! ($iftarTime)", "Iftar Time! ($iftarTime)")
    } else {
      val remLabel = DailyInsights.formatIftarRemainingLabel(remainingMinutes, language)
      language.pick("İftara $remLabel Kaldı", "$remLabel until Iftar")
    }
    val body = if (remainingMinutes <= 0) {
      language.pick(
        "$cityName • Hayırlı iftarlar! Akşam ezanı vakti girdi.",
        "$cityName • Ramadan Mubarak! Maghrib prayer time has arrived.",
      )
    } else {
      language.pick(
        "$cityName • İftar / Akşam saati: $iftarTime",
        "$cityName • Iftar / Maghrib time: $iftarTime",
      )
    }

    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val contentIntent = PendingIntent.getActivity(
      context,
      NOTIF_ID_RAMADAN_IFTAR,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val builder = NotificationCompat.Builder(context, channelId)
      .setSmallIcon(R.drawable.ic_car_moon)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(priority)
      .setAutoCancel(true)
      .setContentIntent(contentIntent)

    if (alertStyle == "SILENT") {
      builder.setSilent(true)
    }

    runCatching {
      NotificationManagerCompat.from(context).notify(NOTIF_ID_RAMADAN_IFTAR, builder.build())
    }
  }

  suspend fun checkAndDispatchPeriodicNotifications(
    context: Context,
    storage: PreferencesStorage,
    weather: WeatherData?,
    prayers: List<PrayerTimeEntry>,
    tomorrowImsak: PrayerTimeEntry?,
    cityName: String,
    language: AppLanguage = AppLanguage.TURKISH,
    latitude: Double = PreferencesStorage.DEFAULT_LAT,
    longitude: Double = PreferencesStorage.DEFAULT_LON,
    method: CalculationMethod = CalculationMethod.DIYANET,
    hijriDate: String = "",
  ) {
    val settings = storage.getNotificationSettings()
    if (!hasNotificationPermission(context)) return
    ensureChannels(context, language)

    if (settings.prayerAlertsEnabled) {
      scheduleNextPrayerAlert(context, prayers, tomorrowImsak, settings, cityName, language)
    }
    if (settings.ramadanIftarAlertEnabled) {
      scheduleNextRamadanIftarAlert(
        context = context,
        latitude = latitude,
        longitude = longitude,
        method = method,
        todayPrayers = prayers,
        todayHijriDate = hijriDate,
        settings = settings,
        cityName = cityName,
        language = language,
      )
    }

    val cal = Calendar.getInstance()
    val dayKey = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    val notified = storage.getLastNotifiedKeys()

    // Morning summary between 07:00 and 10:00 once per day
    if (settings.morningBriefingEnabled && hour in 7..9 && weather != null) {
      val morningKey = "morning_$dayKey"
      if (!notified.contains(morningKey)) {
        val next = prayers.firstOrNull { it.epochMillis > System.currentTimeMillis() }
        val prayerSummary = next?.let {
          language.pick(
            "Sıradaki vakit: ${it.name.label(language)} (${it.timeFormatted})",
            "Next prayer: ${it.name.label(language)} (${it.timeFormatted})",
          )
        } ?: ""
        val advice = when (weather.condition) {
          WeatherCondition.RAIN, WeatherCondition.DRIZZLE, WeatherCondition.THUNDERSTORM ->
            language.pick("Şemsiyeni unutma!", "Don't forget your umbrella!")
          WeatherCondition.SNOW ->
            language.pick("Buzlanmaya dikkat et.", "Watch out for icy roads.")
          else ->
            language.pick("Keyifli bir gün dileriz.", "Wishing you a pleasant day.")
        }
        postWeatherNotification(
          context = context,
          id = NOTIF_ID_BRIEFING,
          title = language.pick(
            "Günaydın $cityName • ${weather.temperatureC.roundToInt()}° (${weather.condition.label(language)})",
            "Good morning $cityName • ${weather.temperatureC.roundToInt()}° (${weather.condition.label(language)})",
          ),
          text = "$advice $prayerSummary".trim(),
          language = language,
        )
        storage.markNotifiedKey(morningKey)
      }
    }

    // Severe / adverse weather alert once per condition per day
    if (settings.weatherWarningsEnabled && weather != null) {
      val isSevere = weather.condition == WeatherCondition.THUNDERSTORM ||
        weather.condition == WeatherCondition.SNOW ||
        weather.condition == WeatherCondition.FOG ||
        weather.temperatureC <= 1.0 ||
        weather.windSpeedKmh >= 42.0
      if (isSevere) {
        val warnKey = "warn_${dayKey}_${weather.condition.name}"
        if (!notified.contains(warnKey)) {
          val title = when {
            weather.temperatureC <= 1.0 -> language.pick(
              "$cityName Don & Buzlanma Uyarısı (${weather.temperatureC.roundToInt()}°)",
              "$cityName Frost & Ice Warning (${weather.temperatureC.roundToInt()}°)",
            )
            weather.windSpeedKmh >= 42.0 -> language.pick(
              "$cityName Kuvvetli Rüzgar (${weather.windSpeedKmh.roundToInt()} km/s)",
              "$cityName Strong Wind (${weather.windSpeedKmh.roundToInt()} km/h)",
            )
            else -> language.pick(
              "$cityName Hava Uyarısı: ${weather.condition.label(language)}",
              "$cityName Weather Alert: ${weather.condition.label(language)}",
            )
          }
          postWeatherNotification(
            context = context,
            id = NOTIF_ID_WEATHER_WARN,
            title = title,
            text = weather.condition.drivingAdvice(language),
            language = language,
          )
          storage.markNotifiedKey(warnKey)
        }
      }
    }
  }

  fun postWeatherNotification(
    context: Context,
    id: Int = NOTIF_ID_BRIEFING,
    title: String,
    text: String,
    language: AppLanguage = AppLanguage.TURKISH,
  ) {
    if (!hasNotificationPermission(context)) return
    ensureChannels(context, language)
    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val contentIntent = PendingIntent.getActivity(
      context,
      id,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val notification = NotificationCompat.Builder(context, CHANNEL_WEATHER)
      .setSmallIcon(R.drawable.ic_car_weather)
      .setContentTitle(title)
      .setContentText(text)
      .setStyle(NotificationCompat.BigTextStyle().bigText(text))
      .setAutoCancel(true)
      .setContentIntent(contentIntent)
      .build()
    runCatching {
      NotificationManagerCompat.from(context).notify(id, notification)
    }
  }

  fun showAppUpdateNotification(
    context: Context,
    tagName: String,
    notes: String,
    language: AppLanguage = AppLanguage.TURKISH,
  ) {
    if (!hasNotificationPermission(context)) return
    ensureChannels(context, language)

    val tapIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      putExtra(EXTRA_OPEN_UPDATE_SETTINGS, true)
    }
    val contentIntent = PendingIntent.getActivity(
      context,
      NOTIF_ID_APP_UPDATE,
      tapIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val title = language.pick(
      "Yeni Sürüm Mevcut: $tagName",
      "New Release Available: $tagName",
    )
    val fallbackBody = language.pick(
      "Yeni Huzur Hava sürümünü görüntülemek ve indirmek için dokunun.",
      "Tap to view and download the new Huzur Hava release.",
    )
    val body = notes.lineSequence()
      .map { it.trim() }
      .firstOrNull { it.isNotBlank() }
      ?.take(140)
      ?: fallbackBody

    val notification = NotificationCompat.Builder(context, CHANNEL_APP_UPDATES)
      .setSmallIcon(R.drawable.ic_car_weather)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setAutoCancel(true)
      .setContentIntent(contentIntent)
      .build()

    runCatching {
      NotificationManagerCompat.from(context).notify(NOTIF_ID_APP_UPDATE, notification)
    }
  }
}
