package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.PrayerCalculator
import com.example.model.DashboardData
import com.example.model.PrayerName
import com.example.model.PrayerTimeEntry
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CelestialCard
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SlateMist
import com.example.ui.theme.StarlightWhite
import kotlin.math.roundToInt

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
              contentDescription = "Namaz vakitleri",
              tint = AmberGold,
              modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Günlük Namaz Vakitleri",
              style = MaterialTheme.typography.titleMedium,
              color = StarlightWhite,
            )
          }
          val subtitle = buildString {
            if (data.hijriDate.isNotBlank()) append(data.hijriDate)
            if (completedCount > 0 || tracker.streakDays > 0) {
              if (isNotEmpty()) append(" • ")
              append("$completedCount/5 Kılındı")
              if (tracker.streakDays > 0) append(" (${tracker.streakDays} gün seri)")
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
                contentDescription = "İmsakiye ve dini günler",
                tint = AmberGold,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "Takvim",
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
                contentDescription = "Hesaplama yöntemi",
                tint = SkyCyan,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = data.method.displayNameTr.substringBefore(" "),
                style = MaterialTheme.typography.labelMedium,
                color = SkyCyan,
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      data.prayers.forEach { entry ->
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
                text = entry.labelTr,
                style = MaterialTheme.typography.titleMedium,
                color = if (isNext) AmberGold else StarlightWhite,
                fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
              )
              if (isNext && countdown != null) {
                Text(
                  text = "Sıradaki • ${PrayerCalculator.formatCountdownShort(countdown.remainingMillis)} kaldı",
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
                  contentDescription = if (checked) "${entry.labelTr} kılındı işaretini kaldır" else "${entry.labelTr} kılındı olarak işaretle",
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
                contentDescription = "${entry.labelTr} vaktini sesli oku",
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
  deviceAzimuthDeg: Float?,
  cityName: String,
  modifier: Modifier = Modifier,
) {
  val targetAngle = if (deviceAzimuthDeg != null) {
    (qiblaBearingDeg.toFloat() - deviceAzimuthDeg + 360f) % 360f
  } else {
    qiblaBearingDeg.toFloat()
  }
  val perfMode = LocalPerformanceMode.current
  val animatedAngle: Float = if (perfMode) {
    targetAngle
  } else {
    val animAngle by animateFloatAsState(
      targetValue = targetAngle,
      animationSpec = spring(stiffness = 180f, dampingRatio = 0.75f),
      label = "qiblaAngle",
    )
    animAngle
  }

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    color = CelestialCard.copy(alpha = 0.78f),
  ) {
    Row(
      modifier = Modifier.padding(18.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Explore,
            contentDescription = "Kıble pusulası",
            tint = SkyCyan,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Kıble Yönü",
            style = MaterialTheme.typography.titleMedium,
            color = StarlightWhite,
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "$cityName için ${qiblaBearingDeg.roundToInt()}° (Saat yönü)",
          style = MaterialTheme.typography.bodyMedium,
          color = SlateMist,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = if (deviceAzimuthDeg != null) {
            "Canlı pusula sensörü aktif"
          } else {
            "Kuzeye göre sabit kıble açısı"
          },
          style = MaterialTheme.typography.labelMedium,
          color = if (deviceAzimuthDeg != null) EmeraldMint else SkyCyan,
        )
      }

      Spacer(modifier = Modifier.width(12.dp))

      Box(
        modifier = Modifier.size(92.dp),
        contentAlignment = Alignment.Center,
      ) {
        Canvas(modifier = Modifier.size(92.dp)) {
          val r = size.minDimension / 2f
          drawCircle(
            color = Color.White.copy(alpha = 0.12f),
            radius = r - 4f,
            style = Stroke(width = 3f),
          )
          rotate(degrees = animatedAngle, pivot = Offset(r, r)) {
            val path = Path().apply {
              moveTo(r, r * 0.22f)
              lineTo(r - r * 0.18f, r * 0.65f)
              lineTo(r, r * 0.56f)
              lineTo(r + r * 0.18f, r * 0.65f)
              close()
            }
            drawPath(path = path, color = AmberGold)
          }
          drawCircle(color = SkyCyan, radius = 6f, center = Offset(r, r))
        }
      }
    }
  }
}
