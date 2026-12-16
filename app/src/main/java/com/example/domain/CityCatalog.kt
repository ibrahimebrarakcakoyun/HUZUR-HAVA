package com.example.domain

import com.example.model.CitySearchResult
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object CityCatalog {
  private val MAJOR_CITIES: List<CitySearchResult> = listOf(
    CitySearchResult("İstanbul", "Türkiye", "İstanbul", 41.0082, 28.9784),
    CitySearchResult("Ankara", "Türkiye", "Ankara", 39.9334, 32.8597),
    CitySearchResult("İzmir", "Türkiye", "İzmir", 38.4237, 27.1428),
    CitySearchResult("Bursa", "Türkiye", "Bursa", 40.1885, 29.0610),
    CitySearchResult("Antalya", "Türkiye", "Antalya", 36.8969, 30.7133),
    CitySearchResult("Adana", "Türkiye", "Adana", 37.0000, 35.3213),
    CitySearchResult("Konya", "Türkiye", "Konya", 37.8746, 32.4932),
    CitySearchResult("Gaziantep", "Türkiye", "Gaziantep", 37.0662, 37.3833),
    CitySearchResult("Şanlıurfa", "Türkiye", "Şanlıurfa", 37.1674, 38.7955),
    CitySearchResult("Kocaeli", "Türkiye", "Kocaeli", 40.7654, 29.9408),
    CitySearchResult("Mersin", "Türkiye", "Mersin", 36.8121, 34.6415),
    CitySearchResult("Diyarbakır", "Türkiye", "Diyarbakır", 37.9144, 40.2306),
    CitySearchResult("Hatay", "Türkiye", "Hatay", 36.2023, 36.1613),
    CitySearchResult("Manisa", "Türkiye", "Manisa", 38.6191, 27.4289),
    CitySearchResult("Kayseri", "Türkiye", "Kayseri", 38.7312, 35.4787),
    CitySearchResult("Samsun", "Türkiye", "Samsun", 41.2867, 36.3300),
    CitySearchResult("Balıkesir", "Türkiye", "Balıkesir", 39.6484, 27.8826),
    CitySearchResult("Kahramanmaraş", "Türkiye", "Kahramanmaraş", 37.5858, 36.9371),
    CitySearchResult("Van", "Türkiye", "Van", 38.4891, 43.4089),
    CitySearchResult("Aydın", "Türkiye", "Aydın", 37.8560, 27.8416),
    CitySearchResult("Denizli", "Türkiye", "Denizli", 37.7765, 29.0864),
    CitySearchResult("Sakarya", "Türkiye", "Sakarya", 40.7569, 30.3783),
    CitySearchResult("Tekirdağ", "Türkiye", "Tekirdağ", 40.9833, 27.5167),
    CitySearchResult("Muğla", "Türkiye", "Muğla", 37.2153, 28.3636),
    CitySearchResult("Eskişehir", "Türkiye", "Eskişehir", 39.7767, 30.5206),
    CitySearchResult("Trabzon", "Türkiye", "Trabzon", 41.0027, 39.7168),
    CitySearchResult("Malatya", "Türkiye", "Malatya", 38.3552, 38.3095),
    CitySearchResult("Erzurum", "Türkiye", "Erzurum", 39.9043, 41.2679),
    CitySearchResult("Ordu", "Türkiye", "Ordu", 40.9839, 37.8764),
    CitySearchResult("Afyonkarahisar", "Türkiye", "Afyonkarahisar", 38.7507, 30.5567),
    CitySearchResult("Sivas", "Türkiye", "Sivas", 39.7477, 37.0179),
    CitySearchResult("Tokat", "Türkiye", "Tokat", 40.3167, 36.5500),
    CitySearchResult("Zonguldak", "Türkiye", "Zonguldak", 41.4564, 31.7987),
    CitySearchResult("Elazığ", "Türkiye", "Elazığ", 38.6810, 39.2264),
    CitySearchResult("Çanakkale", "Türkiye", "Çanakkale", 40.1553, 26.4142),
    CitySearchResult("Edirne", "Türkiye", "Edirne", 41.6771, 26.5557),
    CitySearchResult("Isparta", "Türkiye", "Isparta", 37.7648, 30.5566),
    CitySearchResult("Kütahya", "Türkiye", "Kütahya", 39.4167, 29.9833),
    CitySearchResult("Çorum", "Türkiye", "Çorum", 40.5506, 34.9556),
    CitySearchResult("Düzce", "Türkiye", "Düzce", 40.8438, 31.1565),
    CitySearchResult("Rize", "Türkiye", "Rize", 41.0201, 40.5234),
    CitySearchResult("Mekke", "Suudi Arabistan", "Makkah", 21.3891, 39.8579),
    CitySearchResult("Medine", "Suudi Arabistan", "Madinah", 24.5247, 39.5692),
    CitySearchResult("Berlin", "Almanya", "Berlin", 52.5200, 13.4050),
    CitySearchResult("Londra", "Birleşik Krallık", "England", 51.5074, -0.1278),
  )

  fun normalizeTurkishAscii(input: String): String =
    input.lowercase(Locale("tr", "TR"))
      .replace('ç', 'c')
      .replace('ğ', 'g')
      .replace('ı', 'i')
      .replace('İ', 'i')
      .replace('ö', 'o')
      .replace('ş', 's')
      .replace('ü', 'u')
      .trim()

  fun searchFallback(query: String, limit: Int = 8): List<CitySearchResult> {
    val norm = normalizeTurkishAscii(query)
    if (norm.length < 2) return emptyList()
    return MAJOR_CITIES.filter { city ->
      normalizeTurkishAscii(city.name).contains(norm) ||
        normalizeTurkishAscii(city.country).contains(norm)
    }.take(limit)
  }

  fun nearestCity(latitude: Double, longitude: Double, maxDistanceKm: Double = 45.0): CitySearchResult? {
    var best: CitySearchResult? = null
    var bestKm = Double.MAX_VALUE
    for (city in MAJOR_CITIES) {
      val d = distanceKm(latitude, longitude, city.latitude, city.longitude)
      if (d < bestKm) {
        bestKm = d
        best = city
      }
    }
    return if (best != null && bestKm <= maxDistanceKm) best else null
  }

  fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) +
      cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    return 2.0 * r * atan2(sqrt(a), sqrt(1.0 - a))
  }
}
