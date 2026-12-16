package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.QuranCatalog
import com.example.model.QuranReadingProgress
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CelestialCard
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.MidnightSapphire
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SlateMist
import com.example.ui.theme.StarlightWhite

enum class QuranModalTab {
  READER,
  INDEX,
  BOOKMARKS,
}

@Composable
fun QuranWorshipEntryCard(
  progress: QuranReadingProgress,
  onContinueReading: (surahNumber: Int, ayahNumber: Int) -> Unit,
  onOpenTab: (QuranModalTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  val lang = LocalAppLanguage.current
  val featuredSurahs = remember {
    QuranCatalog.FEATURED_SURAH_NUMBERS.mapNotNull { QuranCatalog.findSurah(it) }
  }
  val hasSavedPosition = progress.updatedAtMillis > 0L

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("quran_worship_card"),
    shape = RoundedCornerShape(24.dp),
    color = CelestialCard.copy(alpha = 0.74f),
    border = BorderStroke(1.dp, EmeraldMint.copy(alpha = 0.25f)),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Box(
            modifier = Modifier
              .size(38.dp)
              .clip(CircleShape)
              .background(EmeraldMint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.AutoStories,
              contentDescription = lang.pick("Kur'an-ı Kerim", "Holy Quran"),
              tint = EmeraldMint,
              modifier = Modifier.size(20.dp),
            )
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = lang.pick("KUR'AN-I KERİM VE MEAL", "HOLY QURAN & TRANSLATION"),
              style = MaterialTheme.typography.labelMedium,
              color = EmeraldMint,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = lang.pick("114 Sure • Arapça & Türkçe Meal", "114 Surahs • Arabic & Translation"),
              style = MaterialTheme.typography.labelSmall,
              color = SlateMist,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Last Read / Continue Reading card
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = EmeraldMint.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, EmeraldMint.copy(alpha = 0.30f)),
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .clip(RoundedCornerShape(18.dp))
          .clickable { onContinueReading(progress.lastSurahNumber, progress.lastAyahNumber) }
          .testTag("quran_continue_reading_card"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
              text = if (hasSavedPosition) {
                lang.pick("SON KALINAN YER", "LAST READ POSITION")
              } else {
                lang.pick("OKUMAYA BAŞLA", "START READING")
              },
              style = MaterialTheme.typography.labelSmall,
              color = EmeraldMint,
              fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "${progress.lastSurahNumber}. ${progress.lastSurahName(lang)} • ${lang.pick("Ayet", "Ayah")} ${progress.lastAyahNumber}",
              style = MaterialTheme.typography.titleMedium,
              color = StarlightWhite,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = lang.pick(
                "Cüz ${progress.lastJuz} • Sayfa ${progress.lastPage} • Devam etmek için dokunun",
                "Juz ${progress.lastJuz} • Page ${progress.lastPage} • Tap to resume",
              ),
              style = MaterialTheme.typography.labelSmall,
              color = SlateMist,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .background(EmeraldMint),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.PlayArrow,
              contentDescription = lang.pick("Kaldığın yerden devam et", "Continue reading"),
              tint = MidnightSapphire,
              modifier = Modifier.size(22.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Primary actions: Fihrist + Bookmarks + Reader
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalButton(
          onClick = { onOpenTab(QuranModalTab.INDEX) },
          colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = SkyCyan.copy(alpha = 0.16f),
            contentColor = SkyCyan,
          ),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("quran_open_index_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.FormatListNumbered,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = lang.pick("Fihrist", "Index"),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = FontWeight.SemiBold,
          )
        }

        FilledTonalButton(
          onClick = { onOpenTab(QuranModalTab.BOOKMARKS) },
          colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = AmberGold.copy(alpha = 0.16f),
            contentColor = AmberGold,
          ),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("quran_open_bookmarks_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Bookmark,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = lang.pick(
              "Yer İmi (${progress.bookmarks.size})",
              "Saved (${progress.bookmarks.size})",
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      Text(
        text = lang.pick("Sık Okunan Sureler", "Popular Surahs"),
        style = MaterialTheme.typography.labelSmall,
        color = SlateMist,
      )
      Spacer(modifier = Modifier.height(6.dp))

      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(featuredSurahs, key = { it.number }) { surah ->
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.White.copy(alpha = 0.06f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(14.dp))
              .clickable { onContinueReading(surah.number, 1) }
              .testTag("quran_featured_surah_${surah.number}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "${surah.number}. ${surah.name(lang)}",
                style = MaterialTheme.typography.labelMedium,
                color = StarlightWhite,
                fontWeight = FontWeight.SemiBold,
              )
              Spacer(modifier = Modifier.width(4.dp))
              Icon(
                imageVector = Icons.Rounded.ArrowForwardIos,
                contentDescription = null,
                tint = SlateMist,
                modifier = Modifier.size(10.dp),
              )
            }
          }
        }
      }
    }
  }
}
