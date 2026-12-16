package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.OutlinedFlag
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.QuranCatalog
import com.example.domain.QuranPaginator
import com.example.domain.QuranReflowPage
import com.example.model.AppLanguage
import com.example.model.QuranAyah
import com.example.model.QuranReadingProgress
import com.example.model.QuranSurahMeta
import com.example.ui.QuranReaderUiState
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CelestialCard
import com.example.ui.theme.CelestialCardElevated
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.MidnightSapphire
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SlateMist
import com.example.ui.theme.StarlightWhite
import kotlinx.coroutines.launch

@Composable
fun QuranReaderDialog(
  initialTab: QuranModalTab,
  uiState: QuranReaderUiState,
  progress: QuranReadingProgress,
  onSelectSurah: (surahNumber: Int, targetAyah: Int) -> Unit,
  onMarkLastRead: (surahNumber: Int, ayahNumber: Int, juz: Int, page: Int) -> Unit,
  onToggleBookmark: (surahNumber: Int, ayahNumber: Int, excerpt: String) -> Unit,
  onRemoveBookmark: (surahNumber: Int, ayahNumber: Int) -> Unit,
  onUpdateReaderSettings: (
    arabicFontSizeSp: Int?,
    mealFontSizeSp: Int?,
    pageMode: Boolean?,
    showArabic: Boolean?,
    showTranslation: Boolean?,
  ) -> Unit,
  onSpeakText: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val lang = LocalAppLanguage.current
  var activeTab by rememberSaveable(initialTab) { mutableStateOf(initialTab) }
  var showSettingsBar by rememberSaveable { mutableStateOf(false) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      dismissOnBackPress = true,
      dismissOnClickOutside = false,
    ),
  ) {
    BackHandler(onBack = onDismiss)

    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(Color(0xFF071124), MidnightSapphire, Color(0xFF0B1C34))
          )
        )
        .statusBarsPadding()
        .navigationBarsPadding(),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 760.dp)
          .padding(horizontal = 12.dp, vertical = 6.dp),
      ) {
        // Top Header inside Reader
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            IconButton(
              onClick = onDismiss,
              modifier = Modifier.testTag("quran_reader_close_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.ArrowBack,
                contentDescription = lang.pick("Geri", "Back"),
                tint = StarlightWhite,
              )
            }
            Column {
              Text(
                text = lang.pick("Kur'an-ı Kerim & Meal", "Holy Quran & Translation"),
                style = MaterialTheme.typography.titleMedium,
                color = StarlightWhite,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              val surahMeta = QuranCatalog.findSurah(uiState.surahNumber)
              if (surahMeta != null) {
                Text(
                  text = "${surahMeta.number}. ${surahMeta.name(lang)} • ${surahMeta.ayahCount} ${lang.pick("Ayet", "Ayahs")}",
                  style = MaterialTheme.typography.labelSmall,
                  color = EmeraldMint,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }

          if (activeTab == QuranModalTab.READER) {
            IconButton(
              onClick = { showSettingsBar = !showSettingsBar },
              modifier = Modifier.testTag("quran_reader_settings_toggle"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = lang.pick("Detaylı yazı ayarları", "Typography settings"),
                tint = if (showSettingsBar) EmeraldMint else StarlightWhite,
              )
            }
          }
        }

        // Mode Tabs (Okuma / Fihrist / Yer İmleri)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val tabs = listOf(
            QuranModalTab.READER to lang.pick("Okuma", "Read"),
            QuranModalTab.INDEX to lang.pick("Fihrist", "Index"),
            QuranModalTab.BOOKMARKS to lang.pick("Yer İmleri", "Bookmarks"),
          )
          tabs.forEach { (tab, label) ->
            val selected = activeTab == tab
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = if (selected) EmeraldMint else CelestialCard.copy(alpha = 0.72f),
              border = BorderStroke(
                1.dp,
                if (selected) EmeraldMint else Color.White.copy(alpha = 0.10f),
              ),
              modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(14.dp))
                .clickable { activeTab = tab }
                .testTag("quran_modal_tab_${tab.name.lowercase()}"),
            ) {
              Box(
                modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelLarge,
                  color = if (selected) MidnightSapphire else StarlightWhite,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        when (activeTab) {
          QuranModalTab.READER -> {
            QuranReadingView(
              uiState = uiState,
              progress = progress,
              showSettingsBar = showSettingsBar,
              onSelectSurah = onSelectSurah,
              onMarkLastRead = onMarkLastRead,
              onToggleBookmark = onToggleBookmark,
              onUpdateReaderSettings = onUpdateReaderSettings,
              onSpeakText = onSpeakText,
              onOpenIndex = { activeTab = QuranModalTab.INDEX },
            )
          }

          QuranModalTab.INDEX -> {
            QuranIndexView(
              currentSurahNumber = uiState.surahNumber,
              onOpenSurahAyah = { surahNum, ayahNum ->
                onSelectSurah(surahNum, ayahNum)
                activeTab = QuranModalTab.READER
              },
            )
          }

          QuranModalTab.BOOKMARKS -> {
            QuranBookmarksAndRecentView(
              progress = progress,
              onOpenSurahAyah = { surahNum, ayahNum ->
                onSelectSurah(surahNum, ayahNum)
                activeTab = QuranModalTab.READER
              },
              onRemoveBookmark = onRemoveBookmark,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun QuranReadingView(
  uiState: QuranReaderUiState,
  progress: QuranReadingProgress,
  showSettingsBar: Boolean,
  onSelectSurah: (Int, Int) -> Unit,
  onMarkLastRead: (Int, Int, Int, Int) -> Unit,
  onToggleBookmark: (Int, Int, String) -> Unit,
  onUpdateReaderSettings: (Int?, Int?, Boolean?, Boolean?, Boolean?) -> Unit,
  onSpeakText: (String) -> Unit,
  onOpenIndex: () -> Unit,
) {
  val lang = LocalAppLanguage.current
  val surahMeta = QuranCatalog.findSurah(uiState.surahNumber)
  var jumpAyahInput by rememberSaveable(uiState.surahNumber) { mutableStateOf("") }
  var anchoredAyahNumber by rememberSaveable(uiState.surahNumber) {
    mutableIntStateOf(uiState.targetAyahNumber.coerceAtLeast(1))
  }
  var jumpToken by remember { mutableIntStateOf(0) }

  LaunchedEffect(uiState.scrollRequestToken, uiState.surahNumber) {
    anchoredAyahNumber = uiState.targetAyahNumber.coerceAtLeast(1)
    jumpToken += 1
  }

  val scaleFontsBy: (Int) -> Unit = { deltaArabic ->
    val nextArabic = (progress.arabicFontSizeSp + deltaArabic).coerceIn(18, 40)
    val deltaMeal = if (deltaArabic > 0) 1 else -1
    val nextMeal = (progress.mealFontSizeSp + deltaMeal).coerceIn(12, 24)
    onUpdateReaderSettings(nextArabic, nextMeal, null, null, null)
  }

  Column(modifier = Modifier.fillMaxSize()) {
    // Surah switcher + Ayah quick jump
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = CelestialCard.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
        modifier = Modifier.weight(1f),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          IconButton(
            onClick = { if (uiState.surahNumber > 1) onSelectSurah(uiState.surahNumber - 1, 1) },
            enabled = uiState.surahNumber > 1,
            modifier = Modifier.testTag("quran_prev_surah_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.ChevronLeft,
              contentDescription = lang.pick("Önceki sure", "Previous surah"),
              tint = if (uiState.surahNumber > 1) StarlightWhite else SlateMist.copy(alpha = 0.4f),
            )
          }
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .clickable(onClick = onOpenIndex)
              .padding(vertical = 4.dp),
          ) {
            Text(
              text = surahMeta?.let { "${it.number}. ${it.name(lang)}" } ?: "${uiState.surahNumber}",
              style = MaterialTheme.typography.titleSmall,
              color = StarlightWhite,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (surahMeta != null) {
              Text(
                text = "${surahMeta.meaning(lang)} • ${surahMeta.revelationType.label(lang)}",
                style = MaterialTheme.typography.labelSmall,
                color = SlateMist,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          IconButton(
            onClick = { if (uiState.surahNumber < 114) onSelectSurah(uiState.surahNumber + 1, 1) },
            enabled = uiState.surahNumber < 114,
            modifier = Modifier.testTag("quran_next_surah_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.ChevronRight,
              contentDescription = lang.pick("Sonraki sure", "Next surah"),
              tint = if (uiState.surahNumber < 114) StarlightWhite else SlateMist.copy(alpha = 0.4f),
            )
          }
        }
      }

      OutlinedTextField(
        value = jumpAyahInput,
        onValueChange = { raw -> jumpAyahInput = raw.filter { it.isDigit() }.take(3) },
        placeholder = { Text(lang.pick("Ayet", "Ayah"), fontSize = 12.sp) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
          keyboardType = KeyboardType.Number,
          imeAction = ImeAction.Go,
        ),
        keyboardActions = KeyboardActions(
          onGo = {
            val target = jumpAyahInput.toIntOrNull()
            val ayahs = uiState.content?.ayahs.orEmpty()
            if (target != null && ayahs.isNotEmpty()) {
              anchoredAyahNumber = target.coerceIn(1, ayahs.size)
              jumpToken += 1
            }
          }
        ),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = EmeraldMint,
          unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
          focusedTextColor = StarlightWhite,
          unfocusedTextColor = StarlightWhite,
          focusedPlaceholderColor = SlateMist,
          unfocusedPlaceholderColor = SlateMist,
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .width(82.dp)
          .testTag("quran_jump_ayah_input"),
      )
    }

    Spacer(modifier = Modifier.height(6.dp))

    // Compact Typography & Layout Bar
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = CelestialCard.copy(alpha = 0.78f),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("quran_quick_typography_bar"),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          FilterChip(
            selected = progress.pageMode,
            onClick = { onUpdateReaderSettings(null, null, true, null, null) },
            leadingIcon = {
              Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(16.dp))
            },
            label = { Text(lang.pick("Kitap", "Book"), fontSize = 12.sp) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = EmeraldMint,
              selectedLabelColor = MidnightSapphire,
              selectedLeadingIconColor = MidnightSapphire,
              containerColor = Color.White.copy(alpha = 0.06f),
              labelColor = StarlightWhite,
            ),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("quran_mode_page_chip"),
          )
          FilterChip(
            selected = !progress.pageMode,
            onClick = { onUpdateReaderSettings(null, null, false, null, null) },
            leadingIcon = {
              Icon(Icons.Rounded.FormatListBulleted, contentDescription = null, modifier = Modifier.size(16.dp))
            },
            label = { Text(lang.pick("Liste", "List"), fontSize = 12.sp) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = SkyCyan,
              selectedLabelColor = MidnightSapphire,
              selectedLeadingIconColor = MidnightSapphire,
              containerColor = Color.White.copy(alpha = 0.06f),
              labelColor = StarlightWhite,
            ),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("quran_mode_list_chip"),
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = { scaleFontsBy(-2) },
            enabled = progress.arabicFontSizeSp > 18 || progress.mealFontSizeSp > 12,
            modifier = Modifier.testTag("quran_font_decrease_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Remove,
              contentDescription = lang.pick("Harfleri küçült", "Decrease text size"),
              tint = StarlightWhite,
            )
          }
          Text(
            text = "A ${progress.arabicFontSizeSp}",
            style = MaterialTheme.typography.labelMedium,
            color = AmberGold,
            fontWeight = FontWeight.Bold,
          )
          IconButton(
            onClick = { scaleFontsBy(+2) },
            enabled = progress.arabicFontSizeSp < 40 || progress.mealFontSizeSp < 24,
            modifier = Modifier.testTag("quran_font_increase_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = lang.pick("Harfleri büyüt", "Increase text size"),
              tint = StarlightWhite,
            )
          }
        }
      }
    }

    if (showSettingsBar) {
      Spacer(modifier = Modifier.height(6.dp))
      QuranReaderSettingsBar(
        progress = progress,
        onUpdateReaderSettings = onUpdateReaderSettings,
      )
    }

    Spacer(modifier = Modifier.height(8.dp))

    when {
      uiState.isLoading && uiState.content == null -> {
        Box(
          modifier = Modifier.weight(1f).fillMaxWidth(),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = EmeraldMint)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = lang.pick("Sure yükleniyor...", "Loading surah..."),
              style = MaterialTheme.typography.bodyMedium,
              color = SlateMist,
            )
          }
        }
      }

      uiState.errorMessage != null && uiState.content == null -> {
        Box(
          modifier = Modifier.weight(1f).fillMaxWidth(),
          contentAlignment = Alignment.Center,
        ) {
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = CelestialCard.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.35f)),
            modifier = Modifier.padding(16.dp),
          ) {
            Column(
              modifier = Modifier.padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = uiState.errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = StarlightWhite,
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(12.dp))
              FilledTonalButton(
                onClick = { onSelectSurah(uiState.surahNumber, uiState.targetAyahNumber) },
                colors = ButtonDefaults.filledTonalButtonColors(
                  containerColor = EmeraldMint,
                  contentColor = MidnightSapphire,
                ),
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(lang.pick("Tekrar Dene", "Retry"), fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

      uiState.content != null -> {
        val ayahs = uiState.content.ayahs
        if (progress.pageMode) {
          QuranMushafBookReader(
            surahNumber = uiState.surahNumber,
            surahMeta = surahMeta,
            ayahs = ayahs,
            progress = progress,
            language = lang,
            anchoredAyahNumber = anchoredAyahNumber,
            jumpToken = jumpToken,
            onAnchoredAyahChanged = { anchoredAyahNumber = it },
            onScaleFonts = scaleFontsBy,
            onSelectSurah = onSelectSurah,
            onMarkLastRead = onMarkLastRead,
            onToggleBookmark = onToggleBookmark,
            onSpeakText = onSpeakText,
            modifier = Modifier.weight(1f).fillMaxWidth(),
          )
        } else {
          QuranScrollListReader(
            surahNumber = uiState.surahNumber,
            surahMeta = surahMeta,
            ayahs = ayahs,
            progress = progress,
            language = lang,
            anchoredAyahNumber = anchoredAyahNumber,
            jumpToken = jumpToken,
            onMarkLastRead = onMarkLastRead,
            onToggleBookmark = onToggleBookmark,
            onSpeakText = onSpeakText,
            modifier = Modifier.weight(1f).fillMaxWidth(),
          )
        }
      }
    }
  }
}

@Composable
private fun QuranMushafBookReader(
  surahNumber: Int,
  surahMeta: QuranSurahMeta?,
  ayahs: List<QuranAyah>,
  progress: QuranReadingProgress,
  language: AppLanguage,
  anchoredAyahNumber: Int,
  jumpToken: Int,
  onAnchoredAyahChanged: (Int) -> Unit,
  onScaleFonts: (Int) -> Unit,
  onSelectSurah: (Int, Int) -> Unit,
  onMarkLastRead: (Int, Int, Int, Int) -> Unit,
  onToggleBookmark: (Int, Int, String) -> Unit,
  onSpeakText: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val textMeasurer = rememberTextMeasurer()
  val density = LocalDensity.current
  val scope = rememberCoroutineScope()
  val hasBesmele = surahNumber != 1 && surahNumber != 9
  var selectedAyahForAction by remember(surahNumber) { mutableStateOf<QuranAyah?>(null) }

  BoxWithConstraints(
    modifier = modifier.pointerInput(progress.arabicFontSizeSp, progress.mealFontSizeSp) {
      awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        var zoomAccum = 1f
        do {
          val event = awaitPointerEvent()
          val pressedCount = event.changes.count { it.pressed }
          if (pressedCount >= 2) {
            val z = event.calculateZoom()
            if (z != 1f) {
              zoomAccum *= z
              if (zoomAccum >= 1.14f) {
                zoomAccum = 1f
                onScaleFonts(+2)
              } else if (zoomAccum <= 0.88f) {
                zoomAccum = 1f
                onScaleFonts(-2)
              }
              event.changes.forEach { it.consume() }
            }
          }
        } while (event.changes.any { it.pressed })
      }
    }
  ) {
    val textWidthPx = remember(constraints.maxWidth, density) {
      (constraints.maxWidth - with(density) { 48.dp.roundToPx() }).coerceAtLeast(140)
    }
    val pageBodyHeightPx = remember(constraints.maxHeight, density, selectedAyahForAction != null) {
      val actionBarOffset = if (selectedAyahForAction != null) 72.dp else 0.dp
      (constraints.maxHeight - with(density) { (112.dp + actionBarOffset).roundToPx() }).coerceAtLeast(180)
    }
    val firstPageHeaderHeightPx = remember(surahNumber, hasBesmele, progress.arabicFontSizeSp, density) {
      val bannerPx = with(density) { 96.dp.roundToPx() }
      val besmelePx = if (hasBesmele) with(density) { 42.dp.roundToPx() } else 0
      bannerPx + besmelePx
    }

    val pages: List<QuranReflowPage> = remember(
      ayahs,
      pageBodyHeightPx,
      textWidthPx,
      firstPageHeaderHeightPx,
      progress.arabicFontSizeSp,
      progress.mealFontSizeSp,
      progress.showArabic,
      progress.showTranslation,
      language,
    ) {
      val arabicStyle = TextStyle(
        fontSize = progress.arabicFontSizeSp.sp,
        lineHeight = (progress.arabicFontSizeSp * 1.82f).sp,
      )
      val mealStyle = TextStyle(
        fontSize = progress.mealFontSizeSp.sp,
        lineHeight = (progress.mealFontSizeSp * 1.58f).sp,
      )
      val dividerBufferPx = if (progress.showArabic && progress.showTranslation) {
        with(density) { 28.dp.roundToPx() }
      } else 0
      val safeHeightPx = (pageBodyHeightPx - dividerBufferPx).coerceAtLeast(140)

      QuranPaginator.paginate(
        ayahs = ayahs,
        viewportHeightPx = safeHeightPx,
        firstPageHeaderHeightPx = firstPageHeaderHeightPx,
        itemSpacingPx = 0,
      ) { ayah ->
        var total = 0
        if (progress.showArabic && ayah.arabicText.isNotBlank()) {
          val arSample = "${ayah.arabicText} \uFD3F${toArabicIndicDigits(ayah.numberInSurah)}\uFD3E "
          val measuredAr = textMeasurer.measure(
            text = arSample,
            style = arabicStyle,
            constraints = Constraints(maxWidth = textWidthPx),
          ).size.height
          // Flowing inline Arabic shares lines tightly across adjacent ayahs
          total += (measuredAr * 0.86f).toInt().coerceAtLeast(with(density) { 28.dp.roundToPx() })
        }
        if (progress.showTranslation) {
          val mealText = ayah.translation(language).ifBlank {
            ayah.translationEn.ifBlank { ayah.translationTr }
          }
          if (mealText.isNotBlank()) {
            val mealSample = "${ayah.numberInSurah}. $mealText "
            val measuredMeal = textMeasurer.measure(
              text = mealSample,
              style = mealStyle,
              constraints = Constraints(maxWidth = textWidthPx),
            ).size.height
            total += (measuredMeal * 0.88f).toInt().coerceAtLeast(with(density) { 20.dp.roundToPx() })
          }
        }
        total.coerceAtLeast(with(density) { 24.dp.roundToPx() })
      }
    }

    val pagerState = rememberPagerState(
      initialPage = 0,
      pageCount = { pages.size.coerceAtLeast(1) },
    )

    LaunchedEffect(pages, jumpToken, surahNumber) {
      if (pages.isNotEmpty()) {
        val targetPage = QuranPaginator.findPageForAyah(pages, anchoredAyahNumber)
          .coerceIn(0, pages.lastIndex)
        if (pagerState.currentPage != targetPage) {
          pagerState.scrollToPage(targetPage)
        }
      }
    }

    LaunchedEffect(pagerState.settledPage) {
      val pageAyahs = pages.getOrNull(pagerState.settledPage)?.ayahs.orEmpty()
      if (pageAyahs.isNotEmpty() && pageAyahs.none { it.numberInSurah == anchoredAyahNumber }) {
        onAnchoredAyahChanged(pageAyahs.first().numberInSurah)
      }
    }

    Column(modifier = Modifier.fillMaxSize()) {
      HorizontalPager(
        state = pagerState,
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .testTag("quran_reflow_pager"),
      ) { pageIdx ->
        val page = pages.getOrNull(pageIdx)
        val pageAyahs = page?.ayahs.orEmpty()
        val firstAyah = pageAyahs.firstOrNull()
        val lastAyah = pageAyahs.lastOrNull()
        val isPageStartLastRead = firstAyah != null &&
          progress.lastSurahNumber == surahNumber &&
          pageAyahs.any { it.numberInSurah == progress.lastAyahNumber }

        // Mushaf Book Page Surface with ornate double border feel
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = Color(0xFF0D1D36),
          border = BorderStroke(1.5.dp, AmberGold.copy(alpha = 0.34f)),
          modifier = Modifier.fillMaxSize(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(horizontal = 14.dp, vertical = 10.dp),
          ) {
            // Ornate Book Header Strip
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = buildString {
                  if (firstAyah != null && lastAyah != null) {
                    append("${language.pick("Ayet", "Ayah")} ${firstAyah.numberInSurah}–${lastAyah.numberInSurah}")
                    append(" • ${language.pick("Cüz", "Juz")} ${firstAyah.juz}")
                  }
                },
                style = MaterialTheme.typography.labelSmall,
                color = AmberGold,
                fontWeight = FontWeight.Bold,
              )

              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = "${language.pick("Sayfa", "Page")} ${pageIdx + 1}/${pages.size}",
                  style = MaterialTheme.typography.labelSmall,
                  color = SlateMist,
                )
                if (firstAyah != null) {
                  IconButton(
                    onClick = {
                      onMarkLastRead(surahNumber, firstAyah.numberInSurah, firstAyah.juz, firstAyah.page)
                    },
                    modifier = Modifier.testTag("quran_page_mark_last_read_${pageIdx + 1}"),
                  ) {
                    Icon(
                      imageVector = if (isPageStartLastRead) Icons.Rounded.Flag else Icons.Rounded.OutlinedFlag,
                      contentDescription = language.pick("Bu sayfayı son kalınan yer yap", "Mark page as last read"),
                      tint = if (isPageStartLastRead) EmeraldMint else SlateMist,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }

            HorizontalDivider(color = AmberGold.copy(alpha = 0.20f))
            Spacer(modifier = Modifier.height(8.dp))

            // Book Body: Flowing Arabic Mushaf + Flowing Meal Prose
            Column(
              modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            ) {
              if (page?.isFirstPageOfSurah == true) {
                SurahBannerHeader(
                  surahMeta = surahMeta,
                  language = language,
                )
                if (hasBesmele) {
                  Spacer(modifier = Modifier.height(8.dp))
                  Text(
                    text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                    fontSize = (progress.arabicFontSizeSp - 2).coerceAtLeast(18).sp,
                    color = AmberGold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                  )
                }
                Spacer(modifier = Modifier.height(10.dp))
              }

              if (progress.showArabic && pageAyahs.isNotEmpty()) {
                val arabicBookText = buildArabicMushafAnnotatedString(
                  ayahs = pageAyahs,
                  surahNumber = surahNumber,
                  progress = progress,
                  selectedAyah = selectedAyahForAction,
                  onAyahClick = { clicked ->
                    selectedAyahForAction = if (selectedAyahForAction?.numberInSurah == clicked.numberInSurah) {
                      null
                    } else {
                      clicked
                    }
                  },
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                  Text(
                    text = arabicBookText,
                    fontSize = progress.arabicFontSizeSp.sp,
                    lineHeight = (progress.arabicFontSizeSp * 1.82f).sp,
                    color = StarlightWhite,
                    textAlign = TextAlign.Justify,
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("quran_mushaf_arabic_block"),
                  )
                }
              }

              if (progress.showArabic && progress.showTranslation && pageAyahs.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = AmberGold.copy(alpha = 0.28f),
                  )
                  Text(
                    text = language.pick("  MEAL  ", "  TRANSLATION  "),
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberGold,
                    fontWeight = FontWeight.Bold,
                  )
                  HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = AmberGold.copy(alpha = 0.28f),
                  )
                }
                Spacer(modifier = Modifier.height(12.dp))
              }

              if (progress.showTranslation && pageAyahs.isNotEmpty()) {
                val mealBookText = buildMealBookAnnotatedString(
                  ayahs = pageAyahs,
                  surahNumber = surahNumber,
                  progress = progress,
                  language = language,
                  selectedAyah = selectedAyahForAction,
                  onAyahClick = { clicked ->
                    selectedAyahForAction = if (selectedAyahForAction?.numberInSurah == clicked.numberInSurah) {
                      null
                    } else {
                      clicked
                    }
                  },
                )
                Text(
                  text = mealBookText,
                  fontSize = progress.mealFontSizeSp.sp,
                  lineHeight = (progress.mealFontSizeSp * 1.58f).sp,
                  color = Color(0xFFE2ECFC),
                  textAlign = TextAlign.Justify,
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quran_mushaf_meal_block"),
                )
              }
            }
          }
        }
      }

      // Contextual Ayah Action Strip when user taps any verse inside the book page
      selectedAyahForAction?.let { activeAyah ->
        Spacer(modifier = Modifier.height(6.dp))
        val isLastRead = progress.lastSurahNumber == surahNumber &&
          progress.lastAyahNumber == activeAyah.numberInSurah
        val isBookmarked = progress.bookmarks.any {
          it.surahNumber == surahNumber && it.ayahNumber == activeAyah.numberInSurah
        }
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = CelestialCardElevated,
          border = BorderStroke(1.dp, EmeraldMint.copy(alpha = 0.40f)),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("quran_selected_ayah_bar"),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "${language.pick("Ayet", "Ayah")} ${activeAyah.numberInSurah}",
              style = MaterialTheme.typography.labelLarge,
              color = EmeraldMint,
              fontWeight = FontWeight.Bold,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = {
                  onMarkLastRead(surahNumber, activeAyah.numberInSurah, activeAyah.juz, activeAyah.page)
                },
              ) {
                Icon(
                  imageVector = if (isLastRead) Icons.Rounded.Flag else Icons.Rounded.OutlinedFlag,
                  contentDescription = language.pick("Son kalınan yer", "Mark last read"),
                  tint = if (isLastRead) EmeraldMint else StarlightWhite,
                )
              }
              IconButton(
                onClick = {
                  val excerpt = activeAyah.translation(language).ifBlank { activeAyah.arabicText }
                  onToggleBookmark(surahNumber, activeAyah.numberInSurah, excerpt)
                },
              ) {
                Icon(
                  imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                  contentDescription = language.pick("Yer imi", "Bookmark"),
                  tint = if (isBookmarked) AmberGold else StarlightWhite,
                )
              }
              IconButton(
                onClick = {
                  val meal = activeAyah.translation(language)
                  val prefix = surahMeta?.let {
                    "${it.name(language)}, ${language.pick("${activeAyah.numberInSurah}. ayet", "ayah ${activeAyah.numberInSurah}")}. "
                  }.orEmpty()
                  if (meal.isNotBlank()) onSpeakText("$prefix$meal")
                },
              ) {
                Icon(
                  imageVector = Icons.Rounded.VolumeUp,
                  contentDescription = language.pick("Sesli oku", "Read aloud"),
                  tint = SkyCyan,
                )
              }
              IconButton(onClick = { selectedAyahForAction = null }) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = language.pick("Kapat", "Close"),
                  tint = SlateMist,
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      // Bottom Page Turn Controls
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = CelestialCard.copy(alpha = 0.80f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          val canGoPrevPage = pagerState.currentPage > 0
          val canGoPrevSurah = !canGoPrevPage && surahNumber > 1
          FilledTonalButton(
            onClick = {
              if (canGoPrevPage) {
                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
              } else if (canGoPrevSurah) {
                onSelectSurah(surahNumber - 1, 1)
              }
            },
            enabled = canGoPrevPage || canGoPrevSurah,
            colors = ButtonDefaults.filledTonalButtonColors(
              containerColor = Color.White.copy(alpha = 0.08f),
              contentColor = StarlightWhite,
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("quran_prev_page_button"),
          ) {
            Icon(Icons.Rounded.ChevronLeft, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(2.dp))
            Text(
              text = if (canGoPrevSurah) language.pick("Önceki Sure", "Prev Surah") else language.pick("Önceki", "Prev"),
              fontSize = 12.sp,
            )
          }

          Text(
            text = "${language.pick("Sayfa", "Page")} ${pagerState.currentPage + 1} / ${pages.size.coerceAtLeast(1)}",
            style = MaterialTheme.typography.labelLarge,
            color = EmeraldMint,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.testTag("quran_page_indicator_text"),
          )

          val canGoNextPage = pagerState.currentPage < pages.lastIndex
          val canGoNextSurah = !canGoNextPage && surahNumber < 114
          FilledTonalButton(
            onClick = {
              if (canGoNextPage) {
                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
              } else if (canGoNextSurah) {
                onSelectSurah(surahNumber + 1, 1)
              }
            },
            enabled = canGoNextPage || canGoNextSurah,
            colors = ButtonDefaults.filledTonalButtonColors(
              containerColor = EmeraldMint.copy(alpha = 0.20f),
              contentColor = EmeraldMint,
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("quran_next_page_button"),
          ) {
            Text(
              text = if (canGoNextSurah) language.pick("Sonraki Sure", "Next Surah") else language.pick("Sonraki", "Next"),
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.width(2.dp))
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp))
          }
        }
      }
    }
  }
}

private fun buildArabicMushafAnnotatedString(
  ayahs: List<QuranAyah>,
  surahNumber: Int,
  progress: QuranReadingProgress,
  selectedAyah: QuranAyah?,
  onAyahClick: (QuranAyah) -> Unit,
): AnnotatedString = buildAnnotatedString {
  ayahs.forEachIndexed { index, ayah ->
    val isLastRead = progress.lastSurahNumber == surahNumber &&
      progress.lastAyahNumber == ayah.numberInSurah
    val isSelected = selectedAyah?.numberInSurah == ayah.numberInSurah
    val isBookmarked = progress.bookmarks.any {
      it.surahNumber == surahNumber && it.ayahNumber == ayah.numberInSurah
    }

    val bg = when {
      isSelected -> SkyCyan.copy(alpha = 0.22f)
      isLastRead -> EmeraldMint.copy(alpha = 0.18f)
      isBookmarked -> AmberGold.copy(alpha = 0.14f)
      else -> Color.Transparent
    }

    withLink(
      LinkAnnotation.Clickable(
        tag = "ar_${ayah.numberInSurah}",
        linkInteractionListener = { onAyahClick(ayah) },
      )
    ) {
      withStyle(SpanStyle(color = StarlightWhite, background = bg)) {
        append(ayah.arabicText)
      }
      withStyle(
        SpanStyle(
          color = if (isLastRead) EmeraldMint else AmberGold,
          fontWeight = FontWeight.Bold,
          background = bg,
        )
      ) {
        append(" \uFD3F${toArabicIndicDigits(ayah.numberInSurah)}\uFD3E")
      }
    }
    if (index != ayahs.lastIndex) {
      append(" ")
    }
  }
}

private fun buildMealBookAnnotatedString(
  ayahs: List<QuranAyah>,
  surahNumber: Int,
  progress: QuranReadingProgress,
  language: AppLanguage,
  selectedAyah: QuranAyah?,
  onAyahClick: (QuranAyah) -> Unit,
): AnnotatedString = buildAnnotatedString {
  ayahs.forEachIndexed { index, ayah ->
    val mealText = ayah.translation(language).ifBlank {
      ayah.translationEn.ifBlank { ayah.translationTr }
    }
    if (mealText.isNotBlank()) {
      val isLastRead = progress.lastSurahNumber == surahNumber &&
        progress.lastAyahNumber == ayah.numberInSurah
      val isSelected = selectedAyah?.numberInSurah == ayah.numberInSurah
      val isBookmarked = progress.bookmarks.any {
        it.surahNumber == surahNumber && it.ayahNumber == ayah.numberInSurah
      }
      val bg = when {
        isSelected -> SkyCyan.copy(alpha = 0.22f)
        isLastRead -> EmeraldMint.copy(alpha = 0.18f)
        isBookmarked -> AmberGold.copy(alpha = 0.14f)
        else -> Color.Transparent
      }

      withLink(
        LinkAnnotation.Clickable(
          tag = "meal_${ayah.numberInSurah}",
          linkInteractionListener = { onAyahClick(ayah) },
        )
      ) {
        withStyle(
          SpanStyle(
            color = if (isLastRead) EmeraldMint else AmberGold,
            fontWeight = FontWeight.Bold,
            background = bg,
          )
        ) {
          append("${ayah.numberInSurah}. ")
        }
        withStyle(
          SpanStyle(
            color = Color(0xFFE2ECFC),
            background = bg,
          )
        ) {
          append(mealText)
        }
      }
      if (index != ayahs.lastIndex) {
        append(" ")
      }
    }
  }
}

private fun toArabicIndicDigits(number: Int): String {
  val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
  return number.toString().map { ch ->
    val d = ch - '0'
    if (d in 0..9) digits[d] else ch
  }.joinToString("")
}

@Composable
private fun QuranScrollListReader(
  surahNumber: Int,
  surahMeta: QuranSurahMeta?,
  ayahs: List<QuranAyah>,
  progress: QuranReadingProgress,
  language: AppLanguage,
  anchoredAyahNumber: Int,
  jumpToken: Int,
  onMarkLastRead: (Int, Int, Int, Int) -> Unit,
  onToggleBookmark: (Int, Int, String) -> Unit,
  onSpeakText: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val listState = rememberLazyListState()
  val hasBesmele = surahNumber != 1 && surahNumber != 9

  LaunchedEffect(jumpToken, ayahs.size) {
    if (ayahs.isNotEmpty() && anchoredAyahNumber > 1) {
      val idx = ayahs.indexOfFirst { it.numberInSurah == anchoredAyahNumber }
      if (idx >= 0) {
        val targetIndex = idx + if (hasBesmele) 2 else 1
        listState.scrollToItem(targetIndex.coerceAtMost(ayahs.size))
      }
    } else if (ayahs.isNotEmpty() && jumpToken > 0) {
      listState.scrollToItem(0)
    }
  }

  LazyColumn(
    state = listState,
    contentPadding = PaddingValues(bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    modifier = modifier.testTag("quran_ayah_list"),
  ) {
    item(key = "surah_header_$surahNumber") {
      SurahBannerHeader(surahMeta = surahMeta, language = language)
    }

    if (hasBesmele) {
      item(key = "besmele_$surahNumber") {
        Text(
          text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
          fontSize = (progress.arabicFontSizeSp - 2).coerceAtLeast(18).sp,
          color = AmberGold,
          textAlign = TextAlign.Center,
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        )
      }
    }

    items(ayahs, key = { "${surahNumber}_${it.numberInSurah}" }) { ayah ->
      val isLastRead = progress.lastSurahNumber == surahNumber &&
        progress.lastAyahNumber == ayah.numberInSurah
      val isBookmarked = progress.bookmarks.any {
        it.surahNumber == surahNumber && it.ayahNumber == ayah.numberInSurah
      }
      QuranAyahCard(
        ayah = ayah,
        language = language,
        arabicFontSizeSp = progress.arabicFontSizeSp,
        mealFontSizeSp = progress.mealFontSizeSp,
        showArabic = progress.showArabic,
        showTranslation = progress.showTranslation,
        isLastRead = isLastRead,
        isBookmarked = isBookmarked,
        onMarkLastRead = {
          onMarkLastRead(surahNumber, ayah.numberInSurah, ayah.juz, ayah.page)
        },
        onToggleBookmark = {
          val excerpt = ayah.translation(language).ifBlank { ayah.arabicText }
          onToggleBookmark(surahNumber, ayah.numberInSurah, excerpt)
        },
        onSpeakAyah = {
          val meal = ayah.translation(language)
          val prefix = surahMeta?.let {
            "${it.name(language)}, ${language.pick("${ayah.numberInSurah}. ayet", "ayah ${ayah.numberInSurah}")}. "
          }.orEmpty()
          if (meal.isNotBlank()) onSpeakText("$prefix$meal")
        },
      )
    }
  }
}

@Composable
private fun SurahBannerHeader(
  surahMeta: QuranSurahMeta?,
  language: AppLanguage,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = AmberGold.copy(alpha = 0.10f),
    border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.35f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      if (surahMeta != null) {
        Text(
          text = surahMeta.arabicName,
          fontSize = 24.sp,
          color = AmberGold,
          fontWeight = FontWeight.Bold,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "${surahMeta.name(language)} (${surahMeta.meaning(language)})",
          style = MaterialTheme.typography.titleSmall,
          color = StarlightWhite,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "${surahMeta.revelationType.label(language)} • ${surahMeta.ayahCount} ${language.pick("Ayet", "Ayahs")} • ${language.pick("Cüz", "Juz")} ${surahMeta.startJuz}",
          style = MaterialTheme.typography.labelSmall,
          color = SlateMist,
        )
      }
    }
  }
}

@Composable
private fun QuranReaderSettingsBar(
  progress: QuranReadingProgress,
  onUpdateReaderSettings: (Int?, Int?, Boolean?, Boolean?, Boolean?) -> Unit,
) {
  val lang = LocalAppLanguage.current
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = CelestialCardElevated.copy(alpha = 0.92f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("quran_settings_bar"),
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = progress.showArabic,
          onClick = {
            if (progress.showTranslation || !progress.showArabic) {
              onUpdateReaderSettings(null, null, null, !progress.showArabic, null)
            }
          },
          label = { Text(lang.pick("Arapça Metin", "Arabic Text")) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = EmeraldMint,
            selectedLabelColor = MidnightSapphire,
            containerColor = Color.White.copy(alpha = 0.08f),
            labelColor = StarlightWhite,
          ),
          modifier = Modifier.minimumInteractiveComponentSize(),
        )
        FilterChip(
          selected = progress.showTranslation,
          onClick = {
            if (progress.showArabic || !progress.showTranslation) {
              onUpdateReaderSettings(null, null, null, null, !progress.showTranslation)
            }
          },
          label = { Text(lang.pick("Meal / Çeviri", "Translation")) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = SkyCyan,
            selectedLabelColor = MidnightSapphire,
            containerColor = Color.White.copy(alpha = 0.08f),
            labelColor = StarlightWhite,
          ),
          modifier = Modifier.minimumInteractiveComponentSize(),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = lang.pick("Arapça", "Arabic"),
            style = MaterialTheme.typography.labelMedium,
            color = SlateMist,
          )
          IconButton(
            onClick = { onUpdateReaderSettings((progress.arabicFontSizeSp - 2).coerceAtLeast(18), null, null, null, null) },
          ) {
            Icon(Icons.Rounded.Remove, contentDescription = lang.pick("Arapça küçült", "Decrease Arabic"), tint = StarlightWhite)
          }
          Text(
            text = "${progress.arabicFontSizeSp}",
            style = MaterialTheme.typography.labelMedium,
            color = AmberGold,
            fontWeight = FontWeight.Bold,
          )
          IconButton(
            onClick = { onUpdateReaderSettings((progress.arabicFontSizeSp + 2).coerceAtMost(40), null, null, null, null) },
          ) {
            Icon(Icons.Rounded.Add, contentDescription = lang.pick("Arapça büyüt", "Increase Arabic"), tint = StarlightWhite)
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = lang.pick("Meal", "Meal"),
            style = MaterialTheme.typography.labelMedium,
            color = SlateMist,
          )
          IconButton(
            onClick = { onUpdateReaderSettings(null, (progress.mealFontSizeSp - 1).coerceAtLeast(12), null, null, null) },
          ) {
            Icon(Icons.Rounded.Remove, contentDescription = lang.pick("Meali küçült", "Decrease translation"), tint = StarlightWhite)
          }
          Text(
            text = "${progress.mealFontSizeSp}",
            style = MaterialTheme.typography.labelMedium,
            color = SkyCyan,
            fontWeight = FontWeight.Bold,
          )
          IconButton(
            onClick = { onUpdateReaderSettings(null, (progress.mealFontSizeSp + 1).coerceAtMost(24), null, null, null) },
          ) {
            Icon(Icons.Rounded.Add, contentDescription = lang.pick("Meali büyüt", "Increase translation"), tint = StarlightWhite)
          }
        }
      }
    }
  }
}

@Composable
private fun QuranAyahCard(
  ayah: QuranAyah,
  language: AppLanguage,
  arabicFontSizeSp: Int,
  mealFontSizeSp: Int,
  showArabic: Boolean,
  showTranslation: Boolean,
  isLastRead: Boolean,
  isBookmarked: Boolean,
  onMarkLastRead: () -> Unit,
  onToggleBookmark: () -> Unit,
  onSpeakAyah: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = if (isLastRead) {
      EmeraldMint.copy(alpha = 0.14f)
    } else {
      Color.White.copy(alpha = 0.04f)
    },
    border = BorderStroke(
      width = if (isLastRead) 1.5.dp else 1.dp,
      color = if (isLastRead) EmeraldMint.copy(alpha = 0.60f) else Color.White.copy(alpha = 0.08f),
    ),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("quran_ayah_card_${ayah.numberInSurah}"),
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Surface(
            shape = CircleShape,
            color = if (isLastRead) EmeraldMint else AmberGold.copy(alpha = 0.18f),
          ) {
            Text(
              text = "${ayah.numberInSurah}",
              style = MaterialTheme.typography.labelMedium,
              color = if (isLastRead) MidnightSapphire else AmberGold,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "${language.pick("Cüz", "Juz")} ${ayah.juz} • ${language.pick("S.", "P.")} ${ayah.page}",
            style = MaterialTheme.typography.labelSmall,
            color = SlateMist,
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onMarkLastRead,
            modifier = Modifier.testTag("quran_mark_last_read_${ayah.numberInSurah}"),
          ) {
            Icon(
              imageVector = if (isLastRead) Icons.Rounded.Flag else Icons.Rounded.OutlinedFlag,
              contentDescription = language.pick("Son kalınan yer olarak işaretle", "Mark as last read"),
              tint = if (isLastRead) EmeraldMint else SlateMist,
              modifier = Modifier.size(20.dp),
            )
          }
          IconButton(
            onClick = onToggleBookmark,
            modifier = Modifier.testTag("quran_bookmark_ayah_${ayah.numberInSurah}"),
          ) {
            Icon(
              imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
              contentDescription = language.pick("Yer imine ekle/çıkar", "Toggle bookmark"),
              tint = if (isBookmarked) AmberGold else SlateMist,
              modifier = Modifier.size(20.dp),
            )
          }
          IconButton(
            onClick = onSpeakAyah,
            modifier = Modifier.testTag("quran_speak_ayah_${ayah.numberInSurah}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.VolumeUp,
              contentDescription = language.pick("Meali sesli oku", "Read translation aloud"),
              tint = SkyCyan,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      if (showArabic && ayah.arabicText.isNotBlank()) {
        Spacer(modifier = Modifier.height(6.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          Text(
            text = ayah.arabicText,
            fontSize = arabicFontSizeSp.sp,
            lineHeight = (arabicFontSizeSp * 1.72f).sp,
            color = StarlightWhite,
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }

      if (showTranslation) {
        val mealText = ayah.translation(language).ifBlank {
          ayah.translationEn.ifBlank { ayah.translationTr }
        }
        if (mealText.isNotBlank()) {
          if (showArabic) {
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
            Spacer(modifier = Modifier.height(8.dp))
          } else {
            Spacer(modifier = Modifier.height(4.dp))
          }
          Text(
            text = mealText,
            style = MaterialTheme.typography.bodyMedium,
            fontSize = mealFontSizeSp.sp,
            lineHeight = (mealFontSizeSp * 1.48f).sp,
            color = Color(0xFFDCE7FA),
          )
        }
      }
    }
  }
}
