package com.example.ui

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.DailyInsights
import com.example.domain.PrayerCalculator
import com.example.model.DashboardData
import com.example.model.LocationState
import com.example.model.PrayerName
import com.example.model.WeatherCondition
import com.example.notifications.VakitNotificationHelper
import com.example.ui.components.AnimatedSkyBackground
import com.example.ui.components.AutoDrivingModeSection
import com.example.ui.components.CalculationMethodDialog
import com.example.ui.components.CitySearchDialog
import com.example.ui.components.DailyQuoteCard
import com.example.ui.components.EsmaAndShortDuasCard
import com.example.ui.components.FavoriteCitiesStrip
import com.example.ui.components.HeroWeatherCard
import com.example.ui.components.ImsakiyeAndReligiousDaysDialog
import com.example.ui.components.KazaPrayerTrackerCard
import com.example.ui.components.LocalPerformanceMode
import com.example.ui.components.NearbyMosquesCard
import com.example.ui.components.NotificationAndWidgetSettingsDialog
import com.example.ui.components.PrayerProgressRing
import com.example.ui.components.PrayerTimelineCard
import com.example.ui.components.QiblaCompassCard
import com.example.ui.components.SpecialDayBanner
import com.example.ui.components.WeatherForegroundOverlay
import com.example.ui.components.WeatherTabContent
import com.example.ui.components.ZikirmatikCard
import com.example.ui.components.requestPinCompactWidget
import com.example.ui.components.requestPinHomeWidget
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CelestialCard
import com.example.ui.theme.CelestialCardElevated
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.MidnightSapphire
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SlateMist
import com.example.ui.theme.StarlightWhite
import com.example.voice.VoiceListeningState
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class AppTab(
  val title: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
) {
  HOME("Ana Ekran", Icons.Rounded.Home, Icons.Outlined.Home),
  WEATHER("Hava Durumu", Icons.Rounded.WbSunny, Icons.Outlined.WbSunny),
  PRAYERS("İbadet", Icons.Rounded.Mosque, Icons.Outlined.Mosque),
  AUTO("Android Auto", Icons.Rounded.DirectionsCar, Icons.Outlined.DirectionsCar),
}

@Composable
fun VakitHavaAppScreen(viewModel: VakitHavaViewModel) {
  val context = LocalContext.current
  val data by viewModel.dashboard.collectAsStateWithLifecycle()
  val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
  val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
  val cityQuery by viewModel.citySearchQuery.collectAsStateWithLifecycle()
  val cityResults by viewModel.citySearchResults.collectAsStateWithLifecycle()
  val isSearchingCity by viewModel.isSearchingCity.collectAsStateWithLifecycle()
  val deviceAzimuth by viewModel.deviceAzimuthDeg.collectAsStateWithLifecycle()

  var selectedTab by remember { mutableIntStateOf(0) }
  var showCityDialog by remember { mutableStateOf(false) }
  var showMethodDialog by remember { mutableStateOf(false) }
  var showSettingsDialog by remember { mutableStateOf(false) }
  var showImsakiyeDialog by remember { mutableStateOf(false) }
  var hasNotifPermission by remember { mutableStateOf(VakitNotificationHelper.hasNotificationPermission(context)) }
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  if (selectedTab != 0) {
    BackHandler { selectedTab = 0 }
  }

  val locationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions()
  ) { grants ->
    val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
      grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    if (granted) {
      viewModel.onLocationPermissionGranted()
    } else {
      scope.launch {
        snackbarHostState.showSnackbar("Konum izni verilmedi. Şehir aramadan manuel seçim yapabilirsiniz.")
      }
    }
  }

  val audioPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) {
      viewModel.startVoiceListening()
    } else {
      scope.launch {
        snackbarHostState.showSnackbar("Sesli komut için mikrofon izni gerekli.")
      }
    }
  }

  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    hasNotifPermission = granted
    if (granted) {
      viewModel.updateNotificationSettings(data.notificationSettings.copy(prayerAlertsEnabled = true))
    } else {
      scope.launch {
        snackbarHostState.showSnackbar("Bildirim izni verilmedi.")
      }
    }
  }

  LaunchedEffect(Unit) {
    if (!data.hasLocationPermission) {
      locationPermissionLauncher.launch(
        arrayOf(
          Manifest.permission.ACCESS_COARSE_LOCATION,
          Manifest.permission.ACCESS_FINE_LOCATION,
        )
      )
    }
  }

  val onMicTriggered = {
    if (voiceState.state == VoiceListeningState.LISTENING) {
      viewModel.stopVoiceListening()
    } else if (viewModel.hasAudioPermission()) {
      viewModel.startVoiceListening()
    } else {
      audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
  }

  val countdown = data.computeCountdown(nowMillis)
  val weatherCondition = data.weather?.condition ?: WeatherCondition.PARTLY_CLOUDY
  val isDay = data.weather?.isDay ?: true

  CompositionLocalProvider(LocalPerformanceMode provides data.performanceMode) {
  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    AnimatedSkyBackground(
      condition = weatherCondition,
      isDay = isDay,
      activePrayer = countdown?.currentPrayer?.name,
      modifier = Modifier.fillMaxSize(),
    )

    Row(modifier = Modifier.fillMaxSize()) {
      if (useRail) {
        NavigationRail(
          containerColor = MidnightSapphire.copy(alpha = 0.78f),
          contentColor = StarlightWhite,
          modifier = Modifier.fillMaxHeight().statusBarsPadding(),
        ) {
          Spacer(modifier = Modifier.height(16.dp))
          AppTab.entries.forEachIndexed { index, tab ->
            NavigationRailItem(
              selected = selectedTab == index,
              onClick = { selectedTab = index },
              icon = {
                Icon(
                  imageVector = if (selectedTab == index) tab.selectedIcon else tab.unselectedIcon,
                  contentDescription = tab.title,
                )
              },
              label = {
                Text(
                  text = tab.title,
                  style = MaterialTheme.typography.labelSmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              colors = NavigationRailItemDefaults.colors(
                selectedIconColor = MidnightSapphire,
                selectedTextColor = AmberGold,
                indicatorColor = AmberGold,
                unselectedIconColor = SlateMist,
                unselectedTextColor = SlateMist,
              ),
              modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}"),
            )
          }
        }
      }

      Scaffold(
        modifier = Modifier.weight(1f).fillMaxHeight(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
          FloatingActionButton(
            onClick = onMicTriggered,
            containerColor = if (voiceState.state == VoiceListeningState.LISTENING) EmeraldMint else AmberGold,
            contentColor = MidnightSapphire,
            modifier = Modifier.testTag("voice_fab"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Mic,
              contentDescription = "Sesli Komut",
            )
          }
        },
        bottomBar = {
          if (!useRail) {
            NavigationBar(
              containerColor = MidnightSapphire.copy(alpha = 0.88f),
              windowInsets = WindowInsets.navigationBars,
            ) {
              AppTab.entries.forEachIndexed { index, tab ->
                NavigationBarItem(
                  selected = selectedTab == index,
                  onClick = { selectedTab = index },
                  icon = {
                    Icon(
                      imageVector = if (selectedTab == index) tab.selectedIcon else tab.unselectedIcon,
                      contentDescription = tab.title,
                    )
                  },
                  label = {
                    Text(
                      text = tab.title,
                      style = MaterialTheme.typography.labelSmall,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  },
                  colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MidnightSapphire,
                    selectedTextColor = AmberGold,
                    indicatorColor = AmberGold,
                    unselectedIconColor = SlateMist,
                    unselectedTextColor = SlateMist,
                  ),
                  modifier = Modifier.testTag("nav_bar_${tab.name.lowercase()}"),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .statusBarsPadding(),
          contentAlignment = Alignment.TopCenter,
        ) {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .widthIn(max = 840.dp)
              .padding(horizontal = 16.dp),
          ) {
            TopLocationBar(
              data = data,
              onCityClick = { showCityDialog = true },
              onRefreshClick = { viewModel.refresh() },
              onSettingsClick = { showSettingsDialog = true },
              onPinWidgetClick = {
                val pinned = requestPinHomeWidget(context)
                if (!pinned) {
                  Toast.makeText(
                    context,
                    "Ana ekrana basılı tutup Widget'lar menüsünden Huzur Hava'yı ekleyebilirsiniz.",
                    Toast.LENGTH_LONG,
                  ).show()
                }
              },
            )

            val isVoiceVisible = voiceState.state == VoiceListeningState.LISTENING ||
              voiceState.state == VoiceListeningState.SPEAKING
            val voiceBannerText = if (voiceState.state == VoiceListeningState.LISTENING) {
              "Dinleniyor: ${voiceState.lastRecognizedText}"
            } else {
              voiceState.lastResponseText
            }
            val stopVoice = {
              viewModel.stopVoiceListening()
              viewModel.stopSpeaking()
            }

            if (data.performanceMode) {
              if (isVoiceVisible) {
                VoiceBanner(text = voiceBannerText, onStop = stopVoice)
              }
            } else {
              AnimatedVisibility(
                visible = isVoiceVisible,
                enter = fadeIn(),
                exit = fadeOut(),
              ) {
                VoiceBanner(text = voiceBannerText, onStop = stopVoice)
              }
            }

            val renderTab: @Composable (Int) -> Unit = { tab ->
              when (tab) {
                0 -> HomeOverviewTab(
                  data = data,
                  nowMillis = nowMillis,
                  isWide = useRail,
                  onSpeakSummary = { viewModel.speakDrivingSummary() },
                  onOpenWeatherTab = { selectedTab = 1 },
                  onOpenPrayersTab = { selectedTab = 2 },
                  onOpenAutoTab = { selectedTab = 3 },
                  onSelectSavedLocation = { viewModel.switchToSavedLocation(it) },
                  onToggleFavorite = { viewModel.toggleCurrentFavorite() },
                  onOpenCitySearch = { showCityDialog = true },
                  onRequestLocation = {
                    locationPermissionLauncher.launch(
                      arrayOf(
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                        Manifest.permission.ACCESS_FINE_LOCATION,
                      )
                    )
                  },
                )
                1 -> WeatherTabContent(
                  data = data,
                  nowMillis = nowMillis,
                )
                2 -> WorshipTabContent(
                  data = data,
                  nowMillis = nowMillis,
                  deviceAzimuth = deviceAzimuth,
                  onOpenMethodPicker = { showMethodDialog = true },
                  onOpenImsakiye = { showImsakiyeDialog = true },
                  onTogglePrayerCompleted = { viewModel.togglePrayerCompleted(it) },
                  onUpdateDailyGoal = { viewModel.updateDailyGoal(it) },
                  onAdjustKaza = { key, delta -> viewModel.adjustKaza(key, delta) },
                  onSpeakPrayer = { entry -> viewModel.runQuickVoiceQuery(entry.labelTr) },
                  onIncrementZikir = { viewModel.incrementZikir() },
                  onResetZikir = { viewModel.resetZikir() },
                  onSelectZikirPhrase = { phrase, target -> viewModel.selectZikirPhrase(phrase, target) },
                  onSpeakText = { text -> viewModel.speakText(text) },
                  onLoadMosques = { viewModel.loadNearbyMosques() },
                )
                else -> LazyColumn(
                  contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
                  verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                  item {
                    AutoDrivingModeSection(
                      data = data,
                      nowMillis = nowMillis,
                      voiceState = voiceState,
                      onSpeakSummary = { viewModel.speakDrivingSummary() },
                      onMicClick = onMicTriggered,
                      onStopAudio = { viewModel.stopSpeaking() },
                      onQuickVoiceQuery = { q -> viewModel.runQuickVoiceQuery(q) },
                      onLoadMosques = { viewModel.loadNearbyMosques() },
                      onSelectSavedLocation = { viewModel.switchToSavedLocation(it) },
                      onToggleAutoAnnouncements = { enabled ->
                        viewModel.updateNotificationSettings(
                          data.notificationSettings.copy(autoVoiceAnnouncementsEnabled = enabled)
                        )
                      },
                    )
                  }
                }
              }
            }

            if (data.performanceMode) {
              Box(modifier = Modifier.weight(1f)) {
                renderTab(selectedTab)
              }
            } else {
              AnimatedContent(
                targetState = selectedTab,
                label = "tabContent",
                modifier = Modifier.weight(1f),
              ) { tab ->
                renderTab(tab)
              }
            }
          }
        }
      }
    }

    WeatherForegroundOverlay(
      condition = weatherCondition,
      isDay = isDay,
      modifier = Modifier.fillMaxSize(),
    )
  }
  }

  if (showCityDialog) {
    CitySearchDialog(
      query = cityQuery,
      results = cityResults,
      isSearching = isSearchingCity,
      hasLocationPermission = data.hasLocationPermission,
      onQueryChange = { viewModel.updateCityQuery(it) },
      onSelectCity = { viewModel.selectCity(it) },
      onUseGpsClick = {
        if (data.hasLocationPermission) {
          viewModel.onLocationPermissionGranted()
        } else {
          locationPermissionLauncher.launch(
            arrayOf(
              Manifest.permission.ACCESS_COARSE_LOCATION,
              Manifest.permission.ACCESS_FINE_LOCATION,
            )
          )
        }
      },
      onDismiss = { showCityDialog = false },
    )
  }

  if (showMethodDialog) {
    CalculationMethodDialog(
      selected = data.method,
      onSelect = { viewModel.setCalculationMethod(it) },
      onDismiss = { showMethodDialog = false },
    )
  }

  if (showImsakiyeDialog) {
    ImsakiyeAndReligiousDaysDialog(
      cityName = data.location.cityName,
      latitude = data.location.latitude,
      longitude = data.location.longitude,
      method = data.method,
      onDismiss = { showImsakiyeDialog = false },
    )
  }

  if (showSettingsDialog) {
    NotificationAndWidgetSettingsDialog(
      notificationSettings = data.notificationSettings,
      widgetSettings = data.widgetSettings,
      performanceMode = data.performanceMode,
      hasNotificationPermission = hasNotifPermission,
      onRequestNotificationPermission = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
          hasNotifPermission = VakitNotificationHelper.hasNotificationPermission(context)
        }
      },
      onUpdateNotifications = { viewModel.updateNotificationSettings(it) },
      onUpdateWidget = { viewModel.updateWidgetSettings(it) },
      onUpdatePerformanceMode = { viewModel.updatePerformanceMode(it) },
      onSendTestNotification = {
        val next = data.computeCountdown(nowMillis)?.nextPrayer
        VakitNotificationHelper.showPrayerReminderNotification(
          context = context,
          prayerLabel = next?.labelTr ?: "Vakit",
          prayerTime = next?.timeFormatted ?: "--:--",
          minutesBefore = data.notificationSettings.minutesBeforePrayer,
          cityName = data.location.cityName,
          alertStyle = data.notificationSettings.effectiveAlertStyle(),
        )
        Toast.makeText(context, "Örnek vakit bildirimi gönderildi.", Toast.LENGTH_SHORT).show()
      },
      onPinStandardWidget = {
        if (!requestPinHomeWidget(context)) {
          Toast.makeText(context, "Ana ekrandan Huzur Hava widget'ını ekleyebilirsiniz.", Toast.LENGTH_LONG).show()
        }
      },
      onPinCompactWidget = {
        if (!requestPinCompactWidget(context)) {
          Toast.makeText(context, "Ana ekrandan Huzur Hava Mini widget'ını ekleyebilirsiniz.", Toast.LENGTH_LONG).show()
        }
      },
      onDismiss = { showSettingsDialog = false },
    )
  }
}

@Composable
private fun TopLocationBar(
  data: DashboardData,
  onCityClick: () -> Unit,
  onRefreshClick: () -> Unit,
  onSettingsClick: () -> Unit,
  onPinWidgetClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 12.dp, bottom = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = CelestialCard.copy(alpha = 0.72f),
      modifier = Modifier
        .weight(1f, fill = false)
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(20.dp))
        .clickable(onClick = onCityClick)
        .testTag("location_picker_button"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = if (data.location.isAutoGps) Icons.Rounded.MyLocation else Icons.Rounded.LocationOn,
          contentDescription = "Konum",
          tint = AmberGold,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text(
            text = data.location.cityName,
            style = MaterialTheme.typography.titleMedium,
            color = StarlightWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = if (data.location.isAutoGps && data.hasLocationPermission) {
              "Canlı GPS Konumu"
            } else {
              data.location.countryName.ifBlank { "Konum değiştir" }
            },
            style = MaterialTheme.typography.labelSmall,
            color = SlateMist,
            maxLines = 1,
          )
        }
      }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
      IconButton(
        onClick = onSettingsClick,
        modifier = Modifier.testTag("notification_settings_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Settings,
          contentDescription = "Ayarlar, Bildirimler ve Widget",
          tint = StarlightWhite,
        )
      }
      IconButton(
        onClick = onPinWidgetClick,
        modifier = Modifier.testTag("pin_widget_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Widgets,
          contentDescription = "Ana Ekrana Widget Ekle",
          tint = SkyCyan,
        )
      }
      IconButton(
        onClick = onRefreshClick,
        modifier = Modifier.testTag("refresh_button"),
      ) {
        if (data.isLoading) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            color = AmberGold,
          )
        } else {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = "Verileri Yenile",
            tint = StarlightWhite,
          )
        }
      }
    }
  }
}

@Composable
private fun VoiceBanner(text: String, onStop: () -> Unit) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = CelestialCardElevated.copy(alpha = 0.92f),
    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = SkyCyan,
        modifier = Modifier.weight(1f),
      )
      TextButton(onClick = onStop) {
        Text("Kapat", color = AmberGold)
      }
    }
  }
}

@Composable
private fun HomeOverviewTab(
  data: DashboardData,
  nowMillis: Long,
  isWide: Boolean,
  onSpeakSummary: () -> Unit,
  onOpenWeatherTab: () -> Unit,
  onOpenPrayersTab: () -> Unit,
  onOpenAutoTab: () -> Unit,
  onSelectSavedLocation: (LocationState) -> Unit,
  onToggleFavorite: () -> Unit,
  onOpenCitySearch: () -> Unit,
  onRequestLocation: () -> Unit,
) {
  val countdown = data.computeCountdown(nowMillis)
  val weather = data.weather
  val specialDay = DailyInsights.computeSpecialDayInfo(data.hijriDate, data.prayers, nowMillis)
  val kerahat = DailyInsights.computeKerahatStatus(data.prayers, nowMillis)
  val daylight = DailyInsights.computeDaylightSummary(data.prayers, nowMillis)

  val completedCount = data.prayerTracker.completedPrayers.size
  val dailyGoal = data.prayerTracker.dailyGoal.coerceIn(1, 5)
  val weatherSubtitle = buildString {
    val aqi = weather?.airQuality
    if (aqi != null) {
      append("AQI ${aqi.europeanAqi} (${aqi.labelTr})")
    } else if (daylight != null) {
      append("Gün Doğumu ${daylight.sunriseLabel}")
    } else {
      append("Saatlik & 7 günlük tahmin")
    }
  }
  val prayerSubtitle = "Bugün $completedCount/$dailyGoal • Seri: ${data.prayerTracker.streakDays} gün"

  LazyColumn(
    contentPadding = PaddingValues(top = 6.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    if (data.savedLocations.isNotEmpty()) {
      item {
        FavoriteCitiesStrip(
          currentLocation = data.location,
          savedLocations = data.savedLocations,
          onSelectLocation = onSelectSavedLocation,
          onToggleFavorite = onToggleFavorite,
          onAddCityClick = onOpenCitySearch,
        )
      }
    }

    if (!data.hasLocationPermission) {
      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = SkyCyan.copy(alpha = 0.16f),
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onRequestLocation)
            .testTag("grant_location_banner"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.MyLocation,
              contentDescription = null,
              tint = SkyCyan,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = "Bulunduğunuz konuma göre otomatik vakit ve hava durumu için konum izni verin.",
              style = MaterialTheme.typography.bodyMedium,
              color = StarlightWhite,
            )
          }
        }
      }
    }

    if (specialDay != null || kerahat != null) {
      item {
        SpecialDayBanner(specialDay = specialDay, kerahat = kerahat)
      }
    }

    if (isWide) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          HeroWeatherCard(
            data = data,
            modifier = Modifier.weight(1f),
          )
          HeroPrayerCountdownCard(
            data = data,
            countdown = countdown,
            onSpeakSummary = onSpeakSummary,
            modifier = Modifier.weight(1f),
          )
        }
      }
    } else {
      item {
        HeroWeatherCard(data = data)
      }
      item {
        HeroPrayerCountdownCard(
          data = data,
          countdown = countdown,
          onSpeakSummary = onSpeakSummary,
        )
      }
    }

    // Clean 2-card quick navigation strip to Hava Durumu & İbadet
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        HomeQuickAccessCard(
          icon = Icons.Rounded.WbSunny,
          title = "Hava Durumu",
          subtitle = weatherSubtitle,
          accent = SkyCyan,
          onClick = onOpenWeatherTab,
          testTag = "quick_jump_weather",
          modifier = Modifier.weight(1f),
        )
        HomeQuickAccessCard(
          icon = Icons.Rounded.Mosque,
          title = "İbadet",
          subtitle = prayerSubtitle,
          accent = AmberGold,
          onClick = onOpenPrayersTab,
          testTag = "quick_jump_prayers",
          modifier = Modifier.weight(1f),
        )
      }
    }

    item {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = CelestialCard.copy(alpha = 0.64f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .clip(RoundedCornerShape(20.dp))
          .clickable(onClick = onOpenAutoTab)
          .testTag("open_auto_mode_card"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
              modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(AmberGold.copy(alpha = 0.16f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.DirectionsCar,
                contentDescription = "Android Auto Sürüş Modu",
                tint = AmberGold,
                modifier = Modifier.size(20.dp),
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = "Android Auto & Sesli Sürüş",
                style = MaterialTheme.typography.titleSmall,
                color = StarlightWhite,
              )
              Text(
                text = "Yol modu, sesli özet ve araç ekranı",
                style = MaterialTheme.typography.labelSmall,
                color = SlateMist,
              )
            }
          }
          Icon(
            imageVector = Icons.Rounded.ArrowForwardIos,
            contentDescription = null,
            tint = SlateMist,
            modifier = Modifier.size(14.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun HomeQuickAccessCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  accent: Color,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = CelestialCard.copy(alpha = 0.68f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
    modifier = modifier
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(20.dp))
      .clickable(onClick = onClick)
      .testTag(testTag),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = accent,
          modifier = Modifier.size(20.dp),
        )
        Icon(
          imageVector = Icons.Rounded.ArrowForwardIos,
          contentDescription = null,
          tint = SlateMist,
          modifier = Modifier.size(12.dp),
        )
      }
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = StarlightWhite,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = SlateMist,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun HeroPrayerCountdownCard(
  data: DashboardData,
  countdown: com.example.model.PrayerCountdown?,
  onSpeakSummary: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(28.dp),
    color = CelestialCard.copy(alpha = 0.68f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
    tonalElevation = 6.dp,
  ) {
    Row(
      modifier = Modifier.padding(20.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = "SIRADAKİ VAKİT",
            style = MaterialTheme.typography.labelMedium,
            color = AmberGold,
          )
          Spacer(modifier = Modifier.width(8.dp))
          IconButton(
            onClick = onSpeakSummary,
            modifier = Modifier.size(32.dp).testTag("speak_summary_icon_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.VolumeUp,
              contentDescription = "Sesli özet oku",
              tint = SkyCyan,
              modifier = Modifier.size(18.dp),
            )
          }
        }
        Text(
          text = countdown?.nextPrayer?.labelTr ?: "Vakit",
          style = MaterialTheme.typography.headlineLarge,
          color = StarlightWhite,
        )
        Text(
          text = countdown?.let { PrayerCalculator.formatCountdownHms(it.remainingMillis) } ?: "--:--:--",
          style = MaterialTheme.typography.displayMedium,
          color = AmberGold,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = buildString {
            if (countdown != null) append("Saat ${countdown.nextPrayer.timeFormatted}")
            if (data.hijriDate.isNotBlank()) append(" • ${data.hijriDate}")
          },
          style = MaterialTheme.typography.bodyMedium,
          color = SlateMist,
        )
      }

      Spacer(modifier = Modifier.width(12.dp))

      Box(
        modifier = Modifier.size(106.dp),
        contentAlignment = Alignment.Center,
      ) {
        PrayerProgressRing(
          progress = countdown?.progressFraction ?: 0.5f,
          modifier = Modifier.size(106.dp),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Icon(
            imageVector = Icons.Rounded.Mosque,
            contentDescription = null,
            tint = AmberGold,
            modifier = Modifier.size(24.dp),
          )
          if (countdown != null) {
            Text(
              text = "${(countdown.progressFraction * 100).roundToInt()}%",
              style = MaterialTheme.typography.labelMedium,
              color = StarlightWhite,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun WorshipTabContent(
  data: DashboardData,
  nowMillis: Long,
  deviceAzimuth: Float?,
  onOpenMethodPicker: () -> Unit,
  onOpenImsakiye: () -> Unit,
  onTogglePrayerCompleted: (PrayerName) -> Unit,
  onUpdateDailyGoal: (Int) -> Unit,
  onAdjustKaza: (String, Int) -> Unit,
  onSpeakPrayer: (com.example.model.PrayerTimeEntry) -> Unit,
  onIncrementZikir: () -> Unit,
  onResetZikir: () -> Unit,
  onSelectZikirPhrase: (String, Int) -> Unit,
  onSpeakText: (String) -> Unit,
  onLoadMosques: () -> Unit,
) {
  val specialDay = DailyInsights.computeSpecialDayInfo(data.hijriDate, data.prayers, nowMillis)
  val kerahat = DailyInsights.computeKerahatStatus(data.prayers, nowMillis)
  val quote = remember { DailyInsights.dailyQuoteForToday() }
  val dailyEsma = remember { DailyInsights.dailyEsmaForToday() }

  LazyColumn(
    contentPadding = PaddingValues(top = 6.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
    modifier = Modifier.testTag("worship_tab_list"),
  ) {
    if (specialDay != null || kerahat != null) {
      item {
        SpecialDayBanner(specialDay = specialDay, kerahat = kerahat)
      }
    }
    item {
      PrayerTimelineCard(
        data = data,
        nowMillis = nowMillis,
        onOpenMethodPicker = onOpenMethodPicker,
        onOpenImsakiye = onOpenImsakiye,
        onTogglePrayerCompleted = onTogglePrayerCompleted,
        onSpeakPrayer = onSpeakPrayer,
      )
    }
    item {
      KazaPrayerTrackerCard(
        tracker = data.prayerTracker,
        onAdjustKaza = onAdjustKaza,
        onUpdateDailyGoal = onUpdateDailyGoal,
      )
    }
    item {
      ZikirmatikCard(
        zikirState = data.zikirState,
        onIncrement = onIncrementZikir,
        onReset = onResetZikir,
        onSelectPhrase = onSelectZikirPhrase,
      )
    }
    item {
      EsmaAndShortDuasCard(
        esma = dailyEsma,
        duas = DailyInsights.SHORT_DUAS,
        onTransferToZikir = onSelectZikirPhrase,
        onSpeakDua = onSpeakText,
      )
    }
    item {
      DailyQuoteCard(quote = quote)
    }
    item {
      NearbyMosquesCard(
        location = data.location,
        mosques = data.nearbyMosques,
        isLoading = data.isLoadingMosques,
        onLoadMosques = onLoadMosques,
      )
    }
    item {
      QiblaCompassCard(
        qiblaBearingDeg = data.qiblaBearingDeg,
        deviceAzimuthDeg = deviceAzimuth,
        cityName = data.location.cityName,
      )
    }
  }
}
