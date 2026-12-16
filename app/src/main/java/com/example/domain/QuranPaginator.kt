package com.example.domain

import com.example.model.QuranAyah

data class QuranReflowPage(
  val pageIndex: Int,
  val ayahs: List<QuranAyah>,
  val isFirstPageOfSurah: Boolean,
)

object QuranPaginator {

  fun paginate(
    ayahs: List<QuranAyah>,
    viewportHeightPx: Int,
    firstPageHeaderHeightPx: Int,
    itemSpacingPx: Int = 0,
    measureAyahHeightPx: (QuranAyah) -> Int,
  ): List<QuranReflowPage> {
    if (ayahs.isEmpty()) return emptyList()
    val safeViewport = viewportHeightPx.coerceAtLeast(160)
    val pages = mutableListOf<QuranReflowPage>()

    var currentAyahs = mutableListOf<QuranAyah>()
    var usedHeight = firstPageHeaderHeightPx.coerceAtMost((safeViewport * 0.55f).toInt())
    var isFirstPage = true

    ayahs.forEach { ayah ->
      val ayahHeight = measureAyahHeightPx(ayah).coerceAtLeast(1)
      val addedHeight = if (currentAyahs.isEmpty()) ayahHeight else ayahHeight + itemSpacingPx
      val canFit = (usedHeight + addedHeight) <= safeViewport
      if (canFit || currentAyahs.isEmpty()) {
        currentAyahs.add(ayah)
        usedHeight += addedHeight
      } else {
        pages.add(
          QuranReflowPage(
            pageIndex = pages.size,
            ayahs = currentAyahs,
            isFirstPageOfSurah = isFirstPage,
          )
        )
        isFirstPage = false
        currentAyahs = mutableListOf(ayah)
        usedHeight = ayahHeight
      }
    }

    if (currentAyahs.isNotEmpty()) {
      pages.add(
        QuranReflowPage(
          pageIndex = pages.size,
          ayahs = currentAyahs,
          isFirstPageOfSurah = isFirstPage,
        )
      )
    }

    return pages
  }

  fun findPageForAyah(pages: List<QuranReflowPage>, ayahNumber: Int): Int {
    val idx = pages.indexOfFirst { page ->
      page.ayahs.any { it.numberInSurah == ayahNumber }
    }
    return if (idx >= 0) idx else 0
  }
}
