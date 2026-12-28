package com.example.ui.components

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.CalculationMethod
import com.example.model.CitySearchResult
import com.example.model.LocationState
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CelestialCard
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SlateMist
import com.example.ui.theme.StarlightWhite
import com.example.widget.VakitHavaCompactWidgetReceiver
import com.example.widget.VakitHavaWidgetReceiver

@Composable
fun CitySearchDialog(
  query: String,
  results: List<CitySearchResult>,
  savedLocations: List<LocationState>,
  currentLocation: LocationState,
  isSearching: Boolean,
  hasLocationPermission: Boolean,
  onQueryChange: (String) -> Unit,
  onSelectCity: (CitySearchResult) -> Unit,
  onSelectSavedLocation: (LocationState) -> Unit,
  onRemoveSavedLocation: (LocationState) -> Unit,
  onUseGpsClick: () -> Unit,
  onDismiss: () -> Unit,
) {
  val lang = LocalAppLanguage.current
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = CelestialCard,
    titleContentColor = StarlightWhite,
    title = { Text(lang.pick("Konum Seçimi & Yönetimi", "Location Selection & Management")) },
    text = {
      Column(modifier = Modifier.fillMaxWidth()) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = SkyCyan.copy(alpha = 0.14f),
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable {
              onUseGpsClick()
              onDismiss()
            }
            .testTag("use_gps_location_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.MyLocation,
              contentDescription = lang.pick("GPS konumunu kullan", "Use GPS location"),
              tint = SkyCyan,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = if (hasLocationPermission) {
                lang.pick("Mevcut GPS Konumumu Kullan", "Use Current GPS Location")
              } else {
                lang.pick("Konum İzni Ver ve GPS Kullan", "Grant Location Permission & Use GPS")
              },
              style = MaterialTheme.typography.labelLarge,
              color = SkyCyan,
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
          value = query,
          onValueChange = onQueryChange,
          singleLine = true,
          label = { Text(lang.pick("Şehir ara (ör. Ankara, İzmir)", "Search city (e.g. London, Istanbul)")) },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("city_search_input"),
        )

        Spacer(modifier = Modifier.height(10.dp))

        when {
          isSearching -> Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.Center,
          ) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp), color = AmberGold)
          }

          query.trim().length >= 2 && results.isEmpty() -> Text(
            text = lang.pick(
              "Eşleşen şehir bulunamadı. Farklı bir şehir adı deneyin.",
              "No matching city found. Try another city name.",
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = SlateMist,
            modifier = Modifier.padding(vertical = 12.dp),
          )

          query.trim().length >= 2 -> LazyColumn(
            modifier = Modifier.fillMaxWidth().height(210.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            items(results) { city ->
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = 0.06f),
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable {
                    onSelectCity(city)
                    onDismiss()
                  },
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(Icons.Rounded.LocationCity, contentDescription = null, tint = AmberGold, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(10.dp))
                  Column {
                    Text(text = city.name, style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
                    if (city.displaySubtitle.isNotBlank()) {
                      Text(text = city.displaySubtitle, style = MaterialTheme.typography.labelMedium, color = SlateMist)
                    }
                  }
                }
              }
            }
          }

          savedLocations.isNotEmpty() -> {
            Text(
              text = lang.pick("Kayıtlı Konumlar (${savedLocations.size})", "Saved Locations (${savedLocations.size})"),
              style = MaterialTheme.typography.labelMedium,
              color = AmberGold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            LazyColumn(
              modifier = Modifier.fillMaxWidth().height(190.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              items(
                items = savedLocations,
                key = { "${it.cityName}_${it.latitude}_${it.longitude}_${it.isAutoGps}" },
              ) { loc ->
                val isSelected = loc.cityName.equals(currentLocation.cityName, ignoreCase = true) &&
                  loc.isAutoGps == currentLocation.isAutoGps
                val canDelete = savedLocations.size > 1 || !loc.isAutoGps
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = if (isSelected) AmberGold.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                      onSelectSavedLocation(loc)
                      onDismiss()
                    },
                ) {
                  Row(
                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                      Icon(
                        imageVector = if (loc.isAutoGps) Icons.Rounded.MyLocation else Icons.Rounded.LocationCity,
                        contentDescription = null,
                        tint = if (isSelected) AmberGold else SkyCyan,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(modifier = Modifier.width(10.dp))
                      Column {
                        Text(
                          text = loc.cityName,
                          style = MaterialTheme.typography.titleSmall,
                          color = if (isSelected) AmberGold else StarlightWhite,
                        )
                        Text(
                          text = if (loc.isAutoGps) {
                            lang.pick("Otomatik GPS Konumu", "Automatic GPS Location")
                          } else {
                            loc.countryName.ifBlank { lang.pick("Kayıtlı şehir", "Saved city") }
                          },
                          style = MaterialTheme.typography.labelSmall,
                          color = SlateMist,
                        )
                      }
                    }
                    if (canDelete) {
                      IconButton(
                        onClick = { onRemoveSavedLocation(loc) },
                        modifier = Modifier.testTag("dialog_delete_city_${loc.cityName.lowercase()}"),
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.DeleteOutline,
                          contentDescription = lang.pick("${loc.cityName} konumunu sil", "Delete ${loc.cityName}"),
                          tint = CoralAlert,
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
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text(lang.pick("Kapat", "Close"), color = AmberGold)
      }
    },
  )
}

@Composable
fun CalculationMethodDialog(
  selected: CalculationMethod,
  onSelect: (CalculationMethod) -> Unit,
  onDismiss: () -> Unit,
) {
  val lang = LocalAppLanguage.current
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = CelestialCard,
    titleContentColor = StarlightWhite,
    title = { Text(lang.pick("Vakit Hesaplama Yöntemi", "Prayer Calculation Method")) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CalculationMethod.entries.forEach { method ->
          val isSelected = method == selected
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .clickable {
                onSelect(method)
                onDismiss()
              }
              .padding(horizontal = 8.dp, vertical = 8.dp)
              .testTag("method_option_${method.name.lowercase()}"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(
              selected = isSelected,
              onClick = {
                onSelect(method)
                onDismiss()
              },
              colors = RadioButtonDefaults.colors(selectedColor = AmberGold),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = method.displayName(lang),
              style = MaterialTheme.typography.bodyMedium,
              color = if (isSelected) AmberGold else StarlightWhite,
            )
            if (isSelected) {
              Spacer(modifier = Modifier.weight(1f))
              Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AmberGold, modifier = Modifier.size(18.dp))
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text(lang.pick("Kapat", "Close"), color = AmberGold)
      }
    },
  )
}

fun requestPinHomeWidget(context: Context): Boolean =
  requestPinWidget(context, VakitHavaWidgetReceiver::class.java)

fun requestPinCompactWidget(context: Context): Boolean =
  requestPinWidget(context, VakitHavaCompactWidgetReceiver::class.java)

private fun requestPinWidget(context: Context, receiverClass: Class<*>): Boolean {
  if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
  val appWidgetManager = AppWidgetManager.getInstance(context)
  if (!appWidgetManager.isRequestPinAppWidgetSupported) return false
  return appWidgetManager.requestPinAppWidget(ComponentName(context, receiverClass), null, null)
}
