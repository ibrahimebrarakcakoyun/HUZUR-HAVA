package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.model.AppLanguage
import com.example.model.AppUpdateSettings
import com.example.ui.AppUpdateUiState
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.MidnightSapphire
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SlateMist
import com.example.ui.theme.StarlightWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppUpdateSettingsSection(
  settings: AppUpdateSettings,
  uiState: AppUpdateUiState,
  language: AppLanguage,
  onUpdateSettings: (AppUpdateSettings) -> Unit,
  onCheckNow: () -> Unit,
  onDownloadAndInstall: (String?) -> Unit,
  onCancelDownload: () -> Unit,
  onInstallReadyApk: () -> Unit,
) {
  val hasUpdate = settings.hasAvailableUpdate(BuildConfig.VERSION_NAME) ||
    (uiState.latestRelease?.isNewerThanCurrent == true)
  val releaseTag = uiState.latestRelease?.tagName?.takeIf { it.isNotBlank() }
    ?: settings.latestKnownTag
  val releaseNotes = uiState.latestRelease?.notes?.takeIf { it.isNotBlank() }
    ?: settings.latestKnownNotes
  val apkDownloadUrl = uiState.latestRelease?.apkDownloadUrl?.takeIf { it.isNotBlank() }
    ?: settings.latestKnownApkUrl

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.SystemUpdateAlt,
          contentDescription = null,
          tint = SkyCyan,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = language.pick("Uygulama Güncellemeleri", "App Updates"),
          style = MaterialTheme.typography.titleSmall,
          color = StarlightWhite,
        )
      }
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.White.copy(alpha = 0.08f),
      ) {
        Text(
          text = "v${BuildConfig.VERSION_NAME}",
          style = MaterialTheme.typography.labelSmall,
          color = AmberGold,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
      }
    }

    FilledTonalButton(
      onClick = onCheckNow,
      enabled = !uiState.isChecking && !uiState.isDownloading,
      colors = ButtonDefaults.filledTonalButtonColors(
        containerColor = SkyCyan.copy(alpha = 0.22f),
        contentColor = SkyCyan,
      ),
      modifier = Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .testTag("check_app_update_button"),
    ) {
      if (uiState.isChecking) {
        CircularProgressIndicator(
          modifier = Modifier.size(16.dp),
          strokeWidth = 2.dp,
          color = SkyCyan,
        )
      } else {
        Icon(
          imageVector = Icons.Rounded.SystemUpdateAlt,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
      }
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = if (uiState.isChecking) {
          language.pick("Kontrol Ediliyor...", "Checking...")
        } else {
          language.pick("Güncellemeleri Kontrol Et", "Check for Updates")
        },
        fontWeight = FontWeight.SemiBold,
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
        Text(
          text = language.pick("Otomatik Güncelleme Kontrolü", "Automatic Update Checks"),
          style = MaterialTheme.typography.titleSmall,
          color = StarlightWhite,
        )
        Text(
          text = language.pick(
            "Arka planda yeni sürüm yayınlanınca bildirim gönderir",
            "Notifies in the background when a new release is published",
          ),
          style = MaterialTheme.typography.labelSmall,
          color = SlateMist,
        )
      }
      Switch(
        checked = settings.autoCheckEnabled,
        onCheckedChange = { checked ->
          onUpdateSettings(settings.copy(autoCheckEnabled = checked))
        },
        colors = SwitchDefaults.colors(
          checkedThumbColor = MidnightSapphire,
          checkedTrackColor = AmberGold,
        ),
        modifier = Modifier.testTag("switch_app_auto_update"),
      )
    }

    if (settings.autoCheckEnabled) {
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        listOf(
          6 to language.pick("6 sa", "6 hr"),
          12 to language.pick("12 sa", "12 hr"),
          24 to language.pick("24 sa", "24 hr"),
        ).forEach { (hours, label) ->
          FilterChip(
            selected = settings.checkIntervalHours == hours,
            onClick = { onUpdateSettings(settings.copy(checkIntervalHours = hours)) },
            label = { Text(label) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = AmberGold,
              selectedLabelColor = MidnightSapphire,
              containerColor = Color.White.copy(alpha = 0.08f),
              labelColor = StarlightWhite,
            ),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("app_update_interval_$hours"),
          )
        }
      }
    }

    if (settings.lastCheckedAtMillis > 0L) {
      val dateText = remember(settings.lastCheckedAtMillis, language) {
        SimpleDateFormat("dd MMM HH:mm", language.locale).format(Date(settings.lastCheckedAtMillis))
      }
      Text(
        text = language.pick("Son kontrol: $dateText", "Last checked: $dateText"),
        style = MaterialTheme.typography.labelSmall,
        color = SlateMist,
      )
    }

    uiState.statusMessage?.let { msg ->
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = when {
          uiState.isError -> CoralAlert.copy(alpha = 0.14f)
          hasUpdate -> AmberGold.copy(alpha = 0.14f)
          else -> EmeraldMint.copy(alpha = 0.14f)
        },
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = msg,
          style = MaterialTheme.typography.labelMedium,
          color = when {
            uiState.isError -> CoralAlert
            hasUpdate -> AmberGold
            else -> EmeraldMint
          },
          modifier = Modifier.padding(10.dp),
        )
      }
    }

    if (hasUpdate || uiState.isDownloading || uiState.isApkReadyToInstall) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = AmberGold.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.42f)),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("app_update_available_card"),
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.NewReleases,
              contentDescription = null,
              tint = AmberGold,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (releaseTag.isNotBlank()) {
                language.pick("Yeni sürüm hazır: $releaseTag", "New release ready: $releaseTag")
              } else {
                language.pick("Yeni sürüm hazır", "New release ready")
              },
              style = MaterialTheme.typography.labelLarge,
              color = AmberGold,
              fontWeight = FontWeight.Bold,
            )
          }

          if (releaseNotes.isNotBlank() && !uiState.isDownloading) {
            Text(
              text = releaseNotes,
              style = MaterialTheme.typography.bodySmall,
              color = StarlightWhite.copy(alpha = 0.88f),
              maxLines = 3,
              overflow = TextOverflow.Ellipsis,
            )
          }

          when {
            uiState.isDownloading -> {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                UpdateProgressBar(
                  downloadedBytes = uiState.downloadedBytes,
                  totalBytes = uiState.totalBytes,
                  heightDp = 6,
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  val progressLabel = if (uiState.totalBytes > 0L) {
                    "%${uiState.downloadPercent} • ${formatMegabytes(uiState.downloadedBytes)} / ${formatMegabytes(uiState.totalBytes)}"
                  } else {
                    formatMegabytes(uiState.downloadedBytes)
                  }
                  Text(
                    text = progressLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = StarlightWhite,
                  )
                  OutlinedButton(
                    onClick = onCancelDownload,
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .testTag("cancel_app_update_download_button"),
                  ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(language.pick("İptal", "Cancel"))
                  }
                }
              }
            }

            uiState.isApkReadyToInstall && uiState.needsInstallPermission -> {
              FilledTonalButton(
                onClick = onInstallReadyApk,
                colors = ButtonDefaults.filledTonalButtonColors(
                  containerColor = AmberGold,
                  contentColor = MidnightSapphire,
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("grant_install_permission_button"),
              ) {
                Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(language.pick("İzin Ver ve Kur", "Allow & Install"), fontWeight = FontWeight.Bold)
              }
            }

            uiState.isApkReadyToInstall -> {
              FilledTonalButton(
                onClick = onInstallReadyApk,
                colors = ButtonDefaults.filledTonalButtonColors(
                  containerColor = EmeraldMint,
                  contentColor = MidnightSapphire,
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("install_downloaded_apk_button"),
              ) {
                Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(language.pick("Kurulumu Başlat", "Start Install"), fontWeight = FontWeight.Bold)
              }
            }

            apkDownloadUrl.isNotBlank() -> {
              FilledTonalButton(
                onClick = { onDownloadAndInstall(apkDownloadUrl) },
                colors = ButtonDefaults.filledTonalButtonColors(
                  containerColor = AmberGold,
                  contentColor = MidnightSapphire,
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("download_and_install_update_button"),
              ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(language.pick("İndir ve Kur", "Download & Install"), fontWeight = FontWeight.Bold)
              }
            }

            else -> {
              Text(
                text = language.pick(
                  "Bu sürümde henüz hazır kurulum paketi (APK) bulunmuyor.",
                  "No installer package (APK) is attached to this release yet.",
                ),
                style = MaterialTheme.typography.labelSmall,
                color = SlateMist,
              )
            }
          }
        }
      }
    }

    Text(
      text = language.pick(
        "Yeni sürümler uygulama içinden indirilir ve doğrudan kurulum ekranıyla yüklenir.",
        "New releases download inside the app and launch the installer directly.",
      ),
      style = MaterialTheme.typography.labelSmall,
      color = SlateMist.copy(alpha = 0.85f),
    )
    Spacer(modifier = Modifier.height(2.dp))
  }
}

@Composable
fun AppUpdateAvailableBanner(
  tagName: String,
  uiState: AppUpdateUiState,
  apkDownloadUrl: String,
  language: AppLanguage,
  onDownloadAndInstall: (String?) -> Unit,
  onInstallReadyApk: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = AmberGold.copy(alpha = 0.16f),
    border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.42f)),
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 6.dp)
      .minimumInteractiveComponentSize()
      .clickable {
        when {
          uiState.isDownloading -> onOpenSettings()
          uiState.isApkReadyToInstall -> onInstallReadyApk()
          apkDownloadUrl.isNotBlank() -> onDownloadAndInstall(apkDownloadUrl)
          else -> onOpenSettings()
        }
      }
      .testTag("app_update_top_banner"),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = when {
            uiState.isApkReadyToInstall -> Icons.Rounded.InstallMobile
            uiState.isDownloading -> Icons.Rounded.Download
            else -> Icons.Rounded.NewReleases
          },
          contentDescription = language.pick("Yeni güncelleme mevcut", "New update available"),
          tint = AmberGold,
          modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = when {
              uiState.isDownloading -> language.pick(
                "Güncelleme indiriliyor (%${uiState.downloadPercent})",
                "Downloading update (${uiState.downloadPercent}%)",
              )
              uiState.isApkReadyToInstall && uiState.needsInstallPermission -> language.pick(
                "Yükleme izni gerekli ($tagName)",
                "Install permission required ($tagName)",
              )
              uiState.isApkReadyToInstall -> language.pick(
                "Kuruluma hazır ($tagName)",
                "Ready to install ($tagName)",
              )
              else -> language.pick(
                "Yeni sürüm mevcut ($tagName)",
                "New release available ($tagName)",
              )
            },
            style = MaterialTheme.typography.labelLarge,
            color = AmberGold,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = when {
              uiState.isDownloading && uiState.totalBytes > 0L ->
                "${formatMegabytes(uiState.downloadedBytes)} / ${formatMegabytes(uiState.totalBytes)}"
              uiState.isApkReadyToInstall -> language.pick(
                "Kurulumu başlatmak için dokunun",
                "Tap to start installation",
              )
              apkDownloadUrl.isNotBlank() -> language.pick(
                "Uygulama içinden indirip kurmak için dokunun",
                "Tap to download and install in-app",
              )
              else -> language.pick(
                "Detaylar için dokunun",
                "Tap for details",
              )
            },
            style = MaterialTheme.typography.labelSmall,
            color = StarlightWhite.copy(alpha = 0.85f),
          )
        }
        Icon(
          imageVector = if (uiState.isApkReadyToInstall) Icons.Rounded.InstallMobile else Icons.Rounded.Download,
          contentDescription = null,
          tint = StarlightWhite,
          modifier = Modifier.size(18.dp),
        )
      }
      if (uiState.isDownloading) {
        UpdateProgressBar(
          downloadedBytes = uiState.downloadedBytes,
          totalBytes = uiState.totalBytes,
          heightDp = 4,
        )
      }
    }
  }
}

@Composable
private fun UpdateProgressBar(
  downloadedBytes: Long,
  totalBytes: Long,
  heightDp: Int,
) {
  val barModifier = Modifier
    .fillMaxWidth()
    .height(heightDp.dp)
    .clip(RoundedCornerShape((heightDp / 2).dp))
  if (totalBytes > 0L) {
    LinearProgressIndicator(
      progress = { (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) },
      color = AmberGold,
      trackColor = Color.White.copy(alpha = 0.14f),
      modifier = barModifier,
    )
  } else {
    LinearProgressIndicator(
      color = AmberGold,
      trackColor = Color.White.copy(alpha = 0.14f),
      modifier = barModifier,
    )
  }
}

private fun formatMegabytes(bytes: Long): String {
  val mb = bytes.toDouble() / (1024.0 * 1024.0)
  return String.format(Locale.US, "%.1f MB", mb)
}
