package com.example.data

import com.squareup.moshi.JsonClass
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST

interface OverpassMosqueApi {
  @FormUrlEncoded
  @POST("api/interpreter")
  suspend fun findNearbyMosques(
    @Field("data") query: String,
  ): OverpassResponseDto
}

@JsonClass(generateAdapter = true)
data class OverpassResponseDto(
  val elements: List<OverpassElementDto>? = null,
)

@JsonClass(generateAdapter = true)
data class OverpassElementDto(
  val type: String? = null,
  val id: Long? = null,
  val lat: Double? = null,
  val lon: Double? = null,
  val center: OverpassCenterDto? = null,
  val tags: Map<String, String>? = null,
)

@JsonClass(generateAdapter = true)
data class OverpassCenterDto(
  val lat: Double,
  val lon: Double,
)
