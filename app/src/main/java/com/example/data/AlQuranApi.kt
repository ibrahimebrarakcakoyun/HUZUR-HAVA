package com.example.data

import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path

interface AlQuranApi {
  @GET("v1/surah/{surahNumber}/editions/quran-uthmani,tr.diyanet,en.sahih")
  suspend fun getSurahWithTranslations(
    @Path("surahNumber") surahNumber: Int,
  ): AlQuranEditionsResponse
}

@JsonClass(generateAdapter = true)
data class AlQuranEditionsResponse(
  val code: Int = 200,
  val status: String = "",
  val data: List<AlQuranSurahEditionDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class AlQuranSurahEditionDto(
  val number: Int = 1,
  val name: String = "",
  val englishName: String = "",
  val englishNameTranslation: String = "",
  val revelationType: String = "",
  val numberOfAyahs: Int = 0,
  val ayahs: List<AlQuranAyahDto> = emptyList(),
  val edition: AlQuranEditionMetaDto? = null,
)

@JsonClass(generateAdapter = true)
data class AlQuranAyahDto(
  val number: Int = 0,
  val text: String = "",
  val numberInSurah: Int = 1,
  val juz: Int = 1,
  val page: Int = 1,
)

@JsonClass(generateAdapter = true)
data class AlQuranEditionMetaDto(
  val identifier: String = "",
  val language: String = "",
  val name: String = "",
)
