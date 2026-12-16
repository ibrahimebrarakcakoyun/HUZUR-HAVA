package com.example.auto

import android.Manifest
import androidx.car.app.CarContext
import androidx.car.app.CarToast
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.CarColor
import androidx.car.app.model.CarIcon
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.core.graphics.drawable.IconCompat
import com.example.R
import com.example.data.VakitHavaRepository
import com.example.voice.VoiceCommandManager
import com.example.voice.VoiceListeningState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class VoiceCommandCarScreen(
  carContext: CarContext,
  private val repository: VakitHavaRepository,
  private val voiceManager: VoiceCommandManager,
) : Screen(carContext) {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
  private var statusLine: String = ""

  override fun onGetTemplate(): Template {
    val lang = repository.dashboard.value.language
    val voiceState = voiceManager.voiceState.value
    val defaultStatus = statusLine.ifBlank {
      lang.pick(
        "Mikrofona dokunun veya aşağıdan hızlı sesli sorgu seçin.",
        "Tap the microphone or choose a quick voice query below.",
      )
    }
    val activeText = when (voiceState.state) {
      VoiceListeningState.LISTENING -> lang.pick(
        "Dinleniyor... Konuşabilirsiniz.",
        "Listening... You may speak now.",
      )
      VoiceListeningState.PROCESSING -> lang.pick(
        "Komut işleniyor...",
        "Processing command...",
      )
      VoiceListeningState.SPEAKING -> voiceState.lastResponseText
      else -> voiceState.lastResponseText.ifBlank { defaultStatus }
    }

    val listBuilder = ItemList.Builder()

    listBuilder.addItem(
      Row.Builder()
        .setTitle(lang.pick("Mikrofonla Sesli Komut", "Voice Command via Microphone"))
        .addText(activeText)
        .setImage(
          CarIcon.Builder(IconCompat.createWithResource(carContext, R.drawable.ic_car_mic))
            .setTint(CarColor.PRIMARY)
            .build()
        )
        .setOnClickListener {
          triggerVoiceRecognition()
        }
        .build()
    )

    val quickQueries = listOf(
      lang.pick("Sürüş Özetini Oku", "Read Driving Summary") to lang.pick("özet", "summary"),
      lang.pick("Yağmur Ne Zaman?", "When Will It Rain?") to lang.pick("yağmur ne zaman", "when will it rain"),
      lang.pick("Sıradaki Namaz Vakti", "Next Prayer Time") to lang.pick("namaz vakti", "next prayer"),
      lang.pick("En Yakın Cami", "Nearest Mosque") to lang.pick("en yakın cami", "nearest mosque"),
      lang.pick("Kıble Yönü", "Qibla Direction") to lang.pick("kıble", "qibla"),
    )

    quickQueries.forEach { (title, query) ->
      listBuilder.addItem(
        Row.Builder()
          .setTitle(title)
          .addText(lang.pick("Sesli yanıt için dokunun", "Tap for voice response"))
          .setImage(
            CarIcon.Builder(IconCompat.createWithResource(carContext, R.drawable.ic_car_speaker))
              .setTint(CarColor.SECONDARY)
              .build()
          )
          .setOnClickListener {
            scope.launch {
              if ((query == "en yakın cami" || query == "nearest mosque") &&
                repository.dashboard.value.nearbyMosques.isEmpty()
              ) {
                repository.fetchNearbyMosques()
              }
              val response = voiceManager.handleTextQuery(
                query = query,
                data = repository.dashboard.value,
                onRefreshRequested = { scope.launch { repository.refresh() } },
              )
              statusLine = response
              invalidate()
            }
          }
          .build()
      )
    }

    return ListTemplate.Builder()
      .setTitle(lang.pick("Sesli Asistan", "Voice Assistant"))
      .setHeaderAction(Action.BACK)
      .setSingleList(listBuilder.build())
      .build()
  }

  private fun triggerVoiceRecognition() {
    if (!voiceManager.hasAudioPermission()) {
      carContext.requestPermissions(listOf(Manifest.permission.RECORD_AUDIO)) { granted, _ ->
        if (granted.contains(Manifest.permission.RECORD_AUDIO)) {
          startListeningNow()
        } else {
          val lang = repository.dashboard.value.language
          CarToast.makeText(
            carContext,
            lang.pick("Mikrofon izni verilmedi", "Microphone permission denied"),
            CarToast.LENGTH_SHORT,
          ).show()
        }
      }
    } else {
      startListeningNow()
    }
  }

  private fun startListeningNow() {
    voiceManager.startListening(
      dataProvider = { repository.dashboard.value },
      onRefreshRequested = { scope.launch { repository.refresh() } },
      onResultCallback = { recognized, response ->
        statusLine = if (recognized.isNotBlank()) "“$recognized” → $response" else response
        invalidate()
      },
    )
    invalidate()
  }
}
