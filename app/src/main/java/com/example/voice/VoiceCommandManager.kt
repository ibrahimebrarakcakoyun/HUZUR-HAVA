package com.example.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.core.content.ContextCompat
import com.example.domain.PrayerCalculator
import com.example.model.DashboardData
import com.example.model.PrayerName
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import kotlin.math.roundToInt

enum class VoiceListeningState {
  IDLE,
  LISTENING,
  PROCESSING,
  SPEAKING,
  ERROR,
}

data class VoiceUiState(
  val state: VoiceListeningState = VoiceListeningState.IDLE,
  val lastRecognizedText: String = "",
  val lastResponseText: String = "",
  val isRecognizerAvailable: Boolean = true,
)

class VoiceCommandManager(private val context: Context) {
  private val mainHandler = Handler(Looper.getMainLooper())
  private var tts: TextToSpeech? = null
  private var ttsReady = false
  private var pendingSpeakText: String? = null
  private var speechRecognizer: SpeechRecognizer? = null

  private val _voiceState = MutableStateFlow(
    VoiceUiState(isRecognizerAvailable = SpeechRecognizer.isRecognitionAvailable(context))
  )
  val voiceState: StateFlow<VoiceUiState> = _voiceState.asStateFlow()

  init {
    initTts()
  }

  private fun initTts() {
    mainHandler.post {
      try {
        tts = TextToSpeech(context.applicationContext) { status ->
          if (status == TextToSpeech.SUCCESS) {
            val trLocale = Locale("tr", "TR")
            val res = tts?.setLanguage(trLocale)
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
              tts?.language = Locale.getDefault()
            }
            tts?.setSpeechRate(1.02f)
            ttsReady = true
            pendingSpeakText?.let { queued ->
              pendingSpeakText = null
              speak(queued)
            }
          }
        }
      } catch (_: Exception) {
        ttsReady = false
      }
    }
  }

  fun hasAudioPermission(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
      PackageManager.PERMISSION_GRANTED

  fun speak(text: String) {
    _voiceState.value = _voiceState.value.copy(
      state = VoiceListeningState.SPEAKING,
      lastResponseText = text,
    )
    mainHandler.post {
      if (!ttsReady) {
        pendingSpeakText = text
        return@post
      }
      tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "vakit_hava_tts_${System.currentTimeMillis()}")
      mainHandler.postDelayed({
        if (_voiceState.value.state == VoiceListeningState.SPEAKING) {
          _voiceState.value = _voiceState.value.copy(state = VoiceListeningState.IDLE)
        }
      }, (text.length * 65L).coerceIn(2200L, 9000L))
    }
  }

  fun stopSpeaking() {
    mainHandler.post {
      tts?.stop()
      if (_voiceState.value.state == VoiceListeningState.SPEAKING) {
        _voiceState.value = _voiceState.value.copy(state = VoiceListeningState.IDLE)
      }
    }
  }

  fun startListening(
    dataProvider: () -> DashboardData,
    onRefreshRequested: () -> Unit,
    onResultCallback: ((String, String) -> Unit)? = null,
  ) {
    if (!hasAudioPermission()) {
      _voiceState.value = _voiceState.value.copy(
        state = VoiceListeningState.ERROR,
        lastResponseText = "Sesli komut için mikrofon izni gerekli.",
      )
      return
    }
    if (!SpeechRecognizer.isRecognitionAvailable(context)) {
      val fallbackResponse = buildDrivingSummary(dataProvider())
      _voiceState.value = _voiceState.value.copy(
        state = VoiceListeningState.ERROR,
        isRecognizerAvailable = false,
        lastResponseText = "Cihazda ses tanıma servisi bulunamadı. Sürüş özeti okunuyor: $fallbackResponse",
      )
      speak(fallbackResponse)
      return
    }

    mainHandler.post {
      try {
        speechRecognizer?.destroy()
        val recognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
        speechRecognizer = recognizer
        recognizer.setRecognitionListener(object : RecognitionListener {
          override fun onReadyForSpeech(params: Bundle?) {
            _voiceState.value = _voiceState.value.copy(
              state = VoiceListeningState.LISTENING,
              lastRecognizedText = "Dinleniyor...",
            )
          }

          override fun onBeginningOfSpeech() {}
          override fun onRmsChanged(rmsdB: Float) {}
          override fun onBufferReceived(buffer: ByteArray?) {}
          override fun onEndOfSpeech() {
            _voiceState.value = _voiceState.value.copy(state = VoiceListeningState.PROCESSING)
          }

          override fun onError(error: Int) {
            val msg = when (error) {
              SpeechRecognizer.ERROR_NO_MATCH -> "Komut anlaşılamadı, tekrar deneyin."
              SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Ses algılanmadı."
              SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Mikrofon izni gerekli."
              else -> "Sesli komut şu anda kullanılamıyor."
            }
            _voiceState.value = _voiceState.value.copy(
              state = VoiceListeningState.ERROR,
              lastResponseText = msg,
            )
            onResultCallback?.invoke("", msg)
          }

          override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val query = matches?.firstOrNull().orEmpty()
            handleTextQuery(query, dataProvider(), onRefreshRequested, onResultCallback)
          }

          override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
            if (!partial.isNullOrBlank()) {
              _voiceState.value = _voiceState.value.copy(lastRecognizedText = partial)
            }
          }

          override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
          putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
          putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
          putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "tr-TR")
          putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
          putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        _voiceState.value = _voiceState.value.copy(
          state = VoiceListeningState.LISTENING,
          lastRecognizedText = "Dinleniyor...",
        )
        recognizer.startListening(intent)
      } catch (_: Exception) {
        _voiceState.value = _voiceState.value.copy(
          state = VoiceListeningState.ERROR,
          lastResponseText = "Mikrofon başlatılamadı.",
        )
      }
    }
  }

  fun stopListening() {
    mainHandler.post {
      speechRecognizer?.stopListening()
      if (_voiceState.value.state == VoiceListeningState.LISTENING) {
        _voiceState.value = _voiceState.value.copy(state = VoiceListeningState.IDLE)
      }
    }
  }

  fun handleTextQuery(
    query: String,
    data: DashboardData,
    onRefreshRequested: () -> Unit,
    onResultCallback: ((String, String) -> Unit)? = null,
  ): String {
    val normalized = query.lowercase(Locale("tr", "TR")).trim()
    val response = when {
      normalized.isBlank() -> buildDrivingSummary(data)
      normalized.contains("yenile") || normalized.contains("güncelle") -> {
        onRefreshRequested()
        "Hava durumu ve namaz vakitleri güncelleniyor."
      }
      normalized.contains("cami") || normalized.contains("mescit") || normalized.contains("yakın") -> {
        val nearest = data.nearbyMosques.firstOrNull()
        if (nearest != null) {
          val dist = com.example.domain.DailyInsights.formatDistanceMeters(nearest.distanceMeters)
          "En yakın cami $dist mesafedeki ${nearest.name}."
        } else {
          "Yakındaki camileri görmek için Camiler bölümünden tarama yapabilirsiniz."
        }
      }
      normalized.contains("kerahat") -> {
        val kerahat = com.example.domain.DailyInsights.computeKerahatStatus(data.prayers, System.currentTimeMillis())
        kerahat?.detail ?: "Şu an kerahat vaktinde değilsiniz."
      }
      normalized.contains("iftar") || normalized.contains("sahur") -> {
        val target = if (normalized.contains("sahur")) PrayerName.IMSAK else PrayerName.AKSAM
        specificPrayerResponse(data, target)
      }
      normalized.contains("araba") || normalized.contains("araç") || normalized.contains("yıka") ||
        normalized.contains("giy") || normalized.contains("tavsiye") -> {
        val w = data.weather
        if (w != null) {
          val advice = com.example.domain.DailyInsights.computeWeatherPracticalAdvice(w)
          "${advice.clothingTip} ${advice.carWashTip}"
        } else {
          "Hava durumu verisi henüz yüklenmedi."
        }
      }
      normalized.contains("yağmur ne zaman") || normalized.contains("akşama doğru") ||
        normalized.contains("akşam hava") -> {
        val w = data.weather
        val upcoming = w?.upcomingHourly().orEmpty()
        if (w != null && upcoming.isNotEmpty()) {
          val rainHour = upcoming.take(8).firstOrNull { it.precipProb >= 45 }
          val evening = upcoming.getOrNull(minOf(4, upcoming.lastIndex))
          if (rainHour != null) {
            "${rainHour.timeLabel} saatlerinde yüzde ${rainHour.precipProb} yağış olasılığı görünüyor, sıcaklık ${rainHour.tempC.roundToInt()} derece."
          } else if (evening != null) {
            "Önümüzdeki saatlerde yağış görünmüyor. ${evening.timeLabel} itibarıyla ${evening.tempC.roundToInt()} derece ve ${evening.condition.labelTr}."
          } else {
            buildWeatherResponse(data)
          }
        } else {
          buildWeatherResponse(data)
        }
      }
      normalized.contains("kalite") || normalized.contains("aqi") ||
        normalized.contains("polen") || normalized.contains("toz") -> {
        val aqi = data.weather?.airQuality
        if (aqi != null) {
          "${data.location.cityName} için hava kalitesi puanı ${aqi.europeanAqi}, durumu ${aqi.labelTr}. ${aqi.adviceTr}"
        } else {
          "Hava kalitesi verisi henüz yüklenmedi."
        }
      }
      normalized.contains("kıble") -> {
        val deg = data.qiblaBearingDeg.roundToInt()
        "${data.location.cityName} için kıble yönü saat yönünde $deg derece."
      }
      normalized.contains("yarın") -> {
        val tomorrow = data.weather?.daily?.getOrNull(1)
        if (tomorrow != null) {
          "Yarın ${data.location.cityName} için ${tomorrow.condition.labelTr}, " +
            "en düşük ${tomorrow.minTempC.roundToInt()}, en yüksek ${tomorrow.maxTempC.roundToInt()} derece."
        } else {
          "Yarınki hava tahmini henüz yüklenmedi."
        }
      }
      normalized.contains("imsak") || normalized.contains("sabah") -> specificPrayerResponse(data, PrayerName.IMSAK)
      normalized.contains("güneş") -> specificPrayerResponse(data, PrayerName.GUNES)
      normalized.contains("öğle") -> specificPrayerResponse(data, PrayerName.OGLE)
      normalized.contains("ikindi") -> specificPrayerResponse(data, PrayerName.IKINDI)
      normalized.contains("akşam") -> specificPrayerResponse(data, PrayerName.AKSAM)
      normalized.contains("yatsı") -> specificPrayerResponse(data, PrayerName.YATSI)
      normalized.contains("namaz") || normalized.contains("vakit") ||
        normalized.contains("ezan") || normalized.contains("ne kadar") ||
        normalized.contains("geri sayım") -> {
        buildPrayerResponse(data)
      }
      normalized.contains("hava") || normalized.contains("sıcaklık") ||
        normalized.contains("yağmur") || normalized.contains("rüzgar") ||
        normalized.contains("derece") -> {
        buildWeatherResponse(data)
      }
      else -> buildDrivingSummary(data)
    }

    _voiceState.value = _voiceState.value.copy(
      lastRecognizedText = query.ifBlank { "Sürüş Özeti" },
      lastResponseText = response,
    )
    speak(response)
    onResultCallback?.invoke(query, response)
    return response
  }

  fun buildDrivingSummary(data: DashboardData): String {
    val weatherPart = buildWeatherResponse(data)
    val prayerPart = buildPrayerResponse(data)
    return "$weatherPart $prayerPart"
  }

  private fun buildWeatherResponse(data: DashboardData): String {
    val w = data.weather ?: return "${data.location.cityName} için hava durumu henüz hazır değil."
    val windDir = com.example.domain.DailyInsights.windCompassFullTr(w.windDirectionDeg)
    val aqiNote = w.airQuality?.let { " Hava kalitesi ${it.labelTr}." }.orEmpty()
    return "${data.location.cityName} şu an ${w.temperatureC.roundToInt()} derece ve ${w.condition.labelTr}. " +
      "Hissedilen ${w.apparentTempC.roundToInt()} derece, rüzgar $windDir yönünden saatte ${w.windSpeedKmh.roundToInt()} kilometre.$aqiNote " +
      w.condition.drivingAdviceTr
  }

  private fun buildPrayerResponse(data: DashboardData): String {
    val countdown = data.computeCountdown() ?: return "Namaz vakitleri henüz hesaplanmadı."
    val remaining = PrayerCalculator.formatCountdownShort(countdown.remainingMillis)
    return "Sıradaki ${countdown.nextPrayer.name.spokenTr} vakti saat ${countdown.nextPrayer.timeFormatted}. " +
      "Vakte $remaining kaldı."
  }

  private fun specificPrayerResponse(data: DashboardData, name: PrayerName): String {
    val entry = data.prayers.firstOrNull { it.name == name }
      ?: return "${name.labelTr} vakti bulunamadı."
    val now = System.currentTimeMillis()
    return if (entry.epochMillis > now) {
      val rem = PrayerCalculator.formatCountdownShort(entry.epochMillis - now)
      "${data.location.cityName} için ${name.spokenTr} vakti saat ${entry.timeFormatted}. $rem kaldı."
    } else {
      "${data.location.cityName} için bugünkü ${name.spokenTr} vakti saat ${entry.timeFormatted} idi."
    }
  }
}
