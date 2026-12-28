package com.example.ui.components

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.AppUpdateSettings
import com.example.model.CalculationMethod
import com.example.model.CitySearchResult
import com.example.model.LocationState
import com.example.model.NotificationSettings
import com.example.model.WidgetSettings
import com.example.ui.AppUpdateUiState
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CelestialCard
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.MidnightSapphire
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SlateMist
import com.example.ui.theme.StarlightWhite
import com.example.widget.VakitHavaCompactWidgetReceiver
import com.example.widget.VakitHavaWidgetReceiver
import kotlin.math.roundToInt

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
          leadingIcon = {
            Icon(Icons.Rounded.Search, contentDescription = null)
          },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("city_search_input"),
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (isSearching) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.Center,
          ) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp), color = AmberGold)
          }
        } else if (query.trim().length >= 2) {
          if (results.isEmpty()) {
            Text(
              text = lang.pick(
                "Eşleşen şehir bulunamadı. Farklı bir şehir adı deneyin.",
                "No matching city found. Try another city name.",
              ),
              style = MaterialTheme.typography.bodyMedium,
              color = SlateMist,
              modifier = Modifier.padding(vertical = 12.dp),
            )
          } else {
            LazyColumn(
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
                    Icon(
                      imageVector = Icons.Rounded.LocationCity,
                      contentDescription = null,
                      tint = AmberGold,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                      Text(
                        text = city.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = StarlightWhite,
                      )
                      if (city.displaySubtitle.isNotBlank()) {
                        Text(
                          text = city.displaySubtitle,
                          style = MaterialTheme.typography.labelMedium,
                          color = SlateMist,
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        } else if (savedLocations.isNotEmpty()) {
          Text(
            text = lang.pick(
              "Kayıtlı Konumlar (${savedLocations.size})",
              "Saved Locations (${savedLocations.size})",
            ),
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
                  Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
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
                    androidx.compose.material3.IconButton(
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
              Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = AmberGold,
                modifier = Modifier.size(18.dp),
              )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationAndWidgetSettingsDialog(
  notificationSettings: NotificationSettings,
  widgetSettings: WidgetSettings,
  appUpdateSettings: AppUpdateSettings,
  appUpdateUiState: AppUpdateUiState,
  performanceMode: Boolean,
  language: AppLanguage,
  hasNotificationPermission: Boolean,
  onRequestNotificationPermission: () -> Unit,
  onUpdateNotifications: (NotificationSettings) -> Unit,
  onUpdateWidget: (WidgetSettings) -> Unit,
  onUpdateAppUpdates: (AppUpdateSettings) -> Unit,
  onCheckAppUpdate: () -> Unit,
  onDownloadAndInstallUpdate: (String?) -> Unit,
  onCancelUpdateDownload: () -> Unit,
  onInstallReadyApk: () -> Unit,
  onUpdatePerformanceMode: (Boolean) -> Unit,
  onUpdateLanguage: (AppLanguage) -> Unit,
  onSendTestNotification: () -> Unit,
  onPinStandardWidget: () -> Unit,
  onPinCompactWidget: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = CelestialCard,
    titleContentColor = StarlightWhite,
    title = { Text(language.pick("Ayarlar, Bildirimler & Widget", "Settings, Notifications & Widget")) },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = language.pick("Uygulama Dili / Language", "App Language / Dil"),
          style = MaterialTheme.typography.titleSmall,
          color = StarlightWhite,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          AppLanguage.entries.forEach { option ->
            FilterChip(
              selected = language == option,
              onClick = { onUpdateLanguage(option) },
              label = { Text(option.displayNameNative, fontWeight = FontWeight.Medium) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = AmberGold,
                selectedLabelColor = MidnightSapphire,
                containerColor = Color.White.copy(alpha = 0.08f),
                labelColor = StarlightWhite,
              ),
              modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("language_option_${option.code}"),
            )
          }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

        SettingSwitchRow(
          title = language.pick("Performans Modu (Animasyonları Kapat)", "Performance Mode (Disable Animations)"),
          subtitle = language.pick(
            "Tüm gökyüzü, geçiş ve widget animasyonlarını iptal ederek pil ve hız kazandırır",
            "Disables sky, transition, and widget animations to save battery and boost speed",
          ),
          checked = performanceMode,
          onCheckedChange = onUpdatePerformanceMode,
          testTag = "switch_performance_mode",
        )

        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
        if (!hasNotificationPermission) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = SkyCyan.copy(alpha = 0.16f),
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .clickable(onClick = onRequestNotificationPermission),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = SkyCyan, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = language.pick("Bildirimleri almak için izin verin.", "Grant permission to receive notifications."),
                style = MaterialTheme.typography.labelLarge,
                color = SkyCyan,
              )
            }
          }
        }

        SettingSwitchRow(
          title = language.pick("Namaz Vakti Hatırlatıcısı", "Prayer Time Reminders"),
          subtitle = language.pick("Vakit öncesi veya tam vakitte uyar", "Alert before or at prayer time"),
          checked = notificationSettings.prayerAlertsEnabled,
          onCheckedChange = { checked ->
            if (checked && !hasNotificationPermission) onRequestNotificationPermission()
            onUpdateNotifications(notificationSettings.copy(prayerAlertsEnabled = checked))
          },
          testTag = "switch_prayer_alerts",
        )

        if (notificationSettings.prayerAlertsEnabled) {
          Text(
            text = language.pick("Bildirim Zamanlaması", "Reminder Timing"),
            style = MaterialTheme.typography.labelMedium,
            color = SlateMist,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            listOf(
              0 to language.pick("Vakit", "On time"),
              10 to language.pick("10 dk", "10 min"),
              15 to language.pick("15 dk", "15 min"),
              30 to language.pick("30 dk", "30 min"),
            ).forEach { (mins, label) ->
              FilterChip(
                selected = notificationSettings.minutesBeforePrayer == mins,
                onClick = {
                  onUpdateNotifications(notificationSettings.copy(minutesBeforePrayer = mins))
                },
                label = { Text(label) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = AmberGold,
                  selectedLabelColor = MidnightSapphire,
                  containerColor = Color.White.copy(alpha = 0.08f),
                  labelColor = StarlightWhite,
                ),
              )
            }
          }

          Text(
            text = language.pick("Uyarı Modu", "Alert Style"),
            style = MaterialTheme.typography.labelMedium,
            color = SlateMist,
          )
          val activeStyle = notificationSettings.effectiveAlertStyle()
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            listOf(
              "SOUND" to language.pick("Sesli", "Sound"),
              "CHIME" to language.pick("Zil / Melodi", "Chime"),
              "VIBRATE" to language.pick("Titreşim", "Vibrate"),
              "SILENT" to language.pick("Sessiz", "Silent"),
            ).forEach { (styleKey, label) ->
              FilterChip(
                selected = activeStyle == styleKey,
                onClick = {
                  onUpdateNotifications(
                    notificationSettings.copy(
                      alertStyle = styleKey,
                      soundEnabled = styleKey == "SOUND" || styleKey == "CHIME",
                    )
                  )
                },
                label = { Text(label) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = AmberGold,
                  selectedLabelColor = MidnightSapphire,
                  containerColor = Color.White.copy(alpha = 0.08f),
                  labelColor = StarlightWhite,
                ),
                modifier = Modifier.testTag("alert_style_${styleKey.lowercase()}"),
              )
            }
          }
        }

        SettingSwitchRow(
          title = language.pick("Sabah Hava & Vakit Özeti", "Morning Weather & Prayer Briefing"),
          subtitle = language.pick("Sabah saatlerinde günlük kısa brifing", "Short daily summary in the morning"),
          checked = notificationSettings.morningBriefingEnabled,
          onCheckedChange = { checked ->
            if (checked && !hasNotificationPermission) onRequestNotificationPermission()
            onUpdateNotifications(notificationSettings.copy(morningBriefingEnabled = checked))
          },
          testTag = "switch_morning_briefing",
        )

        SettingSwitchRow(
          title = language.pick("Kötü Hava Uyarıları", "Severe Weather Alerts"),
          subtitle = language.pick("Fırtına, kar ve don riskinde uyar", "Warn for storm, snow, and frost risk"),
          checked = notificationSettings.weatherWarningsEnabled,
          onCheckedChange = { checked ->
            if (checked && !hasNotificationPermission) onRequestNotificationPermission()
            onUpdateNotifications(notificationSettings.copy(weatherWarningsEnabled = checked))
          },
          testTag = "switch_weather_warnings",
        )

        SettingSwitchRow(
          title = language.pick("Android Auto Otomatik Sesli Anons", "Android Auto Voice Announcements"),
          subtitle = language.pick(
            "Sürüş sırasında vakit girince veya şiddetli yağışta sesli uyar",
            "Speak alerts during driving when prayer arrives or in heavy rain",
          ),
          checked = notificationSettings.autoVoiceAnnouncementsEnabled,
          onCheckedChange = { checked ->
            onUpdateNotifications(notificationSettings.copy(autoVoiceAnnouncementsEnabled = checked))
          },
          testTag = "switch_auto_voice_announcements",
        )

        FilledTonalButton(
          onClick = {
            if (!hasNotificationPermission) onRequestNotificationPermission() else onSendTestNotification()
          },
          colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = Color.White.copy(alpha = 0.10f),
            contentColor = SkyCyan,
          ),
          modifier = Modifier.fillMaxWidth().testTag("send_test_notification_button"),
        ) {
          Text(language.pick("Test Bildirimi Gönder", "Send Test Notification"))
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

        Text(
          text = language.pick("Widget Teması", "Widget Theme"),
          style = MaterialTheme.typography.titleSmall,
          color = StarlightWhite,
        )
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          listOf(
            "ATMOSPHERIC" to language.pick("Atmosferik", "Atmospheric"),
            "GLASS_DARK" to language.pick("Koyu Cam", "Dark Glass"),
            "GLASS_LIGHT" to language.pick("Açık Cam", "Light Glass"),
          ).forEach { (themeKey, label) ->
            FilterChip(
              selected = widgetSettings.themeStyle == themeKey,
              onClick = {
                onUpdateWidget(widgetSettings.copy(themeStyle = themeKey))
              },
              label = { Text(label) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = SkyCyan,
                selectedLabelColor = MidnightSapphire,
                containerColor = Color.White.copy(alpha = 0.08f),
                labelColor = StarlightWhite,
              ),
              modifier = Modifier.testTag("widget_theme_${themeKey.lowercase()}"),
            )
          }
        }

        SettingSwitchRow(
          title = language.pick("Gün Doğumu & Hava Kalitesi (AQI)", "Sunrise & Air Quality (AQI)"),
          subtitle = language.pick(
            "Widget üzerinde güneş vakti ve AQI bilgisini göster",
            "Show sunrise/sunset and AQI info on widget",
          ),
          checked = widgetSettings.showSunriseAndAqi,
          onCheckedChange = {
            onUpdateWidget(widgetSettings.copy(showSunriseAndAqi = it))
          },
          testTag = "switch_widget_sunrise_aqi",
        )

        SettingSwitchRow(
          title = language.pick("Hava & Sürüş Önerisi Bandı", "Weather & Driving Tip Ticker"),
          subtitle = language.pick(
            "Widget üst bandında akan hava özetini göster",
            "Show scrolling weather and driving summary on widget",
          ),
          checked = widgetSettings.showWeatherAdviceTicker,
          onCheckedChange = {
            onUpdateWidget(widgetSettings.copy(showWeatherAdviceTicker = it))
          },
          testTag = "switch_widget_advice_ticker",
        )

        Text(
          text = language.pick("Widget Otomatik Yenileme Süresi", "Widget Auto-Refresh Interval"),
          style = MaterialTheme.typography.titleSmall,
          color = StarlightWhite,
        )
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          listOf(
            15 to language.pick("15 dk", "15 min"),
            30 to language.pick("30 dk", "30 min"),
            60 to language.pick("1 sa", "1 hr"),
            120 to language.pick("2 sa", "2 hr"),
            0 to language.pick("Kapalı", "Off"),
          ).forEach { (mins, label) ->
            FilterChip(
              selected = widgetSettings.autoRefreshMinutes == mins,
              onClick = {
                onUpdateWidget(widgetSettings.copy(autoRefreshMinutes = mins))
              },
              label = { Text(label) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = AmberGold,
                selectedLabelColor = MidnightSapphire,
                containerColor = Color.White.copy(alpha = 0.08f),
                labelColor = StarlightWhite,
              ),
              modifier = Modifier.testTag("widget_refresh_$mins"),
            )
          }
        }

        Text(
          text = language.pick(
            "Widget Şeffaflığı (%${widgetSettings.transparencyPercent})",
            "Widget Transparency (${widgetSettings.transparencyPercent}%)",
          ),
          style = MaterialTheme.typography.titleSmall,
          color = StarlightWhite,
        )
        Slider(
          value = widgetSettings.transparencyPercent.toFloat(),
          onValueChange = { value ->
            onUpdateWidget(widgetSettings.copy(transparencyPercent = value.roundToInt().coerceIn(0, 45)))
          },
          valueRange = 0f..45f,
          colors = SliderDefaults.colors(
            thumbColor = AmberGold,
            activeTrackColor = AmberGold,
          ),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilledTonalButton(
            onClick = onPinStandardWidget,
            colors = ButtonDefaults.filledTonalButtonColors(
              containerColor = AmberGold,
              contentColor = MidnightSapphire,
            ),
            modifier = Modifier.weight(1f).testTag("pin_standard_widget_button"),
          ) {
            Icon(Icons.Rounded.Widgets, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("4x3 Widget", fontWeight = FontWeight.Bold)
          }
          FilledTonalButton(
            onClick = onPinCompactWidget,
            colors = ButtonDefaults.filledTonalButtonColors(
              containerColor = Color.White.copy(alpha = 0.12f),
              contentColor = StarlightWhite,
            ),
            modifier = Modifier.weight(1f).testTag("pin_compact_widget_button"),
          ) {
            Icon(Icons.Rounded.Widgets, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(language.pick("Kompakt Widget", "Compact Widget"))
          }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

        AppUpdateSettingsSection(
          settings = appUpdateSettings,
          uiState = appUpdateUiState,
          language = language,
          onUpdateSettings = onUpdateAppUpdates,
          onCheckNow = onCheckAppUpdate,
          onDownloadAndInstall = onDownloadAndInstallUpdate,
          onCancelDownload = onCancelUpdateDownload,
          onInstallReadyApk = onInstallReadyApk,
        )
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text(language.pick("Tamam", "Done"), color = AmberGold)
      }
    },
  )
}

@Composable
private fun SettingSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
      Text(text = title, style = MaterialTheme.typography.titleSmall, color = StarlightWhite)
      Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = SlateMist)
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(
        checkedThumbColor = MidnightSapphire,
        checkedTrackColor = AmberGold,
      ),
      modifier = Modifier.testTag(testTag),
    )
  }
}

fun requestPinHomeWidget(context: Context): Boolean {
  if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
  val appWidgetManager = AppWidgetManager.getInstance(context)
  if (!appWidgetManager.isRequestPinAppWidgetSupported) return false
  val provider = ComponentName(context, VakitHavaWidgetReceiver::class.java)
  return appWidgetManager.requestPinAppWidget(provider, null, null)
}

fun requestPinCompactWidget(context: Context): Boolean {
  if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
  val appWidgetManager = AppWidgetManager.getInstance(context)
  if (!appWidgetManager.isRequestPinAppWidgetSupported) return false
  val provider = ComponentName(context, VakitHavaCompactWidgetReceiver::class.java)
  return appWidgetManager.requestPinAppWidget(provider, null, null)
}
