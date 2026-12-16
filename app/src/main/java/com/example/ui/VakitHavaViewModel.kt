package com.example.ui

import android.app.Application
import android.content.Context
import android.hardware.GeomagneticField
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
import com.example.model.AppLanguage
import com.example.model.CalculationMethod
import com.example.model.CitySearchResult
import com.example.model.CompassState
import com.example.model.DashboardData
import com.example.model.QuranSurahContent
import com.example.voice.VoiceCommandManager
import com.example.voice.VoiceUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

data class QuranReaderUiState(
  val surahNumber: Int = 1,
  val targetAyahNumber: Int = 1,
  val scrollRequestToken: Long = 0L,
  val isLoading: Boolean = false,
  val content: QuranSurahContent? = null,
  val errorMessage: String? = null,
)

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

  private val _compassState = MutableStateFlow(CompassState())
  val compassState: StateFlow<CompassState> = _compassState.asStateFlow()

  private val _quranUiState = MutableStateFlow(QuranReaderUiState())
  val quranUiState: StateFlow<QuranReaderUiState> = _quranUiState.asStateFlow()

  private var quranLoadJob: Job? = null
  private var searchJob: Job? = null
  private val sensorManager = application.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
  private var sensorListener: SensorEventListener? = null
  private var smoothSin = 0.0
  private var smoothCos = 0.0
  private var hasCompassSample = false

  init {
    viewModelScope.launch {
      while (isActive) {
        _nowMillis.value = System.currentTimeMillis()
        delay(1000L)
      }
    }
    viewModelScope.launch {
      repository.dashboard.collect { data ->
        voiceManager.setLanguage(data.language)
      }
    }
    startCompassSensor()
  }

  fun recalibrateCompass() {
    sensorListener?.let { sensorManager?.unregisterListener(it) }
    sensorListener = null
    _compassState.update { it.copy(azimuthDeg = null, needsCalibration = false) }
    _deviceAzimuthDeg.value = null
    startCompassSensor()
  }

  private fun startCompassSensor() {
    val sm = sensorManager
    if (sm == null) {
      _compassState.value = CompassState(hasSensor = false)
      return
    }
    smoothSin = 0.0
    smoothCos = 0.0
    hasCompassSample = false

    val rotSensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
      ?: sm.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)
    val accelSensor = if (rotSensor == null) sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) else null
    val magSensor = if (rotSensor == null) sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) else null

    if (rotSensor == null && (accelSensor == null || magSensor == null)) {
      _compassState.value = CompassState(hasSensor = false)
      return
    }

    val listener = object : SensorEventListener {
      private val rotMatrix = FloatArray(9)
      private val orientation = FloatArray(3)
      private val gravity = FloatArray(3)
      private val geomagnetic = FloatArray(3)
      private var hasGravity = false
      private var hasMagnetic = false

      override fun onSensorChanged(event: SensorEvent) {
        val rawDeg: Double = when (event.sensor.type) {
          Sensor.TYPE_ROTATION_VECTOR, Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> {
            SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
            SensorManager.getOrientation(rotMatrix, orientation)
            (Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0
          }
          Sensor.TYPE_ACCELEROMETER -> {
            System.arraycopy(event.values, 0, gravity, 0, minOf(3, event.values.size))
            hasGravity = true
            if (!hasMagnetic) return
            if (!SensorManager.getRotationMatrix(rotMatrix, null, gravity, geomagnetic)) return
            SensorManager.getOrientation(rotMatrix, orientation)
            (Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0
          }
          Sensor.TYPE_MAGNETIC_FIELD -> {
            System.arraycopy(event.values, 0, geomagnetic, 0, minOf(3, event.values.size))
            hasMagnetic = true
            if (!hasGravity) return
            if (!SensorManager.getRotationMatrix(rotMatrix, null, gravity, geomagnetic)) return
            SensorManager.getOrientation(rotMatrix, orientation)
            (Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0
          }
          else -> return
        }

        // Convert Magnetic North to True North using GeomagneticField declination for active coordinates
        val loc = dashboard.value.location
        val declination = runCatching {
          GeomagneticField(
            loc.latitude.toFloat(),
            loc.longitude.toFloat(),
            0f,
            System.currentTimeMillis(),
          ).declination
        }.getOrDefault(0f)

        val trueDeg = (rawDeg + declination + 360.0) % 360.0
        val rad = Math.toRadians(trueDeg)
        val alpha = 0.18
        if (!hasCompassSample) {
          smoothSin = sin(rad)
          smoothCos = cos(rad)
          hasCompassSample = true
        } else {
          smoothSin = alpha * sin(rad) + (1.0 - alpha) * smoothSin
          smoothCos = alpha * cos(rad) + (1.0 - alpha) * smoothCos
        }
        val smoothedDeg = ((Math.toDegrees(atan2(smoothSin, smoothCos)) + 360.0) % 360.0).toFloat()
        _deviceAzimuthDeg.value = smoothedDeg
        _compassState.update {
          it.copy(
            azimuthDeg = smoothedDeg,
            hasSensor = true,
            magneticDeclinationDeg = declination,
          )
        }
      }

      override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        if (sensor?.type == Sensor.TYPE_ACCELEROMETER) return
        val needsCal = accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE ||
          accuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW
        _compassState.update {
          it.copy(accuracy = accuracy, needsCalibration = needsCal)
        }
      }
    }

    sensorListener = listener
    if (rotSensor != null) {
      sm.registerListener(listener, rotSensor, SensorManager.SENSOR_DELAY_UI)
    } else if (accelSensor != null && magSensor != null) {
      sm.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
      sm.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_UI)
    }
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

  fun clearError() {
    repository.clearError()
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

  fun updateAppLanguage(language: AppLanguage) {
    voiceManager.setLanguage(language)
    viewModelScope.launch {
      repository.updateAppLanguage(language)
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

  fun openQuranSurah(surahNumber: Int, targetAyahNumber: Int = 1) {
    val safeSurah = surahNumber.coerceIn(1, 114)
    val safeAyah = targetAyahNumber.coerceAtLeast(1)
    quranLoadJob?.cancel()
    _quranUiState.update {
      it.copy(
        surahNumber = safeSurah,
        targetAyahNumber = safeAyah,
        scrollRequestToken = System.currentTimeMillis(),
        isLoading = true,
        content = if (it.content?.surahNumber == safeSurah) it.content else null,
        errorMessage = null,
      )
    }
    quranLoadJob = viewModelScope.launch {
      repository.recordQuranSurahVisited(safeSurah)
      val result = repository.loadQuranSurah(safeSurah)
      result.fold(
        onSuccess = { loaded ->
          _quranUiState.update {
            it.copy(
              surahNumber = safeSurah,
              isLoading = false,
              content = loaded,
              errorMessage = null,
            )
          }
        },
        onFailure = {
          val lang = repository.dashboard.value.language
          _quranUiState.update {
            it.copy(
              surahNumber = safeSurah,
              isLoading = false,
              errorMessage = lang.pick(
                "Sure metni indirilemedi. İnternet bağlantınızı kontrol edip tekrar deneyin.",
                "Could not download this surah. Check your connection and try again.",
              ),
            )
          }
        },
      )
    }
  }

  fun markQuranLastRead(surahNumber: Int, ayahNumber: Int, juz: Int, page: Int) {
    viewModelScope.launch {
      repository.markQuranLastRead(surahNumber, ayahNumber, juz, page)
    }
  }

  fun toggleQuranBookmark(surahNumber: Int, ayahNumber: Int, excerpt: String) {
    viewModelScope.launch {
      repository.toggleQuranBookmark(surahNumber, ayahNumber, excerpt)
    }
  }

  fun removeQuranBookmark(surahNumber: Int, ayahNumber: Int) {
    viewModelScope.launch {
      repository.removeQuranBookmark(surahNumber, ayahNumber)
    }
  }

  fun updateQuranReaderSettings(
    arabicFontSizeSp: Int? = null,
    mealFontSizeSp: Int? = null,
    pageMode: Boolean? = null,
    showArabic: Boolean? = null,
    showTranslation: Boolean? = null,
  ) {
    viewModelScope.launch {
      repository.updateQuranReaderSettings(
        arabicFontSizeSp = arabicFontSizeSp,
        mealFontSizeSp = mealFontSizeSp,
        pageMode = pageMode,
        showArabic = showArabic,
        showTranslation = showTranslation,
      )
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
