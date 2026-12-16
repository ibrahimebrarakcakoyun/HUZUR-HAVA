package com.example.ui.components

import android.hardware.SensorManager
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.PrayerCalculator
import com.example.model.CompassState
import com.example.model.DashboardData
import com.example.model.PrayerName
import com.example.model.PrayerTimeEntry
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CelestialCard
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.MidnightSapphire
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SlateMist
import com.example.ui.theme.StarlightWhite
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun PrayerTimelineCard(
  data: DashboardData,
  nowMillis: Long,
  onOpenMethodPicker: () -> Unit,
  onOpenImsakiye: () -> Unit,
  onTogglePrayerCompleted: (PrayerName) -> Unit,
  onSpeakPrayer: (PrayerTimeEntry) -> Unit,
  modifier: Modifier = Modifier,
) {
  val lang = data.language
  val countdown = data.computeCountdown(nowMillis)
  val tracker = data.prayerTracker
  val completedCount = tracker.completedPrayers.size

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    color = CelestialCard.copy(alpha = 0.78f),
    tonalElevation = 4.dp,
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.Mosque,
              contentDescription = lang.pick("Namaz vakitleri", "Prayer times"),
              tint = AmberGold,
              modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = lang.pick("Günlük Namaz Vakitleri", "Daily Prayer Times"),
              style = MaterialTheme.typography.titleMedium,
              color = StarlightWhite,
            )
          }
          val subtitle = buildString {
            if (data.hijriDate.isNotBlank()) append(data.hijriDate)
            if (completedCount > 0 || tracker.streakDays > 0) {
              if (isNotEmpty()) append(" • ")
              append(lang.pick("$completedCount/5 Kılındı", "$completedCount/5 Completed"))
              if (tracker.streakDays > 0) {
                append(lang.pick(" (${tracker.streakDays} gün seri)", " (${tracker.streakDays}d streak)"))
              }
            }
          }
          if (subtitle.isNotBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = subtitle,
              style = MaterialTheme.typography.labelMedium,
              color = if (completedCount >= 5) EmeraldMint else SlateMist,
            )
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = AmberGold.copy(alpha = 0.14f),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(12.dp))
              .clickable(onClick = onOpenImsakiye)
              .testTag("open_imsakiye_button"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = lang.pick("İmsakiye ve dini günler", "Timetable & Islamic days"),
                tint = AmberGold,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = lang.pick("Takvim", "Calendar"),
                style = MaterialTheme.typography.labelMedium,
                color = AmberGold,
              )
            }
          }
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.White.copy(alpha = 0.08f),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(12.dp))
              .clickable(onClick = onOpenMethodPicker)
              .testTag("calculation_method_button"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = lang.pick("Hesaplama yöntemi", "Calculation method"),
                tint = SkyCyan,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = data.method.displayName(lang).substringBefore(" "),
                style = MaterialTheme.typography.labelMedium,
                color = SkyCyan,
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      data.prayers.forEach { entry ->
        val prayerLabel = entry.name.label(lang)
        val isNext = countdown?.nextPrayer?.name == entry.name
        val isPassed = entry.epochMillis <= nowMillis
        val rowBg = if (isNext) AmberGold.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f)
        val borderColor = if (isNext) AmberGold.copy(alpha = 0.65f) else Color.Transparent

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(rowBg)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable { onSpeakPrayer(entry) }
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("prayer_row_${entry.name.name.lowercase()}"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(
                  when {
                    isNext -> AmberGold
                    isPassed -> EmeraldMint.copy(alpha = 0.5f)
                    else -> SlateMist.copy(alpha = 0.4f)
                  }
                )
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = prayerLabel,
                style = MaterialTheme.typography.titleMedium,
                color = if (isNext) AmberGold else StarlightWhite,
                fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
              )
              if (isNext && countdown != null) {
                val remText = PrayerCalculator.formatCountdownShort(countdown.remainingMillis, lang)
                Text(
                  text = lang.pick("Sıradaki • $remText kaldı", "Next • $remText left"),
                  style = MaterialTheme.typography.labelMedium,
                  color = AmberGold,
                )
              }
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = entry.timeFormatted,
              style = MaterialTheme.typography.titleLarge,
              color = if (isNext) AmberGold else StarlightWhite,
            )
            if (entry.name != PrayerName.GUNES) {
              val checked = tracker.completedPrayers.contains(entry.name.name)
              IconButton(
                onClick = { onTogglePrayerCompleted(entry.name) },
                modifier = Modifier.size(38.dp).testTag("check_prayer_${entry.name.name.lowercase()}"),
              ) {
                Icon(
                  imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                  contentDescription = if (checked) {
                    lang.pick("$prayerLabel kılındı işaretini kaldır", "Unmark $prayerLabel as completed")
                  } else {
                    lang.pick("$prayerLabel kılındı olarak işaretle", "Mark $prayerLabel as completed")
                  },
                  tint = if (checked) EmeraldMint else SlateMist.copy(alpha = 0.65f),
                  modifier = Modifier.size(20.dp),
                )
              }
            } else {
              Spacer(modifier = Modifier.width(6.dp))
            }
            IconButton(
              onClick = { onSpeakPrayer(entry) },
              modifier = Modifier.size(36.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.VolumeUp,
                contentDescription = lang.pick("$prayerLabel vaktini sesli oku", "Speak $prayerLabel time"),
                tint = SlateMist,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun QiblaCompassCard(
  qiblaBearingDeg: Double,
  compassState: CompassState,
  cityName: String,
  onRecalibrate: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val lang = LocalAppLanguage.current
  var showCalibrationDialog by remember { mutableStateOf(false) }

  val deviceAzimuthDeg = compassState.azimuthDeg
  val rawTargetAngle = if (deviceAzimuthDeg != null) {
    (qiblaBearingDeg.toFloat() - deviceAzimuthDeg + 360f) % 360f
  } else {
    qiblaBearingDeg.toFloat()
  }

  // Unwrap angle continuously so crossing 359° -> 1° never spins 358° backwards
  var unwrappedAngle by remember { mutableFloatStateOf(rawTargetAngle) }
  val delta = ((rawTargetAngle - unwrappedAngle + 540f) % 360f) - 180f
  unwrappedAngle += delta

  val perfMode = LocalPerformanceMode.current
  val animatedAngle: Float = if (perfMode) {
    unwrappedAngle
  } else {
    val animAngle by animateFloatAsState(
      targetValue = unwrappedAngle,
      animationSpec = spring(stiffness = 180f, dampingRatio = 0.78f),
      label = "qiblaAngle",
    )
    animAngle
  }

  val shortestToQibla = abs(((rawTargetAngle + 180f) % 360f) - 180f)
  val isAligned = deviceAzimuthDeg != null && shortestToQibla <= 5f

  val accuracyLabel = when {
    !compassState.hasSensor -> lang.pick("Pusula sensörü bulunamadı", "Compass sensor unavailable")
    deviceAzimuthDeg == null -> lang.pick("Sensör verisi bekleniyor...", "Waiting for sensor data...")
    compassState.accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE -> lang.pick("Kalibrasyon Gerekli (Düşük)", "Calibration Needed (Low)")
    compassState.accuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW -> lang.pick("Düşük Doğruluk • Kalibre Edin", "Low Accuracy • Calibrate")
    compassState.accuracy == SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> lang.pick("Orta Doğruluk", "Medium Accuracy")
    else -> lang.pick("Yüksek Doğruluk • Gerçek Kuzey", "High Accuracy • True North")
  }
  val accuracyColor = when {
    !compassState.hasSensor || compassState.needsCalibration -> CoralAlert
    isAligned -> EmeraldMint
    deviceAzimuthDeg != null -> EmeraldMint
    else -> SkyCyan
  }

  Surface(
    modifier = modifier.fillMaxWidth().testTag("qibla_compass_card"),
    shape = RoundedCornerShape(24.dp),
    color = CelestialCard.copy(alpha = 0.78f),
    border = BorderStroke(
      1.dp,
      when {
        isAligned -> EmeraldMint.copy(alpha = 0.60f)
        compassState.needsCalibration -> CoralAlert.copy(alpha = 0.45f)
        else -> Color.White.copy(alpha = 0.10f)
      },
    ),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = if (compassState.needsCalibration) Icons.Rounded.WarningAmber else Icons.Rounded.Explore,
              contentDescription = lang.pick("Kıble pusulası", "Qibla compass"),
              tint = if (compassState.needsCalibration) CoralAlert else SkyCyan,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = lang.pick("Kıble Yönü", "Qibla Direction"),
              style = MaterialTheme.typography.titleMedium,
              color = StarlightWhite,
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = lang.pick(
              "$cityName için ${qiblaBearingDeg.roundToInt()}° (Saat yönü)",
              "${qiblaBearingDeg.roundToInt()}° (Clockwise) for $cityName",
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = SlateMist,
          )
          if (compassState.magneticDeclinationDeg != 0f) {
            Text(
              text = String.format(
                lang.locale,
                lang.pick("Manyetik sapma düzeltmesi: %+.1f°", "Magnetic declination offset: %+.1f°"),
                compassState.magneticDeclinationDeg,
              ),
              style = MaterialTheme.typography.labelSmall,
              color = SlateMist,
            )
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = if (isAligned) lang.pick("Kıbleye Hizalandı ✓", "Aligned to Qibla ✓") else accuracyLabel,
            style = MaterialTheme.typography.labelMedium,
            color = accuracyColor,
            fontWeight = if (isAligned || compassState.needsCalibration) FontWeight.Bold else FontWeight.Normal,
          )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Box(
          modifier = Modifier.size(96.dp),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.size(96.dp)) {
            val r = size.minDimension / 2f
            drawCircle(
              color = if (isAligned) EmeraldMint.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f),
              radius = r - 4f,
              style = Stroke(width = if (isAligned) 4f else 3f),
            )
            // Top alignment tick
            drawLine(
              color = if (isAligned) EmeraldMint else SkyCyan.copy(alpha = 0.5f),
              start = Offset(r, 2f),
              end = Offset(r, 11f),
              strokeWidth = 3f,
              cap = StrokeCap.Round,
            )
            rotate(degrees = animatedAngle, pivot = Offset(r, r)) {
              val path = Path().apply {
                moveTo(r, r * 0.20f)
                lineTo(r - r * 0.18f, r * 0.65f)
                lineTo(r, r * 0.56f)
                lineTo(r + r * 0.18f, r * 0.65f)
                close()
              }
              drawPath(path = path, color = if (isAligned) EmeraldMint else AmberGold)
            }
            drawCircle(color = SkyCyan, radius = 6f, center = Offset(r, r))
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalButton(
          onClick = { showCalibrationDialog = true },
          colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = if (compassState.needsCalibration) {
              CoralAlert.copy(alpha = 0.22f)
            } else {
              Color.White.copy(alpha = 0.08f)
            },
            contentColor = if (compassState.needsCalibration) CoralAlert else SkyCyan,
          ),
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("compass_calibrate_button"),
        ) {
          Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (compassState.needsCalibration) {
              lang.pick("Kalibre Et (Önerilen)", "Calibrate (Recommended)")
            } else {
              lang.pick("Pusula Kalibresi", "Compass Calibration")
            },
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }
  }

  if (showCalibrationDialog) {
    CompassCalibrationDialog(
      compassState = compassState,
      onRecalibrate = onRecalibrate,
      onDismiss = { showCalibrationDialog = false },
    )
  }
}

@Composable
private fun CompassCalibrationDialog(
  compassState: CompassState,
  onRecalibrate: () -> Unit,
  onDismiss: () -> Unit,
) {
  val lang = LocalAppLanguage.current
  val perfMode = LocalPerformanceMode.current
  val phase: Float = if (perfMode) {
    0.75f
  } else {
    val infinite = rememberInfiniteTransition(label = "figure8Cal")
    val animPhase by infinite.animateFloat(
      initialValue = 0f,
      targetValue = (2f * PI).toFloat(),
      animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
      label = "phase",
    )
    animPhase
  }

  val accuracyBars = when (compassState.accuracy) {
    SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> 3
    SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> 2
    SensorManager.SENSOR_STATUS_ACCURACY_LOW -> 1
    else -> if (compassState.azimuthDeg != null) 2 else 0
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = CelestialCard,
    titleContentColor = StarlightWhite,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Explore, contentDescription = null, tint = SkyCyan)
        Spacer(modifier = Modifier.width(8.dp))
        Text(lang.pick("Pusula Kalibrasyonu", "Compass Calibration"))
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = lang.pick(
            "Telefonunuzu metal kılıf, mıknatıs ve araç içi manyetik tutucudan uzaklaştırıp havada 8 (∞) çizerek 2-3 kez çevirin.",
            "Keep your phone away from metal cases, magnets, and magnetic mounts, then wave it in a figure-8 (∞) motion 2-3 times.",
          ),
          style = MaterialTheme.typography.bodyMedium,
          color = SlateMist,
        )

        // Figure-8 visual guidance canvas
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black.copy(alpha = 0.24f)),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.fillMaxWidth().height(100.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val rx = size.width * 0.30f
            val ry = size.height * 0.34f

            val path = Path()
            val steps = 80
            for (i in 0..steps) {
              val t = (i.toFloat() / steps) * (2f * PI.toFloat())
              val x = cx + rx * sin(t)
              val y = cy + ry * sin(2f * t) * 0.65f
              if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
              path = path,
              color = SkyCyan.copy(alpha = 0.38f),
              style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
            )

            val dotX = cx + rx * sin(phase)
            val dotY = cy + ry * sin(2f * phase) * 0.65f
            drawCircle(
              color = AmberGold.copy(alpha = 0.35f),
              radius = 12.dp.toPx(),
              center = Offset(dotX, dotY),
            )
            drawCircle(
              color = AmberGold,
              radius = 6.dp.toPx(),
              center = Offset(dotX, dotY),
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = lang.pick("Sensör Doğruluğu", "Sensor Accuracy"),
            style = MaterialTheme.typography.labelLarge,
            color = StarlightWhite,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            (1..3).forEach { bar ->
              val active = bar <= accuracyBars
              Box(
                modifier = Modifier
                  .width(22.dp)
                  .height(8.dp)
                  .clip(RoundedCornerShape(4.dp))
                  .background(
                    when {
                      !active -> Color.White.copy(alpha = 0.14f)
                      accuracyBars == 3 -> EmeraldMint
                      accuracyBars == 2 -> AmberGold
                      else -> CoralAlert
                    }
                  ),
              )
            }
          }
        }

        FilledTonalButton(
          onClick = onRecalibrate,
          colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = AmberGold,
            contentColor = MidnightSapphire,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("compass_recalibrate_action"),
        ) {
          Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(lang.pick("Sensörü Sıfırla & Yeniden Oku", "Reset & Re-read Sensor"), fontWeight = FontWeight.Bold)
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text(lang.pick("Tamam", "Done"), color = AmberGold)
      }
    },
  )
}
