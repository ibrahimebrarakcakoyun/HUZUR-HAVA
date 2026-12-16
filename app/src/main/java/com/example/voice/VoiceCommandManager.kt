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
import com.example.domain.DailyInsights
import com.example.domain.PrayerCalculator
import com.example.model.AppLanguage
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
  @Volatile
  private var currentLanguage: AppLanguage = AppLanguage.TURKISH

  private val _voiceState = MutableStateFlow(
    VoiceUiState(isRecognizerAvailable = SpeechRecognizer.isRecognitionAvailable(context))
  )
  val voiceState: StateFlow<VoiceUiState> = _voiceState.asStateFlow()

  init {
    initTts()
  }

  fun setLanguage(language: AppLanguage) {
    if (currentLanguage == language) return
    currentLanguage = language
    mainHandler.post {
      if (ttsReady) {
        applyTtsLocale(language)
      }
    }
  }

  private fun applyTtsLocale(language: AppLanguage) {
    val res = tts?.setLanguage(language.locale)
    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
      tts?.language = Locale.getDefault()
    }
  }

  private fun initTts() {
    mainHandler.post {
      try {
        tts = TextToSpeech(context.applicationContext) { status ->
          if (status == TextToSpeech.SUCCESS) {
            applyTtsLocale(currentLanguage)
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
      applyTtsLocale(currentLanguage)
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
    val lang = dataProvider().language
    setLanguage(lang)
    if (!hasAudioPermission()) {
      _voiceState.value = _voiceState.value.copy(
        state = VoiceListeningState.ERROR,
        lastResponseText = lang.pick(
          "Sesli komut için mikrofon izni gerekli.",
          "Microphone permission is required for voice commands.",
        ),
      )
      return
    }
    if (!SpeechRecognizer.isRecognitionAvailable(context)) {
      val fallbackResponse = buildDrivingSummary(dataProvider())
      _voiceState.value = _voiceState.value.copy(
        state = VoiceListeningState.ERROR,
        isRecognizerAvailable = false,
        lastResponseText = lang.pick(
          "Cihazda ses tanıma servisi bulunamadı. Sürüş özeti okunuyor: $fallbackResponse",
          "Speech recognition service unavailable. Reading driving summary: $fallbackResponse",
        ),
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
              lastRecognizedText = lang.pick("Dinleniyor...", "Listening..."),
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
              SpeechRecognizer.ERROR_NO_MATCH -> lang.pick(
                "Komut anlaşılamadı, tekrar deneyin.",
                "Command not recognized, please try again.",
              )
              SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> lang.pick(
                "Ses algılanmadı.",
                "No speech detected.",
              )
              SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> lang.pick(
                "Mikrofon izni gerekli.",
                "Microphone permission required.",
              )
              else -> lang.pick(
                "Sesli komut şu anda kullanılamıyor.",
                "Voice command is currently unavailable.",
              )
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
          putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang.localeTag)
          putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, lang.localeTag)
          putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
          putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        _voiceState.value = _voiceState.value.copy(
          state = VoiceListeningState.LISTENING,
          lastRecognizedText = lang.pick("Dinleniyor...", "Listening..."),
        )
        recognizer.startListening(intent)
      } catch (_: Exception) {
        _voiceState.value = _voiceState.value.copy(
          state = VoiceListeningState.ERROR,
          lastResponseText = lang.pick(
            "Mikrofon başlatılamadı.",
            "Could not start microphone.",
          ),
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
    val lang = data.language
    setLanguage(lang)
    val normalized = query.lowercase(lang.locale).trim()
    val response = when {
      normalized.isBlank() || normalized == "summary" || normalized == "özet" -> buildDrivingSummary(data)
      normalized.contains("yenile") || normalized.contains("güncelle") ||
        normalized.contains("refresh") || normalized.contains("update") -> {
        onRefreshRequested()
        lang.pick(
          "Hava durumu ve namaz vakitleri güncelleniyor.",
          "Updating weather and prayer times.",
        )
      }
      normalized.contains("cami") || normalized.contains("mescit") || normalized.contains("yakın") ||
        normalized.contains("mosque") || normalized.contains("nearest") -> {
        val nearest = data.nearbyMosques.firstOrNull()
        if (nearest != null) {
          val dist = DailyInsights.formatDistanceMeters(nearest.distanceMeters, lang)
          if (lang == AppLanguage.ENGLISH) {
            "The nearest mosque is ${nearest.name}, $dist away."
          } else {
            "En yakın cami $dist mesafedeki ${nearest.name}."
          }
        } else {
          lang.pick(
            "Yakındaki camileri görmek için Camiler bölümünden tarama yapabilirsiniz.",
            "You can scan for nearby mosques from the Mosques section.",
          )
        }
      }
      normalized.contains("kerahat") || normalized.contains("makruh") -> {
        val kerahat = DailyInsights.computeKerahatStatus(data.prayers, System.currentTimeMillis(), lang)
        kerahat?.detail ?: lang.pick(
          "Şu an kerahat vaktinde değilsiniz.",
          "You are not currently in a makruh prayer window.",
        )
      }
      normalized.contains("iftar") || normalized.contains("sahur") || normalized.contains("suhoor") -> {
        val target = if (normalized.contains("sahur") || normalized.contains("suhoor")) {
          PrayerName.IMSAK
        } else {
          PrayerName.AKSAM
        }
        specificPrayerResponse(data, target)
      }
      normalized.contains("araba") || normalized.contains("araç") || normalized.contains("yıka") ||
        normalized.contains("giy") || normalized.contains("tavsiye") ||
        normalized.contains("wash") || normalized.contains("wear") || normalized.contains("advice") -> {
        val w = data.weather
        if (w != null) {
          val advice = DailyInsights.computeWeatherPracticalAdvice(w, language = lang)
          "${advice.clothingTip} ${advice.carWashTip}"
        } else {
          lang.pick("Hava durumu verisi henüz yüklenmedi.", "Weather data is not loaded yet.")
        }
      }
      normalized.contains("yağmur ne zaman") || normalized.contains("akşama doğru") ||
        normalized.contains("akşam hava") || normalized.contains("when will it rain") ||
        normalized.contains("rain") -> {
        val w = data.weather
        val upcoming = w?.upcomingHourly().orEmpty()
        if (w != null && upcoming.isNotEmpty()) {
          val rainHour = upcoming.take(8).firstOrNull { it.precipProb >= 45 }
          val evening = upcoming.getOrNull(minOf(4, upcoming.lastIndex))
          if (rainHour != null) {
            if (lang == AppLanguage.ENGLISH) {
              "Around ${rainHour.timeLabel}, there is a ${rainHour.precipProb}% chance of rain and ${rainHour.tempC.roundToInt()} degrees."
            } else {
              "${rainHour.timeLabel} saatlerinde yüzde ${rainHour.precipProb} yağış olasılığı görünüyor, sıcaklık ${rainHour.tempC.roundToInt()} derece."
            }
          } else if (evening != null) {
            if (lang == AppLanguage.ENGLISH) {
              "No rain expected in the coming hours. By ${evening.timeLabel}, it will be ${evening.tempC.roundToInt()} degrees and ${evening.condition.label(lang)}."
            } else {
              "Önümüzdeki saatlerde yağış görünmüyor. ${evening.timeLabel} itibarıyla ${evening.tempC.roundToInt()} derece ve ${evening.condition.label(lang)}."
            }
          } else {
            buildWeatherResponse(data)
          }
        } else {
          buildWeatherResponse(data)
        }
      }
      normalized.contains("kalite") || normalized.contains("aqi") ||
        normalized.contains("polen") || normalized.contains("toz") ||
        normalized.contains("air quality") -> {
        val aqi = data.weather?.airQuality
        if (aqi != null) {
          if (lang == AppLanguage.ENGLISH) {
            "Air quality index for ${data.location.cityName} is ${aqi.europeanAqi}, ${aqi.label(lang)}. ${aqi.advice(lang)}"
          } else {
            "${data.location.cityName} için hava kalitesi puanı ${aqi.europeanAqi}, durumu ${aqi.label(lang)}. ${aqi.advice(lang)}"
          }
        } else {
          lang.pick("Hava kalitesi verisi henüz yüklenmedi.", "Air quality data is not loaded yet.")
        }
      }
      normalized.contains("kıble") || normalized.contains("qibla") -> {
        val deg = data.qiblaBearingDeg.roundToInt()
        if (lang == AppLanguage.ENGLISH) {
          "Qibla direction for ${data.location.cityName} is $deg degrees clockwise from true north."
        } else {
          "${data.location.cityName} için kıble yönü saat yönünde $deg derece."
        }
      }
      normalized.contains("yarın") || normalized.contains("tomorrow") -> {
        val tomorrow = data.weather?.daily?.getOrNull(1)
        if (tomorrow != null) {
          if (lang == AppLanguage.ENGLISH) {
            "Tomorrow in ${data.location.cityName}: ${tomorrow.condition.label(lang)}, low ${tomorrow.minTempC.roundToInt()} and high ${tomorrow.maxTempC.roundToInt()} degrees."
          } else {
            "Yarın ${data.location.cityName} için ${tomorrow.condition.label(lang)}, " +
              "en düşük ${tomorrow.minTempC.roundToInt()}, en yüksek ${tomorrow.maxTempC.roundToInt()} derece."
          }
        } else {
          lang.pick("Yarınki hava tahmini henüz yüklenmedi.", "Tomorrow's forecast is not loaded yet.")
        }
      }
      normalized.contains("imsak") || normalized.contains("sabah") || normalized.contains("fajr") ->
        specificPrayerResponse(data, PrayerName.IMSAK)
      normalized.contains("güneş") || normalized.contains("sunrise") ->
        specificPrayerResponse(data, PrayerName.GUNES)
      normalized.contains("öğle") || normalized.contains("dhuhr") ->
        specificPrayerResponse(data, PrayerName.OGLE)
      normalized.contains("ikindi") || normalized.contains("asr") ->
        specificPrayerResponse(data, PrayerName.IKINDI)
      normalized.contains("akşam") || normalized.contains("maghrib") ->
        specificPrayerResponse(data, PrayerName.AKSAM)
      normalized.contains("yatsı") || normalized.contains("isha") ->
        specificPrayerResponse(data, PrayerName.YATSI)
      normalized.contains("namaz") || normalized.contains("vakit") ||
        normalized.contains("ezan") || normalized.contains("ne kadar") ||
        normalized.contains("geri sayım") || normalized.contains("prayer") -> {
        buildPrayerResponse(data)
      }
      normalized.contains("hava") || normalized.contains("sıcaklık") ||
        normalized.contains("yağmur") || normalized.contains("rüzgar") ||
        normalized.contains("derece") || normalized.contains("weather") ||
        normalized.contains("temperature") -> {
        buildWeatherResponse(data)
      }
      else -> buildDrivingSummary(data)
    }

    _voiceState.value = _voiceState.value.copy(
      lastRecognizedText = query.ifBlank { lang.pick("Sürüş Özeti", "Driving Summary") },
      lastResponseText = response,
    )
    speak(response)
    onResultCallback?.invoke(query, response)
    return response
  }

  fun buildDrivingSummary(data: DashboardData): String {
    setLanguage(data.language)
    val weatherPart = buildWeatherResponse(data)
    val prayerPart = buildPrayerResponse(data)
    return "$weatherPart $prayerPart"
  }

  private fun buildWeatherResponse(data: DashboardData): String {
    val lang = data.language
    val w = data.weather ?: return lang.pick(
      "${data.location.cityName} için hava durumu henüz hazır değil.",
      "Weather for ${data.location.cityName} is not ready yet.",
    )
    val windDir = DailyInsights.windCompassFull(w.windDirectionDeg, lang)
    return if (lang == AppLanguage.ENGLISH) {
      val aqiNote = w.airQuality?.let { " Air quality is ${it.label(lang)}." }.orEmpty()
      "${data.location.cityName} is currently ${w.temperatureC.roundToInt()} degrees and ${w.condition.label(lang)}. " +
        "Feels like ${w.apparentTempC.roundToInt()} degrees, wind from $windDir at ${w.windSpeedKmh.roundToInt()} kilometers per hour.$aqiNote " +
        w.condition.drivingAdvice(lang)
    } else {
      val aqiNote = w.airQuality?.let { " Hava kalitesi ${it.label(lang)}." }.orEmpty()
      "${data.location.cityName} şu an ${w.temperatureC.roundToInt()} derece ve ${w.condition.label(lang)}. " +
        "Hissedilen ${w.apparentTempC.roundToInt()} derece, rüzgar $windDir yönünden saatte ${w.windSpeedKmh.roundToInt()} kilometre.$aqiNote " +
        w.condition.drivingAdvice(lang)
    }
  }

  private fun buildPrayerResponse(data: DashboardData): String {
    val lang = data.language
    val countdown = data.computeCountdown() ?: return lang.pick(
      "Namaz vakitleri henüz hesaplanmadı.",
      "Prayer times have not been calculated yet.",
    )
    val remaining = PrayerCalculator.formatCountdownShort(countdown.remainingMillis, lang)
    val prayerSpoken = countdown.nextPrayer.name.spoken(lang)
    return if (lang == AppLanguage.ENGLISH) {
      "Next prayer is $prayerSpoken at ${countdown.nextPrayer.timeFormatted}, in $remaining."
    } else {
      "Sıradaki $prayerSpoken vakti saat ${countdown.nextPrayer.timeFormatted}. Vakte $remaining kaldı."
    }
  }

  private fun specificPrayerResponse(data: DashboardData, name: PrayerName): String {
    val lang = data.language
    val entry = data.prayers.firstOrNull { it.name == name }
      ?: return lang.pick(
        "${name.label(lang)} vakti bulunamadı.",
        "${name.label(lang)} time could not be found.",
      )
    val now = System.currentTimeMillis()
    return if (entry.epochMillis > now) {
      val rem = PrayerCalculator.formatCountdownShort(entry.epochMillis - now, lang)
      if (lang == AppLanguage.ENGLISH) {
        "${name.spoken(lang)} in ${data.location.cityName} is at ${entry.timeFormatted}, in $rem."
      } else {
        "${data.location.cityName} için ${name.spoken(lang)} vakti saat ${entry.timeFormatted}. $rem kaldı."
      }
    } else {
      if (lang == AppLanguage.ENGLISH) {
        "Today's ${name.spoken(lang)} in ${data.location.cityName} was at ${entry.timeFormatted}."
      } else {
        "${data.location.cityName} için bugünkü ${name.spoken(lang)} vakti saat ${entry.timeFormatted} idi."
      }
    }
  }
}
