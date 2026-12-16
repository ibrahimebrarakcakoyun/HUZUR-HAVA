package com.example.auto

import android.content.Intent
import android.content.pm.ApplicationInfo
import androidx.car.app.CarAppService
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.validation.HostValidator
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.example.VakitHavaApp
import com.example.model.AppLanguage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class VakitCarAppService : CarAppService() {
  override fun createHostValidator(): HostValidator {
    return if ((applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
      HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
    } else {
      HostValidator.Builder(applicationContext)
        .addAllowedHosts(androidx.car.app.R.array.hosts_allowlist_sample)
        .build()
    }
  }

  override fun onCreateSession(): Session = VakitCarSession()
}

class VakitCarSession : Session() {
  private var homeScreen: VakitAutoHomeScreen? = null

  override fun onCreateScreen(intent: Intent): Screen {
    val app = carContext.applicationContext as VakitHavaApp
    val container = app.container
    val screen = VakitAutoHomeScreen(
      carContext = carContext,
      repository = container.repository,
      voiceManager = container.voiceManager,
    )
    homeScreen = screen

    lifecycle.addObserver(object : DefaultLifecycleObserver {
      override fun onStart(owner: LifecycleOwner) {
        lifecycleScope.launch {
          container.repository.refresh()
        }
      }
    })

    lifecycleScope.launch {
      container.repository.dashboard.collectLatest {
        homeScreen?.invalidate()
      }
    }

    val announcedKeys = mutableSetOf<String>()

    lifecycleScope.launch {
      while (isActive) {
        delay(30_000L)
        homeScreen?.invalidate()
        val data = container.repository.dashboard.value
        val lang = data.language
        container.voiceManager.setLanguage(lang)
        if (data.notificationSettings.autoVoiceAnnouncementsEnabled) {
          val now = System.currentTimeMillis()
          val justEntered = data.prayers.firstOrNull { now - it.epochMillis in 0L..60_000L }
          if (justEntered != null) {
            val key = "prayer_${justEntered.name.name}_${justEntered.timeFormatted}"
            if (announcedKeys.add(key)) {
              val spokenPrayer = justEntered.name.spoken(lang)
              container.voiceManager.speak(
                if (lang == AppLanguage.ENGLISH) {
                  "Notice: $spokenPrayer prayer time has begun for ${data.location.cityName}."
                } else {
                  "Bilgilendirme: ${data.location.cityName} için $spokenPrayer vakti girdi."
                }
              )
            }
          } else {
            val imminentRain = data.weather?.upcomingHourly(now / 1000L)?.firstOrNull()
            if (imminentRain != null && imminentRain.precipProb >= 75) {
              val rainKey = "rain_${imminentRain.timeLabel}"
              if (announcedKeys.add(rainKey)) {
                container.voiceManager.speak(
                  if (lang == AppLanguage.ENGLISH) {
                    "Driving alert: ${imminentRain.precipProb}% chance of rain expected around ${imminentRain.timeLabel}."
                  } else {
                    "Sürüş uyarısı: ${imminentRain.timeLabel} civarında yüzde ${imminentRain.precipProb} yağış bekleniyor."
                  }
                )
              }
            }
          }
        }
      }
    }

    return screen
  }
}
