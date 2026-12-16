package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.EsmaEntry
import com.example.domain.ShortDuaEntry
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CelestialCard
import com.example.ui.theme.MidnightSapphire
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SlateMist
import com.example.ui.theme.StarlightWhite

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EsmaAndShortDuasCard(
  esma: EsmaEntry,
  duas: List<ShortDuaEntry>,
  onTransferToZikir: (String, Int) -> Unit,
  onSpeakDua: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val lang = LocalAppLanguage.current
  var selectedDuaIndex by remember { mutableIntStateOf(0) }
  val activeDua = duas.getOrNull(selectedDuaIndex) ?: duas.firstOrNull()

  Surface(
    modifier = modifier.fillMaxWidth().testTag("esma_and_duas_card"),
    shape = RoundedCornerShape(24.dp),
    color = CelestialCard.copy(alpha = 0.72f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Rounded.AutoAwesome,
          contentDescription = null,
          tint = AmberGold,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = lang.pick("GÜNÜN ESMÂÜ'L-HÜSNÂSI", "NAME OF ALLAH FOR TODAY"),
          style = MaterialTheme.typography.labelMedium,
          color = AmberGold,
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      Surface(
        shape = RoundedCornerShape(18.dp),
        color = AmberGold.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
              Text(
                text = esma.name,
                style = MaterialTheme.typography.titleLarge,
                color = StarlightWhite,
                fontWeight = FontWeight.Bold,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = esma.meaning,
                style = MaterialTheme.typography.bodyMedium,
                color = SlateMist,
              )
            }
            Text(
              text = esma.arabic,
              fontSize = 26.sp,
              color = AmberGold,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.End,
            )
          }

          Spacer(modifier = Modifier.height(10.dp))

          FilledTonalButton(
            onClick = { onTransferToZikir(esma.name, esma.zikirTarget) },
            colors = ButtonDefaults.filledTonalButtonColors(
              containerColor = AmberGold,
              contentColor = MidnightSapphire,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("esma_transfer_zikir_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.TouchApp,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = lang.pick("Zikirmatik'e Aktar (${esma.zikirTarget})", "Use in Dhikr (${esma.zikirTarget})"),
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      if (duas.isNotEmpty() && activeDua != null) {
        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
        Spacer(modifier = Modifier.height(14.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.MenuBook,
            contentDescription = null,
            tint = SkyCyan,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = lang.pick("Kısa Günlük Dualar", "Short Daily Duas"),
            style = MaterialTheme.typography.titleMedium,
            color = StarlightWhite,
          )
        }

        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          duas.forEachIndexed { idx, dua ->
            FilterChip(
              selected = idx == selectedDuaIndex,
              onClick = { selectedDuaIndex = idx },
              label = { Text(dua.category) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = SkyCyan,
                selectedLabelColor = MidnightSapphire,
                containerColor = Color.White.copy(alpha = 0.08f),
                labelColor = StarlightWhite,
              ),
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("dua_category_chip_$idx"),
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
          shape = RoundedCornerShape(18.dp),
          color = Color.White.copy(alpha = 0.05f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = activeDua.title,
                style = MaterialTheme.typography.titleSmall,
                color = SkyCyan,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
              )
              FilledTonalButton(
                onClick = { onSpeakDua(activeDua.spokenText) },
                colors = ButtonDefaults.filledTonalButtonColors(
                  containerColor = SkyCyan.copy(alpha = 0.18f),
                  contentColor = SkyCyan,
                ),
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("speak_short_dua_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.VolumeUp,
                  contentDescription = lang.pick("Duayı sesli oku", "Read dua aloud"),
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(lang.pick("Sesli Oku", "Listen"))
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
              text = activeDua.arabic,
              fontSize = 18.sp,
              lineHeight = 28.sp,
              color = AmberGold,
              textAlign = TextAlign.End,
              modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
              text = activeDua.turkishMeaning,
              style = MaterialTheme.typography.bodyMedium,
              color = StarlightWhite,
            )
          }
        }
      }
    }
  }
}
