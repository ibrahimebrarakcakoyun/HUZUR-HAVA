package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.QuranCatalog
import com.example.model.AppLanguage
import com.example.model.QuranBookmark
import com.example.model.QuranReadingProgress
import com.example.model.RevelationType
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CelestialCard
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.MidnightSapphire
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SlateMist
import com.example.ui.theme.StarlightWhite

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun QuranIndexView(
  currentSurahNumber: Int,
  onOpenSurahAyah: (Int, Int) -> Unit,
) {
  val lang = LocalAppLanguage.current
  var showJuzMode by rememberSaveable { mutableStateOf(false) }
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var selectedRevelation by rememberSaveable { mutableStateOf<RevelationType?>(null) }
  var shortOnly by rememberSaveable { mutableStateOf(false) }

  val filteredSurahs = remember(searchQuery, selectedRevelation, shortOnly) {
    QuranCatalog.searchSurahs(
      query = searchQuery,
      revelationFilter = selectedRevelation,
      shortOnly = shortOnly,
    )
  }

  Column(modifier = Modifier.fillMaxSize()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilterChip(
        selected = !showJuzMode,
        onClick = { showJuzMode = false },
        label = { Text(lang.pick("Sure Fihristi (114)", "Surah Index (114)")) },
        colors = FilterChipDefaults.filterChipColors(
          selectedContainerColor = SkyCyan,
          selectedLabelColor = MidnightSapphire,
          containerColor = Color.White.copy(alpha = 0.08f),
          labelColor = StarlightWhite,
        ),
        modifier = Modifier
          .weight(1f)
          .minimumInteractiveComponentSize()
          .testTag("quran_index_surahs_chip"),
      )
      FilterChip(
        selected = showJuzMode,
        onClick = { showJuzMode = true },
        label = { Text(lang.pick("Cüz Fihristi (30)", "Juz Index (30)")) },
        colors = FilterChipDefaults.filterChipColors(
          selectedContainerColor = AmberGold,
          selectedLabelColor = MidnightSapphire,
          containerColor = Color.White.copy(alpha = 0.08f),
          labelColor = StarlightWhite,
        ),
        modifier = Modifier
          .weight(1f)
          .minimumInteractiveComponentSize()
          .testTag("quran_index_juz_chip"),
      )
    }

    if (!showJuzMode) {
      Spacer(modifier = Modifier.height(6.dp))
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text(lang.pick("Sure adı veya numara ara (ör. Yasin, 36)", "Search surah name or number")) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = SlateMist) },
        trailingIcon = {
          if (searchQuery.isNotBlank()) {
            IconButton(onClick = { searchQuery = "" }) {
              Icon(Icons.Rounded.Close, contentDescription = lang.pick("Temizle", "Clear"), tint = SlateMist)
            }
          }
        },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = EmeraldMint,
          unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
          focusedTextColor = StarlightWhite,
          unfocusedTextColor = StarlightWhite,
          focusedPlaceholderColor = SlateMist,
          unfocusedPlaceholderColor = SlateMist,
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("quran_index_search_input"),
      )

      Spacer(modifier = Modifier.height(6.dp))

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        FilterChip(
          selected = selectedRevelation == null && !shortOnly,
          onClick = {
            selectedRevelation = null
            shortOnly = false
          },
          label = { Text(lang.pick("Tümü", "All")) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = EmeraldMint,
            selectedLabelColor = MidnightSapphire,
            containerColor = Color.White.copy(alpha = 0.08f),
            labelColor = StarlightWhite,
          ),
          modifier = Modifier.minimumInteractiveComponentSize(),
        )
        FilterChip(
          selected = selectedRevelation == RevelationType.MECCAN,
          onClick = {
            selectedRevelation = if (selectedRevelation == RevelationType.MECCAN) null else RevelationType.MECCAN
          },
          label = { Text(RevelationType.MECCAN.label(lang)) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = EmeraldMint,
            selectedLabelColor = MidnightSapphire,
            containerColor = Color.White.copy(alpha = 0.08f),
            labelColor = StarlightWhite,
          ),
          modifier = Modifier.minimumInteractiveComponentSize(),
        )
        FilterChip(
          selected = selectedRevelation == RevelationType.MEDINAN,
          onClick = {
            selectedRevelation = if (selectedRevelation == RevelationType.MEDINAN) null else RevelationType.MEDINAN
          },
          label = { Text(RevelationType.MEDINAN.label(lang)) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = EmeraldMint,
            selectedLabelColor = MidnightSapphire,
            containerColor = Color.White.copy(alpha = 0.08f),
            labelColor = StarlightWhite,
          ),
          modifier = Modifier.minimumInteractiveComponentSize(),
        )
        FilterChip(
          selected = shortOnly,
          onClick = { shortOnly = !shortOnly },
          label = { Text(lang.pick("Kısa Sureler", "Short Surahs")) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = EmeraldMint,
            selectedLabelColor = MidnightSapphire,
            containerColor = Color.White.copy(alpha = 0.08f),
            labelColor = StarlightWhite,
          ),
          modifier = Modifier.minimumInteractiveComponentSize(),
        )
      }

      Spacer(modifier = Modifier.height(6.dp))

      LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier.fillMaxSize().testTag("quran_surah_index_list"),
      ) {
        items(filteredSurahs, key = { it.number }) { surah ->
          val isCurrent = surah.number == currentSurahNumber
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isCurrent) EmeraldMint.copy(alpha = 0.14f) else CelestialCard.copy(alpha = 0.72f),
            border = BorderStroke(
              1.dp,
              if (isCurrent) EmeraldMint.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.08f),
            ),
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(16.dp))
              .clickable { onOpenSurahAyah(surah.number, 1) }
              .testTag("quran_index_surah_${surah.number}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                  modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (isCurrent) EmeraldMint else Color.White.copy(alpha = 0.08f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = "${surah.number}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isCurrent) MidnightSapphire else StarlightWhite,
                    fontWeight = FontWeight.Bold,
                  )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                  Text(
                    text = surah.name(lang),
                    style = MaterialTheme.typography.titleSmall,
                    color = StarlightWhite,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "${surah.meaning(lang)} • ${surah.ayahCount} ${lang.pick("Ayet", "Ayahs")} • ${surah.revelationType.label(lang)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMist,
                  )
                }
              }
              Text(
                text = surah.arabicName,
                fontSize = 20.sp,
                color = AmberGold,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    } else {
      Spacer(modifier = Modifier.height(8.dp))
      LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier.fillMaxSize().testTag("quran_juz_index_list"),
      ) {
        items(QuranCatalog.JUZ_LIST, key = { it.juzNumber }) { juz ->
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = CelestialCard.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(16.dp))
              .clickable { onOpenSurahAyah(juz.startSurah, juz.startAyah) }
              .testTag("quran_index_juz_${juz.juzNumber}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                  modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(AmberGold.copy(alpha = 0.16f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = "${juz.juzNumber}",
                    style = MaterialTheme.typography.labelMedium,
                    color = AmberGold,
                    fontWeight = FontWeight.Bold,
                  )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                  text = juz.title(lang),
                  style = MaterialTheme.typography.bodyMedium,
                  color = StarlightWhite,
                  fontWeight = FontWeight.SemiBold,
                )
              }
              Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = SlateMist,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun QuranBookmarksAndRecentView(
  progress: QuranReadingProgress,
  onOpenSurahAyah: (Int, Int) -> Unit,
  onRemoveBookmark: (Int, Int) -> Unit,
) {
  val lang = LocalAppLanguage.current
  val recentMetas = remember(progress.recentSurahs) {
    progress.recentSurahs.mapNotNull { QuranCatalog.findSurah(it) }
  }

  LazyColumn(
    verticalArrangement = Arrangement.spacedBy(12.dp),
    contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
    modifier = Modifier.fillMaxSize().testTag("quran_bookmarks_list"),
  ) {
    item {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = EmeraldMint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, EmeraldMint.copy(alpha = 0.40f)),
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .clip(RoundedCornerShape(20.dp))
          .clickable { onOpenSurahAyah(progress.lastSurahNumber, progress.lastAyahNumber) },
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = lang.pick("SON KALINAN YER", "LAST READ POSITION"),
              style = MaterialTheme.typography.labelSmall,
              color = EmeraldMint,
              fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "${progress.lastSurahNumber}. ${progress.lastSurahName(lang)} • ${lang.pick("Ayet", "Ayah")} ${progress.lastAyahNumber}",
              style = MaterialTheme.typography.titleMedium,
              color = StarlightWhite,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = lang.pick(
                "Cüz ${progress.lastJuz} • Sayfa ${progress.lastPage}",
                "Juz ${progress.lastJuz} • Page ${progress.lastPage}",
              ),
              style = MaterialTheme.typography.bodySmall,
              color = SlateMist,
            )
          }
          TextButton(onClick = { onOpenSurahAyah(progress.lastSurahNumber, progress.lastAyahNumber) }) {
            Text(lang.pick("Devam Et", "Resume"), color = EmeraldMint, fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    if (recentMetas.isNotEmpty()) {
      item {
        Column {
          Text(
            text = lang.pick("Son Ziyaret Edilen Sureler", "Recently Opened Surahs"),
            style = MaterialTheme.typography.titleSmall,
            color = StarlightWhite,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(8.dp))
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(recentMetas, key = { it.number }) { surah ->
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = CelestialCard.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { onOpenSurahAyah(surah.number, 1) },
              ) {
                Text(
                  text = "${surah.number}. ${surah.name(lang)}",
                  style = MaterialTheme.typography.labelMedium,
                  color = StarlightWhite,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                )
              }
            }
          }
        }
      }
    }

    item {
      Text(
        text = lang.pick(
          "Kayıtlı Ayetler (${progress.bookmarks.size})",
          "Saved Bookmarks (${progress.bookmarks.size})",
        ),
        style = MaterialTheme.typography.titleSmall,
        color = StarlightWhite,
        fontWeight = FontWeight.Bold,
      )
    }

    if (progress.bookmarks.isEmpty()) {
      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = CelestialCard.copy(alpha = 0.60f),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(
              imageVector = Icons.Rounded.MenuBook,
              contentDescription = null,
              tint = SlateMist,
              modifier = Modifier.size(28.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = lang.pick(
                "Henüz yer imi eklemediniz. Okuma sırasında herhangi bir ayetteki yer imi simgesine dokunabilirsiniz.",
                "No bookmarks yet. Tap the bookmark icon on any ayah while reading.",
              ),
              style = MaterialTheme.typography.bodySmall,
              color = SlateMist,
              textAlign = TextAlign.Center,
            )
          }
        }
      }
    } else {
      items(progress.bookmarks, key = { "${it.surahNumber}_${it.ayahNumber}" }) { bookmark ->
        QuranBookmarkItemCard(
          bookmark = bookmark,
          language = lang,
          onOpen = { onOpenSurahAyah(bookmark.surahNumber, bookmark.ayahNumber) },
          onRemove = { onRemoveBookmark(bookmark.surahNumber, bookmark.ayahNumber) },
        )
      }
    }
  }
}

@Composable
private fun QuranBookmarkItemCard(
  bookmark: QuranBookmark,
  language: AppLanguage,
  onOpen: () -> Unit,
  onRemove: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = CelestialCard.copy(alpha = 0.72f),
    border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.25f)),
    modifier = Modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onOpen),
  ) {
    Row(
      modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "${bookmark.surahNumber}. ${bookmark.surahName(language)} • ${language.pick("Ayet", "Ayah")} ${bookmark.ayahNumber}",
          style = MaterialTheme.typography.titleSmall,
          color = AmberGold,
          fontWeight = FontWeight.Bold,
        )
        if (bookmark.excerpt.isNotBlank()) {
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = bookmark.excerpt,
            style = MaterialTheme.typography.bodySmall,
            color = StarlightWhite,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      IconButton(onClick = onRemove) {
        Icon(
          imageVector = Icons.Rounded.DeleteOutline,
          contentDescription = language.pick("Yer imini sil", "Remove bookmark"),
          tint = SlateMist,
        )
      }
    }
  }
}
