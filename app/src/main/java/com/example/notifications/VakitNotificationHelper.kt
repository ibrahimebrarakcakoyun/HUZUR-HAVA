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

  private const val REQ_NEXT_PRAYER = 2101
  private const val NOTIF_ID_PRAYER = 4101
  private const val NOTIF_ID_BRIEFING = 4102
  private const val NOTIF_ID_WEATHER_WARN = 4103

  fun ensureChannels(context: Context) {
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
      "İbadet Hatırlatıcıları (Sesli)",
      NotificationManager.IMPORTANCE_HIGH,
    ).apply {
      description = "Vakit girmeden önce veya tam vakitte bildirim sesiyle hatırlatma"
      setSound(soundUri, notifAttrs)
      enableVibration(true)
    }

    val prayerChime = NotificationChannel(
      CHANNEL_PRAYER_CHIME,
      "İbadet Hatırlatıcıları (Zil / Melodi)",
      NotificationManager.IMPORTANCE_HIGH,
    ).apply {
      description = "Vakit girdiğinde daha belirgin melodi/zil uyarısı"
      setSound(chimeUri, notifAttrs)
      enableVibration(true)
      vibrationPattern = longArrayOf(0L, 260L, 140L, 260L)
    }

    val prayerVibrate = NotificationChannel(
      CHANNEL_PRAYER_VIBRATE,
      "İbadet Hatırlatıcıları (Yalnızca Titreşim)",
      NotificationManager.IMPORTANCE_HIGH,
    ).apply {
      description = "Sessiz ama titreşimli vakit hatırlatması"
      setSound(null, null)
      enableVibration(true)
      vibrationPattern = longArrayOf(0L, 240L, 120L, 240L)
    }

    val prayerSilent = NotificationChannel(
      CHANNEL_PRAYER_SILENT,
      "İbadet Hatırlatıcıları (Sessiz)",
      NotificationManager.IMPORTANCE_DEFAULT,
    ).apply {
      description = "Ses ve titreşim olmadan sessiz vakit bildirimi"
      setSound(null, null)
      enableVibration(false)
    }

    val weatherChannel = NotificationChannel(
      CHANNEL_WEATHER,
      "Hava Uyarıları & Sabah Özeti",
      NotificationManager.IMPORTANCE_DEFAULT,
    ).apply {
      description = "Yağış, don/fırtına uyarıları ve günlük hava özeti"
    }

    manager.createNotificationChannels(
      listOf(prayerSound, prayerChime, prayerVibrate, prayerSilent, weatherChannel)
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
      putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_LABEL, nextTarget.labelTr)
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
  ) {
    if (!hasNotificationPermission(context)) return
    ensureChannels(context)
    val channelId = when (alertStyle) {
      "CHIME" -> CHANNEL_PRAYER_CHIME
      "VIBRATE" -> CHANNEL_PRAYER_VIBRATE
      "SILENT" -> CHANNEL_PRAYER_SILENT
      else -> CHANNEL_PRAYER_SOUND
    }
    val priority = if (alertStyle == "SILENT") NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH
    val title = if (minutesBefore <= 0) {
      "$prayerLabel Vakti Girdi ($prayerTime)"
    } else {
      "$prayerLabel Vaktine $minutesBefore dk Kaldı"
    }
    val body = "$cityName • $prayerLabel vakti saat $prayerTime"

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

  suspend fun checkAndDispatchPeriodicNotifications(
    context: Context,
    storage: PreferencesStorage,
    weather: WeatherData?,
    prayers: List<PrayerTimeEntry>,
    tomorrowImsak: PrayerTimeEntry?,
    cityName: String,
  ) {
    val settings = storage.getNotificationSettings()
    if (!hasNotificationPermission(context)) return
    ensureChannels(context)

    if (settings.prayerAlertsEnabled) {
      scheduleNextPrayerAlert(context, prayers, tomorrowImsak, settings, cityName)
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
        val prayerSummary = next?.let { "Sıradaki vakit: ${it.labelTr} (${it.timeFormatted})" } ?: ""
        val advice = when (weather.condition) {
          WeatherCondition.RAIN, WeatherCondition.DRIZZLE, WeatherCondition.THUNDERSTORM -> "Şemsiyeni unutma!"
          WeatherCondition.SNOW -> "Buzlanmaya dikkat et."
          else -> "Keyifli bir gün dileriz."
        }
        postWeatherNotification(
          context = context,
          id = NOTIF_ID_BRIEFING,
          title = "Günaydın $cityName • ${weather.temperatureC.roundToInt()}° (${weather.condition.labelTr})",
          text = "$advice $prayerSummary".trim(),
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
            weather.temperatureC <= 1.0 -> "$cityName Don & Buzlanma Uyarısı (${weather.temperatureC.roundToInt()}°)"
            weather.windSpeedKmh >= 42.0 -> "$cityName Kuvvetli Rüzgar (${weather.windSpeedKmh.roundToInt()} km/s)"
            else -> "$cityName Hava Uyarısı: ${weather.condition.labelTr}"
          }
          postWeatherNotification(
            context = context,
            id = NOTIF_ID_WEATHER_WARN,
            title = title,
            text = weather.condition.drivingAdviceTr,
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
  ) {
    if (!hasNotificationPermission(context)) return
    ensureChannels(context)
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
}
