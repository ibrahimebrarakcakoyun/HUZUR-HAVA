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
  private var statusLine: String = "Mikrofona dokunun veya aşağıdan hızlı sesli sorgu seçin."

  override fun onGetTemplate(): Template {
    val voiceState = voiceManager.voiceState.value
    val activeText = when (voiceState.state) {
      VoiceListeningState.LISTENING -> "Dinleniyor... Konuşabilirsiniz."
      VoiceListeningState.PROCESSING -> "Komut işleniyor..."
      VoiceListeningState.SPEAKING -> voiceState.lastResponseText
      else -> voiceState.lastResponseText.ifBlank { statusLine }
    }

    val listBuilder = ItemList.Builder()

    listBuilder.addItem(
      Row.Builder()
        .setTitle("Mikrofonla Sesli Komut")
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
      "Sürüş Özetini Oku" to "özet",
      "Yağmur Ne Zaman?" to "yağmur ne zaman",
      "Sıradaki Namaz Vakti" to "namaz vakti",
      "En Yakın Cami" to "en yakın cami",
      "Kıble Yönü" to "kıble",
    )

    quickQueries.forEach { (title, query) ->
      listBuilder.addItem(
        Row.Builder()
          .setTitle(title)
          .addText("Sesli yanıt için dokunun")
          .setImage(
            CarIcon.Builder(IconCompat.createWithResource(carContext, R.drawable.ic_car_speaker))
              .setTint(CarColor.SECONDARY)
              .build()
          )
          .setOnClickListener {
            scope.launch {
              if (query == "en yakın cami" && repository.dashboard.value.nearbyMosques.isEmpty()) {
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
      .setTitle("Sesli Asistan")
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
          CarToast.makeText(carContext, "Mikrofon izni verilmedi", CarToast.LENGTH_SHORT).show()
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
