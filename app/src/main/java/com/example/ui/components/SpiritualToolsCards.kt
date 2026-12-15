package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.DailyInsights
import com.example.domain.DailyQuote
import com.example.domain.KerahatStatus
import com.example.domain.SpecialDayInfo
import com.example.model.CalculationMethod
import com.example.model.PrayerTrackerState
import com.example.model.ZikirState
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CelestialCard
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.MidnightSapphire
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SlateMist
import com.example.ui.theme.StarlightWhite

@Composable
fun SpecialDayBanner(
  specialDay: SpecialDayInfo?,
  kerahat: KerahatStatus?,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    if (specialDay != null) {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = AmberGold.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth().testTag("special_day_banner"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = specialDay.badgeTitle,
            tint = AmberGold,
            modifier = Modifier.size(22.dp),
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column {
            Text(
              text = specialDay.badgeTitle,
              style = MaterialTheme.typography.titleMedium,
              color = AmberGold,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = specialDay.ramadanHighlight ?: specialDay.subtitle,
              style = MaterialTheme.typography.bodyMedium,
              color = StarlightWhite,
            )
          }
        }
      }
    }

    if (kerahat != null) {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = CoralAlert.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.50f)),
        modifier = Modifier.fillMaxWidth().testTag("kerahat_warning_banner"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.WarningAmber,
            contentDescription = "Kerahat vakti uyarısı",
            tint = CoralAlert,
            modifier = Modifier.size(22.dp),
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column {
            Text(
              text = kerahat.title,
              style = MaterialTheme.typography.titleSmall,
              color = CoralAlert,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = kerahat.detail,
              style = MaterialTheme.typography.bodyMedium,
              color = StarlightWhite,
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ZikirmatikCard(
  zikirState: ZikirState,
  onIncrement: () -> Unit,
  onReset: () -> Unit,
  onSelectPhrase: (String, Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current
  val progress = (zikirState.count.toFloat() / zikirState.target.coerceAtLeast(1)).coerceIn(0f, 1f)

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    color = CelestialCard.copy(alpha = 0.72f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text(
            text = "Tesbihat & Zikirmatik",
            style = MaterialTheme.typography.titleMedium,
            color = StarlightWhite,
          )
          Text(
            text = "${zikirState.phrase} • Hedef ${zikirState.target}",
            style = MaterialTheme.typography.labelMedium,
            color = SkyCyan,
          )
        }
        IconButton(
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onReset()
          },
          modifier = Modifier.testTag("zikir_reset_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = "Zikri sıfırla",
            tint = SlateMist,
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        DailyInsights.ZIKIR_PHRASES.forEach { (phrase, target) ->
          val selected = phrase == zikirState.phrase
          FilterChip(
            selected = selected,
            onClick = { onSelectPhrase(phrase, target) },
            label = { Text("$phrase ($target)") },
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

      Spacer(modifier = Modifier.height(14.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${zikirState.count} / ${zikirState.target}",
            style = MaterialTheme.typography.displaySmall,
            color = if (zikirState.count >= zikirState.target) EmeraldMint else AmberGold,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = if (zikirState.count >= zikirState.target) {
              "Hedef tamamlandı, dokunarak yeni tura başlayabilirsiniz."
            } else {
              "Saymak için daireye dokunun (titreşim destekli)."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = SlateMist,
          )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Box(
          modifier = Modifier
            .size(86.dp)
            .clip(CircleShape)
            .clickable {
              val feedback = if (zikirState.count + 1 >= zikirState.target) {
                HapticFeedbackType.LongPress
              } else {
                HapticFeedbackType.TextHandleMove
              }
              haptics.performHapticFeedback(feedback)
              onIncrement()
            }
            .testTag("zikir_tap_button"),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.size(86.dp)) {
            val stroke = 7.dp.toPx()
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(stroke / 2f, stroke / 2f)
            drawCircle(
              color = Color.White.copy(alpha = 0.08f),
              radius = size.minDimension / 2f - stroke,
            )
            drawArc(
              color = Color.White.copy(alpha = 0.16f),
              startAngle = -90f,
              sweepAngle = 360f,
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawArc(
              color = if (zikirState.count >= zikirState.target) EmeraldMint else AmberGold,
              startAngle = -90f,
              sweepAngle = 360f * progress.coerceAtLeast(0.02f),
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
          }
          Icon(
            imageVector = Icons.Rounded.TouchApp,
            contentDescription = "Zikir artır",
            tint = StarlightWhite,
            modifier = Modifier.size(28.dp),
          )
        }
      }
    }
  }
}

@Composable
fun DailyQuoteCard(
  quote: DailyQuote,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    color = CelestialCard.copy(alpha = 0.68f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
  ) {
    Row(
      modifier = Modifier.padding(18.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Icon(
        imageVector = Icons.Rounded.FormatQuote,
        contentDescription = "Günün sözü",
        tint = AmberGold,
        modifier = Modifier.size(26.dp),
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column {
        Text(
          text = "GÜNÜN AYET / HADİSİ",
          style = MaterialTheme.typography.labelMedium,
          color = AmberGold,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "\"${quote.text}\"",
          style = MaterialTheme.typography.bodyLarge,
          color = StarlightWhite,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "— ${quote.source}",
          style = MaterialTheme.typography.labelMedium,
          color = SlateMist,
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KazaPrayerTrackerCard(
  tracker: PrayerTrackerState,
  onAdjustKaza: (String, Int) -> Unit,
  onUpdateDailyGoal: (Int) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val completed = tracker.completedPrayers.size
  val goal = tracker.dailyGoal.coerceIn(1, 5)
  val progress = (completed.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
  val weeklySummary = remember(tracker) {
    DailyInsights.computeWeeklyPrayerSummary(tracker, days = 7)
  }

  val kazaRows = listOf(
    Triple("SABAH", "Sabah", tracker.kazaSabah),
    Triple("OGLE", "Öğle", tracker.kazaOgle),
    Triple("IKINDI", "İkindi", tracker.kazaIkindi),
    Triple("AKSAM", "Akşam", tracker.kazaAksam),
    Triple("YATSI", "Yatsı", tracker.kazaYatsi),
    Triple("VITIR", "Vitir", tracker.kazaVitir),
  )

  Surface(
    modifier = modifier.fillMaxWidth().testTag("kaza_tracker_card"),
    shape = RoundedCornerShape(24.dp),
    color = CelestialCard.copy(alpha = 0.72f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "İbadet Takibi & Kaza Sayacı",
            style = MaterialTheme.typography.titleMedium,
            color = StarlightWhite,
          )
          Text(
            text = "Bugün $completed/5 vakit kılındı • Seri: ${tracker.streakDays} gün",
            style = MaterialTheme.typography.labelMedium,
            color = if (completed >= 5) EmeraldMint else SkyCyan,
          )
        }
        Surface(
          shape = RoundedCornerShape(50),
          color = AmberGold.copy(alpha = 0.16f),
        ) {
          Text(
            text = "Toplam ${tracker.totalKaza}",
            style = MaterialTheme.typography.labelLarge,
            color = AmberGold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier
          .fillMaxWidth()
          .height(7.dp)
          .clip(RoundedCornerShape(4.dp)),
        color = if (completed >= goal) EmeraldMint else AmberGold,
        trackColor = Color.White.copy(alpha = 0.12f),
      )

      Spacer(modifier = Modifier.height(14.dp))

      // 7-day prayer completion chart + daily goal selector
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.05f),
        modifier = Modifier.fillMaxWidth().testTag("weekly_prayer_chart"),
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Son 7 Gün İbadet Grafiği",
                style = MaterialTheme.typography.titleSmall,
                color = StarlightWhite,
              )
              Text(
                text = "Toplam ${weeklySummary.totalCompleted}/${weeklySummary.totalTarget} • ${weeklySummary.goalMetDays} gün hedef tamam",
                style = MaterialTheme.typography.labelSmall,
                color = SkyCyan,
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              listOf(3, 4, 5).forEach { target ->
                val selected = goal == target
                Surface(
                  shape = RoundedCornerShape(50),
                  color = if (selected) AmberGold else Color.White.copy(alpha = 0.08f),
                  modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onUpdateDailyGoal(target) }
                    .testTag("daily_goal_chip_$target"),
                ) {
                  Text(
                    text = "$target/g",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) MidnightSapphire else SlateMist,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
          ) {
            weeklySummary.days.forEach { day ->
              val barHeight = (10f + (day.count / 5f) * 44f).dp
              val barColor = when {
                day.goalMet -> EmeraldMint
                day.count > 0 -> AmberGold
                else -> Color.White.copy(alpha = 0.14f)
              }
              Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(
                  text = "${day.count}",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (day.isToday) StarlightWhite else SlateMist,
                  fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                  modifier = Modifier
                    .width(16.dp)
                    .height(barHeight)
                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                    .background(barColor),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = day.dayLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = if (day.isToday) AmberGold else SlateMist,
                  fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal,
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      kazaRows.chunked(2).forEach { pair ->
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          pair.forEach { (key, label, count) ->
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = Color.White.copy(alpha = 0.05f),
              modifier = Modifier.weight(1f),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column {
                  Text(text = label, style = MaterialTheme.typography.labelMedium, color = SlateMist)
                  Text(
                    text = "$count",
                    style = MaterialTheme.typography.titleMedium,
                    color = StarlightWhite,
                    fontWeight = FontWeight.Bold,
                  )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                  IconButton(
                    onClick = { onAdjustKaza(key, -1) },
                    modifier = Modifier.size(34.dp).testTag("kaza_dec_${key.lowercase()}"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Remove,
                      contentDescription = "$label kaza azalt",
                      tint = SkyCyan,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                  IconButton(
                    onClick = { onAdjustKaza(key, 1) },
                    modifier = Modifier.size(34.dp).testTag("kaza_inc_${key.lowercase()}"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Add,
                      contentDescription = "$label kaza artır",
                      tint = AmberGold,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun ImsakiyeAndReligiousDaysDialog(
  cityName: String,
  latitude: Double,
  longitude: Double,
  method: CalculationMethod,
  onDismiss: () -> Unit,
) {
  var selectedSection by remember { mutableIntStateOf(0) }
  val imsakiye = remember(latitude, longitude, method) {
    DailyInsights.generateMonthlyImsakiye(latitude, longitude, method, days = 30)
  }
  val religiousDays = remember {
    DailyInsights.upcomingReligiousDays(limit = 10)
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = CelestialCard,
    titleContentColor = StarlightWhite,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = AmberGold)
        Spacer(modifier = Modifier.width(8.dp))
        Text("$cityName Takvimi")
      }
    },
    text = {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = selectedSection == 0,
            onClick = { selectedSection = 0 },
            label = { Text("30 Günlük İmsakiye") },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = AmberGold,
              selectedLabelColor = MidnightSapphire,
              containerColor = Color.White.copy(alpha = 0.08f),
              labelColor = StarlightWhite,
            ),
          )
          FilterChip(
            selected = selectedSection == 1,
            onClick = { selectedSection = 1 },
            label = { Text("Dini Günler") },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = AmberGold,
              selectedLabelColor = MidnightSapphire,
              containerColor = Color.White.copy(alpha = 0.08f),
              labelColor = StarlightWhite,
            ),
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (selectedSection == 0) {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().height(320.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            items(imsakiye) { day ->
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (day.isToday) AmberGold.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.05f),
              ) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)) {
                  Text(
                    text = if (day.isToday) "${day.dateLabel} (Bugün)" else day.dateLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (day.isToday) AmberGold else SkyCyan,
                    fontWeight = FontWeight.Bold,
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = "İms ${day.imsak} • Gün ${day.gunes} • Öğl ${day.ogle} • İkn ${day.ikindi} • Akş ${day.aksam} • Yat ${day.yatsi}",
                    style = MaterialTheme.typography.labelSmall,
                    color = StarlightWhite,
                  )
                }
              }
            }
          }
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().height(320.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(religiousDays) { entry ->
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = 0.06f),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = entry.title,
                      style = MaterialTheme.typography.titleSmall,
                      color = AmberGold,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = "${entry.gregorianDateLabel} • ${entry.hijriLabel}",
                      style = MaterialTheme.typography.labelSmall,
                      color = SlateMist,
                    )
                  }
                  Text(
                    text = if (entry.daysAway == 0) "Bugün" else "${entry.daysAway} gün",
                    style = MaterialTheme.typography.labelMedium,
                    color = SkyCyan,
                  )
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text("Kapat", color = AmberGold)
      }
    },
  )
}
