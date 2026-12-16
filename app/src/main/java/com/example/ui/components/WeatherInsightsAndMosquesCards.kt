package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.LocalCarWash
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.DailyInsights
import com.example.domain.DaylightSummary
import com.example.domain.WeatherPracticalAdvice
import com.example.model.HourlyForecast
import com.example.model.LocationState
import com.example.model.NearbyMosque
import com.example.model.WeatherData
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CelestialCard
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.MidnightSapphire
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SlateMist
import com.example.ui.theme.StarlightWhite
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun FavoriteCitiesStrip(
  currentLocation: LocationState,
  savedLocations: List<LocationState>,
  onSelectLocation: (LocationState) -> Unit,
  onRemoveLocation: (LocationState) -> Unit,
  onToggleFavorite: () -> Unit,
  onAddCityClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val lang = LocalAppLanguage.current
  val isCurrentSaved = savedLocations.any {
    it.cityName.equals(currentLocation.cityName, ignoreCase = true) && it.isAutoGps == currentLocation.isAutoGps
  }

  Row(
    modifier = modifier.fillMaxWidth().padding(bottom = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    LazyRow(
      modifier = Modifier.weight(1f),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      contentPadding = PaddingValues(end = 6.dp),
    ) {
      items(
        items = savedLocations,
        key = { "${it.cityName}_${it.latitude}_${it.longitude}_${it.isAutoGps}" },
      ) { loc ->
        val selected = loc.cityName.equals(currentLocation.cityName, ignoreCase = true) &&
          loc.isAutoGps == currentLocation.isAutoGps
        val canRemove = savedLocations.size > 1 || !loc.isAutoGps
        Surface(
          shape = RoundedCornerShape(50),
          color = if (selected) AmberGold else CelestialCard.copy(alpha = 0.64f),
          border = BorderStroke(
            1.dp,
            if (selected) AmberGold else Color.White.copy(alpha = 0.14f),
          ),
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable { onSelectLocation(loc) }
            .testTag("saved_city_chip_${loc.cityName.lowercase()}"),
        ) {
          Row(
            modifier = Modifier.padding(
              start = 12.dp,
              end = if (canRemove) 8.dp else 12.dp,
              top = 7.dp,
              bottom = 7.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (loc.isAutoGps) {
              Icon(
                imageVector = Icons.Rounded.MyLocation,
                contentDescription = null,
                tint = if (selected) MidnightSapphire else SkyCyan,
                modifier = Modifier.size(13.dp),
              )
              Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
              text = loc.cityName,
              style = MaterialTheme.typography.labelLarge,
              color = if (selected) MidnightSapphire else StarlightWhite,
              maxLines = 1,
            )
            if (canRemove) {
              Spacer(modifier = Modifier.width(6.dp))
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = lang.pick("${loc.cityName} konumunu sil", "Delete ${loc.cityName}"),
                tint = if (selected) MidnightSapphire.copy(alpha = 0.80f) else SlateMist,
                modifier = Modifier
                  .size(16.dp)
                  .clip(RoundedCornerShape(50))
                  .clickable { onRemoveLocation(loc) }
                  .testTag("remove_city_chip_${loc.cityName.lowercase()}"),
              )
            }
          }
        }
      }

      item {
        Surface(
          shape = RoundedCornerShape(50),
          color = SkyCyan.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.35f)),
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onAddCityClick)
            .testTag("add_favorite_city_chip"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.AddLocationAlt,
              contentDescription = lang.pick("Şehir ekle", "Add city"),
              tint = SkyCyan,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = lang.pick("Şehir Ekle", "Add City"),
              style = MaterialTheme.typography.labelLarge,
              color = SkyCyan,
            )
          }
        }
      }
    }

    IconButton(
      onClick = onToggleFavorite,
      modifier = Modifier.size(38.dp).testTag("toggle_favorite_city_button"),
    ) {
      Icon(
        imageVector = if (isCurrentSaved) Icons.Rounded.Star else Icons.Rounded.StarOutline,
        contentDescription = if (isCurrentSaved) {
          lang.pick("Favorilerden çıkar", "Remove from favorites")
        } else {
          lang.pick("Favorilere ekle", "Add to favorites")
        },
        tint = if (isCurrentSaved) AmberGold else SlateMist,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

@Composable
fun DaylightAndInsightsCard(
  daylight: DaylightSummary?,
  advice: WeatherPracticalAdvice?,
  modifier: Modifier = Modifier,
) {
  if (daylight == null && advice == null) return
  val lang = LocalAppLanguage.current

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    color = CelestialCard.copy(alpha = 0.68f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      if (daylight != null) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = lang.pick("Gün Işığı & Pratik Tavsiyeler", "Daylight & Practical Tips"),
            style = MaterialTheme.typography.titleMedium,
            color = StarlightWhite,
          )
          Text(
            text = daylight.daylightDurationText,
            style = MaterialTheme.typography.labelMedium,
            color = AmberGold,
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Box(
          modifier = Modifier.fillMaxWidth().height(76.dp),
          contentAlignment = Alignment.BottomCenter,
        ) {
          Canvas(modifier = Modifier.fillMaxWidth().height(74.dp)) {
            val padX = 28.dp.toPx()
            val arcW = (size.width - padX * 2f).coerceAtLeast(40f)
            val arcH = (size.height - 14.dp.toPx()) * 2f
            val topLeft = Offset(padX, 10.dp.toPx())

            // Horizon line
            drawLine(
              color = Color.White.copy(alpha = 0.18f),
              start = Offset(padX - 10f, size.height - 4.dp.toPx()),
              end = Offset(size.width - padX + 10f, size.height - 4.dp.toPx()),
              strokeWidth = 2f,
            )

            // Dashed full arc
            drawArc(
              color = Color.White.copy(alpha = 0.20f),
              startAngle = 180f,
              sweepAngle = 180f,
              useCenter = false,
              topLeft = topLeft,
              size = Size(arcW, arcH),
              style = Stroke(
                width = 3.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                cap = StrokeCap.Round,
              ),
            )

            // Lit progress arc
            drawArc(
              color = AmberGold,
              startAngle = 180f,
              sweepAngle = 180f * daylight.progress,
              useCenter = false,
              topLeft = topLeft,
              size = Size(arcW, arcH),
              style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
            )

            // Sun position dot
            val theta = PI * (1.0 - daylight.progress)
            val rx = arcW / 2f
            val ry = arcH / 2f
            val cx = padX + rx
            val cy = 10.dp.toPx() + ry
            val sunX = (cx + cos(theta) * rx).toFloat()
            val sunY = (cy - sin(theta) * ry).toFloat()
            drawCircle(
              color = if (daylight.isDaylightNow) AmberGold.copy(alpha = 0.35f) else SkyCyan.copy(alpha = 0.25f),
              radius = 12.dp.toPx(),
              center = Offset(sunX, sunY),
            )
            drawCircle(
              color = if (daylight.isDaylightNow) AmberGold else SkyCyan,
              radius = 6.dp.toPx(),
              center = Offset(sunX, sunY),
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = lang.pick("Doğuş ${daylight.sunriseLabel}", "Sunrise ${daylight.sunriseLabel}"),
            style = MaterialTheme.typography.labelMedium,
            color = AmberGold,
          )
          Text(
            text = lang.pick("Batış ${daylight.sunsetLabel}", "Sunset ${daylight.sunsetLabel}"),
            style = MaterialTheme.typography.labelMedium,
            color = SkyCyan,
          )
        }
      }

      if (advice != null) {
        Spacer(modifier = Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          AdviceRow(icon = Icons.Rounded.WbSunny, label = lang.pick("UV İndeksi", "UV Index"), value = advice.uvLabel, tint = AmberGold)
          AdviceRow(icon = Icons.Rounded.Checkroom, label = lang.pick("Giyim", "Clothing"), value = advice.clothingTip, tint = SkyCyan)
          AdviceRow(icon = Icons.Rounded.Umbrella, label = lang.pick("Yağış", "Rain"), value = advice.umbrellaTip, tint = SkyCyan)
          AdviceRow(icon = Icons.Rounded.LocalCarWash, label = lang.pick("Araç & Plan", "Car & Plan"), value = advice.carWashTip, tint = EmeraldMint)
        }
      }
    }
  }
}

@Composable
private fun AdviceRow(
  icon: ImageVector,
  label: String,
  value: String,
  tint: Color,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = Color.White.copy(alpha = 0.05f),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = tint,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(10.dp))
      Column {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = tint,
        )
        Text(
          text = value,
          style = MaterialTheme.typography.bodyMedium,
          color = StarlightWhite,
        )
      }
    }
  }
}

@Composable
fun NearbyMosquesCard(
  location: LocationState,
  mosques: List<NearbyMosque>,
  isLoading: Boolean,
  onLoadMosques: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lang = LocalAppLanguage.current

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
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Mosque,
            contentDescription = lang.pick("Yakındaki Camiler", "Nearby Mosques"),
            tint = AmberGold,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = lang.pick("Yakındaki Camiler", "Nearby Mosques"),
            style = MaterialTheme.typography.titleMedium,
            color = StarlightWhite,
          )
        }
        IconButton(
          onClick = onLoadMosques,
          modifier = Modifier.testTag("refresh_mosques_button"),
        ) {
          if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = AmberGold)
          } else {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = lang.pick("Camileri tara", "Scan mosques"),
              tint = SkyCyan,
            )
          }
        }
      }

      if (mosques.isEmpty()) {
        Text(
          text = if (isLoading) {
            lang.pick(
              "${location.cityName} çevresindeki camiler taranıyor...",
              "Scanning mosques near ${location.cityName}...",
            )
          } else {
            lang.pick(
              "Konumunuz çevresindeki en yakın camileri bulmak için tarayın veya haritada açın.",
              "Scan to find the nearest mosques around your location or open them on maps.",
            )
          },
          style = MaterialTheme.typography.bodyMedium,
          color = SlateMist,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilledTonalButton(
            onClick = onLoadMosques,
            colors = ButtonDefaults.filledTonalButtonColors(
              containerColor = AmberGold,
              contentColor = MidnightSapphire,
            ),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("scan_mosques_button"),
          ) {
            Text(lang.pick("Camileri Bul", "Find Mosques"), fontWeight = FontWeight.Bold)
          }
          FilledTonalButton(
            onClick = {
              val query = lang.pick("cami", "mosque")
              val uri = Uri.parse("geo:${location.latitude},${location.longitude}?q=$query")
              val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
              runCatching { context.startActivity(intent) }
            },
            colors = ButtonDefaults.filledTonalButtonColors(
              containerColor = Color.White.copy(alpha = 0.10f),
              contentColor = StarlightWhite,
            ),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("open_mosque_map_button"),
          ) {
            Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(lang.pick("Haritada Aç", "Open on Map"))
          }
        }
      } else {
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          mosques.take(5).forEach { mosque ->
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = Color.White.copy(alpha = 0.05f),
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                  val label = Uri.encode(mosque.name)
                  val uri = Uri.parse("geo:${mosque.latitude},${mosque.longitude}?q=${mosque.latitude},${mosque.longitude}($label)")
                  val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                  runCatching { context.startActivity(intent) }
                },
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = mosque.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = StarlightWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = buildString {
                      append(DailyInsights.formatDistanceMeters(mosque.distanceMeters, lang))
                      if (!mosque.address.isNullOrBlank()) append(" • ${mosque.address}")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = SlateMist,
                  )
                }
                Icon(
                  imageVector = Icons.Rounded.Directions,
                  contentDescription = lang.pick("${mosque.name} yol tarifi", "Directions to ${mosque.name}"),
                  tint = AmberGold,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun AirQualityAndWindCard(
  weather: WeatherData,
  modifier: Modifier = Modifier,
) {
  val lang = LocalAppLanguage.current
  val aqi = weather.airQuality
  val aqiTint = when {
    aqi == null -> SkyCyan
    aqi.europeanAqi <= 40 -> EmeraldMint
    aqi.europeanAqi <= 60 -> AmberGold
    else -> CoralAlert
  }

  Surface(
    modifier = modifier.fillMaxWidth().testTag("aqi_wind_card"),
    shape = RoundedCornerShape(24.dp),
    color = CelestialCard.copy(alpha = 0.70f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
  ) {
    Row(
      modifier = Modifier.padding(18.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Air,
            contentDescription = lang.pick("Hava kalitesi ve rüzgar", "Air quality and wind"),
            tint = aqiTint,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = lang.pick("Hava Kalitesi & Rüzgar", "Air Quality & Wind"),
            style = MaterialTheme.typography.titleMedium,
            color = StarlightWhite,
          )
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (aqi != null) {
          Text(
            text = "AQI ${aqi.europeanAqi} • ${aqi.label(lang)}",
            style = MaterialTheme.typography.titleLarge,
            color = aqiTint,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "PM2.5: ${aqi.pm25.roundToInt()} µg/m³ • PM10: ${aqi.pm10.roundToInt()} µg/m³",
            style = MaterialTheme.typography.labelMedium,
            color = SlateMist,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = aqi.advice(lang),
            style = MaterialTheme.typography.bodySmall,
            color = StarlightWhite,
          )
        } else {
          Text(
            text = lang.pick(
              "Rüzgar ${weather.windSpeedKmh.roundToInt()} km/s",
              "Wind ${weather.windSpeedKmh.roundToInt()} km/h",
            ),
            style = MaterialTheme.typography.titleMedium,
            color = SkyCyan,
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = lang.pick(
            "Rüzgar Yönü: ${DailyInsights.windCompassFull(weather.windDirectionDeg, lang)} (${weather.windDirectionDeg.roundToInt()}°)",
            "Wind Direction: ${DailyInsights.windCompassFull(weather.windDirectionDeg, lang)} (${weather.windDirectionDeg.roundToInt()}°)",
          ),
          style = MaterialTheme.typography.labelMedium,
          color = SkyCyan,
        )
      }

      Spacer(modifier = Modifier.width(12.dp))

      // Visual Wind Direction Compass
      Box(
        modifier = Modifier.size(84.dp),
        contentAlignment = Alignment.Center,
      ) {
        Canvas(modifier = Modifier.size(84.dp)) {
          val r = size.minDimension / 2f
          drawCircle(
            color = Color.White.copy(alpha = 0.14f),
            radius = r - 4f,
            style = Stroke(width = 2.5f),
          )
          // Cardinal ticks
          for (deg in listOf(0f, 90f, 180f, 270f)) {
            rotate(degrees = deg, pivot = Offset(r, r)) {
              drawLine(
                color = Color.White.copy(alpha = 0.35f),
                start = Offset(r, 4f),
                end = Offset(r, 11f),
                strokeWidth = 2f,
              )
            }
          }
          rotate(degrees = weather.windDirectionDeg.toFloat(), pivot = Offset(r, r)) {
            val arrow = Path().apply {
              moveTo(r, r * 0.20f)
              lineTo(r - r * 0.18f, r * 0.68f)
              lineTo(r, r * 0.56f)
              lineTo(r + r * 0.18f, r * 0.68f)
              close()
            }
            drawPath(path = arrow, color = SkyCyan)
          }
          drawCircle(color = AmberGold, radius = 4.5f, center = Offset(r, r))
        }
        Text(
          text = DailyInsights.windCompassShort(weather.windDirectionDeg, lang),
          style = MaterialTheme.typography.labelSmall,
          color = StarlightWhite,
          modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp),
        )
      }
    }
  }
}

@Composable
fun HourlyRainAndTempChartCard(
  hourly: List<HourlyForecast>,
  modifier: Modifier = Modifier,
) {
  val lang = LocalAppLanguage.current
  val slice = hourly.take(12)
  if (slice.size < 2) return
  val maxRain = (slice.maxOfOrNull { it.precipProb } ?: 0).coerceAtLeast(20)
  val minTemp = slice.minOf { it.tempC }
  val maxTemp = slice.maxOf { it.tempC }
  val tempRange = (maxTemp - minTemp).coerceAtLeast(2.0)

  Surface(
    modifier = modifier.fillMaxWidth().testTag("hourly_rain_chart_card"),
    shape = RoundedCornerShape(24.dp),
    color = CelestialCard.copy(alpha = 0.68f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.WaterDrop,
            contentDescription = lang.pick("Yağış ve sıcaklık grafiği", "Precipitation and temperature chart"),
            tint = SkyCyan,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = lang.pick("12 Saatlik Yağış & Sıcaklık", "12-Hour Rain & Temp"),
            style = MaterialTheme.typography.titleMedium,
            color = StarlightWhite,
          )
        }
        Text(
          text = lang.pick("Maks %$maxRain", "Max $maxRain%"),
          style = MaterialTheme.typography.labelMedium,
          color = SkyCyan,
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      Canvas(modifier = Modifier.fillMaxWidth().height(92.dp)) {
        val count = slice.size
        val stepX = size.width / count.toFloat()
        val barWidth = (stepX * 0.42f).coerceIn(8f, 22f)
        val tempPoints = mutableListOf<Offset>()

        slice.forEachIndexed { idx, item ->
          val cx = stepX * idx + stepX / 2f
          val rainHeight = (item.precipProb / 100f) * (size.height * 0.72f)
          if (rainHeight > 2f) {
            drawRoundRect(
              color = SkyCyan.copy(alpha = 0.42f),
              topLeft = Offset(cx - barWidth / 2f, size.height - rainHeight),
              size = Size(barWidth, rainHeight),
              cornerRadius = CornerRadius(6f, 6f),
            )
          }
          val tempNorm = ((item.tempC - minTemp) / tempRange).toFloat().coerceIn(0f, 1f)
          val py = size.height * 0.66f - tempNorm * (size.height * 0.52f)
          tempPoints.add(Offset(cx, py))
        }

        if (tempPoints.size >= 2) {
          val path = Path().apply {
            moveTo(tempPoints.first().x, tempPoints.first().y)
            for (i in 1 until tempPoints.size) {
              lineTo(tempPoints[i].x, tempPoints[i].y)
            }
          }
          drawPath(
            path = path,
            color = AmberGold,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
          )
          tempPoints.forEach { pt ->
            drawCircle(color = AmberGold, radius = 3.5.dp.toPx(), center = pt)
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        val markers = listOfNotNull(
          slice.firstOrNull(),
          slice.getOrNull(slice.size / 3),
          slice.getOrNull((slice.size * 2) / 3),
          slice.lastOrNull(),
        )
        markers.forEach { m ->
          Text(
            text = "${m.timeLabel} (${m.tempC.roundToInt()}°)",
            style = MaterialTheme.typography.labelSmall,
            color = SlateMist,
          )
        }
      }
    }
  }
}
