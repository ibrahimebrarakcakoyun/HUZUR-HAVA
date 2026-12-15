package com.example.ui

import android.app.Application
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.VakitHavaApp
import com.example.data.VakitHavaRepository
import com.example.model.CalculationMethod
import com.example.model.CitySearchResult
import com.example.model.DashboardData
import com.example.voice.VoiceCommandManager
import com.example.voice.VoiceUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class VakitHavaViewModel(
  application: Application,
  private val repository: VakitHavaRepository,
  private val voiceManager: VoiceCommandManager,
) : AndroidViewModel(application) {

  val dashboard: StateFlow<DashboardData> = repository.dashboard
  val voiceState: StateFlow<VoiceUiState> = voiceManager.voiceState

  private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
  val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

  private val _citySearchQuery = MutableStateFlow("")
  val citySearchQuery: StateFlow<String> = _citySearchQuery.asStateFlow()

  private val _citySearchResults = MutableStateFlow<List<CitySearchResult>>(emptyList())
  val citySearchResults: StateFlow<List<CitySearchResult>> = _citySearchResults.asStateFlow()

  private val _isSearchingCity = MutableStateFlow(false)
  val isSearchingCity: StateFlow<Boolean> = _isSearchingCity.asStateFlow()

  private val _deviceAzimuthDeg = MutableStateFlow<Float?>(null)
  val deviceAzimuthDeg: StateFlow<Float?> = _deviceAzimuthDeg.asStateFlow()

  private var searchJob: Job? = null
  private val sensorManager = application.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
  private var sensorListener: SensorEventListener? = null

  init {
    viewModelScope.launch {
      while (isActive) {
        _nowMillis.value = System.currentTimeMillis()
        delay(1000L)
      }
    }
    startCompassSensor()
  }

  private fun startCompassSensor() {
    val sm = sensorManager ?: return
    val rotSensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) ?: return
    val listener = object : SensorEventListener {
      private val rotMatrix = FloatArray(9)
      private val orientation = FloatArray(3)
      override fun onSensorChanged(event: SensorEvent) {
        SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
        SensorManager.getOrientation(rotMatrix, orientation)
        val deg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
        _deviceAzimuthDeg.value = deg
      }

      override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }
    sensorListener = listener
    sm.registerListener(listener, rotSensor, SensorManager.SENSOR_DELAY_UI)
  }

  override fun onCleared() {
    super.onCleared()
    sensorListener?.let { sensorManager?.unregisterListener(it) }
    voiceManager.stopSpeaking()
  }

  fun refresh(forceGps: Boolean = dashboard.value.location.isAutoGps) {
    viewModelScope.launch {
      repository.refresh(forceGps = forceGps)
    }
  }

  fun onLocationPermissionGranted() {
    viewModelScope.launch {
      repository.useGpsLocation()
    }
  }

  fun updateCityQuery(query: String) {
    _citySearchQuery.value = query
    searchJob?.cancel()
    if (query.trim().length < 2) {
      _citySearchResults.value = emptyList()
      _isSearchingCity.value = false
      return
    }
    searchJob = viewModelScope.launch {
      delay(320L)
      _isSearchingCity.value = true
      _citySearchResults.value = repository.searchCities(query)
      _isSearchingCity.value = false
    }
  }

  fun selectCity(city: CitySearchResult) {
    viewModelScope.launch {
      repository.selectCity(city)
      _citySearchQuery.value = ""
      _citySearchResults.value = emptyList()
    }
  }

  fun switchToSavedLocation(location: com.example.model.LocationState) {
    viewModelScope.launch {
      repository.switchToSavedLocation(location)
    }
  }

  fun toggleCurrentFavorite() {
    viewModelScope.launch {
      repository.toggleCurrentLocationFavorite()
    }
  }

  fun removeSavedLocation(location: com.example.model.LocationState) {
    viewModelScope.launch {
      repository.removeSavedLocation(location)
    }
  }

  fun setCalculationMethod(method: CalculationMethod) {
    viewModelScope.launch {
      repository.setCalculationMethod(method)
    }
  }

  fun updateNotificationSettings(settings: com.example.model.NotificationSettings) {
    viewModelScope.launch {
      repository.updateNotificationSettings(settings)
    }
  }

  fun updateWidgetSettings(settings: com.example.model.WidgetSettings) {
    viewModelScope.launch {
      repository.updateWidgetSettings(settings)
    }
  }

  fun updatePerformanceMode(enabled: Boolean) {
    viewModelScope.launch {
      repository.updatePerformanceMode(enabled)
    }
  }

  fun incrementZikir() {
    viewModelScope.launch {
      repository.incrementZikir()
    }
  }

  fun resetZikir() {
    viewModelScope.launch {
      repository.resetZikir()
    }
  }

  fun selectZikirPhrase(phrase: String, target: Int) {
    viewModelScope.launch {
      repository.selectZikirPhrase(phrase, target)
    }
  }

  fun togglePrayerCompleted(prayerName: com.example.model.PrayerName) {
    viewModelScope.launch {
      repository.togglePrayerCompleted(prayerName)
    }
  }

  fun updateDailyGoal(goal: Int) {
    viewModelScope.launch {
      repository.updateDailyGoal(goal)
    }
  }

  fun adjustKaza(prayerKey: String, delta: Int) {
    viewModelScope.launch {
      repository.adjustKaza(prayerKey, delta)
    }
  }

  fun loadNearbyMosques() {
    viewModelScope.launch {
      repository.fetchNearbyMosques()
    }
  }

  fun hasAudioPermission(): Boolean = voiceManager.hasAudioPermission()

  fun startVoiceListening() {
    voiceManager.startListening(
      dataProvider = { repository.dashboard.value },
      onRefreshRequested = { refresh() },
    )
  }

  fun stopVoiceListening() {
    voiceManager.stopListening()
  }

  fun runQuickVoiceQuery(query: String) {
    voiceManager.handleTextQuery(
      query = query,
      data = repository.dashboard.value,
      onRefreshRequested = { refresh() },
    )
  }

  fun speakDrivingSummary() {
    val summary = voiceManager.buildDrivingSummary(repository.dashboard.value)
    voiceManager.speak(summary)
  }

  fun speakText(text: String) {
    voiceManager.speak(text)
  }

  fun stopSpeaking() {
    voiceManager.stopSpeaking()
  }

  class Factory(private val app: VakitHavaApp) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return VakitHavaViewModel(
        application = app,
        repository = app.container.repository,
        voiceManager = app.container.voiceManager,
      ) as T
    }
  }
}
