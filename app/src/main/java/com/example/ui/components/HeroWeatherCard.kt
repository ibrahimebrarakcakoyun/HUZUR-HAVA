package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.DailyInsights
import com.example.model.AppLanguage
import com.example.model.DashboardData
import com.example.model.WeatherCondition
import com.example.ui.theme.AmberGold
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SlateMist
import com.example.ui.theme.StarlightWhite
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class CardWeatherParticle(
  val xFraction: Float,
  val yFraction: Float,
  val speedCycles: Int,
  val sizeScale: Float,
  val phase: Float,
)

@Composable
fun HeroWeatherCard(
  data: DashboardData,
  modifier: Modifier = Modifier,
) {
  val lang = LocalAppLanguage.current
  val weather = data.weather
  val condition = weather?.condition ?: WeatherCondition.PARTLY_CLOUDY
  val isDay = weather?.isDay ?: true

  val (targetStart, targetEnd, targetBorder, targetAccent) = remember(condition, isDay) {
    when (condition) {
      WeatherCondition.CLEAR -> if (isDay) {
        listOf(
          Color(0xCC1B4680),
          Color(0xCC275E9E),
          Color(0x55FBBF24),
          AmberGold,
        )
      } else {
        listOf(
          Color(0xCC0D1B38),
          Color(0xCC172D58),
          Color(0x4467E8F9),
          SkyCyan,
        )
      }
      WeatherCondition.PARTLY_CLOUDY -> if (isDay) {
        listOf(
          Color(0xC8193B6B),
          Color(0xC8255287),
          Color(0x4093C5FD),
          SkyCyan,
        )
      } else {
        listOf(
          Color(0xCC102242),
          Color(0xCC1B345E),
          Color(0x3893C5FD),
          SkyCyan,
        )
      }
      WeatherCondition.CLOUDY -> listOf(
        Color(0xCC1D2F4A),
        Color(0xCC2D4566),
        Color(0x44CBD5E1),
        Color(0xFFBAE6FD),
      )
      WeatherCondition.FOG -> listOf(
        Color(0xCC23354A),
        Color(0xCC3C526B),
        Color(0x55CBD5E1),
        Color(0xFFE2E8F0),
      )
      WeatherCondition.DRIZZLE, WeatherCondition.RAIN -> listOf(
        Color(0xD00F2542),
        Color(0xD01C3F66),
        Color(0x6638BDF8),
        Color(0xFF7DD3FC),
      )
      WeatherCondition.THUNDERSTORM -> listOf(
        Color(0xDC111932),
        Color(0xDC242B4F),
        Color(0x70FBBF24),
        Color(0xFFFDE047),
      )
      WeatherCondition.SNOW -> listOf(
        Color(0xCC1C395E),
        Color(0xCC335C8A),
        Color(0x77E0F2FE),
        Color(0xFFE0F2FE),
      )
    }
  }

  val perfMode = LocalPerformanceMode.current
  val startColor: Color
  val endColor: Color
  val borderColor: Color
  val accentColor: Color

  if (perfMode) {
    startColor = targetStart
    endColor = targetEnd
    borderColor = targetBorder
    accentColor = targetAccent
  } else {
    val animStart by animateColorAsState(targetStart, tween(700), label = "cardStart")
    val animEnd by animateColorAsState(targetEnd, tween(700), label = "cardEnd")
    val animBorder by animateColorAsState(targetBorder, tween(700), label = "cardBorder")
    val animAccent by animateColorAsState(targetAccent, tween(700), label = "cardAccent")
    startColor = animStart
    endColor = animEnd
    borderColor = animBorder
    accentColor = animAccent
  }

  val cardParticles = remember {
    List(32) { idx ->
      CardWeatherParticle(
        xFraction = ((idx * 31 + 7) % 100) / 100f,
        yFraction = ((idx * 47 + 13) % 100) / 100f,
        speedCycles = 1 + (idx % 3),
        sizeScale = 0.7f + (idx % 4) * 0.28f,
        phase = idx * 0.52f,
      )
    }
  }

  val rainPhase: Float
  val slowPhase: Float
  val swayAngle: Float
  val stormCycle: Float

  if (perfMode) {
    rainPhase = 0f
    slowPhase = 0.2f
    swayAngle = 0f
    stormCycle = 0f
  } else {
    val infinite = rememberInfiniteTransition(label = "heroCardAtmosphere")
    val animRain by infinite.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
      label = "cardRain",
    )
    val animSlow by infinite.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart),
      label = "cardSlow",
    )
    val animSway by infinite.animateFloat(
      initialValue = 0f,
      targetValue = (2f * PI).toFloat(),
      animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
      label = "cardSway",
    )
    val animStorm by infinite.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(4800, easing = LinearEasing), RepeatMode.Restart),
      label = "cardStorm",
    )
    rainPhase = animRain
    slowPhase = animSlow
    swayAngle = animSway
    stormCycle = animStorm
  }

  val flashAlpha = if (!perfMode && condition == WeatherCondition.THUNDERSTORM) {
    when {
      stormCycle in 0.14f..0.18f -> 0.24f
      stormCycle in 0.20f..0.23f -> 0.16f
      stormCycle in 0.72f..0.75f -> 0.20f
      else -> 0f
    }
  } else {
    0f
  }

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(28.dp))
      .testTag("hero_weather_card"),
    shape = RoundedCornerShape(28.dp),
    color = Color.Transparent,
    border = BorderStroke(1.dp, borderColor),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(Brush.linearGradient(listOf(startColor, endColor))),
    ) {
      // Live in-card weather effect canvas (skipped in Performance Mode)
      if (!perfMode) {
        Canvas(modifier = Modifier.matchParentSize()) {
        when (condition) {
          WeatherCondition.RAIN, WeatherCondition.DRIZZLE, WeatherCondition.THUNDERSTORM -> {
            if (flashAlpha > 0f) {
              drawRect(color = Color(0xFFE0F2FE).copy(alpha = flashAlpha), size = size)
            }
            val count = if (condition == WeatherCondition.DRIZZLE) 18 else cardParticles.size
            val dropAlpha = when (condition) {
              WeatherCondition.DRIZZLE -> 0.26f
              WeatherCondition.THUNDERSTORM -> 0.45f
              else -> 0.36f
            }
            val windShift = if (condition == WeatherCondition.THUNDERSTORM) 18f else 10f
            for (i in 0 until count) {
              val p = cardParticles[i]
              val x = ((p.xFraction + rainPhase * 0.08f) % 1f) * size.width
              val y = ((p.yFraction + rainPhase * p.speedCycles) % 1f) * size.height
              val len = 18f + p.sizeScale * 14f
              drawLine(
                color = Color(0xFFBAE6FD).copy(alpha = dropAlpha),
                start = Offset(x, y),
                end = Offset(x - windShift * p.sizeScale, y + len),
                strokeWidth = 1.6f + p.sizeScale * 0.7f,
                cap = StrokeCap.Round,
              )
              // Bottom edge splash ripple
              if (y > size.height * 0.88f) {
                val rippleProgress = ((y - size.height * 0.88f) / (size.height * 0.12f)).coerceIn(0f, 1f)
                drawOval(
                  color = Color(0xFF7DD3FC).copy(alpha = (1f - rippleProgress) * 0.32f),
                  topLeft = Offset(x - 10f * rippleProgress, size.height - 8f),
                  size = Size(20f * rippleProgress + 4f, 4f),
                  style = Stroke(width = 1.2f),
                )
              }
            }
          }

          WeatherCondition.SNOW -> {
            // Frosty snow rim at bottom of card
            drawRect(
              brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color(0x33E0F2FE)),
                startY = size.height * 0.72f,
                endY = size.height,
              ),
              size = size,
            )
            cardParticles.forEachIndexed { idx, p ->
              val sway = sin(swayAngle + p.phase) * 14f
              val x = p.xFraction * size.width + sway
              val y = ((p.yFraction + slowPhase * p.speedCycles) % 1f) * size.height
              val r = 2.4f * p.sizeScale
              if (idx % 3 == 0) {
                drawSnowCrystal(
                  center = Offset(x, y),
                  radius = r * 1.9f,
                  alpha = 0.68f,
                )
              } else {
                drawCircle(
                  color = Color.White.copy(alpha = 0.55f),
                  radius = r,
                  center = Offset(x, y),
                )
              }
            }
          }

          WeatherCondition.CLEAR -> {
            if (isDay) {
              // Warm sun glow & subtle rays from top-right
              val sunCenter = Offset(size.width * 0.86f, size.height * 0.14f)
              drawCircle(
                brush = Brush.radialGradient(
                  colors = listOf(Color(0x4DFBBF24), Color.Transparent),
                  center = sunCenter,
                  radius = size.maxDimension * 0.62f,
                ),
                radius = size.maxDimension * 0.62f,
                center = sunCenter,
              )
              val raySpin = slowPhase * 0.4f
              for (i in 0 until 5) {
                val angle = -2.7f + i * 0.28f + sin(swayAngle + i) * 0.04f + raySpin * 0.05f
                val endX = sunCenter.x + cos(angle) * size.width * 0.72f
                val endY = sunCenter.y - sin(angle) * size.height * 0.75f
                drawLine(
                  brush = Brush.linearGradient(
                    colors = listOf(Color(0x28FDE68A), Color.Transparent),
                    start = sunCenter,
                    end = Offset(endX, endY),
                  ),
                  start = sunCenter,
                  end = Offset(endX, endY),
                  strokeWidth = 24f,
                  cap = StrokeCap.Round,
                )
              }
            } else {
              // Subtle twinkling stars inside night clear card
              cardParticles.take(18).forEach { p ->
                val twinkle = 0.25f + 0.65f * ((sin(swayAngle + p.phase) + 1f) / 2f)
                drawCircle(
                  color = Color(0xFFE0F2FE).copy(alpha = twinkle * 0.75f),
                  radius = 1.4f * p.sizeScale,
                  center = Offset(p.xFraction * size.width, p.yFraction * size.height * 0.75f),
                )
              }
            }
          }

          WeatherCondition.FOG -> {
            for (band in 0 until 3) {
              val offset = ((slowPhase + band * 0.33f) % 1f) * size.width * 0.35f - size.width * 0.15f
              drawRoundRect(
                brush = Brush.horizontalGradient(
                  colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.11f), Color.Transparent),
                ),
                topLeft = Offset(offset, size.height * (0.22f + band * 0.26f)),
                size = Size(size.width * 0.85f, 34f),
                cornerRadius = CornerRadius(17f, 17f),
              )
            }
          }

          WeatherCondition.CLOUDY, WeatherCondition.PARTLY_CLOUDY -> {
            val drift1 = ((slowPhase + 0.1f) % 1f) * size.width * 0.3f - 40f
            val drift2 = ((slowPhase + 0.6f) % 1f) * size.width * 0.25f
            drawOval(
              color = Color.White.copy(alpha = 0.06f),
              topLeft = Offset(drift1, -18f),
              size = Size(size.width * 0.6f, 84f),
            )
            drawOval(
              color = Color.White.copy(alpha = 0.05f),
              topLeft = Offset(size.width * 0.45f - drift2, size.height * 0.16f),
              size = Size(size.width * 0.55f, 70f),
            )
          }
        }
      }
      }

      Column(modifier = Modifier.padding(20.dp)) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(50),
            color = accentColor.copy(alpha = 0.18f),
            border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.45f)),
          ) {
            Text(
              text = conditionStatusBadge(condition, isDay, lang),
              style = MaterialTheme.typography.labelMedium,
              color = accentColor,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            )
          }
          weather?.airQuality?.let { aqi ->
            Surface(
              shape = RoundedCornerShape(50),
              color = Color.Black.copy(alpha = 0.25f),
              border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.18f)),
            ) {
              Text(
                text = "AQI ${aqi.europeanAqi} • ${aqi.label(lang)}",
                style = MaterialTheme.typography.labelMedium,
                color = StarlightWhite,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (weather != null) "${weather.temperatureC.roundToInt()}°" else "--°",
              style = MaterialTheme.typography.displayLarge,
              color = StarlightWhite,
            )
            Text(
              text = weather?.condition?.label(lang) ?: lang.pick("Hava verisi yükleniyor...", "Loading weather data..."),
              style = MaterialTheme.typography.titleLarge,
              color = accentColor,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = weather?.condition?.drivingAdvice(lang) ?: lang.pick("Anlık meteoroloji verisi alınıyor", "Fetching live weather data"),
              style = MaterialTheme.typography.bodyMedium,
              color = SlateMist,
            )
          }

          AnimatedWeatherIcon(
            condition = condition,
            isDay = isDay,
            modifier = Modifier.size(96.dp),
          )
        }

        if (weather != null) {
          Spacer(modifier = Modifier.height(16.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            WeatherStatChip(
              icon = Icons.Rounded.Thermostat,
              label = lang.pick("Hissedilen", "Feels like"),
              value = "${weather.apparentTempC.roundToInt()}°",
              tint = accentColor,
              modifier = Modifier.weight(1f),
            )
            WeatherStatChip(
              icon = Icons.Rounded.Air,
              label = lang.pick(
                "Rüzgar (${DailyInsights.windCompassShort(weather.windDirectionDeg, lang)})",
                "Wind (${DailyInsights.windCompassShort(weather.windDirectionDeg, lang)})",
              ),
              value = "${weather.windSpeedKmh.roundToInt()} ${lang.pick("km/s", "km/h")}",
              tint = accentColor,
              modifier = Modifier.weight(1f),
            )
            WeatherStatChip(
              icon = Icons.Rounded.WaterDrop,
              label = lang.pick("Nem", "Humidity"),
              value = lang.pick("%${weather.humidityPercent}", "${weather.humidityPercent}%"),
              tint = accentColor,
              modifier = Modifier.weight(1f),
            )
            WeatherStatChip(
              icon = Icons.Rounded.Speed,
              label = lang.pick("Basınç", "Pressure"),
              value = "${weather.pressureHpa}",
              tint = accentColor,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun WeatherStatChip(
  icon: ImageVector,
  label: String,
  value: String,
  tint: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = Color.Black.copy(alpha = 0.22f),
    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.08f)),
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = tint,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.labelLarge,
        color = StarlightWhite,
        maxLines = 1,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = SlateMist,
        maxLines = 1,
      )
    }
  }
}

private fun conditionStatusBadge(
  condition: WeatherCondition,
  isDay: Boolean,
  language: AppLanguage,
): String =
  when (condition) {
    WeatherCondition.CLEAR -> if (isDay) {
      language.pick("GÜNEŞLİ ATMOSFER", "SUNNY SKY")
    } else {
      language.pick("AÇIK GECE GÖĞÜ", "CLEAR NIGHT SKY")
    }
    WeatherCondition.PARTLY_CLOUDY -> if (isDay) {
      language.pick("PARÇALI BULUTLU", "PARTLY CLOUDY")
    } else {
      language.pick("AY IŞIĞI & BULUT", "MOONLIT & CLOUDY")
    }
    WeatherCondition.CLOUDY -> language.pick("KAPALI & BULUTLU", "OVERCAST SKIES")
    WeatherCondition.FOG -> language.pick("SİSLİ HAVA KOŞULU", "FOGGY CONDITIONS")
    WeatherCondition.DRIZZLE -> language.pick("HAFİF YAĞMUR", "LIGHT DRIZZLE")
    WeatherCondition.RAIN -> language.pick("YAĞIŞLI ATMOSFER", "RAINY ATMOSPHERE")
    WeatherCondition.SNOW -> language.pick("KAR YAĞIŞI AKTİF", "SNOWFALL ACTIVE")
    WeatherCondition.THUNDERSTORM -> language.pick("FIRTINA & ŞİMŞEK", "THUNDERSTORM")
  }

internal fun DrawScope.drawSnowCrystal(
  center: Offset,
  radius: Float,
  alpha: Float,
) {
  val stroke = (radius * 0.26f).coerceAtLeast(1.2f)
  val color = Color.White.copy(alpha = alpha)
  for (branch in 0 until 3) {
    val angle = branch * (PI / 3.0)
    val dx = (cos(angle) * radius).toFloat()
    val dy = (sin(angle) * radius).toFloat()
    drawLine(
      color = color,
      start = Offset(center.x - dx, center.y - dy),
      end = Offset(center.x + dx, center.y + dy),
      strokeWidth = stroke,
      cap = StrokeCap.Round,
    )
  }
}

internal fun DrawScope.drawLightningBolt(
  topCenter: Offset,
  height: Float,
  color: Color,
  strokeWidth: Float,
) {
  val path = Path().apply {
    moveTo(topCenter.x + height * 0.08f, topCenter.y)
    lineTo(topCenter.x - height * 0.22f, topCenter.y + height * 0.48f)
    lineTo(topCenter.x + height * 0.04f, topCenter.y + height * 0.48f)
    lineTo(topCenter.x - height * 0.14f, topCenter.y + height)
  }
  drawPath(
    path = path,
    color = color,
    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
  )
}
