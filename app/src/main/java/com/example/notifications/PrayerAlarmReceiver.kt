package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.PreferencesStorage
import com.example.domain.PrayerCalculator
import com.example.model.CalculationMethod
import com.example.model.PrayerName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PrayerAlarmReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val storage = PreferencesStorage(context)
        val settings = storage.getNotificationSettings()
        if (!settings.prayerAlertsEnabled) return@launch

        val language = storage.getAppLanguage()
        val prayerNameEnum = intent.getStringExtra(EXTRA_PRAYER_NAME)?.let { raw ->
          runCatching { PrayerName.valueOf(raw) }.getOrNull()
        }
        val prayerLabel = prayerNameEnum?.label(language)
          ?: intent.getStringExtra(EXTRA_PRAYER_LABEL)
          ?: language.pick("Namaz", "Prayer")
        val prayerTime = intent.getStringExtra(EXTRA_PRAYER_TIME) ?: "--:--"
        val minutesBefore = intent.getIntExtra(EXTRA_MINUTES_BEFORE, settings.minutesBeforePrayer)
        val cityName = intent.getStringExtra(EXTRA_CITY_NAME) ?: storage.getLocation().cityName
        val epoch = intent.getLongExtra(EXTRA_PRAYER_EPOCH, 0L)

        val key = "prayer_${prayerNameEnum?.name ?: prayerLabel}_$epoch"
        val notified = storage.getLastNotifiedKeys()
        if (!notified.contains(key)) {
          VakitNotificationHelper.showPrayerReminderNotification(
            context = context,
            prayerLabel = prayerLabel,
            prayerTime = prayerTime,
            minutesBefore = minutesBefore,
            cityName = cityName,
            alertStyle = settings.effectiveAlertStyle(),
            language = language,
          )
          storage.markNotifiedKey(key)
        }

        // Schedule next upcoming prayer reminder
        val snapshot = storage.getCachedSnapshot()
        val loc = snapshot?.location ?: storage.getLocation()
        val method = CalculationMethod.fromApiId(snapshot?.methodId ?: storage.getMethod().apiId)
        val prayers = snapshot?.prayers?.takeIf { it.isNotEmpty() }
          ?: PrayerCalculator.calculateLocalDayPrayers(loc.latitude, loc.longitude, method)
        val tomorrow = snapshot?.tomorrowImsak
          ?: PrayerCalculator.calculateLocalDayPrayers(loc.latitude, loc.longitude, method, dayOffset = 1).firstOrNull()
        VakitNotificationHelper.scheduleNextPrayerAlert(context, prayers, tomorrow, settings, loc.cityName, language)
      } finally {
        pendingResult.finish()
      }
    }
  }

  companion object {
    const val EXTRA_PRAYER_NAME = "prayer_name"
    const val EXTRA_PRAYER_LABEL = "prayer_label"
    const val EXTRA_PRAYER_TIME = "prayer_time"
    const val EXTRA_MINUTES_BEFORE = "minutes_before"
    const val EXTRA_CITY_NAME = "city_name"
    const val EXTRA_PRAYER_EPOCH = "prayer_epoch"
  }
}
