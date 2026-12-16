package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocalCarWash
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.DailyInsights
import com.example.domain.PrayerCalculator
import com.example.model.DashboardData
import com.example.model.LocationState
import com.example.model.WeatherCondition
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CelestialCard
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.MidnightSapphire
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SlateMist
import com.example.ui.theme.StarlightWhite
import com.example.voice.VoiceListeningState
import com.example.voice.VoiceUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private data class QuickVoiceCommandItem(
  val label: String,
  val query: String,
  val icon: ImageVector,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutoDrivingModeSection(
  data: DashboardData,
  nowMillis: Long,
  voiceState: VoiceUiState,
  onSpeakSummary: () -> Unit,
  onMicClick: () -> Unit,
  onStopAudio: () -> Unit,
  onQuickVoiceQuery: (String) -> Unit,
  onLoadMosques: () -> Unit,
  onSelectSavedLocation: (LocationState) -> Unit,
  onToggleAutoAnnouncements: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val lang = data.language
  val perfMode = LocalPerformanceMode.current
  var selectedAutoTab by remember { mutableIntStateOf(0) }
  val countdown = data.computeCountdown(nowMillis)
  val weather = data.weather
  val condition = weather?.condition ?: WeatherCondition.PARTLY_CLOUDY
  val isDay = weather?.isDay ?: true
  val daylight = DailyInsights.computeDaylightSummary(data.prayers, nowMillis, lang)

  val liveClockText = remember(nowMillis / 1000L, lang) {
    SimpleDateFormat("HH:mm:ss", lang.locale).format(Date(nowMillis))
  }

  val isListening = voiceState.state == VoiceListeningState.LISTENING
  val isSpeaking = voiceState.state == VoiceListeningState.SPEAKING
  val isVoiceActive = isListening || isSpeaking

  val micScale: Float
  val beaconAlpha: Float
  if (perfMode) {
    micScale = 1f
    beaconAlpha = 0.9f
  } else {
    val pulseInf = rememberInfiniteTransition(label = "cockpitPulse")
    val animMic by pulseInf.animateFloat(
      initialValue = 1f,
      targetValue = if (isListening) 1.12f else 1f,
      animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
      label = "micScale",
    )
    val animBeacon by pulseInf.animateFloat(
      initialValue = 0.35f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
      label = "beaconAlpha",
    )
    micScale = animMic
    beaconAlpha = animBeacon
  }

  val cockpitGradient = remember(condition, isDay) {
    when (condition) {
      WeatherCondition.CLEAR -> if (isDay) {
        listOf(Color(0xFF0A2447), Color(0xFF133A6B))
      } else {
        listOf(Color(0xFF050C1D), Color(0xFF0F2142))
      }
      WeatherCondition.THUNDERSTORM -> listOf(Color(0xFF0A0F24), Color(0xFF1B2344))
      WeatherCondition.RAIN, WeatherCondition.DRIZZLE -> listOf(Color(0xFF071A30), Color(0xFF123254))
      WeatherCondition.SNOW -> listOf(Color(0xFF0F243D), Color(0xFF1F426B))
      WeatherCondition.FOG -> listOf(Color(0xFF132030), Color(0xFF25374B))
      WeatherCondition.CLOUDY, WeatherCondition.PARTLY_CLOUDY -> listOf(Color(0xFF09182E), Color(0xFF142D50))
    }
  }

  val borderTint = when (condition) {
    WeatherCondition.CLEAR -> if (isDay) AmberGold.copy(alpha = 0.45f) else SkyCyan.copy(alpha = 0.45f)
    WeatherCondition.THUNDERSTORM -> Color(0xFFFACC15).copy(alpha = 0.48f)
    else -> SkyCyan.copy(alpha = 0.38f)
  }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // High-contrast Live Android Auto Cockpit Card
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = Color.Transparent,
      border = BorderStroke(1.5.dp, borderTint),
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(28.dp))
        .testTag("auto_cockpit_card"),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(Brush.linearGradient(cockpitGradient))
          .padding(18.dp),
      ) {
        // Cockpit Header with Live Clock & Beacon
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(SkyCyan.copy(alpha = 0.16f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.DirectionsCar,
                contentDescription = lang.pick("Android Auto Sürüş Modu", "Android Auto Driving Mode"),
                tint = SkyCyan,
                modifier = Modifier.size(22.dp),
              )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = lang.pick("Android Auto Kokpit", "Android Auto Cockpit"),
                style = MaterialTheme.typography.titleMedium,
                color = StarlightWhite,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = lang.pick(
                  "${data.location.cityName} • Yüksek Kontrast HUD",
                  "${data.location.cityName} • High Contrast HUD",
                ),
                style = MaterialTheme.typography.labelMedium,
                color = SlateMist,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Column(horizontalAlignment = Alignment.End) {
            Surface(
              shape = RoundedCornerShape(50),
              color = EmeraldMint.copy(alpha = 0.14f),
              border = BorderStroke(0.8.dp, EmeraldMint.copy(alpha = 0.45f)),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(EmeraldMint.copy(alpha = beaconAlpha)),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text = lang.pick("CANLI", "LIVE"),
                  style = MaterialTheme.typography.labelSmall,
                  color = EmeraldMint,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
              text = liveClockText,
              style = MaterialTheme.typography.labelLarge,
              color = SkyCyan,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Tab strip mirroring Car App Library TabTemplate
        val autoTabs = remember(lang) {
          listOf(
            lang.pick("Özet", "Summary") to Icons.Rounded.DirectionsCar,
            lang.pick("İbadet", "Worship") to Icons.Rounded.Mosque,
            lang.pick("Hava", "Weather") to Icons.Rounded.WbSunny,
            lang.pick("Camiler", "Mosques") to Icons.Rounded.LocationOn,
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          autoTabs.forEachIndexed { idx, (title, icon) ->
            val selected = selectedAutoTab == idx
            FilterChip(
              selected = selected,
              onClick = {
                selectedAutoTab = idx
                if (idx == 3 && data.nearbyMosques.isEmpty()) onLoadMosques()
              },
              leadingIcon = {
                Icon(
                  imageVector = icon,
                  contentDescription = null,
                  modifier = Modifier.size(15.dp),
                )
              },
              label = { Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = AmberGold,
                selectedLabelColor = MidnightSapphire,
                selectedLeadingIconColor = MidnightSapphire,
                containerColor = CelestialCard.copy(alpha = 0.78f),
                labelColor = StarlightWhite,
                iconColor = SkyCyan,
              ),
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("auto_preview_tab_$idx"),
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val renderAutoTab: @Composable (Int) -> Unit = { tab ->
          when (tab) {
            0 -> {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Next Prayer Card with Progress Ring & Live Countdown
                Surface(
                  shape = RoundedCornerShape(20.dp),
                  color = Color(0xFF10223E).copy(alpha = 0.90f),
                  border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.30f)),
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable {
                      countdown?.nextPrayer?.name?.label(lang)?.let { onQuickVoiceQuery(it) }
                    },
                ) {
                  Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = if (countdown != null) {
                          lang.pick(
                            "SIRADAKİ VAKİT • ${countdown.nextPrayer.name.label(lang).uppercase(lang.locale)}",
                            "NEXT PRAYER • ${countdown.nextPrayer.name.label(lang).uppercase(lang.locale)}",
                          )
                        } else {
                          lang.pick("NAMAZ VAKİTLERİ", "PRAYER TIMES")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberGold,
                        fontWeight = FontWeight.Bold,
                      )
                      Spacer(modifier = Modifier.height(2.dp))
                      Text(
                        text = countdown?.let {
                          PrayerCalculator.formatCountdownHms(it.remainingMillis)
                        } ?: "--:--:--",
                        style = MaterialTheme.typography.headlineLarge,
                        color = StarlightWhite,
                        fontWeight = FontWeight.Bold,
                      )
                      Text(
                        text = if (countdown != null) {
                          lang.pick(
                            "Saat ${countdown.nextPrayer.timeFormatted} • ${data.location.cityName}",
                            "At ${countdown.nextPrayer.timeFormatted} • ${data.location.cityName}",
                          )
                        } else {
                          lang.pick("Vakit hesaplanıyor...", "Calculating prayer time...")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMist,
                      )
                    }

                    Box(
                      modifier = Modifier.size(68.dp),
                      contentAlignment = Alignment.Center,
                    ) {
                      PrayerProgressRing(
                        progress = countdown?.progressFraction ?: 0.5f,
                        modifier = Modifier.size(68.dp),
                      )
                      Icon(
                        imageVector = Icons.Rounded.Mosque,
                        contentDescription = lang.pick("Sıradaki vakit göstergesi", "Next prayer indicator"),
                        tint = AmberGold,
                        modifier = Modifier.size(22.dp),
                      )
                    }
                  }
                }

                // Driving Weather Summary Card with AnimatedWeatherIcon
                Surface(
                  shape = RoundedCornerShape(20.dp),
                  color = Color(0xFF10223E).copy(alpha = 0.90f),
                  border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.28f)),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      AnimatedWeatherIcon(
                        condition = condition,
                        isDay = isDay,
                        modifier = Modifier.size(56.dp),
                      )
                      Spacer(modifier = Modifier.width(12.dp))
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = if (weather != null) {
                            "${weather.temperatureC.roundToInt()}°C • ${weather.condition.label(lang)}"
                          } else {
                            lang.pick("Hava Durumu Yükleniyor", "Loading Weather")
                          },
                          style = MaterialTheme.typography.titleLarge,
                          color = StarlightWhite,
                          fontWeight = FontWeight.Bold,
                        )
                        Text(
                          text = weather?.condition?.drivingAdvice(lang)
                            ?: lang.pick("Konum verisi bekleniyor...", "Waiting for location data..."),
                          style = MaterialTheme.typography.bodyMedium,
                          color = SkyCyan,
                        )
                      }
                    }

                    if (weather != null) {
                      Spacer(modifier = Modifier.height(12.dp))
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        CockpitTelemetryPill(
                          icon = Icons.Rounded.Air,
                          title = lang.pick("Rüzgar & Nem", "Wind & Humidity"),
                          value = lang.pick(
                            "${weather.windSpeedKmh.roundToInt()} km/s ${DailyInsights.windCompassShort(weather.windDirectionDeg, lang)} • %${weather.humidityPercent}",
                            "${weather.windSpeedKmh.roundToInt()} km/h ${DailyInsights.windCompassShort(weather.windDirectionDeg, lang)} • ${weather.humidityPercent}%",
                          ),
                          accent = SkyCyan,
                          modifier = Modifier.weight(1f),
                        )
                        val aqi = weather.airQuality
                        CockpitTelemetryPill(
                          icon = Icons.Rounded.WbSunny,
                          title = if (aqi != null) lang.pick("Hava Kalitesi", "Air Quality") else lang.pick("Gün Işığı", "Daylight"),
                          value = when {
                            aqi != null -> "AQI ${aqi.europeanAqi} • ${aqi.label(lang)}"
                            daylight != null -> "${daylight.sunriseLabel} - ${daylight.sunsetLabel}"
                            else -> lang.pick(
                              "Hissedilen ${weather.apparentTempC.roundToInt()}°",
                              "Feels like ${weather.apparentTempC.roundToInt()}°",
                            )
                          },
                          accent = AmberGold,
                          modifier = Modifier.weight(1f),
                        )
                      }
                    }
                  }
                }

                val kerahat = DailyInsights.computeKerahatStatus(data.prayers, nowMillis, lang)
                val specialDay = DailyInsights.computeSpecialDayInfo(data.hijriDate, data.prayers, nowMillis, lang)
                if (kerahat != null || specialDay != null) {
                  Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (kerahat != null) Color(0xFF3B1F16) else Color(0xFF142B3E),
                    border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                      Text(
                        text = kerahat?.title ?: specialDay?.badgeTitle.orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                        color = AmberGold,
                        fontWeight = FontWeight.Bold,
                      )
                      Text(
                        text = kerahat?.detail ?: specialDay?.ramadanHighlight ?: specialDay?.subtitle.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = StarlightWhite,
                      )
                    }
                  }
                }
              }
            }
            1 -> {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                data.prayers.forEach { entry ->
                  val prayerLabel = entry.name.label(lang)
                  val isNext = countdown?.nextPrayer?.name == entry.name
                  val isPassed = entry.epochMillis < nowMillis && !isNext
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(16.dp))
                      .background(
                        when {
                          isNext -> AmberGold.copy(alpha = 0.22f)
                          isPassed -> Color(0xFF0D1B32)
                          else -> Color(0xFF142642)
                        }
                      )
                      .clickable { onQuickVoiceQuery(prayerLabel) }
                      .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Box(
                        modifier = Modifier
                          .size(8.dp)
                          .clip(CircleShape)
                          .background(
                            when {
                              isNext -> AmberGold
                              isPassed -> SlateMist.copy(alpha = 0.4f)
                              else -> SkyCyan
                            }
                          ),
                      )
                      Spacer(modifier = Modifier.width(10.dp))
                      Text(
                        text = prayerLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = when {
                          isNext -> AmberGold
                          isPassed -> SlateMist
                          else -> StarlightWhite
                        },
                        fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                      )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Text(
                        text = entry.timeFormatted,
                        style = MaterialTheme.typography.titleLarge,
                        color = if (isNext) AmberGold else StarlightWhite,
                        fontWeight = FontWeight.Bold,
                      )
                      Spacer(modifier = Modifier.width(8.dp))
                      Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = lang.pick("$prayerLabel sesli oku", "Speak $prayerLabel"),
                        tint = if (isNext) AmberGold else SlateMist,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  }
                }
              }
            }
            2 -> {
              val nowSec = nowMillis / 1000L
              val upcoming = weather?.upcomingHourly(nowSec)?.take(4).orEmpty()
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (upcoming.isEmpty()) {
                  Text(
                    text = lang.pick("Saatlik tahmin verisi hazırlanıyor...", "Preparing hourly forecast..."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMist,
                  )
                } else {
                  upcoming.forEach { hour ->
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF142642))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                      ) {
                        AnimatedWeatherIcon(
                          condition = hour.condition,
                          isDay = hour.isDay,
                          modifier = Modifier.size(34.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                          Text(
                            text = "${hour.timeLabel} • ${hour.condition.label(lang)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = StarlightWhite,
                          )
                          Text(
                            text = lang.pick(
                              "Yağış olasılığı %${hour.precipProb}",
                              "Precipitation chance ${hour.precipProb}%",
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = SlateMist,
                          )
                        }
                      }
                      Text(
                        text = "${hour.tempC.roundToInt()}°C",
                        style = MaterialTheme.typography.titleLarge,
                        color = SkyCyan,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                  }
                }
              }
            }
            else -> {
              val ctx = LocalContext.current
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(AmberGold.copy(alpha = 0.20f))
                    .clickable {
                      val query = lang.pick("cami", "mosque")
                      val uri = Uri.parse("geo:${data.location.latitude},${data.location.longitude}?q=$query")
                      runCatching {
                        ctx.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                      }
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = lang.pick("Haritada En Yakın Camilere Git", "Navigate to Nearest Mosques"),
                    style = MaterialTheme.typography.titleMedium,
                    color = AmberGold,
                    fontWeight = FontWeight.Bold,
                  )
                  Icon(Icons.Rounded.Navigation, contentDescription = null, tint = AmberGold)
                }
                if (data.nearbyMosques.isEmpty()) {
                  Text(
                    text = if (data.isLoadingMosques) {
                      lang.pick("Yakındaki camiler taranıyor...", "Scanning nearby mosques...")
                    } else {
                      lang.pick(
                        "Yakındaki cami bulunamadıysa harita aramasını kullanabilirsiniz.",
                        "If no nearby mosques are listed, use map search above.",
                      )
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMist,
                  )
                } else {
                  data.nearbyMosques.take(4).forEach { mosque ->
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF142642))
                        .clickable {
                          val uri = Uri.parse("geo:${mosque.latitude},${mosque.longitude}?q=${mosque.latitude},${mosque.longitude}(${Uri.encode(mosque.name)})")
                          runCatching {
                            ctx.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                          }
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = mosque.name,
                          style = MaterialTheme.typography.titleMedium,
                          color = StarlightWhite,
                        )
                        Text(
                          text = "${DailyInsights.formatDistanceMeters(mosque.distanceMeters, lang)} • ${lang.pick("Yol tarifi", "Directions")}",
                          style = MaterialTheme.typography.labelMedium,
                          color = SkyCyan,
                        )
                      }
                      Icon(
                        imageVector = Icons.Rounded.Navigation,
                        contentDescription = lang.pick("${mosque.name} yol tarifi", "Directions to ${mosque.name}"),
                        tint = SkyCyan,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                }
              }
            }
          }
        }

        if (perfMode) {
          renderAutoTab(selectedAutoTab)
        } else {
          AnimatedContent(targetState = selectedAutoTab, label = "autoTab") { tab ->
            renderAutoTab(tab)
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Primary Android Auto Action Buttons
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = {
              if (isSpeaking) onStopAudio() else onSpeakSummary()
            },
            colors = ButtonDefaults.buttonColors(
              containerColor = AmberGold,
              contentColor = MidnightSapphire,
            ),
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("auto_speak_summary_button"),
          ) {
            Icon(
              imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (isSpeaking) lang.pick("Durdur", "Stop") else lang.pick("Sesli Oku", "Read Aloud"),
              fontWeight = FontWeight.Bold,
            )
          }

          FilledTonalButton(
            onClick = onMicClick,
            colors = ButtonDefaults.filledTonalButtonColors(
              containerColor = if (isListening) EmeraldMint.copy(alpha = 0.24f) else Color(0xFF1E3A68),
              contentColor = StarlightWhite,
            ),
            modifier = Modifier
              .weight(1f)
              .scale(micScale)
              .minimumInteractiveComponentSize()
              .testTag("auto_voice_command_button"),
          ) {
            Icon(
              imageVector = if (isListening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
              contentDescription = null,
              tint = if (isListening) EmeraldMint else SkyCyan,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (isListening) lang.pick("Dinliyor...", "Listening...") else lang.pick("Sesli Komut", "Voice Cmd"),
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }

    // Voice Assistant & Equalizer Quick Commands Card
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = CelestialCard.copy(alpha = 0.80f),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(18.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = lang.pick("Sesli Komut Asistanı", "Voice Command Assistant"),
            style = MaterialTheme.typography.titleMedium,
            color = StarlightWhite,
            fontWeight = FontWeight.Bold,
          )
          VoiceEqualizerBars(
            active = isVoiceActive,
            perfMode = perfMode,
            tint = if (isListening) EmeraldMint else SkyCyan,
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = if (voiceState.lastResponseText.isNotBlank()) {
            voiceState.lastResponseText
          } else {
            lang.pick(
              "Araç içinde eller serbest kullanım için mikrofona dokunun veya hızlı komut seçin.",
              "Tap the microphone or choose a quick command for hands-free driving use.",
            )
          },
          style = MaterialTheme.typography.bodyMedium,
          color = if (voiceState.lastResponseText.isNotBlank()) SkyCyan else SlateMist,
        )
        Spacer(modifier = Modifier.height(12.dp))

        val quickCommands = remember(lang) {
          listOf(
            QuickVoiceCommandItem(lang.pick("Hava nasıl?", "Weather?"), lang.pick("hava nasıl", "weather"), Icons.Rounded.WbSunny),
            QuickVoiceCommandItem(lang.pick("Hava kalitesi?", "Air quality?"), lang.pick("hava kalitesi", "air quality"), Icons.Rounded.Air),
            QuickVoiceCommandItem(lang.pick("Yağmur ne zaman?", "When rain?"), lang.pick("yağmur ne zaman", "when rain"), Icons.Rounded.Umbrella),
            QuickVoiceCommandItem(lang.pick("Namaz vakti?", "Prayer time?"), lang.pick("namaz vakti", "prayer time"), Icons.Rounded.Mosque),
            QuickVoiceCommandItem(lang.pick("En yakın cami", "Nearest mosque"), lang.pick("en yakın cami", "nearest mosque"), Icons.Rounded.LocationOn),
            QuickVoiceCommandItem(lang.pick("İftar / Akşam", "Iftar / Maghrib"), lang.pick("iftar", "iftar"), Icons.Rounded.NightsStay),
            QuickVoiceCommandItem(lang.pick("Araç yıkama?", "Car wash?"), lang.pick("araba yıkama", "car wash"), Icons.Rounded.LocalCarWash),
            QuickVoiceCommandItem(lang.pick("Kıble yönü", "Qibla direction"), lang.pick("kıble", "qibla"), Icons.Rounded.Explore),
            QuickVoiceCommandItem(lang.pick("Özeti oku", "Read summary"), lang.pick("özet", "summary"), Icons.Rounded.VolumeUp),
          )
        }
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          quickCommands.forEach { item ->
            FilterChip(
              selected = false,
              onClick = {
                if ((item.query == "en yakın cami" || item.query == "nearest mosque") && data.nearbyMosques.isEmpty()) {
                  onLoadMosques()
                }
                onQuickVoiceQuery(item.query)
              },
              leadingIcon = {
                Icon(
                  imageVector = item.icon,
                  contentDescription = null,
                  tint = SkyCyan,
                  modifier = Modifier.size(16.dp),
                )
              },
              label = { Text(item.label) },
              colors = FilterChipDefaults.filterChipColors(
                containerColor = Color.White.copy(alpha = 0.08f),
                labelColor = StarlightWhite,
              ),
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("voice_chip_${item.query.replace(" ", "_")}"),
            )
          }
        }
      }
    }

    // Long Trip & Auto Voice Announcements Card
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = CelestialCard.copy(alpha = 0.80f),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(18.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
              text = lang.pick("Otomatik Vakit & Yağış Anonsu", "Auto Prayer & Rain Announcements"),
              style = MaterialTheme.typography.titleMedium,
              color = StarlightWhite,
            )
            Text(
              text = lang.pick(
                "Android Auto bağlıyken vakit girince veya şiddetli yağışta otomatik sesli uyar.",
                "Speak automatic alerts on prayer arrival or heavy rain while Android Auto is active.",
              ),
              style = MaterialTheme.typography.bodySmall,
              color = SlateMist,
            )
          }
          Switch(
            checked = data.notificationSettings.autoVoiceAnnouncementsEnabled,
            onCheckedChange = onToggleAutoAnnouncements,
            colors = SwitchDefaults.colors(
              checkedThumbColor = MidnightSapphire,
              checkedTrackColor = AmberGold,
            ),
            modifier = Modifier.testTag("auto_driving_announcements_switch"),
          )
        }

        if (data.savedLocations.size > 1) {
          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = lang.pick("Uzun Yol Varış Şehri Seçimi", "Trip Destination City Selector"),
            style = MaterialTheme.typography.labelLarge,
            color = SkyCyan,
          )
          Spacer(modifier = Modifier.height(6.dp))
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            data.savedLocations.forEach { loc ->
              val selected = loc.cityName.equals(data.location.cityName, ignoreCase = true)
              FilterChip(
                selected = selected,
                onClick = { onSelectSavedLocation(loc) },
                label = { Text(loc.cityName) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = AmberGold,
                  selectedLabelColor = MidnightSapphire,
                  containerColor = Color.White.copy(alpha = 0.08f),
                  labelColor = StarlightWhite,
                ),
                modifier = Modifier.minimumInteractiveComponentSize(),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CockpitTelemetryPill(
  icon: ImageVector,
  title: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = Color.Black.copy(alpha = 0.24f),
    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.10f)),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = accent,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.labelSmall,
          color = SlateMist,
          maxLines = 1,
        )
        Text(
          text = value,
          style = MaterialTheme.typography.labelMedium,
          color = StarlightWhite,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun VoiceEqualizerBars(
  active: Boolean,
  perfMode: Boolean,
  tint: Color,
) {
  val heights: List<Float> = if (!active || perfMode) {
    if (active) listOf(12f, 20f, 15f, 22f, 11f) else listOf(6f, 10f, 7f, 10f, 6f)
  } else {
    val eqInf = rememberInfiniteTransition(label = "voiceEq")
    val b1 by eqInf.animateFloat(6f, 22f, infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "b1")
    val b2 by eqInf.animateFloat(18f, 7f, infiniteRepeatable(tween(340), RepeatMode.Reverse), label = "b2")
    val b3 by eqInf.animateFloat(8f, 24f, infiniteRepeatable(tween(490), RepeatMode.Reverse), label = "b3")
    val b4 by eqInf.animateFloat(20f, 8f, infiniteRepeatable(tween(380), RepeatMode.Reverse), label = "b4")
    val b5 by eqInf.animateFloat(6f, 19f, infiniteRepeatable(tween(460), RepeatMode.Reverse), label = "b5")
    listOf(b1, b2, b3, b4, b5)
  }

  Row(
    horizontalArrangement = Arrangement.spacedBy(3.dp),
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier.height(24.dp),
  ) {
    heights.forEach { h ->
      Box(
        modifier = Modifier
          .width(3.5.dp)
          .height(h.dp)
          .clip(RoundedCornerShape(50))
          .background(if (active) tint else SlateMist.copy(alpha = 0.4f)),
      )
    }
  }
}
