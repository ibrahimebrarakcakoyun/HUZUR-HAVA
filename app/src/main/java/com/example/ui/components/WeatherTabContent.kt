package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.DailyInsights
import com.example.model.DailyForecast
import com.example.model.DashboardData
import com.example.model.HourlyForecast
import com.example.model.WeatherCondition
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CelestialCard
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SlateMist
import com.example.ui.theme.StarlightWhite
import kotlin.math.roundToInt

@Composable
fun WeatherTabContent(
  data: DashboardData,
  nowMillis: Long,
) {
  val lang = data.language
  val weather = data.weather
  val nowSec = nowMillis / 1000L
  val upcomingHourly = remember(weather, nowSec / 60L) {
    weather?.upcomingHourly(nowSec).orEmpty()
  }
  val daylight = DailyInsights.computeDaylightSummary(data.prayers, nowMillis, lang)
  val advice = weather?.let { DailyInsights.computeWeatherPracticalAdvice(it, nowSec, lang) }

  LazyColumn(
    contentPadding = PaddingValues(top = 6.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
    modifier = Modifier.testTag("weather_tab_list"),
  ) {
    item {
      WeatherTabSummaryHeader(
        data = data,
        umbrellaTip = advice?.umbrellaTip,
      )
    }

    if (upcomingHourly.isNotEmpty()) {
      item {
        HourlyForecastCard(hourly = upcomingHourly)
      }
      if (upcomingHourly.size >= 2) {
        item {
          HourlyRainAndTempChartCard(hourly = upcomingHourly)
        }
      }
    }

    if (weather != null) {
      item {
        AirQualityAndWindCard(weather = weather)
      }
    }

    if (daylight != null || advice != null) {
      item {
        DaylightAndInsightsCard(daylight = daylight, advice = advice)
      }
    }

    weather?.daily?.takeIf { it.isNotEmpty() }?.let { dailyList ->
      item {
        DailyForecastCard(daily = dailyList)
      }
    }
  }
}

@Composable
private fun WeatherTabSummaryHeader(
  data: DashboardData,
  umbrellaTip: String?,
) {
  val lang = data.language
  val weather = data.weather
  val todayDaily = weather?.daily?.firstOrNull()
  val condition = weather?.condition ?: WeatherCondition.PARTLY_CLOUDY
  val isDay = weather?.isDay ?: true

  Surface(
    shape = RoundedCornerShape(24.dp),
    color = CelestialCard.copy(alpha = 0.72f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
    modifier = Modifier.fillMaxWidth().testTag("weather_tab_summary_header"),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = lang.pick("${data.location.cityName} Hava Raporu", "${data.location.cityName} Weather Report"),
            style = MaterialTheme.typography.titleMedium,
            color = AmberGold,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Row(verticalAlignment = Alignment.Bottom) {
            Text(
              text = weather?.let { "${it.temperatureC.roundToInt()}°" } ?: "--°",
              style = MaterialTheme.typography.displayMedium,
              color = StarlightWhite,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.padding(bottom = 6.dp)) {
              Text(
                text = weather?.condition?.label(lang) ?: lang.pick("Yükleniyor...", "Loading..."),
                style = MaterialTheme.typography.titleSmall,
                color = SkyCyan,
              )
              if (todayDaily != null && weather != null) {
                Text(
                  text = lang.pick(
                    "En düşük ${todayDaily.minTempC.roundToInt()}° • En yüksek ${todayDaily.maxTempC.roundToInt()}° • Hissedilen ${weather.apparentTempC.roundToInt()}°",
                    "Low ${todayDaily.minTempC.roundToInt()}° • High ${todayDaily.maxTempC.roundToInt()}° • Feels like ${weather.apparentTempC.roundToInt()}°",
                  ),
                  style = MaterialTheme.typography.labelSmall,
                  color = SlateMist,
                )
              }
            }
          }
        }
        AnimatedWeatherIcon(
          condition = condition,
          isDay = isDay,
          modifier = Modifier.size(62.dp),
        )
      }

      if (weather != null) {
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.White.copy(alpha = 0.06f),
            modifier = Modifier.weight(1f),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.Air,
                contentDescription = null,
                tint = SkyCyan,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = lang.pick(
                  "${weather.windSpeedKmh.roundToInt()} km/s ${DailyInsights.windCompassShort(weather.windDirectionDeg, lang)} • Nem %${weather.humidityPercent}",
                  "${weather.windSpeedKmh.roundToInt()} km/h ${DailyInsights.windCompassShort(weather.windDirectionDeg, lang)} • Humidity ${weather.humidityPercent}%",
                ),
                style = MaterialTheme.typography.labelMedium,
                color = StarlightWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          if (!umbrellaTip.isNullOrBlank()) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = SkyCyan.copy(alpha = 0.12f),
              modifier = Modifier.weight(1f),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Rounded.Umbrella,
                  contentDescription = null,
                  tint = SkyCyan,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = umbrellaTip,
                  style = MaterialTheme.typography.labelSmall,
                  color = SkyCyan,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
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
fun HourlyForecastCard(hourly: List<HourlyForecast>) {
  val lang = LocalAppLanguage.current
  Surface(
    shape = RoundedCornerShape(24.dp),
    color = CelestialCard.copy(alpha = 0.66f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
    modifier = Modifier.fillMaxWidth().testTag("hourly_forecast_card"),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(
        text = lang.pick("Saatlik Hava Tahmini", "Hourly Forecast"),
        style = MaterialTheme.typography.titleMedium,
        color = StarlightWhite,
      )
      Spacer(modifier = Modifier.height(12.dp))
      LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(hourly.take(16)) { item ->
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.White.copy(alpha = 0.06f),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = item.timeLabel,
                style = MaterialTheme.typography.labelMedium,
                color = SlateMist,
              )
              Spacer(modifier = Modifier.height(6.dp))
              AnimatedWeatherIcon(
                condition = item.condition,
                isDay = item.isDay,
                modifier = Modifier.size(34.dp),
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "${item.tempC.roundToInt()}°",
                style = MaterialTheme.typography.titleMedium,
                color = StarlightWhite,
              )
              if (item.precipProb > 0) {
                Text(
                  text = lang.pick("%${item.precipProb}", "${item.precipProb}%"),
                  style = MaterialTheme.typography.labelSmall,
                  color = SkyCyan,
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
fun DailyForecastCard(daily: List<DailyForecast>) {
  val lang = LocalAppLanguage.current
  Surface(
    shape = RoundedCornerShape(24.dp),
    color = CelestialCard.copy(alpha = 0.68f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
    modifier = Modifier.fillMaxWidth().testTag("daily_forecast_card"),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Text(
        text = lang.pick("7 Günlük Hava Tahmini", "7-Day Forecast"),
        style = MaterialTheme.typography.titleMedium,
        color = StarlightWhite,
      )
      Spacer(modifier = Modifier.height(10.dp))
      daily.forEach { day ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = day.dayLabel,
            style = MaterialTheme.typography.bodyLarge,
            color = StarlightWhite,
            modifier = Modifier.width(72.dp),
          )
          AnimatedWeatherIcon(
            condition = day.condition,
            isDay = true,
            modifier = Modifier.size(28.dp),
          )
          Text(
            text = day.condition.label(lang),
            style = MaterialTheme.typography.bodyMedium,
            color = SlateMist,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
          )
          Text(
            text = "${day.minTempC.roundToInt()}° / ${day.maxTempC.roundToInt()}°",
            style = MaterialTheme.typography.titleMedium,
            color = AmberGold,
          )
        }
      }
    }
  }
}
