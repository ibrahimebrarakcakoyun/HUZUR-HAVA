package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface AlAdhanApi {
  @GET("v1/timings/{timestamp}")
  suspend fun getTimings(
    @Path("timestamp") timestampSeconds: Long,
    @Query("latitude") latitude: Double,
    @Query("longitude") longitude: Double,
    @Query("method") method: Int = 13,
  ): AlAdhanResponse
}

@JsonClass(generateAdapter = true)
data class AlAdhanResponse(
  val code: Int = 200,
  val data: AlAdhanDataDto? = null,
)

@JsonClass(generateAdapter = true)
data class AlAdhanDataDto(
  val timings: AlAdhanTimingsDto? = null,
  val date: AlAdhanDateDto? = null,
  val meta: AlAdhanMetaDto? = null,
)

@JsonClass(generateAdapter = true)
data class AlAdhanMetaDto(
  val timezone: String? = null,
)

@JsonClass(generateAdapter = true)
data class AlAdhanTimingsDto(
  @Json(name = "Fajr") val fajr: String = "05:30",
  @Json(name = "Sunrise") val sunrise: String = "07:00",
  @Json(name = "Dhuhr") val dhuhr: String = "12:30",
  @Json(name = "Asr") val asr: String = "15:30",
  @Json(name = "Maghrib") val maghrib: String = "18:00",
  @Json(name = "Isha") val isha: String = "19:30",
)

@JsonClass(generateAdapter = true)
data class AlAdhanDateDto(
  val hijri: AlAdhanHijriDto? = null,
)

@JsonClass(generateAdapter = true)
data class AlAdhanHijriDto(
  val day: String = "",
  val year: String = "",
  val month: AlAdhanHijriMonthDto? = null,
)

@JsonClass(generateAdapter = true)
data class AlAdhanHijriMonthDto(
  val number: Int = 1,
  val en: String = "",
)
