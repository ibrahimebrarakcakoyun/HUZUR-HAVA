package com.example

import android.app.Application
import com.example.data.LocationProvider
import com.example.data.PreferencesStorage
import com.example.data.VakitHavaRepository
import com.example.notifications.VakitNotificationHelper
import com.example.update.AppUpdateCheckWorker
import com.example.voice.VoiceCommandManager
import com.example.widget.WidgetSyncWorker

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class VakitHavaApp : Application() {
  lateinit var container: AppContainer
    private set

  private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(this)
    appScope.launch {
      val lang = container.storage.getAppLanguage()
      VakitNotificationHelper.ensureChannels(this@VakitHavaApp, lang)
      val widgetSettings = container.storage.getWidgetSettings()
      WidgetSyncWorker.schedulePeriodic(
        context = this@VakitHavaApp,
        intervalMinutes = widgetSettings.autoRefreshMinutes,
        replaceExisting = false,
      )
      val updateSettings = container.storage.getAppUpdateSettings()
      AppUpdateCheckWorker.schedulePeriodic(
        context = this@VakitHavaApp,
        enabled = updateSettings.autoCheckEnabled,
        repoConfigured = updateSettings.repoUrl.isNotBlank(),
        intervalHours = updateSettings.checkIntervalHours,
        replaceExisting = false,
      )
    }
  }
}

class AppContainer(application: Application) {
  val storage = PreferencesStorage(application)
  val locationProvider = LocationProvider(application)
  val repository = VakitHavaRepository(application, storage, locationProvider)
  val voiceManager = VoiceCommandManager(application)
}
