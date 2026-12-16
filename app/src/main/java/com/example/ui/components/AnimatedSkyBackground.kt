package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.model.AppLanguage
import com.example.model.PrayerName
import com.example.model.WeatherCondition
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val LocalPerformanceMode = compositionLocalOf { false }
val LocalAppLanguage = compositionLocalOf { AppLanguage.TURKISH }

private data class ParticleSeed(
  val xFraction: Float,
  val yFraction: Float,
  val speedCycles: Int,
  val depth: Float,
  val phase: Float,
)

@Composable
fun AnimatedSkyBackground(
  condition: WeatherCondition,
  isDay: Boolean,
  activePrayer: PrayerName?,
  modifier: Modifier = Modifier,
) {
  val perfMode = LocalPerformanceMode.current
  val (targetTop, targetMid, targetBottom) = remember(condition, isDay, activePrayer) {
    when (condition) {
      WeatherCondition.THUNDERSTORM -> if (isDay) {
        Triple(Color(0xFF0B1120), Color(0xFF1A2238), Color(0xFF2B3552))
      } else {
        Triple(Color(0xFF050814), Color(0xFF10172B), Color(0xFF1D2540))
      }
      WeatherCondition.RAIN, WeatherCondition.DRIZZLE -> if (isDay) {
        Triple(Color(0xFF0D2038), Color(0xFF1A3A59), Color(0xFF2B567D))
      } else {
        Triple(Color(0xFF061121), Color(0xFF0F223B), Color(0xFF1A3557))
      }
      WeatherCondition.SNOW -> if (isDay) {
        Triple(Color(0xFF1A3658), Color(0xFF2F5885), Color(0xFF537FAD))
      } else {
        Triple(Color(0xFF0D1D33), Color(0xFF183152), Color(0xFF294A73))
      }
      WeatherCondition.FOG -> if (isDay) {
        Triple(Color(0xFF22344B), Color(0xFF395069), Color(0xFF576F87))
      } else {
        Triple(Color(0xFF101A28), Color(0xFF1D2D40), Color(0xFF2D4259))
      }
      WeatherCondition.CLOUDY -> if (isDay) {
        Triple(Color(0xFF162C4A), Color(0xFF26456E), Color(0xFF3A5F8C))
      } else {
        Triple(Color(0xFF081224), Color(0xFF122340), Color(0xFF1D3559))
      }
      WeatherCondition.PARTLY_CLOUDY -> when {
        !isDay || activePrayer == PrayerName.YATSI || activePrayer == PrayerName.IMSAK ->
          Triple(Color(0xFF071022), Color(0xFF112447), Color(0xFF1C3866))
        activePrayer == PrayerName.AKSAM ->
          Triple(Color(0xFF1C1736), Color(0xFF47284A), Color(0xFF7A414A))
        else ->
          Triple(Color(0xFF0D2E5E), Color(0xFF1A4F8A), Color(0xFF2D71B3))
      }
      WeatherCondition.CLEAR -> when {
        !isDay || activePrayer == PrayerName.YATSI || activePrayer == PrayerName.IMSAK ->
          Triple(Color(0xFF050B1C), Color(0xFF0D1E3F), Color(0xFF163161))
        activePrayer == PrayerName.AKSAM ->
          Triple(Color(0xFF1B1536), Color(0xFF53284A), Color(0xFF96453C))
        else ->
          Triple(Color(0xFF0A326B), Color(0xFF165BA1), Color(0xFF2882CC))
      }
    }
  }

  val topColor: Color
  val midColor: Color
  val bottomColor: Color
  val fastPhase: Float
  val mediumPhase: Float
  val pulsePhase: Float
  val stormCycle: Float

  if (perfMode) {
    topColor = targetTop
    midColor = targetMid
    bottomColor = targetBottom
    fastPhase = 0f
    mediumPhase = 0.25f
    pulsePhase = 0.8f
    stormCycle = 0f
  } else {
    val animTop by animateColorAsState(targetTop, animationSpec = tween(900), label = "skyTop")
    val animMid by animateColorAsState(targetMid, animationSpec = tween(900), label = "skyMid")
    val animBottom by animateColorAsState(targetBottom, animationSpec = tween(900), label = "skyBottom")
    topColor = animTop
    midColor = animMid
    bottomColor = animBottom

    val infinite = rememberInfiniteTransition(label = "skyParticles")
    // Fast seamless loop (integer multipliers guarantee zero reset jump)
    val animFast by infinite.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
      label = "fastPhase",
    )
    val animMed by infinite.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
      label = "mediumPhase",
    )
    val animPulse by infinite.animateFloat(
      initialValue = 0f,
      targetValue = (2f * PI).toFloat(),
      animationSpec = infiniteRepeatable(tween(4500, easing = LinearEasing), RepeatMode.Restart),
      label = "pulsePhase",
    )
    val animStorm by infinite.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(5400, easing = LinearEasing), RepeatMode.Restart),
      label = "stormCycle",
    )
    fastPhase = animFast
    mediumPhase = animMed
    pulsePhase = animPulse
    stormCycle = animStorm
  }

  val seeds = remember {
    List(110) { idx ->
      ParticleSeed(
        xFraction = ((idx * 37 + 11) % 100) / 100f,
        yFraction = ((idx * 53 + 23) % 100) / 100f,
        speedCycles = 1 + (idx % 3),
        depth = 0.45f + ((idx * 19) % 10) * 0.065f,
        phase = idx * 0.43f,
      )
    }
  }

  val lightningFlash = if (condition == WeatherCondition.THUNDERSTORM) {
    when {
      stormCycle in 0.12f..0.15f -> 0.34f
      stormCycle in 0.17f..0.19f -> 0.20f
      stormCycle in 0.68f..0.71f -> 0.28f
      else -> 0f
    }
  } else {
    0f
  }

  Box(modifier = modifier) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawRect(
        brush = Brush.verticalGradient(listOf(topColor, midColor, bottomColor)),
        size = size,
      )

      // Atmospheric sun / moon halo & sunbeams for clear / partly cloudy
      if (condition == WeatherCondition.CLEAR || condition == WeatherCondition.PARTLY_CLOUDY) {
        val centerGlow = Offset(size.width * 0.84f, size.height * 0.13f)
        val glowColor = if (!isDay) Color(0x407DD3FC) else Color(0x58FBBF24)
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(glowColor, Color.Transparent),
            center = centerGlow,
            radius = size.minDimension * 0.78f,
          ),
          center = centerGlow,
          radius = size.minDimension * 0.78f,
        )

        if (isDay && condition == WeatherCondition.CLEAR && !perfMode) {
          // Soft rotating golden sunbeams
          for (i in 0 until 7) {
            val baseAngle = -2.8f + i * 0.25f + sin(pulsePhase * 0.5f + i) * 0.04f
            val rayLen = size.maxDimension * 0.75f
            val end = Offset(
              centerGlow.x + cos(baseAngle) * rayLen,
              centerGlow.y - sin(baseAngle) * rayLen,
            )
            drawLine(
              brush = Brush.linearGradient(
                colors = listOf(Color(0x28FDE68A), Color.Transparent),
                start = centerGlow,
                end = end,
              ),
              start = centerGlow,
              end = end,
              strokeWidth = 38f + (i % 3) * 14f,
              cap = StrokeCap.Round,
            )
          }
          // Subtle floating sunlit motes
          seeds.take(28).forEach { s ->
            val y = ((s.yFraction + mediumPhase) % 1f) * size.height * 0.75f
            val x = s.xFraction * size.width + sin(pulsePhase + s.phase) * 16f
            val alpha = 0.14f + 0.22f * ((sin(pulsePhase + s.phase) + 1f) / 2f)
            drawCircle(
              color = Color(0xFFFDE68A).copy(alpha = alpha),
              radius = 3.2f * s.depth,
              center = Offset(x, y),
            )
          }
        }
      }

      // Twinkling stars at night / dawn on clear & partly cloudy skies
      val showStars = (!isDay || activePrayer == PrayerName.IMSAK || activePrayer == PrayerName.YATSI) &&
        (condition == WeatherCondition.CLEAR || condition == WeatherCondition.PARTLY_CLOUDY)
      if (showStars) {
        seeds.take(72).forEachIndexed { idx, s ->
          val alpha = (0.22f + 0.72f * ((sin(pulsePhase + s.phase) + 1f) / 2f)).coerceIn(0.12f, 0.92f)
          val center = Offset(s.xFraction * size.width, s.yFraction * size.height * 0.62f)
          drawCircle(
            color = Color.White.copy(alpha = alpha),
            radius = 1.6f * s.depth,
            center = center,
          )
          if (idx % 9 == 0) {
            val cross = 5.5f * s.depth
            drawLine(
              color = Color(0xFFBAE6FD).copy(alpha = alpha * 0.7f),
              start = Offset(center.x - cross, center.y),
              end = Offset(center.x + cross, center.y),
              strokeWidth = 1.2f,
            )
            drawLine(
              color = Color(0xFFBAE6FD).copy(alpha = alpha * 0.7f),
              start = Offset(center.x, center.y - cross),
              end = Offset(center.x, center.y + cross),
              strokeWidth = 1.2f,
            )
          }
        }
      }

      // Drifting volumetric clouds
      if (condition == WeatherCondition.PARTLY_CLOUDY ||
        condition == WeatherCondition.CLOUDY ||
        condition == WeatherCondition.RAIN ||
        condition == WeatherCondition.DRIZZLE ||
        condition == WeatherCondition.THUNDERSTORM
      ) {
        val cloudAlpha = when (condition) {
          WeatherCondition.THUNDERSTORM -> 0.14f
          WeatherCondition.CLOUDY, WeatherCondition.RAIN -> 0.11f
          else -> 0.08f
        }
        val cloudTint = if (condition == WeatherCondition.THUNDERSTORM) Color(0xFF94A3B8) else Color.White
        val drift1 = ((mediumPhase) % 1f) * (size.width + 360f) - 220f
        val drift2 = (((mediumPhase + 0.45f) % 1f)) * (size.width + 420f) - 260f
        val drift3 = (((mediumPhase + 0.78f) % 1f)) * (size.width + 380f) - 200f

        drawOval(
          color = cloudTint.copy(alpha = cloudAlpha),
          topLeft = Offset(drift1, size.height * 0.06f),
          size = Size(size.width * 0.68f, 130f),
        )
        drawOval(
          color = cloudTint.copy(alpha = cloudAlpha * 0.85f),
          topLeft = Offset(size.width - drift2, size.height * 0.16f),
          size = Size(size.width * 0.74f, 145f),
        )
        drawOval(
          color = cloudTint.copy(alpha = cloudAlpha * 0.7f),
          topLeft = Offset(drift3, size.height * 0.28f),
          size = Size(size.width * 0.60f, 115f),
        )
      }

      // Layered drifting fog / mist ribbons
      if (condition == WeatherCondition.FOG) {
        for (band in 0 until 5) {
          val offset = ((mediumPhase + band * 0.21f) % 1f) * (size.width * 0.6f) - size.width * 0.25f
          val y = size.height * (0.14f + band * 0.16f)
          drawRoundRect(
            brush = Brush.horizontalGradient(
              colors = listOf(Color.Transparent, Color(0x36E2E8F0), Color(0x22CBD5E1), Color.Transparent),
            ),
            topLeft = Offset(offset, y),
            size = Size(size.width * 1.15f, 88f + band * 12f),
            cornerRadius = CornerRadius(44f, 44f),
          )
        }
      }

      // Lightning flash + sky bolt during thunderstorm
      if (condition == WeatherCondition.THUNDERSTORM && lightningFlash > 0f) {
        drawRect(color = Color(0xFFE0F2FE).copy(alpha = lightningFlash), size = size)
        val boltX = if (stormCycle < 0.5f) size.width * 0.28f else size.width * 0.74f
        drawLightningBolt(
          topCenter = Offset(boltX, size.height * 0.08f),
          height = size.height * 0.22f,
          color = Color(0xFFFEF08A).copy(alpha = (lightningFlash * 2.6f).coerceAtMost(0.95f)),
          strokeWidth = 5.5f,
        )
      }

      // Multi-depth brisk falling rain streaks
      if (!perfMode && (condition == WeatherCondition.RAIN ||
        condition == WeatherCondition.DRIZZLE ||
        condition == WeatherCondition.THUNDERSTORM)
      ) {
        val dropCount = when (condition) {
          WeatherCondition.DRIZZLE -> 56
          WeatherCondition.RAIN -> 105
          WeatherCondition.THUNDERSTORM -> 110
          else -> 0
        }
        val baseAlpha = when (condition) {
          WeatherCondition.DRIZZLE -> 0.30f
          WeatherCondition.THUNDERSTORM -> 0.52f
          else -> 0.44f
        }
        val windSlope = if (condition == WeatherCondition.THUNDERSTORM) 22f else 12f

        for (i in 0 until dropCount) {
          val s = seeds[i]
          val x = ((s.xFraction + fastPhase * 0.12f) % 1f) * size.width
          val y = ((s.yFraction + fastPhase * s.speedCycles) % 1f) * size.height
          val streakLen = (24f + s.depth * 28f)
          drawLine(
            color = Color(0xFF93C5FD).copy(alpha = (baseAlpha * s.depth).coerceIn(0.18f, 0.72f)),
            start = Offset(x, y),
            end = Offset(x - windSlope * s.depth, y + streakLen),
            strokeWidth = 1.6f + s.depth * 1.6f,
            cap = StrokeCap.Round,
          )
        }

        // Cool misty rain sheen near bottom horizon
        drawRect(
          brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color(0x2838BDF8)),
            startY = size.height * 0.80f,
            endY = size.height,
          ),
          size = size,
        )
      }

      // Multi-depth drifting snowflakes + 6-branch snow crystals
      if (!perfMode && condition == WeatherCondition.SNOW) {
        drawRect(
          brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color(0x2EE0F2FE)),
            startY = size.height * 0.78f,
            endY = size.height,
          ),
          size = size,
        )
        seeds.take(92).forEachIndexed { idx, s ->
          val sway = sin(pulsePhase + s.phase) * (16f + 16f * s.depth)
          val x = s.xFraction * size.width + sway
          val y = ((s.yFraction + mediumPhase * s.speedCycles) % 1f) * size.height
          val radius = 2.4f + s.depth * 3.8f
          if (idx % 4 == 0) {
            drawSnowCrystal(
              center = Offset(x, y),
              radius = radius * 1.45f,
              alpha = (0.45f + s.depth * 0.35f).coerceAtMost(0.85f),
            )
          } else {
            drawCircle(
              color = Color.White.copy(alpha = (0.35f + s.depth * 0.38f).coerceAtMost(0.82f)),
              radius = radius,
              center = Offset(x, y),
            )
          }
        }
      }
    }
  }
}

/**
 * Light ambient foreground layer rendered above the Scaffold so gentle precipitation
 * and sunlit motes remain subtly visible across screen edges without obscuring text.
 */
@Composable
fun WeatherForegroundOverlay(
  condition: WeatherCondition,
  isDay: Boolean,
  modifier: Modifier = Modifier,
) {
  if (LocalPerformanceMode.current) return
  if (condition != WeatherCondition.RAIN &&
    condition != WeatherCondition.DRIZZLE &&
    condition != WeatherCondition.THUNDERSTORM &&
    condition != WeatherCondition.SNOW &&
    !(condition == WeatherCondition.CLEAR && isDay)
  ) {
    return
  }

  val infinite = rememberInfiniteTransition(label = "fgWeather")
  val fastPhase by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart),
    label = "fgFast",
  )
  val snowPhase by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(8500, easing = LinearEasing), RepeatMode.Restart),
    label = "fgSnow",
  )
  val swayAngle by infinite.animateFloat(
    initialValue = 0f,
    targetValue = (2f * PI).toFloat(),
    animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
    label = "fgSway",
  )

  val fgSeeds = remember {
    List(28) { idx ->
      ParticleSeed(
        xFraction = ((idx * 41 + 9) % 100) / 100f,
        yFraction = ((idx * 61 + 17) % 100) / 100f,
        speedCycles = 1 + (idx % 2),
        depth = 0.65f + (idx % 4) * 0.14f,
        phase = idx * 0.67f,
      )
    }
  }

  Canvas(modifier = modifier.fillMaxSize()) {
    when (condition) {
      WeatherCondition.RAIN, WeatherCondition.DRIZZLE, WeatherCondition.THUNDERSTORM -> {
        val count = if (condition == WeatherCondition.DRIZZLE) 14 else fgSeeds.size
        val alpha = if (condition == WeatherCondition.DRIZZLE) 0.16f else 0.24f
        val slope = if (condition == WeatherCondition.THUNDERSTORM) 18f else 10f
        for (i in 0 until count) {
          val s = fgSeeds[i]
          val x = ((s.xFraction + fastPhase * 0.1f) % 1f) * size.width
          val y = ((s.yFraction + fastPhase * s.speedCycles) % 1f) * size.height
          drawLine(
            color = Color(0xFFBAE6FD).copy(alpha = alpha),
            start = Offset(x, y),
            end = Offset(x - slope, y + 28f * s.depth),
            strokeWidth = 2.0f,
            cap = StrokeCap.Round,
          )
        }
      }
      WeatherCondition.SNOW -> {
        fgSeeds.forEachIndexed { idx, s ->
          val sway = sin(swayAngle + s.phase) * 20f
          val x = s.xFraction * size.width + sway
          val y = ((s.yFraction + snowPhase * s.speedCycles) % 1f) * size.height
          if (idx % 3 == 0) {
            drawSnowCrystal(
              center = Offset(x, y),
              radius = 5.5f * s.depth,
              alpha = 0.36f,
            )
          } else {
            drawCircle(
              color = Color.White.copy(alpha = 0.30f),
              radius = 3.2f * s.depth,
              center = Offset(x, y),
            )
          }
        }
      }
      WeatherCondition.CLEAR -> if (isDay) {
        fgSeeds.take(12).forEach { s ->
          val x = s.xFraction * size.width + sin(swayAngle + s.phase) * 14f
          val y = ((s.yFraction + snowPhase) % 1f) * size.height * 0.45f
          drawCircle(
            color = Color(0xFFFDE68A).copy(alpha = 0.16f),
            radius = 4f * s.depth,
            center = Offset(x, y),
          )
        }
      }
      else -> Unit
    }
  }
}

@Composable
fun AnimatedWeatherIcon(
  condition: WeatherCondition,
  isDay: Boolean,
  modifier: Modifier = Modifier,
) {
  val perfMode = LocalPerformanceMode.current
  val rotation: Float
  val bob: Float
  val rainShift: Float
  val boltPulse: Float

  if (perfMode) {
    rotation = 0f
    bob = 0f
    rainShift = 0.25f
    boltPulse = 0.9f
  } else {
    val infinite = rememberInfiniteTransition(label = "weatherGlyph")
    val animRot by infinite.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec = infiniteRepeatable(tween(22000, easing = LinearEasing)),
      label = "sunSpin",
    )
    val animBob by infinite.animateFloat(
      initialValue = -4f,
      targetValue = 4f,
      animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Reverse),
      label = "cloudBob",
    )
    val animRain by infinite.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
      label = "rainShift",
    )
    val animBolt by infinite.animateFloat(
      initialValue = 0.45f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(650, easing = LinearEasing), RepeatMode.Reverse),
      label = "boltPulse",
    )
    rotation = animRot
    bob = animBob
    rainShift = animRain
    boltPulse = animBolt
  }

  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f

    when {
      condition == WeatherCondition.CLEAR && isDay -> {
        drawCircle(
          brush = Brush.radialGradient(listOf(Color(0x55FDE68A), Color.Transparent)),
          radius = w * 0.46f,
          center = Offset(cx, cy),
        )
        rotate(degrees = rotation, pivot = Offset(cx, cy)) {
          val rayR = w * 0.43f
          for (i in 0 until 8) {
            val angle = i * (PI / 4.0)
            val x1 = cx + cos(angle).toFloat() * (w * 0.27f)
            val y1 = cy + sin(angle).toFloat() * (w * 0.27f)
            val x2 = cx + cos(angle).toFloat() * rayR
            val y2 = cy + sin(angle).toFloat() * rayR
            drawLine(
              color = Color(0xFFFBBF24),
              start = Offset(x1, y1),
              end = Offset(x2, y2),
              strokeWidth = w * 0.065f,
              cap = StrokeCap.Round,
            )
          }
        }
        drawCircle(
          brush = Brush.radialGradient(listOf(Color(0xFFFDE68A), Color(0xFFF59E0B))),
          radius = w * 0.22f,
          center = Offset(cx, cy),
        )
      }
      condition == WeatherCondition.CLEAR && !isDay -> {
        drawCircle(
          brush = Brush.radialGradient(listOf(Color(0x407DD3FC), Color.Transparent)),
          radius = w * 0.44f,
          center = Offset(cx, cy),
        )
        drawCircle(
          color = Color(0xFFFDE68A),
          radius = w * 0.26f,
          center = Offset(cx - w * 0.03f, cy),
        )
        drawCircle(
          color = Color(0xFF102341),
          radius = w * 0.22f,
          center = Offset(cx + w * 0.09f, cy - h * 0.06f),
        )
      }
      condition == WeatherCondition.PARTLY_CLOUDY -> {
        val sunCenter = Offset(cx - w * 0.14f, cy - h * 0.14f)
        if (isDay) {
          rotate(degrees = rotation, pivot = sunCenter) {
            for (i in 0 until 6) {
              val angle = i * (PI / 3.0)
              drawLine(
                color = Color(0xFFFBBF24),
                start = Offset(
                  sunCenter.x + cos(angle).toFloat() * w * 0.17f,
                  sunCenter.y + sin(angle).toFloat() * w * 0.17f,
                ),
                end = Offset(
                  sunCenter.x + cos(angle).toFloat() * w * 0.25f,
                  sunCenter.y + sin(angle).toFloat() * w * 0.25f,
                ),
                strokeWidth = w * 0.045f,
                cap = StrokeCap.Round,
              )
            }
          }
          drawCircle(
            color = Color(0xFFFBBF24),
            radius = w * 0.15f,
            center = sunCenter,
          )
        } else {
          drawCircle(
            color = Color(0xFFFDE68A),
            radius = w * 0.15f,
            center = sunCenter,
          )
        }
        drawCloudShape(Offset(cx + w * 0.04f, cy + h * 0.08f + bob), w * 0.62f, Color(0xFFE2E8F0))
      }
      condition == WeatherCondition.THUNDERSTORM -> {
        drawCloudShape(Offset(cx, cy - h * 0.07f + bob), w * 0.68f, Color(0xFF94A3B8))
        drawLightningBolt(
          topCenter = Offset(cx, cy + h * 0.08f),
          height = h * 0.34f,
          color = Color(0xFFFACC15).copy(alpha = boltPulse),
          strokeWidth = w * 0.065f,
        )
        for (i in listOf(-1, 1)) {
          val offset = (rainShift + (i + 1) * 0.33f) % 1f
          val rx = cx + i * w * 0.20f
          val ry = cy + h * 0.16f + offset * h * 0.18f
          drawLine(
            color = Color(0xFF7DD3FC),
            start = Offset(rx, ry),
            end = Offset(rx - w * 0.04f, ry + h * 0.10f),
            strokeWidth = w * 0.05f,
            cap = StrokeCap.Round,
          )
        }
      }
      condition == WeatherCondition.RAIN || condition == WeatherCondition.DRIZZLE -> {
        drawCloudShape(Offset(cx, cy - h * 0.05f + bob), w * 0.66f, Color(0xFFCBD5E1))
        for (i in -1..1) {
          val offset = (rainShift + (i + 1) * 0.33f) % 1f
          val rx = cx + i * w * 0.16f
          val ry = cy + h * 0.17f + offset * h * 0.20f
          drawLine(
            color = Color(0xFF38BDF8),
            start = Offset(rx, ry),
            end = Offset(rx - w * 0.045f, ry + h * 0.12f),
            strokeWidth = w * 0.055f,
            cap = StrokeCap.Round,
          )
        }
      }
      condition == WeatherCondition.SNOW -> {
        drawCloudShape(Offset(cx, cy - h * 0.06f + bob), w * 0.66f, Color(0xFFE2E8F0))
        for (i in -1..1) {
          val offset = (rainShift + (i + 1) * 0.3f) % 1f
          val rx = cx + i * w * 0.17f + sin(offset * PI * 2).toFloat() * 4f
          val ry = cy + h * 0.18f + offset * h * 0.22f
          drawSnowCrystal(
            center = Offset(rx, ry),
            radius = w * 0.065f,
            alpha = 0.95f,
          )
        }
      }
      else -> {
        drawCloudShape(Offset(cx, cy - h * 0.02f + bob), w * 0.68f, Color(0xFFCBD5E1))
        if (condition == WeatherCondition.FOG) {
          for (row in 0..1) {
            val shift = sin((rainShift + row * 0.4f) * PI * 2).toFloat() * w * 0.04f
            drawLine(
              color = Color(0xFFCBD5E1).copy(alpha = 0.85f),
              start = Offset(cx - w * 0.28f + shift, cy + h * (0.21f + row * 0.11f)),
              end = Offset(cx + w * 0.28f + shift, cy + h * (0.21f + row * 0.11f)),
              strokeWidth = w * 0.05f,
              cap = StrokeCap.Round,
            )
          }
        }
      }
    }
  }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCloudShape(
  center: Offset,
  width: Float,
  color: Color,
) {
  drawCircle(color = color, radius = width * 0.24f, center = Offset(center.x - width * 0.18f, center.y + width * 0.04f))
  drawCircle(color = color, radius = width * 0.30f, center = Offset(center.x, center.y - width * 0.06f))
  drawCircle(color = color, radius = width * 0.22f, center = Offset(center.x + width * 0.21f, center.y + width * 0.06f))
  drawRoundRect(
    color = color,
    topLeft = Offset(center.x - width * 0.38f, center.y),
    size = Size(width * 0.76f, width * 0.27f),
    cornerRadius = CornerRadius(width * 0.14f, width * 0.14f),
  )
}

@Composable
fun PrayerProgressRing(
  progress: Float,
  modifier: Modifier = Modifier,
) {
  val perfMode = LocalPerformanceMode.current
  val glowAlpha: Float = if (perfMode) {
    0.68f
  } else {
    val infinite = rememberInfiniteTransition(label = "ringGlow")
    val animGlow by infinite.animateFloat(
      initialValue = 0.35f,
      targetValue = 0.85f,
      animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
      label = "glow",
    )
    animGlow
  }

  Canvas(modifier = modifier) {
    val stroke = size.minDimension * 0.085f
    val arcSize = Size(size.width - stroke, size.height - stroke)
    val topLeft = Offset(stroke / 2f, stroke / 2f)

    drawArc(
      color = Color.White.copy(alpha = 0.14f),
      startAngle = 135f,
      sweepAngle = 270f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = stroke, cap = StrokeCap.Round),
    )

    drawArc(
      brush = Brush.sweepGradient(
        listOf(Color(0xFF38BDF8), Color(0xFFF6B94E), Color(0xFFFDE68A), Color(0xFF38BDF8))
      ),
      startAngle = 135f,
      sweepAngle = 270f * progress.coerceIn(0.03f, 1f),
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = stroke, cap = StrokeCap.Round),
    )

    val tipDeg = 135f + 270f * progress.coerceIn(0.03f, 1f)
    val tipRad = Math.toRadians(tipDeg.toDouble())
    val radius = arcSize.width / 2f
    val center = Offset(size.width / 2f, size.height / 2f)
    val dotCenter = Offset(
      center.x + (cos(tipRad) * radius).toFloat(),
      center.y + (sin(tipRad) * radius).toFloat(),
    )
    drawCircle(
      color = Color(0xFFFDE68A).copy(alpha = glowAlpha),
      radius = stroke * 0.72f,
      center = dotCenter,
    )
  }
}
